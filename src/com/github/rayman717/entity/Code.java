package com.github.rayman717.entity;


import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;

/**
 * 设备配对验证码实体，对应 device_code 表一行。
 *
 * <p>字段：device_id（设备号）、code（验证码）、used（是否已使用）、
 * expires_at（过期时间，默认生成后 5 分钟）。
 */
public class Code {
    public String device_id;   // 设备编号
    public String code;        // 验证码内容
    /** 过期时间默认值：当前时间 + 5 分钟，格式 yyyy-MM-dd HH:mm:ss。 */
    String now = LocalDateTime.now().plusMinutes(5).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    public String expires_at = now;   // 过期时间（字符串）
    public int used;                  // 是否已使用：0 未使用 1 已使用
}
