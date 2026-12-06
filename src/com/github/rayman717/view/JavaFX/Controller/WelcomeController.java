package com.github.rayman717.view.JavaFX.Controller;

import com.github.rayman717.util.log.LogUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;

public class WelcomeController {
    @FXML private Label PleaseLogin;
    @FXML private Label accounts;
    @FXML private Button registration;
    @FXML private Button Login;
    @FXML private Button join;

    @FXML
    private void handleClick(ActionEvent event)throws Exception {
        Button clicked = (Button) event.getSource();
        LogUtil.debug("点击"+clicked,"WelcomeController");
        if(clicked == Login){

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("登录");
            Parent root = FXMLLoader.load(getClass().getResource("/style/Login.fxml"));
            stage.setScene(new Scene(root));
            stage.showAndWait();

            if(LoginController.login){
                Stage adminStage = (Stage) Login.getScene().getWindow();
                adminStage.setTitle("admin");
                adminStage.setScene(new Scene(FXMLLoader.load(getClass().getResource("/style/Dashboard.fxml"))));

                adminStage.show();
            }
        }
    }
}
