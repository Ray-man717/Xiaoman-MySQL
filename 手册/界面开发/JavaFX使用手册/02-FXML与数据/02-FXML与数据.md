# JavaFX使用手册（FXML与数据）

> 本卷内容：FXML、事件绑定、CSS、表格、属性、并发

## 目录

1. [7. FXML：把界面和代码分开](#7-fxml把界面和代码分开)
2. [8. 事件处理与属性绑定](#8-事件处理与属性绑定)
3. [9. CSS 样式](#9-css-样式)
4. [10. 表格 TableView](#10-表格-tableview)
5. [11. 属性与观察者](#11-属性与观察者)
6. [12. 并发：后台任务与界面更新](#12-并发后台任务与界面更新)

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
      fx:welcomeController="app.HelloController"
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
      fx:welcomeController="app.HelloController"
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
        Parent root = loader.load();      // 这里会创建界面 + 创建 WelcomeController + 注入控件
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
- `xmlns:fx` 让 `fx:` 这个前缀可用，**这是 FXML 的语法标记**，不写的话 `fx:welcomeController` 会报错。

记住：**`fx:` 开头的是「FXML 指令」，不是控件属性**。

#### `fx:welcomeController`：指定控制器

```xml
fx:welcomeController="app.HelloController"
```

- 值是**完整类名**（包含包名），不是文件名；
- `FXMLLoader.load()` 时会 `new` 这个类的实例；
- 一个 FXML 只能指定一个 welcomeController。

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
3. 创建 fx:welcomeController 指定的 Controller 实例（无参构造）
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
HelloController welcomeController = loader.getController();
welcomeController.setService(myService);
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
HelloController welcomeController = loader.getController();   // 加载后才能取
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
<Label text="${welcomeController.title}"/>
```

```java
public class HelloController {
    private final StringProperty title = new SimpleStringProperty("标题");
    public StringProperty titleProperty() { return title; }
}
```

含义：Label 的 `text` 跟着 `welcomeController.title` 变。日常项目里少用，用 `@FXML` 注入 + 代码设置更直观。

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
| `ClassNotFoundException` | `fx:welcomeController` 的类名或包名错 | 写完整类名，和 package 一致 |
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
      fx:welcomeController="app.LoginController"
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

---

## 本卷小结与练习

### 小结

| 主题 | 记住这一句 |
| --- | --- |
| FXML | 界面放 XML，逻辑放 Controller，`fx:id` 和字段同名 |
| 三件套 | `fx:welcomeController`、`fx:id`、`onAction` |
| 注入 | `@FXML` 字段 + `initialize()` |
| 绑定 | `bind`、`bindBidirectional` |
| 表格 | `ObservableList` + `TableView` + `CellValueFactory` |
| 并发 | `Task` + `Platform.runLater` |

### 练习

1. **FXML 登录窗口**：把 7.11 的登录窗口改成 FXML 版；
2. **表格刷新**：用 `Task` 定时拉数据，`succeeded()` 里 `items.setAll(...)`；
3. **输入联动**：输入框内容实时绑定到一个 `Label` 上显示。

