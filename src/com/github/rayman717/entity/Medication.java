package com.github.rayman717.entity;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 用药计划记录，对应 medication 表一行。
 */
public class Medication {
    /** 默认计划时间：当前时间，格式 yyyy-MM-dd HH:mm:ss。 */
    String now = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    public String device_id;        // 设备编号
    public String plan_time = now;  // 计划用药时间（字符串）
    public int taken;               // 是否已服用：0 未服用 1 已服用
}
