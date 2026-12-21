package com.example.eyeandroidproject;

import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.List;

public class ManualActivity extends BaseVoiceActivity {

    private Button backButton;
    private Button searchButton;
    private LinearLayout manualsContainer;
    private List<ManualItem> manualList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manual);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        loadManualData();
        setupListeners();
        displayManuals();
    }

    private void initViews() {
        backButton = findViewById(R.id.backButton);
        searchButton = findViewById(R.id.searchButton);
        manualsContainer = findViewById(R.id.manualsContainer);
    }

    private void setupListeners() {
        backButton.setOnClickListener(v -> finish());

        searchButton.setOnClickListener(v -> {
            Toast.makeText(this, "搜索功能开发中...", Toast.LENGTH_SHORT).show();
        });
    }

    private void loadManualData() {
        // 加载指导书数据
        manualList.add(new ManualItem(
                "列控系统基础知识",
                "列车运行控制系统（Train Control System）是保障列车安全运行的核心系统。",
                "基础知识"
        ));

        manualList.add(new ManualItem(
                "列控中心设备操作规范",
                "详细说明列控中心主机、维修机等设备的操作流程和注意事项。",
                "操作规范"
        ));

        manualList.add(new ManualItem(
                "安全数据网维护指南",
                "安全数据网交换机设备的日常维护、故障排查和应急处理方法。",
                "维护指南"
        ));

        manualList.add(new ManualItem(
                "LEU设备检查标准",
                "LEU（Lineside Electronic Unit）设备的检查标准、计数器核对和故障处理。",
                "检查标准"
        ));

        manualList.add(new ManualItem(
                "电源系统维护手册",
                "电源端子排、设备电源的检查方法和电压测量标准。",
                "维护手册"
        ));

        manualList.add(new ManualItem(
                "通信系统故障排查",
                "光纤通信、网口通信等各类通信状态的故障诊断和处理流程。",
                "故障排查"
        ));

        manualList.add(new ManualItem(
                "应答器系统技术规范",
                "有源应答器和无源应答器的技术参数、安装要求和维护标准。",
                "技术规范"
        ));

        manualList.add(new ManualItem(
                "紧急情况处理流程",
                "各类紧急情况的应急处理流程、报告机制和恢复程序。",
                "应急处理"
        ));
    }

    private void displayManuals() {
        manualsContainer.removeAllViews();

        for (ManualItem manual : manualList) {
            View manualView = createManualCard(manual);
            manualsContainer.addView(manualView);
        }
    }

    private View createManualCard(ManualItem manual) {
        // 创建卡片布局
        CardView cardView = new CardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        cardParams.bottomMargin = dpToPx(16);
        cardView.setLayoutParams(cardParams);
        cardView.setCardBackgroundColor(0xCC2C2C2C);
        cardView.setRadius(dpToPx(12));
        cardView.setCardElevation(dpToPx(6));

        // 创建内容布局
        LinearLayout contentLayout = new LinearLayout(this);
        contentLayout.setOrientation(LinearLayout.VERTICAL);
        contentLayout.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));

        // 标题
        TextView titleText = new TextView(this);
        titleText.setText(manual.title);
        titleText.setTextColor(0xFF4FC3F7);
        titleText.setTextSize(20);
        titleText.setTypeface(null, android.graphics.Typeface.BOLD);

        // 分类标签
        TextView categoryText = new TextView(this);
        categoryText.setText(manual.category);
        categoryText.setTextColor(0xFFFFFFFF);
        categoryText.setTextSize(12);
        categoryText.setPadding(dpToPx(8), dpToPx(4), dpToPx(8), dpToPx(4));
        categoryText.setBackgroundResource(R.drawable.category_tag_bg);
        LinearLayout.LayoutParams categoryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        categoryParams.topMargin = dpToPx(8);
        categoryText.setLayoutParams(categoryParams);

        // 描述文本
        TextView descText = new TextView(this);
        descText.setText(manual.description);
        descText.setTextColor(0xFFCCCCCC);
        descText.setTextSize(14);
        LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        descParams.topMargin = dpToPx(12);
        descText.setLayoutParams(descParams);

        // 查看按钮
        Button viewButton = new Button(this);
        viewButton.setText("查看详情");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            viewButton.setBackgroundTintList(getResources().getColorStateList(android.R.color.holo_orange_light, null));
        }
        viewButton.setTextColor(0xFF000000);
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        btnParams.topMargin = dpToPx(16);
        btnParams.gravity = android.view.Gravity.END;
        viewButton.setLayoutParams(btnParams);
        viewButton.setOnClickListener(v -> {
            Toast.makeText(this, "打开 " + manual.title, Toast.LENGTH_SHORT).show();
            // 这里可以添加打开PDF或详情页的逻辑
        });

        contentLayout.addView(titleText);
        contentLayout.addView(categoryText);
        contentLayout.addView(descText);
        contentLayout.addView(viewButton);
        cardView.addView(contentLayout);

        return cardView;
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    // 指导书数据类
    private static class ManualItem {
        String title;
        String description;
        String category;

        ManualItem(String title, String description, String category) {
            this.title = title;
            this.description = description;
            this.category = category;
        }
    }

    @Override protected boolean handleExtraCommand(String cmd) {
        if ("搜索".equals(cmd)) return press(searchButton);
        int i = com.example.eyeandroidproject.Utils.VoiceCommands.itemIndex(cmd);
        if ("查看详情".equals(cmd) && manualsContainer.getChildCount() == 1) i=0;
        return i >= 0 && i < manualsContainer.getChildCount() &&
                pressNamed(manualsContainer.getChildAt(i), "查看详情");
    }
}
