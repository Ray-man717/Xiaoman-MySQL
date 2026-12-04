# JUnit 使用手册（扩展 · 卷二：Mockito 与测试实战）

> 卷一学会了断言，这一卷解决「被测代码依赖数据库、网络、时间」的问题，
> 以及怎么给项目搭一套能落地的测试。

---

## 目录

1. [为什么要 Mock](#1-为什么要-mock)
2. [Mockito 入门](#2-mockito-入门)
3. [打桩与验证](#3-打桩与验证)
4. [参数匹配器与捕获器](#4-参数匹配器与捕获器)
5. [测试 Spring 之外的分层代码](#5-测试-spring-之外的分层代码)
6. [测试数据库](#6-测试数据库)
7. [测试覆盖率](#7-测试覆盖率)
8. [写测试的规范](#8-写测试的规范)
9. [常见坑](#9-常见坑)
10. [本卷小结与练习](#10-本卷小结与练习)

---

## 1. 为什么要 Mock

真实场景：

```java
public class UserService {
    private final UserDao dao;

    public String findName(int id) {
        return dao.findById(id).getName();   // 依赖数据库
    }
}
```

直接测就要连数据库，慢、不稳定、还会污染数据。Mock 的做法：给 `dao` 造一个假对象，让它返回固定值。

```java
UserDao dao = mock(UserDao.class);
when(dao.findById(1)).thenReturn(new User(1, "小明"));
UserService service = new UserService(dao);

assertEquals("小明", service.findName(1));
```

| 依赖 | 不 Mock 的问题 | Mock 后 |
| --- | --- | --- |
| 数据库 | 慢、要造数据 | 秒级、可控 |
| 网络 | 不稳定 | 稳定 |
| 时间/随机数 | 结果不可复现 | 固定 |
| 第三方服务 | 没权限、要钱 | 不真正调用 |

---

## 2. Mockito 入门

### 2.1 依赖

```xml
<dependency>
    <groupId>org.mockito</groupId>
    <artifactId>mockito-core</artifactId>
    <version>5.11.0</version>
    <scope>test</scope>
</dependency>
```

JUnit 5 集成：

```xml
<dependency>
    <groupId>org.mockito</groupId>
    <artifactId>mockito-junit-jupiter</artifactId>
    <version>5.11.0</version>
    <scope>test</scope>
</dependency>
```

### 2.2 手动 mock

```java
import static org.mockito.Mockito.*;

UserDao dao = mock(UserDao.class);
```

### 2.3 注解方式

```java
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserDao dao;

    @InjectMocks
    private UserService service;      // 自动把 mock 注入进去
}
```

| 注解 | 作用 |
| --- | --- |
| `@Mock` | 创建假对象 |
| `@InjectMocks` | 创建被测对象，并把 mock 注入它的构造/字段 |
| `@ExtendWith(MockitoExtension.class)` | 让注解生效 |

---

## 3. 打桩与验证

### 3.1 打桩（stub）

```java
// 有返回值
when(dao.findById(1)).thenReturn(new User(1, "小明"));

// 多次调用返回不同值
when(dao.nextId())
        .thenReturn(1)
        .thenReturn(2);

// 抛异常
when(dao.findById(99)).thenThrow(new IllegalArgumentException("不存在"));

// 对无返回值方法
doNothing().when(dao).save(any());
```

### 3.2 验证（verify）

```java
// 调用了 1 次
verify(dao).save(any(User.class));

// 调用了 2 次
verify(dao, times(2)).save(any());

// 从未调用
verify(dao, never()).delete(anyInt());

// 至少 / 至多
verify(dao, atLeastOnce()).findById(anyInt());
verify(dao, atMost(3)).findAll();

// 验证调用顺序
InOrder inOrder = inOrder(dao);
inOrder.verify(dao).save(any());
inOrder.verify(dao).findAll();
```

| 方法 | 含义 |
| --- | --- |
| `verify(mock)` | 默认 1 次 |
| `times(n)` | 恰好 n 次 |
| `never()` | 0 次 |
| `atLeast(n)` / `atMost(n)` | 至少/至多 |
| `only()` | 只有这一次 |

---

## 4. 参数匹配器与捕获器

### 4.1 匹配器

```java
when(dao.findById(anyInt())).thenReturn(user);
when(dao.findByName(eq("小明"))).thenReturn(user);
when(dao.save(any(User.class))).thenReturn(1);
```

| 匹配器 | 匹配 |
| --- | --- |
| `any()` | 任意对象 |
| `anyInt()` / `anyString()` | 任意基本类型 |
| `eq(value)` | 等于 |
| `isNull()` / `notNull()` | 空/非空 |
| `argThat(predicate)` | 自定义条件 |

注意：**一个方法里要么全用匹配器，要么全用具体值**，不能混：

```java
// 错
when(dao.find(1, anyString()));

// 对
when(dao.find(eq(1), anyString()));
```

### 4.2 捕获参数

想知道「传给 mock 的参数到底是什么」：

```java
ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

verify(dao).save(captor.capture());
User saved = captor.getValue();
assertEquals("小明", saved.getName());
```

---

## 5. 测试 Spring 之外的分层代码

典型的三层结构：

```
Controller → Service → Dao
```

测 Service 时，Dao 用 mock：

```java
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserDao dao;
    @InjectMocks private UserService service;

    @Test
    void findName_existingUser() {
        when(dao.findById(1)).thenReturn(new User(1, "小明"));

        assertEquals("小明", service.findName(1));
        verify(dao).findById(1);
    }

    @Test
    void findName_missingUser() {
        when(dao.findById(2)).thenReturn(null);

        assertNull(service.findName(2));
    }
}
```

测 Dao 时，不用 mock，直接连测试库（下一节）。

---

## 6. 测试数据库

### 6.1 用 H2 内存库（最快）

```xml
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <version>2.2.224</version>
    <scope>test</scope>
</dependency>
```

```java
String url = "jdbc:h2:mem:test;MODE=MySQL;DB_CLOSE_DELAY=-1";
```

优点：内存、快、自动销毁；缺点：SQL 语法和 MySQL 有差异。

### 6.2 连真实 MySQL（最真实）

用单独的测试库，每个测试前后清理：

```java
@BeforeEach
void clean() throws Exception {
    try (Connection con = DbUtil.getConnection();
         Statement st = con.createStatement()) {
        st.execute("DELETE FROM device_record");
    }
}
```

或者用事务回滚（Spring 项目常见）：

```java
@Transactional
class UserDaoTest { }
```

测试结束后事务回滚，不污染数据。

### 6.3 测试 Dao 的要点

| 要点 | 说明 |
| --- | --- |
| 用测试库 | 不要连生产库 |
| 每个测试独立 | 不依赖执行顺序 |
| 断言落库结果 | 插入后查回来比对 |
| 清理数据 | `@BeforeEach` 或事务回滚 |

---

## 7. 测试覆盖率

Maven 集成 JaCoCo：

```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.11</version>
    <executions>
        <execution>
            <goals>
                <goal>prepare-agent</goal>
            </goals>
        </execution>
        <execution>
            <id>report</id>
            <phase>test</phase>
            <goals>
                <goal>report</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

```bash
mvn test
# 报告在 target/site/jacoco/index.html
```

| 指标 | 说明 |
| --- | --- |
| 行覆盖率 | 执行到的代码行比例 |
| 分支覆盖率 | if/else 分支覆盖情况 |

建议：核心业务 ≥ 70%，不要为了数字写无意义的测试。

---

## 8. 写测试的规范

### 8.1 AAA 结构

```java
@Test
void add_shouldReturnSum() {
    // Arrange 准备
    Calculator c = new Calculator();

    // Act 执行
    int result = c.add(2, 3);

    // Assert 断言
    assertEquals(5, result);
}
```

### 8.2 命名

```java
// 推荐：方法_场景_期望
void findById_existingUser_returnsUser()
void findById_missingUser_returnsNull()
void save_nullName_throwsException()
```

或者用 `@DisplayName` 写中文。

### 8.3 一个测试一个行为

```java
// 差：一个测试测太多
void testAll() { ... }

// 好
void add_twoPositive_returnsSum() { }
void add_negative_returnsSum() { }
void divide_byZero_throws() { }
```

---

## 9. 常见坑

| 坑 | 现象 | 解决 |
| --- | --- | --- |
| 匹配器混用 | `InvalidUseOfMatchersException` | 全用或全不用 |
| 没加 `@ExtendWith` | `@Mock` 是 null | 加注解 |
| 测了实现细节 | 改一点代码测试就红 | 测行为不测实现 |
| 依赖测试顺序 | 单独跑失败 | 每个测试独立 |
| 没清理数据 | 第二次跑冲突 | `@BeforeEach` 清空 |
| Mock 太多 | 测试失去意义 | 只 mock 外部依赖 |
| 断言太弱 | 只断言不报错 | 断言具体值 |
| 忘记 `verify` | 不知道有没有调用 | 关键交互加 verify |

---

## 10. 本卷小结与练习

### 小结

| 主题 | 记住这一句 |
| --- | --- |
| Mock | 假对象代替数据库/网络 |
| 打桩 | `when(...).thenReturn(...)` |
| 验证 | `verify(...)` 检查调用 |
| 匹配器 | `any()`、`eq()`，别和具体值混用 |
| 捕获 | `ArgumentCaptor` |
| 数据库 | H2 或测试库 + 清理 |
| 覆盖率 | JaCoCo，核心 ≥ 70% |
| 规范 | AAA、一个测试一个行为 |

### 练习

1. 给一个 `UserService` 写测试，Dao 用 Mockito mock；
2. 用 `ArgumentCaptor` 验证传给 `save` 的对象字段；
3. 用 H2 写一个 Dao 测试：插入后查询比对；
4. 给项目加 JaCoCo，看覆盖率报告。

---
