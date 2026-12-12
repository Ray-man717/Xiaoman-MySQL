# JavaFX 使用手册（卷四：CSS 样式指南）

> JavaFX 支持 CSS，但不是 Web CSS：属性都带 `-fx-` 前缀，没有 `transition`、`box-shadow`、`flex`。
> 这一卷把「怎么让 JavaFX 界面好看」讲透：选择器、属性、伪类、控件样式、主题、调试。

---

## 目录

1. [JavaFX CSS 与 Web CSS 的区别](#1-javafx-css-与-web-css-的区别)
2. [三种引入方式](#2-三种引入方式)
3. [选择器](#3-选择器)
4. [属性体系](#4-属性体系)
5. [颜色与渐变](#5-颜色与渐变)
6. [字体与文字](#6-字体与文字)
7. [背景、边框、圆角、阴影](#7-背景边框圆角阴影)
8. [内边距与尺寸](#8-内边距与尺寸)
9. [伪类与状态](#9-伪类与状态)
10. [常用控件样式](#10-常用控件样式)
11. [样式类与复用](#11-样式类与复用)
12. [CSS 变量与主题](#12-css-变量与主题)
13. [优先级与层叠](#13-优先级与层叠)
14. [动画怎么做](#14-动画怎么做)
15. [调试与常见坑](#15-调试与常见坑)
16. [完整示例：登录窗口换肤](#16-完整示例登录窗口换肤)
17. [速查表](#17-速查表)
18. [本卷小结与练习](#18-本卷小结与练习)

---

## 1. JavaFX CSS 与 Web CSS 的区别

| 能力 | Web CSS | JavaFX CSS |
| --- | --- | --- |
| 属性前缀 | 无 | **必须有 `-fx-`** |
| 选择器 | 很全 | 基本够用 |
| `transition` | 支持 | **不支持**（用 `Timeline`） |
| `animation` | 支持 | **不支持** |
| `box-shadow` | 支持 | 用 `-fx-effect` |
| `flex` / `grid` | 支持 | 不支持（用 `VBox`/`HBox`/`GridPane`） |
| 媒体查询 | 支持 | 不支持 |
| `css变量` | 支持 | 支持 looked-up colors |
| `calc()` | 支持 | 不支持 |
| 单位 | 多 | `px`、`em`（部分） |

一句话：**写法像 CSS，属性名全变，能力少一半。**

---

## 2. 三种引入方式

### 2.1 外部样式表（推荐）

```java
Scene scene = new Scene(root);
scene.getStylesheets().add(
        getClass().getResource("/css/app.css").toExternalForm());
```

FXML 里：

```xml
<AnchorPane stylesheets="@../css/app.css">
```

### 2.2 内联样式

```java
label.setStyle("-fx-text-fill: red; -fx-font-size: 16px;");
```

FXML：

```xml
<Label text="提示" style="-fx-text-fill: #d93025;"/>
```

### 2.3 样式类（配合外部 CSS）

```java
button.getStyleClass().add("primary-btn");
```

FXML：

```xml
<Button text="登录" styleClass="primary-btn"/>
```

### 2.4 三种方式对比

| 方式 | 复用 | 优先级 | 适合 |
| --- | --- | --- | --- |
| 外部样式表 | 高 | 低 | 全局样式 |
| 样式类 | 高 | 中 | 组件变体 |
| 内联 | 低 | 最高 | 临时/动态 |

---

## 3. 选择器

### 3.1 类型选择器

按控件类名：

```css
Button { -fx-font-size: 14px; }
Label { -fx-text-fill: #333; }
TableView { -fx-background-color: white; }
```

### 3.2 类选择器（styleClass）

```css
.button { -fx-font-size: 14px; }          /* 所有按钮 */
.card { -fx-background-color: white; }    /* 自定义样式类 */
.primary-btn { -fx-background-color: #2f6fdd; }
```

注意：`.button` 是 JavaFX 内置给 `Button` 的默认样式类，所有按钮都有。

### 3.3 ID 选择器

```css
#loginBtn { -fx-font-weight: bold; }
```

```java
button.setId("loginBtn");
```

### 3.4 后代与子元素

```css
.root .label { -fx-text-fill: #666; }          /* root 里所有 label */
.card > .label { -fx-text-fill: #333; }        /* 直接子元素 */
```

### 3.5 逗号分组

```css
.button, .text-field {
    -fx-font-family: "Microsoft YaHei";
}
```

### 3.6 选择器速查

| 写法 | 选中 |
| --- | --- |
| `Button` | 所有按钮 |
| `.button` | styleClass 含 button |
| `#id` | 指定 id |
| `.a .b` | a 的后代 b |
| `.a > .b` | a 的直接子 b |
| `:hover` | 悬停状态 |

---

## 4. 属性体系

### 4.1 命名规律

**属性 = `-fx-` + CSS 属性名（用短横线）**：

| 想改 | CSS 属性 | Java 方法 |
| --- | --- | --- |
| 文字颜色 | `-fx-text-fill` | `setTextFill()` |
| 背景 | `-fx-background-color` | `setBackground()` |
| 字号 | `-fx-font-size` | `setFont()` |
| 内边距 | `-fx-padding` | `setPadding()` |
| 对齐 | `-fx-alignment` | `setAlignment()` |
| 边框 | `-fx-border-color` | `setBorder()` |

### 4.2 常用属性表

| 类别 | 属性 |
| --- | --- |
| 文字 | `-fx-text-fill`、`-fx-font-size`、`-fx-font-family`、`-fx-font-weight`、`-fx-font-style` |
| 背景 | `-fx-background-color`、`-fx-background-radius`、`-fx-background-image`、`-fx-background-size`、`-fx-background-position`、`-fx-background-repeat` |
| 边框 | `-fx-border-color`、`-fx-border-width`、`-fx-border-radius`、`-fx-border-style` |
| 尺寸 | `-fx-padding`、`-fx-pref-width`、`-fx-pref-height`、`-fx-min-width`、`-fx-max-width` |
| 布局 | `-fx-alignment`、`-fx-spacing`、`-fx-hgap`、`-fx-vgap` |
| 效果 | `-fx-effect`、`-fx-opacity`、`-fx-cursor` |
| 其他 | `-fx-skin`、`-fx-focus-color`、`-fx-faint-focus-color` |

### 4.3 注意

- JavaFX 没有 `color`、`background`、`margin`、`border` 这些 Web 名字；
- `margin` 不存在，间距用容器的 `-fx-spacing` 或 `-fx-padding`；
- 属性拼错**不会报错**，只是不生效（调试时要仔细）。

---

## 5. 颜色与渐变

### 5.1 颜色写法

```css
.label { -fx-text-fill: #333; }              /* 十六进制 */
.label2 { -fx-text-fill: #333333; }          /* 完整写法 */
.label3 { -fx-text-fill: rgb(51, 51, 51); }
.label4 { -fx-text-fill: rgba(0, 0, 0, 0.6); }  /* 带透明度 */
.label5 { -fx-text-fill: black; }            /* 颜色名 */
.label6 { -fx-text-fill: transparent; }      /* 透明 */
```

### 5.2 derive：基于某色派生

```css
.button {
    -fx-background-color: derive(#2f6fdd, 20%);   /* 变亮 20% */
}
.button:hover {
    -fx-background-color: derive(#2f6fdd, -15%);  /* 变暗 15% */
}
```

比手动算色号方便。

### 5.3 线性渐变

```css
.hero {
    -fx-background-color: linear-gradient(to bottom, #667eea, #764ba2);
}

.button {
    -fx-background-color: linear-gradient(to right, #36d1dc, #5b86e5);
}

/* 斜向 */
.header {
    -fx-background-color: linear-gradient(to bottom right, #f6d365, #fda085);
}
```

### 5.4 径向渐变

```css
.glow {
    -fx-background-color: radial-gradient(center 50% 50%, radius 60%, #fff, #2f6fdd);
}
```

### 5.5 多段渐变

```css
.bar {
    -fx-background-color: linear-gradient(to right,
        #4caf50 0%, #ffc107 50%, #f44336 100%);
}
```

---

## 6. 字体与文字

### 6.1 基本属性

```css
.label {
    -fx-font-family: "Microsoft YaHei", "PingFang SC", sans-serif;
    -fx-font-size: 14px;
    -fx-font-weight: bold;          /* normal / bold / 100-900 */
    -fx-font-style: italic;         /* normal / italic */
    -fx-text-fill: #333;
}
```

### 6.2 中文乱码/方块

JavaFX 默认字体不一定含中文，务必显式指定：

```css
.root {
    -fx-font-family: "Microsoft YaHei", "PingFang SC", "SimHei", sans-serif;
}
```

或者代码里：

```java
Font font = Font.font("Microsoft YaHei", 14);
label.setFont(font);
```

### 6.3 下划线、删除线

```css
.link {
    -fx-underline: true;
}
.strike {
    -fx-strikethrough: true;
}
```

### 6.4 文字对齐

```css
.label {
    -fx-alignment: center;          /* 容器内对齐 */
    -fx-text-alignment: center;     /* 多行文本内部对齐 */
}
```

### 6.5 文字截断

```css
.label {
    -fx-text-overrun: ellipsis;     /* 超出显示省略号 */
}
```

---

## 7. 背景、边框、圆角、阴影

### 7.1 背景

```css
.card {
    -fx-background-color: white;
    -fx-background-radius: 10;                       /* 圆角 */
    -fx-background-insets: 0;                        /* 背景内缩 */
}
```

多重背景（逗号分隔）：

```css
.button {
    -fx-background-color: #fff, #2f6fdd;
    -fx-background-insets: 0, 1;
    -fx-background-radius: 6, 5;
}
```

原理：第一层是外圈，第二层内缩 1px，做出「带边框」效果。

### 7.2 边框

```css
.input {
    -fx-border-color: #d0d7de;
    -fx-border-width: 1;
    -fx-border-radius: 6;
    -fx-border-style: solid;          /* solid / dashed / dotted */
}
```

四边分别设置：

```css
.box {
    -fx-border-color: #eee #ddd #ccc #bbb;   /* 上 右 下 左 */
    -fx-border-width: 1 1 1 1;
}
```

### 7.3 圆角

```css
.btn {
    -fx-background-radius: 6;
    -fx-border-radius: 6;
}
```

只设置背景圆角、不设置边框圆角，会出现「方角边框 + 圆角背景」，两个要一起改。

### 7.4 阴影

JavaFX 没有 `box-shadow`，用 `-fx-effect`：

```css
.card {
    -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.1), 10, 0, 0, 2);
}
```

参数说明：

```
dropshadow(类型, 颜色, 半径, 扩散, 偏移X, 偏移Y)
```

| 参数 | 说明 |
| --- | --- |
| 类型 | `gaussian`（高斯模糊）、`one-pass-box`、`three-pass-box` |
| 颜色 | 阴影颜色 |
| 半径 | 模糊半径（越大越散） |
| 扩散 | 阴影扩散程度 |
| 偏移 | X/Y 方向偏移 |

悬停加深：

```css
.card:hover {
    -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.18), 16, 0, 0, 4);
}
```

内阴影：

```css
.inset {
    -fx-effect: innershadow(gaussian, rgba(0, 0, 0, 0.2), 8, 0, 0, 1);
}
```

### 7.5 透明度

```css
.disabled-node {
    -fx-opacity: 0.5;
}
```

---

## 8. 内边距与尺寸

### 8.1 padding

```css
.btn {
    -fx-padding: 8 16 8 16;      /* 上 右 下 左 */
    -fx-padding: 8 16;           /* 上下 8，左右 16 */
    -fx-padding: 10;             /* 四边 10 */
}
```

### 8.2 尺寸

```css
.sidebar {
    -fx-pref-width: 240;
    -fx-min-width: 200;
    -fx-max-width: 300;
}

.header {
    -fx-pref-height: 56;
}
```

### 8.3 间距

`-fx-spacing` 用在 `VBox`/`HBox`，`-fx-hgap`/`-fx-vgap` 用在 `GridPane`：

```css
.vbox { -fx-spacing: 12; }
.grid { -fx-hgap: 10; -fx-vgap: 10; }
```

---

## 9. 伪类与状态

JavaFX 的伪类和 Web 类似，用 `:`。

### 9.1 常用伪类

| 伪类 | 触发 |
| --- | --- |
| `:hover` | 鼠标悬停 |
| `:focused` | 获得焦点 |
| `:pressed` | 按下 |
| `:disabled` | 禁用 |
| `:selected` | 选中（列表/表格行） |
| `:checked` | 勾选（CheckBox/RadioButton） |
| `:filled` | 进度条有进度 |
| `:empty` | 列表为空 |
| `:expanded` | 展开（TreeView/TitledPane） |
| `:show-mnemonics` | 显示助记符 |

### 9.2 按钮的完整状态

```css
.btn {
    -fx-background-color: #2f6fdd;
    -fx-text-fill: white;
    -fx-background-radius: 6;
}

.btn:hover {
    -fx-background-color: #1f5fd0;
}

.btn:pressed {
    -fx-background-color: #1749a8;
}

.btn:disabled {
    -fx-background-color: #ccc;
    -fx-text-fill: #888;
}

.btn:focused {
    -fx-effect: dropshadow(gaussian, rgba(47, 111, 221, 0.5), 8, 0, 0, 0);
}
```

### 9.3 输入框

```css
.text-field {
    -fx-background-color: white;
    -fx-border-color: #d0d7de;
    -fx-border-radius: 6;
    -fx-background-radius: 6;
    -fx-padding: 8 10;
}

.text-field:focused {
    -fx-border-color: #2f6fdd;
    -fx-effect: dropshadow(gaussian, rgba(47, 111, 221, 0.25), 6, 0, 0, 0);
}
```

### 9.4 表格行

```css
.table-row-cell:hover {
    -fx-background-color: #f5f7fa;
}

.table-row-cell:selected {
    -fx-background-color: #e8f0fe;
    -fx-text-fill: #333;
}
```

---

## 10. 常用控件样式

### 10.1 按钮

```css
.button {
    -fx-background-color: #2f6fdd;
    -fx-text-fill: white;
    -fx-font-size: 14px;
    -fx-padding: 8 20;
    -fx-background-radius: 6;
    -fx-cursor: hand;
}

.button:hover {
    -fx-background-color: derive(#2f6fdd, -10%);
}

.button:disabled {
    -fx-opacity: 0.6;
    -fx-cursor: default;
}
```

### 10.2 输入框 / 密码框 / 文本域

```css
.text-field, .password-field, .text-area {
    -fx-background-color: #fff;
    -fx-border-color: #d0d7de;
    -fx-border-width: 1;
    -fx-border-radius: 6;
    -fx-background-radius: 6;
    -fx-padding: 8 10;
    -fx-font-size: 14px;
}

.text-field:focused,
.password-field:focused,
.text-area:focused {
    -fx-border-color: #2f6fdd;
}
```

### 10.3 表格 TableView

```css
.table-view {
    -fx-background-color: white;
    -fx-border-color: #e5e7eb;
    -fx-border-radius: 8;
    -fx-padding: 0;
}

/* 表头 */
.table-view .column-header,
.table-view .column-header-background {
    -fx-background-color: #f5f7fa;
    -fx-border-color: transparent transparent #e5e7eb transparent;
}

.table-view .column-header .label {
    -fx-text-fill: #333;
    -fx-font-weight: bold;
}

/* 单元格 */
.table-view .table-cell {
    -fx-padding: 6 10;
    -fx-text-fill: #333;
}

/* 行 */
.table-row-cell {
    -fx-background-color: white;
    -fx-border-color: transparent transparent #f0f0f0 transparent;
}

.table-row-cell:hover {
    -fx-background-color: #fafbfc;
}

.table-row-cell:selected {
    -fx-background-color: #e8f0fe;
}

/* 滚动条 */
.table-view .scroll-bar:vertical {
    -fx-pref-width: 8;
}
```

### 10.4 列表 ListView

```css
.list-view {
    -fx-background-color: white;
    -fx-border-color: #e5e7eb;
    -fx-border-radius: 8;
}

.list-cell {
    -fx-padding: 8 12;
    -fx-background-color: white;
}

.list-cell:hover {
    -fx-background-color: #f5f7fa;
}

.list-cell:selected {
    -fx-background-color: #e8f0fe;
    -fx-text-fill: #333;
}
```

### 10.5 下拉框 ComboBox

```css
.combo-box {
    -fx-background-color: white;
    -fx-border-color: #d0d7de;
    -fx-border-radius: 6;
    -fx-background-radius: 6;
    -fx-padding: 4 8;
}

.combo-box .list-cell {
    -fx-padding: 4 8;
}

.combo-box-popup .list-view {
    -fx-background-color: white;
    -fx-border-color: #e5e7eb;
}

.combo-box-popup .list-cell:hover {
    -fx-background-color: #f5f7fa;
}
```

### 10.6 标签页 TabPane

```css
.tab-pane {
    -fx-tab-min-width: 80;
}

.tab-pane .tab {
    -fx-background-color: transparent;
    -fx-padding: 8 16;
}

.tab-pane .tab:selected {
    -fx-background-color: #e8f0fe;
    -fx-border-color: transparent transparent #2f6fdd transparent;
}

.tab-pane .tab .tab-label {
    -fx-text-fill: #666;
}

.tab-pane .tab:selected .tab-label {
    -fx-text-fill: #2f6fdd;
}
```

### 10.7 进度条与滑块

```css
.progress-bar > .bar {
    -fx-background-color: #2f6fdd;
    -fx-background-radius: 4;
}

.progress-bar > .track {
    -fx-background-color: #eef1f5;
    -fx-background-radius: 4;
}

.slider .track {
    -fx-background-color: #eef1f5;
}

.slider .thumb {
    -fx-background-color: #2f6fdd;
}
```

### 10.8 滚动条

```css
.scroll-bar:vertical {
    -fx-pref-width: 10;
}

.scroll-bar .thumb {
    -fx-background-color: #c7ccd3;
    -fx-background-radius: 5;
}

.scroll-bar .increment-button,
.scroll-bar .decrement-button {
    -fx-pref-height: 0;
    -fx-padding: 0;
}
```

### 10.9 提示 Tooltip

```css
.tooltip {
    -fx-background-color: #333;
    -fx-text-fill: white;
    -fx-background-radius: 4;
    -fx-padding: 6 10;
    -fx-font-size: 12px;
}
```

### 10.10 对话框与弹窗

```css
.dialog-pane {
    -fx-background-color: white;
}

.dialog-pane .header-panel {
    -fx-background-color: #f5f7fa;
}

.dialog-pane .button {
    -fx-padding: 6 16;
}
```

---

## 11. 样式类与复用

### 11.1 定义与使用

```css
/* 主按钮 */
.primary-btn {
    -fx-background-color: #2f6fdd;
    -fx-text-fill: white;
}

/* 危险按钮 */
.danger-btn {
    -fx-background-color: #d93025;
    -fx-text-fill: white;
}

/* 卡片 */
.card {
    -fx-background-color: white;
    -fx-background-radius: 10;
    -fx-padding: 16;
    -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.08), 10, 0, 0, 2);
}
```

```java
Button save = new Button("保存");
save.getStyleClass().add("primary-btn");

Button del = new Button("删除");
del.getStyleClass().add("danger-btn");
```

FXML：

```xml
<Button text="保存" styleClass="primary-btn"/>
```

### 11.2 多个样式类

```java
button.getStyleClass().addAll("btn", "primary-btn");
```

```css
.btn { -fx-padding: 8 16; -fx-background-radius: 6; }
.primary-btn { -fx-background-color: #2f6fdd; -fx-text-fill: white; }
```

组合复用，避免重复。

### 11.3 删除默认样式类

```java
// 不要这样做：会丢掉默认样式
button.getStyleClass().clear();

// 正确：加自己的类，用更具体的选择器覆盖
button.getStyleClass().add("my-btn");
```

---

## 12. CSS 变量与主题

JavaFX 用「looked-up colors」当变量，最典型的是 `-fx-base`：

### 12.1 内置变量

| 变量 | 作用 |
| --- | --- |
| `-fx-base` | 基础色（Modena 主题） |
| `-fx-background` | 背景色 |
| `-fx-control-inner-background` | 控件内部背景 |
| `-fx-text-base-color` | 基础文字色 |
| `-fx-accent` | 强调色（选中） |
| `-fx-focus-color` | 焦点色 |
| `-fx-faint-focus-color` | 焦点淡色 |

### 12.2 自定义变量

```css
.root {
    -my-primary: #2f6fdd;
    -my-text: #333;
    -my-border: #e5e7eb;
}

.button {
    -fx-background-color: -my-primary;
    -fx-text-fill: white;
}

.label {
    -fx-text-fill: -my-text;
}
```

变量定义在 `.root` 上，所有子节点都能用。

### 12.3 换主题色

```css
.root {
    -fx-base: #1e293b;               /* 整体变深 */
    -fx-accent: #38bdf8;
    -fx-focus-color: #38bdf8;
}
```

改 `-fx-base` 就能让整套控件换色，比逐个控件改省事。

### 12.4 内置主题

| 主题 | 说明 |
| --- | --- |
| Modena | 默认（JDK 8u40+） |
| Caspian | 老主题 |

```java
Application.setUserAgentStylesheet(
        Application.STYLESHEET_MODENA);
```

---

## 13. 优先级与层叠

### 13.1 优先级顺序

```
内联 style（最高）
  ↓
场景 stylesheets
  ↓
用户代理样式（Modena 默认）
  ↓
继承（最低）
```

### 13.2 同优先级

后加载的样式表覆盖先加载的；同一文件里后写的覆盖先写的。

### 13.3 怎么改 Modena 的默认样式

Modena 的选择器比较具体（如 `.table-view .column-header`），要覆盖它：

```css
/* 不够具体，可能被覆盖 */
.column-header { -fx-background-color: #eee; }

/* 更具体，能覆盖 */
.table-view .column-header {
    -fx-background-color: #eee;
}
```

### 13.4 强制覆盖

```java
node.setStyle("-fx-background-color: red;");   // 内联最高
```

但内联难维护，优先用更具体的选择器。

---

## 14. 动画怎么做

JavaFX CSS **不支持** `transition` 和 `animation`，动画要用代码：

### 14.1 用 Timeline 做过渡

```java
import javafx.animation.*;
import javafx.util.Duration;

// 悬停时淡入
button.setOnMouseEntered(e -> {
    FadeTransition ft = new FadeTransition(Duration.millis(200), button);
    ft.setToValue(0.8);
    ft.play();
});
button.setOnMouseExited(e -> {
    FadeTransition ft = new FadeTransition(Duration.millis(200), button);
    ft.setToValue(1.0);
    ft.play();
});
```

### 14.2 位移/缩放

```java
TranslateTransition move = new TranslateTransition(Duration.millis(200), card);
move.setByY(-4);
move.play();
```

### 14.3 颜色过渡（用 Timeline 改 style）

```java
Timeline tl = new Timeline(
        new KeyFrame(Duration.ZERO,
                new KeyValue(button.styleProperty(), "-fx-background-color: #2f6fdd;")),
        new KeyFrame(Duration.millis(200),
                new KeyValue(button.styleProperty(), "-fx-background-color: #1f5fd0;")));
tl.play();
```

### 14.4 CSS 能做到的「伪动画」

虽然不能过渡，但可以用伪类切换样式，视觉上有变化：

```css
.card {
    -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.08), 10, 0, 0, 2);
}

.card:hover {
    -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.18), 18, 0, 0, 4);
}
```

变化是「瞬间」的，不是渐变；要渐变必须用代码。

---

## 15. 调试与常见坑

### 15.1 CSS 不生效的排查顺序

| 步骤 | 检查 |
| --- | --- |
| 1 | `scene.getStylesheets()` 有没有加（路径对不对） |
| 2 | 资源是否在 classpath（`getResource` 返回 null？） |
| 3 | 选择器写对没（`.button` vs `Button`） |
| 4 | 属性名拼对没（`-fx-text-fill` 不是 `-fx-text-color`） |
| 5 | 是否被更具体的选择器覆盖 |
| 6 | 内联样式是否覆盖了 |
| 7 | 控件有没有加对应 styleClass |

### 15.2 常见属性名错误

| 错的 | 对的 |
| --- | --- |
| `-fx-text-color` | `-fx-text-fill` |
| `-fx-background` | `-fx-background-color` |
| `-fx-border` | `-fx-border-color` + `-fx-border-width` |
| `-fx-margin` | 不存在，用 `-fx-padding` 或容器 `-fx-spacing` |
| `-fx-shadow` | `-fx-effect` |
| `-fx-color` | `-fx-text-fill` |

### 15.3 其它坑

| 坑 | 现象 | 解决 |
| --- | --- | --- |
| 中文方块 | 字体不含中文 | 指定 `Microsoft YaHei` |
| 圆角边框方角 | 只设了背景圆角 | 同时设 `-fx-border-radius` |
| 样式类被覆盖 | 用了内置类名 | 用自定义类名 |
| 路径带中文 | 加载失败 | 用英文路径 |
| 打包后找不到 | 资源没进 jar | 放 `resources` 下 |
| Tab 内容不生效 | 选择器不对 | 用 `.tab-pane .tab` |
| 表格选中颜色怪 | 默认选中样式 | 覆盖 `.table-row-cell:selected` |
| 深色主题文字看不见 | 只改了背景 | 同时改 `-fx-text-fill` |

### 15.4 调试小技巧

```java
// 打印节点的样式类，确认有没有加上
System.out.println(button.getStyleClass());

// 临时加红框看布局
button.setStyle("-fx-border-color: red; -fx-border-width: 2;");

// 看 CSS 文件是否加载成功
System.out.println(getClass().getResource("/css/app.css"));
```

---

## 16. 完整示例：登录窗口换肤

### 16.1 CSS 文件

`src/main/resources/css/login.css`：

```css
/* ===== 全局 ===== */
.root {
    -my-primary: #2f6fdd;
    -my-text: #1f2937;
    -my-muted: #6b7280;
    -my-border: #e5e7eb;
    -my-bg: #f3f4f6;

    -fx-font-family: "Microsoft YaHei", "PingFang SC", sans-serif;
    -fx-background-color: -my-bg;
}

/* ===== 卡片 ===== */
.login-card {
    -fx-background-color: white;
    -fx-background-radius: 12;
    -fx-padding: 32;
    -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.10), 18, 0, 0, 4);
}

.login-title {
    -fx-font-size: 20px;
    -fx-font-weight: bold;
    -fx-text-fill: -my-text;
}

.login-subtitle {
    -fx-font-size: 13px;
    -fx-text-fill: -my-muted;
}

/* ===== 输入框 ===== */
.login-field {
    -fx-pref-width: 260;
    -fx-padding: 9 12;
    -fx-font-size: 14px;
    -fx-background-color: white;
    -fx-border-color: -my-border;
    -fx-border-width: 1;
    -fx-border-radius: 8;
    -fx-background-radius: 8;
}

.login-field:focused {
    -fx-border-color: -my-primary;
    -fx-effect: dropshadow(gaussian, rgba(47, 111, 221, 0.20), 6, 0, 0, 0);
}

/* ===== 按钮 ===== */
.login-btn {
    -fx-pref-width: 260;
    -fx-padding: 10;
    -fx-font-size: 14px;
    -fx-font-weight: bold;
    -fx-text-fill: white;
    -fx-background-color: -my-primary;
    -fx-background-radius: 8;
    -fx-cursor: hand;
}

.login-btn:hover {
    -fx-background-color: derive(-my-primary, -12%);
}

.login-btn:pressed {
    -fx-background-color: derive(-my-primary, -24%);
}

/* ===== 提示文字 ===== */
.login-hint {
    -fx-font-size: 12px;
    -fx-text-fill: #d93025;
}

.login-footer {
    -fx-font-size: 12px;
    -fx-text-fill: -my-muted;
}
```

### 16.2 界面代码

```java
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class LoginApp extends Application {

    @Override
    public void start(Stage stage) {
        Label title = new Label("设备管理系统");
        title.getStyleClass().add("login-title");

        Label subtitle = new Label("请登录后使用");
        subtitle.getStyleClass().add("login-subtitle");

        TextField user = new TextField();
        user.setPromptText("用户名");
        user.getStyleClass().add("login-field");

        PasswordField pwd = new PasswordField();
        pwd.setPromptText("密码");
        pwd.getStyleClass().add("login-field");

        Button login = new Button("登录");
        login.getStyleClass().add("login-btn");

        Label hint = new Label();
        hint.getStyleClass().add("login-hint");

        login.setOnAction(e -> {
            if (user.getText().isBlank() || pwd.getText().isBlank()) {
                hint.setText("用户名和密码不能为空");
            } else {
                hint.setText("登录中…");
            }
        });

        Label footer = new Label("© 2026 Demo");
        footer.getStyleClass().add("login-footer");

        VBox card = new VBox(14, title, subtitle, user, pwd, login, hint);
        card.getStyleClass().add("login-card");
        card.setAlignment(Pos.CENTER);

        VBox root = new VBox(card);
        root.setAlignment(Pos.CENTER);
        root.getStyleClass().add("root");

        Scene scene = new Scene(root, 420, 420);
        scene.getStylesheets().add(
                getClass().getResource("/css/login.css").toExternalForm());

        stage.setScene(scene);
        stage.setTitle("登录");
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

效果：灰色背景、白色圆角卡片带阴影、输入框聚焦变蓝、按钮悬停变深。

---

## 17. 速查表

### 17.1 常用属性

| 想改 | 属性 |
| --- | --- |
| 文字颜色 | `-fx-text-fill` |
| 字号 | `-fx-font-size` |
| 字体 | `-fx-font-family` |
| 加粗 | `-fx-font-weight: bold` |
| 背景色 | `-fx-background-color` |
| 圆角 | `-fx-background-radius` |
| 边框 | `-fx-border-color` + `-fx-border-width` |
| 内边距 | `-fx-padding` |
| 间距 | `-fx-spacing` |
| 阴影 | `-fx-effect: dropshadow(...)` |
| 透明度 | `-fx-opacity` |
| 鼠标样式 | `-fx-cursor: hand` |

### 17.2 伪类

`:hover`、`:focused`、`:pressed`、`:disabled`、`:selected`、`:checked`、`:filled`

### 17.3 选择器

`Button`、`.button`、`#id`、`.a .b`、`.a > .b`

### 17.4 控件结构

| 控件 | 常用子结构 |
| --- | --- |
| TableView | `.column-header`、`.table-cell`、`.table-row-cell` |
| ListView | `.list-cell` |
| ComboBox | `.combo-box-popup .list-cell` |
| TabPane | `.tab`、`.tab-label` |
| ProgressBar | `> .bar`、`> .track` |
| Slider | `.track`、`.thumb` |
| ScrollBar | `.thumb`、`.increment-button` |

---

## 18. 本卷小结与练习

### 小结

| 主题 | 记住这一句 |
| --- | --- |
| 与 Web 区别 | 属性带 `-fx-`，没有 transition/flex |
| 引入 | `scene.getStylesheets().add(...)` |
| 选择器 | 类型、类、id、后代 |
| 颜色 | `#hex`、`rgba()`、`derive()`、渐变 |
| 阴影 | `-fx-effect: dropshadow(...)` |
| 伪类 | `:hover`、`:focused`、`:selected` |
| 变量 | `.root` 里定义 `-my-color` |
| 动画 | 不能用 CSS，用 `Timeline` |
| 调试 | 路径、选择器、属性名、优先级 |

### 练习

1. 给一个按钮做「默认 / 悬停 / 按下 / 禁用」四套样式；
2. 给表格加表头背景、行悬停、选中颜色；
3. 用 `-fx-base` 做一个深色主题，验证所有控件都变；
4. 把示例登录窗口的卡片阴影改成「悬停加深」（用伪类）；
5. 用 `Timeline` 给按钮加一个「悬停渐变色」的动画。

---

## 附：颜色对照表

完整的色卡（59 个颜色，带色块、HEX、RGB、用途）见：[颜色对照表.html](颜色对照表.html)

常用的几组：

| 用途 | 颜色 | HEX |
| --- | --- | --- |
| 主色 | 蓝 | `#2F6FDD` |
| 主色悬停 | 深蓝 | `#1F5FD0` |
| 成功 | 绿 | `#16A34A` |
| 警告 | 橙 | `#F59E0B` |
| 危险 | 红 | `#DC2626` |
| 正文 | 深灰 | `#374151` |
| 次要文字 | 中灰 | `#6B7280` |
| 边框 | 浅灰 | `#E5E7EB` |
| 页面背景 | 极浅灰 | `#F3F4F6` |
