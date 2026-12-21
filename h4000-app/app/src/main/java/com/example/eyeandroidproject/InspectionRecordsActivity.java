package com.example.eyeandroidproject;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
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
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.eyeandroidproject.API.CheckRecordService;
import com.example.eyeandroidproject.API.RetrofitClient;
import com.example.eyeandroidproject.Manager.CabinetUpdateRequest;
import com.example.eyeandroidproject.Manager.ElectricUpdateRequest;
import com.example.eyeandroidproject.Manager.ExperimentUpdateRequest;
import com.example.eyeandroidproject.Manager.HostUpdateRequest;
import com.example.eyeandroidproject.Manager.NetworkUpdateRequest;
import com.example.eyeandroidproject.Manager.UserInfoManager;
import com.example.eyeandroidproject.OV.LoginResponse;
import com.example.eyeandroidproject.OV.checkRecord.InspectionRecordDTO;
import com.example.eyeandroidproject.OV.checkRecord.InspectionProcessDTO;
import com.example.eyeandroidproject.OV.checkRecord.TaskDetailDTO;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class InspectionRecordsActivity extends BaseVoiceActivity {

    private Button backButton;
    private Button filterButton;
    private LinearLayout recordsContainer;
    private TextView totalCountText;
    private TextView normalCountText;
    private TextView abnormalCountText;

    private List<InspectionRecord> recordList = new ArrayList<>();
    private List<CompleteInspectionRecord> completeInspectionList = new ArrayList<>();
    // 保存后端返回的统计数据，避免在刷新列表后被前端二次统计覆盖
    private int apiTotalCount = 0;
    private int apiNormalCount = 0;
    private int apiAbnormalCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inspection_records);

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
        setupListeners();

        // 初始化数据进行数据请求
        UserInfoManager userInfoManager = new UserInfoManager(this);
        String token = userInfoManager.getToken();
        if (token != null && !token.isEmpty()) {
            getRecodeList(token);
        } else {
            Toast.makeText(this, "请先登录", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void initViews() {
        backButton = findViewById(R.id.backButton);
        filterButton = findViewById(R.id.filterButton);
        recordsContainer = findViewById(R.id.recordsContainer);
        totalCountText = findViewById(R.id.totalCountText);
        normalCountText = findViewById(R.id.normalCountText);
        abnormalCountText = findViewById(R.id.abnormalCountText);
    }

    private void setupListeners() {
        backButton.setOnClickListener(v -> finish());

        filterButton.setOnClickListener(v -> {
            // 刷新数据
            UserInfoManager userInfoManager = new UserInfoManager(this);
            String token = userInfoManager.getToken();
            if (token != null && !token.isEmpty()) {
                getRecodeList(token);
            } else {
                Toast.makeText(this, "请先登录", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // 获取巡检记录的数据列表
    private void getRecodeList(String token) {
        // 显示加载提示
        Toast.makeText(this, "正在加载巡检记录...", Toast.LENGTH_SHORT).show();

        CheckRecordService checkRecordService = RetrofitClient.getClient().create(CheckRecordService.class);
        checkRecordService.getCheckRecordList(token).enqueue(new Callback<LoginResponse<InspectionRecordDTO>>() {
            @Override
            public void onResponse(Call<LoginResponse<InspectionRecordDTO>> call,
                    Response<LoginResponse<InspectionRecordDTO>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    LoginResponse<InspectionRecordDTO> loginResponse = response.body();
                    // 检查状态码
                    if (loginResponse.getCode() == 200) {
                        Log.d("MAS", loginResponse.getData().toString());
                        // todo处理API返回的数据，完成三个总数的计算
                        InspectionRecordDTO data = loginResponse.getData();
                        if (data != null) {
                            // 更新统计数据
                            updateStatisticsFromAPI(data);
                            // 转换API数据为完整巡检记录
                            convertAPIDataToCompleteInspectionRecords(data);
                            // 刷新界面
                            runOnUiThread(() -> {
                                displayCompleteInspectionRecords();
                                updateStatistics();
                            });
                        }
                    } else {
                        Log.e("ATG巡检记录", "API返回错误状态码: " + loginResponse.getCode());
                        Toast.makeText(InspectionRecordsActivity.this, "获取巡检记录失败", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Log.e("ATG巡检记录", "网络请求失败");
                    Toast.makeText(InspectionRecordsActivity.this, "网络请求失败", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<LoginResponse<InspectionRecordDTO>> call, Throwable t) {
                Log.e("ATG巡检记录", "获取失败,状态码" + t.getMessage());
                Toast.makeText(InspectionRecordsActivity.this, "获取巡检记录失败: " + t.getMessage(), Toast.LENGTH_SHORT)
                        .show();
            }
        });
    }

    /**
     * 从API数据更新统计数据
     */
    private void updateStatisticsFromAPI(InspectionRecordDTO data) {
        int totalCount = 0;
        int normalCount = 0;
        int abnormalCount = 0;

        // 优先使用后端提供的统计数据
        if (data != null && data.getTotalCount() != null
                && data.getNormalCount() != null
                && data.getAbnormalCount() != null) {
            Log.d("DATA======>", String.valueOf(data));
            totalCount = data.getTotalCount();
            normalCount = data.getNormalCount();
            abnormalCount = data.getAbnormalCount();
            Log.d("ATG巡检记录", "使用后端统计数据: 总数=" + totalCount + ", 正常=" + normalCount + ", 异常=" + abnormalCount);
        } else {
            // 如果后端统计数据为null，则在前端计算
            Log.d("ATG巡检记录", "后端统计数据为null，开始前端计算");
            if (data != null && data.getInspectionRecordList() != null && !data.getInspectionRecordList().isEmpty()) {
                totalCount = data.getInspectionRecordList().size();
                for (InspectionProcessDTO processData : data.getInspectionRecordList()) {
                    if (processData != null && processData.getTaskDetailList() != null
                            && !processData.getTaskDetailList().isEmpty()) {
                        int processAbnormalCount = 0;
                        for (TaskDetailDTO task : processData.getTaskDetailList()) {
                            if (task != null) {
                                String remark = task.getRemark() != null ? task.getRemark() : "";
                                if (!"正常".equals(remark) && !"一切正常".equals(remark)) {
                                    processAbnormalCount++;
                                }
                            }
                        }
                        if (processAbnormalCount > 0) {
                            abnormalCount++;
                        } else {
                            normalCount++;
                        }
                    }
                }
            }
            Log.d("ATG巡检记录", "前端计算结果: 总数=" + totalCount + ", 正常=" + normalCount + ", 异常=" + abnormalCount);
        }

        // 记录后端统计结果，供界面展示使用
        apiTotalCount = totalCount;
        apiNormalCount = normalCount;
        apiAbnormalCount = abnormalCount;

        totalCountText.setText(String.valueOf(apiTotalCount));
        normalCountText.setText(String.valueOf(apiNormalCount));
        abnormalCountText.setText(String.valueOf(apiAbnormalCount));
    }

    /**
     * 将API数据转换为完整巡检记录
     */
    private void convertAPIDataToCompleteInspectionRecords(InspectionRecordDTO data) {
        completeInspectionList.clear();

        if (data.getInspectionRecordList() != null && !data.getInspectionRecordList().isEmpty()) {
            Log.d("ATG巡检记录", "开始解析 " + data.getInspectionRecordList().size() + " 条完整巡检流程");

            for (int i = 0; i < data.getInspectionRecordList().size(); i++) {
                // 获取一个流程的巡检记录
                InspectionProcessDTO processData = data.getInspectionRecordList().get(i);
                try {
                    Log.d("processData", String.valueOf(processData));
                    Log.d("ATG巡检记录", "解析第 " + (i + 1) + " 个完整巡检流程，包含 "
                            + (processData.getTaskDetailList() != null ? processData.getTaskDetailList().size() : 0)
                            + " 个检查任务");

                    // 解析完整巡检流程，CompleteInspectionRecord 单个巡检记录的解析流程类（参数：单个巡检记录的数据，第几个）
                    CompleteInspectionRecord completeRecord = parseCompleteInspectionRecord(processData,
                            processData.getTaskDetailList(), i + 1);
                    if (completeRecord != null) {
                        completeInspectionList.add(completeRecord);
                        Log.d("ATG巡检记录", "成功添加完整巡检流程: " + completeRecord.inspectionId);
                    }
                } catch (Exception e) {
                    Log.e("ATG巡检记录", "解析完整巡检流程失败: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        } else {
            Log.w("ATG巡检记录", "API返回的记录列表为空");
        }
    }

    /**
     * 解析单个完整巡检流程
     */
    private CompleteInspectionRecord parseCompleteInspectionRecord(InspectionProcessDTO processData,
            List<TaskDetailDTO> recordData, int index) {
        if (recordData == null || recordData.isEmpty()) {
            return null;
        }
        // 生成巡检流程ID
        String inspectionId = "INSP-" + System.currentTimeMillis() + "-" + index;
        // 获取第一个任务的时间作为开始时间，最后一个任务的时间作为结束时间
        String startTime = "未知时间";
        String endTime = "未知时间";
        String inspector = "未知巡检员";
        int normalModules = 0;
        int abnormalModules = 0;
        // 按时间排序，获取最早和最晚的时间
        String earliestTime = null;
        String latestTime = null;
        CabinetUpdateRequest cabinetUpdateRequest = new CabinetUpdateRequest();
        ElectricUpdateRequest electricUpdateRequest = new ElectricUpdateRequest();
        ExperimentUpdateRequest experimentUpdateRequest = new ExperimentUpdateRequest();
        HostUpdateRequest hostUpdateRequest = new HostUpdateRequest();
        NetworkUpdateRequest networkUpdateRequest = new NetworkUpdateRequest();

        // 遍历所有检查任务
        for (TaskDetailDTO task : recordData) {
            if (task != null) {
                // 进行信息的获取
                Integer taskType = task.getTaskType();
                // 获取公共属性数据
                Integer previousTaskId = task.getPreviousTaskId();
                String remark = task.getRemark() != null ? task.getRemark() : "";
                Integer userId = task.getUserId();
                String photoUrl = task.getPhotoUrl() != null ? task.getPhotoUrl() : "";
                Integer isDelete = task.getIsDelete();
                Integer previousTaskType = task.getPreviousTaskType();
                String createTime = task.getCreateTime() != null ? task.getCreateTime() : "";
                String updateTime = task.getUpdateTime() != null ? task.getUpdateTime() : "";

                // 根据不同类型获取不同数据并且封装为实体类
                if (taskType != null) {
                    switch (taskType) {
                        case 1:
                            System.out.println("处理机柜检查任务");
                            // 处理 CabinetTask 相关逻辑
                            Integer cabinetId = task.getCabinetId();
                            Integer fanCabinet = task.getFanCabinet() != null ? task.getFanCabinet() : 1;
                            Integer nameplate = task.getNameplate() != null ? task.getNameplate() : 1;
                            Integer deviceConnection = task.getDeviceConnection() != null ? task.getDeviceConnection()
                                    : 1;
                            Integer cabinetDoorPanel = task.getCabinetDoorPanel() != null ? task.getCabinetDoorPanel()
                                    : 1;
                            Integer cableFastening = task.getCableFastening() != null ? task.getCableFastening() : 1;
                            Integer groundingUnit = task.getGroundingUnit() != null ? task.getGroundingUnit() : 1;
                            Integer cabinetNormalNum = task.getCabinetNormalNum() != null ? task.getCabinetNormalNum()
                                    : 0;
                            Integer cabinetExceptionNum = task.getCabinetExceptionNum() != null
                                    ? task.getCabinetExceptionNum()
                                    : 0;
                            Integer cabinetIsNormal = task.getCabinetIsNormal() != null ? task.getCabinetIsNormal() : 0;

                            cabinetUpdateRequest.setCabinetId(cabinetId);
                            cabinetUpdateRequest.setFanCabinet(fanCabinet);
                            cabinetUpdateRequest.setNameplate(nameplate);
                            cabinetUpdateRequest.setDeviceConnection(deviceConnection);
                            cabinetUpdateRequest.setCabinetDoorPanel(cabinetDoorPanel);
                            cabinetUpdateRequest.setCableFastening(cableFastening);
                            cabinetUpdateRequest.setGroundingUnit(groundingUnit);

                            cabinetUpdateRequest.setCreateTime(createTime);
                            cabinetUpdateRequest.setUpdateTime(updateTime);
                            cabinetUpdateRequest.setPreviousTaskId(previousTaskId);
                            cabinetUpdateRequest.setRemark(remark);
                            cabinetUpdateRequest.setUserId(userId);
                            cabinetUpdateRequest.setPhotoUrl(photoUrl);
                            cabinetUpdateRequest.setIsDelete(isDelete);
                            cabinetUpdateRequest.setTaskType(taskType);
                            cabinetUpdateRequest.setPreviousTaskType(previousTaskType);

                            cabinetUpdateRequest.setCabinetNormalNum(cabinetNormalNum);
                            cabinetUpdateRequest.setCabinetExceptionNum(cabinetExceptionNum);
                            cabinetUpdateRequest.setCabinetIsNormal(cabinetIsNormal);

                            break;
                        case 2:
                            System.out.println("处理电气检查任务");
                            Integer electricId = task.getElectricId();
                            Integer electricPlug = task.getElectricPlug() != null ? task.getElectricPlug() : 1;
                            Integer voltageValue = task.getVoltageValue() != null ? task.getVoltageValue() : 1;
                            Integer overheatingPhenomenon = task.getOverheatingPhenomenon() != null
                                    ? task.getOverheatingPhenomenon()
                                    : 1;
                            Integer electricFan = task.getElectricFan() != null ? task.getElectricFan() : 1;
                            Integer electricNormalNum = task.getElectricNormalNum() != null
                                    ? task.getElectricNormalNum()
                                    : 0;
                            Integer electricExceptionNum = task.getElectricExceptionNum() != null
                                    ? task.getElectricExceptionNum()
                                    : 0;
                            Integer electricIsNormal = task.getElectricIsNormal() != null ? task.getElectricIsNormal()
                                    : 0;

                            electricUpdateRequest.setElectricId(electricId);
                            electricUpdateRequest.setElectricPlug(electricPlug);
                            electricUpdateRequest.setVoltageValue(voltageValue);
                            electricUpdateRequest.setOverheatingPhenomenon(overheatingPhenomenon);
                            electricUpdateRequest.setElectricFan(electricFan);
                            electricUpdateRequest.setCreateTime(createTime);
                            electricUpdateRequest.setUpdateTime(updateTime);
                            electricUpdateRequest.setPreviousTaskId(previousTaskId);
                            electricUpdateRequest.setRemark(remark);
                            electricUpdateRequest.setUserId(userId);
                            electricUpdateRequest.setPhotoUrl(photoUrl);
                            electricUpdateRequest.setIsDelete(isDelete);
                            electricUpdateRequest.setTaskType(taskType);
                            electricUpdateRequest.setPreviousTaskType(previousTaskType);
                            electricUpdateRequest.setElectricNormalNum(electricNormalNum);
                            electricUpdateRequest.setElectricExceptionNum(electricExceptionNum);
                            electricUpdateRequest.setElectricIsNormal(electricIsNormal);

                            break;
                        case 3:
                            System.out.println("处理主机检查任务");
                            // 处理 HostTask 相关逻辑
                            Integer hostId = task.getHostId();
                            Integer hostLight = task.getHostLight() != null ? task.getHostLight() : 1;
                            Integer maintenanceSoftware = task.getMaintenanceSoftware() != null
                                    ? task.getMaintenanceSoftware()
                                    : 1;
                            Integer fiberCommunicationStatus = task.getFiberCommunicationStatus() != null
                                    ? task.getFiberCommunicationStatus()
                                    : 1;
                            Integer networkCommunicationStatus = task.getNetworkCommunicationStatus() != null
                                    ? task.getNetworkCommunicationStatus()
                                    : 1;
                            Integer securityCommunicationStatus = task.getSecurityCommunicationStatus() != null
                                    ? task.getSecurityCommunicationStatus()
                                    : 1;
                            Integer responderCommunicationStatus = task.getResponderCommunicationStatus() != null
                                    ? task.getResponderCommunicationStatus()
                                    : 1;
                            Integer hostNormalNum = task.getHostNormalNum() != null ? task.getHostNormalNum() : 0;
                            Integer hostExceptionNum = task.getHostExceptionNum() != null ? task.getHostExceptionNum()
                                    : 0;
                            Integer hostIsNormal = task.getHostIsNormal() != null ? task.getHostIsNormal() : 0;

                            hostUpdateRequest.setHostId(hostId);
                            hostUpdateRequest.setHostLight(hostLight);
                            hostUpdateRequest.setMaintenanceSoftware(maintenanceSoftware);
                            hostUpdateRequest.setFiberCommunicationStatus(fiberCommunicationStatus);
                            hostUpdateRequest.setNetworkCommunicationStatus(networkCommunicationStatus);
                            hostUpdateRequest.setSecurityCommunicationStatus(securityCommunicationStatus);
                            hostUpdateRequest.setResponderCommunicationStatus(responderCommunicationStatus);
                            hostUpdateRequest.setCreateTime(createTime);
                            hostUpdateRequest.setUpdateTime(updateTime);
                            hostUpdateRequest.setPreviousTaskId(previousTaskId);
                            hostUpdateRequest.setRemark(remark);
                            hostUpdateRequest.setUserId(userId);
                            hostUpdateRequest.setPhotoUrl(photoUrl);
                            hostUpdateRequest.setIsDelete(isDelete);
                            hostUpdateRequest.setTaskType(taskType);
                            hostUpdateRequest.setPreviousTaskType(previousTaskType);

                            hostUpdateRequest.setHostNormalNum(hostNormalNum);
                            hostUpdateRequest.setHostExceptionNum(hostExceptionNum);
                            hostUpdateRequest.setHostIsNormal(hostIsNormal);

                            break;
                        case 4:
                            System.out.println("处理网络检查任务");
                            // 处理 NetworkTask 相关逻辑
                            Integer networkId = task.getNetworkId();
                            Integer switchLight = task.getSwitchLight() != null ? task.getSwitchLight() : 1;
                            Integer indicatorLight = task.getIndicatorLight() != null ? task.getIndicatorLight() : 1;
                            Integer opticalPort = task.getOpticalPort() != null ? task.getOpticalPort() : 1;
                            Integer electricalLight = task.getElectricalLight() != null ? task.getElectricalLight() : 1;
                            Integer wiring = task.getWiring() != null ? task.getWiring() : 1;
                            Integer networkNormalNum = task.getNetworkNormalNum() != null ? task.getNetworkNormalNum()
                                    : 0;
                            Integer networkExceptionNum = task.getNetworkExceptionNum() != null
                                    ? task.getNetworkExceptionNum()
                                    : 0;
                            Integer networkIsNormal = task.getNetworkIsNormal() != null ? task.getNetworkIsNormal() : 0;

                            networkUpdateRequest.setNetworkId(networkId);
                            networkUpdateRequest.setSwitchLight(switchLight);
                            networkUpdateRequest.setIndicatorLight(indicatorLight);
                            networkUpdateRequest.setOpticalPort(opticalPort);
                            networkUpdateRequest.setElectricalLight(electricalLight);
                            networkUpdateRequest.setWiring(wiring);
                            networkUpdateRequest.setCreateTime(createTime);
                            networkUpdateRequest.setUpdateTime(updateTime);
                            networkUpdateRequest.setPreviousTaskId(previousTaskId);
                            networkUpdateRequest.setRemark(remark);
                            networkUpdateRequest.setUserId(userId);
                            networkUpdateRequest.setPhotoUrl(photoUrl);
                            networkUpdateRequest.setIsDelete(isDelete);
                            networkUpdateRequest.setTaskType(taskType);
                            networkUpdateRequest.setPreviousTaskType(previousTaskType);

                            networkUpdateRequest.setNetworkNormalNum(networkNormalNum);
                            networkUpdateRequest.setNetworkExceptionNum(networkExceptionNum);
                            networkUpdateRequest.setNetworkIsNormal(networkIsNormal);
                            break;
                        case 5:
                            System.out.println("处理实验检查任务");
                            // 处理 ExperimentTask 相关逻辑
                            Integer experimentId = task.getExperimentId();
                            Integer preparationStatus = task.getPreparationStatus() != null
                                    ? task.getPreparationStatus()
                                    : 1;
                            Integer counterLabel = task.getCounterLabel() != null ? task.getCounterLabel() : 1;
                            Integer automaticSwitching = task.getAutomaticSwitching() != null
                                    ? task.getAutomaticSwitching()
                                    : 1;
                            Integer equipmentDiagram = task.getEquipmentDiagram() != null ? task.getEquipmentDiagram()
                                    : 1;
                            deviceConnection = task.getDeviceConnection() != null ? task.getDeviceConnection() : 1;
                            Integer alarmWindow = task.getAlarmWindow() != null ? task.getAlarmWindow() : 1;
                            Integer experimentNormalNum = task.getExperimentNormalNum() != null
                                    ? task.getExperimentNormalNum()
                                    : 0;
                            Integer experimentExceptionNum = task.getExperimentExceptionNum() != null
                                    ? task.getExperimentExceptionNum()
                                    : 0;
                            Integer experimentIsNormal = task.getExperimentIsNormal() != null
                                    ? task.getExperimentIsNormal()
                                    : 0;

                            experimentUpdateRequest.setExperimentId(experimentId);
                            experimentUpdateRequest.setPreparationStatus(preparationStatus);
                            experimentUpdateRequest.setCounterLabel(counterLabel);
                            experimentUpdateRequest.setAutomaticSwitching(automaticSwitching);
                            experimentUpdateRequest.setEquipmentDiagram(equipmentDiagram);
                            experimentUpdateRequest.setDeviceConnection(deviceConnection);
                            experimentUpdateRequest.setAlarmWindow(alarmWindow);
                            experimentUpdateRequest.setCreateTime(createTime);
                            experimentUpdateRequest.setUpdateTime(updateTime);
                            experimentUpdateRequest.setPreviousTaskId(previousTaskId);
                            experimentUpdateRequest.setRemark(remark);
                            experimentUpdateRequest.setUserId(userId);
                            experimentUpdateRequest.setPhotoUrl(photoUrl);
                            experimentUpdateRequest.setIsDelete(isDelete);
                            experimentUpdateRequest.setTaskType(taskType);
                            experimentUpdateRequest.setPreviousTaskType(previousTaskType);

                            experimentUpdateRequest.setExperimentNormalNum(experimentNormalNum);
                            experimentUpdateRequest.setExperimentExceptionNum(experimentExceptionNum);
                            experimentUpdateRequest.setExperimentIsNormal(experimentIsNormal);

                            break;
                        default:
                            System.out.println("未知的任务类型: " + taskType);
                            break;
                    }
                } else {
                    Log.e("TAG", "taskType未获取成功");
                }

                // 获取时间信息
                String taskTime = !updateTime.isEmpty() ? updateTime : createTime;
                // 记录最早和最晚时间
                if (!taskTime.isEmpty()) {
                    if (earliestTime == null || taskTime.compareTo(earliestTime) < 0) {
                        earliestTime = taskTime;
                    }
                    if (latestTime == null || taskTime.compareTo(latestTime) > 0) {
                        latestTime = taskTime;
                    }
                }

                // 获取用户ID作为巡检员
                if (userId != null && inspector.equals("未知巡检员")) {
                    UserInfoManager userInfoManager = new UserInfoManager(this);
                    inspector = userInfoManager.getUserName();
                }

                normalModules = processData.getNormalTaskCount();
                abnormalModules = processData.getAbnormalTaskCount();
                // // 根据remark判断状态
                // if ("正常".equals(remark) || "一切正常".equals(remark)) {
                // normalModules++;
                // } else {
                // abnormalModules++;
                // }

            }
        }

        // 设置开始和结束时间
        if (earliestTime != null) {
            startTime = earliestTime;
        }
        if (latestTime != null) {
            endTime = latestTime;
        }

        // 确定整体状态
        String overallStatus = abnormalModules > 0 ? "异常" : "正常";
        int totalModules = recordData.size();
        int completedModules = totalModules;

        // 创建完整巡检记录
        CompleteInspectionRecord record = new CompleteInspectionRecord(
                inspectionId,
                inspector,
                startTime,
                endTime,
                overallStatus,
                totalModules,
                completedModules,
                normalModules,
                abnormalModules);

        // 添加各个检查任务的模块记录
        addModuleRecordsFromAPI(record, recordData);
        return record;
    }

    /**
     * 从API数据添加模块记录
     */
    private void addModuleRecordsFromAPI(CompleteInspectionRecord record, List<TaskDetailDTO> recordData) {
        try {
            // 按taskType排序，确保模块按正确顺序显示
            List<TaskDetailDTO> sortedTasks = new ArrayList<>(recordData);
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

            // 根据taskType确定模块名称和状态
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
                    String status = ("正常".equals(remark) || "一切正常".equals(remark)) ? "正常" : "异常";

                    // 根据taskType确定模块名称
                    String moduleName = getModuleNameByTaskType(taskType);

                    // 计算检查项数量（根据任务类型）
                    int checkItemCount = 0;
                    switch (taskType) {
                        case 1: // 机柜
                            checkItemCount = 6; // fanCabinet, nameplate, deviceConnection, cabinetDoorPanel,
                                                // cableFastening, groundingUnit
                            break;
                        case 2: // 电气
                            checkItemCount = 4; // electricPlug, voltageValue, overheatingPhenomenon, electricFan
                            break;
                        case 3: // 主机
                            checkItemCount = 6; // hostLight, maintenanceSoftware, fiberCommunicationStatus,
                                                // networkCommunicationStatus, securityCommunicationStatus,
                                                // responderCommunicationStatus
                            break;
                        case 4: // 网络
                            checkItemCount = 5; // switchLight, indicatorLight, opticalPort, electricalLight, wiring
                            break;
                        case 5: // 实验
                            checkItemCount = 6; // preparationStatus, counterLabel, automaticSwitching,
                                                // equipmentDiagram, deviceConnection, alarmWindow
                            break;
                    }

                    // 创建模块记录
                    ModuleRecord moduleRecord = new ModuleRecord(
                            moduleName,
                            status,
                            completionTime,
                            checkItemCount,
                            0 // abnormalCount暂时设为0
                    );

                    record.moduleRecords.add(moduleRecord);
                    Log.d("ATG巡检记录", "添加模块记录: " + moduleName + " - " + status + " (检查项: " + checkItemCount + ")");
                }
            }
        } catch (Exception e) {
            Log.e("ATG巡检记录", "解析模块数据失败: " + e.getMessage());
            e.printStackTrace();
        }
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

    /**
     * 添加默认模块记录
     */
    private void addDefaultModuleRecords(CompleteInspectionRecord record) {
        String[] moduleNames = { "基础外观检查", "电源系统检查", "通信状态检查", "安全数据网检查", "LEU设备检查" };

        for (String moduleName : moduleNames) {
            ModuleRecord moduleRecord = new ModuleRecord(
                    moduleName,
                    "正常",
                    record.startTime,
                    5,
                    0);
            record.moduleRecords.add(moduleRecord);
            record.normalModules++;
        }
    }

    private void displayCompleteInspectionRecords() {
        recordsContainer.removeAllViews();

        for (CompleteInspectionRecord record : completeInspectionList) {
            View recordView = createCompleteInspectionCard(record);
            recordsContainer.addView(recordView);
        }
    }

    private View createCompleteInspectionCard(CompleteInspectionRecord record) {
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
        cardView.setForeground(getDrawable(R.drawable.item_ripple));
        cardView.setOnClickListener(v -> {
            // 启动模块详情页面
            Intent intent = new Intent(this, ModuleRecordsActivity.class);
            intent.putExtra("inspectionId", record.inspectionId);
            intent.putExtra("inspector", record.inspector);
            intent.putExtra("startTime", record.startTime);
            intent.putExtra("endTime", record.endTime);
            intent.putExtra("overallStatus", record.overallStatus);
            startActivity(intent);
        });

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
        titleText.setText("完整巡检流程 - " + record.inspectionId);
        titleText.setTextColor(0xFF4FC3F7);
        titleText.setTextSize(18);
        titleText.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1);
        titleText.setLayoutParams(titleParams);

        TextView statusText = new TextView(this);
        statusText.setText(record.overallStatus);
        statusText.setTextSize(16);
        statusText.setTypeface(null, android.graphics.Typeface.BOLD);
        statusText.setPadding(dpToPx(12), dpToPx(4), dpToPx(12), dpToPx(4));
        statusText.setBackgroundResource(
                record.overallStatus.equals("正常") ? R.drawable.status_normal_bg : R.drawable.status_abnormal_bg);
        statusText.setTextColor(0xFFFFFFFF);

        titleRow.addView(titleText);
        titleRow.addView(statusText);

        // 详情文本
        TextView detailText = new TextView(this);
        detailText.setText(String.format("巡检员: %s\n开始时间: %s\n结束时间: %s\n完成模块: %d/%d\n正常模块: %d, 异常模块: %d",
                record.inspector, record.startTime, record.endTime,
                record.completedModules, record.totalModules,
                record.normalModules, record.abnormalModules));
        detailText.setTextColor(0xFFFFFFFF);
        detailText.setTextSize(16);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = dpToPx(12);
        detailText.setLayoutParams(detailParams);

        // 查看详情按钮
        Button viewButton = new Button(this);
        viewButton.setText("查看模块详情");
        viewButton.setTextSize(18);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            viewButton.setBackgroundColor(0xFF4FC3F7);
        }
        viewButton.setTextColor(0xFF000000);
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        btnParams.topMargin = dpToPx(12);
        btnParams.gravity = android.view.Gravity.END;
        viewButton.setLayoutParams(btnParams);
        viewButton.setOnClickListener(v -> {
            // 启动模块详情页面
            Intent intent = new Intent(this, ModuleRecordsActivity.class);
            intent.putExtra("inspectionId", record.inspectionId);
            intent.putExtra("inspector", record.inspector);
            intent.putExtra("startTime", record.startTime);
            intent.putExtra("endTime", record.endTime);
            intent.putExtra("overallStatus", record.overallStatus);
            startActivity(intent);
        });

        contentLayout.addView(titleRow);
        contentLayout.addView(detailText);
        contentLayout.addView(viewButton);
        cardView.addView(contentLayout);

        return cardView;
    }

    private void updateStatistics() {
        // 统计显示优先沿用后端返回的数据，避免被前端按流程状态二次覆盖
        totalCountText.setText(String.valueOf(apiTotalCount));
        normalCountText.setText(String.valueOf(apiNormalCount));
        abnormalCountText.setText(String.valueOf(apiAbnormalCount));
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    // 完整巡检流程记录数据类
    private static class CompleteInspectionRecord {
        public String inspectionId;
        public String inspector;
        public String startTime;
        public String endTime;
        public String overallStatus;
        public int totalModules;
        public int completedModules;
        public int normalModules;
        public int abnormalModules;
        public List<ModuleRecord> moduleRecords;

        public CompleteInspectionRecord(String inspectionId, String inspector, String startTime,
                String endTime, String overallStatus, int totalModules,
                int completedModules, int normalModules, int abnormalModules) {
            this.inspectionId = inspectionId;
            this.inspector = inspector;
            this.startTime = startTime;
            this.endTime = endTime;
            this.overallStatus = overallStatus;
            this.totalModules = totalModules;
            this.completedModules = completedModules;
            this.normalModules = normalModules;
            this.abnormalModules = abnormalModules;
            this.moduleRecords = new ArrayList<>();
        }
    }

    // 模块记录数据类
    private static class ModuleRecord {
        public String moduleName;
        public String status;
        public String completionTime;
        public int normalCount;
        public int abnormalCount;

        public ModuleRecord(String moduleName, String status, String completionTime,
                int normalCount, int abnormalCount) {
            this.moduleName = moduleName;
            this.status = status;
            this.completionTime = completionTime;
            this.normalCount = normalCount;
            this.abnormalCount = abnormalCount;
        }
    }

    // 巡检记录数据类
    private static class InspectionRecord {
        String checkType;
        String inspector;
        String time;
        String status;
        int normalCount;
        int abnormalCount;

        InspectionRecord(String checkType, String inspector, String time,
                String status, int normalCount, int abnormalCount) {
            this.checkType = checkType;
            this.inspector = inspector;
            this.time = time;
            this.status = status;
            this.normalCount = normalCount;
            this.abnormalCount = abnormalCount;
        }
    }

    @Override protected boolean handleExtraCommand(String cmd) {
        if ("刷新".equals(cmd) || "筛选".equals(cmd)) return press(filterButton);
        int index = com.example.eyeandroidproject.Utils.VoiceCommands.itemIndex(cmd);
        if ("查看模块详情".equals(cmd) && recordsContainer.getChildCount() == 1) index = 0;
        return index >= 0 && index < recordsContainer.getChildCount() && press(recordsContainer.getChildAt(index));
    }
}
