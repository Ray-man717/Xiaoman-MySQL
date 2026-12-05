package com.github.rayman717.util.log;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 简易日志工具类。
 *
 * <p>对外提供 8 个静态方法：应用日志（app.log）和服务器日志（server.log），
 * 各含 INFO / ERROR / WARN / DEBUG 四个级别。日志同时输出到控制台和文件，
 * 每行格式：[时间][级别][模块名]: 内容。
 *
 * <p>写入方式：每次调用都打开文件追加（FileWriter 的 true 参数），
 * 用 try-with-resources 自动关流；目录或文件不存在时自动创建。
 * 注意：每次都新建 SimpleDateFormat，避免多线程共享同一个实例的问题。
 */
public class LogUtil {

    /** 私有构造：工具类不允许 new，防止误用。 */
    private LogUtil(){
    }//构造方法私有化（工具类惯例，防止外部 new 出对象）

    //文件夹:Logs,文件:app.log
    /** 日志目录（相对程序运行目录）。 */
    private static final String LOG_FOLDER = "logs";   //日志目录
    /** 应用日志文件。 */
    private static final String LOG_FILE = LOG_FOLDER + "/app.log";   //应用日志
    /** 服务器日志文件。 */
    private static final String SERVER_LOG_FILE = LOG_FOLDER + "/server.log"; // 服务器的日志

    /**
     * 核心写日志方法：拼日志行 → 打印控制台 → 确保目录/文件存在 → 追加写入。
     *
     * @param message    日志正文
     * @param level      级别（INFO/ERROR/WARN/DEBUG）
     * @param logFile    写哪个文件（app.log 或 server.log）
     * @param moduleName 模块名，方便按模块过滤
     */
    private static void writeLog(String message, String level, String logFile,String moduleName) {
        //时间
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String date = sdf.format(new Date());
        //Log格式
        String logLine = "["+date+"]"+"["+level+"]"+"["+ moduleName +"]"+": "+message;

        System.out.println(logLine);//控制台输出Log

        //检查文件夹，没有就创建
        File folder = new File(LOG_FOLDER);
        if(!folder.exists()){
            // mkdirs 会连同父目录一起创建
            if(folder.mkdirs()){
                System.out.println(LOG_FOLDER+" created");
            }
        }
        //检查日志文件，没有就创建
        File file = new File(logFile);
        if(!file.exists()){
            try{
                // createNewFile 成功返回 true
                if(file.createNewFile()) System.out.println(logFile+" created");
            }catch (IOException e){
                System.err.println("创建失败" + e.getMessage());
                return;//创建失败，我写nm
            }
        }

        //追加写入（true 为追加模式，try-with-resources 自动关流）
        try (BufferedWriter fw = new BufferedWriter(new FileWriter(logFile,true))){
            // 写一行日志内容
            fw.write(logLine);
            // 换行，保证每条日志占一行
            fw.newLine();
        }catch (IOException e){
            // 写盘失败：打印堆栈（此时已无法再记日志）
            e.printStackTrace();
        }
    }

    /** INFO 日志（应用日志）。 */
    public static void info(String msg,String moduleName){writeLog(msg,"INFO",LOG_FILE,moduleName);}
    /** ERROR 日志（应用日志）。 */
    public static void error(String msg,String moduleName){
        writeLog(msg,"ERROR",LOG_FILE,moduleName);
    }
    /** WARN 日志（应用日志）。 */
    public static void warn(String msg,String moduleName){writeLog(msg,"WARN",LOG_FILE,moduleName);}
    /** DEBUG 日志（应用日志）。 */
    public static void debug(String msg,String moduleName){writeLog(msg,"DEBUG",LOG_FILE,moduleName);}
    /** 服务器日志 INFO。 */
    public static void serverInfo(String msg,String moduleName){writeLog(msg,"INFO",SERVER_LOG_FILE,moduleName);}
    /** 服务器日志 ERROR。 */
    public static void serverError(String msg,String moduleName){writeLog(msg,"ERROR",SERVER_LOG_FILE,moduleName);}
    /** 服务器日志 WARN。 */
    public static void serverWarn(String msg,String moduleName){writeLog(msg,"WARN",SERVER_LOG_FILE,moduleName);}
    /** 服务器日志 DEBUG。 */
    public static void serverDebug(String msg,String moduleName){writeLog(msg,"DEBUG",SERVER_LOG_FILE,moduleName);}
}
