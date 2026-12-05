package com.github.rayman717.entity.Config;

/**
 * 服务端配置实体。
 * <p>
 * 集中保存服务端运行需要的全部参数：
 * 监听地址、TCP 端口、HTTP 端口，以及 MySQL 的地址、端口、库名、账号、密码。
 * 由 ServerConfigManager 从 ServerConfig.properties 读出后组装。
 *
 * <p>注意：字段是 public 的，方便直接取值；同时也提供了 getter，两种方式都能用。
 */
public class ServerConfig {

    /** TCP 服务监听地址（0.0.0.0 表示所有网卡） */
    public String serverIP;      //TCP服务器 IP

    /** TCP 报警服务端口 */
    public String serverTcpPort;

    /** HTTP 上报服务端口 */
    public String serverHttpPort;

    /** MySQL 端口 */
    public String dbPort;     //端口（SqlUtil 里写死 3306，暂未生效）

    /** MySQL 服务器地址 */
    public String dbIP;

    /** 数据库名 */
    public String dbName;    //数据库名

    /** 数据库用户名 */
    public String user;      //用户名

    /** 数据库密码 */
    public String password;  //密码

    /** 全参构造：注入连接参数。 */
    public ServerConfig(String serverIP, String ServerTcpPost, String ServerHttpPost,
                        String dbPort, String dbIP,
                        String dbName, String user, String password) {
        // 保存服务器相关参数
        this.serverIP = serverIP;
        this.serverTcpPort = ServerTcpPost;
        this.serverHttpPort = ServerHttpPost;
        // 保存数据库相关参数
        this.dbPort = dbPort;
        this.dbIP = dbIP;
        this.dbName = dbName;
        this.user = user;
        this.password = password;
    }

    // 以下 getter 与上面的 public 字段重复，保留是为了兼容旧代码的调用方式
    /** 取 TCP 服务地址。 */
    public String getServerIP() {return serverIP;}
    /** 取 TCP 服务端口。 */
    public String getServerTcpPort() {return serverTcpPort;}
    /** 取 HTTP 服务端口。 */
    public String getServerHttpPort() {return serverHttpPort;}
    /** 取 MySQL 地址。 */
    public String getDbIP(){return dbIP;}
    /** 取 MySQL 端口。 */
    public String getDbPort() {return dbPort;}
    /** 取数据库名。 */
    public String getDbName() {return dbName;}
    /** 取数据库用户名。 */
    public String getUser() {return user;}
    /** 取数据库密码。 */
    public String getPassword() {return password;}
}
