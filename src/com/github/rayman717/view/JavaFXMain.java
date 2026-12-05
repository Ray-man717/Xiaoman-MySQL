package com.github.rayman717.view;

import com.github.rayman717.util.log.LogUtil;
import com.github.rayman717.view.JavaFX.DashboardView;
import javafx.application.Application;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

/**
 * JavaFX 界面入口（登录页）。
 *
 * <p>继承 javafx.application.Application，由 Main 里的 Application.launch(...) 启动。
 * 界面很简单：深色背景 + 一个标题 + 一个"进入系统"按钮；
 * 点按钮后切到监护大屏（DashboardView），同时启动 TCP 客户端线程接收报警。
 *
 * <p>注意：Application 的生命周期由 JavaFX 管理，不要手动 new 本类。
 */
public class JavaFXMain extends Application {
    /**
     * 搭建登录窗口（JavaFX 启动后会回调本方法）。
     *
     * @param primaryStage 主窗口
     */
    @Override
    public void start(Stage primaryStage) throws Exception {
        // 启动日志：确认界面线程已经起来
        // 注意：start() 运行在 JavaFX 应用线程，界面操作都必须在这个线程里做
        LogUtil.info("JavaFX Main已启动", JavaFXMain.class.getSimpleName());

        // ── 标题文字 ──
        Label name = new Label("守望——自动检测系统");          //标题文字
        // 内联样式：青色、32px、加粗（内联样式优先级高于外部 CSS）
        name.setStyle("-fx-text-fill: #00FFFF; -fx-font-size: 32px; -fx-font-weight: bold;");

        // ── 登录按钮 ──
        Button signIn = new Button("进入系统");      //登录按钮（暂未绑定事件）
        // 内联样式：青色底、黑字、20px、内边距 10 30
        signIn.setStyle("-fx-background-color: #00FFFF; -fx-text-fill: black; -fx-font-size: 20px; -fx-padding: 10 30 10 30;");
        // 鼠标移到按钮上时变成小手
        signIn.setCursor(Cursor.HAND);
        // 在 GridPane 的单元格里水平居中
        GridPane.setHalignment(signIn, HPos.CENTER); // 按钮水平居中

        //点击后切到大屏并连上 TCP 服务
        signIn.setOnAction(e -> {
            // 构建大屏场景（只含界面，数据后面由 TCP 客户端推过来）
            Scene dash = DashboardView.getScene();
            // 启动 TCP 客户端线程，负责接收服务端广播的报警
            new DashboardView().createClient();
            // 把窗口内容换成大屏
            primaryStage.setScene(dash);
            // 修改窗口标题
            primaryStage.setTitle("客户端V3.3");
            // 重新显示窗口
            primaryStage.show();

        });

        // ── 布局容器：网格 ──
        GridPane gridPane = new GridPane();
        // 列间水平间距 10px
        gridPane.setHgap(10);
        // 行间垂直间距 20px
        gridPane.setVgap(20);
        // 四周留白 25px
        gridPane.setPadding(new Insets(25, 25, 25, 25));
        // 整个网格在场景里居中
        gridPane.setAlignment(Pos.CENTER);
        // 标题：第 0 列、第 0 行，占 2 列 1 行
        gridPane.add(name,0,0,2,1);
        // 按钮：第 0 列、第 1 行，占 2 列 1 行
        gridPane.add(signIn,0,1,2,1);

        // 网格背景色：深蓝
        gridPane.setStyle("-fx-background-color: #1a1a2e;");

        // 场景大小 600×400
        Scene scene = new Scene(gridPane,600,400);

        //加载样式表，找不到就忽略
        try {
            // 从 classpath 加载外部 CSS（style.css 缺失会抛异常）
            scene.getStylesheets().add(getClass().getResource("/CSS/style.css").toExternalForm());
        } catch (Exception e) {
            // 缺样式表不影响功能，只影响外观
            System.out.println("CSS 没找到，检查一下路径！");
        }
        // 把场景交给主窗口
        // Scene 是"窗口内容"，Stage 是"窗口本身"
        primaryStage.setScene(scene);
        // 登录窗口标题
        primaryStage.setTitle("HMS登录");
        // 显示窗口
        primaryStage.show();
    }

    /** 供非 Application 类直接启动本界面的入口（调试用）。 */
    public static class Launcher{
        public static void main(String[] args) { Application.launch(JavaFXMain.class, args); }
    }
}
