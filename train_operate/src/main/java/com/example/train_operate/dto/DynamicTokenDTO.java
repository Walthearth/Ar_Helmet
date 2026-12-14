package com.example.train_operate.dto;

import lombok.Data;

@Data
public class DynamicTokenDTO {

    /**
     * 签名
     */
    private String signature;

    /**
     * 时间戳
     */
    private long curTime;

    /**
     * 过期时间
     */
    private int ttl;
}
