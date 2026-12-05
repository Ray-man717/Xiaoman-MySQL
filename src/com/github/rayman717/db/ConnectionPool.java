package com.github.rayman717.db;

import com.github.rayman717.util.log.LogUtil;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * 简易数据库连接池：固定容量 + 借连接超时 + 有效性检测。
 *
 * <p>相比早期版本的三处关键改动：
 * 1. 借连接不再用 take() 无限等待，改为 poll(超时)，等不到直接抛 SQLException；
 * 2. 初始化失败会置 initialized=false，借连接快速失败，不会把工作线程永久卡死；
 * 3. 借出和归还之前都用 isValid() 校验，坏连接关掉重建，避免池里全是死连接。
 */
public class ConnectionPool {

    /** 池容量：5 条足够当前上报频率；并发上来可调大，注意 MySQL max_connections。 */
    private static final int POOL_SIZE = 5;

    /** 借连接最多等 5 秒，等不到就抛异常，绝不无限阻塞。 */
    private static final long BORROW_TIMEOUT_MS = 5000L;

    /** isValid 检测的超时（秒）。 */
    private static final int VALIDATE_TIMEOUT_S = 2;

    /** 空闲连接队列：整个进程共享，容量固定。 */
    private static final BlockingQueue<Connection> pool = new LinkedBlockingQueue<>(POOL_SIZE);

    /** 建连参数：补建连接时要用，所以存起来。 */
    private static String jdbcUrl;
    private static String dbUser;
    private static String dbPassword;

    /** 初始化是否成功：失败后借连接快速失败，而不是让线程永久阻塞。 */
    private static volatile boolean initialized = false;

    /**
     * 初始化连接池：建 POOL_SIZE 条连接。
     * 部分成功也算可用（能用几条算几条），一条都建不起来则标记失败。
     *
     * @param url      JDBC 连接串
     * @param username 数据库用户名
     * @param password 数据库密码
     */
    public static synchronized void initPool(String url, String username, String password) {
        jdbcUrl = url;
        dbUser = username;
        dbPassword = password;

        // 先关掉旧池里的连接（支持重复初始化）
        Connection old;
        while ((old = pool.poll()) != null) {
            closeQuietly(old);
        }

        try {
            Class.forName("com.mysql.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            LogUtil.serverError("找不到MySQL驱动:" + e.getMessage(), "ConnectionPool");
            initialized = false;
            return;
        }

        for (int i = 0; i < POOL_SIZE; i++) {
            Connection conn = createConnection();
            if (conn == null) {
                break;   // 连不上就停，别硬建
            }
            pool.offer(conn);
        }

        initialized = !pool.isEmpty();
        if (initialized) {
            LogUtil.serverInfo("连接池初始化完成，可用连接:" + pool.size(), "ConnectionPool");
        } else {
            LogUtil.serverError("连接池初始化失败，当前无可用连接", "ConnectionPool");
        }
    }

    /**
     * 借一条连接。
     *
     * @throws SQLException         池未初始化、等待超时、借到的连接失效且重建失败
     * @throws InterruptedException 等待时线程被中断
     */
    public static Connection getConnection() throws SQLException, InterruptedException {
        if (!initialized) {
            throw new SQLException("连接池未初始化（数据库不可用），拒绝借出连接");
        }

        Connection conn = pool.poll(BORROW_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        if (conn == null) {
            throw new SQLException("获取数据库连接超时（" + BORROW_TIMEOUT_MS + "ms），池已耗尽");
        }
        if (isValid(conn)) {
            return conn;
        }
        // 连接已失效（MySQL 空闲超时断开等）：关掉补一条新的
        closeQuietly(conn);
        Connection fresh = createConnection();
        if (fresh == null) {
            throw new SQLException("借到的连接已失效，且重建失败");
        }
        return fresh;
    }

    /** 归还连接：有效的放回池；失效的关掉并尝试补建一条，保证池容量不缩水。 */
    public static void releaseConnection(Connection conn) {
        if (conn == null) {
            return;
        }
        if (isValid(conn)) {
            if (!pool.offer(conn)) {
                closeQuietly(conn);   // 池满（重复归还），直接关掉
            }
            return;
        }
        closeQuietly(conn);
        Connection fresh = createConnection();
        if (fresh != null && !pool.offer(fresh)) {
            closeQuietly(fresh);
        }
    }

    /** 当前可用连接数（调试用）。 */
    public static int available() {
        return pool.size();
    }

    private static Connection createConnection() {
        try {
            return DriverManager.getConnection(jdbcUrl, dbUser, dbPassword);
        } catch (SQLException e) {
            LogUtil.serverError("连接池建连失败:" + e.getMessage(), "ConnectionPool");
            return null;
        }
    }

    private static boolean isValid(Connection conn) {
        try {
            return conn != null && !conn.isClosed() && conn.isValid(VALIDATE_TIMEOUT_S);
        } catch (SQLException e) {
            return false;
        }
    }

    private static void closeQuietly(Connection conn) {
        try {
            if (conn != null) {
                conn.close();
            }
        } catch (SQLException ignored) {
        }
    }

    private ConnectionPool() {}
}
