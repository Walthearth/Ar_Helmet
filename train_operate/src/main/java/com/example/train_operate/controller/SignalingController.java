package com.example.train_operate.controller;

import com.example.train_operate.util.Result;
import com.example.train_operate.ws.manager.RoomManager;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
//@CrossOrigin
@Tag(name = "信令服务接口")
@RequestMapping("/signaling")
public class SignalingController {

    @Resource
    private RoomManager roomManager;

    @Operation(summary = "获取房间信息")
    @GetMapping("/room/{roomId}")
    public Result getRoomInfo(@PathVariable("roomId") String roomId){
        Map<String, Object> roomInfo = new HashMap<>();
        roomInfo.put("roomId", roomId);
        roomInfo.put("exists", roomManager.roomExists(roomId));
        roomInfo.put("size", roomManager.getRoomSize(roomId));
        roomInfo.put("users", roomManager.getRoomUsers(roomId));
        return Result.ok(roomId);
    }


    @Operation(summary = "获取房间用户列表")
    @GetMapping("/room/{roomId}/users")
    public Result getRoomUsers(@PathVariable("roomId") String roomId){
        return Result.ok(roomManager.getRoomUsers(roomId));
    }

    @Operation(summary = "获取ICE服务器配置")
    @GetMapping("/ice-servers")
    public Result getIceServers(){
        Map<String, Object> config = new HashMap<>();
        List<Map<String, Object>> iceServers = List.of(
                Map.of("urls", "stun:stun.l.google.com:19302"),
                Map.of("urls", "stun:stun1.l.google.com:19302"),
                Map.of("urls", "stun:stun2.l.google.com:19302")
        );
        config.put("iceServers", iceServers);
        return Result.ok(config);
    }

    @Operation(summary = "清理过期会话")
    @PostMapping("cleanup")
    public Result cleanupSession(){
        roomManager.cleanupExpiredSessions();
        return Result.ok();
    }

}
