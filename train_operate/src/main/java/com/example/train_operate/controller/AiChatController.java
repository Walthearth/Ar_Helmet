package com.example.train_operate.controller;

import com.example.train_operate.service.AiChatService;
import com.example.train_operate.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;


@RestController
//@CrossOrigin
@Tag(name = "AI聊天接口")
@RequestMapping("/ai")
public class AiChatController {

    @Resource
    private AiChatService aiChatService;

    /**
     * AI聊天
     * @param prompt
     * @param chatId
     * @return
     */
    @Operation(summary = "AI聊天")
    @PostMapping("/chat")
    public Flux<String> chat(@RequestParam(value = "prompt") String prompt, @RequestParam(value = "chatId") String chatId){
        return aiChatService.chat(prompt, chatId);
    }


    /**
     * 获取聊天记录ID列表
     * @param type
     * @return
     */
    @Operation(summary = "获取聊天记录ID列表")
    @GetMapping("/getChatIds")
    public Result getChatIds(@RequestParam(value = "type") String type){
        return aiChatService.getChatIds(type);
    }

    /**
     * 获取聊天记录
     * @param type
     * @param chatId
     * @return
     */
    @Operation(summary = "获取聊天记录")
    @GetMapping("/getChatHistory")
    public Result getChatHistory(@RequestParam(value = "type") String type, @RequestParam(value = "chatId") String chatId){
        return aiChatService.getChatHistory(type, chatId);
    }

    /**
     * 删除聊天记录
     * @param type
     * @param chatId
     * @return
     */
    @Operation(summary = "删除聊天记录")
    @DeleteMapping("/deleteChatHistory")
    public Result deleteChatHistory(@RequestParam(value = "type") String type, @RequestParam(value = "chatId") String chatId){
        return aiChatService.deleteChatHistory(type, chatId);
    }

















}
