package com.github.rayman717.db;

import com.github.rayman717.util.log.LogUtil;
import com.github.rayman717.util.Config.ServerConfigManager;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * 简易数据库连接池。
 *
 * <p>【为什么需要连接池】
 * 每写一条数据就 DriverManager.getConnection()，要经历 TCP 握手、身份认证、
 * 会话初始化，开销远大于一条 INSERT 本身。连接是"长期资源"，
 * 所以预先建好若干条，用的时候"借"、用完"还"。
 *
 * <p>【实现思路】
 * 用一个容量 5 的阻塞队列装 Connection：
 * - getConnection() 从队列 take() 借一条（队列空时会阻塞等待别人还）；
 * - releaseConnection() 把用完的连接 offer() 回队列（还）。
 *
 * <p>注意：这是"最简版"——没有连接有效性检测、没有超时、没有 close()，
 * 生产环境建议换 HikariCP 之类的成熟连接池。
 */
public class ConnectionPool {

    /** 存放空闲连接的阻塞队列（整个进程共享，容量固定为 5）。 */
    public static BlockingQueue<Connection> connectionPool;

    /** 池大小：5 条连接足够本项目的上报频率；连接本身在数据库端也占资源。 */
    private static final int POOL_SIZE = 5;

    /**
     * 初始化连接池：按 POOL_SIZE 循环建立连接并放进队列。
     * 必须在任何服务线程开始工作前调用。
     *
     * @param url      JDBC 连接串
     * @param username 数据库用户名
     * @param password 数据库密码
     */
    public static void initPool(String url,String username,String password){
        // 新建容量 5 的阻塞队列（满了 offer 返回 false，空了 take 会等待）
        connectionPool = new LinkedBlockingQueue<>(POOL_SIZE);
        try {
            // 加载 MySQL 驱动（5.x 版本驱动类名）
            Class.forName("com.mysql.jdbc.Driver");
            // 循环创建 5 条连接，预先放进池里
            for(int i = 0; i < POOL_SIZE; i++){
                // 真正建立一条数据库连接
                Connection conn = DriverManager.getConnection(url, username, password);
                // 放进队列；容量刚好等于创建数，正常不会失败
                if(connectionPool.offer(conn)){
                    LogUtil.serverInfo("连接池接入连接:" + i , ServerConfigManager.class.getSimpleName());
                }else {
                    // 走到这里说明池已满，通常是别处重复还了连接
                    LogUtil.serverError("连接池已满,可能出现泄漏", ServerConfigManager.class.getSimpleName());
                }
            }
        }catch (ClassNotFoundException e){
            // 驱动类不存在：多半是没导 mysql-connector jar
            LogUtil.serverError("数据库驱动异常:"+e.getMessage(),"ConnectionPool");
            e.printStackTrace();
        }catch (SQLException e){
            // 连不上数据库：账号/密码/网络/库名问题；这里只记录，不中断启动
            LogUtil.serverError("数据库连接异常:"+e.getMessage(),"ConnectionPool");
            e.printStackTrace();
        }
    }

    /**
     * 借一条连接：队列空时会一直阻塞，直到有人还回来。
     * 调用方用完必须 releaseConnection()，否则池里的连接会被逐步耗尽。
     *
     * @return 一条可用的数据库连接
     * @throws InterruptedException 等待过程中被中断
     */
    public static Connection getConnection() throws InterruptedException{
        return connectionPool.take();
    }

    /**
     * 归还连接：把用完的连接放回队列。
     * 连接为 null 时什么也不做，避免把 null 塞回池里。
     *
     * @param connection 用完的连接
     */
    public static void releaseConnection(Connection connection){
        if(connection != null){
            // 队列理论上不会满（借出的数量 ≤ 容量），满了说明有泄漏或多还
            if (!connectionPool.offer(connection)){
                LogUtil.serverError("连接池已满,可能出现泄漏", ServerConfigManager.class.getSimpleName());
            }
        }
    }

}
