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
 *
 * <p>【工作模型】
 * 用一个容量固定的阻塞队列装空闲连接：
 * - 借：从队列 poll(5 秒)，取到的连接先 isValid 校验，坏了就关掉补一条新的；
 * - 还：有效连接 offer 回队列；无效连接关掉并补建一条，保证池容量不缩水。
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

    /** JDBC 连接串：补建连接时要用，initPool 时记下来。 */
    private static String jdbcUrl;
    /** 数据库用户名：补建连接时要用。 */
    private static String dbUser;
    /** 数据库密码：补建连接时要用。 */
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
        // 1. 记下建连参数：后面借出坏连接、补建新连接时要用
        jdbcUrl = url;          // 连接串
        dbUser = username;      // 用户名
        dbPassword = password;  // 密码

        // 2. 先关掉旧池里的连接（支持重复初始化，避免旧连接泄漏）
        Connection old;                                  // 临时变量：取出的旧连接
        // poll() 逐条取出并关闭，队列空了返回 null 循环结束
        while ((old = pool.poll()) != null) {
            closeQuietly(old);                           // 关闭旧连接
        }

        // 3. 加载 MySQL 驱动（5.x 驱动类名）；失败就直接标记不可用
        try {
            Class.forName("com.mysql.jdbc.Driver");      // 反射加载驱动
        } catch (ClassNotFoundException e) {
            // 驱动类不存在：记录日志，标记初始化失败并返回
            LogUtil.serverError("找不到MySQL驱动:" + e.getMessage(), "ConnectionPool");
            initialized = false;                         // 标记不可用
            return;                                      // 提前结束
        }

        // 4. 循环建连接：连不上就停，别硬建（最多建 POOL_SIZE 条）
        for (int i = 0; i < POOL_SIZE; i++) {
            // 新建一条连接（失败返回 null）
            Connection conn = createConnection();
            if (conn == null) {
                break;   // 连不上就停，别硬建
            }
            // 放进空闲队列（容量正好等于最多创建数，不会满）
            pool.offer(conn);
        }

        // 5. 至少有一条可用才算初始化成功
        initialized = !pool.isEmpty();                   // 队列非空即成功
        if (initialized) {
            // 成功：记录当前可用连接数
            LogUtil.serverInfo("连接池初始化完成，可用连接:" + pool.size(), "ConnectionPool");
        } else {
            // 失败：一条都没建出来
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
        // 池不可用：直接失败，让调用方立刻知道，而不是卡在这里
        if (!initialized) {
            throw new SQLException("连接池未初始化（数据库不可用），拒绝借出连接");
        }

        // 从队列取一条空闲连接，最多等 5 秒；等不到返回 null
        Connection conn = pool.poll(BORROW_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        if (conn == null) {
            // 等满了还没人还连接：抛异常让上层处理
            throw new SQLException("获取数据库连接超时（" + BORROW_TIMEOUT_MS + "ms），池已耗尽");
        }
        // 连接还活着：直接借出去
        if (isValid(conn)) {
            return conn;
        }
        // 连接已失效（MySQL 空闲超时断开等）：关掉补一条新的
        closeQuietly(conn);                              // 关掉失效连接
        // 重建一条连接
        Connection fresh = createConnection();           // 补建连接
        if (fresh == null) {
            // 重建也失败：告诉调用方
            throw new SQLException("借到的连接已失效，且重建失败");
        }
        // 返回新连接（池里少了一条，由调用方归还时补回）
        return fresh;                                    // 返回新连接
    }

    /** 归还连接：有效的放回池；失效的关掉并尝试补建一条，保证池容量不缩水。 */
    public static void releaseConnection(Connection conn) {
        // 借到 null 的调用方也会走 finally，这里直接忽略
        if (conn == null) {
            return;                                      // 没借到过连接，直接忽略
        }
        // 连接还有效：放回队列
        if (isValid(conn)) {
            if (!pool.offer(conn)) {
                closeQuietly(conn);   // 池满（重复归还），直接关掉
            }
            return;
        }
        // 已经失效：关掉，并补建一条放回池里
        closeQuietly(conn);                              // 关掉失效连接
        // 补建连接
        Connection fresh = createConnection();
        // 补建成功才放回；池满（同一时刻有人还了）就关掉，避免泄漏
        if (fresh != null && !pool.offer(fresh)) {
            closeQuietly(fresh);
        }
    }

    /** 当前可用连接数（调试用）。 */
    public static int available() {
        // 队列长度就是当前空闲连接数
        return pool.size();                              // 队列长度即空闲数
    }

    /** 真正新建一条连接；失败返回 null（错误已记日志）。 */
    private static Connection createConnection() {
        try {
            // 用 initPool 记下的参数建连
            return DriverManager.getConnection(jdbcUrl, dbUser, dbPassword);
        } catch (SQLException e) {
            // 建连失败：记录原因并返回 null
            LogUtil.serverError("连接池建连失败:" + e.getMessage(), "ConnectionPool");
            return null;                                 // 返回 null 表示失败
        }
    }

    /** 判断连接是否可用：null / 已关闭 / isValid 超时都算不可用。 */
    private static boolean isValid(Connection conn) {
        try {
            // 三个条件都满足才算有效
            return conn != null && !conn.isClosed() && conn.isValid(VALIDATE_TIMEOUT_S);
        } catch (SQLException e) {
            // 校验本身抛异常：当作不可用处理
            return false;                                // 当作不可用
        }
    }

    /** 悄悄关闭连接：关闭时的异常忽略，避免干扰主流程。 */
    private static void closeQuietly(Connection conn) {
        try {
            // 非空才关闭
            if (conn != null) {
                conn.close();                            // 关闭连接
            }
        } catch (SQLException ignored) {
            // 关闭失败没有补救手段，直接忽略
        }
    }

    /** 私有构造：工具类不允许 new。 */
    private ConnectionPool() {}
}
