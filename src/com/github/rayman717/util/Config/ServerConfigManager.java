package com.github.rayman717.util.Config;

import com.github.rayman717.entity.Config.ServerConfig;
import com.github.rayman717.util.log.LogUtil;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Properties;
import java.util.Scanner;

import static com.github.rayman717.util.InputUtil.input;

/**
 * 服务端配置管理器。
 *
 * <p>负责 ServerConfig.properties 的读取与生成：
 * 文件不存在时在控制台逐项询问（回车用默认值），生成后写盘；
 * 文件已存在则直接加载。配置项包括服务器监听地址、TCP/HTTP 端口、MySQL 连接信息。
 *
 * <p>读取与写入必须使用同一套键名：
 * server.ip、server.tcp.port、server.http.port、
 * db.ip、db.port、db.user、db.password、db.name。
 * 改键名时两边要一起改，否则会静默回退到默认值。
 *
 * <p>使用方式：程序启动时先 loadServerConfig()，之后随时 getServerConfig() 取对象。
 * 注意 loadServerConfig 必须在 getServerConfig 之前调用，否则 prop 是空的。
 */
public class ServerConfigManager {

    /** 配置文件名（相对程序运行目录）。 */
    private static final String SERVER_CONFIG_FILE = "ServerConfig.properties";   //配置文件名

    // 文件名不能改，否则找不到已生成的配置，会重新走交互流程。

    /** 配置内容容器：loadServerConfig 时填充，getServerConfig 时读取。 */
    private static Properties prop = new Properties();               //配置内容

    // 私有构造：工具类，不允许 new；配置只在启动时加载一次，之后全局共享。

    /**
     * 初始化配置：无文件则询问输入并落盘，有则加载。
     * 本方法结束后，prop 里一定含有可用的配置（要么用户输入，要么文件内容）。
     * 若交互过程中用户直接回车，则采用提示里括号中的默认值。
     * 配置文件生成在程序运行目录（IDE 里一般是项目根目录）。
     */
    public static void loadServerConfig() {
        // 控制台输入扫描器（交互创建配置时用）
        Scanner sc = new Scanner(System.in);
        // 配置文件的句柄（只判断存在性）
        File file = new File(SERVER_CONFIG_FILE);

        // 分支一：配置文件不存在 → 交互式创建
        if(!file.exists()){
            //没有配置文件：逐项询问，回车用默认值
            LogUtil.serverInfo("未找到服务器config", ServerConfigManager.class.getSimpleName());

            // 控制台逐项询问，每项回车即用默认值
            System.out.println("输入信息");

            // 1. 服务器监听地址：默认 0.0.0.0（所有网卡）
            String serverIP = input(sc,"服务器IP:(默认值0.0.0.0)");
            if (serverIP.isEmpty()) {serverIP = "0.0.0.0";}
            // 2. TCP 报警服务端口：默认 9090
            String serverTcpPort = input(sc,"TCP服务器端口(默认值9090):");
            if (serverTcpPort.isEmpty()) {serverTcpPort = "9090";}
            // 3. HTTP 上报服务端口：默认 8080
            String serverHttpPort = input(sc,"HTTP服务器接口(8080):");
            if (serverHttpPort.isEmpty()) serverHttpPort = "8080";
            // 4. MySQL 地址：默认本机
            String dbIP = input(sc,"MySQL IP(默认值:127.0.0.1):");
            if(dbIP.trim().isEmpty()) dbIP = "127.0.0.1";
            // 5. MySQL 端口：默认 3306
            String dbPort = input(sc,"MySQL Port(3306):");
            if(dbPort.trim().isEmpty()) dbPort = "3306";
            // 6. 数据库用户名：默认 root
            String user = input(sc,"MySQL User(root):");
            if(user.trim().isEmpty()) user = "root";
            // 7. 数据库密码（允许为空）
            String password = input(sc,"MySQL Password:");
            // 8. 数据库名（必须填写正确，否则连接成功也查不到表）
            String dbName = input(sc,"MySQL dbName:");

            // 到这里 8 项配置都拿到了，下面统一写进 Properties
            //写入 Properties，键名与读取时一致
            // 服务器部分
            prop.setProperty("server.ip", serverIP);
            prop.setProperty("server.tcp.port", serverTcpPort);
            prop.setProperty("server.http.port", serverHttpPort);
            // 数据库部分
            prop.setProperty("db.ip",dbIP);
            prop.setProperty("db.port", dbPort);
            prop.setProperty("db.user",user);
            prop.setProperty("db.password", password);
            prop.setProperty("db.name",dbName);

            // 落盘：只调用一次 store，避免文件里出现重复内容
            // FileWriter 默认会覆盖原文件，所以文件里只有一份配置
            try (FileWriter fw = new FileWriter(SERVER_CONFIG_FILE)) {
                //落盘，第二参数是文件头注释
                prop.store(fw,"Server Configuration");
                LogUtil.serverInfo("服务器Config已创建", ServerConfigManager.class.getSimpleName());
            }catch (IOException e){
                // 磁盘不可写、路径无权限等
                LogUtil.serverError("服务器Config创建失败"+e.getMessage(), ServerConfigManager.class.getSimpleName());
            }
        }else {
            // 分支二：文件已存在 → 直接加载
            // 加载后 prop 里的值会覆盖默认值，缺键的项在 getServerConfig 里兜底
            try (FileReader fis = new FileReader(SERVER_CONFIG_FILE)) {
                prop.load(fis);   //读取已有配置
                LogUtil.serverInfo("服务器Config读取成功", ServerConfigManager.class.getSimpleName());
            }catch (IOException e){
                // 文件损坏、格式错误或没有读权限
                LogUtil.serverError("服务器Config读取失败"+e.getMessage(), ServerConfigManager.class.getSimpleName());
            }
        }
    }

    /**
     * 取出配置组装成 ServerConfig，缺项用默认值。
     * 默认值是"兜底"，保证即使配置文件缺键也不会返回 null。
     *
     * <p>默认值与交互创建时的提示默认值保持一致：
     * 服务器 0.0.0.0 / TCP 9090 / HTTP 8080；数据库 127.0.0.1:3306 / root / 空密码。
     *
     * @return 包含服务器和数据库全部参数的配置对象
     */
    public static ServerConfig getServerConfig(){
        // 服务器相关：监听地址、TCP 端口、HTTP 端口
        String ServerIP = prop.getProperty("server.ip","127.0.0.1");
        String ServerTcpPort = prop.getProperty("server.tcp.port","9090");
        String ServerHttpPort = prop.getProperty("server.http.port","8080");

        // 数据库相关（取不到时用默认值兜底）
        String dbIP = prop.getProperty("db.ip","127.0.0.1");
        String dbPort = prop.getProperty("db.port","3306");
        String user = prop.getProperty("db.user","root");
        String password = prop.getProperty("db.password","");
        String dbName = prop.getProperty("db.name","");

        // 组装成配置对象返回（注意构造参数的顺序：ip, tcpPort, httpPort, dbPort, dbIP, dbName, user, password）
        return new ServerConfig(ServerIP,ServerTcpPort,ServerHttpPort,dbPort,dbIP,dbName,user,password);   //参数顺序：ip, dbPort, dbName, user, password
    }

}
