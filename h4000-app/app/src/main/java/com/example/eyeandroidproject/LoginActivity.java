package com.example.eyeandroidproject;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.eyeandroidproject.API.RetrofitClient;
import com.example.eyeandroidproject.API.UserApiService;
import com.example.eyeandroidproject.Manager.UserInfoManager;
import com.example.eyeandroidproject.OV.LoginDTO;
import com.example.eyeandroidproject.OV.LoginResponse;
import com.example.eyeandroidproject.OV.UserDTO;
import com.example.eyeandroidproject.PatroExamine.CheckActivityBase;
import com.google.android.material.textfield.TextInputEditText;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends BaseVoiceActivity {

    // SharedPreferences相关常量
    private static final String PREF_NAME = "LoginPrefs";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_PASSWORD = "password";

    private SharedPreferences sharedPreferences;

    // 旋钮（DPAD）导航：焦点视图列表与当前焦点索引
    private View[] focusableViews;
    private int focusIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        if (savedInstanceState == null && com.example.eyeandroidproject.constants.BuildVoiceConfig.isConfigured()
                && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED
                && !shouldShowRequestPermissionRationale(android.Manifest.permission.RECORD_AUDIO)) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 704);
        }
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 初始化SharedPreferences
        sharedPreferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        // 获取输入框
        TextInputEditText usernameText = findViewById(R.id.username);
        TextInputEditText passwordText = findViewById(R.id.password);
        final View loginButton = findViewById(R.id.loginButton);

        // 自动填充已保存的用户名和密码
        loadSavedCredentials(usernameText, passwordText);

        // 旋钮（DPAD）导航：焦点顺序为 用户名 -> 密码 -> 登录按钮
        focusableViews = new View[] { usernameText, passwordText, loginButton };
        focusIndex = 2; // 默认聚焦到登录按钮，戴眼镜后直接按旋钮即可登录
        loginButton.setSelected(true);
        loginButton.requestFocus();

        // 用户点击登录
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (!view.isEnabled()) {
                    return;
                }
                // 进行数据请求
                Log.e("ATG", "开始登录");
                String username = usernameText.getText().toString().trim();
                String password = passwordText.getText().toString().trim();
                String deviceType = "ANDROID";
                LoginDTO loginDTO = new LoginDTO(username, password, deviceType);
                // 优化检测
                if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
                    Toast.makeText(LoginActivity.this, "用户名/密码不能为空", Toast.LENGTH_SHORT).show();
                    return;
                }
                view.setEnabled(false);
                userLoginMethod(loginDTO, username, password, view);
            }
        });

    }

    /**
     * 旋钮（DPAD）导航：拦截方向键与确认键，实现 用户名 -> 密码 -> 登录按钮 的循环切换。
     * Rokid 眼镜旋钮发送 KEY_DPAD_LEFT/RIGHT/UP/DOWN，确认键发送 KEY_ENTER/KEYCODE_DPAD_CENTER。
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                case KeyEvent.KEYCODE_DPAD_DOWN:
                    moveLoginFocus(1);
                    return true;
                case KeyEvent.KEYCODE_DPAD_LEFT:
                case KeyEvent.KEYCODE_DPAD_UP:
                    moveLoginFocus(-1);
                    return true;
                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_DPAD_CENTER:
                    if (focusableViews != null && focusIndex == focusableViews.length - 1) {
                        // 焦点在登录按钮上，直接触发登录
                        focusableViews[focusIndex].performClick();
                    } else {
                        // 焦点在输入框上，跳到下一个字段
                        moveLoginFocus(1);
                    }
                    return true;
                case KeyEvent.KEYCODE_BACK:
                    // 眼镜退出按钮：清除 back stack 并退出应用
                    // 避免按返回键后恢复到之前的 HomeActivity（之前登录遗留）
                    Log.i("LoginKey", "退出按键触发: KEYCODE_BACK (佩戴状态下系统才会放行该按键)");
                    finishAffinity();
                    return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    protected void handleVoiceCommand(String command) {
        String normalized = normalizeVoiceCommand(command);
        if (!hasWindowFocus() || isFinishing()) return;
        if ("显示密码".equals(normalized) || "隐藏密码".equals(normalized)) {
            TextInputEditText password = findViewById(R.id.password);
            boolean hidden = password.getTransformationMethod() instanceof android.text.method.PasswordTransformationMethod;
            if (hidden == "显示密码".equals(normalized)) {
                android.view.ViewParent parent = password.getParent();
                while (parent instanceof View && !(parent instanceof com.google.android.material.textfield.TextInputLayout)) {
                    parent = parent.getParent();
                }
                if (parent instanceof View) {
                    press(((View)parent).findViewById(com.google.android.material.R.id.text_input_end_icon));
                }
            }
            return;
        }
        if (!"登录".equals(normalized) && !"登陆".equals(normalized)) return;
        View loginButton = findViewById(R.id.loginButton);
        if (loginButton.isEnabled()) {
            Log.i("LoginVoice", "已触发登录口令");
            loginButton.performClick();
        }
    }

    private void moveLoginFocus(int delta) {
        if (focusableViews == null || focusableViews.length == 0) {
            return;
        }
        focusableViews[focusIndex].setSelected(false);
        focusIndex = (focusIndex + delta + focusableViews.length) % focusableViews.length;
        focusableViews[focusIndex].setSelected(true);
        focusableViews[focusIndex].requestFocus();
    }

    private void userLoginMethod(LoginDTO userLogin, String username, String password, View loginButton) {
        // userLogin 收集用户填写的信息
        UserApiService userApiService = RetrofitClient.getClient().create(UserApiService.class);
        userApiService.userLogin(userLogin).enqueue(new Callback<LoginResponse<UserDTO>>() {
            @Override
            public void onResponse(Call<LoginResponse<UserDTO>> call, Response<LoginResponse<UserDTO>> response) {
                loginButton.setEnabled(true);
                if (response.isSuccessful() && response.body() != null) {
                    // 获取数据转化为json格式
                    LoginResponse<UserDTO> loginResponse = response.body();
                    // 检查状态码
                    if (loginResponse.getCode() == 200) { // 假设200表示成功
                        UserDTO userDTO = loginResponse.getData();
                        Log.i("userDTO====>", String.valueOf(userDTO));
                        // 获取用户信息
                        String token = userDTO.getToken();
                        String userName = userDTO.getUserName();
                        Integer userId = userDTO.getId();
                        Log.i("ATG用户登录", "登录成功: " + userName);
                        Log.i("ATG用户登录", "Token: " + token);

                        // 登录成功，保存用户名和密码
                        saveCredentials(username, password);

                        // 这里可以保存用户信息或跳转到主界面
                        new UserInfoManager(LoginActivity.this).saveUserInfo(userDTO);
                        Intent intent = new Intent(LoginActivity.this, SplashActivity.class);
                        startActivity(intent);
                        // 结束登录页，避免残留在返回栈导致返回功能选择界面时回到登录页
                        finish();
                    } else {
                        Log.e("ATG用户登录", "登录失败: " + loginResponse.getMessage());
                        Toast.makeText(LoginActivity.this, response.body().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Log.e("ATG用户登录", "请求失败，状态码: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<LoginResponse<UserDTO>> call, Throwable t) {
                loginButton.setEnabled(true);
                Log.e("ATG用户登录", "网络错误: " + t.getMessage());
            }
        });
    }

    /**
     * 保存用户凭证到SharedPreferences（默认自动保存）
     */
    private void saveCredentials(String username, String password) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(KEY_USERNAME, username);
        editor.putString(KEY_PASSWORD, password);
        editor.apply();
        Log.i("LoginActivity", "已自动保存用户凭证");
    }

    /**
     * 加载已保存的用户凭证（自动填充）
     */
    private void loadSavedCredentials(TextInputEditText usernameText, TextInputEditText passwordText) {
        String savedUsername = sharedPreferences.getString(KEY_USERNAME, "");
        String savedPassword = sharedPreferences.getString(KEY_PASSWORD, "");

        usernameText.setText(savedUsername);
        passwordText.setText(savedPassword);

    }

}