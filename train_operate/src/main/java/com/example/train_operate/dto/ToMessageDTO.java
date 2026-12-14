package com.example.train_operate.dto;

import lombok.Data;

/**
 * @author 21609
 * 用于封装浏览器发送给服务端的消息数据
 */

@Data
public class ToMessageDTO {
    private String fromName;
    private String toName;
    private String message;
}
