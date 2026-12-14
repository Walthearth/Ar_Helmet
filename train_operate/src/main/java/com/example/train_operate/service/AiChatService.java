package com.example.train_operate.service;

import com.example.train_operate.util.Result;
import reactor.core.publisher.Flux;

/**
 * @author 21609
 */
public interface AiChatService {
    Flux<String> chat(String prompt, String chatId);

    Result getChatIds(String type);

    Result getChatHistory(String type, String chatId);

    Result deleteChatHistory(String type, String chatId);
}
