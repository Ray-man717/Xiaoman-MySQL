package com.github.rayman717.view;

import com.github.rayman717.util.log.LogUtil;
import com.github.rayman717.view.JavaFX.Controller.WelcomeController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.awt.*;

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

        FXMLLoader loader = new FXMLLoader();
        loader.setLocation(JavaFXMain.class.getResource("/style/welcome.fxml"));
        WelcomeController welcomeController = loader.getController();

        Parent root = (Parent) loader.load();

        Scene scene = new Scene(root);
        try{
            scene.getStylesheets().add(JavaFXMain.class.getResource("/CSS/style.css").toExternalForm());
            LogUtil.debug("CSS加载","JavaFXMain");
        }catch(NullPointerException e){
            LogUtil.error("CSS异常","JavaFXMain");
        }

        primaryStage.setScene(scene);
        primaryStage.setTitle("欢迎");
        LogUtil.debug("Client启动","JavaFXMain");
        primaryStage.show();

    }

    /** 供非 Application 类直接启动本界面的入口（调试用）。 */
    public static class Launcher{
        public static void main(String[] args) { Application.launch(JavaFXMain.class, args); }
    }
}
