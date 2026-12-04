package com.github.rayman717.Server;

import com.github.rayman717.util.LogUtil;
import com.google.gson.Gson;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;

/** 单个 TCP 客户端的处理线程：读取客户端发来的指令。 */
public class ClientHandler implements Runnable {
    private Socket socket;      //客户端连接
    private String clientID;    //客户端标识（IP）
    /** 构造：绑定连接和客户端标识。 */
    public ClientHandler(Socket socket,String clientID) {
        this.socket = socket;
        this.clientID = clientID;
    }
    @Override
    public void run() {
        //按行读取客户端发来的指令
        try(BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.UTF_8))){
            String line;
            Gson gson = new Gson();
            while ((line = in.readLine()) != null) {
                LogUtil.serverInfo("收到客户端指令"+line,"ClientHandler_run");
                //加入后续的方法
            }
        }catch (IOException e){
            //无连接是常态
            //LogUtil.serverWarn("客户端断开连接:"+e.getMessage(),"ClientHandler_run");
        }finally {
            ClientTcpServer.connections.remove(clientID);
            try{socket.close();}catch (Exception ignored){}
        }
    }
}
