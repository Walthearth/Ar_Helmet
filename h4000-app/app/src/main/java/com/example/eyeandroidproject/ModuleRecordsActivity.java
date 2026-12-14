package com.example.eyeandroidproject;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.eyeandroidproject.API.CheckRecordService;
import com.example.eyeandroidproject.API.RetrofitClient;
import com.example.eyeandroidproject.Manager.UserInfoManager;
import com.example.eyeandroidproject.OV.LoginResponse;
import com.example.eyeandroidproject.Utils.ServerAddressStore;
import com.example.eyeandroidproject.OV.checkRecord.InspectionRecordDTO;
import com.example.eyeandroidproject.OV.checkRecord.InspectionProcessDTO;
import com.example.eyeandroidproject.OV.checkRecord.TaskDetailDTO;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ModuleRecordsActivity extends BaseVoiceActivity {

    private Button backButton;
    private TextView titleText;
    private LinearLayout recordsContainer;
    private TextView totalCountText;
    private TextView normalCountText;
    private TextView abnormalCountText;

    private List<ModuleRecord> moduleRecordList = new ArrayList<>();
    private String inspectionId;
    private String inspector;
    private String startTime;
    private String endTime;
    private String overallStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_module_records);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 设置状态栏透明并让内容延伸到状态栏
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
            getWindow().getDecorView().setSystemUiVisibility(
                    android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }

        // 设置状态栏文字为深色
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                    .setAppearanceLightStatusBars(true);
        }
        initViews();
        loadData();
        setupListeners();
        displayModuleRecords();
        updateStatistics();
    }

    private void initViews() {
        backButton = findViewById(R.id.backButton);
        titleText = findViewById(R.id.titleText);
        recordsContainer = findViewById(R.id.recordsContainer);
        totalCountText = findViewById(R.id.totalCountText);
        normalCountText = findViewById(R.id.normalCountText);
        abnormalCountText = findViewById(R.id.abnormalCountText);
    }

    private void loadData() {
        // 获取传递的巡检信息
        Intent intent = getIntent();
        inspectionId = intent.getStringExtra("inspectionId");
        inspector = intent.getStringExtra("inspector");
        startTime = intent.getStringExtra("startTime");
        endTime = intent.getStringExtra("endTime");
        overallStatus = intent.getStringExtra("overallStatus");

        titleText.setText("巡检流程详情 - " + inspectionId);

        // 重新调用API获取数据
        UserInfoManager userInfoManager = new UserInfoManager(this);
        String token = userInfoManager.getToken();
        if (token != null && !token.isEmpty()) {
            getModuleRecordsFromAPI(token);
        } else {
            Toast.makeText(this, "请先登录", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    /**
     * 从API获取模块记录数据
     */
    private void getModuleRecordsFromAPI(String token) {
        // 显示加载提示
        Toast.makeText(this, "正在加载模块记录...", Toast.LENGTH_SHORT).show();

        CheckRecordService checkRecordService = RetrofitClient.getClient().create(CheckRecordService.class);
        checkRecordService.getCheckRecordList(token).enqueue(new Callback<LoginResponse<InspectionRecordDTO>>() {
            @Override
            public void onResponse(Call<LoginResponse<InspectionRecordDTO>> call,
                    Response<LoginResponse<InspectionRecordDTO>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    LoginResponse<InspectionRecordDTO> loginResponse = response.body();
                    if (loginResponse.getCode() == 200) {
                        Log.d("ATG模块记录", "API返回数据: " + loginResponse.getData().toString());

                        // 处理API返回的数据
                        InspectionRecordDTO data = loginResponse.getData();
                        if (data != null) {
                            // 根据inspectionId找到对应的完整巡检流程
                            parseModuleRecordsFromAPI(data);

                            // 刷新界面
                            runOnUiThread(() -> {
                                displayModuleRecords();
                                updateStatistics();
                            });
                        }
                    } else {
                        Log.e("ATG模块记录", "API返回错误状态码: " + loginResponse.getCode());
                        Toast.makeText(ModuleRecordsActivity.this, "获取模块记录失败", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Log.e("ATG模块记录", "网络请求失败");
                    Toast.makeText(ModuleRecordsActivity.this, "网络请求失败", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<LoginResponse<InspectionRecordDTO>> call, Throwable t) {
                Log.e("ATG模块记录", "获取失败: " + t.getMessage());
                Toast.makeText(ModuleRecordsActivity.this, "获取模块记录失败: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * 从API数据解析模块记录
     */
    private void parseModuleRecordsFromAPI(InspectionRecordDTO data) {
        moduleRecordList.clear();

        if (data.getInspectionRecordList() != null && !data.getInspectionRecordList().isEmpty()) {
            Log.d("ATG模块记录", "开始解析 " + data.getInspectionRecordList().size() + " 个巡检流程");

            // 根据inspectionId找到对应的完整巡检流程
            InspectionProcessDTO targetProcess = null;

            // 如果inspectionId不为空，尝试找到匹配的流程
            if (inspectionId != null && !inspectionId.isEmpty()) {
                // 这里可以根据inspectionId的逻辑来匹配，暂时使用索引匹配
                try {
                    // 假设inspectionId格式为 "INSP-timestamp-index"
                    String[] parts = inspectionId.split("-");
                    if (parts.length >= 3) {
                        int index = Integer.parseInt(parts[2]) - 1; // 转换为0基索引
                        if (index >= 0 && index < data.getInspectionRecordList().size()) {
                            targetProcess = data.getInspectionRecordList().get(index);
                            Log.d("ATG模块记录", "找到匹配的流程，索引: " + index);
                        }
                    }
                } catch (Exception e) {
                    Log.w("ATG模块记录", "解析inspectionId失败: " + e.getMessage());
                }
            }

            // 如果没有找到匹配的流程，使用第一个流程
            if (targetProcess == null) {
                targetProcess = data.getInspectionRecordList().get(0);
                Log.d("ATG模块记录", "使用第一个流程作为默认");
            }

            if (targetProcess != null && targetProcess.getTaskDetailList() != null
                    && !targetProcess.getTaskDetailList().isEmpty()) {
                Log.d("ATG模块记录", "开始解析流程，包含 " + targetProcess.getTaskDetailList().size() + " 个任务");
                // 按taskType排序，确保模块按正确顺序显示
                List<TaskDetailDTO> sortedTasks = new ArrayList<>(targetProcess.getTaskDetailList());
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    sortedTasks.sort((t1, t2) -> {
                        if (t1 != null && t2 != null) {
                            Integer taskType1 = t1.getTaskType();
                            Integer taskType2 = t2.getTaskType();

                            if (taskType1 != null && taskType2 != null) {
                                return Integer.compare(taskType1, taskType2);
                            }
                        }
                        return 0;
                    });
                }

                // 解析每个检查任务
                for (TaskDetailDTO task : sortedTasks) {
                    if (task != null) {

                        // 获取任务类型
                        Integer taskType = task.getTaskType();
                        if (taskType == null) {
                            continue;
                        }

                        // 获取时间信息
                        String createTime = task.getCreateTime() != null ? task.getCreateTime() : "";
                        String updateTime = task.getUpdateTime() != null ? task.getUpdateTime() : "";
                        String completionTime = !updateTime.isEmpty() ? updateTime : createTime;

                        // 获取状态
                        String remark = task.getRemark() != null ? task.getRemark() : "";
                        String photoUrl = task.getPhotoUrl() != null ? task.getPhotoUrl() : "";

                        // 根据taskType确定模块名称
                        String moduleName = getModuleNameByTaskType(taskType);

                        // 解析检查项目
                        List<CheckItem> checkItems = parseCheckItems(task, taskType);

                        // 计算正常和异常数量
                        int normalCount = 0;
                        int abnormalCount = 0;
                        for (CheckItem item : checkItems) {
                            if (item.status == 1) {
                                normalCount++;
                            } else {
                                abnormalCount++;
                            }
                        }

                        // 确定整体状态
                        String status = abnormalCount > 0 ? "异常" : "正常";

                        // 创建模块记录
                        ModuleRecord moduleRecord = new ModuleRecord(
                                moduleName,
                                status,
                                completionTime,
                                normalCount,
                                abnormalCount);

                        // 设置详细信息
                        moduleRecord.checkItems = checkItems;
                        moduleRecord.photoUrl = photoUrl;
                        moduleRecord.remark = remark;

                        moduleRecordList.add(moduleRecord);
                        Log.d("ATG模块记录", "添加模块记录: " + moduleName + " - " + status);
                    }
                }
            } else {
                Log.w("ATG模块记录", "目标流程为空或没有任务数据");
            }
        } else {
            Log.w("ATG模块记录", "API返回的记录列表为空");
        }
    }

    /**
     * 解析检查项目
     */
    private List<CheckItem> parseCheckItems(TaskDetailDTO task, int taskType) {
        List<CheckItem> checkItems = new ArrayList<>();

        switch (taskType) {
            case 1: // 机柜检查
                checkItems.add(new CheckItem("风扇机柜通风是否正常？", task.getFanCabinet() != null ? task.getFanCabinet() : 0));
                checkItems.add(new CheckItem("各铭牌是否完整清晰？", task.getNameplate() != null ? task.getNameplate() : 0));
                checkItems.add(new CheckItem("设备安装接线是否牢固？",
                        task.getDeviceConnection() != null ? task.getDeviceConnection() : 0));
                checkItems.add(new CheckItem("机柜门挡板有无破损？",
                        task.getCabinetDoorPanel() != null ? task.getCabinetDoorPanel() : 0));
                checkItems.add(new CheckItem("连接线缆焊线通信光纤输入输出线缆的紧固状态是否正常？",
                        task.getCableFastening() != null ? task.getCableFastening() : 0));
                checkItems.add(
                        new CheckItem("检查地线防雷单元是否正常？", task.getGroundingUnit() != null ? task.getGroundingUnit() : 0));
                break;

            case 2: // 电气检查
                checkItems.add(
                        new CheckItem("电源端子排设备电源插头是否正常？", task.getElectricPlug() != null ? task.getElectricPlug() : 0));
                checkItems.add(
                        new CheckItem("测量电源电压值是否正常？", task.getVoltageValue() != null ? task.getVoltageValue() : 0));
                checkItems.add(new CheckItem("查看工作是否有无热现象？",
                        task.getOverheatingPhenomenon() != null ? task.getOverheatingPhenomenon() : 0));
                checkItems
                        .add(new CheckItem("是否检查电源风扇并除尘？", task.getElectricFan() != null ? task.getElectricFan() : 0));
                break;

            case 3: // 主机检查
                checkItems.add(new CheckItem("检查列控中心主机单元，输入输出接口，通信接口单元，维修机，LEU等指示灯显示是否正常？",
                        task.getHostLight() != null ? task.getHostLight() : 0));
                checkItems.add(new CheckItem("维修机软件是否工作正常？",
                        task.getMaintenanceSoftware() != null ? task.getMaintenanceSoftware() : 0));
                checkItems.add(new CheckItem("列控中心主机维修机等光纤是否正常？",
                        task.getFiberCommunicationStatus() != null ? task.getFiberCommunicationStatus() : 0));
                checkItems.add(new CheckItem("列控中心CTC自律机串口通信，维修机与集中检测等的网口通信状态？",
                        task.getNetworkCommunicationStatus() != null ? task.getNetworkCommunicationStatus() : 0));
                checkItems.add(new CheckItem("列控中心与联锁，与邻站列控通过安全数据网的通信状态？",
                        task.getSecurityCommunicationStatus() != null ? task.getSecurityCommunicationStatus() : 0));
                checkItems.add(new CheckItem("列控中心与LEU有源应答器的通信状态？",
                        task.getResponderCommunicationStatus() != null ? task.getResponderCommunicationStatus() : 0));
                break;

            case 4: // 网络检查
                checkItems.add(
                        new CheckItem("安全数据网交换机设备状态是否正常？", task.getSwitchLight() != null ? task.getSwitchLight() : 0));
                checkItems.add(
                        new CheckItem("两路电源指示灯是否正常？", task.getIndicatorLight() != null ? task.getIndicatorLight() : 0));
                checkItems.add(new CheckItem("光口指示灯是否正常", task.getOpticalPort() != null ? task.getOpticalPort() : 0));
                checkItems.add(
                        new CheckItem("电口指示灯是否正常", task.getElectricalLight() != null ? task.getElectricalLight() : 0));
                checkItems.add(new CheckItem("配线是否正常", task.getWiring() != null ? task.getWiring() : 0));
                break;

            case 5: // 实验检查
                checkItems.add(new CheckItem("列控中心主机重启、双套冗余试验是否正常？",
                        task.getPreparationStatus() != null ? task.getPreparationStatus() : 0));
                checkItems.add(
                        new CheckItem("核对计数器值和名称标记？", task.getCounterLabel() != null ? task.getCounterLabel() : 0));
                checkItems.add(new CheckItem("检查LEU的输出自动倒换是否正常？",
                        task.getAutomaticSwitching() != null ? task.getAutomaticSwitching() : 0));
                checkItems.add(new CheckItem("系统图像中设备的图示状态?",
                        task.getEquipmentDiagram() != null ? task.getEquipmentDiagram() : 0));
                checkItems.add(new CheckItem("设备之间连接线状态？",
                        task.getDeviceConnection() != null ? task.getDeviceConnection() : 0));
                checkItems
                        .add(new CheckItem("报警事实窗信息是否正常？", task.getAlarmWindow() != null ? task.getAlarmWindow() : 0));
                break;
        }

        return checkItems;
    }

    /**
     * 根据任务类型获取模块名称
     */
    private String getModuleNameByTaskType(int taskType) {
        switch (taskType) {
            case 1:
                return "基础外观检查";
            case 2:
                return "电源系统检查";
            case 3:
                return "通信状态检查";
            case 4:
                return "安全数据网检查";
            case 5:
                return "LEU设备检查";
            default:
                return "未知模块";
        }
    }

    private void generateModuleRecords() {
        moduleRecordList.clear();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);

        // 根据不同的巡检ID生成不同的模块记录
        if ("INSP-2024-001".equals(inspectionId)) {
            moduleRecordList.add(new ModuleRecord(
                    "基础外观检查", "正常", sdf.format(new Date(System.currentTimeMillis() - 3600000)), 6, 0));
            moduleRecordList.add(new ModuleRecord(
                    "电源系统检查", "正常", sdf.format(new Date(System.currentTimeMillis() - 3500000)), 4, 0));
            moduleRecordList.add(new ModuleRecord(
                    "通信状态检查", "正常", sdf.format(new Date(System.currentTimeMillis() - 3400000)), 5, 0));
            moduleRecordList.add(new ModuleRecord(
                    "安全数据网检查", "正常", sdf.format(new Date(System.currentTimeMillis() - 3300000)), 5, 0));
            moduleRecordList.add(new ModuleRecord(
                    "LEU设备检查", "异常", sdf.format(new Date(System.currentTimeMillis() - 3200000)), 3, 1));
        } else if ("INSP-2024-002".equals(inspectionId)) {
            moduleRecordList.add(new ModuleRecord(
                    "基础外观检查", "正常", sdf.format(new Date(System.currentTimeMillis() - 7200000)), 6, 0));
            moduleRecordList.add(new ModuleRecord(
                    "电源系统检查", "异常", sdf.format(new Date(System.currentTimeMillis() - 7100000)), 2, 2));
            moduleRecordList.add(new ModuleRecord(
                    "通信状态检查", "异常", sdf.format(new Date(System.currentTimeMillis() - 7000000)), 3, 2));
            moduleRecordList.add(new ModuleRecord(
                    "安全数据网检查", "正常", sdf.format(new Date(System.currentTimeMillis() - 6900000)), 5, 0));
            moduleRecordList.add(new ModuleRecord(
                    "LEU设备检查", "异常", sdf.format(new Date(System.currentTimeMillis() - 6800000)), 1, 3));
        } else if ("INSP-2024-003".equals(inspectionId)) {
            moduleRecordList.add(new ModuleRecord(
                    "基础外观检查", "正常", sdf.format(new Date(System.currentTimeMillis() - 86400000)), 6, 0));
            moduleRecordList.add(new ModuleRecord(
                    "电源系统检查", "正常", sdf.format(new Date(System.currentTimeMillis() - 86300000)), 4, 0));
            moduleRecordList.add(new ModuleRecord(
                    "通信状态检查", "正常", sdf.format(new Date(System.currentTimeMillis() - 86200000)), 5, 0));
            moduleRecordList.add(new ModuleRecord(
                    "安全数据网检查", "正常", sdf.format(new Date(System.currentTimeMillis() - 86100000)), 5, 0));
            moduleRecordList.add(new ModuleRecord(
                    "LEU设备检查", "正常", sdf.format(new Date(System.currentTimeMillis() - 86000000)), 4, 0));
        }
    }

    private void setupListeners() {
        backButton.setOnClickListener(v -> finish());
    }

    private void displayModuleRecords() {
        recordsContainer.removeAllViews();

        for (ModuleRecord record : moduleRecordList) {
            View recordView = createModuleRecordCard(record);
            recordsContainer.addView(recordView);
        }
    }

    private View createModuleRecordCard(ModuleRecord record) {
        // 创建卡片布局
        CardView cardView = new CardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dpToPx(12);
        cardView.setLayoutParams(cardParams);
        cardView.setCardBackgroundColor(0x0F0F0F);
        cardView.setRadius(dpToPx(12));
        cardView.setCardElevation(dpToPx(6));
        cardView.setClickable(true);
        cardView.setFocusable(true);
        cardView.setForeground(getDrawable(R.drawable.item_ripple_subtle));

        // 创建内容布局
        LinearLayout contentLayout = new LinearLayout(this);
        contentLayout.setOrientation(LinearLayout.VERTICAL);
        contentLayout.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));

        // 标题和状态行
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView titleText = new TextView(this);
        titleText.setText(record.moduleName);
        titleText.setTextColor(0xFF4FC3F7);
        titleText.setTextSize(18);
        titleText.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1);
        titleText.setLayoutParams(titleParams);

        TextView statusText = new TextView(this);
        statusText.setText(record.status);
        statusText.setTextSize(16);
        statusText.setTypeface(null, android.graphics.Typeface.BOLD);
        statusText.setPadding(dpToPx(12), dpToPx(4), dpToPx(12), dpToPx(4));
        statusText.setBackgroundResource(
                record.status.equals("正常") ? R.drawable.status_normal_bg : R.drawable.status_abnormal_bg);
        statusText.setTextColor(0xFFFFFFFF);

        titleRow.addView(titleText);
        titleRow.addView(statusText);

        // 详情文本
        TextView detailText = new TextView(this);
        detailText.setText(String.format("完成时间: %s\n检查项: %d项正常, %d项异常",
                record.completionTime, record.normalCount, record.abnormalCount));
        detailText.setTextColor(0xFFFFFFFF);
        detailText.setTextSize(16);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = dpToPx(12);
        detailText.setLayoutParams(detailParams);

        contentLayout.addView(titleRow);
        contentLayout.addView(detailText);

        // 检查项目详情
        if (record.checkItems != null && !record.checkItems.isEmpty()) {
            TextView itemsTitle = new TextView(this);
            itemsTitle.setText("检查项目详情:");
            itemsTitle.setTextColor(0xFF4FC3F7);
            itemsTitle.setTextSize(18);
            itemsTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            LinearLayout.LayoutParams titleParams2 = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            titleParams2.topMargin = dpToPx(12);
            itemsTitle.setLayoutParams(titleParams2);

            contentLayout.addView(itemsTitle);

            for (CheckItem item : record.checkItems) {
                LinearLayout itemLayout = new LinearLayout(this);
                itemLayout.setOrientation(LinearLayout.HORIZONTAL);
                itemLayout.setPadding(dpToPx(8), dpToPx(4), 0, dpToPx(4));

                TextView itemText = new TextView(this);
                itemText.setText("• " + item.itemName);
                itemText.setTextSize(16);
                itemText.setTextColor(0xFFFFFFFF);
                LinearLayout.LayoutParams itemTextParams = new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1);
                itemText.setLayoutParams(itemTextParams);
                itemLayout.addView(itemText);

                TextView itemStatus = new TextView(this);
                itemStatus.setText(item.statusText);
                itemStatus.setTextSize(16);
                itemStatus.setTextColor(item.status == 1 ? 0xFF4CAF50 : 0xFFF44336);
                itemStatus.setTypeface(null, android.graphics.Typeface.BOLD);
                itemLayout.addView(itemStatus);

                contentLayout.addView(itemLayout);
            }
        }

        // 备注信息
        if (record.remark != null && !record.remark.isEmpty()) {
            TextView remarkText = new TextView(this);
            remarkText.setText("备注: " + record.remark);
            remarkText.setTextSize(16);
            remarkText.setTextColor(0xFF80DEEA);
            LinearLayout.LayoutParams remarkParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            remarkParams.topMargin = dpToPx(8);
            remarkText.setLayoutParams(remarkParams);
            contentLayout.addView(remarkText);
        }

        // 照片信息
        if (record.photoUrl != null && !record.photoUrl.isEmpty()) {
            TextView photoTitle = new TextView(this);
            photoTitle.setText("照片:");
            photoTitle.setTextSize(16);
            photoTitle.setTextColor(0xFF4FC3F7);
            photoTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            LinearLayout.LayoutParams photoTitleParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            photoTitleParams.topMargin = dpToPx(8);
            photoTitle.setLayoutParams(photoTitleParams);
            contentLayout.addView(photoTitle);

            // 创建图片视图
            ImageView photoImageView = new ImageView(this);
            photoImageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            photoImageView.setAdjustViewBounds(true);
            photoImageView.setMaxHeight(dpToPx(200)); // 设置最大高度
            photoImageView.setMaxWidth(dpToPx(300)); // 设置最大宽度

            LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            imageParams.topMargin = dpToPx(4);
            imageParams.bottomMargin = dpToPx(8);
            photoImageView.setLayoutParams(imageParams);

            // 设置默认背景
            photoImageView.setBackgroundColor(0x0F0F0F);
            photoImageView.setPadding(dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8));

            contentLayout.addView(photoImageView);

            // 异步加载图片
            loadImageFromUrl(record.photoUrl, photoImageView);
        }
        cardView.addView(contentLayout);

        return cardView;
    }

    private void updateStatistics() {
        int total = moduleRecordList.size();
        int normal = 0;
        int abnormal = 0;

        for (ModuleRecord record : moduleRecordList) {
            if (record.status.equals("正常")) {
                normal++;
            } else {
                abnormal++;
            }
        }

        totalCountText.setText(String.valueOf(total));
        normalCountText.setText(String.valueOf(normal));
        abnormalCountText.setText(String.valueOf(abnormal));
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    // 异步加载网络图片
    private void loadImageFromUrl(String imageUrl, ImageView imageView) {
        if (imageUrl == null || imageUrl.isEmpty()) {
            return;
        }

        String finalImageUrl = normalizeImageUrl(imageUrl);

        new Thread(() -> {
            try {
                URL url = new URL(finalImageUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setDoInput(true);
                connection.connect();
                InputStream input = connection.getInputStream();
                Bitmap bitmap = BitmapFactory.decodeStream(input);

                runOnUiThread(() -> {
                    if (bitmap != null) {
                        imageView.setImageBitmap(bitmap);
                        imageView.setVisibility(View.VISIBLE);
                    } else {
                        imageView.setVisibility(View.GONE);
                    }
                });

            } catch (Exception e) {
                Log.e("图片加载", "加载图片失败: " + finalImageUrl, e);
                runOnUiThread(() -> imageView.setVisibility(View.GONE));
            }
        }).start();
    }

    private String normalizeImageUrl(String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty()) {
            return imageUrl;
        }
        if (imageUrl.contains("localhost") || imageUrl.contains("127.0.0.1")) {
            String serverIp = ServerAddressStore.getServerIp();
            String fixedUrl = imageUrl
                    .replace("localhost", serverIp)
                    .replace("127.0.0.1", serverIp);
            Log.i("图片加载", "图片地址替换: " + imageUrl + " -> " + fixedUrl);
            return fixedUrl;
        }
        return imageUrl;
    }

    // 检查项目数据类
    private static class CheckItem {
        public String itemName;
        public int status; // 1=正常, 0=异常
        public String statusText;

        public CheckItem(String itemName, int status) {
            this.itemName = itemName;
            this.status = status;
            this.statusText = status == 1 ? "正常" : "异常";
        }
    }

    // 模块记录数据类
    private static class ModuleRecord {
        public String moduleName;
        public String status;
        public String completionTime;
        public int normalCount;
        public int abnormalCount;
        public List<CheckItem> checkItems;
        public String photoUrl;
        public String remark;

        public ModuleRecord(String moduleName, String status, String completionTime,
                int normalCount, int abnormalCount) {
            this.moduleName = moduleName;
            this.status = status;
            this.completionTime = completionTime;
            this.normalCount = normalCount;
            this.abnormalCount = abnormalCount;
            this.checkItems = new ArrayList<>();
        }
    }
}
