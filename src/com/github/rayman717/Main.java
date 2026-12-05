package com.github.rayman717;

import com.github.rayman717.Server.NetworkMain;
import com.github.rayman717.entity.Config.ServerConfig;
import com.github.rayman717.db.ConnectionPool;
import com.github.rayman717.util.Config.ClientConfigManager;
import com.github.rayman717.util.Config.ServerConfigManager;
import com.github.rayman717.util.ThreadPoolUtil;
import com.github.rayman717.util.log.LogUtil;
import com.github.rayman717.db.SqlUtil;
import com.github.rayman717.view.JavaFXMain;
import javafx.application.Application;
//import com.github.rayman717.view.SwingJFrame;

import java.util.Scanner;

/**
 * 程序总入口（也是唯一入口）。
 *
 * <p>启动顺序（不要随意调换）：
 * 1. 读/生成服务端配置、客户端配置；
 * 2. 组装 JDBC 连接串，初始化数据库连接池；
 * 3. 先有连接池，再启动 HTTP + TCP 服务线程（否则第一批上报可能拿不到连接）；
 * 4. 最后拉起 JavaFX 界面（launch 会阻塞，直到窗口关闭）；
 * 5. 窗口关闭后进入控制台循环，输入 exit / stop 才退出程序。
 */
public class Main {

    /** 全局输入扫描器：配置缺失时的交互输入和控制台退出命令都共用它。 */
    private static final Scanner sc = new Scanner(System.in);//创建全局扫描器

    /** 程序主方法：初始化 → 启动服务 → 阻塞等待退出。 */
    public static void main(String[] args) {
        // ── 一、启动标记：日志最先落盘，方便按时间点排查问题 ──
        LogUtil.info("————————程序开始————————","Main");
        // 旧版数据库工具实例，现在实际连接由 ConnectionPool 负责，这里保留仅为兼容
        SqlUtil c = new SqlUtil();                              //数据库工具
        // ── 二、加载服务端配置：文件不存在会在控制台询问并生成 ──
        ServerConfigManager.loadServerConfig();                           //加载或创建配置
        // ── 三、加载客户端配置：界面连 TCP 服务时要用其中的 IP/端口 ──
        ClientConfigManager.loadClientConfig();
        // ── 四、取出服务端配置对象，拼 JDBC 和启动服务都要用它 ──
        ServerConfig serverConfig = ServerConfigManager.getServerConfig();          //取出连接配置
        // ── 五、拼 JDBC 连接串：关闭 SSL、UTF-8 编码 ──
        String url = "jdbc:mysql://" + serverConfig.dbIP + ":"  + serverConfig.dbPort + "/" + serverConfig.dbName + "?useSSL=false&characterEncoding=utf8";
        // ── 六、初始化连接池（5 条连接）：必须早于任何服务线程 ──
        ConnectionPool.initPool(url, serverConfig.user, serverConfig.password);
        // 以下是早期版本的遗留代码，保留作参考，不要随意启用
        //c.Info(config);
        //Connection con = SqlUtil.getConnection(config);//连接SQL
        //createTable(c.con);      //建表
        //SwingJFrame fw = new SwingJFrame("HMS");
        // ── 七、启动服务：HTTP 接收 K10 上报，TCP 向客户端广播报警 ──
        NetworkMain network = new NetworkMain();
        network.startHttpServer(serverConfig);//启动 HTTP 网关
        // ── 八、拉起 JavaFX 界面：launch 会一直阻塞到窗口关闭 ──
        Application.launch(JavaFXMain.class, args);                 //启动 JavaFX 界面
        // ── 九、窗口关闭后打印结束标记 ──
        LogUtil.info("——————程序结束——————","JavaFX");
        // ── 十、进入控制台循环：输入 exit 或 stop 才真正退出进程 ──
        System.out.print("exit，stop退出:");
        //控制台监听退出命令
        while (true) {
            // 阻塞读一行命令
            String command = sc.nextLine();
            // 输入 stop / exit 就结束进程
            if (command.equals("stop") ||  command.equals("exit")) {
                LogUtil.info("程序结束", "main");
                ThreadPoolUtil.shutdown();
                System.exit(0);
            }
        }

    }
}
