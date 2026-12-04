# 正则表达式使用手册（扩展 · 卷二：Java 用法与实战）

> 卷一学会写模式，这一卷讲在 Java 里怎么用：
> `Pattern`/`Matcher`、校验、提取、替换、脱敏，以及回溯爆炸这种坑。

---

## 目录

1. [Java 正则 API](#1-java-正则-api)
2. [四个常用方法](#2-四个常用方法)
3. [分组提取](#3-分组提取)
4. [常见校验](#4-常见校验)
5. [提取文本](#5-提取文本)
6. [替换与脱敏](#6-替换与脱敏)
7. [性能与回溯](#7-性能与回溯)
8. [常见坑](#8-常见坑)
9. [本卷小结与练习](#9-本卷小结与练习)

---

## 1. Java 正则 API

三个类：

| 类 | 作用 |
| --- | --- |
| `Pattern` | 编译后的正则（可复用） |
| `Matcher` | 匹配器，执行匹配 |
| `String` 方法 | 简化版（`matches`、`replaceAll`、`split`） |

```java
import java.util.regex.Matcher;
import java.util.regex.Pattern;

Pattern p = Pattern.compile("\\d+");
Matcher m = p.matcher("abc123def456");

while (m.find()) {
    System.out.println(m.group());    // 123、456
}
```

要点：

| 点 | 说明 |
| --- | --- |
| 预编译 | `Pattern.compile` 一次，重复用 |
| 线程安全 | `Pattern` 线程安全，`Matcher` 不安全 |
| 复用 | 频繁匹配时一定预编译 |

---

## 2. 四个常用方法

### 2.1 String.matches：整串匹配

```java
"13812345678".matches("^1[3-9]\\d{9}$");   // true
```

注意：`matches` 要求**整个字符串**匹配，等价于前后加了 `^...$`。

### 2.2 String.replaceAll：替换

```java
"a1b2c3".replaceAll("\\d", "#");       // "a#b#c#"
"a  b   c".replaceAll("\\s+", " ");    // "a b c"
```

### 2.3 String.split：切分

```java
"a,b;c".split("[,;]");                 // ["a", "b", "c"]
"a1b22c".split("\\d+");                // ["a", "b", "c"]
```

注意：`split` 参数是正则，`.` 要写成 `\\.`。

### 2.4 Matcher.find / group：查找提取

```java
Pattern p = Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})");
Matcher m = p.matcher("日期：2026-01-15，结束：2026-02-01");

while (m.find()) {
    System.out.println(m.group(1) + "/" + m.group(2) + "/" + m.group(3));
}
```

| 方法 | 作用 |
| --- | --- |
| `find()` | 找下一个匹配 |
| `group()` | 整个匹配 |
| `group(n)` | 第 n 组 |
| `start()` / `end()` | 匹配位置 |
| `lookingAt()` | 从开头匹配（不要求结尾） |

---

## 3. 分组提取

### 3.1 按编号取

```java
Pattern p = Pattern.compile("(\\w+)@(\\w+)\\.com");
Matcher m = p.matcher("邮箱 abc@example.com");
if (m.find()) {
    System.out.println(m.group(1));   // abc
    System.out.println(m.group(2));   // example
}
```

### 3.2 命名分组

```java
Pattern p = Pattern.compile("(?<user>\\w+)@(?<domain>\\w+)\\.com");
Matcher m = p.matcher("abc@example.com");
if (m.find()) {
    System.out.println(m.group("user"));     // abc
    System.out.println(m.group("domain"));   // example
}
```

命名分组可读性更好，组多了不容易搞错。

### 3.3 提取到 Map

```java
static Map<String, String> extract(String text, Pattern p) {
    Map<String, String> map = new HashMap<>();
    Matcher m = p.matcher(text);
    if (m.find()) {
        for (String name : new String[]{"user", "domain"}) {
            map.put(name, m.group(name));
        }
    }
    return map;
}
```

---

## 4. 常见校验

```java
public final class Validators {

    private Validators() {
    }

    /** 手机号：1 开头，第二位 3-9，共 11 位 */
    public static boolean isPhone(String s) {
        return s != null && s.matches("^1[3-9]\\d{9}$");
    }

    /** 邮箱（简版） */
    public static boolean isEmail(String s) {
        return s != null && s.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    }

    /** 身份证：18 位，最后一位可以是 X */
    public static boolean isIdCard(String s) {
        return s != null && s.matches("^\\d{17}[\\dXx]$");
    }

    /** 日期 yyyy-MM-dd */
    public static boolean isDate(String s) {
        return s != null && s.matches("^\\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])$");
    }

    /** 密码：8-20 位，必须含字母和数字 */
    public static boolean isStrongPassword(String s) {
        return s != null && s.matches("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{8,20}$");
    }

    /** 用户名：字母数字下划线，4-16 位 */
    public static boolean isUsername(String s) {
        return s != null && s.matches("^\\w{4,16}$");
    }
}
```

使用：

```java
System.out.println(Validators.isPhone("13812345678"));   // true
System.out.println(Validators.isPhone("12345"));         // false
```

| 校验 | 正则 | 说明 |
| --- | --- | --- |
| 手机号 | `^1[3-9]\d{9}$` | 不覆盖所有号段，够用 |
| 邮箱 | `^[\w.+-]+@[\w-]+(\.[\w-]+)+$` | 简版，标准很复杂 |
| 身份证 | `^\d{17}[\dXx]$` | 不校验校验位 |
| 日期 | 见上 | 粗略校验，真实日期用 `LocalDate.parse` |
| 密码 | 见上 | 用前瞻断言 |
| 用户名 | `^\w{4,16}$` | |

---

## 5. 提取文本

### 5.1 提取所有数字

```java
Pattern p = Pattern.compile("\\d+");
Matcher m = p.matcher("温度 26.4，湿度 55，报警 2 次");

List<Integer> nums = new ArrayList<>();
while (m.find()) {
    nums.add(Integer.parseInt(m.group()));
}
```

### 5.2 提取 URL

```java
Pattern p = Pattern.compile("https?://[\\w./-]+");
Matcher m = p.matcher("访问 https://example.com/a 和 http://test.cn");
while (m.find()) {
    System.out.println(m.group());
}
```

### 5.3 提取日志里的时间

```java
Pattern p = Pattern.compile("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}");
Matcher m = p.matcher("2026-01-01 08:00:00 ERROR 连接失败");
if (m.find()) {
    System.out.println(m.group());
}
```

### 5.4 提取 HTML 标签内文字（简单场景）

```java
Pattern p = Pattern.compile("<title>(.*?)</title>");
Matcher m = p.matcher("<title>我的页面</title>");
if (m.find()) {
    System.out.println(m.group(1));   // 我的页面
}
```

注意：**正则不适合解析嵌套 HTML**，正式解析用 Jsoup。

---

## 6. 替换与脱敏

### 6.1 手机号脱敏

```java
String phone = "13812345678";
String masked = phone.replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2");
// "138****5678"
```

### 6.2 邮箱脱敏

```java
String email = "abcdef@example.com";
String masked = email.replaceAll("(\\w{2})\\w+(@.*)", "$1****$2");
// "ab****@example.com"
```

### 6.3 卡号每 4 位空格

```java
String card = "6222020200112233445";
String formatted = card.replaceAll("(\\d{4})(?=\\d)", "$1 ");
// "6222 0202 0011 2233 445"
```

`(?=...)` 是前瞻：后面还有数字才插空格。

### 6.4 去多余空格

```java
String s = "  a   b    c  ";
String t = s.trim().replaceAll("\\s+", " ");
```

### 6.5 替换的 `$` 引用

```java
"abc123".replaceAll("([a-z]+)(\\d+)", "$2-$1");   // "123-abc"
```

`$1`、`$2` 引用捕获组，`$0` 是整个匹配。

---

## 7. 性能与回溯

### 7.1 预编译

```java
// 差：循环里每次编译
for (String s : list) {
    s.matches("\\d+");
}

// 好：编译一次
Pattern P = Pattern.compile("\\d+");
for (String s : list) {
    P.matcher(s).matches();
}
```

### 7.2 回溯爆炸

```java
// 危险：嵌套量词
Pattern.compile("(a+)+$");
```

输入 `aaaaaaaaaaaaaaaaaaaaaaaaa!` 时，回溯次数指数增长，CPU 打满。

| 危险写法 | 说明 |
| --- | --- |
| `(a+)+` | 嵌套量词 |
| `(a\|aa)+` | 或的重叠 |
| `.*.*.*` | 多个贪婪 |

避免：

| 做法 | 说明 |
| --- | --- |
| 减少嵌套量词 | 用 `a+` 而不是 `(a+)+` |
| 用占有量词 | `a++`（不回溯） |
| 限制输入长度 | 校验前先限长度 |
| 用更精确的模式 | 别用 `.*` 兜底 |

### 7.3 性能建议

| 建议 | 说明 |
| --- | --- |
| 预编译 | `Pattern` 复用 |
| 加边界 | `^...$` 减少无效尝试 |
| 少用 `.*` | 明确字符类 |
| 长文本分段 | 不要对整本书跑正则 |
| 超时控制 | 不可信输入要限长 |

---

## 8. 常见坑

| 坑 | 现象 | 解决 |
| --- | --- | --- |
| Java 里 `\d` 写成 `"\d"` | 编译错误/不是想匹配的 | 写 `"\\d"` |
| `matches` 以为部分匹配 | 结果 false | 它要求整串匹配 |
| `split` 用 `.` | 全被切开 | 写 `"\\."` |
| 贪婪 `.*` 吃掉太多 | 匹配多了 | 用 `.*?` |
| 中文匹配不到 | `\w` 不含中文 | 用 `[\u4e00-\u9fa5]` |
| 分组编号混乱 | `group(2)` 取错 | 用命名分组 |
| 回溯爆炸 | CPU 100% | 改写模式、限长 |
| `replaceAll` 的 `$` | 报错或替换错 | 转义 `\\$` |
| 邮箱正则太严格 | 合法邮箱被拒 | 用简版，发验证邮件 |

---

## 9. 本卷小结与练习

### 小结

| 主题 | 记住这一句 |
| --- | --- |
| API | `Pattern` 预编译，`Matcher` 执行 |
| 整串 | `matches` 要求全匹配 |
| 提取 | `find` + `group` |
| 替换 | `replaceAll` + `$1` |
| 脱敏 | 用分组保留前几位 |
| 性能 | 预编译、防回溯、限长 |

### 练习

1. 写一个工具类，包含手机号、邮箱、密码强度三个校验；
2. 从一段日志里提取所有 IP 地址；
3. 把手机号、邮箱、身份证都做脱敏；
4. 用命名分组解析 `key=value` 形式的配置行。

---
