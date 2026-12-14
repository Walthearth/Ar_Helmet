package com.example.train_operate.service.impl;

import com.example.train_operate.dto.AiChatDTO;
import com.example.train_operate.repository.ChatHistoryRepository;
import com.example.train_operate.service.AiChatService;
import com.example.train_operate.util.Result;
import com.example.train_operate.util.UserHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import reactor.core.publisher.Flux;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;

/**
 * @author 21609
 */
@Service
public class AiChatServiceImpl implements AiChatService {

    private final ChatClient chatClient;

    private final ChatHistoryRepository  chatHistoryRepository;

    private final ChatMemory chatMemory;

    public AiChatServiceImpl(ChatClient chatClient, ChatHistoryRepository chatHistoryRepository, ChatMemory chatMemory){
        this.chatClient = chatClient;
        this.chatHistoryRepository = chatHistoryRepository;
        this.chatMemory = chatMemory;
    }

    /**
     * AI聊天
     * @param prompt
     * @param chatId
     * @return
     */
    @Override
    public Flux<String> chat(String prompt, String chatId) {

        //保存会话ID
        chatHistoryRepository.save("chat", chatId);
        Flux<String> content = chatClient.prompt()
                .user(prompt)
                .advisors(a -> a.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId))
                .stream()
                .content();
        return content;
    }

    /**
     * 获取聊天记录ID列表
     * @param type
     * @return
     */
    @Override
    public Result getChatIds(String type) {
        List<String> chatIds = chatHistoryRepository.getChatIds(type);
        if (CollectionUtils.isEmpty(chatIds)){
            return Result.fail("未查询到聊天记录");
        }
        Collections.reverse(chatIds);
        return Result.ok(chatIds);
    }

    /**
     * 获取聊天记录
     */
    @Override
    public Result getChatHistory(String type, String chatId) {
        List<Message> messages = chatMemory.get(chatId, Integer.MAX_VALUE);
        if (messages == null){
            return Result.fail("未查询到聊天记录");
        }
        List<AiChatDTO> aiChatDTOS = messages.stream().map(AiChatDTO::new).collect(Collectors.toList());
        return Result.ok(aiChatDTOS);
    }

    /**
     * 删除聊天记录
     */
    @Override
    public Result deleteChatHistory(String type, String chatId) {
        try {
            chatHistoryRepository.deleteChatHistory(type, chatId);
            chatMemory.clear(chatId);
            return Result.ok("聊天记录删除成功");
        } catch (Exception e) {
            return Result.fail("删除聊天记录失败: " + e.getMessage());
        }
    }

}
