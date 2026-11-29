package com.github.rayman717.enums;

/** 设备在线状态。 */
public enum DeviceStatus {
    ONLINE("online"),     //在线
    OFFLINE("offline");   //离线

    private final String dbValue;   //存库用的字符串值
    //构造：绑定库值
    DeviceStatus(String dbValue) { this.dbValue = dbValue; }
    public String getDbValue() { return dbValue; }   //取库里的值
}
