package com.github.rayman717.view.JavaFX.Controller;

import com.github.rayman717.util.log.LogUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * 登录对话框的控制器。
 *
 * <p>对应 login.fxml：读取用户名/密码，校验通过后关闭对话框，
 * 并把静态标记 LoginController.login 置为 true；
 * WelcomeController 用这个标记决定是否切换到主界面。
 *
 * <p>输入为空时会红字提示；账号或密码错误时目前没有任何提示（代码待补充）。
 * 注意：账号密码目前是写死在代码里的（admin / admin123），
 * 与数据库 user 表还没有关联。
 */
public class LoginController {
    /** 用户名输入框（fxml 里 fx:id="userName"）。 */
    @FXML private TextField userName;        // 用户名输入框
    /** 密码输入框（输入内容显示为圆点，fxml 里 fx:id="password"）。 */
    @FXML private PasswordField password;    // 密码输入框
    /** 确认按钮（fxml 里 fx:id="Certain"）。 */
    @FXML private Button Certain;            // 确认按钮
    /** 错误提示标签（fxml 里 fx:id="warn"），校验失败时显示红字。 */
    @FXML private Label warn;                // 错误提示标签
    /** 本次输入的用户名（点击确认时保存，目前没有别处使用）。 */
    String user;                             // 输入的用户名
    /** 本次输入的密码（同上）。 */
    String pass;                             // 输入的密码
    /** 登录是否成功：静态变量，供欢迎页判断是否切到大屏。 */
    public static boolean login = false;     // 登录成功标记

    /**
     * 点击"确认"按钮时触发。
     *
     * @param event 点击事件（事件源就是被点击的按钮）
     */
    @FXML
    void handleCertain(ActionEvent event) {
        // 事件源就是被点击的那个按钮
        Button certain = (Button) event.getSource();   // 事件源即按钮
        // 从输入框取出当前文本
        user = userName.getText();                     // 读用户名
        pass = password.getText();                     // 读密码
        // 空值校验：用户名或密码为空就红字提示并终止
        if(user.isEmpty() || pass.isEmpty()) {
            // 在提示标签上写红字
            warn.setText("用户名和密码不能为空");        // 设置提示文字
            warn.setStyle("-fx-text-fill: red;");      // 红字
            // 直接返回，不再继续比对
            return;                                    // 终止处理
        }
        // 账号密码比对（当前写死：admin / admin123）
        if(user.equals("admin")&&pass.equals("admin123")) {
            // 记录成功日志
            LogUtil.debug("登录成功","LoginController.handleCertain");
            // 标记登录成功，欢迎页据此切换场景
            login = true;                              // 置成功标记
            // 通过按钮所在的场景拿到当前窗口，然后关闭对话框
            Stage stage = (Stage) certain.getScene().getWindow();  // 当前窗口
            stage.close();                             // 关闭对话框
        }
    }
}
