# Java 进阶特性使用手册（卷一：Lambda 与函数式接口）

> 这一本讲四个「让代码变短、变灵活」的特性：Lambda、Stream、注解、反射。
> 卷一先讲 Lambda——它是后面 Stream 的基础。

---

## 目录

1. [Lambda 是什么](#1-lambda-是什么)
2. [函数式接口](#2-函数式接口)
3. [常用内置函数式接口](#3-常用内置函数式接口)
4. [方法引用](#4-方法引用)
5. [变量捕获](#5-变量捕获)
6. [Lambda 与匿名类的区别](#6-lambda-与匿名类的区别)
7. [本卷小结与练习](#7-本卷小结与练习)

---

## 1. Lambda 是什么

Lambda 是「匿名函数的简写」，用来把一段代码当成参数传出去。

```java
// 以前：匿名内部类
button.addActionListener(new ActionListener() {
    @Override
    public void actionPerformed(ActionEvent e) {
        System.out.println("点击了");
    }
});

// 现在：Lambda
button.addActionListener(e -> System.out.println("点击了"));
```

三段式结构：

```java
(参数) -> { 方法体 }
```

| 写法 | 例子 |
| --- | --- |
| 无参数 | `() -> System.out.println("hi")` |
| 一个参数 | `x -> x * 2` |
| 多个参数 | `(a, b) -> a + b` |
| 带类型 | `(int a, int b) -> a + b` |
| 多行方法体 | `(a, b) -> { int s = a + b; return s; }` |

规则：

- 参数类型可以省略（编译器推断）；
- 一个参数时括号可以省略；
- 方法体只有一行时可以省略 `{}` 和 `return`；
- 多行方法体必须写 `{}` 和 `return`。

---

## 2. 函数式接口

**只有一个抽象方法的接口**叫函数式接口，Lambda 就是它的实现。

```java
@FunctionalInterface
interface Calculator {
    int calc(int a, int b);
}
```

`@FunctionalInterface` 是可选的，作用是让编译器检查「是不是只有一个抽象方法」。

使用：

```java
Calculator add = (a, b) -> a + b;
Calculator mul = (a, b) -> a * b;

System.out.println(add.calc(3, 5));   // 8
System.out.println(mul.calc(3, 5));   // 15
```

为什么要求「只有一个抽象方法」：Lambda 没有名字，编译器只能靠「接口里唯一的那个抽象方法」来确定参数和返回值。

注意：`default` 方法、`static` 方法不算抽象方法，不影响函数式接口。

```java
@FunctionalInterface
interface Greeter {
    void greet(String name);          // 唯一抽象方法

    default void greetTwice(String n) {   // default 不算
        greet(n);
        greet(n);
    }

    static Greeter upper() {
        return name -> greet(name.toUpperCase());
    }
}
```

---

## 3. 常用内置函数式接口

JDK 在 `java.util.function` 里准备了一批，直接拿来用，不用自己定义。

| 接口 | 参数 | 返回 | 用途 |
| --- | --- | --- | --- |
| `Function<T, R>` | T | R | 转换 |
| `BiFunction<T, U, R>` | T, U | R | 两个参数转换 |
| `Consumer<T>` | T | void | 消费（打印、保存） |
| `BiConsumer<T, U>` | T, U | void | 两个参数消费 |
| `Supplier<T>` | 无 | T | 提供（工厂、懒加载） |
| `Predicate<T>` | T | boolean | 判断 |
| `BiPredicate<T, U>` | T, U | boolean | 两参数判断 |
| `UnaryOperator<T>` | T | T | 同类型转换 |
| `BinaryOperator<T>` | T, T | T | 同类型合并 |
| `Runnable` | 无 | void | 无参无返回 |
| `Comparator<T>` | T, T | int | 比较 |

用起来：

```java
Function<String, Integer> len = s -> s.length();
len.apply("hello");                    // 5

Consumer<String> printer = s -> System.out.println(s);
printer.accept("hello");

Supplier<LocalDate> today = () -> LocalDate.now();
today.get();

Predicate<Integer> isAdult = age -> age >= 18;
isAdult.test(20);                      // true

UnaryOperator<String> upper = s -> s.toUpperCase();
upper.apply("abc");                    // "ABC"

BinaryOperator<Integer> sum = (a, b) -> a + b;
sum.apply(1, 2);                       // 3
```

自定义函数式接口（需要传两个以上参数或特殊语义时）：

```java
@FunctionalInterface
interface TriFunction<A, B, C, R> {
    R apply(A a, B b, C c);
}

TriFunction<Integer, Integer, Integer, Integer> add3 = (a, b, c) -> a + b + c;
add3.apply(1, 2, 3);                   // 6
```

---

## 4. 方法引用

如果 Lambda 只是「调用一个已有方法」，可以写成方法引用：`::`。

```java
// Lambda
list.forEach(s -> System.out.println(s));

// 方法引用
list.forEach(System.out::println);
```

四种形式：

| 形式 | 例子 | 等价 Lambda |
| --- | --- | --- |
| 静态方法 | `Integer::parseInt` | `s -> Integer.parseInt(s)` |
| 实例方法（特定对象） | `System.out::println` | `s -> System.out.println(s)` |
| 实例方法（任意对象） | `String::toUpperCase` | `s -> s.toUpperCase()` |
| 构造方法 | `ArrayList::new` | `() -> new ArrayList<>()` |

对比示例：

```java
// 静态
Function<String, Integer> f1 = Integer::parseInt;

// 特定对象
Consumer<String> f2 = System.out::println;

// 任意对象的实例方法（第一个参数是调用者）
Function<String, String> f3 = String::toUpperCase;

// 构造方法
Supplier<ArrayList<String>> f4 = ArrayList::new;
Function<String, Integer> f5 = Integer::valueOf;
```

有参数的方法也可以：

```java
BiFunction<String, String, Boolean> startsWith = String::startsWith;
startsWith.apply("hello", "he");       // true
```

---

## 5. 变量捕获

Lambda 可以使用外部的局部变量，但这个变量必须是 **effectively final**（初始化后没再改过）。

```java
int base = 10;                     // 没再修改，OK
Function<Integer, Integer> add = x -> x + base;
```

```java
int base = 10;
base = 20;                         // 编译报错：不是 effectively final
Function<Integer, Integer> add = x -> x + base;
```

为什么：Lambda 可能在不同线程执行，如果外部变量能被改，就有线程安全问题。

需要「修改外部变量」时的三种做法：

```java
// ① 用数组（技巧）
int[] counter = {0};
list.forEach(x -> counter[0]++);

// ② 用 AtomicInteger
AtomicInteger count = new AtomicInteger();
list.forEach(x -> count.incrementAndGet());

// ③ 用 forEach 之外的聚合（推荐）
long count2 = list.stream().count();
```

成员变量不受限制：

```java
public class Demo {
    private int total = 0;

    void addAll(List<Integer> list) {
        list.forEach(x -> total += x);   // 成员变量可以改
    }
}
```

---

## 6. Lambda 与匿名类的区别

| | 匿名类 | Lambda |
| --- | --- | --- |
| 写法 | 啰嗦 | 简洁 |
| 适用 | 任意接口/抽象类 | 只能用于函数式接口 |
| `this` | 指匿名类自己 | 指外层对象 |
| 编译产物 | 单独的 class 文件 | 用 `invokedynamic`，运行时生成 |
| 闭包变量 | 同样要 effectively final | 同 |

`this` 的差异最容易踩：

```java
public class Demo {
    private String name = "外层";

    void test() {
        Runnable r1 = new Runnable() {
            private String name = "匿名类";
            @Override
            public void run() {
                System.out.println(this.name);   // "匿名类"
            }
        };

        Runnable r2 = () -> System.out.println(this.name);   // "外层"
    }
}
```

---

## 7. 本卷小结与练习

### 小结

| 主题 | 记住这一句 |
| --- | --- |
| Lambda | `(参数) -> 表达式`，实现函数式接口 |
| 函数式接口 | 只有一个抽象方法，`@FunctionalInterface` |
| 内置接口 | `Function`、`Consumer`、`Supplier`、`Predicate` |
| 方法引用 | `::`，Lambda 的简写 |
| 变量捕获 | 外部局部变量必须 effectively final |
| 区别 | Lambda 的 `this` 指外层 |

### 练习

1. 用 Lambda 实现一个 `Comparator`，按字符串长度排序；
2. 把一段匿名内部类改写成 Lambda + 方法引用；
3. 自定义一个 `TriFunction` 函数式接口并使用；
4. 在 Lambda 里修改外部计数器，分别用数组和 `AtomicInteger` 实现。

---
