package com.github.rayman717.Server.HTTP;

import com.github.rayman717.Server.TCP.ClientTcpServer;
import com.github.rayman717.entity.ActivityLog;
import com.github.rayman717.entity.Code;
import com.github.rayman717.entity.Config.ServerConfig;
import com.github.rayman717.db.DbUtil;
import com.github.rayman717.entity.Events;
import com.github.rayman717.entity.Medication;
import com.github.rayman717.util.ThreadPoolUtil;
import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import com.github.rayman717.util.log.LogUtil;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;


/**
 * HTTP 上报服务线程。
 *
 * <p>职责：按配置启动 HTTP 服务器，注册三个接口：
 * - /api/report     ：接收 K10 的活动数据 JSON，解析成 ActivityLog 后落库，
 *                     状态为 alarm 时向所有 TCP 客户端广播报警；
 * - /api/event      ：接收事件 JSON，解析成 Events 后写 events 表；
 * - api/medication  ：用药上报的占位接口，逻辑还没写
 *                     （注意路径少了前导 /，注册时会抛 IllegalArgumentException）。
 *
 * <p>并发：已通过 server.setExecutor(ThreadPoolUtil.getPool()) 把请求交给全局线程池，
 * 不再依赖 HttpServer 默认的单线程调度。
 *
 * <p>配置来源：监听地址取 server.ip，端口取 server.http.port，
 * 都在构造方法里从 ServerConfig 读出；static 字段意味着多实例会互相覆盖。
 */
public class NetworkHttp implements Runnable {

    /** 监听地址：构造时从配置的 server.ip 读取（0.0.0.0 表示所有网卡都监听）。 */
    private static String ip;   //监听所有网卡

    /** 监听端口：构造时从配置的 server.http.port 读取。 */
    private static String port;    //监听端口

    /** 服务端配置：含数据库信息，构造时传入，落库时使用。 */
    private final ServerConfig config;   //数据库配置

    /* 说明：本类不再持有 Connection（早期版本有 con 字段），连接统一由 ConnectionPool 管理。 */
    /**
     * 构造：从配置里取出监听地址/端口，并保存配置供落库使用。
     * 注意 ip/port 是 static 字段，多实例会互相覆盖，本项目只会创建一个实例。
     */
    public NetworkHttp(ServerConfig config) {
        // 监听地址取自配置（注意 ip/port 是 static，多实例会互相覆盖）
        NetworkHttp.ip = config.serverIP;
        // 监听端口取自配置
        NetworkHttp.port = config.serverHttpPort;
        // 保存配置，后续入库需要
        this.config = config;
    }

    /** 起 HTTP 服务并处理上报（线程入口，由 NetworkMain 启动）。 */
    @Override
    public void run() {
        // 服务器对象先声明，便于异常分支处理
        HttpServer server = null;

        // ===== 服务生命周期 =====
        // 1. create：绑定地址和端口，此时还没开始接受请求；
        // 2. setExecutor：指定处理请求的线程池（必须在 start 之前设置）；
        // 3. createContext：为路径注册处理函数（可注册多个）；
        // 4. start：真正开始监听，之后请求交给线程池执行；
        // 5. 停止：调用 server.stop(0) 可关闭（本项目没有显式关闭）。
        try {
            // 1. 建立服务器：绑定配置里的地址和端口；第二个参数 0 表示默认 backlog
            server = HttpServer.create(new InetSocketAddress(ip,Integer.parseInt(port)), 0);   // 创建服务器
            // 请求交给全局线程池并发处理（必须在 server.start() 之前设置）
            server.setExecutor(ThreadPoolUtil.getPool());                                     // 使用线程池

            /* 用药上报接口（占位，逻辑待实现）。
               注意：路径少了前导 "/"，HttpServer.createContext 要求路径以 / 开头，
               这一行会抛 IllegalArgumentException，而下面的 catch 只捕获 IOException。 */
            server.createContext("/api/code",exchange -> {
                try {
                    InputStream inputStream = exchange.getRequestBody();
                    String json = new String(inputStream.readAllBytes());
                    LogUtil.serverInfo("K10发出Json:"+json,NetworkHttp.class.getSimpleName());
                    Gson gson = new Gson();
                    Code code = gson.fromJson(json,Code.class);

                }catch (Exception e){

                }
            });

            server.createContext("/api/medication",exchange ->{
                try{
                    InputStream inputStream = exchange.getRequestBody();
                    String json = new String(inputStream.readAllBytes());
                    LogUtil.serverInfo("K10发出Json:"+json,NetworkHttp.class.getSimpleName());
                    Gson gson = new Gson();
                    Medication medication = gson.fromJson(json,Medication.class);
                    DbUtil.saveMedication(medication);

                    String response = "{\"code\":0,\"status\":\"ok\"}";
                    reply(exchange,response);
                }catch (Exception e) {
                    // 解析或落库出错：记录日志，不影响给设备回包
                    LogUtil.serverError("数据拼接异常:" + e.getMessage(), NetworkHttp.class.getSimpleName());
                    String response = "{\"code\":400,\"status\":\"ok\"}";
                    reply(exchange, response);
                    e.printStackTrace();
                }
            });

            // 事件上报接口：解析 Events JSON 后写入 events 表
            server.createContext("/api/event",exchange ->{
                try{
                    // 读请求体（原始字节流）
                    InputStream inputStream = exchange.getRequestBody();
                    // 按 UTF-8 转成 JSON 字符串
                    String json = new String(inputStream.readAllBytes(),"UTF-8");
                    // 记录原始 JSON
                    LogUtil.serverInfo("K10发出Json:"+json,NetworkHttp.class.getSimpleName());
                    // 反序列化成 Events 对象
                    Gson gson = new Gson();
                    Events event = gson.fromJson(json,Events.class);
                    // 落库（events 表）
                    DbUtil.saveEvents(event);

                    String response = "{\"code\":0,\"status\":\"ok\"}";
                    reply(exchange,response);

                }catch (Exception e){
                    // 解析或落库出错：记录日志，不影响给设备回包
                    LogUtil.serverError("数据拼接异常:"+e.getMessage(),NetworkHttp.class.getSimpleName());
                    String response = "{\"code\":0,\"status\":\"ok\"}";
                    reply(exchange,response);
                    e.printStackTrace();
                }
            });
            // 活动数据接口：路径 /api/report
            server.createContext("/api/report", exchange -> {
                // 这个 lambda 就是每个请求的处理逻辑，由线程池调度执行
                try{
                    // 读取请求体（K10 发来的原始字节流）
                    InputStream inputStream = exchange.getRequestBody();
                    // 按 UTF-8 转成 JSON 字符串
                    String json = new String(inputStream.readAllBytes(), "UTF-8");
                    // 记录原始 JSON：排查设备上报内容时最有用的一条日志
                    LogUtil.serverInfo("K10发出Json:"+json, NetworkHttp.class.getSimpleName());

                    // 用 Gson 把 JSON 映射成 ActivityLog 实体
                    Gson gson = new Gson();
                    ActivityLog log = gson.fromJson(json, ActivityLog.class);
                    // 落库：内部从连接池借连接，写完归还
                    DbUtil.saveActivityLog(log);
                    String response = "{\"code\":0,\"status\":\"ok\"}";
                    reply(exchange,response);

                }catch (Exception e) {
                    // 解析或落库出错：记录日志，不影响给设备回包
                    LogUtil.serverError("数据拼接异常:" + e.getMessage(), NetworkHttp.class.getSimpleName());
                    String response = "{\"code\":400,\"status\":\"ok\"}";
                    reply(exchange, response);
                    e.printStackTrace();
                }
            });

            // 3. 启动服务器！（只有这一句启动）
            server.start();
            LogUtil.serverInfo("网关服务器启动成功，端口8080", NetworkHttp.class.getSimpleName());

        } catch (IOException e) {
            // 端口被占用是这里最常见的原因（也可能是地址不合法）
            System.out.println("启动失败，可能是 8080 端口被其他程序占用了！");
            LogUtil.serverError("网关启动失败:"+e.getMessage(), NetworkHttp.class.getSimpleName());
            e.printStackTrace();
        }
    }

    /**
     * 统一回复 HTTP 响应：设置响应头、写 body、关流。
     * 抽成静态方法，避免在 lambda 里重复写一遍。
     *
     * <p>HTTP 响应 = 状态行（200）+ 响应头（Content-Type、长度）+ 响应体。
     * sendResponseHeaders 里的长度必须和实际 body 一致，否则客户端会一直等。
     * 写完 body 必须 close，否则客户端收不到完整数据。
     *
     * @param exchange 当前 HTTP 交换对象
     * @param message  要返回的响应文本
     */
    public static void reply(com.sun.net.httpserver.HttpExchange exchange, String message) {
        try {
            // 响应体转成 UTF-8 字节
            byte[] responseBytes = message.getBytes("UTF-8");
            // 声明内容是 JSON，避免中文乱码
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            // 发送 200 状态码和响应体长度
            exchange.sendResponseHeaders(200, responseBytes.length);

            // 取出输出流，写入后关闭
            OutputStream os = exchange.getResponseBody();
            os.write(responseBytes);
            os.close();
            // 关闭本次交换，释放连接资源
            exchange.close();
        } catch (Exception e) {
            // 回包失败只记录日志，不再向上抛（请求已结束）
            LogUtil.serverError("网关服务器线程错误:"+e.getMessage(), NetworkHttp.class.getSimpleName());
            e.printStackTrace();
        }
    }
}
