package com.example.eyeandroidproject.PatroExamine;

import com.example.eyeandroidproject.BaseVoiceActivity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.eyeandroidproject.R;

public class ManualListActivity extends BaseVoiceActivity {

    // 旋钮（DPAD）导航：焦点视图列表与当前焦点索引
    private View[] focusableViews;
    private int focusIndex;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manual_list);

        // 设置状态栏透明并让内容延伸到状态栏
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
            getWindow().getDecorView().setSystemUiVisibility(
                    android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                    android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            );
        }

        // 设置状态栏文字为深色
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                    .setAppearanceLightStatusBars(true);
        }

        ImageButton btnBack = findViewById(R.id.btn_back);
        TextView tvTitle = findViewById(R.id.tv_page_title);
        tvTitle.setText("列控中心 AR 巡检流程");
        btnBack.setOnClickListener(v -> finish());
        findViewById(R.id.card_routine).setOnClickListener(v -> openList("routine"));
        findViewById(R.id.card_maintenance).setOnClickListener(v -> openList("maintenance"));
        findViewById(R.id.card_fault).setOnClickListener(v -> openList("fault"));

        // 旋钮（DPAD）导航：焦点顺序为 日常巡检 -> 集中检修 -> 故障判断 -> 返回
        focusableViews = new View[]{
                findViewById(R.id.card_routine),
                findViewById(R.id.card_maintenance),
                findViewById(R.id.card_fault),
                btnBack
        };
        for (View v : focusableViews) {
            v.setFocusable(true);
        }
        focusIndex = 0;
        focusableViews[0].setSelected(true);
        focusableViews[0].requestFocus();
    }

    /**
     * 旋钮（DPAD）导航：拦截方向键与确认键，实现卡片循环切换与选中。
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
                    moveManualFocus(1);
                    return true;
                case KeyEvent.KEYCODE_DPAD_LEFT:
                case KeyEvent.KEYCODE_DPAD_UP:
                case KeyEvent.KEYCODE_NAVIGATE_PREVIOUS:
                    moveManualFocus(-1);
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
                moveManualFocus(1);
                return true;
            } else if (vScroll < 0) {
                moveManualFocus(-1);
                return true;
            }
        }
        return super.onGenericMotionEvent(event);
    }

    private void moveManualFocus(int delta) {
        if (focusableViews == null || focusableViews.length == 0) {
            return;
        }
        focusableViews[focusIndex].setSelected(false);
        focusIndex = (focusIndex + delta + focusableViews.length) % focusableViews.length;
        focusableViews[focusIndex].setSelected(true);
        focusableViews[focusIndex].requestFocus();
    }

    private void openList(String type) {
        Intent intent = new Intent(this, GuideListActivity.class);
        intent.putExtra(GuideListActivity.EXTRA_TYPE, type);
        startActivity(intent);
    }

    @Override protected boolean handleExtraCommand(String cmd) {
        switch (cmd) {
            case "日常巡检": return press(findViewById(R.id.card_routine));
            case "集中检修": case "集中检修内容": return press(findViewById(R.id.card_maintenance));
            case "故障判断": case "故障判断分析": return press(findViewById(R.id.card_fault));
            default: return false;
        }
    }
}
