package com.github.rayman717.view.JavaFX.Controller;

import com.github.rayman717.entity.Config.ClientConfig;
import com.github.rayman717.util.Config.ClientConfigManager;
import com.github.rayman717.util.log.LogUtil;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.io.*;
import java.net.Socket;
import java.net.UnknownHostException;

public class AdminController {
    @FXML private ComboBox <String> controlBox;
    @FXML private Button sendButton;
    @FXML private Label wifiState;
    @FXML private Label user;
    @FXML private TextArea sendText;
    @FXML private ListView<String> eventList;
    @FXML private VBox deviceState;
    @FXML private ListView<Label> logText;
    ClientConfig clientConfig;

    @FXML
    private void initialize() {
        this.clientConfig = ClientConfigManager.getClientConfig();
        LogUtil.info("Client启动","AdminController");
        LogUtil.debug("serverIP:"+clientConfig.serverIp+"port:"+clientConfig.tcpPort,"AdminController");
        startTcpClient();
    }
    private void startTcpClient(){
        new Thread(()->{
            try{
                Socket clientSocket = new Socket(clientConfig.serverIp,Integer.parseInt(clientConfig.tcpPort));
                LogUtil.info("客户端连接服务器","AdminController");
                BufferedReader input = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                BufferedWriter output = new BufferedWriter(new OutputStreamWriter(clientSocket.getOutputStream()));
                String line;
                while((line = input.readLine()) != null){
                    if(line.contains("alarm")){
                        javafx.application.Platform.runLater(()->{
                            if(logText != null){

                            }
                        });
                    }
                }

            }catch (Exception e){
                LogUtil.error("服务器断开"+e.getMessage(),"Admin_startTcpClient");
            }

        }).start();
    }
}
