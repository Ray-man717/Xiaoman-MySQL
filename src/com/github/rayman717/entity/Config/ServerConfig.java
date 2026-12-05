package com.github.rayman717.entity.Config;

/** 数据库连接配置实体，装连接参数。 */
public class ServerConfig {
    public String serverIP;      //TCP服务器 IP
    public String serverTcpPort;
    public String serverHttpPort;
    public String dbPort;     //端口（SqlUtil 里写死 3306，暂未生效）
    public String dbIP;
    public String dbName;    //数据库名
    public String user;      //用户名
    public String password;  //密码

    /** 全参构造：注入连接参数。 */
    public ServerConfig(String serverIP, String ServerTcpPost, String ServerHttpPost,
                        String dbPort, String dbIP,
                        String dbName, String user, String password) {
        this.serverIP = serverIP;
        this.serverTcpPort = ServerTcpPost;
        this.serverHttpPort = ServerHttpPost;
        this.dbPort = dbPort;
        this.dbIP = dbIP;
        this.dbName = dbName;
        this.user = user;
        this.password = password;
    }

    public String getServerIP() {return serverIP;}
    public String getServerTcpPort() {return serverTcpPort;}
    public String getServerHttpPort() {return serverHttpPort;}
    public String getDbIP(){return dbIP;}
    public String getDbPort() {return dbPort;}
    public String getDbName() {return dbName;}
    public String getUser() {return user;}
    public String getPassword() {return password;}
}
