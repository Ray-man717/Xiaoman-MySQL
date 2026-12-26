package com.github.rayman717.enums;

/**
 * 视觉识别到的姿态枚举：stand_ing（站立）/ sitting（坐着）/ lying（躺下）。
 *
 * <p>用法：设备上报的 state 是字符串，先用 fromString 转成枚举，
 * 再调 getState() 取归一化后的库值。（注意方法名是 getState，不是其他枚举的 getDbValue。）
 */
public enum VisionState {
    STAND_ING("stand_ing"),   // 站立
    SITTING("sitting"),       // 坐着
    LYING("lying");           // 躺下

    /** 每个枚举值对应的数据库字符串。 */
    private final String dbValue;
    /** 构造：绑定库值。 */
    VisionState(String dbValue) {
        this.dbValue = dbValue;
    }
    /** 取用于入库的字符串。 */
    public String getState() {return dbValue;}
    /** 按字符串解析枚举，空值或不认识的一律默认 STAND_ING。 */
    public static VisionState fromString(String text) {
        // 空指针兜底：直接按常态处理
        if (text == null) return STAND_ING;

        // 遍历所有枚举值，逐个比较库值
        for (VisionState state : VisionState.values()) {
            // 忽略大小写比较，命中就返回
            if (state.dbValue.equalsIgnoreCase(text)) {
                return state;
            }
        }
        // 没命中任何值：默认
        return STAND_ING;
    }
}
