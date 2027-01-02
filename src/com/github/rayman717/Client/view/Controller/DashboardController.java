package com.github.rayman717.Client.view.Controller;

import com.github.rayman717.entity.Config.ClientConfig;
import com.github.rayman717.util.Config.ClientConfigManager;
import com.github.rayman717.util.log.LogUtil;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.io.*;
import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 监护大屏控制器。
 *
 * <p>对应 dashboard.fxml：FXML 加载完成后会自动调用 initialize()，
 * 里面读取客户端配置并启动后台线程连接服务端 TCP；
 * 之后把收到的消息/日志按级别着色显示到 logList。
 * 目前 TCP 接收循环还没写业务，只建立了连接和输入输出流。
 */
public class DashboardController {
    /** 顶部控制下拉框（选择要下发的指令）。 */
    @FXML private ComboBox <String> controlBox;
    /** 发送按钮。 */
    @FXML private Button sendButton;
    /** 网络状态标签。 */
    @FXML private Label wifiState;                   // 网络状态
    /** 当前用户标签。 */
    @FXML private Label user;
    /** 发送内容输入框。 */
    @FXML private TextArea sendText;
    /** 事件列表。 */
    @FXML private ListView<String> eventList;
    /** 设备状态区域。 */
    @FXML private VBox deviceState;                  // 设备状态区
    /** 日志列表（元素是带颜色的 Label）。 */
    @FXML private ListView<Label> logList;
    /** 客户端配置（服务端 IP 和 TCP 端口），initialize 时加载。 */
    ClientConfig clientConfig;                       // 客户端配置
    /** 日志时间格式：yyyy-MM-dd HH:mm:ss。 */
    private static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * FXML 加载完成后自动调用：读配置并启动 TCP 客户端线程。
     * 方法名 initialize、无参数、private，是 FXML 的固定约定。
     */
    @FXML
    private void initialize() {
        // 从配置文件取服务端地址和端口
        this.clientConfig = ClientConfigManager.getClientConfig();   // 读客户端配置
        // 记录客户端启动（模块名写的是 AdminController，历史遗留名字）
        LogUtil.info("Client启动","AdminController");                // 启动日志
        // 调试日志：打印将要连接的地址和端口
        LogUtil.debug("serverIP:"+clientConfig.serverIp+"port:"+clientConfig.tcpPort,"AdminController");  // 调试信息
        // 启动后台接收线程
        startTcpClient();                                            // 启动接收线程
    }
    /** 后台线程连接服务端 TCP：建 Socket、包装输入输出流。 */
    private void startTcpClient(){
        // 新建线程：Socket 连接和读取都会阻塞，不能放在 JavaFX 线程
        new Thread(()->{
            try{
                // 连接服务端（地址/端口来自配置）
                Socket clientSocket = new Socket(clientConfig.serverIp,Integer.parseInt(clientConfig.tcpPort));  // 建立连接
                // 记录连接成功
                LogUtil.info("客户端连接服务器","Admin_startTcpClient");  // 连接日志
                // 连接成功：在日志列表加一条普通信息
                addLogText("服务器已连接","info");                       // 写一条日志
                // 按行读取的输入流
                BufferedReader input = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));   // 输入流
                // 发送指令用的输出流
                BufferedWriter output = new BufferedWriter(new OutputStreamWriter(clientSocket.getOutputStream())); // 输出流
                // 读取循环用的变量（循环体目前为空，后续在这里处理服务端消息）
                String line;                                              // 后续读取循环用



            }catch (Exception e){
                // 连接失败或中途断开
                LogUtil.error("服务器断开"+e.getMessage(),"Admin_startTcpClient");  // 记错误日志
            }

        }).start();                                                       // 启动线程
    }
    /** 往日志列表追加一条带时间戳的日志，并按级别着色。 */
    private void addLogText(String message,String state){
        // 取当前时间并格式化
        String time = LocalDateTime.now().format(LOG_TIME);               // 当前时间
        // 拼成 [时间][级别]内容 的格式
        Label logText = new Label("["+time+"]"+"["+state+"]"+message);    // 拼日志行
        // 按级别设置颜色：error 红、warning 黄、info 白
        if(state.equals("error")){
            // error：红字
            logText.setStyle("-fx-text-fill: red;");                      // 红色
        }else if(state.equals("warning")){
            // warning：黄字
            logText.setStyle("-fx-text-fill: yellow;");                   // 黄色
        }else if(state.equals("info")){
            // info：白字
            logText.setStyle("-fx-text-fill: white;");                    // 白色
        }
        // 添加到界面日志列表
        logList.getItems().add(logText);                                  // 加入列表
    }
}
