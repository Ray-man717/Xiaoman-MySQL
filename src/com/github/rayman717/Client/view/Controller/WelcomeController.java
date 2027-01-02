package com.github.rayman717.Client.view.Controller;

import com.github.rayman717.util.log.LogUtil;
import com.github.rayman717.Client.view.JavaFXMain;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * 欢迎页控制器。
 *
 * <p>对应 welcome.fxml，页面上有"登录"和"加入"两个按钮，
 * 都通过同一个方法 handleClick 处理，靠事件源判断点的是哪个。
 * - 登录：打开 Login.fxml 对话框，登录成功后把当前窗口内容换成 dashboard.fxml；
 * - 加入：目前用 if (true) 占位，直接进入大屏（后续要改成真正的加入逻辑）。
 */
public class WelcomeController {
    /** "请登录"提示标签。 */
    @FXML private Label PleaseLogin;      // 提示标签
    /** 账号相关提示标签。 */
    @FXML private Label accounts;         // 账号提示
    /** 注册按钮（当前未绑定处理方法）。 */
    @FXML private Button registration;    // 注册按钮
    /** 登录按钮。 */
    @FXML private Button Login;           // 登录按钮
    /** 加入按钮。 */
    @FXML private Button join;            // 加入按钮

    /**
     * 两个按钮的统一处理入口：通过事件源判断点击的是哪个按钮。
     *
     * @param event 点击事件
     */
    @FXML
    private void handleClick(ActionEvent event)throws Exception {
        // 拿到被点击的按钮（事件源）
        Button clicked = (Button) event.getSource();      // 事件源即按钮
        // 记录点击日志
        LogUtil.debug("点击"+clicked,"WelcomeController"); // 调试日志
        // ── 分支一：点了"登录" ──
        if(clicked == Login){

            // 新建一个模态登录窗口
            Stage stage = new Stage();                     // 登录对话框
            // APPLICATION_MODAL：打开期间主窗口不可操作
            stage.initModality(Modality.APPLICATION_MODAL); // 模态
            // 窗口标题
            stage.setTitle("登录");                         // 标题文字
            // 加载登录页 fxml
            Parent loginRoot = FXMLLoader.load(getClass().getResource("/fxml/Login.fxml"));
            // 用 fxml 根节点创建场景
            Scene loginScene = new Scene(loginRoot);        // 登录页场景
            // 加载样式表：找不到时只记日志，不影响功能
            try{
                // 给登录页也挂上同一套 CSS
                loginScene.getStylesheets().add(JavaFXMain.class.getResource("/css/style.css").toExternalForm());
                LogUtil.debug("CSS加载","JavaFXMain");      // 调试日志
            }catch(NullPointerException e){
                // CSS 资源缺失：只记错误，不中断流程
                LogUtil.error("CSS异常","JavaFXMain");      // 记录错误
            }

            // 场景挂到对话框
            stage.setScene(loginScene);                     // 挂场景
            // 固定窗口大小，禁止缩放
            stage.setResizable(false);                      // 不可缩放
            // showAndWait：阻塞在这里，直到用户关掉登录框
            stage.showAndWait();                            // 打开并等待关闭

            // 登录成功：把当前窗口内容换成大屏
            if(LoginController.login){
                // 拿到欢迎页所在的窗口
                Stage adminStage = (Stage) Login.getScene().getWindow();  // 主窗口
                // 加载大屏 fxml（800×600）
                Scene adminScene = new Scene(FXMLLoader.load(getClass().getResource("/fxml/Dashboard.fxml")),800,600);
                // 给大屏也挂上样式表
                try{
                    // 大屏场景加载 CSS
                    adminScene.getStylesheets().add(JavaFXMain.class.getResource("/css/style.css").toExternalForm());
                    LogUtil.debug("CSS加载","JavaFXMain");   // 调试日志
                }catch(NullPointerException e){
                    // CSS 缺失不影响功能
                    LogUtil.error("CSS异常","JavaFXMain");   // 记录错误
                }
                // 设置窗口标题
                adminStage.setTitle("守望 系统");            // 标题
                // 切换场景
                adminStage.setScene(adminScene);             // 换场景
                // 重新显示
                adminStage.show();                           // 显示
            }
        }
        // ── 分支二：点了"加入" ──
        if(clicked == join){
            // 条件暂时写死 true（占位），之后要改成真正的校验
            if (true){//需要再后续修改条件
                // 拿到欢迎页窗口
                Stage adminStage = (Stage) Login.getScene().getWindow();  // 主窗口
                // 大屏场景（1200×800，比登录后进入的更大）
                Scene adminScene = new Scene(FXMLLoader.load(getClass().getResource("/fxml/Dashboard.fxml")),1200,800);

                // 挂样式表
                try{
                    // 加载 CSS
                    adminScene.getStylesheets().add(JavaFXMain.class.getResource("/css/style.css").toExternalForm());
                    LogUtil.debug("CSS加载","JavaFXMain");    // 调试日志
                }catch(NullPointerException e){
                    // CSS 缺失不影响功能
                    LogUtil.error("CSS异常","JavaFXMain");    // 记录错误
                }
                // 设置标题、切换场景并显示
                adminStage.setTitle("守望 系统");             // 标题
                adminStage.setScene(adminScene);              // 换场景
                adminStage.show();                            // 显示
            }
        }
    }
}
