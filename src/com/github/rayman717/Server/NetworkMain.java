package com.github.rayman717.Server;

import com.github.rayman717.Server.HTTP.NetworkHttp;
import com.github.rayman717.Server.TCP.ClientTcpServer;
import com.github.rayman717.entity.Config.ServerConfig;
import com.github.rayman717.util.Config.ServerConfigManager;
import com.github.rayman717.util.log.LogUtil;

import java.util.Scanner;

/**
 * 服务启动器。
 *
 * <p>负责把两个服务线程拉起来：
 * - HTTP 服务（NetworkHttp）：接收 K10 上报；
 * - TCP 服务（ClientTcpServer）：向监护端广播报警。
 *
 * <p>端口都从 ServerConfig 读取，不再写死。类名里的 Main 只是历史命名，
 * 它保留了一个 main 方便单独调试服务端；正常使用时由程序入口 Main 调用 startHttpServer(...)。
 * 两个服务线程都不是守护线程，不会随主线程退出，结束程序要靠 System.exit()。
 */
public class NetworkMain {

    /** 服务端配置（数据库、监听地址、两个端口），启动时保存一份备用。 */
    private ServerConfig config;   //网关用的数据库配置

    /** 启动服务（Main 中调用）：HTTP 网关 + TCP 报警服务。 */
    public void startHttpServer(ServerConfig serverConfig) {
        // 保存配置，供后续使用
        this.config = serverConfig; // 存起来备用
        // 启动时，把 config 塞进 NetworkHttp
        // HTTP 服务线程：地址和端口在 NetworkHttp 构造里从配置取
        // （两个线程都是后台任务，异常只记录日志，不会自动重启）
        new Thread(new NetworkHttp(config)).start();
        LogUtil.serverInfo("HTTP网关线程已启动", "NetworkMain");
        // TCP 报警服务线程：监听地址取配置的 server.ip，端口取 server.tcp.port
        // 注意：端口是字符串转 int，配置写错会抛 NumberFormatException
        new Thread(new ClientTcpServer(config.serverIP,Integer.parseInt(config.serverTcpPort))).start();
        LogUtil.serverInfo("TCP服务器已启动", "NetworkMain");
    }

    /** 独立启动：起线程后监听 stop/exit 命令退出（只调试服务端时用）。 */
    public static void main(String[] args) {
        // 加载/生成服务端配置
        ServerConfigManager.loadServerConfig();
        // 取出配置对象
        ServerConfig config = ServerConfigManager.getServerConfig();
        // 启动 HTTP + TCP 服务
        NetworkMain network = new NetworkMain();
        network.startHttpServer(config);

        // 服务线程在后台运行，主线程继续往下走到控制台循环
        // 控制台循环：输入 stop/exit 退出
        Scanner sc = new Scanner(System.in);
        // 提示用户如何退出（单独调试模式）
        System.out.print("exit，stop退出:");
        while (true) {
            // 阻塞读一行命令
            String command = sc.nextLine();
            // 命中退出命令就结束进程
            if (command.equals("stop") ||  command.equals("exit")) {
                LogUtil.serverInfo("退出", NetworkHttp.class.getSimpleName());
                System.exit(0);
            }
        }
    }
}
