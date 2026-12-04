# Java 进阶特性使用手册（卷二：Stream 流式调用）

> Stream 让你用「声明式」的方式处理集合：过滤、转换、排序、分组、汇总，
> 不用写一堆 for 循环和临时变量。

---

## 目录

1. [Stream 是什么](#1-stream-是什么)
2. [创建流](#2-创建流)
3. [中间操作](#3-中间操作)
4. [终止操作](#4-终止操作)
5. [Collectors 收集器](#5-collectors-收集器)
6. [惰性求值与流不可复用](#6-惰性求值与流不可复用)
7. [并行流](#7-并行流)
8. [常见坑与性能](#8-常见坑与性能)
9. [实战：数据处理](#9-实战数据处理)
10. [本卷小结与练习](#10-本卷小结与练习)

---

## 1. Stream 是什么

Stream 是「数据流水线」：从数据源出发，经过若干中间操作，最后用终止操作得到结果。

```java
List<String> names = List.of("小明", "小红", "小刚");

List<String> result = names.stream()
        .filter(name -> name.startsWith("小"))   // 中间操作
        .map(String::toUpperCase)                // 中间操作
        .collect(Collectors.toList());           // 终止操作
```

和集合的区别：

| | 集合 | Stream |
| --- | --- | --- |
| 关注点 | 存数据 | 处理数据 |
| 执行 | 立刻 | 惰性（有终止操作才执行） |
| 能否重复用 | 可以 | 不能，用完就废 |
| 是否修改原数据 | 看操作 | 不改原集合 |

一句话：**集合负责「有」，Stream 负责「算」。**

---

## 2. 创建流

```java
// ① 集合
List<String> list = List.of("a", "b");
Stream<String> s1 = list.stream();

// ② 数组
int[] arr = {1, 2, 3};
IntStream s2 = Arrays.stream(arr);

// ③ 直接给值
Stream<String> s3 = Stream.of("a", "b", "c");

// ④ 生成
Stream<Integer> s4 = Stream.iterate(0, n -> n + 2).limit(5);   // 0 2 4 6 8
Stream<Double> s5 = Stream.generate(Math::random).limit(3);

// ⑤ 范围
IntStream.range(1, 5);          // 1 2 3 4（不含 5）
IntStream.rangeClosed(1, 5);    // 1 2 3 4 5

// ⑥ 空流
Stream<String> empty = Stream.empty();
```

---

## 3. 中间操作

中间操作返回新的 Stream，可以链式调用。

| 方法 | 作用 | 例子 |
| --- | --- | --- |
| `filter` | 过滤 | `filter(x -> x > 0)` |
| `map` | 一对一转换 | `map(String::toUpperCase)` |
| `flatMap` | 一对多展开 | `flatMap(list -> list.stream())` |
| `distinct` | 去重 | `distinct()` |
| `sorted` | 排序 | `sorted()` / `sorted(Comparator)` |
| `limit` | 取前 n 个 | `limit(5)` |
| `skip` | 跳过前 n 个 | `skip(2)` |
| `peek` | 偷看（调试用） | `peek(System.out::println)` |

### 3.1 filter

```java
List<Integer> nums = List.of(1, 2, 3, 4, 5);
List<Integer> even = nums.stream()
        .filter(n -> n % 2 == 0)
        .collect(Collectors.toList());   // [2, 4]
```

### 3.2 map

```java
List<String> names = List.of("a", "b");
List<Integer> lengths = names.stream()
        .map(String::length)
        .collect(Collectors.toList());   // [1, 1]
```

### 3.3 flatMap

「一对多」：把每个元素展开成一个流，再合并。

```java
List<List<Integer>> nested = List.of(List.of(1, 2), List.of(3, 4));
List<Integer> flat = nested.stream()
        .flatMap(List::stream)
        .collect(Collectors.toList());   // [1, 2, 3, 4]

// 字符串拆成单词
List<String> words = List.of("hello world", "java stream").stream()
        .flatMap(line -> Arrays.stream(line.split(" ")))
        .collect(Collectors.toList());   // [hello, world, java, stream]
```

`map` 是「一个变成一个」，`flatMap` 是「一个变成多个再摊平」。

### 3.4 sorted

```java
List<Integer> nums = List.of(3, 1, 2);

nums.stream().sorted().collect(Collectors.toList());                       // [1,2,3]
nums.stream().sorted(Comparator.reverseOrder()).collect(Collectors.toList()); // [3,2,1]

// 按对象字段排序
users.stream()
     .sorted(Comparator.comparing(User::getAge))
     .collect(Collectors.toList());
```

### 3.5 limit / skip

```java
nums.stream().limit(2);      // 前 2 个
nums.stream().skip(1);       // 跳过第 1 个
nums.stream().skip(2).limit(2);   // 分页
```

### 3.6 peek（调试）

```java
list.stream()
    .peek(x -> System.out.println("原始：" + x))
    .filter(x -> x > 0)
    .peek(x -> System.out.println("过滤后：" + x))
    .collect(Collectors.toList());
```

`peek` 主要用于调试，别拿它做业务逻辑（可能被优化掉）。

---

## 4. 终止操作

终止操作触发执行，返回结果（不再是 Stream）。

| 方法 | 返回 | 作用 |
| --- | --- | --- |
| `forEach` | void | 遍历 |
| `collect` | 集合/其他 | 收集 |
| `count` | long | 计数 |
| `reduce` | 值 | 归约 |
| `min` / `max` | Optional | 最小/最大 |
| `anyMatch` | boolean | 是否有匹配 |
| `allMatch` | boolean | 是否全部匹配 |
| `noneMatch` | boolean | 是否没有匹配 |
| `findFirst` | Optional | 第一个 |
| `findAny` | Optional | 任意一个（并行时） |
| `toArray` | 数组 | 转数组 |

```java
List<Integer> nums = List.of(1, 2, 3, 4, 5);

nums.stream().count();                        // 5
nums.stream().anyMatch(n -> n > 4);           // true
nums.stream().allMatch(n -> n > 0);           // true
nums.stream().noneMatch(n -> n > 10);         // true
nums.stream().findFirst();                    // Optional[1]
nums.stream().max(Integer::compare);          // Optional[5]

// reduce：求和
int sum = nums.stream().reduce(0, Integer::sum);          // 15
int sum2 = nums.stream().reduce(0, (a, b) -> a + b);

// 字符串拼接（reduce 版）
String joined = nums.stream()
        .map(String::valueOf)
        .reduce("", (a, b) -> a.isEmpty() ? b : a + "," + b);
```

`Optional` 处理「可能为空」：

```java
Optional<Integer> max = nums.stream().max(Integer::compare);
max.ifPresent(v -> System.out.println("最大值：" + v));
int value = max.orElse(0);
```

---

## 5. Collectors 收集器

`collect` 最常用的伙伴，`java.util.stream.Collectors` 提供了一批现成的。

### 5.1 收集成集合

```java
List<String> list = stream.collect(Collectors.toList());
Set<String> set = stream.collect(Collectors.toSet());

// 指定实现类
List<String> arrayList = stream.collect(Collectors.toCollection(ArrayList::new));

// 不可变列表（JDK 10+）
List<String> immutable = stream.collect(Collectors.toUnmodifiableList());

// JDK 16+ 可以直接
List<String> direct = stream.toList();
```

### 5.2 收集成 Map

```java
Map<Integer, String> idToName = users.stream()
        .collect(Collectors.toMap(
                User::getId,       // key
                User::getName,     // value
                (a, b) -> a        // 键冲突时保留哪个
        ));
```

不写冲突处理函数时，遇到重复 key 会抛 `IllegalStateException`。

### 5.3 分组

```java
// 按城市分组
Map<String, List<User>> byCity = users.stream()
        .collect(Collectors.groupingBy(User::getCity));

// 分组后计数
Map<String, Long> countByCity = users.stream()
        .collect(Collectors.groupingBy(User::getCity, Collectors.counting()));

// 分组后求平均
Map<String, Double> avgAge = users.stream()
        .collect(Collectors.groupingBy(
                User::getCity,
                Collectors.averagingDouble(User::getAge)));

// 分组后收集指定字段
Map<String, List<String>> namesByCity = users.stream()
        .collect(Collectors.groupingBy(
                User::getCity,
                Collectors.mapping(User::getName, Collectors.toList())));
```

### 5.4 分区（分成两组）

```java
Map<Boolean, List<User>> adult = users.stream()
        .collect(Collectors.partitioningBy(u -> u.getAge() >= 18));
// adult.get(true) 是成年的，get(false) 是未成年的
```

### 5.5 拼接

```java
String joined = names.stream().collect(Collectors.joining(", "));
String withPrefix = names.stream().collect(Collectors.joining(", ", "[", "]"));
// [a, b, c]
```

### 5.6 数学汇总

```java
IntSummaryStatistics stat = nums.stream()
        .collect(Collectors.summarizingInt(Integer::intValue));

stat.getCount();     // 个数
stat.getSum();       // 总和
stat.getMax();       // 最大
stat.getMin();       // 最小
stat.getAverage();   // 平均
```

### 5.7 常用收集器一览

| 收集器 | 结果 |
| --- | --- |
| `toList()` | `List` |
| `toSet()` | `Set` |
| `toMap(k, v)` | `Map` |
| `groupingBy(f)` | `Map<K, List<T>>` |
| `partitioningBy(p)` | `Map<Boolean, List<T>>` |
| `joining(", ")` | `String` |
| `counting()` | `Long` |
| `summingInt` / `summingDouble` | 数值 |
| `averagingInt` / `averagingDouble` | 平均 |
| `mapping(f, downstream)` | 先转换再收集 |

---

## 6. 惰性求值与流不可复用

### 6.1 惰性

没有终止操作，中间操作一行都不执行：

```java
Stream<Integer> s = list.stream()
        .filter(x -> {
            System.out.println("过滤 " + x);
            return x > 0;
        });
// 到这里没有任何输出

s.collect(Collectors.toList());   // 这时才执行
```

### 6.2 流只能用一次

```java
Stream<String> s = list.stream();
s.forEach(System.out::println);
s.count();          // IllegalStateException: stream has already been operated upon or closed
```

要再用，就重新 `list.stream()`。

---

## 7. 并行流

`parallelStream()` 把任务拆到多个线程执行。

```java
long count = list.parallelStream()
        .filter(x -> x > 0)
        .count();
```

要点：

| 点 | 说明 |
| --- | --- |
| 底层 | `ForkJoinPool.commonPool()` |
| 适用 | 数据量大、计算密集、无共享状态 |
| 不适用 | 数据量小、有 IO、需要顺序 |
| 顺序 | `forEach` 不保证顺序，`forEachOrdered` 保证 |
| 线程安全 | 不要在并行流里改共享变量 |

```java
// 错误：并行流里改普通集合
List<Integer> result = new ArrayList<>();
list.parallelStream().forEach(result::add);   // 线程不安全！

// 正确：collect
List<Integer> result2 = list.parallelStream()
        .filter(x -> x > 0)
        .collect(Collectors.toList());
```

数据量小时，并行反而更慢（线程调度开销 > 收益）。

---

## 8. 常见坑与性能

| 坑 | 现象 | 解决 |
| --- | --- | --- |
| 复用流 | `IllegalStateException` | 每次重新 `stream()` |
| 在流里改外部集合 | 并发修改异常 | 用 `collect` |
| `forEach` 里做 IO | 慢 | 用普通 for 或分批 |
| 并行流改共享变量 | 数据错乱 | 用 `collect` / 线程安全容器 |
| `peek` 当业务逻辑 | 有时不执行 | 用 `map` 或 `forEach` |
| 装箱开销 | `Stream<Integer>` 比 `IntStream` 慢 | 用 `IntStream`/`LongStream` |
| 大量 `boxed` | 性能下降 | 尽量用原始类型流 |
| 排序大集合 | 内存高 | 考虑数据库排序 |

性能建议：

```java
// 用原始类型流避免装箱
IntStream.range(1, 1_000_000).sum();

// 数据量小就别并行
if (list.size() > 10_000) {
    list.parallelStream()...
}
```

---

## 9. 实战：数据处理

### 9.1 统计与分组

```java
record Record(String device, double temp, String date) {}

List<Record> records = List.of(
        new Record("a", 26.4, "2026-01-01"),
        new Record("b", 27.1, "2026-01-01"),
        new Record("a", 30.2, "2026-01-02")
);

// 每个设备的平均温度
Map<String, Double> avgByDevice = records.stream()
        .collect(Collectors.groupingBy(
                Record::device,
                Collectors.averagingDouble(Record::temp)));

// 高温记录（>30）按天分组
Map<String, List<Record>> hotByDate = records.stream()
        .filter(r -> r.temp() > 30)
        .collect(Collectors.groupingBy(Record::date));

// 最高温度那条
Optional<Record> hottest = records.stream()
        .max(Comparator.comparingDouble(Record::temp));
```

### 9.2 列表转 Map

```java
Map<String, Double> deviceToTemp = records.stream()
        .collect(Collectors.toMap(
                Record::device,
                Record::temp,
                Math::max));      // 同设备取较大值
```

### 9.3 去重与排序

```java
List<String> devices = records.stream()
        .map(Record::device)
        .distinct()
        .sorted()
        .collect(Collectors.toList());
```

### 9.4 分页

```java
int page = 2, size = 10;
List<Record> pageData = records.stream()
        .sorted(Comparator.comparing(Record::date))
        .skip((long) (page - 1) * size)
        .limit(size)
        .collect(Collectors.toList());
```

### 9.5 校验与判断

```java
boolean hasHot = records.stream().anyMatch(r -> r.temp() > 30);
boolean allValid = records.stream().allMatch(r -> r.temp() >= -50 && r.temp() <= 100);
boolean noneEmpty = records.stream().noneMatch(r -> r.device().isEmpty());
```

---

## 10. 本卷小结与练习

### 小结

| 主题 | 记住这一句 |
| --- | --- |
| Stream | 数据流水线，不改原集合 |
| 创建 | `list.stream()`、`Stream.of`、`Arrays.stream` |
| 中间操作 | `filter`/`map`/`flatMap`/`sorted`/`limit` |
| 终止操作 | `collect`/`count`/`reduce`/`anyMatch`/`findFirst` |
| 收集器 | `toList`/`toMap`/`groupingBy`/`joining` |
| 惰性 | 没有终止操作就不执行 |
| 不可复用 | 一个流只能用一次 |
| 并行 | 数据大再考虑，别改共享变量 |

### 练习

1. 用 Stream 找出列表中所有偶数并求和；
2. 把用户列表按城市分组，统计每组的平均年龄；
3. 把字符串列表转成「长度 → 该长度的字符串列表」的 Map；
4. 用 `reduce` 实现字符串拼接，不用 `Collectors.joining`。

---
