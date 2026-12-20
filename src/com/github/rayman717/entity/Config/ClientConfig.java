package com.github.rayman717.entity.Config;

/**
 * 客户端配置实体。
 * <p>
 * 只装两项：服务端 TCP 的 IP 和端口。
 * 由 ClientConfigManager 组装，界面连接 TCP 服务时取用。
 */
public class ClientConfig {
    /** 服务端 IP（如 127.0.0.1） */
    public String serverIp;
    /** 服务端 TCP 端口（如 9090） */
    public String tcpPort;

    /** 构造：注入 IP 和端口。 */
    public ClientConfig(String serverIp, String port) {
        this.serverIp = serverIp;   //保存 IP
        this.tcpPort = port;        //保存端口
    }
    /** 取服务端 IP。 */
    public String getServerIp() { return serverIp; }
    /** 取 TCP 端口。 */
    public String getTcpPort() { return tcpPort; }
}
