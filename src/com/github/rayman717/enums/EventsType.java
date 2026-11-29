package com.github.rayman717.enums;

/** 事件类型枚举：每一项都带库值和级别。 */
public enum EventsType {
    ALARM_NO_ACTIVITY("alarm_no_activity", 3),   //长时间无活动报警
    ALARM_BUTTON("alarm_button", 3),             //按钮报警
    ALARM_STRANGER("alarm_stranger", 3),         //陌生人报警
    ASK("ask", 1),                               //语音询问
    MEDICATION("medication", 2),                 //用药提醒
    REMOTE_OP("remote_op", 1);                   //远程操作

    private final String dbValue;   //存库用的字符串值
    private final int level; // 1提示 2重要 3紧急

    //构造：绑定库值和级别
    EventsType(String dbValue, int level) {
        this.dbValue = dbValue;
        this.level = level;
    }
    public String getDbValue() { return dbValue; }   //取库里的值
    public int getLevel() { return level; }          //取级别
}
