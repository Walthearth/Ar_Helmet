package com.example.eyeandroidproject;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.eyeandroidproject.API.CabinetApiService;
import com.example.eyeandroidproject.API.RetrofitClient;
import com.example.eyeandroidproject.API.UserApiService;
import com.example.eyeandroidproject.Manager.CabinetUpdateRequest;
import com.example.eyeandroidproject.Manager.UserInfoManager;
import com.example.eyeandroidproject.PatroExamine.PatrolHub;
import com.example.eyeandroidproject.PatroExamine.ManualListActivity;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeActivity extends BaseVoiceActivity {

    @Override
    protected void handleVoiceCommand(String command) {
        if (!hasWindowFocus() || isFinishing()) return;
        int target;
        switch (normalizeVoiceCommand(command)) {
            case "任务巡检":
            case "列控巡检": target = R.id.ctcs_inspection; break;
            case "远程协作":
            case "远程指导": target = R.id.ctcs_nav; break;
            case "巡检记录": target = R.id.ctcs_records; break;
            case "指导书":
            case "作业指导书": target = R.id.ctcs_manual; break;
            case "退出登录": target = R.id.logoutButton; break;
            default: return;
        }
        View button = findViewById(target);
        if (button.isEnabled()) button.performClick();
    }

    // 旋钮（DPAD）导航：焦点视图列表与当前焦点索引
    private View[] focusableViews;
    private int focusIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        //点击跳转
        findViewById(R.id.ctcs_inspection).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeActivity.this, PatrolHub.class).putExtra("mode", "tasks");
                startActivity(intent);
            }
        });

        //点击跳转 - 远程指导
        findViewById(R.id.ctcs_nav).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeActivity.this, CallActivity.class);
                startActivity(intent);
            }
        });

        //点击跳转 - 巡检记录
        findViewById(R.id.ctcs_records).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeActivity.this, InspectionRecordsActivity.class);
                startActivity(intent);
            }
        });

        // 列控指导书模块点击跳转
        findViewById(R.id.ctcs_manual).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeActivity.this, PatrolHub.class).putExtra("mode", "manual");
                startActivity(intent);
            }
        });

        // 退出登录按钮跳转
        findViewById(R.id.logoutButton).setOnClickListener(v -> {
            if (isFinishing()) return;
            v.setEnabled(false);
            logout();
        });

        // 旋钮（DPAD）导航：焦点顺序为 列控巡检 -> 远程协作 -> 巡检记录 -> 列控指导书 -> 退出登录
        focusableViews = new View[]{
                findViewById(R.id.ctcs_inspection),
                findViewById(R.id.ctcs_nav),
                findViewById(R.id.ctcs_records),
                findViewById(R.id.ctcs_manual),
                findViewById(R.id.logoutButton)
        };
        focusIndex = 0;
        focusableViews[0].setSelected(true);
        focusableViews[0].requestFocus();
    }

    /**
     * 旋钮（DPAD）导航：拦截方向键与确认键，实现功能卡片的循环切换与选中。
     * Rokid 眼镜旋钮发送 KEY_DPAD_LEFT/RIGHT/UP/DOWN，确认键发送 KEY_ENTER/KEYCODE_DPAD_CENTER；
     * 滚轮/编码器发送 NAVIGATE_NEXT/PREVIOUS、SCROLL_FORWARD/BACKWARD。
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                case KeyEvent.KEYCODE_DPAD_DOWN:
                case KeyEvent.KEYCODE_NAVIGATE_NEXT:
                    moveHomeFocus(1);
                    return true;
                case KeyEvent.KEYCODE_DPAD_LEFT:
                case KeyEvent.KEYCODE_DPAD_UP:
                case KeyEvent.KEYCODE_NAVIGATE_PREVIOUS:
                    moveHomeFocus(-1);
                    return true;
                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_DPAD_CENTER:
                    if (focusableViews != null && focusIndex >= 0 && focusIndex < focusableViews.length) {
                        focusableViews[focusIndex].performClick();
                    }
                    return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    /**
     * 滚轮/编码器通用滚动事件（ACTION_SCROLL，不走 KeyEvent）：滚动驱动卡片高亮移动。
     */
    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_SCROLL) {
            float vScroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if (vScroll == 0) {
                vScroll = event.getAxisValue(MotionEvent.AXIS_SCROLL);
            }
            if (vScroll > 0) {
                moveHomeFocus(1);
                return true;
            } else if (vScroll < 0) {
                moveHomeFocus(-1);
                return true;
            }
        }
        return super.onGenericMotionEvent(event);
    }

    /**
     * 功能选择界面为应用主页：吞掉返回键，避免眼镜触摸板的误触/重复返回事件
     * 在本页面生效导致应用直接退出。
     */
    @Override
    public void onBackPressed() {
        // 不执行默认的 finish 行为，保持在功能选择界面
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshUserInfo(new UserInfoManager(this));
    }

    private void refreshUserInfo(UserInfoManager userInfo) {
        TextView userNameView = findViewById(R.id.userName);
        TextView permissionView = findViewById(R.id.userPermission);
        if (!userInfo.isLoggedIn()) {
            userNameView.setText(R.string.home_user_signed_out);
            permissionView.setVisibility(View.GONE);
            return;
        }

        String userName = userInfo.getUserName().trim();
        if (userName.isEmpty()) {
            userNameView.setText(R.string.home_user_unknown);
        } else {
            userNameView.setText(userName);
        }

        int permissionLabel;
        switch (userInfo.getIdentity().trim()) {
            case "0":
                permissionLabel = R.string.home_permission_user;
                break;
            case "1":
                permissionLabel = R.string.home_permission_admin;
                break;
            default:
                permissionLabel = R.string.home_permission_unknown;
                break;
        }
        permissionView.setText(getString(R.string.home_permission_format, getString(permissionLabel)));
        permissionView.setVisibility(View.VISIBLE);
    }


    private void moveHomeFocus(int delta) {
        if (focusableViews == null || focusableViews.length == 0) {
            return;
        }
        focusableViews[focusIndex].setSelected(false);
        focusIndex = (focusIndex + delta + focusableViews.length) % focusableViews.length;
        focusableViews[focusIndex].setSelected(true);
        focusableViews[focusIndex].requestFocus();
    }

    private void logout() {
        UserInfoManager userInfo = new UserInfoManager(this);
        String token = userInfo.getToken();
        userInfo.clearUserInfo();

        // 立即结束当前任务栈，退出请求的结果不再触发页面跳转。
        Intent login = new Intent(this, LoginActivity.class);
        login.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(login);
        finish();

        if (token != null && !token.trim().isEmpty()) {
            sendLogoutRequest(token);
        }
    }

    private static void sendLogoutRequest(String token) {
        try {
            UserApiService api = RetrofitClient.getClient().create(UserApiService.class);
            api.logout(token).enqueue(new Callback<ResponseBody>() {
                @Override
                public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                    ResponseBody body = response.isSuccessful() ? response.body() : response.errorBody();
                    if (body != null) body.close();
                    if (!response.isSuccessful()) {
                        Log.w("HomeActivity", "退出请求未成功，HTTP " + response.code());
                    }
                }

                @Override
                public void onFailure(Call<ResponseBody> call, Throwable t) {
                    Log.w("HomeActivity", "已在本机退出，未收到服务器确认");
                }
            });
        } catch (RuntimeException e) {
            Log.w("HomeActivity", "已在本机退出，未能发出退出请求", e);
        }
    }
}
