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

public class LoginController {
    @FXML private TextField userName;
    @FXML private PasswordField password;
    @FXML private Button Certain;
    @FXML private Label warn;
    String user;
    String pass;
    public static boolean login = false;
    @FXML
    void handleCertain(ActionEvent event) {
        Button certain = (Button) event.getSource();
        user = userName.getText();
        pass = password.getText();
        if(user.isEmpty() || pass.isEmpty()) {
            warn.setText("用户名和密码不能为空");
            warn.setStyle("-fx-text-fill: red;");
            return;
        }
        if(user.equals("admin")&&pass.equals("admin123")) {
            LogUtil.debug("登录成功","LoginController.handleCertain");
            login = true;
            Stage stage = (Stage) certain.getScene().getWindow();
            stage.close();
        }
    }
}
