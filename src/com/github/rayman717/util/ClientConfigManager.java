package com.github.rayman717.util;

import java.io.File;
import java.util.Properties;
import java.util.Scanner;

public class ClientConfigManager {
    private static final String CLIENT_CONFIG_FILE = "ClientConfig.properties";
    private static Properties prop = new Properties();



    public static void loadClientConfig() {
        Scanner sc = new Scanner(System.in);
        File file = new File(CLIENT_CONFIG_FILE);
        if(!file.exists()) {
            LogUtil.info("未找到客户端配置文件",ClientConfigManager.class.getSimpleName());

            System.out.println("输入配置");
            InputUtil.input(sc,"");
        }
    }
}
