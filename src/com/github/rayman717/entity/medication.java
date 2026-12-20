package com.github.rayman717.entity;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class medication {
    String now = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    public String device_id;
    public String plan_time = now;
    public int taken;
}
