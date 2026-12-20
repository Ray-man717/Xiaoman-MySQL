package com.github.rayman717.Server.TCP;

import com.github.rayman717.util.log.LogUtil;
import com.google.gson.Gson;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * 单个 TCP 客户端的读线程。
 *
 * <p>每个客户端接入后由 ClientTcpServer 创建一个本类实例，
 * 循环读取客户端发来的指令（一行一条）；客户端断开时从连接表里移除并关闭 Socket。
 * 目前只打印指令，还没接具体业务（见 run 里的"加入后续的方法"）。
 *
 * <p>生命周期：连接建立 → 创建本线程 → readLine 阻塞 → 收到 null 或异常 → 清理退出。
 */
public class ClientHandler implements Runnable {
    /** 客户端连接：读写都通过它。 */
    private Socket socket;      //客户端连接
    /** 客户端标识（IP:端口），用于从连接表里移除。 */
    private String clientID;    //客户端标识（IP:port）
    /** 构造：绑定连接和客户端标识。 */
    public ClientHandler(Socket socket,String clientID) {
        // 保存连接和标识，供 run 使用
        this.socket = socket;
        this.clientID = clientID;
    }

    /** 线程入口：循环读取客户端指令，断开时清理连接。 */
    @Override
    public void run() {
        // 进入读循环：客户端不发消息时线程阻塞在 readLine，几乎不耗 CPU
        //按行读取客户端发来的指令
        try(BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.UTF_8))){
            // 一行一条指令
            String line;
            // Gson 留给后续解析指令 JSON 用
            Gson gson = new Gson();
            // readLine 返回 null 表示客户端已关闭连接
            while ((line = in.readLine()) != null) {
                // 打印收到的指令（后续可在这里分发业务）
                LogUtil.serverInfo("收到客户端指令"+line,"ClientHandler_run");
                //加入后续的方法
            }
        }catch (IOException e){
            //无连接是常态
            //LogUtil.serverWarn("客户端断开连接:"+e.getMessage(),"ClientHandler_run");
        }finally {
            // 无论正常结束还是异常，都要从全局连接表移除并关闭连接
            // 客户端断开：从全局连接表移除
            ClientTcpServer.connections.remove(clientID);
            // 关闭 Socket，释放资源
            try{socket.close();}catch (Exception ignored){}
        }
    }
}
