# JDBC 使用手册（卷二：核心 API）

> 这一卷把 JDBC 的日常操作讲全：查询、增删改、批量、事务、元数据、分页。
> 每一段都是可以直接抄进项目的写法。

---

## 目录

1. [Statement 与 SQL 注入](#1-statement-与-sql-注入)
2. [PreparedStatement 详解](#2-preparedstatement-详解)
3. [ResultSet 读取数据](#3-resultset-读取数据)
4. [增删改](#4-增删改)
5. [获取自增主键](#5-获取自增主键)
6. [批量操作](#6-批量操作)
7. [事务](#7-事务)
8. [元数据](#8-元数据)
9. [分页查询](#9-分页查询)
10. [本卷小结与练习](#10-本卷小结与练习)

---

## 1. Statement 与 SQL 注入

### 1.1 Statement 的用法

```java
Statement st = con.createStatement();
ResultSet rs = st.executeQuery("SELECT * FROM device_record");
int rows = st.executeUpdate("UPDATE device_record SET temp = 0");
```

`Statement` 适合「SQL 里没有参数」的场景，比如固定查询、建表。

### 1.2 为什么不能用 Statement 拼参数

```java
String device = "sensor-01' OR '1'='1";
String sql = "SELECT * FROM device_record WHERE device = '" + device + "'";
// 实际执行：SELECT * FROM device_record WHERE device = 'sensor-01' OR '1'='1'
// 结果：整张表都被查出来了
```

这就是 **SQL 注入**：用户输入被当成 SQL 的一部分。

更危险的是删除：

```java
String id = "1 OR 1=1";
String sql = "DELETE FROM device_record WHERE id = " + id;
// 结果：整张表被删光
```

### 1.3 对比

| | Statement | PreparedStatement |
| --- | --- | --- |
| 参数 | 字符串拼接 | `?` 占位符 + `setXxx` |
| 注入风险 | 有 | 无 |
| 性能 | 每次解析 SQL | 预编译可复用 |
| 推荐 | 无参数时可用 | 默认用它 |

**结论：只要 SQL 里有参数，就必须用 `PreparedStatement`。**

---

## 2. PreparedStatement 详解

### 2.1 基本用法

```java
String sql = "SELECT id, device, temp FROM device_record WHERE device = ? AND temp > ?";
try (PreparedStatement ps = con.prepareStatement(sql)) {
    ps.setString(1, "sensor-01");   // 第 1 个 ?
    ps.setDouble(2, 20.0);          // 第 2 个 ?
    try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
            // ...
        }
    }
}
```

占位符按顺序编号，从 1 开始。

### 2.2 常用 set 方法

| 方法 | 对应类型 |
| --- | --- |
| `setInt(i, v)` | `INT` |
| `setLong(i, v)` | `BIGINT` |
| `setDouble(i, v)` | `DOUBLE` |
| `setString(i, v)` | `VARCHAR` / `CHAR` |
| `setBoolean(i, v)` | `BIT` / `BOOLEAN` |
| `setTimestamp(i, v)` | `DATETIME` |
| `setDate(i, v)` | `DATE` |
| `setObject(i, v)` | 任意类型（自动判断） |
| `setNull(i, Types.xxx)` | 显式设置 NULL |

```java
ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
ps.setObject(2, null);
ps.setNull(3, Types.VARCHAR);
```

### 2.3 SQL 语句怎么写

```java
// 查询
"SELECT * FROM device_record WHERE id = ?"

// 插入
"INSERT INTO device_record (device, temp) VALUES (?, ?)"

// 更新
"UPDATE device_record SET temp = ? WHERE id = ?"

// 删除
"DELETE FROM device_record WHERE id = ?"

// LIKE 模糊查询（注意 % 拼在参数值里，不是 SQL 里）
"SELECT * FROM device_record WHERE device LIKE ?"
ps.setString(1, "%sensor%");
```

**注意**：表名、列名不能用 `?`，只能拼接（但要确保是代码里的常量，不是用户输入）。

---

## 3. ResultSet 读取数据

### 3.1 遍历

```java
try (ResultSet rs = ps.executeQuery()) {
    while (rs.next()) {
        int id = rs.getInt("id");
        String device = rs.getString("device");
        double temp = rs.getDouble("temp");
        Timestamp time = rs.getTimestamp("created_at");
        System.out.println(id + " " + device + " " + temp + " " + time);
    }
}
```

`rs.next()` 的作用：

- 第一次调用：游标移到第一行，返回 true；
- 继续调用：移到下一行；
- 没有更多行：返回 false。

### 3.2 按列名还是按下标

| 写法 | 优点 | 缺点 |
| --- | --- | --- |
| `rs.getString("device")` | 可读性好，改列顺序不受影响 | 稍慢（要查列名） |
| `rs.getString(2)` | 快 | 列顺序变了就错 |

**推荐按列名**，除非是超大结果集追求性能。

### 3.3 取值时的坑

| 坑 | 说明 | 处理 |
| --- | --- | --- |
| 列不存在 | 抛 `SQLException` | 列名写错，先 `SELECT` 确认 |
| 值为 NULL | `getInt` 返回 0，`getString` 返回 null | 用 `rs.wasNull()` 判断 |
| 类型不匹配 | `getInt` 取字符串会尝试转换 | 用 `getObject` 更灵活 |
| 重复列名 | JOIN 后两列同名 | 用别名 `AS` |

判断 NULL：

```java
int temp = rs.getInt("temp");
if (rs.wasNull()) {
    // 这一列是 NULL，不是 0
}
```

### 3.4 只查一次结果

```java
if (rs.next()) {
    // 只取第一行
    String device = rs.getString("device");
}
```

统计类查询（`COUNT`、`MAX`）用这个写法。

---

## 4. 增删改

### 4.1 INSERT

```java
String sql = "INSERT INTO device_record (device, temp) VALUES (?, ?)";
try (Connection con = DbConfig.getConnection();
     PreparedStatement ps = con.prepareStatement(sql)) {
    ps.setString(1, "sensor-01");
    ps.setDouble(2, 26.4);
    int rows = ps.executeUpdate();      // 影响行数
    System.out.println("插入 " + rows + " 行");
}
```

### 4.2 UPDATE

```java
String sql = "UPDATE device_record SET temp = ? WHERE id = ?";
try (PreparedStatement ps = con.prepareStatement(sql)) {
    ps.setDouble(1, 30.0);
    ps.setInt(2, 1);
    int rows = ps.executeUpdate();
    if (rows == 0) {
        System.out.println("没有这条记录");
    }
}
```

### 4.3 DELETE

```java
String sql = "DELETE FROM device_record WHERE id = ?";
try (PreparedStatement ps = con.prepareStatement(sql)) {
    ps.setInt(1, 1);
    ps.executeUpdate();
}
```

### 4.4 三个 execute 方法

| 方法 | 用途 | 返回 |
| --- | --- | --- |
| `executeQuery()` | 查询（SELECT） | `ResultSet` |
| `executeUpdate()` | 增删改（INSERT/UPDATE/DELETE） | 影响行数 int |
| `execute()` | 不确定时 | boolean（有结果集返回 true） |

---

## 5. 获取自增主键

插入后想拿到新生成的 id：

```java
String sql = "INSERT INTO device_record (device, temp) VALUES (?, ?)";
try (Connection con = DbConfig.getConnection();
     PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

    ps.setString(1, "sensor-02");
    ps.setDouble(2, 27.1);
    ps.executeUpdate();

    try (ResultSet keys = ps.getGeneratedKeys()) {
        if (keys.next()) {
            int id = keys.getInt(1);
            System.out.println("新记录 id = " + id);
        }
    }
}
```

要点：`prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)` 第二参数不能漏。

---

## 6. 批量操作

逐条插入 1000 条很慢，用批量：

```java
String sql = "INSERT INTO device_record (device, temp) VALUES (?, ?)";
try (Connection con = DbConfig.getConnection();
     PreparedStatement ps = con.prepareStatement(sql)) {

    for (int i = 0; i < 1000; i++) {
        ps.setString(1, "sensor-" + i);
        ps.setDouble(2, 20 + Math.random() * 10);
        ps.addBatch();                  // 加入批次

        if (i % 100 == 0) {
            ps.executeBatch();          // 每 100 条执行一次
        }
    }
    ps.executeBatch();                  // 处理剩下的
}
```

要点：

| 点 | 说明 |
| --- | --- |
| `addBatch()` | 把当前参数加入批次 |
| `executeBatch()` | 执行所有批次，返回每条的影响行数 |
| `clearBatch()` | 清空批次 |
| 分批大小 | 100–1000 条，太大内存高 |
| MySQL 加速 | URL 加 `rewriteBatchedStatements=true`，快很多 |

批量更新/删除同理。

---

## 7. 事务

### 7.1 什么是事务

一组操作「要么全部成功，要么全部失败」。典型场景：转账（扣钱 + 加钱）、批量入库。

### 7.2 JDBC 事务写法

```java
Connection con = null;
try {
    con = DbConfig.getConnection();
    con.setAutoCommit(false);          // 1. 关闭自动提交，开启事务

    // 2. 一组操作
    updateBalance(con, 1, -100);
    updateBalance(con, 2, +100);

    con.commit();                      // 3. 全部成功，提交
} catch (Exception e) {
    if (con != null) {
        try {
            con.rollback();            // 4. 出错，回滚
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }
    throw new RuntimeException(e);
} finally {
    if (con != null) {
        try {
            con.setAutoCommit(true);   // 恢复默认
            con.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
```

三个关键点：

| 点 | 说明 |
| --- | --- |
| 同一连接 | 事务必须用同一个 `Connection`，不能每个方法各开一个 |
| `setAutoCommit(false)` | 手动控制提交 |
| `commit` / `rollback` | 成功提交，异常回滚 |

### 7.3 事务模板（可复用）

```java
public static void inTransaction(Connection con, Runnable action) throws SQLException {
    boolean oldAutoCommit = con.getAutoCommit();
    con.setAutoCommit(false);
    try {
        action.run();
        con.commit();
    } catch (Exception e) {
        con.rollback();
        throw e;
    } finally {
        con.setAutoCommit(oldAutoCommit);
    }
}
```

### 7.4 隔离级别

```java
con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
```

| 级别 | 脏读 | 不可重复读 | 幻读 |
| --- | --- | --- | --- |
| `READ_UNCOMMITTED` | 可能 | 可能 | 可能 |
| `READ_COMMITTED` | 不会 | 可能 | 可能 |
| `REPEATABLE_READ`（MySQL 默认） | 不会 | 不会 | 可能 |
| `SERIALIZABLE` | 不会 | 不会 | 不会 |

一般用默认级别，遇到具体问题时再调整。

### 7.5 保存点

```java
Savepoint sp = con.setSavepoint("sp1");
// ... 可能失败的操作
con.rollback(sp);        // 只回滚到保存点
con.commit();
```

---

## 8. 元数据

### 8.1 ResultSetMetaData：结果集的列信息

```java
try (ResultSet rs = ps.executeQuery()) {
    ResultSetMetaData md = rs.getMetaData();
    int count = md.getColumnCount();
    for (int i = 1; i <= count; i++) {
        System.out.println(md.getColumnLabel(i) + " : " + md.getColumnTypeName(i));
    }
}
```

用途：把查询结果动态转成表格（不知道列名时）。

### 8.2 DatabaseMetaData：数据库本身的信息

```java
DatabaseMetaData db = con.getMetaData();
System.out.println(db.getDatabaseProductName());    // MySQL
System.out.println(db.getDatabaseProductVersion()); // 8.0.33
System.out.println(db.getDriverName());
System.out.println(db.getURL());
```

用途：打印环境信息、判断数据库类型。

---

## 9. 分页查询

### 9.1 MySQL 的 LIMIT

```java
String sql = "SELECT * FROM device_record ORDER BY id DESC LIMIT ? OFFSET ?";
try (PreparedStatement ps = con.prepareStatement(sql)) {
    ps.setInt(1, pageSize);              // 每页多少条
    ps.setInt(2, (page - 1) * pageSize); // 跳过多少条
    // ...
}
```

### 9.2 先查总数

```java
String countSql = "SELECT COUNT(*) FROM device_record";
int total;
try (PreparedStatement ps = con.prepareStatement(countSql);
     ResultSet rs = ps.executeQuery()) {
    rs.next();
    total = rs.getInt(1);
}
int totalPages = (total + pageSize - 1) / pageSize;
```

### 9.3 深分页的坑

`OFFSET 100000` 会先扫过前 10 万行再丢弃，很慢。大数据量用游标：

```java
String sql = "SELECT * FROM device_record WHERE id > ? ORDER BY id LIMIT ?";
```

用「上一页最后一个 id」作为条件，避免 OFFSET。

---

## 10. 本卷小结与练习

### 小结

| 主题 | 记住这一句 |
| --- | --- |
| Statement | 有参数就换 PreparedStatement |
| 占位符 | `?` 从 1 开始，`setXxx` 按顺序 |
| 查询 | `executeQuery` 返回 ResultSet，`next()` 遍历 |
| NULL | 用 `wasNull()` 判断，不要拿 0 当 NULL |
| 增删改 | `executeUpdate` 返回影响行数 |
| 主键 | `RETURN_GENERATED_KEYS` + `getGeneratedKeys` |
| 批量 | `addBatch` + `executeBatch`，配合 `rewriteBatchedStatements` |
| 事务 | 同一连接、`setAutoCommit(false)`、commit/rollback |
| 分页 | `LIMIT ? OFFSET ?`，深分页用游标 |

### 练习

1. 给 `device_record` 写一个完整的增删改查（四个方法）；
2. 插入一条后打印自增 id；
3. 用批量插入 1000 条，比较开/不开 `rewriteBatchedStatements` 的耗时；
4. 写一个事务：插入一条记录 + 更新另一条，故意让第二步失败，验证回滚。

---
