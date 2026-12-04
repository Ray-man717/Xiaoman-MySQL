# MyBatis 使用手册（扩展 · 卷一：入门与 CRUD）

> MyBatis 是「SQL 写在配置里」的持久层框架：你自己写 SQL，它负责参数、结果映射、连接管理。
> 这一卷从零跑通：配置、Mapper、增删改查。

---

## 目录

1. [MyBatis 是什么](#1-mybatis-是什么)
2. [准备工作](#2-准备工作)
3. [核心配置](#3-核心配置)
4. [第一个 Mapper](#4-第一个-mapper)
5. [CRUD 写法](#5-crud-写法)
6. [参数传递](#6-参数传递)
7. [结果映射](#7-结果映射)
8. [本卷小结与练习](#8-本卷小结与练习)

---

## 1. MyBatis 是什么

对比 JDBC：

| | JDBC | MyBatis |
| --- | --- | --- |
| SQL 位置 | Java 字符串 | XML / 注解 |
| 参数设置 | 手动 `setXxx` | 自动映射 |
| 结果封装 | 手动 `rs.getXxx` | 自动映射成对象 |
| 连接管理 | 手动/池 | 内置 |
| 动态 SQL | 自己拼 | `<if>`、`<where>` |

一句话：**MyBatis 让你只关心 SQL，其余它包了。**

核心概念：

| 概念 | 作用 |
| --- | --- |
| `SqlSessionFactory` | 创建 `SqlSession` |
| `SqlSession` | 一次数据库会话 |
| `Mapper` 接口 | 方法对应 SQL |
| `mapper.xml` | 写 SQL 的地方 |

---

## 2. 准备工作

### 2.1 依赖

```xml
<dependency>
    <groupId>org.mybatis</groupId>
    <artifactId>mybatis</artifactId>
    <version>3.5.16</version>
</dependency>

<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <version>8.0.33</version>
</dependency>
```

### 2.2 目录结构

```
src/main/
├── java/com/example/
│   ├── entity/Device.java
│   ├── mapper/DeviceMapper.java
│   └── util/MyBatisUtil.java
└── resources/
    ├── mybatis-config.xml
    └── mapper/DeviceMapper.xml
```

---

## 3. 核心配置

`mybatis-config.xml`：

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE configuration
        PUBLIC "-//mybatis.org//DTD Config 3.0//EN"
        "https://mybatis.org/dtd/mybatis-3-config.dtd">

<configuration>
    <settings>
        <setting name="mapUnderscoreToCamelCase" value="true"/>
        <setting name="logImpl" value="STDOUT_LOGGING"/>
    </settings>

    <environments default="dev">
        <environment id="dev">
            <transactionManager type="JDBC"/>
            <dataSource type="POOLED">
                <property name="driver" value="com.mysql.cj.jdbc.Driver"/>
                <property name="url" value="jdbc:mysql://127.0.0.1:3306/demo?useSSL=false&amp;characterEncoding=utf8&amp;serverTimezone=Asia/Shanghai"/>
                <property name="username" value="root"/>
                <property name="password" value="123456"/>
            </dataSource>
        </environment>
    </environments>

    <mappers>
        <mapper resource="mapper/DeviceMapper.xml"/>
    </mappers>
</configuration>
```

要点：

| 设置 | 作用 |
| --- | --- |
| `mapUnderscoreToCamelCase` | `created_at` 自动映射到 `createdAt` |
| `logImpl` | 打印 SQL，调试必备 |
| `dataSource type="POOLED"` | 内置连接池 |
| XML 里的 `&` | 要写成 `&amp;` |

### 3.1 工具类

```java
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;

import java.io.InputStream;

public class MyBatisUtil {
    private static final SqlSessionFactory FACTORY;

    static {
        try (InputStream in = Resources.getResourceAsStream("mybatis-config.xml")) {
            FACTORY = new SqlSessionFactoryBuilder().build(in);
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static SqlSession openSession() {
        return FACTORY.openSession(true);   // true：自动提交
    }
}
```

---

## 4. 第一个 Mapper

### 4.1 实体

```java
public class Device {
    private Long id;
    private String deviceNo;
    private String name;
    private Integer status;
    private String createdAt;

    // getter / setter 省略
}
```

### 4.2 Mapper 接口

```java
public interface DeviceMapper {
    Device findById(Long id);
    List<Device> findAll();
    int insert(Device device);
    int update(Device device);
    int deleteById(Long id);
}
```

### 4.3 Mapper XML

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper
        PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN"
        "https://mybatis.org/dtd/mybatis-3-mapper.dtd">

<mapper namespace="com.example.mapper.DeviceMapper">

    <select id="findById" resultType="com.example.entity.Device">
        SELECT id, device_no, name, status, created_at
        FROM device
        WHERE id = #{id}
    </select>

    <select id="findAll" resultType="com.example.entity.Device">
        SELECT id, device_no, name, status, created_at
        FROM device
        ORDER BY id DESC
    </select>

</mapper>
```

对应关系：

| 部分 | 对应 |
| --- | --- |
| `namespace` | Mapper 接口全类名 |
| `id` | 接口方法名 |
| `resultType` | 返回类型 |

### 4.4 使用

```java
try (SqlSession session = MyBatisUtil.openSession()) {
    DeviceMapper mapper = session.getMapper(DeviceMapper.class);
    Device d = mapper.findById(1L);
    System.out.println(d.getName());
}
```

---

## 5. CRUD 写法

### 5.1 插入

```xml
<insert id="insert" useGeneratedKeys="true" keyProperty="id">
    INSERT INTO device (device_no, name, status, created_at)
    VALUES (#{deviceNo}, #{name}, #{status}, NOW())
</insert>
```

`useGeneratedKeys` + `keyProperty`：插入后把自增 id 写回对象。

```java
Device d = new Device();
d.setDeviceNo("D001");
d.setName("温度计");
d.setStatus(1);
mapper.insert(d);
System.out.println(d.getId());      // 自动填充
```

### 5.2 更新

```xml
<update id="update">
    UPDATE device
    SET device_no = #{deviceNo},
        name = #{name},
        status = #{status}
    WHERE id = #{id}
</update>
```

### 5.3 删除

```xml
<delete id="deleteById">
    DELETE FROM device WHERE id = #{id}
</delete>
```

### 5.4 返回类型速查

| XML 标签 | 返回 |
| --- | --- |
| `<select>` | 对象 / 列表 / 基本类型 |
| `<insert>` | int（影响行数） |
| `<update>` | int |
| `<delete>` | int |

---

## 6. 参数传递

### 6.1 单个参数

```java
Device findById(Long id);
```

```xml
WHERE id = #{id}
```

名字随意，`#{id}` 会取到那个参数。

### 6.2 多个参数用 `@Param`

```java
List<Device> findByStatus(@Param("status") int status,
                          @Param("keyword") String keyword);
```

```xml
<select id="findByStatus" resultType="...Device">
    SELECT * FROM device
    WHERE status = #{status} AND name LIKE CONCAT('%', #{keyword}, '%')
</select>
```

**多参数必须加 `@Param`**，否则只能用 `#{param1}`、`#{arg0}` 这种难读的写法。

### 6.3 传对象

```java
int insert(Device device);
```

```xml
VALUES (#{deviceNo}, #{name})     <!-- 直接取对象的属性 -->
```

### 6.4 `#{}` 和 `${}` 的区别

| | `#{}` | `${}` |
| --- | --- | --- |
| 方式 | 预编译占位符 | 字符串拼接 |
| 注入风险 | 无 | **有** |
| 用途 | 参数值 | 表名、列名（要白名单） |

```xml
<!-- 危险：${} 拼字符串 -->
ORDER BY ${sortField}

<!-- 必须白名单 -->
```

结论：**参数一律 `#{}`；表名/列名用 `${}` 时必须白名单校验。**

---

## 7. 结果映射

### 7.1 自动映射

列名和属性名一致（或开了驼峰映射）就不用写映射：

```xml
<select id="findById" resultType="com.example.entity.Device">
```

### 7.2 resultMap（列名不一致时）

```xml
<resultMap id="deviceMap" type="com.example.entity.Device">
    <id property="id" column="id"/>
    <result property="deviceNo" column="device_no"/>
    <result property="name" column="name"/>
    <result property="createdAt" column="created_at"/>
</resultMap>

<select id="findById" resultMap="deviceMap">
    SELECT * FROM device WHERE id = #{id}
</select>
```

### 7.3 一对多

```xml
<resultMap id="deviceWithRecords" type="com.example.entity.Device">
    <id property="id" column="id"/>
    <result property="name" column="name"/>
    <collection property="records" ofType="com.example.entity.Record">
        <id property="id" column="rid"/>
        <result property="temp" column="temp"/>
    </collection>
</resultMap>

<select id="findWithRecords" resultMap="deviceWithRecords">
    SELECT d.id, d.name, r.id AS rid, r.temp
    FROM device d
    LEFT JOIN device_record r ON r.device_id = d.id
    WHERE d.id = #{id}
</select>
```

---

## 8. 本卷小结与练习

### 小结

| 主题 | 记住这一句 |
| --- | --- |
| 配置 | `mybatis-config.xml` 管连接和 Mapper |
| Mapper | 接口方法名 = XML 的 id |
| 增删改查 | insert/update/delete/select |
| 自增 id | `useGeneratedKeys` + `keyProperty` |
| 参数 | 多参数用 `@Param` |
| 占位符 | `#{}` 防注入，`${}` 只给白名单 |

### 练习

1. 跑通一个 `findById` 查询；
2. 写完整 CRUD：插入、按 id 查、更新、删除；
3. 插入后打印自动生成的主键；
4. 写一个「按状态 + 关键字」的查询，用 `@Param` 传参。

---
