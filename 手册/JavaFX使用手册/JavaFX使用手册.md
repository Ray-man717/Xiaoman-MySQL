# JavaFX 使用手册（Java 桌面界面）

> 这一本讲 JavaFX：
> 一个更现代、能用 CSS 和 FXML 的桌面界面方案。
> 环境：JDK 17 + JavaFX 17 LTS（JDK 11 起 JavaFX 不再随 JDK 发布，需要单独下载）。

---

## 目录

1. [JavaFX 是什么，和 Swing 怎么选](#1-javafx-是什么和-swing-怎么选)
2. [环境准备（最容易卡住的一步）](#2-环境准备最容易卡住的一步)
3. [第一个程序](#3-第一个程序)
4. [场景图：Stage、Scene、Node](#4-场景图stagescenenode)
5. [布局面板](#5-布局面板)
6. [常用控件](#6-常用控件)
7. [FXML：把界面和代码分开](#7-fxml把界面和代码分开)
8. [事件处理与属性绑定](#8-事件处理与属性绑定)
9. [CSS 样式](#9-css-样式)
10. [表格 TableView](#10-表格-tableview)
11. [属性与观察者](#11-属性与观察者)
12. [并发：后台任务与界面更新](#12-并发后台任务与界面更新)
13. [动画](#13-动画)
14. [图表](#14-图表)
15. [对话框与文件选择](#15-对话框与文件选择)
16. [窗口 Stage](#16-窗口-stage)
17. [打包与分发](#17-打包与分发)
18. [实战：EMS 数据监控界面](#18-实战ems-数据监控界面)
19. [常见坑](#19-常见坑)
20. [速查表](#20-速查表)

---

## 1. JavaFX 是什么，和 Swing 怎么选

JavaFX 是 Java 的另一个桌面 UI 工具包，和 Swing 并列，但设计更现代：

| 维度 | Swing | JavaFX |
| --- | --- | --- |
| 出场时间 | 1998 年，JDK 1.x | 2008 年，JDK 11 起移出 JDK |
| 外观 | 传统控件风格，可换肤 | 默认扁平，支持 CSS 深度定制 |
| 界面描述 | 纯 Java 代码 | Java 代码 或 FXML（XML） |
| 数据绑定 | 手动监听 | 属性绑定（`bind`） |
| 动画 | `Timer` + `repaint` | `Timeline`、`Transition` 内置 |
| 图表 | 无（要自己画） | `LineChart`、`BarChart` 等自带 |
| 依赖 | JDK 自带 | 需额外下载 JavaFX SDK |
| 生态与教程 | 老、多 | 新、少一些 |

怎么选：

| 情况 | 选择 |
| --- | --- |
| 课程作业、机房环境、必须「一个 jar 就能跑」 | Swing |
| 想要好看的界面、图表、动画 | JavaFX |
| 团队没有构建工具（纯 javac） | Swing 更省事 |
| 愿意配 Maven/Gradle | JavaFX 完全可以 |

本项目现在用 Swing 已经能跑；如果只是想把界面做漂亮，JavaFX 值得一试，但要知道它多了一步「配置 JavaFX 库」的成本（第 2 章）。

---

## 2. 环境准备（最容易卡住的一步）

### 2.1 下载 JavaFX SDK

1. 打开 <https://openjfx.io>，点 Download；
2. 选 **JavaFX 17 LTS**（和 JDK 17 匹配）；
3. 下载 Windows x64 的 SDK zip，解压，例如：

```
E:\javafx-sdk-17.0.9\
└── lib\
    ├── javafx.base.jar
    ├── javafx.controls.jar
    ├── javafx.fxml.jar
    ├── javafx.graphics.jar
    ├── javafx.media.jar
    └── ...
```

记住 `lib` 目录的路径，后面要用。

### 2.2 命令行运行

JavaFX 不能只放进 `-cp`，必须用 `--module-path` 并把需要的模块加进来：

```bash
# 编译（和普通 Java 一样，classpath 里加 JavaFX 的 jar）
javac -encoding UTF-8 -d out --module-path "E:\javafx-sdk-17.0.9\lib" ^
      --add-modules javafx.controls,javafx.fxml ^
      src\com\github\rayman717\ui\EmsFxApp.java

# 运行
java --module-path "E:\javafx-sdk-17.0.9\lib" ^
     --add-modules javafx.controls,javafx.fxml ^
     -cp "out;mysql-connector-java-5.1.49.jar" ^
     com.github.rayman717.ui.EmsFxApp
```

关键参数：

| 参数 | 作用 |
| --- | --- |
| `--module-path` | 告诉 JVM 去哪找 JavaFX 模块 |
| `--add-modules javafx.controls` | 界面控件、布局、图表 |
| `--add-modules javafx.fxml` | 用 FXML 时需要 |
| `-cp` | 自己的类 + 数据库驱动 |

少了 `--add-modules` 会报：

```
Error: JavaFX runtime components are missing, and are required to run this application
```

### 2.3 IDEA 里配置

1. **File → Project Structure → Libraries → + → Java**，选 `E:\javafx-sdk-17.0.9\lib`，添加；
2. **Run → Edit Configurations → VM options** 填：

```
--module-path "E:\javafx-sdk-17.0.9\lib" --add-modules javafx.controls,javafx.fxml
```

3. 运行主类即可。

如果报「找不到 javafx 包」，检查 Libraries 是否加到了当前 Module（Modules → Dependencies）。

### 2.4 Maven（有构建工具时）

```xml
<dependency>
    <groupId>org.openjfx</groupId>
    <artifactId>javafx-controls</artifactId>
    <version>17.0.9</version>
</dependency>
<dependency>
    <groupId>org.openjfx</groupId>
    <artifactId>javafx-fxml</artifactId>
    <version>17.0.9</version>
</dependency>
```

Maven 的 `javafx-maven-plugin` 会自动处理 module-path，命令行 `mvn javafx:run` 就能跑。

---

## 3. 第一个程序

```java
package com.github.rayman717.ui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class HelloFx extends Application {

    @Override
    public void start(Stage stage) {
        Label label = new Label("EMS 环境监测");

        StackPane root = new StackPane(label);

        Scene scene = new Scene(root, 420, 240);

        stage.setTitle("JavaFX 示例");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

四条固定套路：

| 步骤 | 代码 | 说明 |
| --- | --- | --- |
| 继承 | `extends Application` | 入口类 |
| 入口 | `launch(args)` | 由 JavaFX 启动，内部会调 `start` |
| 界面 | `start(Stage stage)` | 在这里创建 Scene、加控件 |
| 显示 | `stage.show()` | 少了它窗口不出现 |

和 Swing 最大的区别：**没有 EDT 的繁文缛节**，但有类似的规则——界面更新必须在 JavaFX 应用线程（FX Application Thread）上，后台任务要用 `Platform.runLater` 或 `Task`（第 12 章）。

---

## 4. 场景图：Stage、Scene、Node

JavaFX 的界面是一棵树：

```
Stage（窗口）
└── Scene（场景）
    └── Parent（根布局，如 BorderPane）
        ├── Label
        ├── Button
        └── TableView
```

| 概念 | 对应 Swing | 说明 |
| --- | --- | --- |
| `Stage` | `JFrame` | 窗口，有标题、图标、大小 |
| `Scene` | `JPanel` 的容器 | 场景，管理内容树的根 |
| `Parent` | `JPanel` | 容器，负责子节点布局 |
| `Node` | `JComponent` | 任何可见元素 |

```java
Stage stage = new Stage();
stage.setTitle("EMS");
stage.setWidth(800);
stage.setHeight(600);

BorderPane root = new BorderPane();
Scene scene = new Scene(root, 800, 600);
stage.setScene(scene);
stage.show();

// 换根节点
stage.getScene().setRoot(new StackPane());
```

多窗口就是多个 `Stage`：

```java
Stage dialog = new Stage();
dialog.initOwner(stage);          // 设置父窗口
dialog.initModality(Modality.WINDOW_MODAL);
dialog.setScene(new Scene(new Label("子窗口")));
dialog.show();
```

---

## 5. 布局面板

JavaFX 的布局面板都是 `Parent` 的子类，用法和 Swing 的布局管理器类似：

| 面板 | 作用 | 类似 Swing |
| --- | --- | --- |
| `VBox` | 竖排 | `BoxLayout.Y_AXIS` |
| `HBox` | 横排 | `BoxLayout.X_AXIS` |
| `BorderPane` | 东南西北中 | `BorderLayout` |
| `GridPane` | 网格 | `GridBagLayout` / `GridLayout` |
| `FlowPane` | 自动换行 | `FlowLayout` |
| `StackPane` | 层叠（居中） | 无直接对应 |
| `AnchorPane` | 锚点定位 | 几乎等于绝对布局 |
| `ScrollPane` | 滚动容器 | `JScrollPane` |
| `TabPane` | 分页 | `JTabbedPane` |
| `SplitPane` | 分栏 | `JSplitPane` |

```java
// VBox：竖排 + 间距 + 内边距
VBox box = new VBox(8);
box.setPadding(new Insets(12));
box.getChildren().addAll(new Label("温度"), new TextField(), new Button("确定"));

// HBox：横排，按钮靠右
HBox bar = new HBox(8);
bar.setAlignment(Pos.CENTER_RIGHT);
bar.getChildren().addAll(new Button("刷新"), new Button("导出"));

// BorderPane：上中下
BorderPane root = new BorderPane();
root.setTop(new Label("EMS 监控"));
root.setCenter(new TableView<>());
root.setBottom(new Label("就绪"));

// GridPane：两列表单
GridPane grid = new GridPane();
grid.setHgap(8);
grid.setVgap(8);
grid.setPadding(new Insets(12));
grid.add(new Label("温度："), 0, 0);
grid.add(new TextField(), 1, 0);
grid.add(new Label("湿度："), 0, 1);
grid.add(new TextField(), 1, 1);
```

让某个控件在 `HBox` 里占满剩余空间：

```java
HBox.setHgrow(searchField, Priority.ALWAYS);   // 横向拉伸
```

`VBox` 里用 `VBox.setVgrow(node, Priority.ALWAYS)`。

---

## 6. 常用控件

| 需求 | 控件 |
| --- | --- |
| 文字 | `Label` |
| 按钮 | `Button` |
| 单行输入 | `TextField` |
| 密码 | `PasswordField` |
| 多行文本 | `TextArea` |
| 勾选 | `CheckBox` |
| 单选 | `RadioButton` + `ToggleGroup` |
| 下拉 | `ComboBox` |
| 列表 | `ListView` |
| 表格 | `TableView` |
| 树 | `TreeView` |
| 进度 | `ProgressBar` / `ProgressIndicator` |
| 滑动 | `Slider` |
| 分页 | `TabPane` |
| 菜单 | `MenuBar` / `Menu` / `MenuItem` |

```java
Label status = new Label("就绪");
Button refresh = new Button("刷新");

TextField tempField = new TextField();
tempField.setPromptText("请输入温度");        // 占位提示（Swing 没有，JavaFX 原生支持）

TextArea logArea = new TextArea();
logArea.setEditable(false);
logArea.setPrefRowCount(6);

CheckBox autoRefresh = new CheckBox("自动刷新");
boolean on = autoRefresh.isSelected();

RadioButton byDay = new RadioButton("按天");
RadioButton byHour = new RadioButton("按小时");
ToggleGroup group = new ToggleGroup();
byDay.setToggleGroup(group);
byHour.setToggleGroup(group);

ComboBox<String> rangeCombo = new ComboBox<>();
rangeCombo.getItems().addAll("最近 10 条", "最近 50 条", "全部");
rangeCombo.getSelectionModel().selectFirst();

ListView<String> deviceList = new ListView<>();
deviceList.getItems().addAll("设备 A", "设备 B");

ProgressBar bar = new ProgressBar(0.35);      // 0~1 的小数，不是百分比

Slider slider = new Slider(0, 100, 40);
```

几个和 Swing 不一样的地方：

| 项目 | Swing | JavaFX |
| --- | --- | --- |
| 占位提示 | 要自己用 `FocusListener` 模拟 | `setPromptText("...")` |
| 进度值 | 0~100 整数 | 0~1 小数，或 `setProgress(-1)` 表示不确定 |
| 单选互斥 | `ButtonGroup` | `ToggleGroup` |
| 列表数据 | `DefaultListModel` | `ObservableList` |
| 文本换行 | `setLineWrap(true)` | 默认自动换行 |

---

## 7. FXML：把界面和代码分开

FXML 是「用 XML 写界面」的方式。先把一个窗口的两种写法放在一起看，就明白它是什么了。

同一个窗口，**纯 Java 代码**写法：

```java
VBox root = new VBox(12);
root.setPrefWidth(320);

Label label = new Label("点一下按钮");
Button button = new Button("点我");
button.setOnAction(e -> label.setText("你好，FXML"));

root.getChildren().addAll(label, button);

Scene scene = new Scene(root);
stage.setScene(scene);
```

**FXML** 写法（界面部分单独放一个文件）：

```xml
<VBox xmlns="http://javafx.com/javafx/17"
      xmlns:fx="http://javafx.com/fxml/1"
      fx:controller="app.HelloController"
      spacing="12" prefWidth="320">
    <Label fx:id="messageLabel" text="点一下按钮"/>
    <Button fx:id="helloButton" text="点我" onAction="#handleClick"/>
</VBox>
```

Java 代码里只剩「加载这个 FXML」和「处理点击」：

```java
FXMLLoader loader = new FXMLLoader(getClass().getResource("/hello.fxml"));
Parent root = loader.load();
stage.setScene(new Scene(root));
```

为什么要把界面拆出去：

| 好处 | 说明 |
| --- | --- |
| 界面和逻辑分开 | 改布局不用碰业务代码 |
| 可视化编辑 | Scene Builder 拖控件直接生成 FXML |
| 多人协作 | 一个人写 Java，一个人调界面 |
| 结构清晰 | 一眼能看出界面层级 |

看不懂 FXML，多半是卡在这三件事：**文件放哪里、`fx:` 是什么、Controller 怎么关联**。下面逐个讲。

---

### 7.1 一个最小可运行的例子（三个文件）

目录结构（普通 javac 项目）：

```
项目根目录/
└── src/
    └── app/
        ├── Main.java            程序入口
        ├── hello.fxml           界面
        └── HelloController.java 事件处理
```

**① hello.fxml**（界面）

```xml
<?xml version="1.0" encoding="UTF-8"?>

<?import javafx.scene.control.Button?>
<?import javafx.scene.control.Label?>
<?import javafx.scene.layout.VBox?>

<VBox xmlns="http://javafx.com/javafx/17"
      xmlns:fx="http://javafx.com/fxml/1"
      fx:controller="app.HelloController"
      spacing="12" prefWidth="320" prefHeight="200"
      alignment="CENTER">

    <Label fx:id="messageLabel" text="点一下按钮"/>

    <Button fx:id="helloButton" text="点我" onAction="#handleClick"/>

</VBox>
```

**② HelloController.java**（控制器）

```java
package app;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class HelloController {

    @FXML
    private Label messageLabel;      // 对应 FXML 里 fx:id="messageLabel"

    @FXML
    private void handleClick() {     // 对应 FXML 里 onAction="#handleClick"
        messageLabel.setText("你好，FXML");
    }
}
```

**③ Main.java**（入口）

```java
package app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/hello.fxml"));
        Parent root = loader.load();      // 这里会创建界面 + 创建 Controller + 注入控件
        stage.setScene(new Scene(root));
        stage.setTitle("FXML 示例");
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

**运行**（注意 `-cp` 里要有 `src`，因为 fxml 不是 class 文件，javac 不会复制它）：

```bash
javac -encoding UTF-8 -d out --module-path "E:\javafx-sdk-17.0.9\lib" --add-modules javafx.controls,javafx.fxml -cp "src" src\app\*.java

java --module-path "E:\javafx-sdk-17.0.9\lib" --add-modules javafx.controls,javafx.fxml -cp "out;src" app.Main
```

看到窗口，点按钮，文字变成「你好，FXML」，说明三件套跑通了。

---

### 7.2 逐行读懂 FXML

#### 第一行：XML 声明

```xml
<?xml version="1.0" encoding="UTF-8"?>
```

告诉解析器「这是 XML，用 UTF-8 编码」。**必须写**，否则中文可能乱码。

#### 第二段：`<?import?>`

```xml
<?import javafx.scene.control.Button?>
<?import javafx.scene.control.Label?>
<?import javafx.scene.layout.VBox?>
```

等同于 Java 里的 `import`。

**用了什么控件，就必须 import 什么类**，否则 FXML 加载时报「ClassNotFoundException」或「不知道 Button 是什么」。

常见类的包名速查：

| 控件 / 容器 | 包 |
| --- | --- |
| `Label`、`Button`、`TextField`、`TableView`、`ComboBox` | `javafx.scene.control` |
| `VBox`、`HBox`、`BorderPane`、`GridPane`、`StackPane` | `javafx.scene.layout` |
| `Image`、`ImagePattern` | `javafx.scene.image` |
| `Insets`、`Pos` | `javafx.geometry` |

#### 根元素与两个命名空间

```xml
<VBox xmlns="http://javafx.com/javafx/17"
      xmlns:fx="http://javafx.com/fxml/1">
```

- 最外层只能有**一个**根元素（这里是 `VBox`），所有控件都在里面；
- `xmlns` 是默认命名空间，写 JavaFX 版本（17 或 8 都可以，影响不大）；
- `xmlns:fx` 让 `fx:` 这个前缀可用，**这是 FXML 的语法标记**，不写的话 `fx:controller` 会报错。

记住：**`fx:` 开头的是「FXML 指令」，不是控件属性**。

#### `fx:controller`：指定控制器

```xml
fx:controller="app.HelloController"
```

- 值是**完整类名**（包含包名），不是文件名；
- `FXMLLoader.load()` 时会 `new` 这个类的实例；
- 一个 FXML 只能指定一个 controller。

#### `fx:id`：给控件起个名字

```xml
<Label fx:id="messageLabel" text="点一下按钮"/>
```

- `fx:id` 的值会去 Controller 里找**同名的字段**，然后自动赋值（注入）；
- 字段名必须**一模一样**（区分大小写）；
- 不需要 `fx:id` 的控件就不用写（比如只是显示文字、不用代码改它）。

#### 普通属性：直接对应 setter

```xml
<Button text="点我" prefWidth="200" disable="true"/>
```

| FXML 属性 | 对应的 Java 方法 | 说明 |
| --- | --- | --- |
| `text="点我"` | `setText("点我")` | 文字 |
| `prefWidth="200"` | `setPrefWidth(200)` | 首选宽度 |
| `prefHeight="120"` | `setPrefHeight(120)` | 首选高度 |
| `spacing="12"` | `setSpacing(12)` | 子元素间距（VBox/HBox） |
| `alignment="CENTER"` | `setAlignment(Pos.CENTER)` | 对齐方式 |
| `disable="true"` | `setDisable(true)` | 禁用 |
| `visible="false"` | `setVisible(false)` | 隐藏 |
| `style="-fx-text-fill: red;"` | `setStyle(...)` | 内联 CSS |
| `padding="10"` | `setPadding(new Insets(10))` | 内边距（会自动转换） |

**规律：FXML 属性名 = 去掉 `set`、首字母小写的 Java 方法名。**

#### 嵌套：子元素就是子节点

```xml
<VBox spacing="12">
    <Label text="第一行"/>
    <Button text="第二行"/>
</VBox>
```

等价于 Java：

```java
VBox box = new VBox(12);
box.getChildren().add(new Label("第一行"));
box.getChildren().add(new Button("第二行"));
```

嵌套的层级就是控件树的层级，**标签必须正确闭合**。

#### `<children>` 什么时候用

大多数容器（`VBox`、`HBox`、`StackPane`）的「默认属性」就是 `children`，所以子控件可以直接写。

但有些容器有多个位置属性，比如 `BorderPane` 的 top / center / bottom，就要用命名元素：

```xml
<BorderPane>
    <top>
        <ToolBar>
            <Button text="刷新"/>
        </ToolBar>
    </top>
    <center>
        <TableView/>
    </center>
    <bottom>
        <Label text="就绪"/>
    </bottom>
</BorderPane>
```

对照 Java 就是 `setTop(...)`、`setCenter(...)`、`setBottom(...)`。

#### 事件：`onAction` 绑定方法

```xml
<Button onAction="#handleClick"/>
```

- `#handleClick` 是 Controller 里的方法名，前面加 `#`；
- 方法必须加 `@FXML`，参数可以没有，也可以是 `ActionEvent`。

---

### 7.3 Controller 怎么写

```java
package app;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

public class HelloController {

    @FXML private Label messageLabel;      // 对应 fx:id="messageLabel"
    @FXML private Button helloButton;      // 对应 fx:id="helloButton"

    @FXML
    private void handleClick() {
        messageLabel.setText("你好，FXML");
        helloButton.setDisable(true);
    }

    @FXML
    private void initialize() {
        // 所有 fx:id 都注入完之后，自动调用
        // 适合在这里初始化表格列、下拉框选项
    }
}
```

三个要点：

| 要点 | 说明 |
| --- | --- |
| `@FXML` | 字段/方法必须加，否则注入失败、事件找不到 |
| 字段名 | 必须和 `fx:id` **完全一致** |
| `initialize()` | 控件注入完成后自动调用，是初始化界面状态的最佳位置 |

**加载顺序**（出了问题对照这个流程）：

```
1. new FXMLLoader(resource)
2. 读取 XML，创建所有控件
3. 创建 fx:controller 指定的 Controller 实例（无参构造）
4. 把 fx:id 对应的控件赋值给 Controller 的 @FXML 字段
5. 调用 Controller 的 initialize()
6. load() 返回根节点
```

所以：**Controller 里不能在字段声明时直接访问其他控件**（那时还没注入），要放到 `initialize()` 里。

#### 给 Controller 传参数

默认要求无参构造。想传数据（比如一个数据库连接），用 `setControllerFactory`：

```java
FXMLLoader loader = new FXMLLoader(getClass().getResource("/hello.fxml"));
loader.setControllerFactory(type -> {
    if (type == HelloController.class) {
        return new HelloController(myService);   // 用自己的构造
    }
    return null;
});
Parent root = loader.load();
```

或者加载后从 `getController()` 拿实例再设值：

```java
FXMLLoader loader = new FXMLLoader(getClass().getResource("/hello.fxml"));
Parent root = loader.load();
HelloController controller = loader.getController();
controller.setService(myService);
```

---

### 7.4 fxml 文件放哪里

`getResource("/hello.fxml")` 是从 **classpath** 找文件。所以 fxml 必须在运行时能找到的位置。

| 项目类型 | 放哪 | 说明 |
| --- | --- | --- |
| Maven / Gradle | `src/main/resources/` 下 | 打包自动进 classpath，最省事 |
| 普通 javac 项目 | `src/` 下，运行时把 `src` 加进 `-cp` | fxml 不是 class，javac 不会复制 |
| 想和 class 放一起 | 手动复制到 `out/` 目录 | 运行 `-cp out` 就够了 |

路径规则：

| 写法 | 含义 |
| --- | --- |
| `"/hello.fxml"` | 从 classpath 根开始（推荐） |
| `"hello.fxml"` | 相对于当前类所在包 |
| `"/fxml/login.fxml"` | 子目录 |

**最常见错误**：路径写错，`getResource` 返回 `null`，然后 `loader.load()` 抛 `NullPointerException` 或 `Location is not set`。

---

### 7.5 加载 FXML 的三种方式

**方式一：最简单**

```java
Parent root = FXMLLoader.load(getClass().getResource("/hello.fxml"));
```

**方式二：需要拿到 Controller**

```java
FXMLLoader loader = new FXMLLoader(getClass().getResource("/hello.fxml"));
Parent root = loader.load();
HelloController controller = loader.getController();   // 加载后才能取
```

**方式三：换根节点 / 部分加载**（少见，知道有就行）

```java
FXMLLoader loader = new FXMLLoader(getClass().getResource("/hello.fxml"));
Region root = loader.load();
```

---

### 7.6 纯代码 vs FXML 对照表

同一个界面，两种写法逐项对照：

| 界面元素 | 纯代码 | FXML |
| --- | --- | --- |
| 容器 | `new VBox(12)` | `<VBox spacing="12">` |
| 文字 | `new Label("就绪")` | `<Label text="就绪"/>` |
| 按钮 | `new Button("确定")` | `<Button text="确定"/>` |
| 加子元素 | `box.getChildren().add(btn)` | 直接嵌套 `<Button/>` |
| 控件命名 | `private Label status;` | `fx:id="status"` + `@FXML` 字段 |
| 事件 | `btn.setOnAction(e -> ...)` | `onAction="#handleClick"` |
| 布局位置 | `borderPane.setTop(bar)` | `<BorderPane><top>...</top></BorderPane>` |
| 宽度 | `setPrefWidth(200)` | `prefWidth="200"` |
| 样式 | `setStyle("-fx-text-fill: red;")` | `style="-fx-text-fill: red;"` |
| 隐藏 | `setVisible(false)` | `visible="false"` |

看明白这张表，FXML 基本就懂了——它就是「Java 代码的 XML 写法」。

---

### 7.7 事件绑定细节

```xml
<Button fx:id="btn1" text="按钮 1" onAction="#handleAny"/>
<Button fx:id="btn2" text="按钮 2" onAction="#handleAny"/>
```

```java
@FXML
private void handleAny(ActionEvent event) {
    Button source = (Button) event.getSource();   // 谁触发的
    System.out.println("点了：" + source.getText());
}
```

| 写法 | 说明 |
| --- | --- |
| `onAction="#method"` | 方法名前面加 `#` |
| 方法参数 | 可以无参，也可以是 `ActionEvent` |
| 方法修饰 | 必须 `@FXML`，`private` 也可以 |
| 多个控件共用 | 同一个方法名，用 `event.getSource()` 区分 |

其他事件（比如 `onMouseClicked`、`onKeyPressed`）同理，写成 `onMouseClicked="#handleClick"`。

---

### 7.8 数据绑定表达式 `${...}`（进阶）

不常用，但看到别慌。它能把 FXML 里的属性直接绑到 Controller 的字段上：

```xml
<Label text="${controller.title}"/>
```

```java
public class HelloController {
    private final StringProperty title = new SimpleStringProperty("标题");
    public StringProperty titleProperty() { return title; }
}
```

含义：Label 的 `text` 跟着 `controller.title` 变。日常项目里少用，用 `@FXML` 注入 + 代码设置更直观。

---

### 7.9 用 Scene Builder 画界面

Scene Builder 是 JavaFX 官方的可视化编辑器（<https://gluonhq.com/products/scene-builder/>）：

1. 下载安装；
2. 打开后 **File → Open** 选你的 `.fxml`；
3. 左边「Library」拖控件到中间画布；
4. 右边「Properties」改文字、大小，**Code 栏填 fx:id**；
5. 左下「Controller」填 `app.HelloController`，并把 `fx:id` 和事件方法名对上；
6. 保存，回到 IDEA 里写 Controller 和 Main。

它生成的 FXML 和手写的一模一样，只是省了敲标签。**初学建议先手写一遍**，知道每个标签干什么，再用工具。

---

### 7.10 常见错误排查

| 报错 / 现象 | 原因 | 解决 |
| --- | --- | --- |
| `Location is not set` | `getResource` 路径错，返回 null | 检查路径、文件是否在 classpath |
| `NullPointerException`（load 时） | 同上，或 fxml 没放进运行目录 | 把 `src` 加进 `-cp`，或复制到 `out` |
| 控件在 Controller 里是 `null` | `fx:id` 与字段名不一致，或字段没加 `@FXML` | 名字对齐、加注解 |
| `Controller method not found` | `onAction` 方法名拼错、没加 `@FXML` | 对齐名字、加注解 |
| `ClassNotFoundException` | `fx:controller` 的类名或包名错 | 写完整类名，和 package 一致 |
| `NoSuchMethodException` | 没有无参构造 / `initialize` 签名不对 | 加无参构造，`void initialize()` |
| 界面空白 | 根节点没有尺寸、或 fxml 没加载成功 | 设 `prefWidth/prefHeight` |
| 中文乱码 | fxml 保存成了 GBK | 用 UTF-8 保存文件 |
| 点击按钮没反应 | `onAction` 没写 `#` 或方法名错 | 写 `onAction="#handleClick"` |
| 报「Unknown property」 | 属性名写错（不是 setter 对应的名字） | 核对属性拼写 |

---

### 7.11 完整示例：登录窗口

**login.fxml**

```xml
<?xml version="1.0" encoding="UTF-8"?>

<?import javafx.scene.control.Button?>
<?import javafx.scene.control.Label?>
<?import javafx.scene.control.PasswordField?>
<?import javafx.scene.control.TextField?>
<?import javafx.scene.layout.VBox?>

<VBox xmlns="http://javafx.com/javafx/17"
      xmlns:fx="http://javafx.com/fxml/1"
      fx:controller="app.LoginController"
      spacing="14" prefWidth="320" prefHeight="240"
      alignment="CENTER" padding="24">

    <Label text="请登录" style="-fx-font-size: 18px; -fx-font-weight: bold;"/>

    <TextField fx:id="userField" promptText="用户名" prefWidth="240"/>

    <PasswordField fx:id="passwordField" promptText="密码" prefWidth="240"/>

    <Button fx:id="loginButton" text="登录" prefWidth="240" onAction="#handleLogin"/>

    <Label fx:id="hintLabel" text=""/>

</VBox>
```

**LoginController.java**

```java
package app;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {

    @FXML private TextField userField;
    @FXML private PasswordField passwordField;
    @FXML private Label hintLabel;

    @FXML
    private void handleLogin() {
        String user = userField.getText().trim();
        String password = passwordField.getText();

        if (user.isEmpty() || password.isEmpty()) {
            hintLabel.setText("用户名和密码不能为空");
            hintLabel.setStyle("-fx-text-fill: red;");
            return;
        }

        if ("admin".equals(user) && "123456".equals(password)) {
            hintLabel.setText("登录成功");
            hintLabel.setStyle("-fx-text-fill: green;");
        } else {
            hintLabel.setText("用户名或密码错误");
            hintLabel.setStyle("-fx-text-fill: red;");
        }
    }
}
```

**LoginMain.java**

```java
package app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class LoginMain extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        Parent root = FXMLLoader.load(getClass().getResource("/app/login.fxml"));
        stage.setScene(new Scene(root));
        stage.setTitle("登录");
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

注意路径：fxml 和类在同一个包 `app` 下，所以路径写 `/app/login.fxml`（从 classpath 根开始）。

运行后：输入 `admin` / `123456` 提示登录成功，输入别的提示错误。

---

## 8. 事件处理与属性绑定

### 8.1 事件

```java
Button refresh = new Button("刷新");
refresh.setOnAction(e -> loadData());

TextField tempField = new TextField();
tempField.textProperty().addListener((obs, oldValue, newValue) -> {
    System.out.println("输入变化：" + newValue);
});

ComboBox<String> combo = new ComboBox<>();
combo.setOnAction(e -> {
    String value = combo.getSelectionModel().getSelectedItem();
    System.out.println("选了：" + value);
});

CheckBox check = new CheckBox("自动刷新");
check.selectedProperty().addListener((obs, oldV, newV) -> {
    if (newV) {
        timer.play();
    } else {
        timer.stop();
    }
});

// 鼠标、键盘
Button btn = new Button("点我");
btn.setOnMouseClicked(e -> System.out.println("鼠标点击"));
btn.setOnKeyPressed(e -> {
    if (e.getCode() == KeyCode.F5) {
        loadData();
    }
});
```

### 8.2 属性绑定

这是 JavaFX 比 Swing 最好用的地方：一个值变了，另一个自动跟着变。

```java
TextField input = new TextField();
Label preview = new Label();

// 单向绑定：preview 的文字永远等于输入框文字
preview.textProperty().bind(input.textProperty());

// 解除绑定
preview.textProperty().unbind();

// 双向绑定：两边互相影响
TextField a = new TextField();
TextField b = new TextField();
a.textProperty().bindBidirectional(b.textProperty());

// 表达式绑定
Label summary = new Label();
summary.textProperty().bind(
        Bindings.concat("温度：", input.textProperty(), " ℃")
);

// 数值计算绑定
doubleProperty total = new SimpleDoubleProperty(0);
Label totalLabel = new Label();
totalLabel.textProperty().bind(total.asString("%.1f"));
```

和 Swing 的对应：

| JavaFX | Swing 做法 |
| --- | --- |
| `bind` | 在监听器里手动 `setText` |
| `bindBidirectional` | 两个 `DocumentListener` 互相写 |
| `Bindings.concat` | `String.format` |
| `asString("%.1f")` | `String.format` |

---

## 9. CSS 样式

JavaFX 用 CSS 写样式，选择器规则和网页几乎一样：

```css
/* 全局 */
.root {
    -fx-background-color: #f2f5f8;
    -fx-font-family: "Microsoft YaHei";
    -fx-font-size: 13px;
}

/* 按钮 */
.button {
    -fx-background-color: #2f6fdd;
    -fx-text-fill: white;
    -fx-background-radius: 6;
    -fx-padding: 6 16 6 16;
}

/* 悬停 */
.button:hover {
    -fx-background-color: #1f5fd0;
}

/* 按 id 选中 */
#statusLabel {
    -fx-text-fill: #666;
}

/* 表格表头 */
.table-view .column-header {
    -fx-background-color: #e8eef7;
}
```

三种用法：

```java
// ① 外部样式表
scene.getStylesheets().add(getClass().getResource("/css/ems.css").toExternalForm());

// ② 组件加样式类
button.getStyleClass().add("primary-button");

// ③ 内联样式（临时调试用）
button.setStyle("-fx-background-color: #ff6b6b; -fx-text-fill: white;");
```

常用属性：

| CSS 属性 | 作用 |
| --- | --- |
| `-fx-background-color` | 背景色 |
| `-fx-text-fill` | 文字颜色 |
| `-fx-font-size` / `-fx-font-family` | 字体 |
| `-fx-background-radius` | 圆角 |
| `-fx-border-color` / `-fx-border-width` | 边框 |
| `-fx-padding` | 内边距 |
| `-fx-effect` | 阴影 |
| `-fx-opacity` | 透明度 |

注意：JavaFX 的 CSS 是**自己实现的子集**，不是完整 CSS（没有 flexbox、没有 float），属性名都带 `-fx-` 前缀。

---

## 10. 表格 TableView

```java
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

ObservableList<EmsRecord> data = FXCollections.observableArrayList();
TableView<EmsRecord> table = new TableView<>(data);

TableColumn<EmsRecord, Integer> idCol = new TableColumn<>("ID");
idCol.setCellValueFactory(new PropertyValueFactory<>("id"));

TableColumn<EmsRecord, Double> tempCol = new TableColumn<>("温度");
tempCol.setCellValueFactory(cell -> cell.getValue().tempProperty().asObject());

TableColumn<EmsRecord, String> timeCol = new TableColumn<>("时间");
timeCol.setCellValueFactory(cell -> cell.getValue().timeProperty());

table.getColumns().addAll(idCol, tempCol, timeCol);
table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
```

`setCellValueFactory` 有两种写法：

| 写法 | 适用 |
| --- | --- |
| `new PropertyValueFactory<>("id")` | 实体属性是 JavaFX 属性（`SimpleIntegerProperty` 等） |
| `cell -> cell.getValue().tempProperty().asObject()` | 实体属性是普通字段，或需要转换 |
| `cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getTemp())` | 属性不是 JavaFX Property 时 |

### 10.1 实体类（JavaFX 属性风格）

```java
public class EmsRecord {
    private final SimpleIntegerProperty id;
    private final SimpleDoubleProperty temp;
    private final SimpleStringProperty time;

    public EmsRecord(int id, double temp, String time) {
        this.id = new SimpleIntegerProperty(id);
        this.temp = new SimpleDoubleProperty(temp);
        this.time = new SimpleStringProperty(time);
    }

    public int getId() { return id.get(); }
    public void setId(int v) { id.set(v); }
    public SimpleIntegerProperty idProperty() { return id; }

    public double getTemp() { return temp.get(); }
    public void setTemp(double v) { temp.set(v); }
    public SimpleDoubleProperty tempProperty() { return temp; }

    public String getTime() { return time.get(); }
    public void setTime(String v) { time.set(v); }
    public SimpleStringProperty timeProperty() { return time; }
}
```

规律：每个字段三个方法——`getXxx()`、`setXxx()`、`xxxProperty()`。

### 10.2 自定义单元格（按温度变色）

```java
tempCol.setCellFactory(col -> new TableCell<EmsRecord, Double>() {
    @Override
    protected void updateItem(Double value, boolean empty) {
        super.updateItem(value, empty);
        if (empty || value == null) {
            setText(null);
            setStyle("");
        } else {
            setText(String.format("%.1f", value));
            setStyle(value > 30 ? "-fx-text-fill: red; -fx-font-weight: bold;" : "");
        }
    }
});
```

### 10.3 选中行

```java
EmsRecord selected = table.getSelectionModel().getSelectedItem();
if (selected != null) {
    System.out.println("选中：" + selected.getId());
}

// 只允许单选
table.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

table.getItems().remove(selected);            // 删掉选中行
table.getItems().add(new EmsRecord(1, 25.5, "2026-01-01"));
table.getItems().clear();
```

`TableView` 的数据变化（增删改）会自动刷新界面，不用手动通知——这是 `ObservableList` 的功劳。

---

## 11. 属性与观察者

JavaFX 的核心设计：**一切可观察**。

```java
SimpleStringProperty name = new SimpleStringProperty("EMS");
SimpleDoubleProperty temp = new SimpleDoubleProperty(26.4);
SimpleIntegerProperty count = new SimpleIntegerProperty(0);
SimpleBooleanProperty running = new SimpleBooleanProperty(false);

// 监听变化
temp.addListener((obs, oldValue, newValue) -> {
    System.out.println("温度从 " + oldValue + " 变成 " + newValue);
});

// 手动改
temp.set(27.1);

// 绑定：另一个属性跟着变
SimpleStringProperty label = new SimpleStringProperty();
label.bind(Bindings.concat("温度：", temp.asString("%.1f"), " ℃"));

// 数值运算
SimpleDoubleProperty doubled = new SimpleDoubleProperty();
doubled.bind(temp.multiply(2));
```

集合也可以观察：

```java
ObservableList<String> list = FXCollections.observableArrayList();

list.addListener((ListChangeListener<String>) change -> {
    while (change.next()) {
        if (change.wasAdded()) {
            System.out.println("新增：" + change.getAddedSubList());
        }
        if (change.wasRemoved()) {
            System.out.println("删除：" + change.getRemoved());
        }
    }
});
```

---

## 12. 并发：后台任务与界面更新

规则和 Swing 一样：**界面更新必须在 JavaFX 应用线程上，耗时操作放后台**。

### 12.1 Platform.runLater

```java
new Thread(() -> {
    String result = queryDatabase();          // 后台
    Platform.runLater(() -> {
        statusLabel.setText("结果：" + result); // 回界面线程
    });
}).start();
```

### 12.2 Task（带进度和结果）

```java
import javafx.concurrent.Task;

Task<List<EmsRecord>> task = new Task<>() {
    @Override
    protected List<EmsRecord> call() throws Exception {
        return queryAll();                     // 后台执行
    }

    @Override
    protected void succeeded() {
        table.getItems().setAll(getValue());   // 界面线程
        statusLabel.setText("共 " + getValue().size() + " 条");
    }

    @Override
    protected void failed() {
        statusLabel.setText("失败：" + getException().getMessage());
    }
};

new Thread(task).start();
```

### 12.3 Service（可复用的任务）

```java
Service<List<EmsRecord>> service = new Service<>() {
    @Override
    protected Task<List<EmsRecord>> createTask() {
        return new Task<>() {
            @Override
            protected List<EmsRecord> call() throws Exception {
                return queryAll();
            }
        };
    }
};

service.setOnSucceeded(e -> table.getItems().setAll(service.getValue()));
service.restart();          // 每次刷新都调 restart
```

### 12.4 定时刷新

```java
Timeline autoRefresh = new Timeline(
        new KeyFrame(Duration.seconds(5), e -> loadData())
);
autoRefresh.setCycleCount(Timeline.INDEFINITE);
autoRefresh.play();          // 开始
autoRefresh.stop();          // 停止
```

和 Swing 的对应：

| Swing | JavaFX |
| --- | --- |
| `SwingWorker` | `Task` / `Service` |
| `SwingUtilities.invokeLater` | `Platform.runLater` |
| `javax.swing.Timer` | `Timeline` / `AnimationTimer` |
| `setProgress()` + 监听 | `task.progressProperty().addListener` |

进度条绑定：

```java
ProgressBar bar = new ProgressBar(0);
bar.progressProperty().bind(task.progressProperty());
```

---

## 13. 动画

### 13.1 Timeline

```java
Timeline timeline = new Timeline(
        new KeyFrame(Duration.ZERO, new KeyValue(node.opacityProperty(), 1.0)),
        new KeyFrame(Duration.seconds(1), new KeyValue(node.opacityProperty(), 0.2)),
        new KeyFrame(Duration.seconds(2), new KeyValue(node.opacityProperty(), 1.0))
);
timeline.setCycleCount(Timeline.INDEFINITE);
timeline.play();
```

### 13.2 内置过渡

```java
// 淡入淡出
FadeTransition fade = new FadeTransition(Duration.millis(600), label);
fade.setFromValue(1.0);
fade.setToValue(0.0);
fade.play();

// 平移
TranslateTransition move = new TranslateTransition(Duration.millis(500), button);
move.setByX(120);
move.play();

// 缩放
ScaleTransition zoom = new ScaleTransition(Duration.millis(300), node);
zoom.setToX(1.2);
zoom.setToY(1.2);
zoom.setAutoReverse(true);
zoom.setCycleCount(2);
zoom.play();
```

动画用于「数据更新时轻微提示」效果不错：新记录到来时让表格行闪一下，比弹窗友好。

---

## 14. 图表

JavaFX 自带图表，比 Swing 里手画方便得多。

```java
import javafx.scene.chart.*;

CategoryAxis xAxis = new CategoryAxis();
NumberAxis yAxis = new NumberAxis();
yAxis.setLabel("温度 ℃");

LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
chart.setTitle("最近温度趋势");

XYChart.Series<String, Number> series = new XYChart.Series<>();
series.setName("温度");
series.getData().add(new XYChart.Data<>("08:00", 24.1));
series.getData().add(new XYChart.Data<>("09:00", 25.3));
series.getData().add(new XYChart.Data<>("10:00", 27.0));

chart.getData().add(series);
```

刷新数据：

```java
series.getData().clear();
for (EmsRecord r : records) {
    series.getData().add(new XYChart.Data<>(r.getTime(), r.getTemp()));
}
```

其它图表：

| 图表 | 用途 |
| --- | --- |
| `LineChart` | 趋势 |
| `BarChart` | 对比 |
| `PieChart` | 占比 |
| `ScatterChart` | 分布 |
| `AreaChart` | 累计 |

给图表数据点设置样式（让点可见、变色）：

```java
chart.lookup(".chart-series-line").setStyle("-fx-stroke: #e0533d; -fx-stroke-width: 2px;");
```

---

## 15. 对话框与文件选择

### 15.1 Alert

```java
Alert info = new Alert(Alert.AlertType.INFORMATION);
info.setTitle("提示");
info.setHeaderText(null);
info.setContentText("保存成功");
info.showAndWait();

Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
confirm.setTitle("确认");
confirm.setHeaderText("确定删除这一行？");
Optional<ButtonType> result = confirm.showAndWait();
if (result.isPresent() && result.get() == ButtonType.OK) {
    deleteSelected();
}

// 错误
Alert error = new Alert(Alert.AlertType.ERROR, "数据库连接失败");
error.showAndWait();
```

### 15.2 输入框

```java
TextInputDialog dialog = new TextInputDialog("25.0");
dialog.setTitle("输入温度");
dialog.setHeaderText("请输入温度值（-20 ~ 60）");
dialog.setContentText("温度：");

Optional<String> value = dialog.showAndWait();
value.ifPresent(v -> System.out.println("输入：" + v));
```

### 15.3 文件选择

```java
import javafx.stage.FileChooser;

FileChooser chooser = new FileChooser();
chooser.setTitle("导出 CSV");
chooser.getExtensionFilters().add(
        new FileChooser.ExtensionFilter("CSV 文件", "*.csv"));

File file = chooser.showSaveDialog(stage);
if (file != null) {
    exportCsv(file.toPath());
}
```

### 15.4 自定义对话框

用 `Dialog<ButtonType>` 或直接 `Stage`：

```java
Dialog<ButtonType> dialog = new Dialog<>();
dialog.setTitle("添加记录");
dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

TextField tempField = new TextField();
dialog.getDialogPane().setContent(new VBox(8, new Label("温度："), tempField));

Optional<ButtonType> result = dialog.showAndWait();
if (result.isPresent() && result.get() == ButtonType.OK) {
    System.out.println(tempField.getText());
}
```

---

## 16. 窗口 Stage

```java
stage.setTitle("EMS 环境监测");
stage.getIcons().add(new Image(getClass().getResourceAsStream("/icons/app.png")));
stage.setWidth(900);
stage.setHeight(560);
stage.setMinWidth(600);
stage.setMinHeight(400);
stage.centerOnScreen();
stage.setResizable(true);

// 模态
stage.initModality(Modality.WINDOW_MODAL);
stage.initOwner(mainStage);

// 关闭事件
stage.setOnCloseRequest(event -> {
    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "确定退出？");
    if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
        event.consume();          // 取消关闭
    }
});
```

窗口大小保存（和 Swing 手册第 18.2 节思路一致，存到 properties）。

程序退出：

```java
Platform.exit();          // 正常退出
System.exit(0);           // 强制退出（确保后台线程也结束）
```

JavaFX 默认在最后一个窗口关闭时退出；如果有非守护线程（比如数据库连接池、定时器）还活着，要显式退出。

---

## 17. 打包与分发

### 17.1 为什么不能直接打普通 jar

JavaFX 是独立模块，普通 fat jar 双击会因为找不到模块而报
`JavaFX runtime components are missing`。

### 17.2 jpackage（推荐，生成 exe）

JDK 14+ 自带 `jpackage`：

```bash
jpackage --type app-image ^
         --name EmsMonitor ^
         --input out ^
         --main-jar EmsMonitor.jar ^
         --main-class com.github.rayman717.ui.EmsFxApp ^
         --module-path "E:\javafx-sdk-17.0.9\lib" ^
         --add-modules javafx.controls,javafx.fxml ^
         --win-console
```

参数说明：

| 参数 | 作用 |
| --- | --- |
| `--type app-image` | 生成免安装目录（`--type exe` 生成安装包） |
| `--input out` | 放 class 的目录 |
| `--main-jar` | 主 jar（可以是普通 jar） |
| `--module-path` | JavaFX 库位置 |
| `--win-console` | 保留控制台，方便看报错（调试时加） |

生成 `EmsMonitor\EmsMonitor.exe`，双击就能跑，目标机器**不需要装 Java**。

### 17.3 临时方案：写 bat 启动

```bat
@echo off
java --module-path "E:\javafx-sdk-17.0.9\lib" ^
     --add-modules javafx.controls,javafx.fxml ^
     -cp "out;mysql-connector-java-5.1.49.jar" ^
     com.github.rayman717.ui.EmsFxApp
pause
```

`pause` 保证能看到报错。

---

## 18. 实战：EMS 数据监控界面

把前面内容串起来：JavaFX 版监控窗口——表格 + 定时刷新 + 状态栏，数据来自 `ems` 表。

```java
package com.github.rayman717.ui;

import com.github.rayman717.entity.DbConfig;
import com.github.rayman717.util.ConfigManager;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * JavaFX 版 EMS 数据监控窗口。
 */
public class EmsFxApp extends Application {

    private final ObservableList<EmsFxRecord> records = FXCollections.observableArrayList();
    private final Label statusLabel = new Label("就绪");
    private final TableView<EmsFxRecord> table = new TableView<>(records);
    private ScheduledExecutorService scheduler;
    private boolean autoRefresh = false;

    @Override
    public void start(Stage stage) {
        ConfigManager.initConfig();

        // 列
        TableColumn<EmsFxRecord, Integer> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        idCol.setPrefWidth(60);

        TableColumn<EmsFxRecord, Double> tempCol = new TableColumn<>("温度");
        tempCol.setCellValueFactory(new PropertyValueFactory<>("temp"));
        tempCol.setPrefWidth(100);
        tempCol.setCellFactory(col -> new TableCell<EmsFxRecord, Double>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(String.format("%.1f", value));
                    setStyle(value > 30 ? "-fx-text-fill: red; -fx-font-weight: bold;" : "");
                }
            }
        });

        TableColumn<EmsFxRecord, Double> humCol = new TableColumn<>("湿度");
        humCol.setCellValueFactory(new PropertyValueFactory<>("humidity"));
        humCol.setPrefWidth(100);

        TableColumn<EmsFxRecord, String> timeCol = new TableColumn<>("时间");
        timeCol.setCellValueFactory(new PropertyValueFactory<>("time"));
        timeCol.setPrefWidth(180);

        table.getColumns().addAll(idCol, tempCol, humCol, timeCol);
        table.setPlaceholder(new Label("暂无数据"));

        // 顶部按钮
        Button refreshBtn = new Button("刷新");
        refreshBtn.setOnAction(e -> loadData());

        CheckBox autoBox = new CheckBox("自动刷新（5 秒）");
        autoBox.selectedProperty().addListener((obs, oldV, newV) -> {
            autoRefresh = newV;
        });

        HBox toolbar = new HBox(10, refreshBtn, autoBox);
        toolbar.setPadding(new Insets(8));

        BorderPane root = new BorderPane();
        root.setTop(toolbar);
        root.setCenter(table);
        root.setBottom(new HBox(8, statusLabel));

        Scene scene = new Scene(root, 860, 520);
        stage.setTitle("EMS 环境监测（JavaFX）");
        stage.setScene(scene);
        stage.show();

        // 每 5 秒检查一次是否需要刷新
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ems-refresh");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(() -> {
            if (autoRefresh) {
                loadData();
            }
        }, 5, 5, TimeUnit.SECONDS);

        loadData();
    }

    /** 后台查库，回界面线程更新表格 */
    private void loadData() {
        statusLabel.setText("正在读取…");

        Task<List<EmsFxRecord>> task = new Task<>() {
            @Override
            protected List<EmsFxRecord> call() throws Exception {
                return queryLatest(50);
            }
        };

        task.setOnSucceeded(e -> {
            records.setAll(task.getValue());
            statusLabel.setText("共 " + records.size() + " 条");
        });
        task.setOnFailed(e -> statusLabel.setText("读取失败：" + task.getException().getMessage()));

        new Thread(task, "ems-query").start();
    }

    private List<EmsFxRecord> queryLatest(int limit) throws Exception {
        DbConfig config = ConfigManager.getDbConfig();
        String url = "jdbc:mysql://" + config.ip + ":3306/" + config.dbName
                + "?useSSL=false&characterEncoding=utf8";
        String sql = "SELECT id, Temp, Humidity, `Time` FROM ems ORDER BY id DESC LIMIT ?";

        List<EmsFxRecord> list = new ArrayList<>();
        try (Connection con = DriverManager.getConnection(url, config.user, config.password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new EmsFxRecord(
                            rs.getInt("id"),
                            rs.getDouble("Temp"),
                            rs.getDouble("Humidity"),
                            String.valueOf(rs.getTimestamp("Time"))));
                }
            }
        }
        return list;
    }

    @Override
    public void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
        Platform.exit();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

实体类（属性风格）：

```java
package com.github.rayman717.ui;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;

public class EmsFxRecord {
    private final SimpleIntegerProperty id;
    private final SimpleDoubleProperty temp;
    private final SimpleDoubleProperty humidity;
    private final SimpleStringProperty time;

    public EmsFxRecord(int id, double temp, double humidity, String time) {
        this.id = new SimpleIntegerProperty(id);
        this.temp = new SimpleDoubleProperty(temp);
        this.humidity = new SimpleDoubleProperty(humidity);
        this.time = new SimpleStringProperty(time);
    }

    public int getId() { return id.get(); }
    public SimpleIntegerProperty idProperty() { return id; }

    public double getTemp() { return temp.get(); }
    public SimpleDoubleProperty tempProperty() { return temp; }

    public double getHumidity() { return humidity.get(); }
    public SimpleDoubleProperty humidityProperty() { return humidity; }

    public String getTime() { return time.get(); }
    public SimpleStringProperty timeProperty() { return time; }
}
```

运行：

```bash
javac -encoding UTF-8 -d out --module-path "E:\javafx-sdk-17.0.9\lib" ^
      --add-modules javafx.controls ^
      -cp "mysql-connector-java-5.1.49.jar" ^
      src\com\github\rayman717\ui\*.java

java --module-path "E:\javafx-sdk-17.0.9\lib" ^
     --add-modules javafx.controls ^
     -cp "out;mysql-connector-java-5.1.49.jar" ^
     com.github.rayman717.ui.EmsFxApp
```

---

## 19. 常见坑

| 坑 | 现象 | 解决 |
| --- | --- | --- |
| 没配 JavaFX 模块 | `JavaFX runtime components are missing` | 加 `--module-path` 和 `--add-modules` |
| 只把 jar 加到 `-cp` | 编译过、运行报错 | 必须用 `--module-path` |
| IDEA 里没加 Libraries | 找不到 `javafx.*` | Project Structure 里添加 SDK 的 lib |
| FXML 路径写错 | `NullPointerException` 或 `Location is not set` | 用 `/` 开头、确认在 classpath 里 |
| `fx:id` 和字段名不一致 | 注入的字段是 null | 名字必须一模一样 |
| `onAction` 方法没加 `@FXML` | 点击无反应（或反射异常） | 加 `@FXML` |
| 后台线程直接改界面 | 界面不刷新或抛异常 | 用 `Platform.runLater` / `Task` |
| 关闭窗口进程不退出 | 后台线程还活着 | `Platform.exit()` 或 `System.exit(0)` |
| 打包成 jar 双击没反应 | 找不到 JavaFX 模块 | 用 `jpackage` 打包 |
| 中文显示成方块 | 字体没有中文 | CSS 指定微软雅黑 |
| 表格列空白 | 实体没有 `xxxProperty()` 方法 | 补属性方法，或改用 lambda 取值 |
| 图表数据不更新 | 没清空旧数据 | `series.getData().clear()` 再重加 |
| 关闭窗口后定时器还在跑 | 没 `shutdown` | `stop()` 里关闭线程池 |

---

## 20. 速查表

### 20.1 程序骨架

| 我想…… | 代码 |
| --- | --- |
| 启动应用 | `launch(args)` |
| 创建窗口 | `Stage stage = new Stage(); stage.show();` |
| 设置场景 | `stage.setScene(new Scene(root, 800, 600));` |
| 加载 FXML | `new FXMLLoader(getClass().getResource("/view/x.fxml")).load()` |
| 退出 | `Platform.exit()` / `System.exit(0)` |

### 20.2 布局与控件

| 我想…… | 代码 |
| --- | --- |
| 竖排 | `new VBox(8, a, b)` |
| 横排 | `new HBox(8, a, b)` |
| 上中下 | `BorderPane` + `setTop/setCenter/setBottom` |
| 两列表单 | `GridPane` + `add(node, col, row)` |
| 占位提示 | `field.setPromptText("请输入")` |
| 按钮点击 | `btn.setOnAction(e -> run())` |
| 下拉选择 | `combo.getSelectionModel().getSelectedItem()` |

### 20.3 数据与绑定

| 我想…… | 代码 |
| --- | --- |
| 可观察列表 | `FXCollections.observableArrayList()` |
| 表格数据 | `new TableView<>(items)` |
| 列绑定字段 | `col.setCellValueFactory(new PropertyValueFactory<>("id"))` |
| 文字跟随输入 | `label.textProperty().bind(field.textProperty())` |
| 双向同步 | `a.textProperty().bindBidirectional(b.textProperty())` |

### 20.4 并发

| 我想…… | 代码 |
| --- | --- |
| 后台执行 | `new Thread(task).start()` |
| 回界面线程 | `Platform.runLater(() -> label.setText(...))` |
| 带结果的任务 | `Task<T>` + `setOnSucceeded` |
| 进度条 | `bar.progressProperty().bind(task.progressProperty())` |
| 定时 | `Timeline` + `KeyFrame(Duration.seconds(5), e -> load())` |

### 20.5 运行参数

```bash
javac --module-path "E:\javafx-sdk-17.0.9\lib" --add-modules javafx.controls,javafx.fxml -d out ...

java --module-path "E:\javafx-sdk-17.0.9\lib" --add-modules javafx.controls,javafx.fxml -cp "out;mysql-connector-java-5.1.49.jar" 主类
```

一句话：**JavaFX 比 Swing 好看、好用，但要多配一个 JavaFX SDK；配置一次，之后和普通 Java 一样写。**

---

## 附：代码与注释对照表

| 代码 | 作用（注释） | 参数/说明 |
| --- | --- | --- |
| **一、程序结构** | | |
| `class App extends Application` | 入口类 | 重写 `start(Stage)` |
| `launch(args)` | 启动 | `args`：命令行参数 |
| `void start(Stage stage)` | 创建界面 | 由 JavaFX 自动调用 |
| `new Scene(root, 800, 600)` | 创建场景 | `root`：根节点；宽高像素 |
| `stage.setScene(scene)` | 设置场景 | |
| `stage.show()` | 显示窗口 | |
| `stage.setTitle("标题")` | 窗口标题 | |
| `Platform.exit()` | 退出程序 | |
| **二、布局** | | |
| `new VBox(8, a, b)` | 竖排 | `8`：间距；后面是子节点 |
| `new HBox(8)` | 横排 | |
| `new BorderPane()` | 上下左右中 | `setTop/setCenter/setBottom/setLeft/setRight` |
| `new GridPane()` | 网格 | `add(node, 列, 行)`；`setHgap`、`setVgap` |
| `new FlowPane()` | 自动换行 | |
| `new StackPane()` | 层叠居中 | |
| `new AnchorPane()` | 锚点定位 | `setTopAnchor` 等 |
| `new ScrollPane(node)` | 滚动容器 | |
| `new TabPane()` | 分页 | `addTab("标题", node)` |
| `new SplitPane(a, b)` | 分栏 | `setDividerPositions(0.3)` |
| `HBox.setHgrow(node, Priority.ALWAYS)` | 横向拉伸 | 占剩余空间 |
| `VBox.setVgrow(node, Priority.ALWAYS)` | 纵向拉伸 | |
| **三、控件** | | |
| `new Label("文字")` | 标签 | |
| `new Button("文字")` | 按钮 | `setOnAction` |
| `new TextField()` | 单行输入 | `setPromptText("请输入")` 占位提示 |
| `new PasswordField()` | 密码框 | |
| `new TextArea()` | 多行文本 | `setEditable(false)` 只读 |
| `new CheckBox("文字")` | 勾选 | `isSelected()` |
| `new RadioButton("文字")` + `ToggleGroup` | 单选 | 同组互斥 |
| `new ComboBox<String>()` | 下拉 | `getItems().addAll(...)`；`getSelectionModel()` |
| `new ListView<String>()` | 列表 | `getItems()` |
| `new TableView<>()` | 表格 | 见第六节 |
| `new TreeView<>()` | 树 | |
| `new ProgressBar(0.35)` | 进度条 | 0~1 小数；`-1` 表示不确定 |
| `new Slider(0, 100, 40)` | 滑块 | 最小、最大、初值 |
| `new Spinner(...)` | 数字调节 | `SpinnerNumberModel` |
| `new MenuBar()` | 菜单栏 | |
| **四、事件与绑定** | | |
| `btn.setOnAction(e -> { })` | 按钮点击 | `e`：`ActionEvent` |
| `field.textProperty().addListener((obs, o, n) -> { })` | 文字变化 | 旧值、新值 |
| `check.selectedProperty().addListener(...)` | 勾选变化 | |
| `label.textProperty().bind(field.textProperty())` | 单向绑定 | 一边变另一边跟着变 |
| `a.textProperty().bindBidirectional(b.textProperty())` | 双向绑定 | |
| `Bindings.concat("温度：", temp, " ℃")` | 拼接绑定 | |
| `temp.asString("%.1f")` | 数值格式化 | |
| `Platform.runLater(() -> { })` | 回界面线程 | 后台线程更新界面必须用 |
| **五、FXML** | | |
| `new FXMLLoader(getClass().getResource("/view/x.fxml"))` | 加载 FXML | 路径从 classpath 根开始 |
| `loader.load()` | 得到根节点 | 返回 `Parent` |
| `fx:controller="包.Controller"` | 指定控制器 | FXML 里写 |
| `@FXML private Button btn;` | 注入控件 | 名字与 `fx:id` 一致 |
| `@FXML private void onRefresh() { }` | 注入事件 | FXML 里 `onAction="#onRefresh"` |
| `@FXML private void initialize() { }` | 初始化 | 控件注入后自动调用 |
| **六、TableView** | | |
| `ObservableList<E> items = FXCollections.observableArrayList()` | 数据源 | 变化自动刷新 |
| `new TableView<>(items)` | 表格 | |
| `new TableColumn<>("列名")` | 列 | |
| `col.setCellValueFactory(new PropertyValueFactory<>("id"))` | 绑定字段 | 实体要有 `idProperty()` |
| `col.setCellValueFactory(c -> c.getValue().idProperty().asObject())` | lambda 绑定 | 属性不是 Observable 时 |
| `col.setCellFactory(...)` | 自定义单元格 | 改颜色、加图标 |
| `table.getItems().add(record)` | 加一行 | |
| `table.getSelectionModel().getSelectedItem()` | 选中行 | 没选返回 null |
| **七、并发** | | |
| `new Thread(() -> { }).start()` | 后台线程 | 不能直接改界面 |
| `Task<T>` + `call()` | 后台任务 | `setOnSucceeded` 取结果 |
| `task.setOnFailed(e -> ...)` | 失败回调 | `getException()` |
| `Service<T>` + `restart()` | 可复用任务 | |
| `bar.progressProperty().bind(task.progressProperty())` | 进度绑定 | |
| `new Timeline(new KeyFrame(Duration.seconds(5), e -> ...))` | 定时 | `setCycleCount(INDEFINITE)` |
| **八、动画与图表** | | |
| `FadeTransition(Duration.millis(600), node)` | 淡入淡出 | `play()` |
| `TranslateTransition(...)` | 平移 | `setByX` |
| `ScaleTransition(...)` | 缩放 | `setToX` |
| `new LineChart<>(xAxis, yAxis)` | 折线图 | `XYChart.Series` |
| `series.getData().add(new XYChart.Data<>("08:00", 24.1))` | 加数据点 | |
| `chart.getData().add(series)` | 加系列 | |
| **九、对话框** | | |
| `new Alert(AlertType.INFORMATION, "文字")` | 提示 | `showAndWait()` |
| `AlertType.CONFIRMATION` | 确认框 | 返回 `Optional<ButtonType>` |
| `new TextInputDialog("默认值")` | 输入框 | `showAndWait()` 取 `String` |
| `new FileChooser().showSaveDialog(stage)` | 保存对话框 | 返回 `File` |
| `Dialog<ButtonType>` | 自定义对话框 | `setContent(node)` |
| **十、CSS 与打包** | | |
| `scene.getStylesheets().add("/css/app.css")` | 加载样式 | 路径要 `toExternalForm()` |
| `button.getStyleClass().add("primary")` | 加样式类 | CSS 里 `.primary { }` |
| `button.setStyle("-fx-text-fill: red;")` | 内联样式 | 调试用 |
| `--module-path ... --add-modules javafx.controls` | 运行参数 | 必须加，否则报 missing |
| `jpackage --type app-image ...` | 打包 exe | 目标机不用装 Java |

---

## 附：动画、CSS 与 12 个常见坑

### 一、内置动画类型

```java
FadeTransition fade = new FadeTransition(Duration.millis(500), node);
fade.setToValue(0.3);
fade.play();

TranslateTransition move = new TranslateTransition(Duration.millis(500), node);
move.setByX(120);
move.play();

ScaleTransition zoom = new ScaleTransition(Duration.millis(300), node);
zoom.setToX(1.2);
zoom.setToY(1.2);
zoom.setAutoReverse(true);
zoom.setCycleCount(2);
zoom.play();

RotateTransition rotate = new RotateTransition(Duration.millis(800), node);
rotate.setByAngle(360);
rotate.play();
```

### 二、Timeline 做循环动画

```java
Timeline timeline = new Timeline(
        new KeyFrame(Duration.ZERO, new KeyValue(node.opacityProperty(), 1.0)),
        new KeyFrame(Duration.seconds(1), new KeyValue(node.opacityProperty(), 0.2)),
        new KeyFrame(Duration.seconds(2), new KeyValue(node.opacityProperty(), 1.0))
);
timeline.setCycleCount(Timeline.INDEFINITE);
timeline.play();
```

### 三、CSS 常用属性

```css
.button {
    -fx-background-color: #2f6fdd;
    -fx-text-fill: white;
    -fx-font-size: 14px;
    -fx-background-radius: 6;
    -fx-padding: 6 16;
}

.label {
    -fx-text-fill: #333;
}

.table-view .column-header {
    -fx-background-color: #f5f7fa;
}
```

引入：

```java
scene.getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());
```

### 四、12 个常见坑

| # | 问题 | 原因 | 解决 |
| --- | --- | --- | --- |
| 1 | `JavaFX runtime components are missing` | 没配模块 | `--module-path` + `--add-modules` |
| 2 | 找不到 `javafx.*` | 没加库 | IDEA 里加 Libraries |
| 3 | FXML 加载报 null | 路径错 | `/` 开头，确认在 classpath |
| 4 | `fx:id` 注入 null | 字段名不一致 | 名字对齐 |
| 5 | 点击没反应 | 方法没 `@FXML` | 加注解 |
| 6 | 界面卡死 | 在应用线程查库 | `Task` / `Platform.runLater` |
| 7 | 关闭后进程不退 | 有非守护线程 | `Platform.exit()` |
| 8 | 打包双击没反应 | 缺模块 | 用 `jpackage` |
| 9 | 中文方块 | 字体问题 | CSS 指定微软雅黑 |
| 10 | 表格列空白 | 实体缺属性方法 | 用 `PropertyValueFactory` 或 lambda |
| 11 | 图表不更新 | 没清旧数据 | `series.getData().clear()` |
| 12 | 动画卡顿 | 频繁重绘 | 减少节点、用 Timeline 控制帧 |

### 五、Stage 常用设置

```java
stage.setTitle("标题");
stage.getIcons().add(new Image(getClass().getResourceAsStream("/icon.png")));
stage.setWidth(900);
stage.setHeight(560);
stage.setMinWidth(600);
stage.setResizable(true);
stage.centerOnScreen();
stage.setOnCloseRequest(e -> {
    // 确认关闭
});
```

### 六、窗口尺寸保存

```java
Properties prop = load();
double w = Double.parseDouble(prop.getProperty("win.w", "900"));
double h = Double.parseDouble(prop.getProperty("win.h", "560"));
stage.setWidth(w);
stage.setHeight(h);

stage.setOnCloseRequest(e -> {
    prop.setProperty("win.w", String.valueOf(stage.getWidth()));
    prop.setProperty("win.h", String.valueOf(stage.getHeight()));
    store(prop);
});
```

### 七、表格数据刷新

```java
// 方式一：ObservableList 直接改
items.setAll(newList);

// 方式二：清空再加
items.clear();
items.addAll(newList);

// 方式三：Property 变了自动刷新
record.setTemp(27.0);      // 单元格自动更新
```

