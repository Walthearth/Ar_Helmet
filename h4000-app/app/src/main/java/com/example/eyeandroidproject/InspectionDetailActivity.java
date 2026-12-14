package com.example.eyeandroidproject;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager2.widget.ViewPager2;

import java.util.ArrayList;
import java.util.List;

public class InspectionDetailActivity extends BaseVoiceActivity {
    
    private Button backButton;
    private TextView titleText;
    private ViewPager2 viewPager;
    private TextView pageIndicator;
    
    private List<InspectionTaskDetail> taskDetails = new ArrayList<>();
    private InspectionDetailAdapter adapter;
    private int currentPosition = 0;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inspection_detail);
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        
        initViews();
        loadData();
        setupViewPager();
        setupListeners();
    }
    
    private void initViews() {
        backButton = findViewById(R.id.backButton);
        titleText = findViewById(R.id.titleText);
        viewPager = findViewById(R.id.viewPager);
        pageIndicator = findViewById(R.id.pageIndicator);
    }
    
    private void loadData() {
        // 获取传递的巡检记录信息
        Intent intent = getIntent();
        String checkType = intent.getStringExtra("checkType");
        String inspector = intent.getStringExtra("inspector");
        String time = intent.getStringExtra("time");
        String status = intent.getStringExtra("status");
        titleText.setText(checkType + " - 详情");
        // 根据检查类型生成模拟的详细任务数据
        generateTaskDetails(checkType, inspector, time, status);
    }
    
    private void generateTaskDetails(String checkType, String inspector, String time, String status) {
        taskDetails.clear();
        
        // 根据不同的检查类型生成不同的任务详情
        switch (checkType) {
            case "基础外观检查":
                taskDetails.add(new InspectionTaskDetail(
                    "设备外观检查",
                    "检查设备外壳是否完整，无破损、变形",
                    "正常",
                    "设备外观完好，无异常"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "标识牌检查",
                    "检查设备标识牌是否清晰、完整",
                    "正常",
                    "标识牌清晰，信息完整"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "连接线检查",
                    "检查各连接线是否牢固，无松动",
                    "正常",
                    "连接线牢固，无松动现象"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "指示灯检查",
                    "检查各指示灯是否正常工作",
                    "正常",
                    "所有指示灯正常亮起"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "散热器检查",
                    "检查散热器是否清洁，无堵塞",
                    "正常",
                    "散热器清洁，通风良好"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "接地检查",
                    "检查设备接地是否良好",
                    "正常",
                    "接地电阻符合要求"
                ));
                break;
                
            case "电源系统检查":
                taskDetails.add(new InspectionTaskDetail(
                    "主电源检查",
                    "检查主电源输入电压是否正常",
                    "正常",
                    "主电源电压220V，稳定正常"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "备用电源检查",
                    "检查备用电源工作状态",
                    "正常",
                    "备用电源充电正常，电池状态良好"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "电源切换测试",
                    "测试主备电源切换功能",
                    "异常",
                    "切换时间超过标准，需要检修"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "电源指示灯检查",
                    "检查电源指示灯状态",
                    "正常",
                    "所有电源指示灯正常"
                ));
                break;
                
            case "通信状态检查":
                taskDetails.add(new InspectionTaskDetail(
                    "网络连接检查",
                    "检查网络连接状态",
                    "正常",
                    "网络连接正常，ping测试通过"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "数据传输测试",
                    "测试数据传输功能",
                    "正常",
                    "数据传输正常，无丢包现象"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "通信协议检查",
                    "检查通信协议配置",
                    "正常",
                    "协议配置正确，通信正常"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "信号强度检查",
                    "检查信号强度",
                    "正常",
                    "信号强度良好，-65dBm"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "通信延迟测试",
                    "测试通信延迟",
                    "正常",
                    "延迟在正常范围内"
                ));
                break;
                
            case "安全数据网检查":
                taskDetails.add(new InspectionTaskDetail(
                    "网络安全检查",
                    "检查网络安全配置",
                    "正常",
                    "防火墙配置正确，安全策略有效"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "数据加密检查",
                    "检查数据传输加密",
                    "正常",
                    "数据加密正常，密钥有效"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "访问控制检查",
                    "检查访问控制策略",
                    "正常",
                    "访问控制策略执行正常"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "安全日志检查",
                    "检查安全日志记录",
                    "正常",
                    "安全日志记录完整，无异常"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "漏洞扫描",
                    "进行安全漏洞扫描",
                    "正常",
                    "未发现高危漏洞"
                ));
                break;
                
            case "LEU设备检查":
                taskDetails.add(new InspectionTaskDetail(
                    "LEU设备状态检查",
                    "检查LEU设备运行状态",
                    "正常",
                    "LEU设备运行正常，无告警"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "LEU通信检查",
                    "检查LEU通信功能",
                    "正常",
                    "LEU通信正常，数据交互正常"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "LEU配置检查",
                    "检查LEU配置参数",
                    "异常",
                    "部分配置参数需要更新"
                ));
                taskDetails.add(new InspectionTaskDetail(
                    "LEU性能检查",
                    "检查LEU性能指标",
                    "正常",
                    "性能指标在正常范围内"
                ));
                break;
        }
    }
    
    private void setupViewPager() {
        adapter = new InspectionDetailAdapter(this, taskDetails);
        viewPager.setAdapter(adapter);
        
        // 设置页面变化监听器
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                currentPosition = position;
                updatePageIndicator();
            }
        });
        
        updatePageIndicator();
    }
    
    private void updatePageIndicator() {
        pageIndicator.setText(String.format("%d / %d", currentPosition + 1, taskDetails.size()));
    }
    
    private void setupListeners() {
        backButton.setOnClickListener(v -> finish());
    }
}
