package com.example.train_operate.repository;

import java.util.List;

public interface ChatHistoryRepository {

    /**
     * 保存聊天记录
     * @param type
     * @param chatId
     */
    void save(String type, String chatId);

    /**
     * 获取聊天记录ID列表
     * @param type
     * @return
     */
    List<String> getChatIds(String type);

    /**
     * 删除聊天记录
     * @param type
     * @param chatId
     */
    void deleteChatHistory(String type, String chatId);
}
