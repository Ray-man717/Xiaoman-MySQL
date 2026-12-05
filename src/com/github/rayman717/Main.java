package com.github.rayman717;

import com.github.rayman717.Server.NetworkMain;
import com.github.rayman717.entity.Config.ServerConfig;
import com.github.rayman717.db.ConnectionPool;
import com.github.rayman717.util.Config.ClientConfigManager;
import com.github.rayman717.util.Config.ServerConfigManager;
import com.github.rayman717.util.log.LogUtil;
import com.github.rayman717.db.SqlUtil;
import com.github.rayman717.view.JavaFXMain;
import javafx.application.Application;
//import com.github.rayman717.view.SwingJFrame;

import java.util.Scanner;

/** 程序入口：初始化配置 → 连数据库 → 启网关 → 开界面。 */
public class Main {
    private static final Scanner sc = new Scanner(System.in);//创建全局扫描器

    /** 主方法。 */
    public static void main(String[] args) {
        LogUtil.info("————————程序开始————————","Main");
        SqlUtil c = new SqlUtil();                              //数据库工具
        ServerConfigManager.loadServerConfig();                           //加载或创建配置
        ClientConfigManager.loadClientConfig();
        ServerConfig serverConfig = ServerConfigManager.getServerConfig();          //取出连接配置
        String url = "jdbc:mysql://" + serverConfig.dbIP + ":"  + serverConfig.dbPort + "/" + serverConfig.dbName + "?useSSL=false&characterEncoding=utf8";
        ConnectionPool.initPool(url, serverConfig.user, serverConfig.password);
        //c.Info(config);
        //Connection con = SqlUtil.getConnection(config);//连接SQL
        //createTable(c.con);      //建表
        //SwingJFrame fw = new SwingJFrame("HMS");
        NetworkMain network = new NetworkMain();
        network.startHttpServer(serverConfig);//启动 HTTP 网关
        Application.launch(JavaFXMain.class, args);                 //启动 JavaFX 界面
        LogUtil.info("——————程序结束——————","JavaFX");
        System.out.print("exit，stop退出:");
        //控制台监听退出命令
        while (true) {
            String command = sc.nextLine();
            if (command.equals("stop") ||  command.equals("exit")) {
                LogUtil.info("程序结束", "main");
                System.exit(0);
            }
        }

    }
}
