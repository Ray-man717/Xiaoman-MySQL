package com.github.rayman717.Client.view;

import com.github.rayman717.util.log.LogUtil;
import com.github.rayman717.Client.view.Controller.WelcomeController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX 界面入口。
 *
 * <p>继承 javafx.application.Application，由 Main 里的 Application.launch(...) 启动。
 * 启动后加载欢迎页 welcome.fxml（对应的控制器是 WelcomeController），
 * 页面上的登录/加入按钮由该控制器处理，会再加载 login.fxml / dashboard.fxml。
 *
 * <p>注意：Application 的生命周期由 JavaFX 管理，不要手动 new 本类。
 */
public class JavaFXMain extends Application {
    /**
     * 搭建主窗口：加载欢迎页 FXML，挂样式表，显示窗口。
     *
     * @param primaryStage 主窗口
     */
    @Override
    public void start(Stage primaryStage) throws Exception {
        // 注意：start() 运行在 JavaFX 应用线程，界面操作都必须在这个线程里做

        // 加载器：指定要加载的 fxml 文件
        FXMLLoader loader = new FXMLLoader();                              // FXML 加载器
        loader.setLocation(JavaFXMain.class.getResource("/fxml/welcome.fxml"));  // 欢迎页
        // 提前取控制器（注意：此时还没 load()，可能返回 null，这个变量后面也没用到）
        WelcomeController welcomeController = loader.getController();      // 控制器（可能为 null）

        // 真正加载 fxml，得到界面根节点
        Parent root = (Parent) loader.load();                              // 加载 FXML

        // 用根节点创建场景
        Scene scene = new Scene(root);                                     // 创建场景
        // 加载样式表：资源缺失会抛 NPE，被下面捕获，不影响界面显示
        try{
            scene.getStylesheets().add(JavaFXMain.class.getResource("/css/style.css").toExternalForm());
            LogUtil.debug("CSS加载","JavaFXMain");
        }catch(NullPointerException e){
            LogUtil.error("CSS异常","JavaFXMain");
        }

        // 场景挂到主窗口
        primaryStage.setScene(scene);
        primaryStage.setTitle("欢迎");
        LogUtil.debug("Client启动","JavaFXMain");
        // 显示窗口
        primaryStage.show();

    }

    /** 供非 Application 类直接启动本界面的入口（调试用）。 */
    public static class Launcher{
        public static void main(String[] args) { Application.launch(JavaFXMain.class, args); }
    }
}
