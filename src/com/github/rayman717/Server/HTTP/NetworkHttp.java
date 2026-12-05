package com.github.rayman717.Server.HTTP;

import com.github.rayman717.Server.TCP.ClientTcpServer;
import com.github.rayman717.entity.ActivityLog;
import com.github.rayman717.entity.Config.ServerConfig;
import com.github.rayman717.db.SqlUtil;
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
 * <p>职责：启动 HTTP 服务器（地址和端口来自配置文件），提供 /api/report 接口，
 * 接收 K10 设备发来的 JSON，解析成 ActivityLog 后写入数据库；
 * 若上报状态是 alarm，再通过 TCP 服务向所有监护端客户端广播报警。
 *
 * <p>/api/report 处理流程：
 * 1. 读请求体 → 2. 记录原始 JSON → 3. Gson 反序列化 → 4. 落库 →
 * 5. 判断报警并广播 → 6. finally 里统一回 {"status":"ok"}。
 *
 * <p>并发说明：HttpServer 默认在单线程里串行执行处理逻辑；
 * 若要并发处理，需要在 start 前调用 server.setExecutor(线程池)。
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
        // 2. createContext：为路径注册处理函数（可注册多个）；
        // 3. start：真正开始监听，之后请求在 HttpServer 的调度线程里执行；
        // 4. 停止：调用 server.stop(0) 可关闭（本项目没有显式关闭）。
        try {
            // 1. 建立服务器：绑定配置里的地址和端口；第二个参数 0 表示默认 backlog
            server = HttpServer.create(new InetSocketAddress(ip,Integer.parseInt(port)), 0);
            // 在 HttpServer 启动前加上：
            server.setExecutor(ThreadPoolUtil.getPool());

            // 2. 配置接收 K10 数据的接口：路径 /api/report
            server.createContext("/api/report", exchange -> {
                // 这个 lambda 就是每个请求的处理逻辑，由 HttpServer 调度执行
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
                    SqlUtil.saveActivityLog(log);

                    // 报警状态就向所有 TCP 客户端广播
                    if("alarm".equals(log.state)){
                        // 组装报警消息（JSON 字符串）
                        String message = "{\"state\":\"alarm\", \"message\":\"异常\"}";
                        // 广播给所有已连接的监护端客户端
                        ClientTcpServer.broadcastAlarm(message);
                    }
                }catch (Exception e){
                    // 解析或落库出错：记录日志，不影响给设备回包
                    LogUtil.serverError("数据拼接异常:"+e.getMessage(),NetworkHttp.class.getSimpleName());
                    e.printStackTrace();
                }finally {
                    // 无论成功失败都回 ok，避免设备端一直等待或反复重发
                    // （即便上面抛了异常，finally 也保证设备能收到响应）
                    String response = "{\"status\":\"ok\"}";
                    reply(exchange,response);
                    LogUtil.serverInfo("收到 K10 请求", NetworkHttp.class.getSimpleName());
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

    //把重复的脏活累活单独拎出来，放在 run() 方法的外面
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
