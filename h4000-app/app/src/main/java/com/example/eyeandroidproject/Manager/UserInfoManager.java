package com.example.eyeandroidproject.Manager;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.eyeandroidproject.OV.UserDTO;

public class UserInfoManager {
    private static final String PREFS_NAME = "UserPrefs";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_IDENTITY = "identity";
    private static final String KEY_DISPLAY_NAME = "display_name";
    private static final String KEY_DEVICE_TYPE = "device_type";

    private final SharedPreferences sharedPreferences;

    public UserInfoManager(Context context) {
        sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    // 保存用户信息
    public void saveUserInfo(UserDTO userDTO) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(KEY_TOKEN, userDTO.getToken());
        editor.putInt(KEY_USER_ID, userDTO.getId());
        editor.putString(KEY_USER_NAME, userDTO.getUserName());
        editor.putString(KEY_IDENTITY, userDTO.getIdentity());
        editor.putString(KEY_DISPLAY_NAME, userDTO.getDisplayName());
        editor.putString(KEY_DEVICE_TYPE, userDTO.getDeviceType());
        editor.apply();
    }

    // 获取当前用户Token
    public String getToken() {
        return sharedPreferences.getString(KEY_TOKEN, null);
    }

    // 获取用户ID
    public Integer getUserId() {
        return sharedPreferences.getInt(KEY_USER_ID, -1);
    }

    // 获取用户名
    public String getUserName() {
        return sharedPreferences.getString(KEY_USER_NAME, "");
    }

    // 获取用户身份
    public String getIdentity() {
        return sharedPreferences.getString(KEY_IDENTITY, "");
    }

    // 获取用户通话显示名
    public String getDisplayName(){return sharedPreferences.getString(KEY_DISPLAY_NAME, "");}

    // 获取设备类型
    public String getDeviceType(){return sharedPreferences.getString(KEY_DEVICE_TYPE, "");}
    // 清除用户信息（用于退出登录）
    public void clearUserInfo() {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.clear();
        editor.apply();
    }

    // 检查是否已登录
    public boolean isLoggedIn() {
        String token = getToken();
        return token != null && !token.trim().isEmpty();
    }
}
