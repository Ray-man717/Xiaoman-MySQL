package com.github.rayman717.Server;

import com.github.rayman717.entity.DbConfig;
import com.github.rayman717.util.ConfigManager;
import com.github.rayman717.util.LogUtil;

import java.sql.Connection;
import java.util.Scanner;

/** HTTP 网关的启动入口，负责拉起监听线程。 */
public class NetworkMain {
    private DbConfig config;   //网关用的数据库配置
    Connection con = null;     //HTTP 入库用的连接
    /** 启动服务（Main 中调用）：HTTP 网关 + TCP 报警服务。 */
    public void startHttpServer(DbConfig dbConfig, Connection con) {
        this.config = dbConfig; // 存起来备用
        this.con = con;
        // 启动时，把 config 塞进 NetworkHttp
        new Thread(new NetworkHttp(config,con)).start();
        LogUtil.serverInfo("HTTP网关线程已启动", "NetworkMain");
        new Thread(new ClientTcpServer("0.0.0.0",9090)).start();
        LogUtil.serverInfo("TCP服务器已启动", "NetworkMain");
    }
    /** 独立启动：起线程后监听 stop/exit 命令退出。 */
    public static void main(String[] args) {
        ConfigManager.initConfig();
        DbConfig config = ConfigManager.getDbConfig();
        NetworkMain network = new NetworkMain();
        network.startHttpServer(config,network.con);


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
