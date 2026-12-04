# 集合类使用手册（Map与哈希）

> 本卷内容：HashMap 原理与操作、遍历删除、HashSet、Hashtable、LinkedHashMap、TreeMap、equals/hashCode

## 目录

1. [5. HashMap 内部原理](#5-hashmap-内部原理)
2. [6. HashMap 常用操作](#6-hashmap-常用操作)
3. [7. HashMap 遍历与删除](#7-hashmap-遍历与删除)
4. [8. HashSet 与去重](#8-hashset-与去重)
5. [9. Hashtable：老式线程安全 Map](#9-hashtable老式线程安全-map)
6. [10. LinkedHashMap 与 LRU 缓存](#10-linkedhashmap-与-lru-缓存)
7. [11. TreeMap 与 TreeSet](#11-treemap-与-treeset)
8. [12. equals 与 hashCode](#12-equals-与-hashcode)

---

## 5. HashMap 内部原理

理解原理，才知道为什么「初始容量」和「hashCode」重要。

### 5.1 结构

```
数组（桶数组 table）
 ├── [0] → 链表/红黑树 → 节点(key, value, hash, next)
 ├── [1] → null
 ├── [2] → 节点
 ...
```

- 每个元素存在「桶」里，桶的位置由 `key.hashCode()` 计算；
- 同一个桶里的多个元素用**链表**串起来；
- JDK 8 起，链表长度 ≥ 8 且数组长度 ≥ 64 时，转成**红黑树**（查询从 O(n) 变 O(log n)）。

### 5.2 定位过程

```java
// 简化版
int hash = key.hashCode();
int index = (数组长度 - 1) & hash;   // 等价于 hash % 长度，但更快
```

- 数组长度总是 2 的幂（16、32、64…），这样 `&` 才等价于取模；
- `hash` 还会做一次扰动（高 16 位异或），减少冲突。

### 5.3 扩容

| 参数 | 默认值 | 说明 |
| --- | --- | --- |
| 初始容量 | 16 | 第一次 put 时创建 |
| 负载因子 | 0.75 | 元素数 > 容量 × 0.75 就扩容 |
| 扩容 | × 2 | 重新分配并迁移元素（rehash） |

```java
// 已知要放 1000 个元素，直接给容量，避免反复扩容
Map<String, Double> map = new HashMap<>(1024);
```

计算：预期元素数 / 0.75 + 1，向上取整到 2 的幂。1000 / 0.75 ≈ 1333 → 用 2048。

### 5.4 为什么 key 要用不可变对象

如果 key 放进去之后又改了内容（比如可变对象的字段变了），`hashCode` 变了，就再也找不到它——桶的位置对不上。

**规则**：作为 key 的对象，要么用 `String`、`Integer` 这类不可变类型，要么自己保证放进去之后不改。

---

## 6. HashMap 常用操作

```java
Map<String, Integer> count = new HashMap<>();

// ① 普通 get + 判空
Integer n = count.get("ems-01");
count.put("ems-01", n == null ? 1 : n + 1);

// ② getOrDefault：没有就给默认值
int m = count.getOrDefault("ems-01", 0) + 1;

// ③ putIfAbsent：不存在才放
count.putIfAbsent("ems-01", 0);

// ④ computeIfAbsent：不存在就计算一个放进去
Map<String, List<String>> byDevice = new HashMap<>();
byDevice.computeIfAbsent("ems-01", k -> new ArrayList<>()).add("record-1");

// ⑤ compute / merge：原子地更新
count.compute("ems-01", (k, v) -> v == null ? 1 : v + 1);
count.merge("ems-01", 1, Integer::sum);        // 计数首选
```

`merge` 是计数最简洁的写法：key 不存在就放 1，存在就把旧值和 1 相加。

| 方法 | 作用 |
| --- | --- |
| `put(k, v)` | 放，返回旧值 |
| `get(k)` | 取，没有返回 null |
| `getOrDefault(k, d)` | 取，没有返回 d |
| `putIfAbsent(k, v)` | k 不存在才放 |
| `computeIfAbsent(k, f)` | k 不存在才计算并放 |
| `compute(k, f)` | 总是计算并放 |
| `merge(k, v, f)` | 合并旧值和新值 |
| `remove(k)` | 删 |
| `replace(k, v)` | 存在才替换 |

---

## 7. HashMap 遍历与删除

### 7.1 四种遍历

```java
Map<String, Double> map = new HashMap<>();

// ① 遍历键值对（最常用）
for (Map.Entry<String, Double> e : map.entrySet()) {
    System.out.println(e.getKey() + " = " + e.getValue());
}

// ② 遍历键
for (String key : map.keySet()) {
    System.out.println(key);
}

// ③ 遍历值
for (Double v : map.values()) {
    System.out.println(v);
}

// ④ forEach（JDK 8+）
map.forEach((k, v) -> System.out.println(k + " = " + v));
```

### 7.2 遍历时删除

**错误写法**（会抛 `ConcurrentModificationException`）：

```java
for (String key : map.keySet()) {
    if (key.startsWith("ems")) {
        map.remove(key);        // 抛异常！
    }
}
```

三种正确写法：

```java
// ① Iterator
Iterator<Map.Entry<String, Double>> it = map.entrySet().iterator();
while (it.hasNext()) {
    Map.Entry<String, Double> e = it.next();
    if (e.getKey().startsWith("ems")) {
        it.remove();
    }
}

// ② removeIf（JDK 8+，只适用于 keySet/values/entrySet 的视图）
map.entrySet().removeIf(e -> e.getKey().startsWith("ems"));

// ③ 先收集要删的 key，再统一删
List<String> toRemove = new ArrayList<>();
for (String key : map.keySet()) {
    if (key.startsWith("ems")) {
        toRemove.add(key);
    }
}
toRemove.forEach(map::remove);
```

### 7.3 排序

```java
// 按 key 排序
List<String> keys = new ArrayList<>(map.keySet());
Collections.sort(keys);

// 按 value 排序（Top N 常用）
List<Map.Entry<String, Double>> entries = new ArrayList<>(map.entrySet());
entries.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));   // 降序
```

---

## 8. HashSet 与去重

### 8.1 HashSet 底层

`HashSet` 内部就是一个 `HashMap`，元素当 key，value 是一个固定的占位对象：

```java
// 简化版源码
public class HashSet<E> {
    private HashMap<E, Object> map = new HashMap<>();
    private static final Object PRESENT = new Object();

    public boolean add(E e) {
        return map.put(e, PRESENT) == null;   // 放成功返回 true
    }
}
```

所以：**HashSet 的去重能力来自 HashMap 的 key 唯一性**。

### 8.2 去重原理

```java
Set<String> set = new HashSet<>();
set.add("A");      // 新元素，size=1
set.add("A");      // hashCode 相同、equals 相等，加不进去
```

判断步骤：

1. 算 `hashCode`，找到桶；
2. 桶里有元素，逐个用 `equals` 比较；
3. 有相等的就认为重复，不加。

### 8.3 自定义对象去重

必须**同时重写 `equals` 和 `hashCode`**，否则会「去重失败」：

```java
public class Device {
    private String id;
    private String name;

    // 只重写 equals 不重写 hashCode：两个内容相同的对象 hashCode 不同，
    // 会落到不同的桶里，HashSet 认为它们是两个不同的元素。
}
```

正确写法：

```java
public class Device {
    private final String id;
    private final String name;

    public Device(String id, String name) {
        this.id = id;
        this.name = name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Device other = (Device) o;
        return Objects.equals(id, other.id) && Objects.equals(name, other.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name);
    }
}
```

用 IDEA 的 **Alt + Insert → equals() and hashCode()** 一键生成，比自己写靠谱。

---

## 9. Hashtable：老式线程安全 Map

`Hashtable` 是 JDK 1.0 就有的类，也是哈希表，但有几个特点：

```java
Hashtable<String, Double> table = new Hashtable<>();
table.put("ems-01", 26.4);
table.get("ems-01");
table.elements();              // Enumeration，老式遍历
```

### 9.1 和 HashMap 的区别

| | HashMap | Hashtable |
| --- | --- | --- |
| 出生 | JDK 1.2 | JDK 1.0 |
| 线程安全 | 否 | 是（每个方法都 `synchronized`） |
| null 键 | 允许 1 个 | **不允许**，抛 `NullPointerException` |
| null 值 | 允许 | **不允许** |
| 性能 | 快 | 慢（全表锁） |
| 遍历 | `Iterator` | `Iterator` / `Enumeration` |
| 推荐 | 日常使用 | 只在老代码里遇到 |

### 9.2 为什么不推荐

```java
Hashtable<String, Double> table = new Hashtable<>();
table.put("ems-01", null);       // NullPointerException！
```

即使单线程，`Hashtable` 也把每个操作加锁，性能比 `HashMap` 差。

**替代方案**：

| 场景 | 用什么 |
| --- | --- |
| 单线程 | `HashMap` |
| 多线程 | `ConcurrentHashMap` |
| 需要包一层同步 | `Collections.synchronizedMap(new HashMap<>())` |

> 注意：类名是 `Hashtable`（t 小写），不是 `HashTable`。写错会编译不过。

---

## 10. LinkedHashMap 与 LRU 缓存

`LinkedHashMap` 在 HashMap 基础上多了一条双向链表，能保持顺序。

```java
Map<String, Double> map = new LinkedHashMap<>();
map.put("b", 2.0);
map.put("a", 1.0);
map.put("c", 3.0);
// 遍历顺序：b, a, c（插入顺序）
```

构造时传 `accessOrder = true`，就变成「最近访问的排到最后」，可以拿来做 LRU 缓存：

```java
public class LruCache<K, V> extends LinkedHashMap<K, V> {
    private final int maxSize;

    public LruCache(int maxSize) {
        super(16, 0.75f, true);       // true = 按访问顺序
        this.maxSize = maxSize;
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > maxSize;      // 超过上限就删最老的
    }
}
```

```java
LruCache<String, Double> cache = new LruCache<>(3);
cache.put("a", 1.0);
cache.put("b", 2.0);
cache.put("c", 3.0);
cache.get("a");          // 访问 a，a 变成最新的
cache.put("d", 4.0);     // 超了，删掉最久没用的 b
```

注意：这个 LRU 缓存**不是线程安全**的，多线程要自己加锁或换 `ConcurrentHashMap` + 手写淘汰。

---

## 11. TreeMap 与 TreeSet

按 key 排序的 Map：

```java
Map<String, Double> map = new TreeMap<>();
map.put("c", 3.0);
map.put("a", 1.0);
map.put("b", 2.0);
// 遍历顺序：a, b, c

map.firstKey();              // "a"
map.lastKey();               // "c"
map.headMap("b");            // {"a":1.0}
map.tailMap("b");            // {"b":2.0,"c":3.0}
map.subMap("a", "c");        // {"a":1.0,"b":2.0}
```

自定义排序：

```java
Map<String, Double> map = new TreeMap<>(Comparator.reverseOrder());
// 或者按长度排序
Map<String, Double> byLength = new TreeMap<>(Comparator.comparingInt(String::length));
```

TreeSet 类似：

```java
Set<Integer> set = new TreeSet<>(Comparator.reverseOrder());
set.add(1);
set.add(3);
set.add(2);
// 遍历：3, 2, 1
```

要点：

- key 必须可比较（实现 `Comparable`）或提供 `Comparator`，否则抛 `ClassCastException`；
- 不允许 null key；
- 性能 O(log n)，比 HashMap 慢，但能排序、能按范围查。

---

## 12. equals 与 hashCode

### 12.1 约定

| 规则 | 说明 |
| --- | --- |
| `equals` 相等 → `hashCode` 必须相等 | 否则 HashSet/HashMap 会重复 |
| `hashCode` 相等 → `equals` 不一定相等 | 叫哈希冲突，正常现象 |
| 重写 `equals` 必须重写 `hashCode` | 标准要求 |
| 用于 key 的对象要不可变 | 否则放进去后找不到 |

### 12.2 例子：为什么必须一起重写

```java
public class Point {
    int x;
    int y;

    @Override
    public boolean equals(Object o) {
        return o instanceof Point p && p.x == x && p.y == y;
    }
    // 没重写 hashCode：默认用地址，两个 x、y 相同的对象 hashCode 不同
}

Set<Point> set = new HashSet<>();
set.add(new Point(1, 2));
set.add(new Point(1, 2));     // 内容相同，但 hashCode 不同，被当成两个元素
System.out.println(set.size());   // 2，去重失败
```

重写 `hashCode` 之后才是 1。

### 12.3 生成的写法

```java
@Override
public int hashCode() {
    return Objects.hash(x, y);      // JDK 7+，简单可靠
}

// 或者手写（性能略好）
@Override
public int hashCode() {
    int result = Integer.hashCode(x);
    result = 31 * result + Integer.hashCode(y);
    return result;
}
```

---

---

## 本卷小结与练习

### 小结

| 主题 | 记住这一句 |
| --- | --- |
| HashMap | 数组 + 链表 + 红黑树，默认 16、0.75 |
| 操作 | `putIfAbsent`/`computeIfAbsent`/`merge` 是原子的 |
| 遍历 | `entrySet`，删除用 `Iterator` |
| HashSet | 底层就是 HashMap，去重靠 `equals` + `hashCode` |
| Hashtable | 老式全表锁，不允许 null，别用 |
| LinkedHashMap | 保持顺序，可做 LRU |
| TreeMap | 按 key 排序，能范围查询 |

### 练习

1. 用 `merge` 统计每个设备的报警次数；
2. 写一个 `LruCache`，容量 3，验证淘汰顺序；
3. 自定义 `Device` 类，重写 `equals`/`hashCode`，放进 `HashSet` 验证去重。

