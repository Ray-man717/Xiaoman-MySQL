package com.github.rayman717.Server.HTTP;

import com.github.rayman717.Server.TCP.ClientTcpServer;
import com.github.rayman717.entity.*;
import com.github.rayman717.entity.Config.ServerConfig;
import com.github.rayman717.db.DbUtil;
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
 * <p>职责：按配置启动 HTTP 服务器，注册五个接口（body 为 JSON）：
 * - /api/report     ：活动数据 → ActivityLog → activity_log 表（处理中已不再做报警广播）；
 * - /api/event      ：事件     → Events      → events 表；
 * - /api/vision     ：视觉结果 → Vision      → vision_log 表；
 * - /api/code       ：配对验证码 → Code      → device_code 表；
 * - /api/medication ：用药记录 → Medication  → medication 表。
 *
 * <p>回包约定（由各处理函数自己 reply）：
 * - 成功：{"code":0,"status":"ok"}；
 * - 失败：{"code":400,"status":"ok"}（注意 /api/event 的失败分支写的也是 code 0，代码如此）；
 * - HTTP 状态码统一 200。
 * - 注意：只有 event/report 接口指定了 UTF-8 解码，其余接口用平台默认字符集，
 *   设备若发 UTF-8 中文，Windows 下可能乱码。
 *
 * <p>并发：已通过 server.setExecutor(ThreadPoolUtil.getPool()) 把请求交给全局线程池，
 * 不再依赖 HttpServer 默认的单线程调度。
 *
 * <p>日志：每个请求的原始 JSON 都会用 LogUtil.serverInfo 记录到 server.log。
 * 错误处理：解析/落库出异常只影响本次请求，回 {"code":400,"status":"ok"}，服务继续运行。
 * 注意各接口的 catch 不能把异常抛回线程池，否则线程池只会看到未捕获异常。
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

            // 视觉识别上报接口：解析成 Vision 后写 vision_log 表
            server.createContext("/api/vision",exchange -> {
                // 这整段就是单个请求的处理逻辑（线程池里的线程来执行）
                try{
                    // 读请求体（原始字节流）
                    InputStream inputStream = exchange.getRequestBody();
                    // 转成 JSON 字符串（这里没指定编码，按平台默认字符集）
                    String json = new String(inputStream.readAllBytes());
                    // 记录原始 JSON
                    LogUtil.serverInfo("K10发出Json:"+json,NetworkHttp.class.getSimpleName());
                    // 反序列化成 Vision 对象
                    Gson gson = new Gson();   // 轻量对象，直接 new
                    Vision vision = gson.fromJson(json,Vision.class);
                    // 落库（vision_log 表）
                    DbUtil.saveVision(vision);

                    // 成功回包：code 0
                    String response = "{\"code\":0,\"status\":\"ok\"}";
                    // 统一回包方法
                    reply(exchange,response);
                }catch (Exception e){
                    // 失败：记日志、回 code 400
                    LogUtil.serverError("数据拼接异常:" + e.getMessage(), NetworkHttp.class.getSimpleName());
                    // 失败回包
                    String response = "{\"code\":400,\"status\":\"ok\"}";
                    reply(exchange, response);
                    // 打印堆栈便于排查
                    e.printStackTrace();
                }
            });

            // 配对验证码上报接口：解析成 Code 后写 device_code 表
            server.createContext("/api/code",exchange -> {
                // 处理单个配对码上报请求
                try {
                    // 读请求体（原始字节流）
                    InputStream inputStream = exchange.getRequestBody();
                    // 转成 JSON 字符串（默认字符集）
                    String json = new String(inputStream.readAllBytes());
                    // 记录原始 JSON
                    LogUtil.serverInfo("K10发出Json:"+json,NetworkHttp.class.getSimpleName());
                    // 反序列化成 Code 对象
                    Gson gson = new Gson();   // 轻量对象，直接 new
                    Code code = gson.fromJson(json,Code.class);
                    // 落库（device_code 表）
                    DbUtil.saveCode(code);

                    // 成功回包：code 0
                    String response = "{\"code\":0,\"status\":\"ok\"}";
                    reply(exchange,response);
                }catch (Exception e){
                    // 失败：记日志、回 code 400
                    LogUtil.serverError("数据拼接异常:" + e.getMessage(), NetworkHttp.class.getSimpleName());
                    // 失败回包
                    String response = "{\"code\":400,\"status\":\"ok\"}";
                    reply(exchange, response);
                    // 打印堆栈便于排查
                    e.printStackTrace();
                }
            });

            // 用药上报接口：解析成 Medication 后写 medication 表
            server.createContext("/api/medication",exchange ->{
                // 处理单个用药上报请求
                try{
                    // 读请求体（原始字节流）
                    InputStream inputStream = exchange.getRequestBody();
                    // 转成 JSON 字符串（默认字符集）
                    String json = new String(inputStream.readAllBytes());
                    // 记录原始 JSON
                    LogUtil.serverInfo("K10发出Json:"+json,NetworkHttp.class.getSimpleName());
                    // 反序列化成 Medication 对象
                    Gson gson = new Gson();   // 轻量对象，直接 new
                    Medication medication = gson.fromJson(json,Medication.class);
                    // 落库（medication 表）
                    DbUtil.saveMedication(medication);

                    // 成功回包：code 0
                    String response = "{\"code\":0,\"status\":\"ok\"}";
                    reply(exchange,response);
                }catch (Exception e) {
                    // 解析或落库出错：记录日志，回 code 400
                    LogUtil.serverError("数据拼接异常:" + e.getMessage(), NetworkHttp.class.getSimpleName());
                    String response = "{\"code\":400,\"status\":\"ok\"}";
                    reply(exchange, response);
                    // 打印堆栈便于排查
                    e.printStackTrace();
                }
            });

            // 事件上报接口：解析 Events JSON 后写入 events 表
            server.createContext("/api/event",exchange ->{
                // 处理单个事件上报请求
                try{
                    // 读请求体（原始字节流）
                    InputStream inputStream = exchange.getRequestBody();
                    // 按 UTF-8 转成 JSON 字符串
                    String json = new String(inputStream.readAllBytes(),"UTF-8");
                    // 记录原始 JSON
                    LogUtil.serverInfo("K10发出Json:"+json,NetworkHttp.class.getSimpleName());
                    // 反序列化成 Events 对象
                    Gson gson = new Gson();   // 轻量对象，直接 new
                    Events event = gson.fromJson(json,Events.class);
                    // 落库（events 表）
                    DbUtil.saveEvents(event);

                    // 成功回包：code 0
                    String response = "{\"code\":0,\"status\":\"ok\"}";
                    reply(exchange,response);

                }catch (Exception e){
                    // 解析或落库出错：记录日志，回包（注意这里也是 code 0，代码如此）
                    LogUtil.serverError("数据拼接异常:"+e.getMessage(),NetworkHttp.class.getSimpleName());
                    String response = "{\"code\":0,\"status\":\"ok\"}";
                    reply(exchange,response);
                    // 打印堆栈便于排查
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
                    Gson gson = new Gson();   // 轻量对象，直接 new
                    ActivityLog log = gson.fromJson(json, ActivityLog.class);
                    // 落库：内部从连接池借连接，写完归还
                    DbUtil.saveActivityLog(log);
                    // 成功回包：code 0
                    String response = "{\"code\":0,\"status\":\"ok\"}";
                    // 统一回包
                    reply(exchange,response);

                }catch (Exception e) {
                    // 解析或落库出错：记录日志，回 code 400
                    LogUtil.serverError("数据拼接异常:" + e.getMessage(), NetworkHttp.class.getSimpleName());
                    String response = "{\"code\":400,\"status\":\"ok\"}";
                    reply(exchange, response);
                    // 打印堆栈便于排查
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
