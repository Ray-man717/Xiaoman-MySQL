package com.github.rayman717.view.JavaFX;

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


/**
 * 旧版监护大屏界面（纯代码构建）。当前没有页面引用它——新大屏是 dashboard.fxml + DashboardController。
 *
 * <p>两部分职责：
 * 1. {@link #getScene()}：构建大屏场景（标题 + 背景），登录后替换窗口内容；
 * 2. {@link #createClient()}：开一个后台线程连 TCP 服务，收到包含 alarm 的消息就弹警告框。
 *
 * <p>注意线程模型：TCP 读取在后台线程，弹窗必须切回 JavaFX 应用线程，
 * 所以 {@link #warningDialog} 里用 Platform.runLater 包了一层。
 */
public class DashboardView {

    /**
     * 连接 TCP 服务端并循环接收报警消息。
     *
     * <p>为什么用新线程：Socket 的 readLine() 是阻塞的，放在界面线程会卡死 UI。
     */
    public void createClient(){
        // 读取客户端配置（服务端 IP 和 TCP 端口）
        ClientConfig clientConfig = ClientConfigManager.getClientConfig();
        // 后台线程：连服务端、读消息，不阻塞界面
        new Thread(()->{
            try{
                // 建立到 TCP 服务的连接（地址/端口来自配置）
                Socket socket = new Socket(clientConfig.serverIp,Integer.parseInt(clientConfig.tcpPort));
                LogUtil.serverInfo("已连接TCP客户端:9090","DashboardView_createClient");
                // 把字节流包装成按行读取的字符流
                BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                // 一行一条消息
                String line;
                // readLine 返回 null 表示服务端关闭了连接
                while((line =bufferedReader.readLine())!=null){
                    // 暂存到 final 变量，供注释里的 lambda 使用
                    String finalLine = line;
                    // 收到含 alarm 的消息就弹警告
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
                // 连接失败或读取中断：记录日志即可
                LogUtil.serverError("TCP客户端连接错误:"+e.getMessage(),"DashboardView");
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * 构建大屏场景。
     *
     * @return 可直接交给 Stage.setScene 的场景对象
     */
    public static Scene getScene() {
        // 网格布局作为根节点
        GridPane root = new GridPane();
        // 深蓝背景
        root.setStyle("-fx-background-color: #1a1a2e;");

        // 大屏标题
        Label title = new Label("守望-监护大屏");
        // 青色、32px、加粗
        title.setStyle("-fx-text-fill: #00FFFF; -fx-font-size: 32px; -fx-font-weight: bold;");
        // 标题放在第 0 列第 0 行
        root.add(title, 0, 0);
        // 场景大小 900×600
        Scene scene = new Scene(root,900,600);
        //加载样式表，找不到就忽略
        try {
            // 从 classpath 加载外部 CSS
            scene.getStylesheets().add(DashboardView.class.getResource("/css/style.css").toExternalForm());
        } catch (Exception e) {
            // 缺样式表不影响功能
            System.out.println("CSS 没找到，检查一下路径！");
        }
        // 返回构建好的场景
        return scene;
    }

    /**
     * 弹出红色警告框（必须在 JavaFX 线程里执行）。
     *
     * @param title   窗口标题
     * @param title1  警示大字内容
     * @param message 报警详情
     */
    private void warningDialog(String title,String title1, String message){
        // 切到 JavaFX 应用线程再创建窗口（后台线程直接操作 UI 会抛异常）
        Platform.runLater(()->{
            // 新建弹出窗口
            Stage stage = new Stage();
            // APPLICATION_MODAL：弹窗打开期间阻塞主窗口，必须处理
            stage.initModality(Modality.APPLICATION_MODAL);
            // 窗口标题
            stage.setTitle(title);

            // 垂直布局，控件间距 20
            VBox root = new VBox(20);
            // 内容居中
            root.setAlignment(Pos.CENTER);
            // 深红背景
            root.setStyle("-fx-background-color: #4a0000;");

            // 关闭按钮
            Button cancel =  new Button("关闭");

            // 红色按钮样式 + 鼠标小手
            cancel.setStyle("-fx-background-color: #FF0000; -fx-text-fill: white; -fx-font-size: 18px; -fx-padding: 10 30 10 30; -fx-cursor: hand;");
            // 点一下关闭弹窗
            cancel.setOnAction(e -> {stage.close();});

            // 警示大字
            Label att = new Label(title1);
            // 红色大字 + 发光阴影
            att.setStyle("-fx-text-fill: #FF3333; -fx-font-size: 36px; -fx-font-weight: bold; -fx-effect: dropshadow(gaussian, #FF0000, 15, 0.2, 0, 0);");

            // 报警详情文字
            Label msg =new Label(message);
            // 白色 20px
            msg.setStyle("-fx-text-fill: white; -fx-font-size: 20px;");

            // 把三个控件按顺序放进布局
            root.getChildren().addAll(att,msg,cancel);
            // 弹窗尺寸 350×200
            Scene scene = new Scene(root,350,200);
            // 场景挂到弹窗
            stage.setScene(scene);
            // 显示弹窗
            stage.show();
        });
    }
}
