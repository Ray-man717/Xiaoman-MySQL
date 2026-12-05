package com.github.rayman717.db;

import com.github.rayman717.util.log.LogUtil;
import com.github.rayman717.util.Config.ServerConfigManager;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class ConnectionPool {
    public static BlockingQueue<Connection> connectionPool;
    private static final int POOL_SIZE = 5;

    public static void initPool(String url,String username,String password){
        connectionPool = new LinkedBlockingQueue<>(POOL_SIZE);
        try {
            Class.forName("com.mysql.jdbc.Driver");
            for(int i = 0; i < POOL_SIZE; i++){
                Connection conn = DriverManager.getConnection(url, username, password);
                if(connectionPool.offer(conn)){
                    LogUtil.serverInfo("连接池接入连接:" + i , ServerConfigManager.class.getSimpleName());
                }else {
                    LogUtil.serverError("连接池已满,可能出现泄漏", ServerConfigManager.class.getSimpleName());
                }
            }
        }catch (ClassNotFoundException e){
            LogUtil.serverError("数据库驱动异常:"+e.getMessage(),"ConnectionPool");
            e.printStackTrace();
        }catch (SQLException e){
            LogUtil.serverError("数据库连接异常:"+e.getMessage(),"ConnectionPool");
            e.printStackTrace();
        }
    }
    public static Connection getConnection() throws InterruptedException{
        return connectionPool.take();
    }
    public static void releaseConnection(Connection connection){
        if(connection != null){
            if (!connectionPool.offer(connection)){
                LogUtil.serverError("连接池已满,可能出现泄漏", ServerConfigManager.class.getSimpleName());
            }
        }
    }

}
