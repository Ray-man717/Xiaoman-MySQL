package com.github.rayman717.view;

import com.github.rayman717.util.LogUtil;
import javafx.application.Application;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

/** JavaFX 界面入口：一个标题 + 一个登录按钮的演示窗口。 */
public class JavaFXMain extends Application {
    /** 搭建登录窗口：点"进入系统"切到监护大屏。 */
    @Override
    public void start(Stage primaryStage) throws Exception {
        LogUtil.info("JavaFX Main已启动", JavaFXMain.class.getSimpleName());
        Label name = new Label("守望——自动检测系统");          //标题文字
        name.setStyle("-fx-text-fill: #00FFFF; -fx-font-size: 32px; -fx-font-weight: bold;");
        Button signIn = new Button("进入系统");      //登录按钮（暂未绑定事件）
        signIn.setStyle("-fx-background-color: #00FFFF; -fx-text-fill: black; -fx-font-size: 20px; -fx-padding: 10 30 10 30;");
        signIn.setCursor(Cursor.HAND);
        GridPane.setHalignment(signIn, HPos.CENTER); // 按钮水平居中
        //点击后切到大屏并连上 TCP 服务
        signIn.setOnAction(e -> {
            Scene dash = DashboardView.getScene();
            new DashboardView().createClient();
            primaryStage.setScene(dash);
            primaryStage.setTitle("客户端V3.2");
            primaryStage.show();

        });

        GridPane gridPane = new GridPane();
        gridPane.setHgap(10);
        gridPane.setVgap(20);
        gridPane.setPadding(new Insets(25, 25, 25, 25));
        gridPane.setAlignment(Pos.CENTER);
        gridPane.add(name,0,0,2,1);
        gridPane.add(signIn,0,1,2,1);

        gridPane.setStyle("-fx-background-color: #1a1a2e;");

        Scene scene = new Scene(gridPane,600,400);

        //加载样式表，找不到就忽略
        try {
            scene.getStylesheets().add(getClass().getResource("/CSS/style.css").toExternalForm());
        } catch (Exception e) {
            System.out.println("CSS 没找到，检查一下路径！");
        }
        primaryStage.setScene(scene);
        primaryStage.setTitle("HMS登录");
        primaryStage.show();
    }
    /** 供非 Application 类直接启动本界面。 */
    public static class Launcher{
        public static void main(String[] args) { Application.launch(JavaFXMain.class, args); }
    }
}
