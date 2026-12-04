# MyBatis 使用手册（扩展 · 卷二：动态 SQL 与实战）

> 卷一能跑通增删改查，这一卷解决「条件不固定怎么办」：
> 动态 SQL、批量、分页、事务、缓存，以及 JDBC 用户最容易踩的坑。

---

## 目录

1. [动态 SQL](#1-动态-sql)
2. [批量操作](#2-批量操作)
3. [分页](#3-分页)
4. [事务](#4-事务)
5. [缓存](#5-缓存)
6. [注解写法](#6-注解写法)
7. [和 JDBC 的对照](#7-和-jdbc-的对照)
8. [常见坑](#8-常见坑)
9. [本卷小结与练习](#9-本卷小结与练习)

---

## 1. 动态 SQL

### 1.1 if

```xml
<select id="search" resultType="...Device">
    SELECT * FROM device
    WHERE 1 = 1
    <if test="status != null">
        AND status = #{status}
    </if>
    <if test="keyword != null and keyword != ''">
        AND name LIKE CONCAT('%', #{keyword}, '%')
    </if>
</select>
```

`WHERE 1 = 1` 是为了让后面的 `AND` 合法。

### 1.2 where（自动去掉多余的 AND）

```xml
<select id="search" resultType="...Device">
    SELECT * FROM device
    <where>
        <if test="status != null">
            AND status = #{status}
        </if>
        <if test="keyword != null and keyword != ''">
            AND name LIKE CONCAT('%', #{keyword}, '%')
        </if>
    </where>
</select>
```

`<where>` 只在有内容时加 `WHERE`，并去掉开头的 `AND`。

### 1.3 set（更新时自动处理逗号）

```xml
<update id="updateSelective">
    UPDATE device
    <set>
        <if test="name != null">name = #{name},</if>
        <if test="status != null">status = #{status},</if>
    </set>
    WHERE id = #{id}
</update>
```

`<set>` 会去掉末尾多余的逗号。

### 1.4 choose / when / otherwise

```xml
<select id="find" resultType="...Device">
    SELECT * FROM device
    <where>
        <choose>
            <when test="id != null">id = #{id}</when>
            <when test="deviceNo != null">device_no = #{deviceNo}</when>
            <otherwise>1 = 1</otherwise>
        </choose>
    </where>
</select>
```

相当于 Java 的 `if / else if / else`。

### 1.5 foreach

**IN 查询**：

```xml
<select id="findByIds" resultType="...Device">
    SELECT * FROM device
    WHERE id IN
    <foreach collection="ids" item="id" open="(" separator="," close=")">
        #{id}
    </foreach>
</select>
```

```java
List<Device> findByIds(@Param("ids") List<Long> ids);
```

**批量插入**：

```xml
<insert id="batchInsert">
    INSERT INTO device_record (device_id, temp, created_at) VALUES
    <foreach collection="list" item="r" separator=",">
        (#{r.deviceId}, #{r.temp}, NOW())
    </foreach>
</insert>
```

### 1.6 trim（自定义裁剪）

```xml
<trim prefix="WHERE" prefixOverrides="AND |OR ">
    <if test="a != null">AND a = #{a}</if>
    <if test="b != null">AND b = #{b}</if>
</trim>
```

### 1.7 动态 SQL 速查

| 标签 | 作用 |
| --- | --- |
| `<if>` | 条件拼接 |
| `<where>` | 自动加 WHERE、去多余 AND |
| `<set>` | 自动去多余逗号 |
| `<choose>` | if-else |
| `<foreach>` | 遍历（IN、批量） |
| `<trim>` | 自定义前后缀裁剪 |

---

## 2. 批量操作

### 2.1 批量插入（foreach）

```xml
<insert id="batchInsert">
    INSERT INTO device_record (device_id, temp, created_at) VALUES
    <foreach collection="list" item="r" separator=",">
        (#{r.deviceId}, #{r.temp}, NOW())
    </foreach>
</insert>
```

```java
int batchInsert(@Param("list") List<Record> list);
```

### 2.2 批量更新

```xml
<update id="batchUpdate">
    <foreach collection="list" item="d" separator=";">
        UPDATE device SET name = #{d.name} WHERE id = #{d.id}
    </foreach>
</update>
```

注意：多条 UPDATE 语句要 URL 加 `allowMultiQueries=true`，或者改成单条 CASE WHEN。

### 2.3 批量最佳实践

| 做法 | 说明 |
| --- | --- |
| 每批 500–1000 条 | 太多 SQL 太长 |
| 用 foreach 的多值 INSERT | 比循环单条快很多 |
| 更新用 CASE WHEN 或批量 SQL | 避免逐条 |
| 控制事务大小 | 太大回滚慢 |

---

## 3. 分页

### 3.1 手写 LIMIT

```xml
<select id="findPage" resultType="...Device">
    SELECT * FROM device
    ORDER BY id DESC
    LIMIT #{offset}, #{size}
</select>
```

```java
List<Device> findPage(@Param("offset") int offset, @Param("size") int size);
```

### 3.2 RowBounds（不推荐）

```java
List<Device> list = mapper.findAll(new RowBounds(0, 10));
```

逻辑分页（先查全部再截取），数据量大时慢。

### 3.3 PageHelper（常用）

```xml
<dependency>
    <groupId>com.github.pagehelper</groupId>
    <artifactId>pagehelper</artifactId>
    <version>6.1.0</version>
</dependency>
```

```java
PageHelper.startPage(1, 10);
List<Device> list = mapper.findAll();
PageInfo<Device> info = new PageInfo<>(list);
info.getTotal();     // 总数
info.getPages();     // 页数
```

原理：拦截 SQL 自动加 `LIMIT` 和 `COUNT` 查询。

---

## 4. 事务

### 4.1 手动控制

```java
try (SqlSession session = MyBatisUtil.openSession()) {
    DeviceMapper mapper = session.getMapper(DeviceMapper.class);
    try {
        mapper.insert(a);
        mapper.update(b);
        session.commit();
    } catch (Exception e) {
        session.rollback();
        throw new RuntimeException(e);
    }
}
```

`openSession(true)` 是自动提交，要手动事务就 `openSession(false)`。

### 4.2 事务要点

| 点 | 说明 |
| --- | --- |
| 同一个 `SqlSession` | 事务里必须用同一个会话 |
| 手动 commit | 不开自动提交时 |
| 异常 rollback | 出异常必须回滚 |
| Spring 集成 | `@Transactional` 更省心 |

---

## 5. 缓存

### 5.1 一级缓存（默认开启）

同一个 `SqlSession` 里，相同查询只查一次数据库。

```java
try (SqlSession session = MyBatisUtil.openSession()) {
    DeviceMapper mapper = session.getMapper(DeviceMapper.class);
    mapper.findById(1L);      // 查库
    mapper.findById(1L);      // 走缓存，不查库
}
```

`sqlSession.clearCache()` 可清空。

### 5.2 二级缓存（跨会话）

在 Mapper XML 顶部加：

```xml
<cache/>
```

条件：

- 提交事务后才会写入缓存；
- 实体类要实现 `Serializable`；
- 默认开启后所有查询都缓存，更新会清空。

**注意**：多表关联、频繁更新的场景，缓存容易脏，一般不用或慎用。

---

## 6. 注解写法

简单 SQL 可以不用 XML：

```java
public interface DeviceMapper {

    @Select("SELECT * FROM device WHERE id = #{id}")
    Device findById(Long id);

    @Insert("INSERT INTO device (device_no, name) VALUES (#{deviceNo}, #{name})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Device device);

    @Update("UPDATE device SET name = #{name} WHERE id = #{id}")
    int update(Device device);

    @Delete("DELETE FROM device WHERE id = #{id}")
    int deleteById(Long id);
}
```

什么时候用注解：

| 场景 | 建议 |
| --- | --- |
| 简单的单条 SQL | 注解 |
| 动态 SQL | XML |
| 复杂 resultMap | XML |
| 团队规范 | 统一一种 |

---

## 7. 和 JDBC 的对照

| 操作 | JDBC | MyBatis |
| --- | --- | --- |
| 查一条 | `executeQuery` + 手写映射 | `select` + `resultType` |
| 插入取 id | `RETURN_GENERATED_KEYS` | `useGeneratedKeys` |
| 动态条件 | 拼字符串 | `<if>` / `<where>` |
| 批量 | `addBatch` | `foreach` |
| 分页 | `LIMIT ?` | `LIMIT` / PageHelper |
| 事务 | `setAutoCommit(false)` | `openSession(false)` + commit |
| 连接管理 | 自己管/池 | 配置里管 |

---

## 8. 常见坑

| 坑 | 现象 | 解决 |
| --- | --- | --- |
| 多参数没加 `@Param` | `BindingException` | 加 `@Param` |
| `#{}` 写成 `${}` | SQL 注入 | 参数用 `#{}` |
| XML 里 `&` 没转义 | 解析报错 | 写 `&amp;` |
| `namespace` 不对 | `Invalid bound statement` | 和接口全类名一致 |
| Mapper XML 没注册 | `Invalid bound statement` | `mybatis-config.xml` 里加 |
| 驼峰没配 | 字段全 null | `mapUnderscoreToCamelCase` |
| 列名和属性名不一致 | 部分字段 null | `resultMap` |
| 事务没提交 | 数据没保存 | `commit()` |
| 批量太大 | SQL 太长报错 | 分批 |
| 一级缓存没察觉 | 查到旧数据 | `clearCache()` 或新会话 |

---

## 9. 本卷小结与练习

### 小结

| 主题 | 记住这一句 |
| --- | --- |
| 动态 SQL | `<if>`、`<where>`、`<set>`、`<foreach>` |
| 批量 | foreach 多值插入，分批提交 |
| 分页 | `LIMIT` 或 PageHelper |
| 事务 | 同一会话 + commit/rollback |
| 缓存 | 一级默认，二级慎用 |
| 注解 | 简单 SQL 可以不用 XML |
| 坑 | `@Param`、`#{}`、驼峰、namespace |

### 练习

1. 写一个「按状态 + 关键字 + 时间范围」的动态查询；
2. 用 foreach 批量插入 1000 条并计时；
3. 用 PageHelper 做分页，打印总数；
4. 写一个事务：插入 + 更新，中途抛异常验证回滚。

---
