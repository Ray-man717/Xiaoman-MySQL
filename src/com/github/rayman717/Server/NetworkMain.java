package com.github.rayman717.Server;

import com.github.rayman717.Server.HTTP.NetworkHttp;
import com.github.rayman717.Server.TCP.ClientTcpServer;
import com.github.rayman717.entity.Config.ServerConfig;
import com.github.rayman717.util.Config.ServerConfigManager;
import com.github.rayman717.util.log.LogUtil;

import java.util.Scanner;

/** HTTP 网关的启动入口，负责拉起监听线程。 */
public class NetworkMain {
    private ServerConfig config;   //网关用的数据库配置
    /** 启动服务（Main 中调用）：HTTP 网关 + TCP 报警服务。 */
    public void startHttpServer(ServerConfig serverConfig) {
        this.config = serverConfig; // 存起来备用
        // 启动时，把 config 塞进 NetworkHttp
        new Thread(new NetworkHttp(config)).start();
        LogUtil.serverInfo("HTTP网关线程已启动", "NetworkMain");
        new Thread(new ClientTcpServer(config.serverIP,Integer.parseInt(config.serverTcpPort))).start();
        LogUtil.serverInfo("TCP服务器已启动", "NetworkMain");
    }
    /** 独立启动：起线程后监听 stop/exit 命令退出。 */
    public static void main(String[] args) {
        ServerConfigManager.loadServerConfig();
        ServerConfig config = ServerConfigManager.getServerConfig();
        NetworkMain network = new NetworkMain();
        network.startHttpServer(config);


        Scanner sc = new Scanner(System.in);
        System.out.print("exit，stop退出:");
        while (true) {
            String command = sc.nextLine();
            if (command.equals("stop") ||  command.equals("exit")) {
                LogUtil.serverInfo("退出", NetworkHttp.class.getSimpleName());
                System.exit(0);
            }
        }
    }
}
