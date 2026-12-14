package com.example.eyeandroidproject.PatroExamine;

import com.example.eyeandroidproject.BaseVoiceActivity;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.bumptech.glide.Glide;
import com.example.eyeandroidproject.R;

import java.util.ArrayList;
import java.util.List;

public class GuideDetailActivity extends BaseVoiceActivity {

    public static final String EXTRA_MODE = "mode"; // step | fault
    public static final String EXTRA_STEP = "step";
    public static final String EXTRA_FAULT = "fault";

    private ScrollView guideScroll;

    // 段落高亮：当前详情页可见的段落卡片与选中索引
    private final List<View> sectionCards = new ArrayList<>();
    private int highlightedSectionIndex = -1;

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_guide_detail);

        guideScroll = findViewById(R.id.guide_scroll);

        // 设置状态栏透明并让内容延伸到状态栏
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);

        // 设置状态栏文字为深色
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(
                getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(true);
        }
        ImageButton btnBack = findViewById(R.id.btn_back);
        TextView tvTitle = findViewById(R.id.tv_detail_title);
        ImageView image1 = findViewById(R.id.image1);
        ImageView image2 = findViewById(R.id.image2);
        View imageRow = findViewById(R.id.image_row);
        View cardImages = findViewById(R.id.card_images);
        View cardSection1 = findViewById(R.id.card_section1);
        View cardSection2 = findViewById(R.id.card_section2);
        View cardSection3 = findViewById(R.id.card_section3);
        View cardSection4 = findViewById(R.id.card_section4);
        TextView tvSection1Label = findViewById(R.id.tv_section1_label);
        TextView tvSection1 = findViewById(R.id.tv_section1);
        TextView label2 = findViewById(R.id.label_section2);
        TextView tvSection2 = findViewById(R.id.tv_section2);
        TextView label3 = findViewById(R.id.label_section3);
        TextView tvSection3 = findViewById(R.id.tv_section3);
        TextView label4 = findViewById(R.id.label_section4);
        TextView tvSection4 = findViewById(R.id.tv_section4);

        btnBack.setOnClickListener(v -> finish());

        String mode = getIntent().getStringExtra(EXTRA_MODE);
        if ("fault".equals(mode)) {
            GuideData.FaultItem fault = getFaultExtra();
            if (fault == null) { finish(); return; }
            tvTitle.setText("故障" + fault.index + "：" + fault.name);
            // 故障详情：仅显示原因分析与处理措施，隐藏图片与其余段落
            if (cardImages != null) cardImages.setVisibility(View.GONE);
            tvSection1Label.setText("【原因分析】");
            tvSection1.setText(fault.cause);
            if (label2 != null) label2.setText("【处理措施】");
            tvSection2.setText(fault.measures);
            if (cardSection3 != null) cardSection3.setVisibility(View.GONE);
            if (cardSection4 != null) cardSection4.setVisibility(View.GONE);
        } else {
            GuideData.StepItem step = getStepExtra();
            if (step == null) { finish(); return; }
            tvTitle.setText("步骤" + step.index + "：" + step.name);

            boolean hasImage1 = !TextUtils.isEmpty(step.image1);
            boolean hasImage2 = !TextUtils.isEmpty(step.image2);
            if (!hasImage1 && !hasImage2 && cardImages != null) {
                cardImages.setVisibility(View.GONE);
            } else if (cardImages != null) {
                cardImages.setVisibility(View.VISIBLE);
                image1.setVisibility(hasImage1 ? View.VISIBLE : View.GONE);
                image2.setVisibility(hasImage2 ? View.VISIBLE : View.GONE);
                if (hasImage1) {
                    Glide.with(this).load(step.image1).placeholder(R.drawable.ic_manual).into(image1);
                }
                if (hasImage2) {
                    Glide.with(this).load(step.image2).placeholder(R.drawable.ic_manual).into(image2);
                }
            }

            tvSection1Label.setText("设备运行状态");
            tvSection1.setText(step.runStatus);
            if (label2 != null) label2.setText("【AR引导】");
            tvSection2.setText(step.arGuide);
            if (label3 != null) label3.setText("【识别判据】");
            tvSection3.setText(step.criteria);
            if (label4 != null) label4.setText("【取证】");
            tvSection4.setText(step.evidence);
        }

        // 段落高亮：滚动内容时（旋钮/滚轮/触摸），高亮视口内当前阅读的段落卡片
        collectSectionCards(cardSection1, cardSection2, cardSection3, cardSection4);
        guideScroll.getViewTreeObserver().addOnScrollChangedListener(this::updateSectionHighlight);
        guideScroll.post(this::updateSectionHighlight);
    }

    /**
     * 旋钮（DPAD）导航：上下方向键滚动详情内容，左右方向键同样响应。
     * 滚轮/编码器发送 NAVIGATE_NEXT/PREVIOUS、SCROLL_FORWARD/BACKWARD，与方向键等效。
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && guideScroll != null) {
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_DPAD_DOWN:
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                case KeyEvent.KEYCODE_NAVIGATE_NEXT:
                    guideScroll.smoothScrollBy(0, guideScroll.getHeight() / 3);
                    return true;
                case KeyEvent.KEYCODE_DPAD_UP:
                case KeyEvent.KEYCODE_DPAD_LEFT:
                case KeyEvent.KEYCODE_NAVIGATE_PREVIOUS:
                    guideScroll.smoothScrollBy(0, -guideScroll.getHeight() / 3);
                    return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    /**
     * 滚轮/编码器通用滚动事件（ACTION_SCROLL，不走 KeyEvent）：滚动详情内容。
     */
    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_SCROLL && guideScroll != null) {
            float vScroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if (vScroll == 0) {
                vScroll = event.getAxisValue(MotionEvent.AXIS_SCROLL);
            }
            if (vScroll != 0) {
                guideScroll.smoothScrollBy(0, Math.round(vScroll * guideScroll.getHeight() / 3));
                return true;
            }
        }
        return super.onGenericMotionEvent(event);
    }

    /** 仅收集当前可见的段落卡片（故障模式只有原因分析/处理措施两段） */
    private void collectSectionCards(View... cards) {
        sectionCards.clear();
        for (View card : cards) {
            if (card != null && card.getVisibility() == View.VISIBLE) {
                sectionCards.add(card);
            }
        }
    }

    /**
     * 滚动高亮：以视口上三分之一处为阅读线，选中该线之上最近的段落卡片；
     * 滚动到底时选中最后一个段落。高亮视觉由卡片 cardBackgroundColor 的 state_selected 提供，
     * 与主页/列表页选中态同源。
     */
    private void updateSectionHighlight() {
        if (guideScroll == null || sectionCards.isEmpty()) {
            return;
        }
        int focusY = guideScroll.getScrollY() + guideScroll.getHeight() / 3;
        int current = 0;
        for (int i = 0; i < sectionCards.size(); i++) {
            if (sectionCards.get(i).getTop() <= focusY) {
                current = i;
            }
        }
        View content = guideScroll.getChildAt(0);
        if (content != null
                && guideScroll.getScrollY() + guideScroll.getHeight() >= content.getHeight() - 4) {
            current = sectionCards.size() - 1;
        }
        if (current == highlightedSectionIndex) {
            return;
        }
        for (int i = 0; i < sectionCards.size(); i++) {
            sectionCards.get(i).setSelected(i == current);
        }
        highlightedSectionIndex = current;
    }

    @SuppressWarnings("deprecation")
    private GuideData.FaultItem getFaultExtra() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return getIntent().getSerializableExtra(EXTRA_FAULT, GuideData.FaultItem.class);
        } else {
            return (GuideData.FaultItem) getIntent().getSerializableExtra(EXTRA_FAULT);
        }
    }

    @SuppressWarnings("deprecation")
    private GuideData.StepItem getStepExtra() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return getIntent().getSerializableExtra(EXTRA_STEP, GuideData.StepItem.class);
        } else {
            return (GuideData.StepItem) getIntent().getSerializableExtra(EXTRA_STEP);
        }
    }
}


