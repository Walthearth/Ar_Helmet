package com.example.eyeandroidproject;

import android.content.Intent;
import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.eyeandroidproject.Manager.UserInfoManager;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        checkLoginStatus();
    }

    private void checkLoginStatus() {
        // 初始化用户信息管理器
        UserInfoManager userInfoManager = new UserInfoManager(this);

        if (userInfoManager.isLoggedIn()) {
            // 已登录，跳转到主界面
            navigateToMainActivity();
        } else {
            // 未登录，跳转到登录页
            navigateToLoginActivity();
        }

        // 结束当前Activity
        finish();
    }

    private void navigateToMainActivity() {
        Intent intent = new Intent(this, HomeActivity.class);
        startActivity(intent);
        // 添加过渡动画（可选）
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void navigateToLoginActivity() {
        Intent intent = new Intent(this, LoginActivity.class);
        startActivity(intent);
        // 添加过渡动画（可选）
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

}