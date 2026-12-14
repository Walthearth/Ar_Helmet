package com.example.train_operate.dto;

import lombok.Data;

/**
 * @author 21609
 * 用于封装服务端给浏览器发送的消息数据
 */

@Data
public class MessageDTO {

    private boolean isSystem;
    private String toName;
    private Object message;
}
