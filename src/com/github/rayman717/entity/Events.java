package com.github.rayman717.entity;

import com.github.rayman717.enums.EventsType;

import java.time.LocalDateTime;

/** 一条事件记录（对应 events 表一行）。 */
public class Events {
    public String deviceID;         //设备编号
    public EventsType type;         //事件类型
    public int Level;               //级别：1 提示 2 重要 3 紧急
    public String detail;           //事件详情
    public int handled;             //是否已处理：0 未处理 1 已处理
    public LocalDateTime time;      //发生时间
}
