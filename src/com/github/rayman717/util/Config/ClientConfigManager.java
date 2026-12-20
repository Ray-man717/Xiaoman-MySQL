package com.github.rayman717.util.Config;

import com.github.rayman717.entity.Config.ClientConfig;
import com.github.rayman717.util.log.LogUtil;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.util.Properties;
import java.util.Scanner;

import static com.github.rayman717.util.InputUtil.input;

/**
 * 客户端配置管理器。
 *
 * <p>负责 ClientConfig.properties 的读取与生成：
 * 文件不存在时询问 TCP 服务地址和端口（回车用默认值），生成后写盘；
 * 文件已存在则直接加载。界面连 TCP 服务时通过 getClientConfig() 取用。
 *
 * <p>配置项只有两项：server.tcp.ip（服务端 IP）和 client.tcp.port（TCP 端口）。
 * 键名必须与读取处完全一致，Properties 的键区分大小写。
 *
 * <p>与 ServerConfigManager 的区别：这里是"客户端"程序的配置，
 * 只需要知道连谁；服务端配置还需要数据库信息等。
 */
public class ClientConfigManager {
    private ClientConfigManager() {}

    /** 配置文件名（相对程序运行目录）。 */
    private static final String CLIENT_CONFIG_FILE = "ClientConfig.properties";

    // 说明：本类只关心"连谁"，所以只需要两个键；数据库等配置在服务端。

    /** 配置内容容器：loadClientConfig 时填充，getClientConfig 时读取。 */
    private static Properties prop = new Properties();

    /**
     * 初始化配置：无文件则询问输入并落盘，有则加载。
     * 本方法结束后，prop 里一定有可用的 IP 和端口。
     */
    public static void loadClientConfig() {
        // 控制台输入扫描器
        Scanner sc = new Scanner(System.in);                 // 读控制台输入
        // 配置文件句柄（只判断存在性）
        File file = new File(CLIENT_CONFIG_FILE);            // 配置文件对象

        // 分支一：没有配置文件 → 交互式生成
        // 生成的文件会出现在程序运行目录（不是 src 里）
        if(!file.exists()) {
            // 记录一条应用日志
            LogUtil.info("未找到客户端配置文件",ClientConfigManager.class.getSimpleName());

            System.out.println("输入配置");
            // 1. TCP 服务端地址：默认本机
            String IP  = input(sc,"ServerTcpIP(127.0.0.1):");
            if(IP.isEmpty()){IP = "127.0.0.1";}
            // 2. TCP 端口：默认 9090
            String Port = input(sc,"TcpPort(9090):");
            if(Port.isEmpty()){Port = "9090";}

            // 写入键值（键名与读取时保持一致）
            // server.tcp.ip：服务端地址；client.tcp.port：连接端口
            prop.put("server.tcp.ip",IP);
            prop.put("client.tcp.port",Port);

            // 落盘：只调用一次 store，避免文件里出现重复内容
            try(FileOutputStream fos = new FileOutputStream(file)){
                prop.store(fos,"Client Configuration");
                LogUtil.info("客户端配置文件创建",ClientConfigManager.class.getSimpleName());
            }catch(IOException e){
                // 磁盘不可写、路径无权限等
                LogUtil.error("客户端配置文件创建失败:"+e.getMessage(),ClientConfigManager.class.getSimpleName());
            }
        }else {
            // 分支二：文件已存在 → 直接加载
            // 注意：若配置文件缺键，getClientConfig 里会用默认值兜底
            try (FileReader fis = new FileReader(CLIENT_CONFIG_FILE)) {
                prop.load(fis);   //读取已有配置
                LogUtil.info("客户端Config读取成功", ServerConfigManager.class.getSimpleName());
            }catch (IOException e){
                // 文件损坏、格式错误或没有读权限
                LogUtil.error("客户端Config读取失败"+e.getMessage(), ServerConfigManager.class.getSimpleName());
            }
        }
    }

    /**
     * 取出客户端配置：服务端 IP 和 TCP 端口，缺项用默认值。
     * 典型用法：new Socket(config.serverIp, Integer.parseInt(config.tcpPort))。
     *
     * @return 可直接传给 Socket 构造的配置对象
     */
    public static ClientConfig getClientConfig() {
        // 服务端 IP，默认本机
        String ip = prop.getProperty("server.tcp.ip","127.0.0.1");
        // TCP 端口，默认 9090
        String Port = prop.getProperty("client.tcp.port","9090");
        // 组装成配置对象返回
        return new ClientConfig(ip,Port);
    }
}
