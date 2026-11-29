package com.github.rayman717.entity;


/** K10 上报的一条活动日志（对应 activity_log 表一行）。 */
public class ActivityLog {
    public String device_id;   //设备编号
    public int person;         //在场人数
    public int active;         //活动量
    public int idle_minutes;   //静止（闲置）分钟数
    public double temp;        //温度
    public double humi;        //湿度
    public int lux;            //光照强度
    public String state;       //状态：normal / asking / alarm
}
