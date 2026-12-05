package com.github.rayman717.entity;

public class ClientConfig {
    public String serverIp;
    public int tcpPort;
    public ClientConfig(String serverIp, int port) {
        this.serverIp = serverIp;
        this.tcpPort = port;
    }
    public String getServerIp() { return serverIp; }
    public int getTcpPort() { return tcpPort; }
}
