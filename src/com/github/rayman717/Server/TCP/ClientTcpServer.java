package com.github.rayman717.Server.TCP;

import com.github.rayman717.util.log.LogUtil;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ConcurrentHashMap;

/** TCP 报警服务：监听 9090，维护客户端连接，向所有客户端广播报警。 */
public class ClientTcpServer implements Runnable {
    //TCP服务器
    private String ip;        //监听 IP（当前未使用，实际绑定所有网卡）
    private int port;         //监听端口
    public static ConcurrentHashMap<String, PrintWriter> connections =  new ConcurrentHashMap<>();   //已连接客户端：IP -> 输出流
    /** 构造：指定监听 IP 和端口。 */
    public ClientTcpServer(String ip, int port) {
        this.ip = ip;
        this.port = port;
    }
    @Override
    public void run(){
        startTcpServer();
    }

    /** 阻塞接受连接，每来一个客户端就开线程处理。 */
    private void startTcpServer(){
        try(ServerSocket socket = new ServerSocket(port)){
            LogUtil.serverInfo("TCP服务器已启动，监听端口: " + port, "ClientTcpServer_startTcpServer");
            while (true){
                Socket client = socket.accept();   //阻塞等待新连接
                handleNewClient(client);
            }
        }catch (IOException e){
            LogUtil.serverError("TCP服务器启动失败:"+e.getMessage(),"ClientTcpServer_startTcpServer");
            e.printStackTrace();
        }
    }

    /** 新客户端接入：登记输出流并起处理线程。 */
    private void handleNewClient(Socket socket){
        try{
            String clientID = socket.getInetAddress().getHostAddress();
            PrintWriter out = new PrintWriter(socket.getOutputStream(),true);
            connections.put(clientID, out);
            LogUtil.serverInfo("客户端连接成功: "+ clientID +"，IP:" +  socket.getInetAddress().getHostAddress(),"ClientTcpServer_handleNewClient");
            new Thread(new ClientHandler(socket,clientID)).start();
        }catch (IOException e){
            LogUtil.serverError("新客户端接入异常:"+e.getMessage(),"ClientTcpServer_handleNewClient");
            e.printStackTrace();
        }
    }
    /** 向所有已连接客户端广播一条报警消息。 */
    public static void broadcastAlarm(String message){
        if(connections.isEmpty()){return;}

        for(PrintWriter out : connections.values()){
            try{
                out.println(message);
                out.flush();
            }catch (Exception ignored){
            }
        }
        LogUtil.serverInfo("报警广播已发送","ClientTcpServer_broadcastAlarm");
    }
}

