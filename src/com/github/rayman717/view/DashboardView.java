package com.github.rayman717.view;

import com.github.rayman717.entity.Config.ClientConfig;
import com.github.rayman717.util.Config.ClientConfigManager;
import com.github.rayman717.util.log.LogUtil;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Socket;


/** 监护大屏：显示标题，并作为 TCP 客户端接收报警弹窗。 */
public class DashboardView {
    /** 连接本机 9090，收到 alarm 就弹出警告框。 */
    public void createClient(){
        ClientConfig clientConfig = ClientConfigManager.getClientConfig();
        new Thread(()->{
            try{
                Socket socket = new Socket(clientConfig.serverIp,Integer.parseInt(clientConfig.tcpPort));
                LogUtil.serverInfo("已连接TCP客户端:9090","DashboardView_createClient");
                BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                String line;
                while((line =bufferedReader.readLine())!=null){
                    String finalLine = line;
                    if(line.contains("alarm")){
                        warningDialog("警报","检测出现异常：",line);
//                        Platform.runLater(()->{
//                            Alert alert = new Alert(Alert.AlertType.WARNING);
//                            alert.setTitle("警报：");
//                            alert.setHeaderText("检测到异常");
//
//                            Label content = new Label(finalLine);
//                            content.setStyle("-fx-font-size: 18px; -fx-text-fill: red; -fx-font-weight: bold;");
//                            alert.getDialogPane().setContent(content);
//
//                            alert.show();
//                        });
                    }
                }
            }catch(Exception e){
                LogUtil.serverError("TCP客户端连接错误:"+e.getMessage(),"DashboardView");
                e.printStackTrace();
            }
        }).start();
    }
    /** 构建大屏场景。 */
    public static Scene getScene() {
        GridPane root = new GridPane();
        root.setStyle("-fx-background-color: #1a1a2e;");

        Label title = new Label("守望-监护大屏");
        title.setStyle("-fx-text-fill: #00FFFF; -fx-font-size: 32px; -fx-font-weight: bold;");
        root.add(title, 0, 0);
        Scene scene = new Scene(root,900,600);
        try {
            scene.getStylesheets().add(DashboardView.class.getResource("/CSS/style.css").toExternalForm());
        } catch (Exception e) {
            System.out.println("CSS 没找到，检查一下路径！");
        }
        return scene;
    }
    /** 弹出红色警告框（必须在 JavaFX 线程里执行）。 */
    private void warningDialog(String title,String title1, String message){
        Platform.runLater(()->{
            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(title);

            VBox root = new VBox(20);
            root.setAlignment(Pos.CENTER);
            root.setStyle("-fx-background-color: #4a0000;");

            Button cancel =  new Button("关闭");
            cancel.setStyle("-fx-background-color: #FF0000; -fx-text-fill: white; -fx-font-size: 18px; -fx-padding: 10 30 10 30; -fx-cursor: hand;");
            cancel.setOnAction(e -> {stage.close();});

            Label att = new Label(title1);
            att.setStyle("-fx-text-fill: #FF3333; -fx-font-size: 36px; -fx-font-weight: bold; -fx-effect: dropshadow(gaussian, #FF0000, 15, 0.2, 0, 0);");

            Label msg =new Label(message);
            msg.setStyle("-fx-text-fill: white; -fx-font-size: 20px;");

            root.getChildren().addAll(att,msg,cancel);
            Scene scene = new Scene(root,350,200);
            stage.setScene(scene);
            stage.show();
        });
    }
}
