package com.github.rayman717.util;

import java.util.Scanner;

/**
 * 控制台输入工具类。
 *
 * <p>把"打印提示 + 读一行"这两步合成一个方法，配置文件生成流程里反复用到。
 * 抽出来的好处：交互提示的格式统一，改提示语只需改一处。
 */
public class InputUtil {

    /**
     * 打印提示语并读入一行输入。
     *
     * @param sc     控制台输入扫描器（由调用方创建，多个提示可共用一个）
     * @param prompt 提示语，直接打印不换行
     * @return 用户输入的一行文本；直接回车时返回空串（调用方自行判断是否用默认值）
     */
    public static String input(Scanner sc, String prompt) {
        // 打印提示，不换行，光标停在冒号后等待输入
        System.out.print(prompt);
        // 读取一行（不含换行符）
        return sc.nextLine();
    }
}
