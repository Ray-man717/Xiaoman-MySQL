package com.github.rayman717.util;

import com.github.rayman717.entity.Config.ClientConfig;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.util.Properties;
import java.util.Scanner;

import static com.github.rayman717.util.InputUtil.input;

public class ClientConfigManager {
    private static final String CLIENT_CONFIG_FILE = "ClientConfig.properties";
    private static Properties prop = new Properties();


    public static void loadClientConfig() {
        Scanner sc = new Scanner(System.in);
        File file = new File(CLIENT_CONFIG_FILE);
        if(!file.exists()) {
            LogUtil.info("未找到客户端配置文件",ClientConfigManager.class.getSimpleName());

            System.out.println("输入配置");
            String IP  = input(sc,"ServerTcpIP:");
            if(IP.isEmpty()){IP = "127.0.0.1";}
            String Port = input(sc,"TcpPort:");
            if(Port.isEmpty()){Port = "9090";}

            prop.put("server.tcp.ip",IP);
            prop.put("client.tcp.port",Port);

            try(FileOutputStream fos = new FileOutputStream(file)){
                prop.store(fos,"Client Configuration");
                prop.store(fos,"This is a public project.Please don't use environment variables.");
                LogUtil.info("客户端配置文件创建",ClientConfigManager.class.getSimpleName());
            }catch(IOException e){
                LogUtil.error("客户端配置文件创建失败:"+e.getMessage(),ClientConfigManager.class.getSimpleName());
            }
        }else {
            try (FileReader fis = new FileReader(CLIENT_CONFIG_FILE)) {
                prop.load(fis);   //读取已有配置
                LogUtil.info("服务器Config读取成功", ServerConfigManager.class.getSimpleName());
            }catch (IOException e){
                LogUtil.error("服务器Config读取失败"+e.getMessage(), ServerConfigManager.class.getSimpleName());
            }
        }
    }
    public static ClientConfig getClientConfig() {
        String ip = prop.getProperty("db.ip","127.0.0.1");
        String Port = prop.getProperty("TcpPort","9090");
        return new ClientConfig(ip,Port);
    }
}
