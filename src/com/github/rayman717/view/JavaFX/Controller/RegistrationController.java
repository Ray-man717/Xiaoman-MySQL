package com.github.rayman717.view.JavaFX.Controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * 注册页控制器，对应 registration.fxml。
 *
 * <p>当前只实现了"两次密码是否一致"的校验并把密码存进 pass；
 * 注册提交、验证码获取都还是空壳（代码里的 //+东西 和空 if 块）。
 *
 * <p>注意：warn 标签只用于密码不一致的提示；用户名/验证码为空、
 * 验证码是否正确都没有校验，注册数据目前也没有写数据库。
 */
public class RegistrationController {
    /** 用户名输入框。 */
    @FXML private TextField userName;                 // 用户名
    /** 确认按钮。 */
    @FXML private Button certain;                     // 确认
    /** 提示标签（红字显示错误）。 */
    @FXML private Label warn;                         // 提示
    /** 密码输入框。 */
    @FXML private PasswordField password;             // 密码
    /** 重复密码输入框。 */
    @FXML private PasswordField password_aging;       // 重复密码
    /** 获取验证码按钮。 */
    @FXML private Button getVerify;                   // 获取验证码
    /** 设备编号输入框。 */
    @FXML private TextField deviceID;                 // 设备号
    /** 验证码输入框。 */
    @FXML private PasswordField Verify;               // 验证码

    /** 保存密码（仅当两次输入一致时赋值）。 */
    private String pass;

    /** 按钮统一处理入口：通过事件源区分"确认"和"获取验证码"。 */
    @FXML
    void handleCertain(ActionEvent event) {
        // 拿到被点击的按钮
        Button b = (Button) event.getSource();        // 事件源
        if(b == certain){
            // 把用户名原样写回输入框（实际没有变化）
            userName.setText(userName.getText());
            // 两次密码一致才保存
            if(password.getText().equals(password_aging.getText())){
                // 保存密码，供后续注册逻辑使用
                pass = password.getText();            // 记住密码
            }else {
                // 不一致：红字提示
                warn.setText("密码输入不一致");
                warn.setStyle("-fx-text-fill: red;");
            }
            //+东西
            // 待补充：注册提交逻辑（目前什么都没做）

        }
        if(b == getVerify){
            // 获取验证码：暂未实现（空块）
        }
    }
}
