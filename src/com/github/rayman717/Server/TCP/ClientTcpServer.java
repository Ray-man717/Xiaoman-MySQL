package com.github.rayman717.Server.TCP;

import com.github.rayman717.util.log.LogUtil;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ConcurrentHashMap;

/**
 * TCP 报警服务。
 *
 * <p>职责：
 * 1. 监听配置的端口（9090），接受监护端客户端连接；
 * 2. 维护一张"客户端 IP → 输出流"的表，广播报警时遍历发消息；
 * 3. 每个客户端交给一个 ClientHandler 线程读取其发来的指令。
 *
 * <p>广播协议很简单：每次向客户端写一行 JSON，客户端按行读取即可
 * （见 DashboardView.createClient）。
 *
 * <p>线程模型：accept 在服务线程里阻塞；每个客户端一个读线程；
 * 广播由调用方（HTTP 处理线程）直接遍历发送。
 */
public class ClientTcpServer implements Runnable {
    //TCP服务器
    /** 监听 IP：当前实现里没使用（ServerSocket 只绑端口，等于所有网卡都监听）。 */
    private String ip;        //监听 IP（当前未使用，实际绑定所有网卡）
    /** 监听端口：由 NetworkMain 从配置的 server.tcp.port 传入。 */
    private int port;         //监听端口
    /** 已连接客户端表：key 是客户端 IP，value 是写消息用的输出流。 */
    public static ConcurrentHashMap<String, PrintWriter> connections =  new ConcurrentHashMap<>();   //已连接客户端：IP -> 输出流

    /**
     * 构造：指定监听 IP 和端口。
     *
     * @param ip   监听地址
     * @param port 监听端口
     */
    public ClientTcpServer(String ip, int port) {
        // 保存监听 IP（目前未使用）
        this.ip = ip;
        // 保存监听端口
        this.port = port;
    }

    /** 线程入口：转调 startTcpServer，方便线程池或 new Thread 调用。 */
    @Override
    public void run(){
        startTcpServer();
    }

    /**
     * 阻塞接受连接，每来一个客户端就开线程处理。
     * accept() 会一直等，直到有客户端连进来或抛异常。
     */
    private void startTcpServer(){
        // 创建服务器 Socket 并监听端口（try-with-resources 自动关闭）
        try(ServerSocket socket = new ServerSocket(port)){
            LogUtil.serverInfo("TCP服务器已启动，监听端口: " + port, "ClientTcpServer_startTcpServer");
            // 死循环等待客户端连接（服务常驻运行）
            while (true){
                Socket client = socket.accept();   //阻塞等待新连接
                // 处理新接入的客户端
                handleNewClient(client);
            }
        }catch (IOException e){
            // accept 异常通常代表端口被占用或服务被关闭
            LogUtil.serverError("TCP服务器启动失败:"+e.getMessage(),"ClientTcpServer_startTcpServer");
            e.printStackTrace();
        }
    }

    /**
     * 新客户端接入：登记输出流并起处理线程。
     *
     * @param socket 刚接入的客户端连接
     */
    private void handleNewClient(Socket socket){
        try{
            // 用客户端 IP 作为唯一标识
            String clientID = socket.getInetAddress().getHostAddress();
            // 包装输出流（true 表示每次 println 自动 flush，保证客户端立刻收到）
            PrintWriter out = new PrintWriter(socket.getOutputStream(),true);
            // 登记：后续广播通过这张表找到所有客户端
            connections.put(clientID, out);
            LogUtil.serverInfo("客户端连接成功: "+ clientID +"，IP:" +  socket.getInetAddress().getHostAddress(),"ClientTcpServer_handleNewClient");
            // 每个客户端单独开一个读线程（客户端断开时线程自行结束）
            new Thread(new ClientHandler(socket,clientID)).start();
        }catch (IOException e){
            // 取输出流失败：客户端可能已经断开
            LogUtil.serverError("新客户端接入异常:"+e.getMessage(),"ClientTcpServer_handleNewClient");
            e.printStackTrace();
        }
    }

    /**
     * 向所有已连接客户端广播一条报警消息。
     *
     * @param message 要广播的文本（通常是一行 JSON）
     */
    public static void broadcastAlarm(String message){
        // 没有客户端就直接返回，省一次遍历
        if(connections.isEmpty()){return;}

        // 遍历所有客户端连接逐个发送
        for(PrintWriter out : connections.values()){
            try{
                // 写一行消息并 flush
                out.println(message);
                out.flush();
            }catch (Exception ignored){
                // 单个客户端写失败（已断开）不影响其他客户端
            }
        }
        LogUtil.serverInfo("报警广播已发送","ClientTcpServer_broadcastAlarm");
    }
}
