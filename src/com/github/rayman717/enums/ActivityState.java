package com.github.rayman717.enums;

/**
 * 活动状态枚举。
 *
 * <p>三个状态对应数据库里存的三个字符串：normal（常态）、asking（疑常询问中）、alarm（报警）。
 * 用枚举代替直接写字符串，可以避免拼写错误，也方便集中维护"枚举名 ↔ 库值"的映射。
 */
public enum ActivityState {
    NORMAL("normal"),   // 常态
    ASKING("asking"),   // 疑常，语音询问中
    ALARM("alarm");     // 报警

    /** 每个枚举值对应的数据库字符串。 */
    private final String dbValue;   //存库用的字符串值
    /** 构造：绑定库值（枚举构造方法自动私有，外部不能 new）。 */
    ActivityState(String dbValue) { this.dbValue = dbValue; }
    /** 取该状态存库时使用的字符串。 */
    public String getDbValue() { return dbValue; }   //取库里的值

    /**
     * 把字符串解析成枚举（不区分大小写）。
     * 空值或认不出的值一律回退到 NORMAL，保证调用方永远拿到合法状态、不抛异常。
     *
     * @param text 数据库或设备传来的状态字符串
     * @return 对应的枚举值
     */
    public static ActivityState fromString(String text) {
        // 空指针兜底：直接按常态处理
        if (text == null) return NORMAL; // 防崩溃兜底

        // 遍历所有枚举值，逐个比较库值
        for (ActivityState state : ActivityState.values()) {
            // 忽略大小写比较，命中就返回
            if (state.dbValue.equalsIgnoreCase(text)) {
                return state;
            }
        }
        // 没命中任何值：默认正常
        return NORMAL; // 找不到就默认正常
    }
}
