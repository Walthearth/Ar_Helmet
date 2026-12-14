package com.example.train_operate.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.ai.chat.messages.Message;

@NoArgsConstructor
@Data
public class AiChatDTO {
    private String role;
    private String content;

    public AiChatDTO(Message message){
        switch(message.getMessageType()){
            case USER:
                role = "user";
                break;
            case ASSISTANT:
                role = "assistant";
                break;
            default:
                role = "";
                break;
        }
        this.content = message.getContent();
    }
}
