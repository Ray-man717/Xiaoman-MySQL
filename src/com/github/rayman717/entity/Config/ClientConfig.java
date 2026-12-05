package com.github.rayman717.entity.Config;

public class ClientConfig {
    public String serverIp;
    public String tcpPort;
    public ClientConfig(String serverIp, String port) {
        this.serverIp = serverIp;
        this.tcpPort = port;
    }
    public String getServerIp() { return serverIp; }
    public String getTcpPort() { return tcpPort; }
}
