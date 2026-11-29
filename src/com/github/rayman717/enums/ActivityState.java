package com.github.rayman717.enums;

/** 活动状态枚举：normal 常态 / asking 疑常询问 / alarm 报警。 */
public enum ActivityState {
    NORMAL("normal"),   // 常态
    ASKING("asking"),   // 疑常，语音询问中
    ALARM("alarm");     // 报警

    private final String dbValue;   //存库用的字符串值
    //构造：绑定库值
    ActivityState(String dbValue) { this.dbValue = dbValue; }
    public String getDbValue() { return dbValue; }   //取库里的值

    /** 按字符串解析枚举，空值或不认识的一律当 NORMAL。 */
    public static ActivityState fromString(String text) {
        if (text == null) return NORMAL; // 防崩溃兜底

        for (ActivityState state : ActivityState.values()) {
            if (state.dbValue.equalsIgnoreCase(text)) {
                return state;
            }
        }
        return NORMAL; // 找不到就默认正常
    }
}
