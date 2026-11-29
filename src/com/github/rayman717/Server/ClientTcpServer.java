package com.github.rayman717.Server;

import com.github.rayman717.util.LogUtil;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ConcurrentHashMap;

public class ClientTcpServer implements Runnable {
    //TCP服务器
    private String ip;
    private int port;
    public static ConcurrentHashMap<String, PrintWriter> connections =  new ConcurrentHashMap<>();
    public ClientTcpServer(String ip, int port) {
        this.ip = ip;
        this.port = port;
    }
    @Override
    public void run(){
        startTcpServer();
    }

    private void startTcpServer(){
        try(ServerSocket socket = new ServerSocket(port)){
            LogUtil.serverInfo("TCP服务器已启动，监听端口: " + port, "ClientTcpServer_startTcpServer");
            while (true){
                Socket client = socket.accept();
                handleNewClient(client);
            }
        }catch (IOException e){
            LogUtil.serverError("TCP服务器启动失败:"+e.getMessage(),"ClientTcpServer_startTcpServer");
            e.printStackTrace();
        }
    }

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

