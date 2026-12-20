package com.github.rayman717.entity;

import com.github.rayman717.enums.EventsType;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 一条事件记录（对应 events 表一行）。
 *
 * <p>字段与表列对应：device_id（设备号）、type（事件类型，取 EventsType 枚举）、
 * level（级别）、detail（详情）、handled（是否已处理）、time（发生时间）。
 * 其中 time 是字符串形式，入库时直接写入，不需要转换。
 */
public class Events {
    /** 事件发生时间（字符串形式，格式 yyyy-MM-dd HH:mm:ss），time 字段的默认值 */
    String now = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    public String device_id;         //设备编号
    public EventsType type;         //事件类型
    public int Level;               //级别：1 提示 2 重要 3 紧急
    public String detail;           //事件详情
    public int handled;             //是否已处理：0 未处理 1 已处理
    public String time = now;             //发生时间
}
