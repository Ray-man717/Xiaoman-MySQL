package com.github.rayman717.db;

import com.github.rayman717.entity.*;
import com.github.rayman717.entity.Config.ServerConfig;
import com.github.rayman717.enums.ActivityState;
import com.github.rayman717.enums.VisionState;
import com.github.rayman717.util.log.LogUtil;

import java.sql.*;

/**
 * 数据库操作工具类（DAO + 建表 + 遗留方法）。
 *
 * <p>目前包含以下方法：
 * 1. {@link #saveActivityLog(ActivityLog)}：活动数据写入 activity_log 表（/api/report 用）；
 * 2. {@link #saveEvents(Events)}：事件记录写入 events 表（/api/event 用）；
 * 3. {@link #saveMedication(Medication)}：用药记录写入 medication 表（/api/medication 用）；
 * 4. {@link #saveVision(Vision)}：视觉结果写入 vision_log 表（/api/vision 用）；
 * 5. {@link #saveCode(Code)}：配对验证码写入 device_code 表（/api/code 用）；
 * 6. {@link #createTable(Connection)}：建表语句（ems / user，早期设计，主流程未调用，已弃用）；
 * 7. {@link #getConnection(ServerConfig)} / {@link #Info(ServerConfig)}：单连接时代的遗留代码。
 *
 * <p>写库流程：从 ConnectionPool 借连接 → PreparedStatement 填参数 →
 * 执行 INSERT → 关闭语句 → finally 把连接还回池。
 */
public class DbUtil {

    /** 早期版本保存下来的配置（旧版用，新代码直接传参，不再使用该字段）。 */
    public ServerConfig config;   //数据库连接配置（旧版用）

    /** 旧版：保存配置（已弃用，现改为静态方法直接传参）。 */
    @Deprecated
    public void Info(ServerConfig config){
        this.config = config;
    }

    /**
     * 建立一条独立的数据库连接（早期版本用，现已改为 private，仅作参考）。
     * 新代码请使用 ConnectionPool，不要每次新建连接。
     *
     * @param config 数据库配置
     * @return 建好的连接；失败返回 null
     */
    @Deprecated
    private static Connection getConnection(ServerConfig config){
        // 连接先置空，失败时返回 null
        Connection conn = null;
        try{
            // 加载 MySQL 驱动（5.x 驱动类名）
            Class.forName("com.mysql.jdbc.Driver");

            // 拼 JDBC 连接串：主机用 config.serverIP、端口用 config.dbPort、库名用 config.dbName；关闭 SSL、UTF-8 编码
            String url = "jdbc:mysql://" + config.serverIP + ":"  + config.dbPort + "/" + config.dbName + "?useSSL=false&characterEncoding=utf8";   //连接串：不开 SSL，UTF-8 编码，端口取配置 db.port

            // 用账号密码真正建立连接
            conn = DriverManager.getConnection(url, config.user, config.password);

            LogUtil.serverInfo("数据库连接成功", "SqlUtil");

        }catch (ClassNotFoundException e){
            // 驱动类不在 classpath：通常是没导 mysql-connector jar
            LogUtil.serverError("找不到MySQL驱动，请检查是否导入了jar包", "SqlUtil");
            e.printStackTrace();
        }catch (SQLException e){
            // 账号/密码/网络/库名错误都会走到这里
            LogUtil.serverError("数据库连接失败: " + e.getMessage(), "SqlUtil_");
            e.printStackTrace();
        }

        // 返回连接（如果是失败，这里会是 null，调用它的地方要记得判空）
        return conn;
    }

    /**
     * 把一条 K10 上报数据写进 activity_log 表。
     *
     * <p>八个字段对应表里八列：设备号、人数、活动量、闲置分钟、温度、湿度、光照、状态。
     * 连接从连接池借，用完必须在 finally 里归还，否则池会被耗尽。
     *
     * @param log 解析好的上报数据
     */
    public static void saveActivityLog(ActivityLog log) {
        // INSERT 语句：8 个 ? 是占位符，等下按顺序填参
        String sqlActivityLog = "INSERT INTO activity_log (device_id,person,active,idle_minutes,temp,humi,lux,state) VALUES (?,?,?,?,?,?,?,?);";


        // 连接先置空，便于 finally 判断是否借到了
        Connection conn = null;
        try {
            // 从连接池借一条连接（池空时会阻塞等待）
            conn = ConnectionPool.getConnection();
            // try-with-resources 保证语句对象自动关闭
            try(PreparedStatement ps = conn.prepareStatement(sqlActivityLog)){
                // 按列顺序逐个填参数（索引从 1 开始）
                ps.setString(1, log.device_id);      // 设备号
                ps.setInt(2, log.person);            // 人数
                ps.setInt(3, log.active);            // 活动量
                ps.setInt(4, log.idle_minutes);      // 闲置分钟
                ps.setDouble(5, log.temp);           // 温度
                ps.setDouble(6, log.humi);           // 湿度
                ps.setInt(7, log.lux);               // 光照
                // 把状态字符串转成枚举，再取库里的规范值写入
                ActivityState stateEnums = ActivityState.fromString(log.state);
                ps.setString(8, stateEnums.getDbValue());
                // 执行插入，返回影响行数（当前未使用，留作调试）
                int rows = ps.executeUpdate();   //影响行数（暂未使用）
                LogUtil.serverInfo("数据上传成功", "SqlUtil_SaveActivityLog");
            }catch (SQLException e){
                // 语句执行失败（表不存在、字段不匹配、数据超长等）
                LogUtil.serverError("上传失败：" + e.getMessage(), "SqlUtil_SaveActivityLog");
            }

        }catch (SQLException e) {
            // 借连接失败：池未初始化 / 等待超时 / 连接失效且重建失败
            LogUtil.serverError("获取数据库连接失败：" + e.getMessage(), "SqlUtil_SaveActivityLog");
        }catch (InterruptedException e) {
            // 等连接时线程被中断：恢复中断标记，避免把中断吞掉
            Thread.currentThread().interrupt();
            LogUtil.serverError("提取连接池异常:" + e.getMessage(), "SqlUtil_SaveActivityLog");
        }finally {
            // 无论成功失败都要把连接还回池，否则连接会越来越少
            ConnectionPool.releaseConnection(conn);
        }
    }

    /**
     * 把一条用药记录写进 medication 表。
     *
     * <p>只写 3 列：设备号、计划时间（字符串）、是否已服用；
     * 连接从连接池借，用完在 finally 归还。
     *
     * @param medication 用药记录
     */
    public static void saveMedication(Medication medication) {
        // INSERT 语句：3 个占位符，对应 device_id、plan_time、taken
        String sqlLog = "INSERT INTO medication (device_id,plan_time,taken) VALUES (?,?,?);";


        // 连接先置空，便于 finally 判断是否借到了
        Connection conn = null;
        try {
            // 从连接池借一条连接（池空时会阻塞等待）
            conn = ConnectionPool.getConnection();
            // try-with-resources 保证语句对象自动关闭
            try(PreparedStatement ps = conn.prepareStatement(sqlLog)){
                // 按列顺序逐个填参数（索引从 1 开始）
                ps.setString(1, medication.device_id);   // 设备号
                ps.setString(2, medication.plan_time);   // 计划时间
                ps.setInt(3, medication.taken);          // 1=已服用
                // 执行插入，返回影响行数（当前未使用，留作调试）
                int rows = ps.executeUpdate();   //影响行数（暂未使用）
                LogUtil.serverInfo("数据上传成功", "SqlUtil_SaveActivityLog");
            }catch (SQLException e){
                // 语句执行失败（表不存在、字段不匹配、数据超长等）
                LogUtil.serverError("上传失败：" + e.getMessage(), "SqlUtil_SaveActivityLog");
            }

        }catch (SQLException e) {
            // 借连接失败：池未初始化 / 等待超时 / 连接失效且重建失败
            LogUtil.serverError("获取数据库连接失败：" + e.getMessage(), "SqlUtil_SaveActivityLog");
        }catch (InterruptedException e) {
            // 等连接时线程被中断：恢复中断标记，避免把中断吞掉
            Thread.currentThread().interrupt();
            LogUtil.serverError("提取连接池异常:" + e.getMessage(), "SqlUtil_SaveActivityLog");
        }finally {
            // 无论成功失败都要把连接还回池，否则连接会越来越少
            ConnectionPool.releaseConnection(conn);
        }
    }

    /**
     * 把一条视觉识别结果写进 vision_log 表。
     *
     * <p>写 4 列：设备号、姿态（枚举库值）、置信度、来源；
     * 姿态字符串会先用 VisionState.fromString 归一化，认不出的按 stand_ing 存。
     * 连接从连接池借，用完在 finally 归还。
     *
     * @param vision 视觉识别结果
     */
    public static void saveVision(Vision vision) {
        // INSERT 语句：4 个占位符，对应 device_id、state、confidence、source
        String sqlLog = "INSERT INTO vision_log (device_id,state,confidence,source) VALUES (?,?,?,?);";


        // 连接先置空，便于 finally 判断是否借到了
        Connection conn = null;
        try {
            // 从连接池借一条连接（池空时会阻塞等待）
            conn = ConnectionPool.getConnection();
            // try-with-resources 保证语句对象自动关闭
            try(PreparedStatement ps = conn.prepareStatement(sqlLog)){
                // 按列顺序逐个填参数（索引从 1 开始）
                ps.setString(1, vision.device_id);   // 设备号
                // 把姿态字符串转成枚举，再取库里的规范值写入
                VisionState  stateEnums = VisionState.fromString(vision.state);   // 姿态枚举
                ps.setString(2, stateEnums.getState());   // 姿态库值
                ps.setDouble(3, vision.confidence);       // 置信度
                ps.setString(4, vision.source);           // 来源
                // 执行插入，返回影响行数（当前未使用，留作调试）
                int rows = ps.executeUpdate();   //影响行数（暂未使用）
                LogUtil.serverInfo("数据上传成功", "SqlUtil_SaveActivityLog");
            }catch (SQLException e){
                // 语句执行失败（表不存在、字段不匹配、数据超长等）
                LogUtil.serverError("上传失败：" + e.getMessage(), "SqlUtil_SaveActivityLog");
            }

        }catch (SQLException e) {
            // 借连接失败：池未初始化 / 等待超时 / 连接失效且重建失败
            LogUtil.serverError("获取数据库连接失败：" + e.getMessage(), "SqlUtil_SaveActivityLog");
        }catch (InterruptedException e) {
            // 等连接时线程被中断：恢复中断标记，避免把中断吞掉
            Thread.currentThread().interrupt();
            LogUtil.serverError("提取连接池异常:" + e.getMessage(), "SqlUtil_SaveActivityLog");
        }finally {
            // 无论成功失败都要把连接还回池，否则连接会越来越少
            ConnectionPool.releaseConnection(conn);
        }
    }

    /**
     * 把一条配对验证码写进 device_code 表。
     *
     * <p>写 4 列：设备号、验证码、是否已用、过期时间；
     * 连接从连接池借，用完在 finally 归还。
     *
     * @param code 配对验证码记录
     */
    public static void saveCode(Code code) {
        // INSERT 语句：4 个占位符，对应 device_id、code、used、expires_at
        String sqlLog = "INSERT INTO device_code (device_id,code,used,expires_at) VALUES (?,?,?,?);";

        // 连接先置空，便于 finally 判断是否借到了
        Connection conn = null;
        try {
            // 从连接池借一条连接（池空时会阻塞等待）
            conn = ConnectionPool.getConnection();
            // try-with-resources 保证语句对象自动关闭
            try(PreparedStatement ps = conn.prepareStatement(sqlLog)){
                // 按列顺序逐个填参数（索引从 1 开始）
                ps.setString(1, code.device_id);   // 设备号
                ps.setString(2, code.code);        // 验证码
                ps.setInt(3, code.used);           // 是否已用
                ps.setString(4, code.expires_at);  // 过期时间
                // 执行插入，返回影响行数（当前未使用，留作调试）
                int rows = ps.executeUpdate();   //影响行数（暂未使用）
                LogUtil.serverInfo("数据上传成功", "SqlUtil_SaveActivityLog");
            }catch (SQLException e){
                // 语句执行失败（表不存在、字段不匹配、数据超长等）
                LogUtil.serverError("上传失败：" + e.getMessage(), "SqlUtil_SaveActivityLog");
            }

        }catch (SQLException e) {
            // 借连接失败：池未初始化 / 等待超时 / 连接失效且重建失败
            LogUtil.serverError("获取数据库连接失败：" + e.getMessage(), "SqlUtil_SaveActivityLog");
        }catch (InterruptedException e) {
            // 等连接时线程被中断：恢复中断标记，避免把中断吞掉
            Thread.currentThread().interrupt();
            LogUtil.serverError("提取连接池异常:" + e.getMessage(), "SqlUtil_SaveActivityLog");
        }finally {
            // 无论成功失败都要把连接还回池，否则连接会越来越少
            ConnectionPool.releaseConnection(conn);
        }
    }

    /**
     * 把一条事件记录写进 events 表。
     *
     * <p>只写入 4 列：设备号、类型（库值）、级别（取枚举里的 level）、详情；
     * 处理状态与时间列不在插入语句里，由表默认值处理。
     * 连接从连接池借，用完在 finally 归还。
     *
     * @param events 事件对象（type 不能为 null，否则取 getDbValue 时会 NPE）
     */
    public static void saveEvents(Events events) {
        // INSERT 语句：4 个占位符，按顺序填参
        String sqlEvents = "INSERT INTO events (device_id, type, level, detail) VALUES (?,?,?,?);";
        // 连接先置空，便于 finally 判断是否借到了
        Connection conn = null;
        try {
            // 从连接池借一条连接
            conn = ConnectionPool.getConnection();
            // try-with-resources 自动关闭语句对象
            try (PreparedStatement ps = conn.prepareStatement(sqlEvents)) {
                // 按列顺序填参数
                ps.setString(1, events.device_id);                // 设备号
                ps.setString(2, events.type.getDbValue());        // 类型库值
                ps.setInt(3, events.type.getLevel());             // 级别
                ps.setString(4, events.detail);                   // 详情
                // 执行插入，返回影响行数（当前未使用）
                int rows = ps.executeUpdate();   //影响行数（暂未使用）
                LogUtil.serverInfo("Events上传", "SqlUtil_SaveEvents");
            } catch (SQLException e) {
                // 语句执行失败（表不存在、字段不匹配等）
                LogUtil.serverError("Event上传失败:"+e.getMessage(), "SqlUtil_SaveEvents");
            }
        } catch (SQLException e) {
            // 借连接失败：池未初始化 / 等待超时 / 连接失效且重建失败
            LogUtil.serverError("获取数据库连接失败：" + e.getMessage(), "SqlUtil_SaveActivityLog");
        } catch (InterruptedException e) {
            // 等连接时线程被中断：恢复中断标记，避免把中断吞掉
            Thread.currentThread().interrupt();
            LogUtil.serverError("提取连接池异常:" + e.getMessage(), "SqlUtil_SaveActivityLog");
        } finally {
            // 无论成功失败都要把连接还回池，否则连接会越来越少
            ConnectionPool.releaseConnection(conn);
        }
    }


    /**
     * 建表：ems 表（当前未执行）和 user 表。
     * 注意：主流程没有调用本方法，表需要提前在数据库里建好，
     * 或者写一个初始化入口手动调用一次本方法。
     */
    @Deprecated
    public static void createTable(Connection con) {
        //创建表方法
        //ems 表：采集数据（id/光照/温度/湿度/时间），注意下面只执行了 user 表
        String ems = "CREATE TABLE ems" + "(" +
                "id INT PRIMARY KEY AUTO_INCREMENT" + "," +   //自增主键
                "ALI DOUBLE NOT NULL DEFAULT 0" + "," +       //光照强度，默认 0
                "Temp DOUBLE NOT NULL DEFAULT 0" + "," +      //温度，默认 0
                "Humidity DOUBLE NOT NULL DEFAULT 0" + "," +//湿度，默认 0
                "Time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP" + ")";   //记录时间
        //user 表：账号密码
        String user = "CREATE TABLE user" + "(" +
                "id INT PRIMARY KEY AUTO_INCREMENT" + "," +
                "User CHAR(255) NOT NULL DEFAULT 0 " + "," +
                "Password CHAR(255) NOT NULL " + ")" ;
        try {
            // 创建语句对象
            Statement stmt = con.createStatement();
            // 只执行了 user 表，ems 表语句未执行（历史遗留）
            stmt.executeUpdate(user);//执行动态SQL语句
            LogUtil.info("建表完成", DbUtil.class.getSimpleName()+"_CreateTable");
            stmt.close();//释放内存与资源
        }catch(SQLException e){
            // 表已存在或语法错误会走到这里
            LogUtil.error("建表失败:"+e.getMessage(), DbUtil.class.getSimpleName()+"_CreateTable");
            e.printStackTrace();
        }
    }

}
