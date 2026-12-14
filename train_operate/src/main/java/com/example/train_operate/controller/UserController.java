package com.example.train_operate.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.train_operate.dto.LoginDTO;
import com.example.train_operate.entity.User;
import com.example.train_operate.service.UserService;
import com.example.train_operate.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;


@RestController
//@CrossOrigin
@Tag(name = "用户管理")
@RequestMapping({"/user"})
public class UserController {
    @Resource
    private UserService userService;

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public Result login(@RequestBody LoginDTO loginDTO) {
        return userService.login(loginDTO);
    }

    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public Result register(@RequestBody User user){
        return userService.register(user);
    }

    /**
     * 获取用户信息列表
     * @return
     */
    @Operation(summary = "获取用户信息列表")
    @GetMapping("/getUserList")
    public Result getUserList(){
        return userService.getUserList();
    }

    /**
     * 退出登录
     * @return
     */
    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Result logout(){
        return userService.logout();
    }

    /**
     * 获取所有在线用户
     * @return
     */
    @Operation(summary = "获取所有在线用户")
    @GetMapping("/online")
    public Result getOnlineUser(@RequestParam(required = false, name = "excludeUserId") String excludeUserId){
        return userService.getAllOnlineUsers(excludeUserId);
    }

    /**
     * 获取Android设备列表
     * @return
     */
    @Operation(summary = "获取Android设备列表")
    @GetMapping("/android-devices")
    public Result getAndroidDevices(@RequestParam(required = false, name = "excludeUserId") String excludeUserId){
        return userService.getAndroidDevices(excludeUserId);
    }

    /**
     * 获取在线用户统计
     * @return
     */
    @Operation(summary = "获取在线用户统计")
    @GetMapping("/stats")
    public Result getStats(){
        return userService.getStats();
    }

    /**
     * 删除用户
     * @param userId
     * @return
     */
    @Operation(summary = "删除用户")
    @DeleteMapping("/delete/{userId}")
    public Result deleteUser(@PathVariable("userId") Integer userId){
        return userService.deleteUser(userId);
    }

    /**
     * 修改用户信息
     * @param user
     * @return
     */
    @Operation(summary = "修改用户信息")
    @PutMapping("/update")
    public Result updateUser(@RequestBody User user){
        return userService.updateUser(user);
    }

    /**
     * 修改密码
     * @param user
     * @return
     */
    @Operation(summary = "修改密码")
    @PutMapping("/updatePassword")
    public Result updatePassword(@RequestBody User user){
        return userService.updatePassword(user);
    }
}