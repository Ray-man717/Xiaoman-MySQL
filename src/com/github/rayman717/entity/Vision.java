package com.github.rayman717.entity;

import com.github.rayman717.enums.VisionState;

/**
 * 视觉识别结果，对应 vision_log 表一行。
 *
 * <p>state 存的是原始字符串，落库前会用 VisionState.fromString 转成枚举再取库值。
 */
public class Vision {
    public String device_id;   // 设备编号
    public String state;       // 姿态字符串：stand_ing / sitting / lying
    public double confidence;  // 置信度（0~1）
    public String source;      // 来源/通道
}
