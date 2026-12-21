package com.example.eyeandroidproject.PatroExamine;

import com.example.eyeandroidproject.API.CabinetApiService;
import com.example.eyeandroidproject.BaseVoiceActivity;
import com.example.eyeandroidproject.CallActivity;
import com.example.eyeandroidproject.HomeActivity;
import com.example.eyeandroidproject.InspectionRecordsActivity;
import com.example.eyeandroidproject.LoginActivity;
import com.example.eyeandroidproject.StaticGuideActivity;
import com.example.eyeandroidproject.Manager.UserInfoManager;
import com.example.eyeandroidproject.Manager.CabinetUpdateRequest;
import com.example.eyeandroidproject.API.ElectricApiService;
import com.example.eyeandroidproject.API.RetrofitClient;
import com.example.eyeandroidproject.Manager.ElectricUpdateRequest;
import com.example.eyeandroidproject.Manager.HostUpdateRequest;
import com.example.eyeandroidproject.API.HostApiService;
import com.example.eyeandroidproject.Manager.NetworkUpdateRequest;
import com.example.eyeandroidproject.API.NetworkApiService;
import com.example.eyeandroidproject.Manager.ExperimentUpdateRequest;
import com.example.eyeandroidproject.API.ExperimentApiService;
import com.example.eyeandroidproject.API.FileUploadService;
import com.example.eyeandroidproject.OV.LoginResponse;
import com.example.eyeandroidproject.component.VoicePrintDialog;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.example.eyeandroidproject.OV.ImageInfo;

import okhttp3.MediaType;
import okhttp3.RequestBody;

import android.annotation.SuppressLint;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import java.io.IOException;
import java.math.BigInteger;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.example.eyeandroidproject.R;
import android.content.SharedPreferences;
import android.content.Context;
import android.Manifest;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.KeyEvent;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import java.util.ArrayList;
import java.util.List;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;

import android.graphics.ImageFormat;
import android.graphics.YuvImage;
import android.graphics.Rect;
import java.io.ByteArrayOutputStream;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import com.example.eyeandroidproject.Utils.AudioPlayHelper;
import com.example.eyeandroidproject.Utils.ServerAddressStore;
import com.example.eyeandroidproject.Utils.VoiceCommands;
import com.example.eyeandroidproject.view.DetectionOverlayView;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.io.File;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Environment;

import okhttp3.MultipartBody;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class CheckActivityBase extends BaseVoiceActivity {
    private static final int CAMERA_PERMISSION_REQUEST_CODE = 100;
    private static final int STORAGE_PERMISSION_REQUEST_CODE = 101;

    // SharedPreferences相关常量，轻量存储
    private String PREFS_NAME = "CheckActivityBasePrefs";
    private static final String KEY_IMAGE_COUNT = "image_count";
    private static final String KEY_IMAGE_URL_PREFIX = "image_url_";
    private static final String KEY_IMAGE_TIME_PREFIX = "image_time_";

    private ProcessCameraProvider cameraProvider;
    private ImageCapture imageCapture;
    private ImageAnalysis imageAnalysis;
    private File photoFile;

    // 视频流检测相关
    private Handler detectionHandler;
    private boolean isDetecting = false;
    private boolean isCameraPreviewVisible = false;
    private long lastDetectionTime = 0;
    private static final long DETECTION_INTERVAL = 2000; // 每2秒检测一次
    private static final int DETECTION_API_PORT = 8888;
    private static final String DETECTION_API_PATH = "/upload";
    private Button backButton;
    private Button confirmButton;
    private Button prevPageButton;
    private Button nextPageButton;
    private Button scanButton;
    private Button scanNormalButton;
    private Button scanAbnormalButton;
    private Button scanContinueButton;
    private Button scanBackButton;
    private Button cameraButton;
    private Button recognitionButton, distanceButton, calibrationButton;
    private OpticalProfiles opticalProfiles;
    private PatrolRecognitionPreview patrolRecognition;
    private boolean recognitionMode;
    private int cameraPreviewGeneration;
    private Button voiceRemarkButton;
    private Button videoCallButton;
    private Button guideButton;
    private LinearLayout container;
    private View scanOverlay;
    private LinearLayout scanResultPanel;
    // 图片预览相关组件
    private FrameLayout cameraPreviewOverlay;
    private FrameLayout cameraPreviewBottom;
    private PreviewView cameraPreview;
    private Button cameraPreviewCancelButton;
    private Button cameraPreviewTakeButton;
    private FrameLayout imagePreviewOverlay;
    private ImageView previewImageView;
    private Button previewRetakeButton;
    private Button previewConfirmButton;
    private Button previewCancelButton;
    private TextView itemName;
    private TextView itemCode;
    private TextView itemLocation;
    // 每个页面的标题
    private TextView titleText;
    private ScrollView optionsScroll;
    private LinearLayout bottomButtonsRow;
    private View controlPanel;
    private RelativeLayout.LayoutParams originalControlPanelLayoutParams;
    // 语音标注备注
    private String voiceRemark = "";
    private boolean isScanMode = false;
    private int currentScanSelectedIndex = 0; // 0=正常,1=异常
    // 从指导书/通话返回后，保持相机预览隐藏
    private boolean shouldKeepCameraHiddenOnResume = false;
    Map<Integer, String[]> questionList = new HashMap<>();
    private String[] questions;
    private List<RadioGroup> allRadioGroups = new ArrayList<>(); // 存储所有的RadioGroup
    private int currentRowIndex = 0; // 当前活动行的索引
    private int currentSelectedButtonIndex = 0; // 当前选中按钮索引
    private List<TextView> questionTextViews = new ArrayList<>(); // 存储所有问题TextView
    // 按钮点击状态
    private boolean isConfirmClicked = false;
    // 记录通过Enter键确认选中的行索引集合
    private Set<Integer> confirmedRowIndices = new HashSet<>();

    // 单个问题模式相关变量
    private int currentQuestionIndex = 0; // 当前问题索引
    private int totalQuestions = 0; // 总问题数
    private Map<Integer, Integer> groupStartIndices = new HashMap<>(); // 记录每个问题组的起始索引
    private List<String> allQuestions = new ArrayList<>(); // 存储所有问题（扁平结构）

    private List<String> allQuestionCode = new ArrayList<>(List.of("fanCabinet", "nameplate", "deviceConnection",
            "cabinetDoorPanel", "cableFastening", "groundingUnit", "powerTerminal", "voltageMeasurement",
            "heatPhenomenon", "fanDustRemoval", "hostLight", "maintenanceSoftware", "fiberCommunicationStatus",
            "networkCommunicationStatus",
            "securityCommunicationStatus", "responderCommunicationStatus", "switchStatus", "powerIndicator",
            "opticalPortIndicator",
            "electricalPortIndicator", "wiringStatus", "redundancyTest", "counterValue", "outputAutoSwitch",
            "deviceStatus", "connectionLineStatus", "alarmInfo"));
    private List<String> groupTitles = new ArrayList<>(); // 存储每个问题对应的组标题
    // 组预览模式相关变量
    private boolean isGroupPreviewMode = false; // 是否在组预览模式
    private int previewGroupId = -1; // 当前预览的组ID
    private boolean isLastGroup = false; // 是否是最后一组
    // 答案会话控制
    private static final String STATE_KEY_SESSION_ID = "check_activity_session_id";
    private final boolean enableHistoryPrefill = false;
    private String currentSessionId;
    private PatrolStore flowStore;
    private JsonObject flowBook;
    private SharedPreferences flowTask;
    private Button switchFlow;
    private boolean submittingFlow;
    private int uploadsInProgress;
    private android.app.AlertDialog switchDialog;
    private TextToSpeech flowSpeech;
    private boolean speechReady;

    private void loadFlowQuestions() {
        questionList.clear();
        String last = null;
        int group = 0;
        java.util.ArrayList<String> entries = new java.util.ArrayList<>();
        for (com.google.gson.JsonElement element : flowBook.getAsJsonArray("q")) {
            JsonObject row = element.getAsJsonObject();
            String title = row.get("g").getAsString();
            if (!title.equals(last)) {
                if (group > 0) questionList.put(group, entries.toArray(new String[0]));
                entries.clear();
                entries.add(title);
                last = title;
                group++;
            }
            entries.add(row.get("q").getAsString());
        }
        questionList.put(group, entries.toArray(new String[0]));
    }

    private void stopPrompt() {
        promptPending = false;
        if (flowSpeech != null) flowSpeech.stop();
        if (audioPlayHelper != null) audioPlayHelper.stop();
    }

    private void playPrompt() {
        if (allQuestions.isEmpty() || isFinishing() || isDestroyed() || isPreviewMode) return;
        if (!hasWindowFocus()) {
            promptPending = true;
            return;
        }
        stopPrompt();
        if (isGroupPreviewMode) {
            String[] counts = {"no_error","error_one","error_two","error_three","error_four","error_five","error_six"};
            if (summaryErrors < counts.length) audioPlayHelper.playAudio(counts[summaryErrors]);
            else speakOrFallback("本组有" + summaryErrors + "项异常", R.raw.patrol_prompt_summary);
            return;
        }
        if (flowBook == null) {
            audioPlayHelper.playAudio(allQuestionCode.get(currentQuestionIndex));
            return;
        }
        String question = allQuestions.get(currentQuestionIndex);
        int clip = com.example.eyeandroidproject.Utils.PatrolPrompts.forQuestion(question);
        if (clip != 0) audioPlayHelper.playResource(clip);
        else speakOrFallback(question, R.raw.patrol_prompt_updated);
    }

    private void speakOrFallback(String text, int fallback) {
        if (!speechReady || flowSpeech == null ||
                flowSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null, "flowQuestion") == TextToSpeech.ERROR) {
            audioPlayHelper.playResource(fallback);
        }
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus && promptPending) playPrompt();
    }

    private void switchTask() {
        if (submittingFlow || uploadsInProgress > 0) {
            showToast("正在保存，请稍后再切换");
            return;
        }
        if(switchDialog!=null && switchDialog.isShowing())return;
        switchDialog = PatrolHub.confirmAction(this, "切换巡检流程？",
                PatrolStore.label(flowBook) + " · 第 " + currentPage + " 题\n切换后将清除本次未提交的进度。",
                "确认切换", this::finish);
    }

    private void sendFlowRecord() {
        if (submittingFlow) return;
        if (uploadsInProgress > 0) {showToast("请等待照片上传完成");return;}
        JsonObject payload = new JsonObject();
        payload.addProperty("id", flowBook.get("id").getAsString());
        payload.addProperty("version",flowBook.get("version").getAsInt());
        payload.addProperty("taskId", currentSessionId);
        com.google.gson.JsonArray answers = new com.google.gson.JsonArray();
        JsonObject remarks = new JsonObject(), photos = new JsonObject();
        for (int i=1;i<=totalQuestions;i++) {
            JsonObject a=getLocalAnswer(i);
            if (a==null || !a.has("result")) {showToast("请先完成第 "+i+" 题");return;}
            answers.add(a.get("result").getAsInt());
            if (flowTask.contains("photos."+i))
                photos.add(String.valueOf(i),JsonParser.parseString(flowTask.getString("photos."+i,"[]")));
        }
        for(int i=1;i<=questionList.size();i++){
            String text=flowTask.getString("note."+i,"").trim();
            if(!text.isEmpty())remarks.addProperty(String.valueOf(i),text);
        }
        payload.add("answers",answers);
        payload.add("remarks",remarks);
        payload.add("photos",photos);
        submittingFlow=true;
        flowStore.api.submit(flowStore.user.getToken(),payload).enqueue(new PatrolStore.Handler(){
            void success(com.google.gson.JsonElement result) {
                discardProgress();
                if (!isFinishing() && !isDestroyed()) handleLastGroupSubmissionSuccess();
            }
            void failed(String reason) {
                submittingFlow=false;
                if (!isFinishing() && !isDestroyed()) showToast(reason+"，请在退出前重试");
            }
        });
    }

    // 语言播放控件
    private AudioPlayHelper audioPlayHelper;

    // 检测状态提示栏
    private LinearLayout detectionStatusBar;
    private TextView detectionStatusIcon;
    private TextView detectionStatusText;

    // YOLO检测框叠加层
    private DetectionOverlayView detectionOverlay;

    private VoicePrintDialog remarkDialog;
    private AlertDialog finalDialog;
    private boolean captureReady;
    private boolean capturePending;
    private int summaryErrors;
    private boolean promptPending;

    // AR偏移量（dp值，可通过语音或设置调整）
    private float arOffsetDp = 20f;

    // 最后一次旋钮操作时间（用于抑制语音误触发）
    private long lastKnobActionTime = 0;

    // 语音合成控件
    // private TextToSpeech tts;
    // TTS 初始化成功标志
    // private boolean isTtsReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 启用 EdgeToEdge 沉浸式体验：内容占据整个屏幕，视觉上更震撼
        EdgeToEdge.enable(this);

        // 设置窗口背景为透明
        getWindow()
                .setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));

        // 设置状态栏透明 Android 5.0（API 21，代号 LOLLIPOP）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        }
        // 设置状态栏文字为深色 Android 6.0（API 23，代号 Marshmallow）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                    .setAppearanceLightStatusBars(true);
        }
        // 初始化音频控件
        // 初始化语音合成控件
        // tts = new TextToSpeech(this, status -> {
        // if (status == TextToSpeech.SUCCESS) {
        // tts.setLanguage(Locale.CHINESE);
        // isTtsReady = true;
        // } else {
        // Log.e("CheckActivityBase", "TTS init failed, status=" + status);
        // }
        // });
        // 初始化音频控件
        // 初始化音频播放助手（初始化）
        audioPlayHelper = new AudioPlayHelper(this);
        // 创建会话id,清除历史缓存
        String task = getIntent().getStringExtra("task");
        if (task != null) {
            flowStore = new PatrolStore(this);
            PREFS_NAME = flowStore.taskName(task);
            flowTask = flowStore.prefs(PREFS_NAME);
            String snapshot=flowTask.getString("book",null);
            if(snapshot==null){finish();return;}
            flowBook = PatrolStore.parse(snapshot);
            currentSessionId = task;
            flowSpeech = new TextToSpeech(this,status->runOnUiThread(()->{
                if (status==TextToSpeech.SUCCESS && flowSpeech!=null && !isDestroyed()) {
                    speechReady=flowSpeech.setLanguage(java.util.Locale.CHINA)>=0;

                }
            }));
        } else initAnswerSession(savedInstanceState);
        // 设置ui界面
        setupUI();
        // 初始化控件为实例对象
        initViews();
        // 摄像头相关
        // 初始化摄像头并启动视频流检测
        initializeCamera();

        // 初始化检测处理器
        detectionHandler = new Handler(Looper.getMainLooper());
        // 数据展示前先确保后台摄像头检测启动
        startCamera();
        // 数据展示
        if (flowBook != null) {
            switchFlow=findViewById(R.id.switchFlow);
            switchFlow.setVisibility(View.VISIBLE);
            switchFlow.setOnClickListener(v->switchTask());
        }
        loadQuestionData();
        setupButtonListeners();

        findViewById(R.id.backButton).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(CheckActivityBase.this, HomeActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                // 清除所有保存的API响应数据
                clearAllApiResponseData();
                // 清空本地SharedPreferences中的所有图片文件信息
                clearAllLocalImageInfo();
                // 结束当前巡检页面，保持返回栈干净
                finish();
            }
        });

        // 启动持续语音监听
        initVoiceRecognition();
    }

    /**
     * 初始化持续语音识别（语音实例由 BaseVoiceActivity 统一管理，这里只做初始化触发）
     */
    private void initVoiceRecognition() {
        // BaseVoiceActivity.onResume 会自动创建 VoiceRecognitionHelper
        // CheckActivityBase 只需覆写 handleExtraCommand 处理巡检专属指令
        Log.i("CheckActivityBase", "语音指令处理已就绪（由 BaseVoiceActivity 统一管理）");
    }

    @Override protected boolean useCameraVoiceService() { return true; }

    // Overlay buttons take precedence over commands on the page behind them.
    @Override protected void handleVoiceCommand(String text) {
        String cmd = normalizeVoiceCommand(text);
        if (cmd.isEmpty()) return;
        if (remarkDialog != null && remarkDialog.isShowing()) {
            remarkDialog.onSpeech(text, cmd);
            return;
        }
        if (switchDialog != null && switchDialog.isShowing()) {
            if (cmd.equals("确认切换") || cmd.equals("确认")) press(switchDialog.getButton(-1));
            else if (cmd.equals("取消切换") || cmd.equals("取消") || cmd.equals("返回")) press(switchDialog.getButton(-2));
            return;
        }
        if (finalDialog != null && finalDialog.isShowing()) {
            if (cmd.equals("确认提交") || cmd.equals("确认")) press(finalDialog.getButton(-1));
            else if (cmd.equals("取消提交") || cmd.equals("取消") || cmd.equals("返回")) press(finalDialog.getButton(-2));
            return;
        }
        if (!hasWindowFocus() || submittingFlow) return;
        if (isPreviewMode) {
            switch (cmd) {
                case "重拍": case "重新拍照": press(previewRetakeButton); break;
                case "确认": case "确认照片": case "确认上传": press(previewConfirmButton); break;
                case "取消": case "返回": press(previewCancelButton); break;
            }
            return;
        }
        if (isCameraPreviewVisible && !recognitionMode) {
            switch (cmd) {
                case "拍照": case "照相": case "快门": press(cameraPreviewTakeButton); break;
                case "返回": case "取消": case "关闭相机": press(cameraPreviewCancelButton); break;
            }
            return;
        }
        if (isScanMode && scanResultPanel.isShown()) {
            switch (cmd) {
                case "正常": press(scanNormalButton); break;
                case "异常": case "不正常": press(scanAbnormalButton); break;
                case "继续扫描": press(scanContinueButton); break;
                case "返回": press(scanBackButton); break;
            }
            return;
        }
        VoiceCommands.Answer answer = VoiceCommands.answer(cmd);
        if (answer != VoiceCommands.Answer.NONE) {
            // Never let a question ending in “正常” answer itself.
            if (audioPlayHelper.isPlaying() || (flowSpeech != null && flowSpeech.isSpeaking())) return;
            if (!isGroupPreviewMode && allRadioGroups.size() == 1) {
                RadioGroup group = allRadioGroups.get(0);
                int index = answer == VoiceCommands.Answer.NORMAL ? 0 : 1;
                if (group.isEnabled() && press(group.getChildAt(index))) {
                    Log.i("CheckActivityBase", "语音选择: " + answer);
                }
            }
            return;
        }
        switch (cmd) {
            case "重播": case "重听": case "再读一遍": playPrompt(); break;
            case "停止播报": case "停止朗读": stopPrompt(); break;
            case "返回": onBackPressed(); break;
            case "首页": case "主页": press(findViewById(R.id.backButton)); break;
            case "指导书": case "手册": case "指南": press(guideButton); break;
            case "通话": case "呼叫": press(videoCallButton); break;
            case "切换流程": case "切换": press(switchFlow); break;
            case "识别": case "开启识别": if (!recognitionMode) press(recognitionButton); break;
            case "关闭识别": case "停止识别": if (recognitionMode) press(recognitionButton); break;
            case "视野标定": case "重新标定": press(calibrationButton); break;
            case "距离": case "切换距离": press(distanceButton); break;
            case "近距离": if (distanceButton.isShown()) setOpticalDistance(60); break;
            case "标准距离": if (distanceButton.isShown()) setOpticalDistance(100); break;
            case "远距离": if (distanceButton.isShown()) setOpticalDistance(200); break;
            case "上一步": case "上一页": press(prevPageButton); break;
            case "下一步": case "下一页": case "继续": press(nextPageButton); break;
            case "相机": case "打开相机": case "拍照": case "照相": press(cameraButton); break;
            case "备注": case "标注": press(voiceRemarkButton); break;
            case "确认": case "确定": case "提交": case "完成":
                press(isGroupPreviewMode ? confirmButton : nextPageButton);
                break;
        }
    }

    @Override
    public void onBackPressed() {
        // 相机预览打开时，"返回"语音指令或物理返回键应先关闭相机预览
        if (isCameraPreviewVisible) {
            closeCameraPreviewOverlay();
            return;
        }
        super.onBackPressed();
    }

    // 当Activity被销毁并重新创建时，系统会调用onSaveInstanceState方法（在销毁前）来保存当前状态（例如用户输入的数据、滚动位置等），
    // 然后当Activity重新创建时，这个保存的Bundle对象就会传递给onCreate方法。
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (currentSessionId != null) {
            outState.putString(STATE_KEY_SESSION_ID, currentSessionId);
        }
    }

    /**
     * 设置UI界面
     */
    private void setupUI() {
        setContentView(R.layout.activity_check_base);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            // 不添加顶部 padding，让内容延伸到状态栏下方
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    /**
     * 初始化答案会话，首次进入时清空历史缓存，防止自动填充旧答案
     */
    private void initAnswerSession(Bundle savedInstanceState) {
        // 作用：用于保留原来的答题进度（尝试恢复之前的会话id）
        if (savedInstanceState != null) {
            // key：要查找的数据键名（这里是STATE_KEY_SESSION_ID），defaultValue：默认值（如果找不到，就返回这个值）
            currentSessionId = savedInstanceState.getString(STATE_KEY_SESSION_ID, generateNewSessionId());
        } else {
            currentSessionId = generateNewSessionId();
            // 清理旧的本地答案缓存，确保不会自动读取历史数据
            clearCachedAnswersForFreshSession();
            // 清空本地SharedPreferences中的所有图片文件信息
            clearAllLocalImageInfo();
        }
        Log.d("CheckActivityBase", "答案会话ID: " + currentSessionId);
    }

    /**
     * 生成新的会话ID
     */
    private String generateNewSessionId() {
        return UUID.randomUUID().toString();
    }

    /**
     * 清理旧的本地答案缓存，确保不会自动读取历史数据
     */
    private void clearCachedAnswersForFreshSession() {
        try {
            // SharedPreferences Android的轻量级本地存储，以键值对形式存储简单数据
            // 参数（存储文件的名称（通常定义成常量），访问模式，表示文件权限：）MODE_PRIVATE：只有本应用可访问（最常用）
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            for (int i = 1; i <= maxPage; i++) {
                editor.remove("local_answer_" + i);
                editor.remove("local_answer_time_" + i);
                editor.remove("api_response_" + i);
                editor.remove("api_response_time_" + i);
                editor.remove("page_" + i + "_completed");
            }
            // 异步保存（推荐，不会阻塞UI）
            editor.apply();
            Log.d("CheckActivityBase", "已清理历史本地答案缓存及接口缓存");
        } catch (Exception e) {
            Log.e("CheckActivityBase", "清理本地答案缓存失败", e);
        }
    }

    /**
     * 加载问题数据
     */
    private void loadQuestionData() {
        if(flowBook!=null) loadFlowQuestions();
        else loadLegacyQuestions();
        prepareQuestionList();
    }
    private void loadLegacyQuestions() {
        questionList.put(1, new String[] {
                "机柜检修",
                "外观清洁，风扇，机柜通风是否正常？",
                "各铭牌是否完整清晰？",
                "设备安装接线是否牢固？",
                "机柜门挡板有无破损？",
                "电源适配器及线缆，电缆，接地线，通信线缆输入输出线缆的连接是否正常？",
                "系统防雷单元是否正常？"
        });
        questionList.put(2, new String[] {
                "电源设备检修",
                "电源端子排设备，电源插头是否正常？",
                "测量电源电压值是否正常？",
                "查看电源工作有无过热现象？",
                "是否检查电源模块的风扇，并除尘？"
        });
        questionList.put(3, new String[] {
                "列控主机、LEL等设备检修",
                "检查列控中心主机单元，输入输出接口，通信接口单元，维修机，LEU等指示灯显示是否正常？",
                "维修机检测",
                "列控中心主机，维修机，输入输出接口单元的光纤通信状态是否正常？",
                "列控中心CTC自律机串口通信，维修机与集中检测，ZWP2000和维修机的网口通信状态是否正常？",
                "列控中心与联锁，与邻站列控，通过安全数据网的通信状态是否正常？",
                "列控中心与LEU有源应答器的通信状态是否正常？"
        });
        questionList.put(4, new String[] {
                "网络设备检修",
                "安全数据网交换机设备状态是否正常？",
                "两路电源指示灯是否正常？",
                "光口指示灯是否正常？",
                "电口指示灯是否正常？",
                "配线是否正常？"
        });
        questionList.put(5, new String[] {
                "系统试验",
                "列控中心主机A、B机重启，倒机，双套冗余试验，并记录主设备状态",
                "LEU报文测试，核对计数器值，与维护机核对应答器编号一致，在分线盘有源应答器接线位置处进行应答机名称标记核对？",
                "LEU冗余切换实验，切断其中一个LEU电源，检查LEU的输出自动倒换是否正常？",
                "检查系统图像中设备的图示状态？",
                "检查设备之间连接线状态？",
                "检查报警实时窗信息是否正常？"
        });

    }

    private void prepareQuestionList() {
        // 扁平化所有问题，并记录每个问题组的起始索引
        allQuestions.clear();
        groupTitles.clear();
        groupStartIndices.clear();

        // 标题存数组groupTitles ，问题存数组allQuestions
        int questionIndex = 0;
        for (int groupId = 1; groupId <= questionList.size(); groupId++) {
            String[] groupQuestions = questionList.get(groupId);
            if (groupQuestions != null && groupQuestions.length > 0) {
                String groupTitle = groupQuestions[0]; // 第一个元素是标题
                groupStartIndices.put(groupId, questionIndex);

                // 添加每个问题
                for (int i = 1; i < groupQuestions.length; i++) {
                    allQuestions.add(groupQuestions[i]);
                    groupTitles.add(groupTitle);
                    questionIndex++;
                }
            }
        }

        // 所有问题的数量
        totalQuestions = allQuestions.size();
        // 当前页面
        currentPage = 1;
        // 当前问题的索引
        currentQuestionIndex = 0;

        // 初始化问题数组，只包含当前展示的问题
        if(flowBook!=null) {
            currentQuestionIndex = Math.min(totalQuestions-1, flowTask.getInt("pos",0));
            currentPage = currentQuestionIndex+1;
        }
        questions = new String[] { groupTitles.get(currentQuestionIndex), allQuestions.get(currentQuestionIndex) };
        // 第一次展示视图
        updateList(questions);
    }

    private void updateList(String[] questions) {
        if (flowBook!=null) {
            flowTask.edit().putInt("pos",currentQuestionIndex).apply();
            if(flowSpeech!=null)flowSpeech.stop();
        }
        // 移除所有视图组件（初始化）
        container.removeAllViews();
        allRadioGroups.clear(); // 清空RadioGroup列表
        questionTextViews.clear(); // 清空问题TextView列表
        currentRowIndex = 0; // 重置当前行索引
        currentSelectedButtonIndex = 0; // 重置当前选中按钮索引
        // 根据模式动态调整面板尺寸（组预览全屏，单题恢复默认）
        if (isGroupPreviewMode && recognitionMode) {
            closeCameraPreviewOverlay();
        }
        recognitionButton.setVisibility(isGroupPreviewMode ? View.GONE : View.VISIBLE);
        applyGroupPreviewFullscreen(isGroupPreviewMode);
        setInspectionSpacing(!isGroupPreviewMode);
        optionsScroll.scrollTo(0, 0);
        // 停止当前录音
        audioPlayHelper.stop();
        // tts.stop();

        // 如果是组预览模式，显示整组问题
        if (isGroupPreviewMode && previewGroupId != -1) {
            // 组预览页面：显示语音标注按钮和确认按钮
            if (voiceRemarkButton != null) {
                voiceRemarkButton.setVisibility(View.VISIBLE);
            }
            if (confirmButton != null) {
                confirmButton.setVisibility(View.VISIBLE);
            }
            showGroupPreview(previewGroupId);
            return;
        }

        // 非组预览（单题页面）：隐藏语音标注按钮和确认按钮
        if (!isGroupPreviewMode) {
            if (voiceRemarkButton != null) {
                voiceRemarkButton.setVisibility(View.GONE);
            }
            if (confirmButton != null) {
                confirmButton.setVisibility(View.GONE);
            }
        }

        // 设置标题，显示组标题和问题序号
        String groupTitle = groupTitles.get(currentQuestionIndex);
        String questionNumber = (currentQuestionIndex + 1) + "/" + totalQuestions;
        String titleText = groupTitle + " (" + questionNumber + ")";

        // 检查当前问题是否已回答（优先使用当前会话的本地答案）
        boolean hasAnswered = getLocalAnswer(currentPage) != null;
        if (!hasAnswered && enableHistoryPrefill) {
            // 获取保存的API响应式数据
            String savedResponseData = getSavedApiResponse(currentPage);
            hasAnswered = !savedResponseData.isEmpty();
        }
        if (hasAnswered) {
            titleText += " (已检查)";
        }

        this.titleText.setText(titleText);

        setInspectionTextSize(this.titleText, R.dimen.inspection_title_text);
        optionsScroll.setPaddingRelative(dpToPx(24), 0, dpToPx(24), 0);

        // 只添加当前问题（索引为1，因为索引0是标题）
        addQuestion(container, currentQuestionIndex + 1, questions[1]);

        playPrompt();

        // 在单个问题界面，禁用确认按钮（只能在组预览模式使用）
        if (confirmButton != null) {
            confirmButton.setEnabled(false);
            confirmButton.setAlpha(0.5f); // 设置半透明，表示禁用状态
        }

        // 初始化焦点
        if (!allRadioGroups.isEmpty()) {
            updateVisualFocus();
        }

        // 尝试加载保存的数据
        loadSavedDataIfExists();
    }

    /**
     * 显示整组问题的预览（只读模式）
     */
    private void showGroupPreview(int groupId) {
        String[] groupQuestions = questionList.get(groupId);
        if (groupQuestions == null || groupQuestions.length <= 1) {
            return;
        }

        String groupTitle = groupQuestions[0];
        this.titleText.setText(groupTitle + " - 检查结果");
        setInspectionTextSize(this.titleText, R.dimen.inspection_preview_title_text);
        optionsScroll.setPaddingRelative(dpToPx(40), dpToPx(10), dpToPx(40), dpToPx(20));

        // 获取当前组的起始索引
        Integer groupStartIndex = groupStartIndices.get(groupId);
        if (groupStartIndex == null) {
            return;
        }

        // 问题个数
        int groupQuestionCount = groupQuestions.length - 1; // 减去标题
        // 最后一个问题的索引
        int groupEndIndex = groupStartIndex + groupQuestionCount - 1;

        // 添加组内所有问题（只读模式）
        for (int i = 1; i < groupQuestions.length; i++) {
            int questionIndex = groupStartIndex + i - 1;
            addQuestionReadOnly(container, i, groupQuestions[i], questionIndex);
        }

        // 加载所有问题的已保存答案（从本地答案读取）
        // answerCollect收集当前的答案
        Map<String, Integer> answerCollect = new HashMap<>();
        for (int i = groupStartIndex; i <= groupEndIndex; i++) {
            int pageNumber = i + 1;
            JsonObject localAnswer = getLocalAnswer(pageNumber);
            if (localAnswer != null) {
                // Dynamic answers use the same field on each page. Count by page.
                JsonElement result = flowBook == null ? localAnswer.entrySet().iterator().next().getValue()
                        : localAnswer.get("result");
                if(result!=null)answerCollect.put(String.valueOf(pageNumber),result.getAsInt());
                // 计算在预览中的问题序号（从0开始）
                int previewQuestionIndex = i - groupStartIndex;
                fillPreviewAnswerFromLocal(previewQuestionIndex, localAnswer, groupId);
            }
        }
        // 数据收集验证
        Log.e("我们收集的数据", answerCollect.toString());
        // 统计有多少个值为 0 的条目
        int zeroValueCount = 0;
        for (Integer value : answerCollect.values()) {
            if (value != null && value == 0) {
                zeroValueCount++;
            }
        }
        audioPlayHelper.stop();

        summaryErrors = zeroValueCount;
        playPrompt();

        // 在组预览模式，启用确认按钮
        if (confirmButton != null) {
            confirmButton.setEnabled(true);
            confirmButton.setAlpha(1.0f); // 恢复完全不透明
        }

        // 在预览模式下，设置初始焦点为底部按钮（跳过RadioButton）
        // 计算底部按钮的起始索引（等于所有RadioButton的数量）
        int radioButtonCount = 0;
        for (RadioGroup radioGroup : allRadioGroups) {
            radioButtonCount += radioGroup.getChildCount();
        }
        currentSelectedButtonIndex = radioButtonCount; // 从第一个底部按钮开始
        updateVisualFocus();
    }

    /**
     * 添加只读问题（用于预览模式）
     */
    private void addQuestionReadOnly(LinearLayout container, int index, String questionText, int questionIndex) {
        // 容器行：问题和选项在同一行内
        LinearLayout row = new LinearLayout(this);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        // 缩小行内边距与行间距，腾出更多可视空间
        row.setPadding(0, dpToPx(2), 0, dpToPx(2));
        ((LinearLayout.LayoutParams) row.getLayoutParams()).bottomMargin = dpToPx(2);
        row.setWeightSum(10f);

        // 问题文本
        TextView question = new TextView(this);
        LinearLayout.LayoutParams questionParams = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                6f);
        question.setLayoutParams(questionParams);
        questionParams.setMarginEnd(dpToPx(16));
        question.setText(index + ". " + questionText);
        question.setTextColor(Color.parseColor("#CCCCCC"));
        // 组预览模式下适度缩小字号，避免内容被截断
        setInspectionTextSize(question, R.dimen.inspection_preview_text);
        question.setLetterSpacing(0.05f);
        question.setTypeface(null, Typeface.BOLD);
        questionTextViews.add(question);

        // 选项组（右侧）
        RadioGroup radioGroup = new RadioGroup(this);
        LinearLayout.LayoutParams groupParams = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                4f);
        radioGroup.setLayoutParams(groupParams);
        radioGroup.setOrientation(RadioGroup.HORIZONTAL);
        radioGroup.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        radioGroup.setId(View.generateViewId());
        radioGroup.setEnabled(false); // 禁用交互
        radioGroup.setClickable(false); // 禁用点击
        radioGroup.setFocusable(false); // 禁用焦点
        radioGroup.setFocusableInTouchMode(false); // 禁用触摸模式下的焦点

        // 创建正常选项
        RadioButton normalOption = new RadioButton(this);
        RadioGroup.LayoutParams optionParams = new RadioGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        optionParams.setMarginEnd(dpToPx(12));
        normalOption.setLayoutParams(optionParams);
        normalOption.setText("正常");
        normalOption.setTextColor(Color.WHITE);
        setInspectionTextSize(normalOption, R.dimen.inspection_preview_text);
        normalOption.setPadding(dpToPx(6), dpToPx(4), dpToPx(6), dpToPx(4));
        normalOption.setMinHeight(dpToPx(32));
        normalOption.setButtonTintList(ColorStateList.valueOf(Color.parseColor("#4CAF50")));
        normalOption.setId(View.generateViewId());
        normalOption.setEnabled(false); // 禁用交互
        normalOption.setClickable(false); // 禁用点击
        normalOption.setFocusable(false); // 禁用焦点
        normalOption.setFocusableInTouchMode(false); // 禁用触摸模式下的焦点

        // 创建异常选项
        RadioButton abnormalOption = new RadioButton(this);
        RadioGroup.LayoutParams abnormalParams = new RadioGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        abnormalParams.setMarginStart(dpToPx(8));
        abnormalOption.setLayoutParams(abnormalParams);
        abnormalOption.setText("异常");
        abnormalOption.setTextColor(Color.WHITE);
        setInspectionTextSize(abnormalOption, R.dimen.inspection_preview_text);
        abnormalOption.setPadding(dpToPx(6), dpToPx(4), dpToPx(6), dpToPx(4));
        abnormalOption.setMinHeight(dpToPx(32));
        abnormalOption.setButtonTintList(ColorStateList.valueOf(Color.parseColor("#F44336")));
        abnormalOption.setId(View.generateViewId());
        abnormalOption.setEnabled(false); // 禁用交互
        abnormalOption.setClickable(false); // 禁用点击
        abnormalOption.setFocusable(false); // 禁用焦点
        abnormalOption.setFocusableInTouchMode(false); // 禁用触摸模式下的焦点

        // 将选项添加到选项组
        radioGroup.addView(normalOption);
        radioGroup.addView(abnormalOption);

        // 添加RadioGroup到列表
        allRadioGroups.add(radioGroup);

        // 装配行
        row.addView(question);
        row.addView(radioGroup);

        // 将行添加到容器
        container.addView(row);
    }

    // 动态任务的题数以启动时的版本快照为准，只有原版任务使用固定字段。
    private String answerKey(int groupId, int index) {
        if (index < 0) return null;
        if (flowBook != null) {
            String[] group = questionList.get(groupId);
            return group != null && index < group.length - 1 ? "result" : null;
        }
        // 根据组ID确定问题代码数组
        String[] questionCodes = null;
        if (groupId == 1) {
            questionCodes = new String[] {
                    "fanCabinet", "nameplate", "deviceConnection",
                    "cabinetDoorPanel", "cableFastening", "groundingUnit"
            };
        } else if (groupId == 2) {
            questionCodes = new String[] {
                    "powerTerminal", "voltageMeasurement", "heatPhenomenon", "fanDustRemoval"
            };
        } else if (groupId == 3) {
            questionCodes = new String[] {
                    "hostLight", "maintenanceSoftware", "fiberCommunicationStatus", "networkCommunicationStatus",
                    "securityCommunicationStatus", "responderCommunicationStatus"
            };
        } else if (groupId == 4) {
            questionCodes = new String[] {
                    "switchStatus", "powerIndicator", "opticalPortIndicator",
                    "electricalPortIndicator", "wiringStatus"
            };
        } else if (groupId == 5) {
            questionCodes = new String[] {
                    "redundancyTest", "counterValue", "outputAutoSwitch",
                    "deviceStatus", "connectionLineStatus", "alarmInfo"
            };
        }

        return questionCodes != null && index < questionCodes.length ? questionCodes[index] : null;
    }

    /**
     * 从本地答案填充预览模式的答案（只读）
     * 参数：预览问题中的序号
     */
    private void fillPreviewAnswerFromLocal(int previewQuestionIndex, JsonObject localAnswer, int groupId) {
        if (previewQuestionIndex < 0 || previewQuestionIndex >= allRadioGroups.size()) {
            return;
        }
        try {
            RadioGroup radioGroup = allRadioGroups.get(previewQuestionIndex);
            if (radioGroup == null) {
                return;
            }

            String code = answerKey(groupId, previewQuestionIndex);
            if (code == null) return;
            if (localAnswer.has(code)) {
                int value = localAnswer.get(code).getAsInt();
                // 找到对应的RadioButton并选中
                for (int j = 0; j < radioGroup.getChildCount(); j++) {
                    View child = radioGroup.getChildAt(j);
                    if (child instanceof RadioButton) {
                        RadioButton radioButton = (RadioButton) child;
                        if ((value == 1 && radioButton.getText().toString().equals("正常")) ||
                                (value == 0 && radioButton.getText().toString().equals("异常"))) {
                            radioButton.setChecked(true);
                            break;
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "填充预览答案失败", e);
        }
    }

    /**
     * 如果存在保存的数据，则加载到UI中
     */
    private void loadSavedDataIfExists() {
        // 优先从本地答案加载
        JsonObject localAnswer = getLocalAnswer(currentPage);
        if (localAnswer != null) {
            // 从本地答案填充到UI
            fillAnswerFromLocal(localAnswer);
            Log.d("CheckActivityBase", "已自动加载第" + currentPage + "页的本地答案");
        } else if (enableHistoryPrefill) {
            // 如果没有本地答案，尝试从API响应加载（兼容旧数据）
            String savedResponseData = getSavedApiResponse(currentPage);
            if (!savedResponseData.isEmpty()) {
                fillAnswersFromApiResponse(savedResponseData);
                Log.d("CheckActivityBase", "已自动加载第" + currentPage + "页的保存数据");
            }
        } else {
            Log.d("CheckActivityBase", "已禁用历史数据自动填充");
        }
    }

    /**
     * 从本地答案填充到UI
     */
    private void fillAnswerFromLocal(JsonObject localAnswer) {
        if (localAnswer == null || allRadioGroups.isEmpty()) {
            return;
        }

        try {
            RadioGroup radioGroup = allRadioGroups.get(0);
            if (radioGroup == null) {
                return;
            }

            // 获取当前问题所属的组ID
            int groupId = getCurrentGroupId();
            if (groupId == -1) {
                return;
            }

            // 获取当前问题在组中的索引
            Integer groupStartIndex = groupStartIndices.get(groupId);
            if (groupStartIndex == null) {
                return;
            }

            int questionIndexInGroup = currentQuestionIndex - groupStartIndex;

            String code = answerKey(groupId, questionIndexInGroup);
            if (code == null) return;
            if (localAnswer.has(code)) {
                int value = localAnswer.get(code).getAsInt();
                // 找到对应的RadioButton并选中
                for (int j = 0; j < radioGroup.getChildCount(); j++) {
                    View child = radioGroup.getChildAt(j);
                    if (child instanceof RadioButton) {
                        RadioButton radioButton = (RadioButton) child;
                        if ((value == 1 && radioButton.getText().toString().equals("正常")) ||
                                (value == 0 && radioButton.getText().toString().equals("异常"))) {
                            radioButton.setChecked(true);
                            break;
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "从本地答案填充UI失败", e);
        }
    }

    // 进行容器的生成和数据的添加（创建问题的视图）
    private void addQuestion(LinearLayout container, int index, String questionText) {
        // 创建问题TextView
        TextView question = new TextView(this);
        question.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        question.setText(index + ". " + questionText);
        question.setTextColor(Color.parseColor("#CCCCCC"));
        setInspectionTextSize(question, R.dimen.inspection_question_text);
        question.setLetterSpacing(0.05f);
        question.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) question.getLayoutParams();
        params.bottomMargin = dpToPx(14);
        question.setLayoutParams(params);
        // 添加到问题TextView列表
        questionTextViews.add(question);
        // 异常提示（初始隐藏），根据当前问题显示不同提示文本
        final TextView abnormalHint = new TextView(this);
        abnormalHint.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        abnormalHint.setTextColor(Color.parseColor("#FFCC00")); // 黄色提示
        setInspectionTextSize(abnormalHint, R.dimen.inspection_hint_text);
        LinearLayout.LayoutParams hintParams = (LinearLayout.LayoutParams) abnormalHint.getLayoutParams();
        hintParams.topMargin = dpToPx(12);
        abnormalHint.setLayoutParams(hintParams);
        abnormalHint.setVisibility(View.GONE);
        // 创建选项组
        RadioGroup radioGroup = new RadioGroup(this);
        radioGroup.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        radioGroup.setOrientation(RadioGroup.HORIZONTAL);
        radioGroup.setId(View.generateViewId()); // 为每个RadioGroup生成唯一ID

        // 创建正常选项（还原为原始单选样式）
        RadioButton normalOption = new RadioButton(this);
        RadioGroup.LayoutParams normalOptionParams = new RadioGroup.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        normalOptionParams.setMarginEnd(dpToPx(12));
        normalOption.setLayoutParams(normalOptionParams);
        normalOption.setText("正常");
        normalOption.setTextColor(Color.WHITE);
        setInspectionTextSize(normalOption, R.dimen.inspection_choice_text);
        normalOption.setPadding(dpToPx(6), dpToPx(4), dpToPx(6), dpToPx(4));
        normalOption.setMinHeight(getResources().getDimensionPixelSize(R.dimen.inspection_choice_min_height));
        normalOption.setButtonTintList(ColorStateList.valueOf(Color.parseColor("#4CAF50")));
        normalOption.setId(View.generateViewId());

        // 创建异常选项（还原为原始单选样式）
        RadioButton abnormalOption = new RadioButton(this);
        abnormalOption.setLayoutParams(new RadioGroup.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        abnormalOption.setText("异常");
        abnormalOption.setTextColor(Color.WHITE);
        setInspectionTextSize(abnormalOption, R.dimen.inspection_choice_text);
        abnormalOption.setPadding(dpToPx(6), dpToPx(4), dpToPx(6), dpToPx(4));
        abnormalOption.setMinHeight(getResources().getDimensionPixelSize(R.dimen.inspection_choice_min_height));
        abnormalOption.setButtonTintList(ColorStateList.valueOf(Color.parseColor("#F44336")));
        abnormalOption.setId(View.generateViewId());
        // 将选项添加到选项组
        radioGroup.addView(normalOption);
        radioGroup.addView(abnormalOption);
        // 捕获当前问题索引，决定提示内容（第1题与第3题有提示）
        final int thisQuestionIndex = currentQuestionIndex;
        String hintText = "";
        if (thisQuestionIndex == 0) {
            hintText = "异常可能情况：机柜门通风孔有灰尘堵塞。";
        } else if (thisQuestionIndex == 2) {
            hintText = "异常可能情况：板卡安装接插不稳，偶发性工作不良";
        } else if (thisQuestionIndex == 4) {
            hintText = "异常可能情况：列控主机笼与机柜不悬浮和绝缘";
        } else if (thisQuestionIndex == 7) {
            hintText = "异常可能情况：调整电源模块的输出电压，如调整不成功则更换电源";
        } else if (thisQuestionIndex == 8) {
            hintText = "异常可能情况：使用电流没有调节均衡";
        } else if (thisQuestionIndex == 11) {
            hintText = "异常可能情况：检查数据导出和回放功能异常，检查维修机有无异常报警记录。检查临时限速信息并与CTC显示限速信息核对，以及磁盘可用空间过低，造成维护机软件运行时常出";
        } else if (thisQuestionIndex == 12) {
            hintText = "异常可能情况：检查通信接口单元CI-TIU板工作是否异常，若异常则重启CI-TIU板；CI-GS板RS422串口总线航空插头松动";
        } else if (thisQuestionIndex == 15) {
            hintText = "异常可能情况：检查TIU通信板表示灯闪烁是否异常，若异常则重启TIU板";
        } else if (thisQuestionIndex == 16) {
            hintText = "异常可能情况：检查列控中心Ⅱ系Z2ETH板与交换机间双绞以太网线是否断线或水晶头接触是否良好";
        } else if (thisQuestionIndex == 21) {
            hintText = "异常可能情况：切换手柄未回自动位，导致无法自动倒机";
        }
        abnormalHint.setText(hintText);
        radioGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                try {
                    // 只有第1题、第3题或第5题需要显示提示
                    if (flowBook!=null) {
                        abnormalHint.setVisibility(View.GONE);
                        if(checkedId!=-1 && currentQuestionIndex==thisQuestionIndex && !isGroupPreviewMode) {
                            RadioButton picked=group.findViewById(checkedId);
                            if(picked!=null)saveSingleAnswerToLocal("result","正常".contentEquals(picked.getText())?1:0,getCurrentGroupId());
                        }
                        return;
                    }
                    if (!(thisQuestionIndex == 0 || thisQuestionIndex == 2 || thisQuestionIndex == 4
                            || thisQuestionIndex == 7 ||
                            thisQuestionIndex == 8 || thisQuestionIndex == 11 || thisQuestionIndex == 12
                            || thisQuestionIndex == 15 ||
                            thisQuestionIndex == 16 || thisQuestionIndex == 21)) {
                        abnormalHint.setVisibility(View.GONE);
                        return;
                    }
                    RadioButton selected = findViewById(checkedId);
                    if (selected != null) {
                        String txt = selected.getText().toString();
                        if ("异常".equals(txt)) {
                            abnormalHint.setVisibility(View.VISIBLE);
                        } else {
                            abnormalHint.setVisibility(View.GONE);
                        }
                    } else {
                        abnormalHint.setVisibility(View.GONE);
                    }
                } catch (Exception e) {
                    Log.w("CheckActivityBase", "更新异常提示失败", e);
                }
            }
        });
        // 保留系统默认的选中高亮行为（不强制选中）
        // 添加RadioGroup到列表
        allRadioGroups.add(radioGroup);
        // 将问题和选项组添加到容器（提示显示在选项组下方）
        container.addView(question);
        container.addView(radioGroup);
        container.addView(abnormalHint);
    }

    private void initViews() {
        cameraPreview = findViewById(R.id.cameraPreview);
        // 隐藏相机预览，使其透明不可见
        if (cameraPreview != null) {
            cameraPreview.setAlpha(0f); // 设置为完全透明
        }
        backButton = findViewById(R.id.backButton);
        // 立即设置首页按钮背景为透明，避免默认灰色背景
        if (backButton != null) {
            backButton.setBackground(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        }
        confirmButton = findViewById(R.id.confirmButton);
        prevPageButton = findViewById(R.id.prevPageButton);
        nextPageButton = findViewById(R.id.nextPageButton);
        container = findViewById(R.id.questionsContainer);
        // scanButton = findViewById(R.id.scanButton);
        cameraButton = findViewById(R.id.camera);
        recognitionButton = findViewById(R.id.patrolRecognitionButton);
        opticalProfiles = new OpticalProfiles(this);
        patrolRecognition = new PatrolRecognitionPreview(findViewById(R.id.main), opticalProfiles);
        distanceButton = findViewById(R.id.opticalDistance);
        calibrationButton = findViewById(R.id.opticalCalibration);
        distanceButton.setOnClickListener(v -> {
            int[] options = OpticalMap.DISTANCES;
            int current = opticalProfiles.distance();
            for (int i = 0; i < options.length; i++) {
                if (options[i] == current) {
                    setOpticalDistance(options[(i + 1) % options.length]);
                    break;
                }
            }
        });
        calibrationButton.setOnClickListener(v -> {
            if (recognitionMode) closeCameraPreviewOverlay();
            startActivity(new Intent(this, OpticalCalibrationActivity.class));
        });
        voiceRemarkButton = findViewById(R.id.voiceRemarkButton);
        // 立即设置语音标注按钮背景为透明，避免默认灰色背景
        if (voiceRemarkButton != null) {
            voiceRemarkButton.setBackground(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        }
        videoCallButton = findViewById(R.id.videoCall);
        // 立即设置通话按钮背景为透明，避免默认灰色背景
        if (videoCallButton != null) {
            videoCallButton.setBackground(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        }
        guideButton = findViewById(R.id.guideButton);
        // 立即设置指导书按钮背景为透明，避免默认灰色背景
        if (guideButton != null) {
            guideButton.setBackground(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        }
        scanOverlay = findViewById(R.id.scanOverlay);
        scanResultPanel = findViewById(R.id.scanResultPanel);
        scanNormalButton = findViewById(R.id.scanNormalButton);
        scanAbnormalButton = findViewById(R.id.scanAbnormalButton);
        scanContinueButton = findViewById(R.id.scanContinueButton);
        scanBackButton = findViewById(R.id.scanBackButton);
        itemName = findViewById(R.id.itemName);
        itemCode = findViewById(R.id.itemCode);
        itemLocation = findViewById(R.id.itemLocation);
        titleText = findViewById(R.id.titleText);
        optionsScroll = findViewById(R.id.optionsScroll);
        bottomButtonsRow = findViewById(R.id.bottomButtonsRow);
        // 初始化图片预览相关组件
        cameraPreviewOverlay = findViewById(R.id.cameraPreviewOverlay);
        cameraPreview = findViewById(R.id.cameraPreview);
        cameraPreviewCancelButton = findViewById(R.id.cameraPreviewCancelButton);
        cameraPreviewTakeButton = findViewById(R.id.cameraPreviewTakeButton);
        if (cameraPreviewOverlay != null) {
            // 使用 GONE 完全隐藏预览层，避免 PreviewView 缓存画面残留
            cameraPreviewOverlay.setVisibility(View.GONE);
            cameraPreviewOverlay.setAlpha(0f);
        }
        if (cameraPreviewCancelButton != null) {
            cameraPreviewCancelButton.setOnClickListener(v -> closeCameraPreviewOverlay());
        }
        if (cameraPreviewTakeButton != null) {
            cameraPreviewTakeButton.setOnClickListener(v -> takePictureFromCameraPreview());
        }
        imagePreviewOverlay = findViewById(R.id.imagePreviewOverlay);
        previewImageView = findViewById(R.id.previewImageView);
        previewRetakeButton = findViewById(R.id.previewRetakeButton);
        previewConfirmButton = findViewById(R.id.previewConfirmButton);
        previewCancelButton = findViewById(R.id.previewCancelButton);
        controlPanel = findViewById(R.id.controlPanel);
        // 响应式面板宽度：取屏幕宽度的 40%，并夹在 [360dp, 560dp] 之间，适配任意分辨率
        if (controlPanel != null && controlPanel.getLayoutParams() instanceof RelativeLayout.LayoutParams) {
            int screenWidthPx = getResources().getDisplayMetrics().widthPixels;
            int panelWidthPx = (int) (screenWidthPx * 0.40f);
            int minPx = dpToPx(360);
            int maxPx = dpToPx(560);
            if (panelWidthPx < minPx)
                panelWidthPx = minPx;
            if (panelWidthPx > maxPx)
                panelWidthPx = maxPx;
            RelativeLayout.LayoutParams lp = (RelativeLayout.LayoutParams) controlPanel.getLayoutParams();
            lp.width = panelWidthPx;
            controlPanel.setLayoutParams(lp);
        }
        if (controlPanel != null && controlPanel.getLayoutParams() instanceof RelativeLayout.LayoutParams) {
            originalControlPanelLayoutParams = new RelativeLayout.LayoutParams(
                    (RelativeLayout.LayoutParams) controlPanel.getLayoutParams());
        }
        // 检测状态提示栏
        detectionStatusBar = findViewById(R.id.detectionStatusBar);
        detectionStatusIcon = findViewById(R.id.detectionStatusIcon);
        detectionStatusText = findViewById(R.id.detectionStatusText);
        // 初始显示"检测中..."
        if (detectionStatusText != null) {
            detectionStatusText.setText("检测中...");
            detectionStatusText.setTextColor(Color.parseColor("#81D4FA"));
        }
        if (detectionStatusIcon != null) {
            detectionStatusIcon.setText("🔍");
        }

        // YOLO检测框叠加层
        detectionOverlay = findViewById(R.id.detectionOverlay);
        if (detectionOverlay != null) {
            detectionOverlay.setVerticalOffsetDp(arOffsetDp);
            detectionOverlay.setVisibility(View.GONE); // YOLO检测已关闭，隐藏叠加层
        }

        // YOLO检测已关闭，隐藏检测状态栏和扫描面板
        if (detectionStatusBar != null) {
            detectionStatusBar.setVisibility(View.GONE);
        }
        if (scanOverlay != null) {
            scanOverlay.setVisibility(View.GONE);
        }
        if (scanResultPanel != null) {
            scanResultPanel.setVisibility(View.GONE);
        }
    }

    private boolean checkCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean checkStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return ContextCompat.checkSelfPermission(this,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private boolean checkCameraHardware() {
        // 检查是否有任何摄像头
        boolean hasAnyCamera = getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY);
        // 检查是否有前置摄像头（电脑通常只有前置摄像头）
        boolean hasFrontCamera = getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT);
        // 检查是否有后置摄像头
        boolean hasBackCamera = getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA);
        Log.d("CheckActivityBase", "摄像头检测 - 任何摄像头: " + hasAnyCamera +
                ", 前置摄像头: " + hasFrontCamera + ", 后置摄像头: " + hasBackCamera);
        return hasAnyCamera || hasFrontCamera || hasBackCamera;
    }

    private void setInspectionTextSize(TextView view, int size) {
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(size));
    }

    private void setInspectionSpacing(boolean singleQuestion) {
        boolean centered = singleQuestion && getResources().getBoolean(R.bool.inspection_center_content);
        int spacerVisibility = centered ? View.INVISIBLE : View.GONE;
        findViewById(R.id.inspectionTopSpace).setVisibility(spacerVisibility);
        findViewById(R.id.inspectionBottomSpace).setVisibility(isGroupPreviewMode ? spacerVisibility : View.VISIBLE);

        LinearLayout content = findViewById(R.id.inspectionQuestionContent);
        // 单题从导航下方固定起排，长题继续使用原滚动区。
        int topPadding = centered ? dpToPx(14)
                : getResources().getDimensionPixelSize(R.dimen.inspection_content_padding);
        content.setPaddingRelative(content.getPaddingStart(), topPadding,
                content.getPaddingEnd(), content.getPaddingBottom());
    }

    /**
     * 组预览模式下让右侧面板全屏显示，退出后恢复默认宽度
     */
    private void applyGroupPreviewFullscreen(boolean enable) {
        if (controlPanel == null || originalControlPanelLayoutParams == null) {
            return;
        }
        if (enable) {
            RelativeLayout.LayoutParams full = new RelativeLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            full.setMargins(0, 0, 0, 0);
            full.addRule(RelativeLayout.ALIGN_PARENT_TOP);
            full.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
            full.addRule(RelativeLayout.ALIGN_PARENT_START);
            full.addRule(RelativeLayout.ALIGN_PARENT_END);
            controlPanel.setLayoutParams(full);
        } else {
            controlPanel.setLayoutParams(new RelativeLayout.LayoutParams(originalControlPanelLayoutParams));
        }
    }

    /**
     * 初始化摄像头
     */
    private void initializeCamera() {
        // 检查硬件和权限
        if (!checkCameraHardware()) {
            showToast("此设备不支持摄像头功能");
            return;
        }
        if (!checkCameraPermission()) {
            requestCameraPermission();
            return;
        }

        // 启动摄像头
        Log.d("CheckActivityBase", "initializeCamera: startCamera() called");
        startCamera();
        if (cameraPreview != null) {
            cameraPreview.setAlpha(0f);
        }
    }

    /**
     * 请求相机权限
     */
    private void requestCameraPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            requestPermissions(new String[] { Manifest.permission.CAMERA }, CAMERA_PERMISSION_REQUEST_CODE);
        } else {
            startCamera();
        }
    }

    /**
     * 启动摄像头
     */
    private void startCamera() {
        if (cameraPreview == null) {
            showToast("摄像头预览组件未初始化");
            return;
        }
        Log.d("CheckActivityBase", "startCamera: requesting ProcessCameraProvider");
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                cameraProvider = cameraProviderFuture.get();
                Log.d("CheckActivityBase", "startCamera: ProcessCameraProvider ready");
                // 仅初始化 cameraProvider 和 imageCapture，不绑定任何用例
                // 避免 CameraX native 线程与 ASR native 录音线程冲突导致 SIGSEGV
                imageCapture = new ImageCapture.Builder().build();
                Log.d("CheckActivityBase",
                        "startCamera: cameraProvider ready, imageCapture created, no use cases bound");
            } catch (ExecutionException | InterruptedException e) {
                Log.e("CheckActivityBase", "摄像头启动失败", e);
                showToast("摄像头启动失败: " + e.getMessage());
            }
        }, ContextCompat.getMainExecutor(this));
    }

    /**
     * 绑定摄像头预览
     * 注意：CameraX 任何用例（即使 ImageCapture）与百度 ASR native 录音线程都会冲突导致 SIGSEGV。
     * 因此巡检界面默认不绑定任何 CameraX 用例，只在打开相机预览时才绑定。
     */
    private void bindPreview(ProcessCameraProvider cameraProvider) {
        try {
            if (cameraPreview == null) {
                showToast("摄像头预览组件未初始化");
                return;
            }
            // 保存 cameraProvider 供 openCameraPreviewForCapture 使用
            this.cameraProvider = cameraProvider;

            boolean enablePreview = cameraPreview != null && isCameraPreviewVisible;
            if (enablePreview) {
                cameraPreview.setVisibility(View.VISIBLE);
                cameraPreview.setAlpha(1f);
            } else if (cameraPreview != null) {
                cameraPreview.setVisibility(View.GONE);
                cameraPreview.setAlpha(0f);
            }

            if (enablePreview) {
                // 打开相机预览时绑定 Preview + ImageCapture
                Preview preview = new Preview.Builder().build();
                imageCapture = new ImageCapture.Builder().build();
                preview.setSurfaceProvider(cameraPreview.getSurfaceProvider());
                CameraSelector cameraSelector = selectBestCamera(cameraProvider);
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle((LifecycleOwner) this, cameraSelector, preview, imageCapture);
                Log.d("CheckActivityBase", "bindPreview: camera bound with preview and capture");
            } else {
                // 巡检界面默认不绑定任何 CameraX 用例，避免与 ASR native 线程冲突
                cameraProvider.unbindAll();
                imageCapture = new ImageCapture.Builder().build();
                Log.d("CheckActivityBase", "bindPreview: no CameraX use cases bound (ASR safe mode)");
            }
        } catch (Exception e) {
            showToast("摄像头绑定失败: " + e.getMessage());
            Log.e("CheckActivityBase", "绑定摄像头失败", e);
            if (isCameraPreviewVisible) {
                closeCameraPreviewOverlay();
            }
        }
    }

    /**
     * 显示Toast消息
     */
    private void showToast(String message) {
        runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show());
    }

    /**
     * 拍照功能
     */
    private void takePicture() {
        // 在拍照时进行懒初始化：如果尚未创建 imageCapture，则先绑定摄像头（不绑定预览），绑定完成后再拍照
        if (!checkCameraPermission()) {
            requestCameraPermission();
            return;
        }

        // 创建照片文件（提前创建以便回调中使用）
        photoFile = createImageFile();
        if (photoFile == null) {
            showToast("无法创建照片文件");
            return;
        }

        // Helper that performs actual capture when imageCapture is ready
        Runnable captureRunnable = () -> {
            try {
                ImageCapture.OutputFileOptions outputOptions = new ImageCapture.OutputFileOptions.Builder(photoFile)
                        .build();
                imageCapture.takePicture(outputOptions, ContextCompat.getMainExecutor(this),
                        new ImageCapture.OnImageSavedCallback() {
                            @Override
                            public void onImageSaved(@NonNull ImageCapture.OutputFileResults output) {
                                showToast("拍照成功");
                                // 拍照成功后显示图片预览
                                showImagePreview(photoFile);
                            }

                            @Override
                            public void onError(@NonNull ImageCaptureException exception) {
                                showToast("拍照失败: " + exception.getMessage());
                            }
                        });
            } catch (Exception e) {
                Log.e("CheckActivityBase", "执行拍照失败", e);
                showToast("拍照失败");
            }
        };

        if (imageCapture == null) {
            // 懒初始化摄像头，仅绑定 ImageCapture（不启动预览流）
            ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
            cameraProviderFuture.addListener(() -> {
                try {
                    cameraProvider = cameraProviderFuture.get();
                    imageCapture = new ImageCapture.Builder().build();
                    CameraSelector cameraSelector = selectBestCamera(cameraProvider);
                    cameraProvider.unbindAll();
                    cameraProvider.bindToLifecycle(this, cameraSelector, imageCapture);
                    // 绑定成功后执行拍照
                    runOnUiThread(captureRunnable);
                } catch (ExecutionException | InterruptedException e) {
                    Log.e("CheckActivityBase", "摄像头初始化失败", e);
                    runOnUiThread(() -> showToast("摄像头初始化失败"));
                }
            }, ContextCompat.getMainExecutor(this));
        } else {
            // imageCapture 已存在，但可能未绑定到 lifecycle（如 closeCameraPreviewOverlay 后）
            // 检查是否已绑定，未绑定则先绑定再拍照
            if (cameraProvider != null && cameraProvider.isBound(imageCapture)) {
                // 已绑定，直接拍照
                runOnUiThread(captureRunnable);
            } else if (cameraProvider != null) {
                // 未绑定，先绑定 ImageCapture 到 lifecycle，再拍照
                try {
                    CameraSelector cameraSelector = selectBestCamera(cameraProvider);
                    cameraProvider.unbindAll();
                    cameraProvider.bindToLifecycle(this, cameraSelector, imageCapture);
                    runOnUiThread(captureRunnable);
                } catch (Exception e) {
                    Log.e("CheckActivityBase", "重新绑定 ImageCapture 失败", e);
                    runOnUiThread(() -> showToast("摄像头初始化失败"));
                }
            } else {
                // cameraProvider 为空，重新初始化
                ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
                cameraProviderFuture.addListener(() -> {
                    try {
                        cameraProvider = cameraProviderFuture.get();
                        CameraSelector cameraSelector = selectBestCamera(cameraProvider);
                        cameraProvider.unbindAll();
                        cameraProvider.bindToLifecycle(this, cameraSelector, imageCapture);
                        runOnUiThread(captureRunnable);
                    } catch (Exception e) {
                        Log.e("CheckActivityBase", "摄像头初始化失败", e);
                        runOnUiThread(() -> showToast("摄像头初始化失败"));
                    }
                }, ContextCompat.getMainExecutor(this));
            }
        }
    }

    /**
     * 显示图片预览
     */
    private void showImagePreview(File imageFile) {
        if (imageFile == null || !imageFile.exists()) {
            showToast("图片文件不存在");
            return;
        }

        try {
            // 加载图片到ImageView
            Bitmap bitmap = BitmapFactory.decodeFile(imageFile.getAbsolutePath());
            if (bitmap != null) {
                previewImageView.setImageBitmap(bitmap);
                // 显示预览框
                imagePreviewOverlay.setVisibility(View.VISIBLE);
                // 设置预览模式
                isPreviewMode = true;
                currentPreviewSelectedIndex = 0;
                updatePreviewFocus();
            } else {
                showToast("无法加载图片");
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "显示图片预览失败", e);
            showToast("显示图片预览失败");
        }
    }

    /**
     * 隐藏图片预览
     */
    private void hideImagePreview() {
        imagePreviewOverlay.setVisibility(View.GONE);
        previewImageView.setImageBitmap(null);
        // 重置预览模式
        isPreviewMode = false;
        currentPreviewSelectedIndex = 0;
    }

    /**
     * 打开相机时隐藏主界面内容
     */
    private void hideAllMainContentForCamera() {
        // 不在此处设置 cameraPreview 可见，由 openCameraPreviewForCapture 统一管理
        if (scanOverlay != null)
            scanOverlay.setVisibility(View.GONE);
        if (scanResultPanel != null)
            scanResultPanel.setVisibility(View.GONE);
        if (titleText != null)
            titleText.setVisibility(View.GONE);
        if (optionsScroll != null)
            optionsScroll.setVisibility(View.GONE);
        if (bottomButtonsRow != null)
            bottomButtonsRow.setVisibility(View.GONE);
        if (controlPanel != null)
            controlPanel.setVisibility(View.GONE);
        if (cameraPreviewOverlay != null) {
            cameraPreviewOverlay.setClickable(false);
            cameraPreviewOverlay.setFocusable(false);
            cameraPreviewOverlay.bringToFront();
        }
        if (cameraPreviewBottom != null) {
            cameraPreviewBottom.setClickable(true);
            cameraPreviewBottom.setFocusable(true);
            cameraPreviewBottom.setFocusableInTouchMode(true);
            cameraPreviewBottom.bringToFront();
            cameraPreviewBottom.requestLayout();
        }
        if (cameraPreviewCancelButton != null) {
            cameraPreviewCancelButton.requestFocus();
            cameraPreviewCancelButton.setSelected(true);
        }
        if (cameraPreviewTakeButton != null) {
            cameraPreviewTakeButton.setSelected(false);
        }
    }

    /**
     * 关闭相机后恢复主界面内容
     */
    private void showAllMainContentAfterCamera() {
        if (titleText != null)
            titleText.setVisibility(View.VISIBLE);
        if (optionsScroll != null)
            optionsScroll.setVisibility(View.VISIBLE);
        if (bottomButtonsRow != null)
            bottomButtonsRow.setVisibility(View.VISIBLE);
        if (controlPanel != null)
            controlPanel.setVisibility(View.VISIBLE);
        // 返回巡检界面时，确保相机预览容器保持隐藏，避免从指导书/通话返回后意外恢复显示
        if (cameraPreviewOverlay != null) {
            cameraPreviewOverlay.setVisibility(View.GONE);
            cameraPreviewOverlay.setAlpha(0f);
        }
        if (cameraPreview != null) {
            cameraPreview.setVisibility(View.GONE);
            cameraPreview.setAlpha(0f);
        }
        updateVisualFocus();
    }

    /**
     * 创建图片文件
     */
    private File createImageFile() {
        try {
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            String imageFileName = "JPEG_" + timeStamp + "_";
            File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            if (storageDir == null) {
                storageDir = new File(getFilesDir(), "Pictures");
                if (!storageDir.exists()) {
                    storageDir.mkdirs();
                }
            }
            // 清理旧的临时文件
            cleanOldTempFiles(storageDir);
            return File.createTempFile(imageFileName, ".jpg", storageDir);
        } catch (IOException e) {
            Log.e("CheckActivityBase", "创建图片文件失败", e);
            return null;
        }
    }

    /**
     * 清理旧的临时文件
     */
    private void cleanOldTempFiles(File storageDir) {
        try {
            File[] files = storageDir.listFiles();
            if (files != null) {
                long currentTime = System.currentTimeMillis();
                long oneDayAgo = currentTime - (24 * 60 * 60 * 1000); // 24小时前

                for (File file : files) {
                    if (file.getName().startsWith("JPEG_") && file.lastModified() < oneDayAgo) {
                        boolean deleted = file.delete();
                        if (deleted) {
                            Log.d("CheckActivityBase", "已删除旧临时文件: " + file.getName());
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.w("CheckActivityBase", "清理旧临时文件失败", e);
        }
    }

    /**
     * 上传图片到服务器
     */
    private void uploadImageToServer(File imageFile) {
        final int imagePage=currentPage;
        if (imageFile == null || !imageFile.exists()) {
            showToast("图片文件不存在");
            return;
        }
        UserInfoManager userInfoManager = new UserInfoManager(this);
        String token = userInfoManager.getToken();
        if (token == null || token.isEmpty()) {
            showToast("用户未登录，请先登录");
            return;
        }
        try {
            // 创建RequestBody
            RequestBody requestFile = RequestBody.create(imageFile, MediaType.parse("image/jpeg"));
            MultipartBody.Part filePart = MultipartBody.Part.createFormData("file", imageFile.getName(), requestFile);
            // 创建API服务（使用专门的文件上传客户端）
            FileUploadService fileUploadService = RetrofitClient.getFileUploadClient().create(FileUploadService.class);
            Call<LoginResponse<String>> call = fileUploadService.uploadImage(token, filePart);
            uploadsInProgress++;
            call.enqueue(new retrofit2.Callback<LoginResponse<String>>() {
                @Override
                public void onResponse(Call<LoginResponse<String>> call,
                                       retrofit2.Response<LoginResponse<String>> response) {
                    uploadsInProgress--;
                    if (!response.isSuccessful()) {
                        Log.e("CheckActivityBase", "图片上传失败，状态码: " + response.code());
                        showToast("图片上传失败（HTTP " + response.code() + "）");
                        return;
                    }

                    LoginResponse<String> result = response.body();
                    if (result == null) {
                        showToast("图片上传失败：没有收到服务器结果");
                        return;
                    }
                    if (!Integer.valueOf(200).equals(result.getCode())) {
                        String message = result.getMessage();
                        if (Integer.valueOf(202).equals(result.getCode())) {
                            message = "登录已失效，请重新登录后再上传";
                        }
                        Log.w("CheckActivityBase", "图片上传被拒绝，业务状态码: " + result.getCode());
                        showToast(message == null || message.isEmpty() ? "图片上传失败" : "图片上传失败：" + message);
                        return;
                    }

                    String imageUrl = result.getData();
                    if (imageUrl == null || imageUrl.trim().isEmpty()) {
                        showToast("图片上传失败：服务器未返回照片地址");
                        return;
                    }
                    if(progressDiscarded)return;
                    if(flowBook!=null){
                        String key="photos."+imagePage;
                        com.google.gson.JsonArray urls=JsonParser.parseString(flowTask.getString(key,"[]")).getAsJsonArray();
                        urls.add(imageUrl);
                        flowTask.edit().putString(key,urls.toString()).apply();
                        showToast("照片已关联第 "+imagePage+" 题");
                        return;
                    }
                    if (saveImageInfoToLocal(imageUrl)) {
                        Log.i("CheckActivityBase", "图片上传成功");
                        showToast("图片上传成功");
                    }
                }

                @Override
                public void onFailure(Call<LoginResponse<String>> call, Throwable t) {
                    uploadsInProgress--;
                    Log.e("CheckActivityBase", "网络请求失败: " + t.getMessage());
                    runOnUiThread(() -> {
                        showToast("图片上传失败: " + t.getMessage());
                    });
                }
            });

        } catch (Exception e) {
            Log.e("CheckActivityBase", "上传图片异常", e);
            showToast("上传图片时发生错误");
        }
    }

    /**
     * 保存图片信息到本地SharedPreferences
     */
    private boolean saveImageInfoToLocal(String imageUrl) {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            // 获取当前图片数量
            int imageCount = prefs.getInt(KEY_IMAGE_COUNT, 0);
            int newImageIndex = imageCount + 1;
            // 获取当前时间
            String currentTime = getCurrentTime();
            // 保存图片信息
            editor.putString(KEY_IMAGE_URL_PREFIX + newImageIndex, imageUrl);
            editor.putString(KEY_IMAGE_TIME_PREFIX + newImageIndex, currentTime);
            // 更新图片数量
            editor.putInt(KEY_IMAGE_COUNT, newImageIndex);
            // 提交更改
            boolean success = editor.commit();
            if (success) {
                Log.d("CheckActivityBase", "图片信息已保存到本地: " + imageUrl);
                // showToast("图片信息已保存到本地");
                // 打印所有本地图片信息（用于调试）
                printAllLocalImageInfo();
            } else {
                Log.e("CheckActivityBase", "保存图片信息到本地失败");
                showToast("图片保存失败");
            }
            return success;

        } catch (Exception e) {
            Log.e("CheckActivityBase", "保存图片信息异常", e);
            showToast("图片保存失败");
            return false;
        }
    }

    /**
     * 获取所有本地保存的图片信息
     */
    public List<ImageInfo> getAllLocalImageInfo() {
        List<ImageInfo> imageInfoList = new ArrayList<>();
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            int imageCount = prefs.getInt(KEY_IMAGE_COUNT, 0);

            for (int i = 1; i <= imageCount; i++) {
                String imageUrl = prefs.getString(KEY_IMAGE_URL_PREFIX + i, "");
                String uploadTime = prefs.getString(KEY_IMAGE_TIME_PREFIX + i, "");
                ImageInfo imageInfo = new ImageInfo(imageUrl, uploadTime);
                imageInfoList.add(imageInfo);
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "读取本地图片信息失败", e);
        }
        return imageInfoList;
    }

    /**
     * 打印所有本地图片信息（用于调试）
     */
    public void printAllLocalImageInfo() {
        List<ImageInfo> imageInfoList = getAllLocalImageInfo();
        Log.d("CheckActivityBase", "=== 本地图片信息 ===");
        Log.d("CheckActivityBase", "总数量: " + imageInfoList.size());
        for (int i = 0; i < imageInfoList.size(); i++) {
            ImageInfo imageInfo = imageInfoList.get(i);
            Log.d("CheckActivityBase", "图片 " + (i + 1) + ":");
            Log.d("CheckActivityBase", "  URL: " + imageInfo.getImageUrl());
            Log.d("CheckActivityBase", "  上传时间: " + imageInfo.getUploadTime());
        }
        Log.d("CheckActivityBase", "=== 结束 ===");
    }

    /**
     * 检查用户登录状态，如果未登录则跳转到登录界面
     *
     * @return true 如果用户已登录，false 如果用户未登录（已跳转到登录界面）
     */
    private boolean checkUserLoginStatus() {
        UserInfoManager userInfoManager = new UserInfoManager(this);
        Integer userId = userInfoManager.getUserId();
        if (userId == null || userId == -1) {
            // 用户未登录，跳转到登录界面并提示
            showToast("用户未登录，请先登录");
            Intent intent = new Intent(CheckActivityBase.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish(); // 结束当前Activity
            return false;
        }
        return true;
    }

    /**
     * 清空本地SharedPreferences中的所有图片文件信息
     */
    public void clearAllLocalImageInfo() {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            // 获取当前图片数量
            int imageCount = prefs.getInt(KEY_IMAGE_COUNT, 0);
            // 删除所有图片URL和时间信息
            for (int i = 1; i <= imageCount; i++) {
                editor.remove(KEY_IMAGE_URL_PREFIX + i);
                editor.remove(KEY_IMAGE_TIME_PREFIX + i);
            }
            // 重置图片数量为0
            editor.putInt(KEY_IMAGE_COUNT, 0);
            // 提交更改
            boolean success = editor.commit();
            if (success) {
                Log.d("CheckActivityBase", "已清空所有本地图片信息，共清空 " + imageCount + " 张图片");
            } else {
                Log.e("CheckActivityBase", "清空本地图片信息失败");
            }

        } catch (Exception e) {
            Log.e("CheckActivityBase", "清空本地图片信息异常", e);
        }
    }

    /**
     * 根据当前页面收集答案（只保存到本地，不提交到后端）
     */
    private void collectAnswersForCurrentPage() {
        if(flowBook!=null) {
            Integer value = collectAnswers(new String[]{"result"},0).get("result");
            if (value!=null)saveSingleAnswerToLocal("result",value,getCurrentGroupId());
            return;
        }
        // 获取当前问题所属的组ID
        int groupId = getCurrentGroupId();
        if (groupId == -1) {
            return;
        }
        // 获取当前问题在组中的索引
        Integer groupStartIndex = groupStartIndices.get(groupId);
        if (groupStartIndex == null) {
            return;
        }

        int questionIndexInGroup = currentQuestionIndex - groupStartIndex;

        // 根据组ID收集答案
        Map<String, Integer> answerMap = null;
        String[] questionCodes = null;

        switch (groupId) {
            case 1:
                questionCodes = new String[] {
                        "fanCabinet", "nameplate", "deviceConnection",
                        "cabinetDoorPanel", "cableFastening", "groundingUnit"
                };
                answerMap = collectAnswers(questionCodes, questionIndexInGroup);
                break;
            case 2:
                questionCodes = new String[] {
                        "powerTerminal", "voltageMeasurement", "heatPhenomenon", "fanDustRemoval"
                };
                answerMap = collectAnswers(questionCodes, questionIndexInGroup);
                break;
            case 3:
                questionCodes = new String[] {
                        "hostLight", "maintenanceSoftware", "fiberCommunicationStatus", "networkCommunicationStatus",
                        "securityCommunicationStatus", "responderCommunicationStatus"
                };
                answerMap = collectAnswers(questionCodes, questionIndexInGroup);
                break;
            case 4:
                questionCodes = new String[] {
                        "switchStatus", "powerIndicator", "opticalPortIndicator",
                        "electricalPortIndicator", "wiringStatus"
                };
                answerMap = collectAnswers(questionCodes, questionIndexInGroup);
                break;
            case 5:
                questionCodes = new String[] {
                        "redundancyTest", "counterValue", "outputAutoSwitch",
                        "deviceStatus", "connectionLineStatus", "alarmInfo"
                };
                answerMap = collectAnswers(questionCodes, questionIndexInGroup);
                break;
            default:
                return;
        }

        if (answerMap == null || questionCodes == null || questionIndexInGroup >= questionCodes.length) {
            return;
        }

        // 只保存当前问题的答案到本地
        String questionCode = questionCodes[questionIndexInGroup];

        // 检查用户是否真的选择了答案
        if (answerMap.containsKey(questionCode)) {
            // 用户已选择答案，保存选择的值
            Integer answerValue = answerMap.get(questionCode);
            saveSingleAnswerToLocal(questionCode, answerValue, groupId);
        } else {
            // 用户没有选择答案，删除已保存的答案（如果有）
            clearLocalAnswerForCurrentPage();
        }
    }

    /**
     * 保存单个问题的答案到本地
     */
    private void saveSingleAnswerToLocal(String questionCode, Integer answerValue, int groupId) {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();

            // 创建JSON对象保存答案
            JsonObject answerJson = new JsonObject();
            answerJson.addProperty(questionCode, answerValue);
            answerJson.addProperty("groupId", groupId);
            answerJson.addProperty("questionIndex", currentQuestionIndex);
            answerJson.addProperty("pageNumber", currentPage);
            if (currentSessionId == null) {
                currentSessionId = generateNewSessionId();
            }
            answerJson.addProperty("sessionId", currentSessionId);

            // 保存到本地
            String answerData = answerJson.toString();
            editor.putString("local_answer_" + currentPage, answerData);
            editor.putString("local_answer_time_" + currentPage, getCurrentTime());
            boolean success = editor.commit();

            if (success) {
                Log.d("CheckActivityBase", "单个问题答案已保存到本地，页面: " + currentPage + ", 问题: " + questionCode);
            } else {
                Log.e("CheckActivityBase", "保存单个问题答案失败");
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "保存单个问题答案异常", e);
        }
    }

    /**
     * 获取本地保存的单个问题答案
     */
    private JsonObject getLocalAnswer(int pageNumber) {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            // 获取数据
            String answerData = prefs.getString("local_answer_" + pageNumber, "");
            // {"fanCabinet":1,"groupId":1,"questionIndex":0,"pageNumber":1,"sessionId":"1e86d607-a3c9-4a74-a09b-1866e542e801"}
            // {"cabinetDoorPanel":1,"groupId":1,"questionIndex":3,"pageNumber":4,"sessionId":"1e86d607-a3c9-4a74-a09b-1866e542e801"}
            // {"powerTerminal":1,"groupId":2,"questionIndex":6,"pageNumber":7,"sessionId":"1e86d607-a3c9-4a74-a09b-1866e542e801"}
            if (!answerData.isEmpty()) {
                JsonObject storedAnswer = JsonParser.parseString(answerData).getAsJsonObject();
                if (storedAnswer.has("sessionId") && currentSessionId != null) {
                    String storedSessionId = storedAnswer.get("sessionId").getAsString();
                    if (currentSessionId.equals(storedSessionId)) {
                        return storedAnswer;
                    } else {
                        Log.d("CheckActivityBase", "页面 " + pageNumber + " 的本地答案属于旧会话，已忽略");
                    }
                } else {
                    Log.d("CheckActivityBase", "页面 " + pageNumber + " 的本地答案缺少会话信息，视为历史数据");
                }
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "获取本地答案异常", e);
        }
        return null;
    }

    /**
     * 清除当前页面的本地答案
     */
    private void clearLocalAnswerForCurrentPage() {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.remove("local_answer_" + currentPage);
            editor.remove("local_answer_time_" + currentPage);
            boolean success = editor.commit();
            if (success) {
                Log.d("CheckActivityBase", "已清除第" + currentPage + "页的本地答案（用户未选择答案）");
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "清除本地答案异常", e);
        }
    }

    /**
     * 通用答案收集方法
     */
    private Map<String, Integer> collectAnswers(String[] questionCodes, Integer targetQuestionIndex) {
        Map<String, Integer> answerMap = new HashMap<>();
        // 单题模式：只采集当前题目的RadioGroup值
        if (targetQuestionIndex != null) {
            if (targetQuestionIndex < 0 || targetQuestionIndex >= questionCodes.length) {
                return answerMap;
            }
            if (allRadioGroups.isEmpty()) {
                return answerMap;
            }
            RadioGroup currentGroup = allRadioGroups.get(0);
            if (currentGroup == null) {
                return answerMap;
            }
            int selectedId = currentGroup.getCheckedRadioButtonId();
            if (selectedId != -1) {
                RadioButton selected = findViewById(selectedId);
                if (selected != null) {
                    int value = "正常".equals(selected.getText().toString()) ? 1 : 0;
                    answerMap.put(questionCodes[targetQuestionIndex], value);
                }
            }
            return answerMap;
        }
        int questionIndex = 0;
        for (int i = 0; i < container.getChildCount(); i++) {
            if (container.getChildAt(i) instanceof RadioGroup) {
                RadioGroup radioGroup = (RadioGroup) container.getChildAt(i);
                int selectedId = radioGroup.getCheckedRadioButtonId();
                if (selectedId != -1) {
                    RadioButton selected = findViewById(selectedId);
                    String answer = selected.getText().toString();
                    int value = "正常".equals(answer) ? 1 : 0;
                    if (questionIndex < questionCodes.length) {
                        answerMap.put(questionCodes[questionIndex], value);
                        questionIndex++;
                    }
                }
            }
        }
        return answerMap;
    }

    /**
     * 智能选择最佳摄像头（支持电脑环境）
     */
    private CameraSelector selectBestCamera(ProcessCameraProvider cameraProvider) {
        try {
            // 首先尝试后置摄像头
            CameraSelector backSelector = new CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                    .build();

            // 检查是否有可用的后置摄像头
            if (cameraProvider.hasCamera(backSelector)) {
                Log.d("CheckActivityBase", "使用后置摄像头");
                return backSelector;
            }
        } catch (Exception e) {
            Log.w("CheckActivityBase", "后置摄像头不可用", e);
        }

        try {
            // 尝试前置摄像头（电脑通常只有前置摄像头）
            CameraSelector frontSelector = new CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
                    .build();

            if (cameraProvider.hasCamera(frontSelector)) {
                Log.d("CheckActivityBase", "使用前置摄像头");
                return frontSelector;
            }
        } catch (Exception e) {
            Log.w("CheckActivityBase", "前置摄像头不可用", e);
        }

        try {
            // 最后尝试默认摄像头（任何可用的摄像头）
            CameraSelector defaultSelector = CameraSelector.DEFAULT_BACK_CAMERA;
            if (cameraProvider.hasCamera(defaultSelector)) {
                Log.d("CheckActivityBase", "使用默认后置摄像头");
                return defaultSelector;
            }
        } catch (Exception e) {
            Log.w("CheckActivityBase", "默认后置摄像头不可用", e);
        }

        try {
            // 尝试默认前置摄像头
            CameraSelector defaultFrontSelector = CameraSelector.DEFAULT_FRONT_CAMERA;
            if (cameraProvider.hasCamera(defaultFrontSelector)) {
                Log.d("CheckActivityBase", "使用默认前置摄像头");
                return defaultFrontSelector;
            }
        } catch (Exception e) {
            Log.w("CheckActivityBase", "默认前置摄像头不可用", e);
        }

        // 如果所有选择都失败，返回默认后置摄像头（让系统处理）
        Log.w("CheckActivityBase", "所有摄像头选择失败，使用默认后置摄像头");
        return CameraSelector.DEFAULT_BACK_CAMERA;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
            @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // 已授予相机权限：不自动启动视频预览，等待用户拍照时懒初始化
                showToast("相机权限已授予");
            } else {
                showToast("没有相机权限");
            }
        } else if (requestCode == STORAGE_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                takePicture();
            } else {
                showToast("没有存储权限");
            }
        }
    }

    // 翻页
    private int currentPage = 1;
    private final int maxPage = 5;

    // 图片预览模式相关
    private boolean isPreviewMode = false;
    private int currentPreviewSelectedIndex = 0; // 0=重拍,1=确认,2=取消

    @SuppressLint("LongLogTag")
    private void onPrevPage() {
        // 如果当前在组预览模式，返回到组的最后一个问题（编辑模式）
        if (isGroupPreviewMode && previewGroupId != -1) {

            // 获取当前组的最后一个问题的索引
            Integer groupStartIndex = groupStartIndices.get(previewGroupId);
            if (groupStartIndex != null) {
                String[] groupQuestions = questionList.get(previewGroupId);
                if (groupQuestions != null && groupQuestions.length > 1) {
                    int groupQuestionCount = groupQuestions.length - 1;
                    int groupEndIndex = groupStartIndex + groupQuestionCount - 1;

                    // 退出预览模式
                    isGroupPreviewMode = false;
                    previewGroupId = -1;

                    // 返回到组的最后一个问题
                    currentQuestionIndex = groupEndIndex;
                    Log.d("currentQuestionIndex", String.valueOf(currentQuestionIndex));
                    currentPage = currentQuestionIndex + 1;

                    // 更新问题数组，只包含当前问题
                    questions = new String[] { groupTitles.get(currentQuestionIndex),
                            allQuestions.get(currentQuestionIndex) };
                    updateList(questions);

                    // 尝试加载保存的数据（仅在允许历史预填时）
                    if (enableHistoryPrefill) {
                        String savedResponseData = getSavedApiResponse(currentPage);
                        if (!savedResponseData.isEmpty()) {
                            fillAnswersFromApiResponse(savedResponseData);
                            // showToast("已加载第" + currentPage + "页的保存数据");
                        }
                    }
                }
            }
            return;
        }

        // 正常模式：返回上一个问题
        if (currentQuestionIndex > 0) {
            // 保存当前问题的回答
            collectAnswersForCurrentPage();

            currentQuestionIndex--;
            currentPage = currentQuestionIndex + 1; // 页面与问题一一对应

            // 更新问题数组，只包含当前问题
            questions = new String[] { groupTitles.get(currentQuestionIndex), allQuestions.get(currentQuestionIndex) };
            updateList(questions);

            // 尝试加载保存的数据（仅在允许历史预填时）
            if (enableHistoryPrefill) {
                String savedResponseData = getSavedApiResponse(currentPage);
                if (!savedResponseData.isEmpty()) {
                    fillAnswersFromApiResponse(savedResponseData);
                    // showToast("已加载第" + currentPage + "页的保存数据");
                }
            }
        } else {
            Toast.makeText(this, "已经是第一个问题", Toast.LENGTH_SHORT).show();
        }
    }

    // 开启扫描
    private void onStartScan() {
        if (cameraProvider == null) {
            showToast("摄像头未启动，无法进行扫描");
            return;
        }

        startScanProcess();
    }

    /**
     * 开始扫描过程
     */
    private void startScanProcess() {
        if (scanOverlay != null) {
            scanOverlay.setVisibility(View.VISIBLE);
        }

        isScanMode = true;
        setInspectionSpacing(false);
        if (titleText != null)
            titleText.setVisibility(View.GONE);
        if (optionsScroll != null)
            optionsScroll.setVisibility(View.GONE);
        if (bottomButtonsRow != null)
            bottomButtonsRow.setVisibility(View.GONE);
        currentScanSelectedIndex = 0;
        updateScanResultFocus();

        View root = cameraPreview != null ? cameraPreview : getWindow().getDecorView();
        root.postDelayed(() -> {
            if (scanOverlay != null) {
                scanOverlay.setVisibility(View.GONE);
            }
            showToast("扫描成功");
            if (itemName != null)
                itemName.setText("名称：设备A");
            if (itemCode != null)
                itemCode.setText("编号：NO-20251006");
            if (itemLocation != null)
                itemLocation.setText("位置：机柜1-层2");
            if (scanResultPanel != null)
                scanResultPanel.setVisibility(View.VISIBLE);
            updateScanResultFocus();
        }, 3000);
    }

    private void onScanResultSelected(boolean isNormal) {
        handleConfirmation(isNormal ? "正常" : "异常");
    }

    private void onScanContinue() {
        // 继续扫描：隐藏结果表，只显示扫描框
        if (scanResultPanel != null)
            scanResultPanel.setVisibility(View.GONE);
        if (scanOverlay != null)
            scanOverlay.setVisibility(View.VISIBLE);
        if (itemName != null)
            itemName.setText("名称：-");
        if (itemCode != null)
            itemCode.setText("编号：-");
        if (itemLocation != null)
            itemLocation.setText("位置：-");
        View root = cameraPreview != null ? cameraPreview : getWindow().getDecorView();
        root.postDelayed(() -> {
            if (scanOverlay != null)
                scanOverlay.setVisibility(View.GONE);
            Toast.makeText(this, "扫描成功", Toast.LENGTH_SHORT).show();
            if (itemName != null)
                itemName.setText("名称：设备A");
            if (itemCode != null)
                itemCode.setText("编号：NO-20251006");
            if (itemLocation != null)
                itemLocation.setText("位置：机柜1-层2");
            if (scanResultPanel != null)
                scanResultPanel.setVisibility(View.VISIBLE);
            currentScanSelectedIndex = 0;
            updateScanResultFocus();
        }, 3000);
    }

    private void onScanBack() {
        // 返回：退出扫描模式，恢复原检查表
        isScanMode = false;
        if (scanOverlay != null)
            scanOverlay.setVisibility(View.GONE);
        if (scanResultPanel != null)
            scanResultPanel.setVisibility(View.GONE);
        if (titleText != null)
            titleText.setVisibility(View.VISIBLE);
        if (optionsScroll != null)
            optionsScroll.setVisibility(View.VISIBLE);
        if (bottomButtonsRow != null)
            bottomButtonsRow.setVisibility(View.VISIBLE);
        setInspectionSpacing(!isGroupPreviewMode);
        // 恢复问卷动作行高亮
        updateVisualFocus();
    }

    /**
     * 获取当前问题所属的组ID
     */
    private int getCurrentGroupId() {
        String currentGroupTitle = groupTitles.get(currentQuestionIndex);
        for (int groupId = 1; groupId <= questionList.size(); groupId++) {
            String[] groupQuestions = questionList.get(groupId);
            if (groupQuestions != null && groupQuestions.length > 0 && groupQuestions[0].equals(currentGroupTitle)) {
                return groupId;
            }
        }
        return -1;
    }

    /**
     * 判断当前问题是否是组的最后一个问题
     */
    private boolean isLastQuestionInGroup() {
        int currentGroupId = getCurrentGroupId();
        if (currentGroupId == -1) {
            return false;
        }

        // 获取当前组的起始索引
        Integer groupStartIndex = groupStartIndices.get(currentGroupId);
        if (groupStartIndex == null) {
            return false;
        }

        // 获取当前组的问题数量（减去标题）
        String[] groupQuestions = questionList.get(currentGroupId);
        if (groupQuestions == null || groupQuestions.length <= 1) {
            return false;
        }

        int groupQuestionCount = groupQuestions.length - 1; // 减去标题
        int groupEndIndex = groupStartIndex + groupQuestionCount - 1;

        return currentQuestionIndex == groupEndIndex;
    }

    /**
     * 检查当前组的所有问题是否都已回答
     */
    private boolean areAllQuestionsInGroupAnswered() {
        int currentGroupId = getCurrentGroupId();
        if (currentGroupId == -1) {
            return false;
        }

        // 获取当前组的起始索引
        Integer groupStartIndex = groupStartIndices.get(currentGroupId);
        if (groupStartIndex == null) {
            return false;
        }

        // 获取当前组的问题数量（减去标题）
        String[] groupQuestions = questionList.get(currentGroupId);
        if (groupQuestions == null || groupQuestions.length <= 1) {
            return false;
        }

        int groupQuestionCount = groupQuestions.length - 1; // 减去标题
        int groupEndIndex = groupStartIndex + groupQuestionCount - 1;

        // 检查组内所有问题是否都已回答（有保存的API响应数据）
        for (int i = groupStartIndex; i <= groupEndIndex; i++) {
            int pageNumber = i + 1; // 页面号 = 问题索引 + 1
            String savedData = getSavedApiResponse(pageNumber);
            if (savedData == null || savedData.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private void onNextPage() {
        // 如果当前在组预览模式，不允许使用"下一步"按钮
        if (isGroupPreviewMode) {
            Toast.makeText(this, "请先确认提交本组巡检记录", Toast.LENGTH_SHORT).show();
            return;
        }

        // 检查当前问题是否已回答
        boolean isAnswered = false;
        if (!allRadioGroups.isEmpty()) {
            isAnswered = allRadioGroups.get(0).getCheckedRadioButtonId() != -1;
        }

        // 检查本地是否有保存的答案
        JsonObject localAnswer = getLocalAnswer(currentPage);
        if (!isAnswered && localAnswer == null) {
            Toast.makeText(this, "请先完成当前巡检任务", Toast.LENGTH_SHORT).show();
            return;
        }

        // 保存当前问题的回答
        collectAnswersForCurrentPage();

        // 检查是否是组的最后一个问题
        boolean isLastInGroup = isLastQuestionInGroup();

        if (isLastInGroup) {
            // 如果是组的最后一个问题，进入组预览模式
            int currentGroupId = getCurrentGroupId();
            if (currentGroupId != -1) {
                // 检查当前组的所有问题是否都已回答（不一定都提交）
                Integer groupStartIndex = groupStartIndices.get(currentGroupId);
                if (groupStartIndex != null) {
                    String[] groupQuestions = questionList.get(currentGroupId);
                    if (groupQuestions != null && groupQuestions.length > 1) {
                        int groupQuestionCount = groupQuestions.length - 1;
                        int groupEndIndex = groupStartIndex + groupQuestionCount - 1;

                        // 检查组内所有问题是否都有本地保存的答案
                        boolean allAnswered = true;
                        for (int i = groupStartIndex; i <= groupEndIndex; i++) {
                            int pageNumber = i + 1;
                            JsonObject localAnswerForQuestion = getLocalAnswer(pageNumber);
                            if (localAnswerForQuestion == null) {
                                // 如果当前问题还没有保存，检查是否已选择
                                if (i == currentQuestionIndex && !isAnswered) {
                                    allAnswered = false;
                                    break;
                                } else if (i != currentQuestionIndex) {
                                    allAnswered = false;
                                    break;
                                }
                            }
                        }

                        if (!allAnswered) {
                            Toast.makeText(this, "请先完成本组所有任务", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        // 进入预览模式
                        isGroupPreviewMode = true;
                        previewGroupId = currentGroupId;
                        updateList(new String[] {}); // 触发预览显示
                        return;
                    }
                }
            }
        }

        // 如果不是组的最后一个问题，正常进入下一个问题
        if (currentQuestionIndex < totalQuestions - 1) {
            currentQuestionIndex++;
            currentPage = currentQuestionIndex + 1; // 页面与问题一一对应

            // 更新问题数组，只包含当前问题
            questions = new String[] { groupTitles.get(currentQuestionIndex), allQuestions.get(currentQuestionIndex) };
            updateList(questions);

            // 尝试加载保存的数据（优先从本地答案加载）
            JsonObject savedLocalAnswer = getLocalAnswer(currentPage);
            if (savedLocalAnswer != null) {
                fillAnswerFromLocal(savedLocalAnswer);
                // showToast("已加载第" + currentPage + "页的本地答案");
            } else if (enableHistoryPrefill) {
                String savedResponseData = getSavedApiResponse(currentPage);
                if (!savedResponseData.isEmpty()) {
                    fillAnswersFromApiResponse(savedResponseData);
                    // showToast("已加载第" + currentPage + "页的保存数据");
                }
            }
        } else {
            Toast.makeText(this, "已经是最后一个任务", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 提交整组答案并进入下一组
     */
    private void submitGroupAnswersAndMoveToNext() {
        if (!isGroupPreviewMode || previewGroupId == -1) {
            return;
        }

        // 获取当前组的起始索引
        Integer groupStartIndex = groupStartIndices.get(previewGroupId);
        if (groupStartIndex == null) {
            return;
        }

        String[] groupQuestions = questionList.get(previewGroupId);
        if (groupQuestions == null || groupQuestions.length <= 1) {
            return;
        }

        int groupQuestionCount = groupQuestions.length - 1;
        int groupEndIndex = groupStartIndex + groupQuestionCount - 1;

        // 检查组内所有问题是否都有本地保存的答案
        boolean allAnswered = true;
        for (int i = groupStartIndex; i <= groupEndIndex; i++) {
            int pageNumber = i + 1;
            JsonObject localAnswer = getLocalAnswer(pageNumber);
            if (localAnswer == null) {
                allAnswered = false;
                break;
            }
        }

        if (!allAnswered) {
            Toast.makeText(this, "请先完成本组所有任务", Toast.LENGTH_SHORT).show();
            return;
        }

        // 检查是否是最后一组
        isLastGroup = (groupEndIndex >= totalQuestions - 1);

        // 收集整组问题的答案并统一提交到后端
        if(flowBook==null)submitGroupAnswersToBackend(previewGroupId, groupStartIndex, groupEndIndex);
        else if(isLastGroup){sendFlowRecord();return;}
        else showToast("本组已保存，最后一组统一提交");

        if (!isLastGroup) {
            // 退出预览模式
            isGroupPreviewMode = false;
            previewGroupId = -1;

            // 进入下一组问题
            if (groupEndIndex < totalQuestions - 1) {
                currentQuestionIndex = groupEndIndex + 1;
                currentPage = currentQuestionIndex + 1;

                // 更新问题数组，只包含当前问题
                questions = new String[] { groupTitles.get(currentQuestionIndex),
                        allQuestions.get(currentQuestionIndex) };
                updateList(questions);

                // 尝试加载保存的数据（优先从本地答案加载）
                JsonObject localAnswer = getLocalAnswer(currentPage);
                if (localAnswer != null) {
                    fillAnswerFromLocal(localAnswer);
                    // showToast("已加载第" + currentPage + "页的本地答案");
                } else if (enableHistoryPrefill) {
                    String savedResponseData = getSavedApiResponse(currentPage);
                    if (!savedResponseData.isEmpty()) {
                        fillAnswersFromApiResponse(savedResponseData);
                        // showToast("已加载第" + currentPage + "页的保存数据");
                    }
                }
            }
            // 注意：最后一组的处理在提交成功的回调中进行
        }

    }

    /**
     * 显示最后一组确认对话框（美化版）
     */
    private void showLastGroupConfirmDialog() {
        // 创建自定义对话框
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("提示")
                .setMessage("这是最后一组巡检任务，确认后将提交数据并返回首页")
                .setPositiveButton("确认", (dialog, which) -> {
                    // 用户确认后，提交最后一组数据
                    submitGroupAnswersAndMoveToNext();
                })
                .setNegativeButton("取消", (dialog, which) -> {
                    // 用户取消，不做任何操作
                    dialog.dismiss();
                })
                .setCancelable(false); // 不允许点击外部区域关闭对话框

        // 创建并显示对话框
        if (finalDialog != null && finalDialog.isShowing()) return;
        AlertDialog alertDialog = builder.create();
        finalDialog = alertDialog;
        alertDialog.setOnDismissListener(d -> finalDialog = null);
        alertDialog.show();

        // 自定义标题样式
        TextView titleView = alertDialog.findViewById(android.R.id.title);
        if (titleView != null) {
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16); // 适配小屏
            titleView.setTextColor(Color.parseColor("#FF6D00")); // 橙色标题
            titleView.setTypeface(null, Typeface.BOLD); // 粗体
            titleView.setPadding(dpToPx(24), dpToPx(20), dpToPx(24), dpToPx(10));
        }

        // 自定义消息内容样式
        TextView messageView = alertDialog.findViewById(android.R.id.message);
        if (messageView != null) {
            messageView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12); // 适配小屏
            messageView.setTextColor(Color.parseColor("#FFFFFF")); // 白色文字
            messageView.setLineSpacing(dpToPx(4), 1.0f); // 行间距
            messageView.setPadding(dpToPx(24), dpToPx(10), dpToPx(24), dpToPx(20));
        }

        // 自定义按钮样式
        android.widget.Button positiveButton = alertDialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (positiveButton != null) {
            positiveButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13); // 适配小屏
            positiveButton.setTextColor(Color.parseColor("#FF6D00")); // 橙色按钮文字
            positiveButton.setTypeface(null, Typeface.BOLD); // 粗体
            positiveButton.setPadding(dpToPx(30), dpToPx(15), dpToPx(30), dpToPx(15));
            positiveButton.setAllCaps(false); // 不自动转换为大写
        }

        android.widget.Button negativeButton = alertDialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        if (negativeButton != null) {
            negativeButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13); // 适配小屏
            negativeButton.setTextColor(Color.parseColor("#CCCCCC")); // 灰色按钮文字
            negativeButton.setTypeface(null, Typeface.BOLD); // 粗体
            negativeButton.setPadding(dpToPx(30), dpToPx(15), dpToPx(30), dpToPx(15));
            negativeButton.setAllCaps(false); // 不自动转换为大写
        }

        // 设置对话框背景和圆角
        if (alertDialog.getWindow() != null) {
            alertDialog.getWindow().setBackgroundDrawableResource(android.R.drawable.dialog_holo_dark_frame);
        }
    }

    /**
     * 处理最后一组提交成功后的逻辑
     */
    private void handleLastGroupSubmissionSuccess() {
        if (isLastGroup) {
            // 重置标志
            isLastGroup = false;
            // 显示成功提示
            Toast.makeText(this, "所有巡检任务已完成", Toast.LENGTH_SHORT).show();
            // 跳转到首页并结束当前Activity
            Intent intent = new Intent(CheckActivityBase.this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            // 清除所有保存的API响应数据
            clearAllApiResponseData();
            // 清空本地SharedPreferences中的所有图片文件信息
            clearAllLocalImageInfo();
            finish(); // 结束当前Activity
        }
    }

    /**
     * 收集整组问题的答案并统一提交到后端
     */
    private void submitGroupAnswersToBackend(int groupId, int groupStartIndex, int groupEndIndex) {
        // 从本地收集所有问题的答案
        Map<String, Integer> allAnswers = new HashMap<>();
        for (int i = groupStartIndex; i <= groupEndIndex; i++) {
            int pageNumber = i + 1;
            JsonObject localAnswer = getLocalAnswer(pageNumber);
            if (localAnswer != null) {
                // 提取答案值
                for (String key : localAnswer.keySet()) {
                    // 跳过元数据字段
                    if (!key.equals("groupId") && !key.equals("questionIndex") && !key.equals("pageNumber")
                            && !key.equals("sessionId") && !key.equals("timestamp")) {
                        try {
                            // 检查是否是整数类型
                            if (localAnswer.get(key).isJsonPrimitive()) {
                                int value = localAnswer.get(key).getAsInt();
                                allAnswers.put(key, value);
                            }
                        } catch (Exception e) {
                            // 忽略非整数字段，不输出错误日志
                            Log.d("CheckActivityBase", "跳过非整数字段: " + key);
                        }
                    }
                }
            }
        }

        // 根据组ID提交答案
        switch (groupId) {
            case 1:
                submitCabinetGroupAnswers(groupId, allAnswers, groupStartIndex);
                break;
            case 2:
                submitElectricGroupAnswers(groupId, allAnswers, groupStartIndex);
                break;
            case 3:
                submitHostGroupAnswers(allAnswers, groupStartIndex);
                break;
            case 4:
                submitNetworkGroupAnswers(allAnswers, groupStartIndex);
                break;
            case 5:
                submitExperimentGroupAnswers(allAnswers, groupStartIndex);
                break;
            default:
                Toast.makeText(this, "未知巡检任务", Toast.LENGTH_SHORT).show();
                break;
        }
    }

    /**
     * 提交机柜检修整组答案到后端
     */
    private void submitCabinetGroupAnswers(int groupId, Map<String, Integer> allAnswers, int groupStartIndex) {
        String[] questionCodes = {
                "fanCabinet", "nameplate", "deviceConnection",
                "cabinetDoorPanel", "cableFastening", "groundingUnit"
        };
        try {
            CabinetUpdateRequest request = new CabinetUpdateRequest();

            for (String code : questionCodes) {
                Integer value = null;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    value = allAnswers.getOrDefault(code, 0);
                }
                switch (code) {
                    case "fanCabinet":
                        request.setFanCabinet(value);
                        break;
                    case "nameplate":
                        request.setNameplate(value);
                        break;
                    case "deviceConnection":
                        request.setDeviceConnection(value);
                        break;
                    case "cabinetDoorPanel":
                        request.setCabinetDoorPanel(value);
                        break;
                    case "cableFastening":
                        request.setCableFastening(value);
                        break;
                    case "groundingUnit":
                        request.setGroundingUnit(value);
                        break;
                }
            }
            request.setPreviousTaskType(0);
            request.setRemark(voiceRemark != null ? voiceRemark : "");
            // 检查用户登录状态
            if (!checkUserLoginStatus()) {
                return;
            }
            UserInfoManager userInfoManager = new UserInfoManager(this);
            Integer userId = userInfoManager.getUserId();
            request.setUserId(userId);
            // 收集组内所有问题的图片
            List<ImageInfo> imageInfoList = getAllLocalImageInfo();
            if (!imageInfoList.isEmpty()) {
                ImageInfo latestImage = imageInfoList.get(imageInfoList.size() - 1);
                request.setPhotoUrl(latestImage.getImageUrl());
            } else {
                request.setPhotoUrl("");
            }
            request.setTaskType(1);
            String token = userInfoManager.getToken();

            // 检查是否已提交过（以组ID为页面编号）
            int firstPageInGroup = groupId;
            String response = getSavedApiResponse(firstPageInGroup);
            if (response.isEmpty()) {
                sendGroupInsertRequest(token, request, firstPageInGroup);
            } else {
                JsonObject jsonObject = JsonParser.parseString(response).getAsJsonObject();
                int cabinetId = jsonObject.get("cabinetId").getAsInt();
                request.setCabinetId(cabinetId);
                sendGroupUpdateRequest(token, request, firstPageInGroup);
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "提交机柜检修答案失败", e);
            Toast.makeText(this, "提交失败，请重试", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 提交电源设备检修整组答案到后端
     */
    private void submitElectricGroupAnswers(int groupId, Map<String, Integer> allAnswers, int groupStartIndex) {
        // 本地保存的问题代码（与collectAnswersForCurrentPage中的代码一致）
        String[] localQuestionCodes = {
                "powerTerminal", "voltageMeasurement", "heatPhenomenon", "fanDustRemoval"
        };
        // API请求的问题代码
        String[] apiQuestionCodes = {
                "electricPlug", "voltageValue", "overheatingPhenomenon", "electricFan"
        };
        try {
            ElectricUpdateRequest request = new ElectricUpdateRequest();

            // 设置问题答案并统计正常和异常数量
            int normalNum = 0;
            int exceptionNum = 0;
            for (int i = 0; i < localQuestionCodes.length; i++) {
                String localCode = localQuestionCodes[i];
                String apiCode = apiQuestionCodes[i];
                // 从本地保存的答案中获取值
                Integer value = null;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    value = allAnswers.getOrDefault(localCode, 0);
                }

                // 根据API代码设置请求字段
                switch (apiCode) {
                    case "electricPlug":
                        request.setElectricPlug(value);
                        break;
                    case "voltageValue":
                        request.setVoltageValue(value);
                        break;
                    case "overheatingPhenomenon":
                        request.setOverheatingPhenomenon(value);
                        break;
                    case "electricFan":
                        request.setElectricFan(value);
                        break;
                }
                // 统计正常和异常数量（1表示正常，0或其他表示异常）
                if (value != null && value == 1) {
                    normalNum++;
                } else {
                    exceptionNum++;
                }
            }

            // 设置统计信息
            request.setElectricNormalNum(normalNum);
            request.setElectricExceptionNum(exceptionNum);
            request.setElectricIsNormal(exceptionNum == 0 ? 1 : 0); // 如果全部正常则为1，否则为0

            request.setPreviousTaskType(1); // 前一个任务类型是机柜检修（1）
            request.setRemark(voiceRemark != null ? voiceRemark : "");
            request.setIsDelete(0);

            // 检查用户登录状态
            if (!checkUserLoginStatus()) {
                return;
            }
            UserInfoManager userInfoManager = new UserInfoManager(this);
            Integer userId = userInfoManager.getUserId();
            request.setUserId(userId);

            // 获取前一个任务ID（从机柜检修组获取）
            Integer firstGroupStartIndex = groupStartIndices.get(1); // 第一组是机柜检修
            if (firstGroupStartIndex != null) {
                int firstPageInFirstGroup = firstGroupStartIndex + 1;
                String firstGroupResponse = getSavedApiResponse(firstPageInFirstGroup);
                if (!firstGroupResponse.isEmpty()) {
                    try {
                        JsonObject jsonObject = JsonParser.parseString(firstGroupResponse).getAsJsonObject();
                        if (jsonObject.has("cabinetId")) {
                            int cabinetId = jsonObject.get("cabinetId").getAsInt();
                            request.setPreviousTaskId(cabinetId);
                        }
                    } catch (Exception e) {
                        Log.e("CheckActivityBase", "解析机柜检修响应失败", e);
                    }
                }
            }

            // 收集组内所有问题的图片
            List<ImageInfo> imageInfoList = getAllLocalImageInfo();
            if (!imageInfoList.isEmpty()) {
                ImageInfo latestImage = imageInfoList.get(imageInfoList.size() - 1);
                request.setPhotoUrl(latestImage.getImageUrl());
            } else {
                request.setPhotoUrl("");
            }

            request.setTaskType(2); // 电源设备组任务类型为2
            String token = userInfoManager.getToken();

            // 检查是否已提交过（以组ID为页面编号）
            int firstPageInGroup = groupId;
            String response = getSavedApiResponse(firstPageInGroup);
            if (response.isEmpty()) {
                sendElectricInsertRequest(token, request, firstPageInGroup);
            } else {
                JsonObject jsonObject = JsonParser.parseString(response).getAsJsonObject();
                int electricId = jsonObject.get("electricId").getAsInt();
                request.setElectricId(electricId);
                sendElectricUpdateRequest(token, request, firstPageInGroup);
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "提交电源设备检修答案失败", e);
            Toast.makeText(this, "提交失败，请重试", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 提交主机检修整组答案到后端
     */
    private void submitHostGroupAnswers(Map<String, Integer> allAnswers, int groupStartIndex) {
        String[] questionCodes = {
                "hostLight", "maintenanceSoftware", "fiberCommunicationStatus", "networkCommunicationStatus",
                "securityCommunicationStatus", "responderCommunicationStatus"
        };

        try {
            HostUpdateRequest request = new HostUpdateRequest();
            int normalNum = 0;
            int exceptionNum = 0;

            for (String code : questionCodes) {
                Integer value = null;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    value = allAnswers.getOrDefault(code, 0);
                }
                if (value != null && value == 1) {
                    normalNum++;
                } else {
                    exceptionNum++;
                }

                switch (code) {
                    case "hostLight":
                        request.setHostLight(value);
                        break;
                    case "maintenanceSoftware":
                        request.setMaintenanceSoftware(value);
                        break;
                    case "fiberCommunicationStatus":
                        request.setFiberCommunicationStatus(value);
                        break;
                    case "networkCommunicationStatus":
                        request.setNetworkCommunicationStatus(value);
                        break;
                    case "securityCommunicationStatus":
                        request.setSecurityCommunicationStatus(value);
                        break;
                    case "responderCommunicationStatus":
                        request.setResponderCommunicationStatus(value);
                        break;
                }
            }

            request.setHostNormalNum(normalNum);
            request.setHostExceptionNum(exceptionNum);
            request.setHostIsNormal(exceptionNum == 0 ? 1 : 0);
            request.setRemark(voiceRemark != null ? voiceRemark : "");
            request.setIsDelete(0);
            request.setTaskType(3);
            request.setPreviousTaskType(2);

            if (!checkUserLoginStatus()) {
                return;
            }

            UserInfoManager userInfoManager = new UserInfoManager(this);
            Integer userId = userInfoManager.getUserId();
            request.setUserId(userId);
            String token = userInfoManager.getToken();

            // 关联前一组（电源设备）提交的任务ID
            String previousGroupResponse = getSavedApiResponse(2);
            if (previousGroupResponse.isEmpty()) {
                Integer electricGroupStartIndex = groupStartIndices.get(2);
                if (electricGroupStartIndex != null) {
                    int electricFirstPage = electricGroupStartIndex + 1;
                    previousGroupResponse = getSavedApiResponse(electricFirstPage);
                }
            }
            if (!previousGroupResponse.isEmpty()) {
                try {
                    JsonObject jsonObject = JsonParser.parseString(previousGroupResponse).getAsJsonObject();
                    if (jsonObject.has("electricId")) {
                        int electricId = jsonObject.get("electricId").getAsInt();
                        request.setPreviousTaskId(electricId);
                    }
                } catch (Exception e) {
                    Log.e("CheckActivityBase", "解析电源设备响应失败", e);
                }
            }

            // 收集组内所有问题的图片
            List<ImageInfo> imageInfoList = getAllLocalImageInfo();
            if (!imageInfoList.isEmpty()) {
                ImageInfo latestImage = imageInfoList.get(imageInfoList.size() - 1);
                request.setPhotoUrl(latestImage.getImageUrl());
            } else {
                request.setPhotoUrl("");
            }

            int groupId = 3;
            int firstPageInGroup = groupId;
            String response = getSavedApiResponse(firstPageInGroup);
            if (response.isEmpty()) {
                int fallbackPage = groupStartIndex + 1;
                response = getSavedApiResponse(fallbackPage);
            }

            if (response.isEmpty()) {
                sendHostInsertRequest(token, request, firstPageInGroup);
            } else {
                try {
                    JsonObject jsonObject = JsonParser.parseString(response).getAsJsonObject();
                    if (jsonObject.has("hostId")) {
                        int hostId = jsonObject.get("hostId").getAsInt();
                        request.setHostId(hostId);
                    }
                } catch (Exception e) {
                    Log.e("CheckActivityBase", "解析主机设备响应失败", e);
                }
                sendHostUpdateRequest(token, request, firstPageInGroup);
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "提交主机检修答案失败", e);
            Toast.makeText(this, "提交失败，请重试", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 提交网络设备检修整组答案到后端
     */
    private void submitNetworkGroupAnswers(Map<String, Integer> allAnswers, int groupStartIndex) {
        String[] localQuestionCodes = {
                "switchStatus", "powerIndicator", "opticalPortIndicator",
                "electricalPortIndicator", "wiringStatus"
        };
        String[] apiQuestionCodes = {
                "switchLight", "indicatorLight", "opticalPort",
                "electricalLight", "wiring"
        };

        try {
            NetworkUpdateRequest request = new NetworkUpdateRequest();
            int normalNum = 0;
            int exceptionNum = 0;

            for (int i = 0; i < localQuestionCodes.length; i++) {
                String localCode = localQuestionCodes[i];
                String apiCode = apiQuestionCodes[i];
                Integer value = null;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    value = allAnswers.getOrDefault(localCode, 0);
                }

                if (value != null && value == 1) {
                    normalNum++;
                } else {
                    exceptionNum++;
                }

                switch (apiCode) {
                    case "switchLight":
                        request.setSwitchLight(value);
                        break;
                    case "indicatorLight":
                        request.setIndicatorLight(value);
                        break;
                    case "opticalPort":
                        request.setOpticalPort(value);
                        break;
                    case "electricalLight":
                        request.setElectricalLight(value);
                        break;
                    case "wiring":
                        request.setWiring(value);
                        break;
                }
            }

            request.setNetworkNormalNum(normalNum);
            request.setNetworkExceptionNum(exceptionNum);
            request.setNetworkIsNormal(exceptionNum == 0 ? 1 : 0);
            request.setRemark(voiceRemark != null ? voiceRemark : "");
            request.setIsDelete(0);
            request.setTaskType(4);
            request.setPreviousTaskType(3);

            if (!checkUserLoginStatus()) {
                return;
            }

            UserInfoManager userInfoManager = new UserInfoManager(this);
            Integer userId = userInfoManager.getUserId();
            request.setUserId(userId);
            String token = userInfoManager.getToken();

            // 关联前一组（主机检修）的任务ID
            String previousGroupResponse = getSavedApiResponse(3);
            if (previousGroupResponse.isEmpty()) {
                Integer hostGroupStartIndex = groupStartIndices.get(3);
                if (hostGroupStartIndex != null) {
                    int hostFirstPage = hostGroupStartIndex + 1;
                    previousGroupResponse = getSavedApiResponse(hostFirstPage);
                }
            }
            if (!previousGroupResponse.isEmpty()) {
                try {
                    JsonObject jsonObject = JsonParser.parseString(previousGroupResponse).getAsJsonObject();
                    if (jsonObject.has("hostId")) {
                        int hostId = jsonObject.get("hostId").getAsInt();
                        request.setPreviousTaskId(hostId);
                    }
                } catch (Exception e) {
                    Log.e("CheckActivityBase", "解析主机检修响应失败", e);
                }
            }

            // 收集组内所有问题的图片
            List<ImageInfo> imageInfoList = getAllLocalImageInfo();
            if (!imageInfoList.isEmpty()) {
                ImageInfo latestImage = imageInfoList.get(imageInfoList.size() - 1);
                request.setPhotoUrl(latestImage.getImageUrl());
            } else {
                request.setPhotoUrl("");
            }

            int groupId = 4;
            int firstPageInGroup = groupId;
            String response = getSavedApiResponse(firstPageInGroup);
            if (response.isEmpty()) {
                int fallbackPage = groupStartIndex + 1;
                response = getSavedApiResponse(fallbackPage);
            }

            if (response.isEmpty()) {
                sendNetworkInsertRequest(token, request, firstPageInGroup);
            } else {
                try {
                    JsonObject jsonObject = JsonParser.parseString(response).getAsJsonObject();
                    if (jsonObject.has("networkId")) {
                        int networkId = jsonObject.get("networkId").getAsInt();
                        request.setNetworkId(networkId);
                    }
                } catch (Exception e) {
                    Log.e("CheckActivityBase", "解析网络设备响应失败", e);
                }
                sendNetworkUpdateRequest(token, request, firstPageInGroup);
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "提交网络设备检修答案失败", e);
            Toast.makeText(this, "提交失败，请重试", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 提交系统试验整组答案到后端
     */
    private void submitExperimentGroupAnswers(Map<String, Integer> allAnswers, int groupStartIndex) {
        String[] localQuestionCodes = {
                "redundancyTest", "counterValue", "outputAutoSwitch",
                "deviceStatus", "connectionLineStatus", "alarmInfo"
        };
        String[] apiQuestionCodes = {
                "preparationStatus", "counterLabel", "automaticSwitching",
                "equipmentDiagram", "deviceConnection", "alarmWindow"
        };

        try {
            ExperimentUpdateRequest request = new ExperimentUpdateRequest();
            int normalNum = 0;
            int exceptionNum = 0;

            for (int i = 0; i < localQuestionCodes.length; i++) {
                String localCode = localQuestionCodes[i];
                String apiCode = apiQuestionCodes[i];
                Integer value = null;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    value = allAnswers.getOrDefault(localCode, 0);
                }

                if (value != null && value == 1) {
                    normalNum++;
                } else {
                    exceptionNum++;
                }

                switch (apiCode) {
                    case "preparationStatus":
                        request.setPreparationStatus(value);
                        break;
                    case "counterLabel":
                        request.setCounterLabel(value);
                        break;
                    case "automaticSwitching":
                        request.setAutomaticSwitching(value);
                        break;
                    case "equipmentDiagram":
                        request.setEquipmentDiagram(value);
                        break;
                    case "deviceConnection":
                        request.setDeviceConnection(value);
                        break;
                    case "alarmWindow":
                        request.setAlarmWindow(value);
                        break;
                }
            }

            request.setExperimentNormalNum(normalNum);
            request.setExperimentExceptionNum(exceptionNum);
            request.setExperimentIsNormal(exceptionNum == 0 ? 1 : 0);
            request.setRemark(voiceRemark != null ? voiceRemark : "");
            request.setIsDelete(0);
            request.setTaskType(5);
            request.setPreviousTaskType(4);

            if (!checkUserLoginStatus()) {
                return;
            }

            UserInfoManager userInfoManager = new UserInfoManager(this);
            Integer userId = userInfoManager.getUserId();
            request.setUserId(userId);
            String token = userInfoManager.getToken();

            // 关联前一组（网络设备）任务ID
            String previousGroupResponse = getSavedApiResponse(4);
            if (previousGroupResponse.isEmpty()) {
                Integer networkGroupStartIndex = groupStartIndices.get(4);
                if (networkGroupStartIndex != null) {
                    int networkFirstPage = networkGroupStartIndex + 1;
                    previousGroupResponse = getSavedApiResponse(networkFirstPage);
                }
            }
            if (!previousGroupResponse.isEmpty()) {
                try {
                    JsonObject jsonObject = JsonParser.parseString(previousGroupResponse).getAsJsonObject();
                    if (jsonObject.has("networkId")) {
                        int networkId = jsonObject.get("networkId").getAsInt();
                        request.setPreviousTaskId(networkId);
                    }
                } catch (Exception e) {
                    Log.e("CheckActivityBase", "解析网络设备响应失败", e);
                }
            }

            // 收集组内所有问题的图片
            List<ImageInfo> imageInfoList = getAllLocalImageInfo();
            if (!imageInfoList.isEmpty()) {
                ImageInfo latestImage = imageInfoList.get(imageInfoList.size() - 1);
                request.setPhotoUrl(latestImage.getImageUrl());
            } else {
                request.setPhotoUrl("");
            }

            int groupId = 5;
            int firstPageInGroup = groupId;
            String response = getSavedApiResponse(firstPageInGroup);
            if (response.isEmpty()) {
                int fallbackPage = groupStartIndex + 1;
                response = getSavedApiResponse(fallbackPage);
            }

            if (response.isEmpty()) {
                sendExperimentAddRequest(token, request, firstPageInGroup);
            } else {
                try {
                    JsonObject jsonObject = JsonParser.parseString(response).getAsJsonObject();
                    if (jsonObject.has("experimentId")) {
                        int experimentId = jsonObject.get("experimentId").getAsInt();
                        request.setExperimentId(experimentId);
                    }
                } catch (Exception e) {
                    Log.e("CheckActivityBase", "解析系统试验响应失败", e);
                }
                sendExperimentUpdateRequest(token, request, firstPageInGroup);
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "提交系统试验答案失败", e);
            Toast.makeText(this, "提交失败，请重试", Toast.LENGTH_SHORT).show();
        }
    }

    // 收集机柜外观答案的方法（已废弃，保留用于兼容）
    private void collectCabinetAnswers() {
        String[] questionCodes = {
                "fanCabinet", "nameplate", "deviceConnection",
                "cabinetDoorPanel", "cableFastening", "groundingUnit"
        };
        Map<String, Integer> answerMap = collectAnswers(questionCodes, null);
        try {
            CabinetUpdateRequest request = new CabinetUpdateRequest();
            for (String code : questionCodes) {
                Integer value = answerMap.containsKey(code) ? answerMap.get(code) : 0;
                switch (code) {
                    case "fanCabinet":
                        request.setFanCabinet(value);
                        break;
                    case "nameplate":
                        request.setNameplate(value);
                        break;
                    case "deviceConnection":
                        request.setDeviceConnection(value);
                        break;
                    case "cabinetDoorPanel":
                        request.setCabinetDoorPanel(value);
                        break;
                    case "cableFastening":
                        request.setCableFastening(value);
                        break;
                    case "groundingUnit":
                        request.setGroundingUnit(value);
                        break;
                }
            }
            request.setPreviousTaskType(0);
            request.setRemark(voiceRemark != null ? voiceRemark : "");
            // 检查用户登录状态
            if (!checkUserLoginStatus()) {
                return; // 用户未登录，已跳转到登录界面
            }
            UserInfoManager userInfoManager = new UserInfoManager(this);
            Integer userId = userInfoManager.getUserId();
            request.setUserId(userId);
            List<ImageInfo> imageInfoList = getAllLocalImageInfo();
            if (!imageInfoList.isEmpty()) {
                ImageInfo latestImage = imageInfoList.get(imageInfoList.size() - 1);
                request.setPhotoUrl(latestImage.getImageUrl());
            } else {
                request.setPhotoUrl("");
            }
            request.setTaskType(1);
            String token = userInfoManager.getToken();
            // 发送请求
            String response = getSavedApiResponse(currentPage);
            if (response.isEmpty()) {
                sendInsertRequest(token, request);
            } else {
                JsonObject jsonObject = JsonParser.parseString(response).getAsJsonObject();
                int cabinetId = jsonObject.get("cabinetId").getAsInt();
                request.setCabinetId(cabinetId);
                sendUpdateRequest(token, request);
            }

        } catch (Exception e) {
            Log.e("CheckActivityBase", "构建请求体失败", e);
            Toast.makeText(this, "数据处理失败", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 修改巡检记录
     *
     * @param token
     * @param request
     */
    private void sendUpdateRequest(String token, CabinetUpdateRequest request) {
        if (token == null || token.isEmpty()) {
            Log.e("CheckActivity", "Token为空，无法发送请求");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "用户未登录，请先登录", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        // 创建API服务
        CabinetApiService cabinetApiService = RetrofitClient.getClient().create(CabinetApiService.class);
        Call<ResponseBody> call = cabinetApiService.updateCabinet(token, request);
        // 执行网络请求
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.i("CheckActivity", "修改成功");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "修改成功", Toast.LENGTH_SHORT).show();
                            // 保存响应数据到本地
                            try {
                                String responseData = response.body() != null ? response.body().string() : "";
                                Log.i("ResponseData", responseData);
                                JsonObject jsonObject = JsonParser.parseString(responseData).getAsJsonObject();
                                String data = String.valueOf(jsonObject.get("data").getAsJsonObject());
                                Log.i("data==", data);
                                saveApiResponseToLocal(data);
                                // 自动进入下一个页面
                                navigateToNextPage();
                            } catch (IOException e) {
                                Log.e("CheckActivityBase", "读取响应体失败", e);
                                showToast("保存数据失败");
                            }
                            clearAllLocalImageInfo();
                        }
                    });
                } else {
                    Log.e("CheckActivityBase", "修改失败，状态码: " + response.code());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "修改失败，请重试", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("CheckActivityBase", "网络请求失败: " + t.getMessage());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(CheckActivityBase.this, "网络连接失败，请检查网络", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    /**
     * 添加巡检记录
     *
     * @param token
     * @param requestBody
     */
    private void sendInsertRequest(String token, CabinetUpdateRequest requestBody) {
        if (token == null || token.isEmpty()) {
            Log.e("CheckActivity", "Token为空，无法发送请求");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "用户未登录，请先登录", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        // 创建API服务
        CabinetApiService cabinetApiService = RetrofitClient.getClient().create(CabinetApiService.class);
        Call<ResponseBody> call = cabinetApiService.addCabinet(token, requestBody);

        // 执行网络请求
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.i("CheckActivityBase", "添加成功");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "提交成功", Toast.LENGTH_SHORT).show();
                            // 保存响应数据到本地
                            try {
                                String responseData = response.body() != null ? response.body().string() : "";
                                Log.i("ResponseData", responseData);
                                JsonObject jsonObject = JsonParser.parseString(responseData).getAsJsonObject();
                                String data = String.valueOf(jsonObject.get("data").getAsJsonObject());
                                Log.i("data==", data);
                                saveApiResponseToLocal(data);
                                // 自动进入下一个页面
                                navigateToNextPage();
                            } catch (IOException e) {
                                Log.e("CheckActivityBase", "读取响应体失败", e);
                                showToast("保存数据失败");
                            }
                            clearAllLocalImageInfo();
                        }
                    });
                } else {
                    Log.e("CheckActivityBase", "添加失败，状态码: " + response.code());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "提交失败，请重试", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("CheckActivityBase", "网络请求失败: " + t.getMessage());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(CheckActivityBase.this, "网络连接失败，请检查网络", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    /**
     * 组提交：添加巡检记录（不自动跳转）
     */
    private void sendGroupInsertRequest(String token, CabinetUpdateRequest requestBody, int pageNumber) {
        if (token == null || token.isEmpty()) {
            Log.e("CheckActivity", "Token为空，无法发送请求");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "用户未登录，请先登录", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        // 创建API服务
        CabinetApiService cabinetApiService = RetrofitClient.getClient().create(CabinetApiService.class);
        Call<ResponseBody> call = cabinetApiService.addCabinet(token, requestBody);

        // 执行网络请求
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.i("CheckActivityBase", "组提交成功");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "提交成功", Toast.LENGTH_SHORT).show();
                            // 保存响应数据到本地
                            try {
                                String responseData = response.body() != null ? response.body().string() : "";
                                Log.i("ResponseData", responseData);
                                JsonObject jsonObject = JsonParser.parseString(responseData).getAsJsonObject();
                                String data = String.valueOf(jsonObject.get("data").getAsJsonObject());
                                Log.i("data==", data);
                                // 临时设置currentPage以保存响应
                                int originalPage = currentPage;
                                currentPage = pageNumber;
                                saveApiResponseToLocal(data);
                                currentPage = originalPage;
                                // 组提交成功后，清理本组拍照缓存，避免带入下一组
                                clearAllLocalImageInfo();
                            } catch (IOException e) {
                                Log.e("CheckActivityBase", "读取响应体失败", e);
                                showToast("保存数据失败");
                            }
                            // 处理最后一组提交成功后的逻辑
                            handleLastGroupSubmissionSuccess();
                        }
                    });
                } else {
                    Log.e("CheckActivityBase", "添加失败，状态码: " + response.code());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "提交失败，请重试", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("CheckActivityBase", "网络请求失败: " + t.getMessage());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(CheckActivityBase.this, "网络连接失败，请检查网络", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    /**
     * 组提交：修改巡检记录（不自动跳转）
     */
    private void sendGroupUpdateRequest(String token, CabinetUpdateRequest request, int pageNumber) {
        if (token == null || token.isEmpty()) {
            Log.e("CheckActivity", "Token为空，无法发送请求");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "用户未登录，请先登录", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        // 创建API服务
        CabinetApiService cabinetApiService = RetrofitClient.getClient().create(CabinetApiService.class);
        Call<ResponseBody> call = cabinetApiService.updateCabinet(token, request);
        // 执行网络请求
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.i("CheckActivity", "修改成功");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "修改成功", Toast.LENGTH_SHORT).show();
                            // 保存响应数据到本地
                            try {
                                String responseData = response.body() != null ? response.body().string() : "";
                                Log.i("ResponseData", responseData);
                                JsonObject jsonObject = JsonParser.parseString(responseData).getAsJsonObject();
                                String data = String.valueOf(jsonObject.get("data").getAsJsonObject());
                                Log.i("data==", data);
                                // 临时设置currentPage以保存响应
                                int originalPage = currentPage;
                                currentPage = pageNumber;
                                saveApiResponseToLocal(data);
                                currentPage = originalPage;
                                clearAllLocalImageInfo();
                            } catch (IOException e) {
                                Log.e("CheckActivityBase", "读取响应体失败", e);
                                showToast("保存数据失败");
                            }
                            // 处理最后一组提交成功后的逻辑
                            handleLastGroupSubmissionSuccess();
                        }
                    });
                } else {
                    Log.e("CheckActivityBase", "修改失败，状态码: " + response.code());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "修改失败，请重试", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("CheckActivityBase", "网络请求失败: " + t.getMessage());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(CheckActivityBase.this, "网络连接失败，请检查网络", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    // 收集电源设备答案的方法
    private void collectElectricAnswers() {
        String[] questionCodes = {
                "electricPlug", "voltageValue", "overheatingPhenomenon", "electricFan"
        };
        Map<String, Integer> answerMap = collectAnswers(questionCodes, null);
        try {
            ElectricUpdateRequest request = new ElectricUpdateRequest();
            // 设置问题答案
            for (String code : questionCodes) {
                Integer value = answerMap.containsKey(code) ? answerMap.get(code) : 0;
                switch (code) {
                    case "electricPlug":
                        request.setElectricPlug(value);
                        break;
                    case "voltageValue":
                        request.setVoltageValue(value);
                        break;
                    case "overheatingPhenomenon":
                        request.setOverheatingPhenomenon(value);
                        break;
                    case "electricFan":
                        request.setElectricFan(value);
                        break;
                }
            }
            String response = getSavedApiResponse(currentPage - 1);
            if (!response.isEmpty()) {
                JsonObject jsonObject = JsonParser.parseString(response).getAsJsonObject();
                int cabinetId = jsonObject.get("cabinetId").getAsInt();
                Log.i("cabinetId===", String.valueOf(cabinetId));
                request.setPreviousTaskId(cabinetId);
            }
            request.setRemark(voiceRemark != null ? voiceRemark : "");
            // 检查用户登录状态
            if (!checkUserLoginStatus()) {
                return; // 用户未登录，已跳转到登录界面
            }
            // 获取用户信息
            UserInfoManager userInfoManager = new UserInfoManager(this);
            Integer userId = userInfoManager.getUserId();
            String token = userInfoManager.getToken();
            request.setUserId(userId);
            List<ImageInfo> imageInfoList = getAllLocalImageInfo();
            if (!imageInfoList.isEmpty()) {
                ImageInfo latestImage = imageInfoList.get(imageInfoList.size() - 1);
                request.setPhotoUrl(latestImage.getImageUrl());
            } else {
                request.setPhotoUrl("");
            }
            request.setTaskType(2);
            request.setPreviousTaskType(1);
            // 使用Retrofit发送请求
            String electricResponse = getSavedApiResponse(currentPage);
            if (electricResponse.isEmpty()) {
                sendElectricInsertRequest(token, request);
            } else {
                JsonObject jsonObject = JsonParser.parseString(electricResponse).getAsJsonObject();
                int electricId = jsonObject.get("electricId").getAsInt();
                request.setElectricId(electricId);
                sendElectricUpdateRequest(token, request);
            }
        } catch (Exception e) {
            Log.e("CheckActivity", "收集答案或发送请求失败", e);
            Toast.makeText(this, "数据处理失败", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 修改巡检记录
     *
     * @param token
     * @param request
     */
    private void sendElectricUpdateRequest(String token, ElectricUpdateRequest request) {
        sendElectricUpdateRequest(token, request, currentPage);
    }

    private void sendElectricUpdateRequest(String token, ElectricUpdateRequest request, int pageNumber) {
        if (token == null || token.isEmpty()) {
            Log.e("CheckActivity", "Token为空，无法发送请求");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "用户未登录，请先登录", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        // 创建API服务
        ElectricApiService electricApiService = RetrofitClient.getClient().create(ElectricApiService.class);
        Call<ResponseBody> call = electricApiService.updateElectric(token, request);
        // 执行网络请求
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.i("CheckActivity", "修改成功");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "修改成功", Toast.LENGTH_SHORT).show();
                            // 保存响应数据到本地
                            try {
                                String responseData = response.body() != null ? response.body().string() : "";
                                Log.i("ResponseData", responseData);
                                JsonObject jsonObject = JsonParser.parseString(responseData).getAsJsonObject();
                                String data = String.valueOf(jsonObject.get("data").getAsJsonObject());
                                Log.i("data==", data);
                                // 临时设置currentPage以保存响应
                                int originalPage = currentPage;
                                currentPage = pageNumber;
                                saveApiResponseToLocal(data);
                                currentPage = originalPage;
                                // 如果是组提交模式，不自动进入下一个页面
                                if (pageNumber == originalPage) {
                                    navigateToNextPage();
                                    clearAllLocalImageInfo();
                                } else {
                                    // 组提交成功后，清理本组拍照缓存，避免带入下一组
                                    clearAllLocalImageInfo();
                                }
                            } catch (IOException e) {
                                Log.e("CheckActivityBase", "读取响应体失败", e);
                                showToast("保存数据失败");
                            }
                            // 处理最后一组提交成功后的逻辑
                            handleLastGroupSubmissionSuccess();
                        }
                    });
                } else {
                    Log.e("CheckActivityBase", "修改失败，状态码: " + response.code());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "修改失败，请重试", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("CheckActivityBase", "网络请求失败: " + t.getMessage());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(CheckActivityBase.this, "网络连接失败，请检查网络", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void sendElectricInsertRequest(String token, ElectricUpdateRequest requestBody) {
        sendElectricInsertRequest(token, requestBody, currentPage);
    }

    private void sendElectricInsertRequest(String token, ElectricUpdateRequest requestBody, int pageNumber) {
        if (token == null || token.isEmpty()) {
            Log.e("CheckActivity", "Token为空，无法发送请求");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "用户未登录，请重新登录", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        // 创建API服务
        ElectricApiService electricApiService = RetrofitClient.getClient().create(ElectricApiService.class);
        Call<ResponseBody> call = electricApiService.addElectric(token, requestBody);
        // 执行网络请求
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.i("CheckActivity", "电源设备巡检数据添加成功");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "提交成功", Toast.LENGTH_SHORT).show();
                            // 保存响应数据到本地
                            try {
                                String responseData = response.body() != null ? response.body().string() : "";
                                JsonObject jsonObject = JsonParser.parseString(responseData).getAsJsonObject();
                                String data = String.valueOf(jsonObject.get("data").getAsJsonObject());
                                Log.i("data2=====", data);
                                // 临时设置currentPage以保存响应
                                int originalPage = currentPage;
                                currentPage = pageNumber;
                                saveApiResponseToLocal(data);
                                currentPage = originalPage;
                                // 如果是组提交模式，不自动进入下一个页面
                                if (pageNumber == originalPage) {
                                    navigateToNextPage();
                                    clearAllLocalImageInfo();
                                } else {
                                    // 组提交成功后，清理本组拍照缓存，避免带入下一组
                                    clearAllLocalImageInfo();
                                }
                            } catch (IOException e) {
                                Log.e("CheckActivity", "读取响应体失败", e);
                                showToast("保存数据失败");
                            }
                            // 处理最后一组提交成功后的逻辑
                            handleLastGroupSubmissionSuccess();
                        }
                    });
                } else {
                    Log.e("CheckActivity", "电源设备巡检数据添加失败，状态码: " + response.code());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "提交失败，请重试", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("CheckActivity", "网络请求失败: " + t.getMessage());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(CheckActivityBase.this, "网络连接失败，请检查网络", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    // 收集主机检修任务答案的方法
    private void collectHostAnswers() {
        String[] questionCodes = {
                "maintenanceSoftware", // 问题1：维修机软件是否工作正常
                "fiberCommunicationStatus", // 问题2：列控中心主机维修机等光纤是否正常
                "networkCommunicationStatus", // 问题3：列控中心CTC自律机串口通信，维修机与集中检测等的网口通信状态
                "securityCommunicationStatus", // 问题4：列控中心与联锁，与邻站列控通过安全数据网的通信状态
                "responderCommunicationStatus" // 问题5：列控中心与LEU有源应答器的通信状态
        };
        Map<String, Integer> answerMap = collectAnswers(questionCodes, null);
        try {
            HostUpdateRequest request = new HostUpdateRequest();
            // 设置问题答案
            for (String code : questionCodes) {
                Integer value = answerMap.containsKey(code) ? answerMap.get(code) : 0;
                switch (code) {
                    case "maintenanceSoftware":
                        request.setMaintenanceSoftware(value);
                        break;
                    case "fiberCommunicationStatus":
                        request.setFiberCommunicationStatus(value);
                        break;
                    case "networkCommunicationStatus":
                        request.setNetworkCommunicationStatus(value);
                        break;
                    case "securityCommunicationStatus":
                        request.setSecurityCommunicationStatus(value);
                        break;
                    case "responderCommunicationStatus":
                        request.setResponderCommunicationStatus(value);
                        break;
                }
            }
            String response = getSavedApiResponse(currentPage - 1);
            if (!response.isEmpty()) {
                JsonObject jsonObject = JsonParser.parseString(response).getAsJsonObject();
                int electricId = jsonObject.get("electricId").getAsInt();
                Log.i("electricId===", String.valueOf(electricId));
                request.setPreviousTaskId(electricId);
            }
            request.setRemark(voiceRemark != null ? voiceRemark : ""); // 备注使用语音标注结果
            // 检查用户登录状态
            if (!checkUserLoginStatus()) {
                return; // 用户未登录，已跳转到登录界面
            }
            // 获取用户信息
            UserInfoManager userInfoManager = new UserInfoManager(this);
            Integer userId = userInfoManager.getUserId();
            String token = userInfoManager.getToken();
            request.setUserId(userId);
            List<ImageInfo> imageInfoList = getAllLocalImageInfo();
            if (!imageInfoList.isEmpty()) {
                ImageInfo latestImage = imageInfoList.get(imageInfoList.size() - 1);
                request.setPhotoUrl(latestImage.getImageUrl());
            } else {
                request.setPhotoUrl("");
            }
            request.setTaskType(3); // 任务类型为3
            request.setPreviousTaskType(2);
            // 使用Retrofit发送请求
            String hostResponse = getSavedApiResponse(currentPage);
            if (hostResponse.isEmpty()) {
                sendHostInsertRequest(token, request);
            } else {
                JsonObject jsonObject = JsonParser.parseString(hostResponse).getAsJsonObject();
                int hostId = jsonObject.get("hostId").getAsInt();
                request.setHostId(hostId);
                sendHostUpdateRequest(token, request);
            }
        } catch (Exception e) {
            Log.e("CheckActivity", "收集答案或发送请求失败", e);
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "提交数据失败，请重试", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    /**
     * 主机设备检查记录修改接口
     *
     * @param token
     * @param request
     */
    private void sendHostUpdateRequest(String token, HostUpdateRequest request) {
        sendHostUpdateRequest(token, request, currentPage);
    }

    private void sendHostUpdateRequest(String token, HostUpdateRequest request, int pageNumber) {
        if (token == null || token.isEmpty()) {
            Log.e("CheckActivity", "Token为空，无法发送请求");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "用户未登录，请先登录", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        // 创建API服务
        HostApiService hostApiService = RetrofitClient.getClient().create(HostApiService.class);
        Call<ResponseBody> call = hostApiService.updateHost(token, request);
        // 执行网络请求
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.i("CheckActivity", "修改成功");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "修改成功", Toast.LENGTH_SHORT).show();
                            // 保存响应数据到本地
                            try {
                                String responseData = response.body() != null ? response.body().string() : "";
                                Log.i("ResponseData", responseData);
                                JsonObject jsonObject = JsonParser.parseString(responseData).getAsJsonObject();
                                String data = String.valueOf(jsonObject.get("data").getAsJsonObject());
                                Log.i("data==", data);
                                int originalPage = currentPage;
                                currentPage = pageNumber;
                                saveApiResponseToLocal(data);
                                currentPage = originalPage;
                                if (pageNumber == originalPage) {
                                    navigateToNextPage();
                                    clearAllLocalImageInfo();
                                } else {
                                    clearAllLocalImageInfo();
                                }
                            } catch (IOException e) {
                                Log.e("CheckActivityBase", "读取响应体失败", e);
                                showToast("保存数据失败");
                            }
                            // 处理最后一组提交成功后的逻辑
                            handleLastGroupSubmissionSuccess();
                        }
                    });
                } else {
                    Log.e("CheckActivityBase", "修改失败，状态码: " + response.code());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "修改失败，请重试", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("CheckActivityBase", "网络请求失败: " + t.getMessage());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(CheckActivityBase.this, "网络连接失败，请检查网络", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    // 主机设备检查记录新增接口
    private void sendHostInsertRequest(String token, HostUpdateRequest requestBody) {
        sendHostInsertRequest(token, requestBody, currentPage);
    }

    private void sendHostInsertRequest(String token, HostUpdateRequest requestBody, int pageNumber) {
        if (token == null || token.isEmpty()) {
            Log.e("CheckActivity", "Token为空，无法发送请求");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "用户未登录，请先登录", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        // 创建API服务
        HostApiService hostApiService = RetrofitClient.getClient().create(HostApiService.class);
        Call<ResponseBody> call = hostApiService.addHost(token, requestBody);
        // 执行网络请求
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.i("CheckActivity", "主机设备数据添加成功");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "提交成功", Toast.LENGTH_SHORT).show();
                            // 保存响应数据到本地
                            try {
                                String responseData = response.body() != null ? response.body().string() : "";
                                JsonObject jsonObject = JsonParser.parseString(responseData).getAsJsonObject();
                                String data = String.valueOf(jsonObject.get("data").getAsJsonObject());
                                Log.i("data3===", data);
                                int originalPage = currentPage;
                                currentPage = pageNumber;
                                saveApiResponseToLocal(data);
                                currentPage = originalPage;
                                if (pageNumber == originalPage) {
                                    navigateToNextPage();
                                    clearAllLocalImageInfo();
                                } else {
                                    clearAllLocalImageInfo();
                                }
                            } catch (IOException e) {
                                Log.e("CheckActivity", "读取响应体失败", e);
                                showToast("保存数据失败");
                            }
                            // 处理最后一组提交成功后的逻辑
                            handleLastGroupSubmissionSuccess();
                        }
                    });
                } else {
                    Log.e("CheckActivity", "主机设备数据更新失败，状态码: " + response.code());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "提交失败，请重试", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("CheckActivity", "网络请求失败: " + t.getMessage());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(CheckActivityBase.this, "网络连接失败，请检查网络", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    // 收集安全数据网交换机设备答案的方法
    private void collectNetworkAnswers() {
        String[] questionCodes = {
                "switchLight", // 问题1：安全数据网交换机设备状态是否正常
                "indicatorLight", // 问题2：两路电源指示灯是否正常
                "opticalPort", // 问题3：光口指示灯是否正常
                "electricalLight", // 问题4：电口指示灯是否正常
                "wiring" // 问题5：配线是否正常
        };
        Map<String, Integer> answerMap = collectAnswers(questionCodes, null);
        try {
            NetworkUpdateRequest request = new NetworkUpdateRequest();
            // 设置问题答案
            for (String code : questionCodes) {
                Integer value = answerMap.containsKey(code) ? answerMap.get(code) : 0;
                switch (code) {
                    case "switchLight":
                        request.setSwitchLight(value);
                        break;
                    case "indicatorLight":
                        request.setIndicatorLight(value);
                        break;
                    case "opticalPort":
                        request.setOpticalPort(value);
                        break;
                    case "electricalLight":
                        request.setElectricalLight(value);
                        break;
                    case "wiring":
                        request.setWiring(value);
                        break;
                }
            }
            String response = getSavedApiResponse(currentPage - 1);
            if (!response.isEmpty()) {
                JsonObject jsonObject = JsonParser.parseString(response).getAsJsonObject();
                int hostId = jsonObject.get("hostId").getAsInt();
                Log.i("electricId===", String.valueOf(hostId));
                request.setPreviousTaskId(hostId);
            }
            request.setRemark(""); // 备注根据示例设置为空字符串
            // 检查用户登录状态
            if (!checkUserLoginStatus()) {
                return; // 用户未登录，已跳转到登录界面
            }
            // 获取用户信息
            UserInfoManager userInfoManager = new UserInfoManager(this);
            Integer userId = userInfoManager.getUserId();
            String token = userInfoManager.getToken();
            request.setUserId(userId);
            List<ImageInfo> imageInfoList = getAllLocalImageInfo();
            if (!imageInfoList.isEmpty()) {
                ImageInfo latestImage = imageInfoList.get(imageInfoList.size() - 1);
                request.setPhotoUrl(latestImage.getImageUrl());
            } else {
                request.setPhotoUrl("");
            }
            request.setTaskType(4); // 任务类型为4
            request.setPreviousTaskType(3);
            // 使用Retrofit发送请求
            String networkResponse = getSavedApiResponse(currentPage);
            if (networkResponse.isEmpty()) {
                sendNetworkInsertRequest(token, request);
            } else {
                JsonObject jsonObject = JsonParser.parseString(networkResponse).getAsJsonObject();
                int networkId = jsonObject.get("networkId").getAsInt();
                request.setNetworkId(networkId);
                sendNetworkUpdateRequest(token, request);
            }
        } catch (Exception e) {
            Log.e("CheckActivity", "提交失败", e);
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "提交失败，请重试", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    /**
     * 网络设备修改接口
     *
     * @param token
     * @param request
     */
    private void sendNetworkUpdateRequest(String token, NetworkUpdateRequest request) {
        sendNetworkUpdateRequest(token, request, currentPage);
    }

    private void sendNetworkUpdateRequest(String token, NetworkUpdateRequest request, int pageNumber) {
        if (token == null || token.isEmpty()) {
            Log.e("CheckActivity", "Token为空，无法发送请求");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "用户未登录，请先登录", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        // 创建API服务
        NetworkApiService networkApiService = RetrofitClient.getClient().create(NetworkApiService.class);
        Call<ResponseBody> call = networkApiService.updateNetwork(token, request);
        // 执行网络请求
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.i("CheckActivity", "修改成功");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "修改成功", Toast.LENGTH_SHORT).show();
                            // 保存响应数据到本地
                            try {
                                String responseData = response.body() != null ? response.body().string() : "";
                                Log.i("ResponseData", responseData);
                                JsonObject jsonObject = JsonParser.parseString(responseData).getAsJsonObject();
                                String data = String.valueOf(jsonObject.get("data").getAsJsonObject());
                                Log.i("data==", data);
                                int originalPage = currentPage;
                                currentPage = pageNumber;
                                saveApiResponseToLocal(data);
                                currentPage = originalPage;
                                if (pageNumber == originalPage) {
                                    navigateToNextPage();
                                    clearAllLocalImageInfo();
                                } else {
                                    clearAllLocalImageInfo();
                                }
                            } catch (IOException e) {
                                Log.e("CheckActivityBase", "读取响应体失败", e);
                                showToast("保存数据失败");
                            }
                            // 处理最后一组提交成功后的逻辑
                            handleLastGroupSubmissionSuccess();
                        }
                    });
                } else {
                    Log.e("CheckActivityBase", "修改失败，状态码: " + response.code());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "修改失败，请重试", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("CheckActivityBase", "网络请求失败: " + t.getMessage());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(CheckActivityBase.this, "网络连接失败，请检查网络", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    /**
     * 添加网络设备检查记录
     *
     * @param token
     * @param requestBody
     */
    private void sendNetworkInsertRequest(String token, NetworkUpdateRequest requestBody) {
        sendNetworkInsertRequest(token, requestBody, currentPage);
    }

    private void sendNetworkInsertRequest(String token, NetworkUpdateRequest requestBody, int pageNumber) {
        if (token == null || token.isEmpty()) {
            Log.e("CheckActivity", "Token为空，无法发送请求");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "用户未登录，请重新登录", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        // 创建API服务
        NetworkApiService networkApiService = RetrofitClient.getClient().create(NetworkApiService.class);
        Call<ResponseBody> call = networkApiService.addNetwork(token, requestBody);
        // 执行网络请求
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.i("CheckActivity", "网络设备数据添加成功");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "提交成功", Toast.LENGTH_SHORT).show();
                            // 保存响应数据到本地
                            try {
                                String responseData = response.body() != null ? response.body().string() : "";
                                JsonObject jsonObject = JsonParser.parseString(responseData).getAsJsonObject();
                                String data = String.valueOf(jsonObject.get("data").getAsJsonObject());
                                Log.i("data4==", data);
                                int originalPage = currentPage;
                                currentPage = pageNumber;
                                saveApiResponseToLocal(data);
                                currentPage = originalPage;
                                if (pageNumber == originalPage) {
                                    navigateToNextPage();
                                    clearAllLocalImageInfo();
                                } else {
                                    clearAllLocalImageInfo();
                                }
                            } catch (IOException e) {
                                Log.e("CheckActivity", "读取响应体失败", e);
                                showToast("保存数据失败");
                            }
                            // 处理最后一组提交成功后的逻辑
                            handleLastGroupSubmissionSuccess();
                        }
                    });
                } else {
                    Log.e("CheckActivity", "网络设备数据添加失败，状态码: " + response.code());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "提交失败，请重试", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("CheckActivity", "网络请求失败: " + t.getMessage());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(CheckActivityBase.this, "网络连接失败，请检查网络", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    // 收集记录主设备状态答案的方法
    private void collectExperimentAnswers() {
        String[] questionCodes = {
                "preparationStatus", // 问题1：记录主设备状态
                "counterLabel", // 问题2：核对计数器值和名称标记
                "automaticSwitching", // 问题3：检查LEU的输出自动倒换是否正常
                "equipmentDiagram", // 问题4：设备之间连接线状态
                "deviceConnection", // 问题5：报警事实窗信息是否正常
                "alarmWindow"// 问题6：报警事实窗信息是否正常
        };
        Map<String, Integer> answerMap = collectAnswers(questionCodes, null);
        try {
            ExperimentUpdateRequest request = new ExperimentUpdateRequest();
            // 设置问题答案 - 替换getOrDefault方法为兼容API 22的方式
            for (String code : questionCodes) {
                Integer value = answerMap.containsKey(code) ? answerMap.get(code) : 0;
                switch (code) {
                    case "preparationStatus":
                        request.setPreparationStatus(value);
                        break;
                    case "counterLabel":
                        request.setCounterLabel(value);
                        break;
                    case "automaticSwitching":
                        request.setAutomaticSwitching(value);
                        break;
                    case "equipmentDiagram":
                        request.setEquipmentDiagram(value);
                        break;
                    case "deviceConnection":
                        request.setDeviceConnection(value);
                        break;
                    case "alarmWindow":
                        request.setAlarmWindow(value);
                        break;
                }
            }
            String response = getSavedApiResponse(currentPage - 1);
            if (!response.isEmpty()) {
                JsonObject jsonObject = JsonParser.parseString(response).getAsJsonObject();
                int networkId = jsonObject.get("networkId").getAsInt();
                Log.i("electricId===", String.valueOf(networkId));
                request.setPreviousTaskId(networkId);
            }
            request.setRemark(voiceRemark != null ? voiceRemark : "");
            // 检查用户登录状态
            if (!checkUserLoginStatus()) {
                return; // 用户未登录，已跳转到登录界面
            }
            // 获取用户信息
            UserInfoManager userInfoManager = new UserInfoManager(this);
            Integer userId = userInfoManager.getUserId();
            String token = userInfoManager.getToken();
            request.setUserId(userId);
            List<ImageInfo> imageInfoList = getAllLocalImageInfo();
            if (!imageInfoList.isEmpty()) {
                ImageInfo latestImage = imageInfoList.get(imageInfoList.size() - 1);
                request.setPhotoUrl(latestImage.getImageUrl());
            } else {
                request.setPhotoUrl("");
            }
            request.setTaskType(5); // 任务类型为5
            request.setPreviousTaskType(4);
            // 使用Retrofit发送请求
            String experimentResponse = getSavedApiResponse(currentPage);
            if (experimentResponse.isEmpty()) {
                sendExperimentAddRequest(token, request);
            } else {
                JsonObject jsonObject = JsonParser.parseString(experimentResponse).getAsJsonObject();
                int experimentId = jsonObject.get("experimentId").getAsInt();
                request.setExperimentId(experimentId);
                sendExperimentUpdateRequest(token, request);
            }
        } catch (Exception e) {
            Log.e("CheckActivity", "提交失败", e);
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "提交数据失败，请重试", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    /**
     * 系统试验巡检数据修改
     *
     * @param token
     * @param request
     */
    private void sendExperimentUpdateRequest(String token, ExperimentUpdateRequest request) {
        sendExperimentUpdateRequest(token, request, currentPage);
    }

    private void sendExperimentUpdateRequest(String token, ExperimentUpdateRequest request, int pageNumber) {
        if (token == null || token.isEmpty()) {
            Log.e("CheckActivity", "Token为空，无法发送请求");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "用户未登录，请先登录", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        // 创建API服务
        ExperimentApiService experimentApiService = RetrofitClient.getClient().create(ExperimentApiService.class);
        Call<ResponseBody> call = experimentApiService.updateExperiment(token, request);
        // 执行网络请求
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.i("CheckActivity", "修改成功");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "修改成功", Toast.LENGTH_SHORT).show();
                            // 保存响应数据到本地
                            try {
                                String responseData = response.body() != null ? response.body().string() : "";
                                Log.i("ResponseData", responseData);
                                JsonObject jsonObject = JsonParser.parseString(responseData).getAsJsonObject();
                                String data = String.valueOf(jsonObject.get("data").getAsJsonObject());
                                Log.i("data==", data);
                                int originalPage = currentPage;
                                currentPage = pageNumber;
                                saveApiResponseToLocal(data);
                                currentPage = originalPage;
                                if (pageNumber == originalPage) {
                                    navigateToNextPage();
                                    clearAllLocalImageInfo();
                                } else {
                                    clearAllLocalImageInfo();
                                }
                            } catch (IOException e) {
                                Log.e("CheckActivityBase", "读取响应体失败", e);
                                showToast("保存数据失败");
                            }
                            // 处理最后一组提交成功后的逻辑
                            handleLastGroupSubmissionSuccess();
                        }
                    });
                } else {
                    Log.e("CheckActivityBase", "修改失败，状态码: " + response.code());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "修改失败，请重试", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("CheckActivityBase", "网络请求失败: " + t.getMessage());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(CheckActivityBase.this, "网络连接失败，请检查网络", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    /**
     * 系统试验巡检数据添加
     *
     * @param token
     * @param requestBody
     */
    private void sendExperimentAddRequest(String token, ExperimentUpdateRequest requestBody) {
        sendExperimentAddRequest(token, requestBody, currentPage);
    }

    private void sendExperimentAddRequest(String token, ExperimentUpdateRequest requestBody, int pageNumber) {
        if (token == null || token.isEmpty()) {
            Log.e("CheckActivity", "Token为空，无法发送请求");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(CheckActivityBase.this, "用户未登录，请重新登录", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        // 创建API服务
        ExperimentApiService experimentApiService = RetrofitClient.getClient().create(ExperimentApiService.class);
        Call<ResponseBody> call = experimentApiService.addExperiment(token, requestBody);
        // 执行网络请求
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.i("CheckActivity", "添加成功");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "提交成功", Toast.LENGTH_SHORT).show();
                            // 保存响应数据到本地
                            try {
                                String responseData = response.body() != null ? response.body().string() : "";
                                JsonObject jsonObject = JsonParser.parseString(responseData).getAsJsonObject();
                                String data = String.valueOf(jsonObject.get("data").getAsJsonObject());
                                Log.i("data5====", data);
                                int originalPage = currentPage;
                                currentPage = pageNumber;
                                saveApiResponseToLocal(data);
                                currentPage = originalPage;
                                if (pageNumber == originalPage) {
                                    navigateToNextPage();
                                    clearAllLocalImageInfo();
                                } else {
                                    clearAllLocalImageInfo();
                                }
                            } catch (IOException e) {
                                Log.e("CheckActivity", "读取响应体失败", e);
                                showToast("保存数据失败");
                            }
                            // 处理最后一组提交成功后的逻辑
                            handleLastGroupSubmissionSuccess();
                        }
                    });
                } else {
                    Log.e("CheckActivity", "添加失败，状态码: " + response.code());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CheckActivityBase.this, "提交失败，请重试", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("CheckActivity", "网络请求失败: " + t.getMessage());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(CheckActivityBase.this, "网络连接失败，请检查网络", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    // 获取当前时间的方法
    private String getCurrentTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        return sdf.format(new Date());
    }

    /**
     * 保存API响应数据到本地SharedPreferences
     */
    private void saveApiResponseToLocal(String responseData) {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            // 保存响应数据
            editor.putString("api_response_" + currentPage, responseData);
            editor.putString("api_response_time_" + currentPage, getCurrentTime());
            editor.putBoolean("page_" + currentPage + "_completed", true);
            boolean success = editor.commit();
            if (success) {
                Log.d("CheckActivityBase", "API响应数据已保存到本地，页面: " + currentPage);
            } else {
                Log.e("CheckActivityBase", "保存API响应数据失败");
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "保存API响应数据异常", e);
        }
    }

    /**
     * 自动进入下一个页面
     */
    private void navigateToNextPage() {
        if (currentPage < maxPage) {
            currentPage++;
            questions = questionList.get(currentPage);
            updateList(questions);
        } else {
            showToast("本次巡检任务已完成");
            // 可以在这里添加完成所有检查后的逻辑，比如返回主页面
            // finish(); // 结束当前Activity
        }
    }

    /**
     * 获取保存的API响应数据
     */
    public String getSavedApiResponse(int pageNumber) {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            return prefs.getString("api_response_" + pageNumber, "");
        } catch (Exception e) {
            Log.e("CheckActivityBase", "获取保存的API响应数据失败", e);
            return "";
        }
    }

    /**
     * 检查指定页面是否已完成
     */
    public boolean isPageCompleted(int pageNumber) {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            return prefs.getBoolean("page_" + pageNumber + "_completed", false);
        } catch (Exception e) {
            Log.e("CheckActivityBase", "检查页面完成状态失败", e);
            return false;
        }
    }

    /**
     * 清除所有保存的API响应数据
     */
    public void clearAllApiResponseData() {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            // 清除所有页面的API响应数据
            for (int i = 1; i <= maxPage; i++) {
                editor.remove("api_response_" + i);
                editor.remove("api_response_time_" + i);
                editor.remove("page_" + i + "_completed");
            }
            boolean success = editor.commit();
            if (success) {
                Log.d("CheckActivityBase", "已清除所有API响应数据");
            } else {
                Log.e("CheckActivityBase", "清除API响应数据失败");
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "清除API响应数据异常", e);
        }
    }

    /**
     * 从API响应数据中解析答案并填充到UI
     */
    private void fillAnswersFromApiResponse(String responseData) {
        if (responseData == null || responseData.isEmpty()) {
            Log.d("CheckActivityBase", "没有保存的API响应数据");
            return;
        }

        try {
            // 解析JSON响应数据
            JsonObject jsonResponse = JsonParser.parseString(responseData).getAsJsonObject();

            // 根据当前页面类型填充相应的答案
            switch (currentPage) {
                case 1:
                    fillCabinetAnswersFromResponse(jsonResponse);
                    break;
                case 2:
                    fillElectricAnswersFromResponse(jsonResponse);
                    break;
                case 3:
                    fillHostAnswersFromResponse(jsonResponse);
                    break;
                case 4:
                    fillNetworkAnswersFromResponse(jsonResponse);
                    break;
                case 5:
                    fillExperimentAnswersFromResponse(jsonResponse);
                    break;
                default:
                    Log.w("CheckActivityBase", "未知页面类型: " + currentPage);
                    break;
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "解析API响应数据失败", e);
            showToast("数据加载失败");
        }
    }

    /**
     * 填充机柜检修答案
     */
    private void fillCabinetAnswersFromResponse(JsonObject jsonResponse) {
        try {
            String[] questionCodes = {
                    "fanCabinet", "nameplate", "deviceConnection",
                    "cabinetDoorPanel", "cableFastening", "groundingUnit"
            };
            fillAnswersToRadioGroups(questionCodes, jsonResponse);
        } catch (Exception e) {
            Log.e("CheckActivityBase", "填充机柜检修答案失败", e);
        }
    }

    /**
     * 填充电源设备答案
     */
    private void fillElectricAnswersFromResponse(JsonObject jsonResponse) {
        try {
            String[] questionCodes = {
                    "electricPlug", "voltageValue", "overheatingPhenomenon", "electricFan"
            };
            fillAnswersToRadioGroups(questionCodes, jsonResponse);
        } catch (Exception e) {
            Log.e("CheckActivityBase", "填充电源设备答案失败", e);
        }
    }

    /**
     * 填充主机检修答案
     */
    private void fillHostAnswersFromResponse(JsonObject jsonResponse) {
        try {
            String[] questionCodes = {
                    "hostLight", "maintenanceSoftware", "fiberCommunicationStatus", "networkCommunicationStatus",
                    "securityCommunicationStatus", "responderCommunicationStatus"
            };

            fillAnswersToRadioGroups(questionCodes, jsonResponse);
        } catch (Exception e) {
            Log.e("CheckActivityBase", "填充主机检修答案失败", e);
        }
    }

    /**
     * 填充网络设备答案
     */
    private void fillNetworkAnswersFromResponse(JsonObject jsonResponse) {
        try {
            String[] questionCodes = {
                    "switchLight", "indicatorLight", "opticalPort", "electricalLight", "wiring"
            };
            fillAnswersToRadioGroups(questionCodes, jsonResponse);
        } catch (Exception e) {
            Log.e("CheckActivityBase", "填充网络设备答案失败", e);
        }
    }

    /**
     * 填充系统试验答案
     */
    private void fillExperimentAnswersFromResponse(JsonObject jsonResponse) {
        try {
            String[] questionCodes = {
                    "preparationStatus", "counterLabel", "automaticSwitching",
                    "equipmentDiagram", "deviceConnection", "alarmWindow"
            };

            fillAnswersToRadioGroups(questionCodes, jsonResponse);
        } catch (Exception e) {
            Log.e("CheckActivityBase", "填充系统试验答案失败", e);
        }
    }

    /**
     * 将答案填充到RadioGroup中
     */
    private void fillAnswersToRadioGroups(String[] questionCodes, JsonObject jsonResponse) {
        try {
            int questionIndex = 0;

            // 遍历容器中的所有RadioGroup
            for (int i = 0; i < container.getChildCount(); i++) {
                if (container.getChildAt(i) instanceof RadioGroup) {
                    RadioGroup radioGroup = (RadioGroup) container.getChildAt(i);
                    if (questionIndex < questionCodes.length) {
                        String questionCode = questionCodes[questionIndex];
                        // 尝试从JSON响应中获取答案值
                        int answerValue = 0; // 默认值
                        if (jsonResponse.has(questionCode)) {
                            try {
                                answerValue = jsonResponse.get(questionCode).getAsInt();
                                Log.i("answerValue" + i + "======", String.valueOf(answerValue));
                            } catch (Exception e) {
                                Log.w("CheckActivityBase", "解析答案值失败: " + questionCode, e);
                            }
                        }

                        // 根据答案值选择相应的RadioButton
                        if (radioGroup.getChildCount() >= 2) {
                            RadioButton normalButton = (RadioButton) radioGroup.getChildAt(0);
                            RadioButton abnormalButton = (RadioButton) radioGroup.getChildAt(1);
                            // 修复答案值与按钮选择的逻辑关系，确保高亮位置与实际选择位置一致
                            // 注意：在collectAnswers方法中，"正常"被保存为1，"异常"被保存为0
                            if (answerValue == 1) {
                                normalButton.setChecked(true);
                                abnormalButton.setChecked(false);
                            } else {
                                normalButton.setChecked(false);
                                abnormalButton.setChecked(true);
                            }
                        }
                        questionIndex++;
                    }
                }
            }
            Log.d("CheckActivityBase", "已填充 " + questionIndex + " 个答案到UI");
        } catch (Exception e) {
            Log.e("CheckActivityBase", "填充答案到RadioGroup失败", e);
        }
    }

    // 按钮收集答案
    private void setupButtonListeners() {
        confirmButton.setOnClickListener(v -> {
            // 只有在组预览模式才能使用确认按钮
            if (!isGroupPreviewMode || previewGroupId == -1) {
                // 在单个问题界面，确认按钮应该被禁用，这里作为双重保险
                // Toast.makeText(this, "请在组预览界面提交答案", Toast.LENGTH_SHORT).show();
                return;
            }

            // 检查是否是最后一组
            Integer groupStartIndex = groupStartIndices.get(previewGroupId);
            if (groupStartIndex != null) {
                String[] groupQuestions = questionList.get(previewGroupId);
                if (groupQuestions != null && groupQuestions.length > 1) {
                    int groupQuestionCount = groupQuestions.length - 1;
                    int groupEndIndex = groupStartIndex + groupQuestionCount - 1;
                    boolean isLastGroup = (groupEndIndex >= totalQuestions - 1);

                    if (isLastGroup) {
                        // 最后一组：显示确认对话框
                        showLastGroupConfirmDialog();
                        return;
                    }
                }
            }

            // 非最后一组：直接提交并进入下一组
            submitGroupAnswersAndMoveToNext();
        });

        // 上一页/下一页按钮点击事件
        if (prevPageButton != null) {
            prevPageButton.setOnClickListener(v -> onPrevPage());
        }
        if (nextPageButton != null) {
            nextPageButton.setOnClickListener(v -> onNextPage());
        }
        if (scanButton != null) {
            scanButton.setOnClickListener(v -> onStartScan());
        }
        if (cameraButton != null) {
            cameraButton.setOnClickListener(v -> onCameraButtonClick());
        }
        recognitionButton.setOnClickListener(v -> {
            if (recognitionMode) {
                closeCameraPreviewOverlay();
            } else {
                openCameraPreview(true);
            }
        });
        if (voiceRemarkButton != null) {
            voiceRemarkButton.setOnClickListener(v -> onVoiceRemarkButtonClick());
        }
        if (videoCallButton != null) {
            videoCallButton.setOnClickListener(v -> onVideoCallButtonClick());
        }
        if (guideButton != null) {
            guideButton.setOnClickListener(v -> onGuideButtonClick());
        }
        if (scanNormalButton != null) {
            scanNormalButton.setOnClickListener(v -> onScanResultSelected(true));
        }
        if (scanAbnormalButton != null) {
            scanAbnormalButton.setOnClickListener(v -> onScanResultSelected(false));
        }
        if (scanContinueButton != null) {
            scanContinueButton.setOnClickListener(v -> onScanContinue());
        }
        if (scanBackButton != null) {
            scanBackButton.setOnClickListener(v -> onScanBack());
        }
        // 图片预览控制按钮
        if (previewRetakeButton != null) {
            previewRetakeButton.setOnClickListener(v -> onPreviewRetake());
        }
        if (previewConfirmButton != null) {
            previewConfirmButton.setOnClickListener(v -> onPreviewConfirm());
        }
        if (previewCancelButton != null) {
            previewCancelButton.setOnClickListener(v -> onPreviewCancel());
        }
    }

    /**
     * 语音标注按钮点击：打开语音识别对话框
     */
    private void onVoiceRemarkButtonClick() {
        audioPlayHelper.stop();
        if (remarkDialog != null) return;
        stopPrompt();
        setDictating(true);
        VoicePrintDialog dialog = new VoicePrintDialog(this, new VoicePrintDialog.OnDialogButtonClickListener() {
            @Override
            public void onConfirmClicked(String msg) {
                // 将识别出的语音文本保存为全局备注
                voiceRemark = msg != null ? msg : "";
                if(flowBook!=null && !progressDiscarded)flowTask.edit().putString("note."+previewGroupId,voiceRemark).apply();
                Toast.makeText(CheckActivityBase.this, "语音备注已保存", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onCancelClicked() {
                // 取消不做处理，保留原备注
            }
        });
        remarkDialog = dialog;
        dialog.setOnDismissListener(ignored -> {
            remarkDialog = null;
            setDictating(false);
        });
        dialog.show();
    }

    /**
     * 更新预览框按钮焦点
     */
    private void updatePreviewFocus() {
        if (previewRetakeButton != null)
            previewRetakeButton.setBackgroundColor(Color.TRANSPARENT);
        if (previewConfirmButton != null)
            previewConfirmButton.setBackgroundColor(Color.TRANSPARENT);
        if (previewCancelButton != null)
            previewCancelButton.setBackgroundColor(Color.TRANSPARENT);
        if (currentPreviewSelectedIndex == 0 && previewRetakeButton != null) {
            previewRetakeButton.setBackgroundColor(Color.parseColor("#0016FD"));
        } else if (currentPreviewSelectedIndex == 1 && previewConfirmButton != null) {
            previewConfirmButton.setBackgroundColor(Color.parseColor("#0016FD"));
        } else if (currentPreviewSelectedIndex == 2 && previewCancelButton != null) {
            previewCancelButton.setBackgroundColor(Color.parseColor("#0016FD"));
        }
    }

    /**
     * 预览框重拍按钮点击事件
     */
    private void onPreviewRetake() {
        hideImagePreview();
        // 重新打开相机预览界面让用户重拍
        openCameraPreviewForCapture();
    }

    /**
     * 预览框确认按钮点击事件
     */
    private void onPreviewConfirm() {
        hideImagePreview();
        // 确认使用当前图片，上传到服务器
        if (photoFile != null && photoFile.exists()) {
            uploadImageToServer(photoFile);
        } else {
            showToast("图片文件不存在");
        }
    }

    /**
     * 预览框取消按钮点击事件
     */
    private void onPreviewCancel() {
        hideImagePreview();
        // 删除临时图片文件
        if (photoFile != null && photoFile.exists()) {
            boolean deleted = photoFile.delete();
            if (deleted) {
                Log.d("CheckActivityBase", "已删除临时图片文件");
            }
            photoFile = null;
        }
        showToast("已取消拍照");
    }

    /**
     * 拍照按钮点击事件
     */
    private void setOpticalDistance(int cm) {
        opticalProfiles.distance(cm);
        distanceButton.setText("距离  " + cm + " cm");
        patrolRecognition.changeDistance();
    }

    private void onCameraButtonClick() {
        if (recognitionMode) closeCameraPreviewOverlay();
        openCameraPreviewForCapture();
    }

    private void openCameraPreviewForCapture() {
        openCameraPreview(false);
    }

    private void openCameraPreview(boolean withRecognition) {
        if (isCameraPreviewVisible) {
            return;
        }
        if (!checkCameraPermission()) {
            requestCameraPermission();
            return;
        }
        if (!withRecognition) {
            hideAllMainContentForCamera();
        }
        isCameraPreviewVisible = true;
        configureRecognitionPreview(withRecognition);
        if (!withRecognition) {
            cameraPreviewOverlay.setVisibility(View.VISIBLE);
            cameraPreviewOverlay.setAlpha(1f);
            cameraPreview.setVisibility(View.VISIBLE);
            cameraPreview.setAlpha(1f);
            cameraPreviewOverlay.bringToFront();
            if (cameraPreviewCancelButton != null) cameraPreviewCancelButton.requestFocus();
        }

        stopPrompt();
        captureReady = false;
        capturePending = false;
        int generation = ++cameraPreviewGeneration;
        // ASR runs in its own process; never bind CameraX to the speech engine.
        voiceHandler.postDelayed(() -> {
            if (isFinishing() || isDestroyed() || generation != cameraPreviewGeneration) {
                return;
            }
            ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
            future.addListener(() -> {
                if (isFinishing() || isDestroyed() || generation != cameraPreviewGeneration) {
                    return;
                }
                try {
                    cameraProvider = future.get();
                    if (withRecognition) {
                        cameraProvider.unbindAll();
                        cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA,
                                patrolRecognition.start());
                    } else {
                        bindPreview(cameraProvider);
                        captureReady = isCameraPreviewVisible && generation == cameraPreviewGeneration;
                    }
                } catch (ExecutionException | InterruptedException | RuntimeException error) {
                    Log.e("CheckActivityBase", "Unable to open camera preview", error);
                    showToast("摄像头启动失败");
                    closeCameraPreviewOverlay();
                }
            }, ContextCompat.getMainExecutor(this));
        }, 1000);
    }

    private void configureRecognitionPreview(boolean enabled) {
        recognitionMode = enabled;
        recognitionButton.setText(enabled ? "关闭识别" : "识别");
        if (!enabled) patrolRecognition.stop();
    }

    private void closeCameraPreviewOverlay() {
        cameraPreviewGeneration++;
        if (recognitionMode) {
            configureRecognitionPreview(false);
        }
        if (cameraPreviewOverlay != null) {
            cameraPreviewOverlay.setVisibility(View.GONE);
            cameraPreviewOverlay.setAlpha(0f);
        }
        if (cameraPreview != null) {
            // 从父容器移除 PreviewView 并重新添加，强制清除缓存帧
            try {
                android.view.ViewGroup parent = (android.view.ViewGroup) cameraPreview.getParent();
                if (parent != null) {
                    int index = parent.indexOfChild(cameraPreview);
                    parent.removeView(cameraPreview);
                    parent.addView(cameraPreview, index);
                    Log.d("CheckActivityBase", "closeCameraPreviewOverlay: 已重置 PreviewView");
                }
            } catch (Exception e) {
                Log.w("CheckActivityBase", "重置 PreviewView 失败: " + e.getMessage());
            }
            cameraPreview.setVisibility(View.GONE);
            cameraPreview.setAlpha(0f);
        }
        isCameraPreviewVisible = false;
        // 完全解绑 CameraX，不保留任何用例，避免与 ASR native 线程冲突
        if (cameraProvider != null) {
            try {
                cameraProvider.unbindAll();
                imageCapture = new ImageCapture.Builder().build(); // 保留实例供下次拍照使用
                Log.d("CheckActivityBase", "closeCameraPreviewOverlay: 已完全解绑 CameraX");
            } catch (Exception e) {
                Log.e("CheckActivityBase", "关闭预览时解绑 CameraX 失败", e);
            }
        }
        showAllMainContentAfterCamera();
        captureReady = false;
        capturePending = false;
    }

    /**
     * 在相机预览框内拍照
     */
    private void takePictureFromCameraPreview() {
        if (capturePending) return;
        if (!captureReady || imageCapture == null) {
            showToast("相机尚未准备好，请稍后重试");
            return;
        }

        photoFile = createImageFile();
        if (photoFile == null) {
            showToast("无法创建照片文件");
            return;
        }

        capturePending = true;
        int generation = cameraPreviewGeneration;
        try {
            ImageCapture.OutputFileOptions outputOptions = new ImageCapture.OutputFileOptions.Builder(photoFile)
                    .build();
            imageCapture.takePicture(outputOptions, ContextCompat.getMainExecutor(this),
                    new ImageCapture.OnImageSavedCallback() {
                        @Override
                        public void onImageSaved(@NonNull ImageCapture.OutputFileResults output) {
                            if (generation != cameraPreviewGeneration) return;
                            showToast("拍照成功");
                            // 延迟关闭相机预览，避免在拍照回调中立即 unbindAll 导致画面卡死
                            voiceHandler.postDelayed(() -> {
                                if (generation != cameraPreviewGeneration) return;
                                closeCameraPreviewOverlay();
                                showImagePreview(photoFile);
                            }, 300);
                        }

                        @Override
                        public void onError(@NonNull ImageCaptureException exception) {
                            if (generation != cameraPreviewGeneration) return;
                            capturePending = false;
                            showToast("拍照失败: " + exception.getMessage());
                        }
                    });
        } catch (Exception e) {
            capturePending = false;
            Log.e("CheckActivityBase", "执行拍照失败", e);
            showToast("拍照失败");
        }
    }

    /**
     * 通话按钮点击事件
     */
    private void onVideoCallButtonClick() {
        shouldKeepCameraHiddenOnResume = true;
        hideCameraPreviewIfNeeded();
        Intent intent = new Intent(this, CallActivity.class);
        startActivity(intent);
    }

    /**
     * 指导书按钮点击事件
     */
    private void onGuideButtonClick() {
        if(flowBook!=null){
            shouldKeepCameraHiddenOnResume=true;
            hideCameraPreviewIfNeeded();
            startActivity(new Intent(this,PatrolHub.class).putExtra("mode","step")
                    .putExtra("task",currentSessionId).putExtra("position",currentQuestionIndex));
            return;
        }
        shouldKeepCameraHiddenOnResume = true;
        hideCameraPreviewIfNeeded();
        Intent intent = new Intent(this, StaticGuideActivity.class);
        startActivity(intent);
    }

    /**
     * 如相机预览已打开，则收起它并恢复主界面
     */
    private void hideCameraPreviewIfNeeded() {
        if (recognitionMode) {
            closeCameraPreviewOverlay();
            return;
        }
        isCameraPreviewVisible = false;
        // 先隐藏预览视图，避免返回巡检界面时 CameraX 的画面再次被恢复出来
        if (cameraPreview != null) {
            cameraPreview.setVisibility(View.GONE);
            cameraPreview.setAlpha(0f);
        }
        if (cameraPreviewOverlay != null) {
            cameraPreviewOverlay.setVisibility(View.GONE);
            cameraPreviewOverlay.setAlpha(0f);
        }
        // 不解除相机绑定，保证图像分析/检测算法继续运行
        if (cameraProvider != null) {
            try {
                cameraProvider.unbindAll();
                CameraSelector cameraSelector = selectBestCamera(cameraProvider);
                cameraProvider.bindToLifecycle((LifecycleOwner) this, cameraSelector, imageCapture);
                Log.d("CheckActivityBase",
                        "hideCameraPreviewIfNeeded: rebound camera without preview (detection disabled)");
            } catch (Exception e) {
                Log.e("CheckActivityBase", "隐藏预览后重新绑定分析流失败", e);
            }
        }
        showAllMainContentAfterCamera();
    }

    // dp转px
    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics());
    }

    private void handleConfirmation(String selectedOption) {
        showToast("已选择: " + selectedOption);
    }

    /**
     * 处理相机预览框下的旋钮/方向键事件
     */
    private boolean handleCameraPreviewKeyEvent(int keyCode) {
        if (cameraPreviewCancelButton == null || cameraPreviewTakeButton == null) {
            return false;
        }

        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_NAVIGATE_PREVIOUS:
                currentPreviewSelectedIndex = currentPreviewSelectedIndex > 0 ? currentPreviewSelectedIndex - 1 : 1;
                updateCameraPreviewFocus();
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_NAVIGATE_NEXT:
                currentPreviewSelectedIndex = currentPreviewSelectedIndex < 1 ? currentPreviewSelectedIndex + 1 : 0;
                updateCameraPreviewFocus();
                return true;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
                performCameraPreviewButtonClick();
                return true;
        }
        return false;
    }

    /**
     * 更新相机预览框按钮高亮
     */
    private void updateCameraPreviewFocus() {
        if (cameraPreviewCancelButton == null || cameraPreviewTakeButton == null) {
            return;
        }
        cameraPreviewCancelButton.setSelected(currentPreviewSelectedIndex == 0);
        cameraPreviewTakeButton.setSelected(currentPreviewSelectedIndex == 1);
        cameraPreviewCancelButton.setPressed(false);
        cameraPreviewTakeButton.setPressed(false);
        if (currentPreviewSelectedIndex == 0) {
            cameraPreviewCancelButton.requestFocus();
        } else {
            cameraPreviewTakeButton.requestFocus();
        }
    }

    /**
     * 执行相机预览按钮点击
     */
    private void performCameraPreviewButtonClick() {
        if (currentPreviewSelectedIndex == 0 && cameraPreviewCancelButton != null) {
            cameraPreviewCancelButton.performClick();
        } else if (currentPreviewSelectedIndex == 1 && cameraPreviewTakeButton != null) {
            cameraPreviewTakeButton.performClick();
        }
    }

    /**
     * 处理预览模式下的键盘事件
     */
    private boolean handlePreviewModeKeyEvent(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                currentPreviewSelectedIndex = currentPreviewSelectedIndex > 0 ? currentPreviewSelectedIndex - 1 : 2;
                updatePreviewFocus();
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                currentPreviewSelectedIndex = currentPreviewSelectedIndex < 2 ? currentPreviewSelectedIndex + 1 : 0;
                updatePreviewFocus();
                return true;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
                performPreviewButtonClick();
                return true;
        }
        return false;
    }

    /**
     * 执行预览按钮点击
     */
    private void performPreviewButtonClick() {
        Button[] previewButtons = { previewRetakeButton, previewConfirmButton, previewCancelButton };
        if (currentPreviewSelectedIndex < previewButtons.length
                && previewButtons[currentPreviewSelectedIndex] != null) {
            previewButtons[currentPreviewSelectedIndex].performClick();
        }
    }

    /**
     * 处理扫描模式下的键盘事件
     */
    private boolean handleScanModeKeyEvent(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                currentScanSelectedIndex = currentScanSelectedIndex > 0 ? currentScanSelectedIndex - 1 : 3;
                updateScanResultFocus();
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                currentScanSelectedIndex = currentScanSelectedIndex < 3 ? currentScanSelectedIndex + 1 : 0;
                updateScanResultFocus();
                return true;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
                performScanButtonClick();
                return true;
        }
        return false;
    }

    /**
     * 执行扫描按钮点击
     */
    private void performScanButtonClick() {
        Button[] scanButtons = { scanNormalButton, scanAbnormalButton, scanContinueButton, scanBackButton };
        if (currentScanSelectedIndex < scanButtons.length && scanButtons[currentScanSelectedIndex] != null) {
            scanButtons[currentScanSelectedIndex].performClick();
        }
    }

    /**
     * 处理问卷模式下的键盘事件
     */
    private void handleQuestionModeKeyEvent() {
        if (currentRowIndex == allRadioGroups.size()) {
            // 动作行：根据模式决定按钮顺序
            // 组预览模式：0=上一页,1=下一页,2=开启扫描,3=相机,4=确认,5=首页,6=语音标注,7=通话
            // 非组预览模式：0=上一页,1=下一页,2=开启扫描,3=相机,4=首页,5=通话
            List<Button> actionButtonsList = new ArrayList<>();
            actionButtonsList.add(prevPageButton);
            actionButtonsList.add(nextPageButton);
            actionButtonsList.add(scanButton);
            actionButtonsList.add(cameraButton);
            if (!isGroupPreviewMode) {
                actionButtonsList.add(recognitionButton);
                actionButtonsList.add(distanceButton);
                actionButtonsList.add(calibrationButton);
            }
            // 只在组预览模式下添加确认按钮
            if (isGroupPreviewMode && confirmButton != null) {
                actionButtonsList.add(confirmButton);
            }
            actionButtonsList.add(backButton);
            if (isGroupPreviewMode && voiceRemarkButton != null) {
                actionButtonsList.add(voiceRemarkButton);
            }
            actionButtonsList.add(guideButton);
            actionButtonsList.add(videoCallButton);
        if(switchFlow!=null) actionButtonsList.add(switchFlow);

            if (currentSelectedButtonIndex < actionButtonsList.size()
                    && actionButtonsList.get(currentSelectedButtonIndex) != null) {
                actionButtonsList.get(currentSelectedButtonIndex).performClick();
            }
        } else {
            confirmCurrentSelectionAndMoveToNextRow();
        }
    }

    // 左右方向键选中按钮
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        // 图片预览模式：处理预览框键盘交互
        if (isPreviewMode && imagePreviewOverlay != null && imagePreviewOverlay.getVisibility() == View.VISIBLE) {
            return handlePreviewModeKeyEvent(keyCode);
        }

        if (isScanMode && scanResultPanel != null && scanResultPanel.getVisibility() == View.VISIBLE) {
            return handleScanModeKeyEvent(keyCode);
        }

        // 非扫描模式：问卷导航
        if (allRadioGroups.isEmpty()) {
            return super.onKeyDown(keyCode, event);
        }

        // 如果是组预览模式，禁止通过键盘修改答案，只允许操作底部按钮
        if (isGroupPreviewMode) {
            switch (keyCode) {
                case KeyEvent.KEYCODE_DPAD_LEFT:
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    // 在预览模式下，只允许在底部按钮之间切换
                    moveSelectionHorizontally(keyCode == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
                    return true;
                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_DPAD_CENTER:
                    // 只允许点击底部操作按钮，不允许修改RadioButton
                    // 顺序：上一步、下一步、扫描、拍照、确认（组预览模式）、首页、语音标注（组预览模式）、通话
                    List<View> bottomButtonsOnly = new ArrayList<>();
                    List<Button> bottomButtonsList = new ArrayList<>();
                    bottomButtonsList.add(prevPageButton);
                    bottomButtonsList.add(nextPageButton);
                    bottomButtonsList.add(scanButton);
                    bottomButtonsList.add(cameraButton);
                    // 只在组预览模式下添加确认按钮
                    if (confirmButton != null) {
                        bottomButtonsList.add(confirmButton);
                    }
                    bottomButtonsList.add(backButton);
                    if (voiceRemarkButton != null) {
                        bottomButtonsList.add(voiceRemarkButton);
                    }
                    bottomButtonsList.add(guideButton);
                    bottomButtonsList.add(videoCallButton);
        if(switchFlow!=null) bottomButtonsList.add(switchFlow);
                    for (Button button : bottomButtonsList) {
                        if (button != null) {
                            bottomButtonsOnly.add(button);
                        }
                    }
                    // 只处理底部按钮的点击
                    if (currentSelectedButtonIndex >= 0 && currentSelectedButtonIndex < bottomButtonsOnly.size()) {
                        View selectedView = bottomButtonsOnly.get(currentSelectedButtonIndex);
                        if (selectedView != null && !(selectedView instanceof RadioButton)) {
                            selectedView.performClick();
                        }
                    }
                    return true;
            }
            return super.onKeyDown(keyCode, event);
        }

        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                moveSelectionHorizontally(-1);
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                moveSelectionHorizontally(1);
                return true;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
                // 获取所有可交互的按钮
                List<View> allInteractiveViews = new ArrayList<>();

                // 添加问题选项按钮
                if (!allRadioGroups.isEmpty() && currentRowIndex < allRadioGroups.size()) {
                    RadioGroup currentRadioGroup = allRadioGroups.get(currentRowIndex);
                    for (int i = 0; i < currentRadioGroup.getChildCount(); i++) {
                        if (currentRadioGroup.getChildAt(i) instanceof RadioButton) {
                            allInteractiveViews.add(currentRadioGroup.getChildAt(i));
                        }
                    }
                }

                // 添加底部操作按钮
                // 顺序：上一步、下一步、扫描、拍照、首页、通话（非组预览模式，不包含确认按钮）
                Button[] bottomButtons = { prevPageButton, nextPageButton, scanButton, cameraButton,
                        recognitionButton, distanceButton, calibrationButton, backButton,
                        guideButton, videoCallButton, switchFlow };
                for (Button button : bottomButtons) {
                    if (button != null) {
                        allInteractiveViews.add(button);
                    }
                }

                // 触发当前选中按钮的点击事件
                if (currentSelectedButtonIndex >= 0 && currentSelectedButtonIndex < allInteractiveViews.size()) {
                    View selectedView = allInteractiveViews.get(currentSelectedButtonIndex);

                    // 如果是RadioButton，确保正确设置选中状态
                    if (selectedView instanceof RadioButton) {
                        RadioButton radioButton = (RadioButton) selectedView;
                        radioButton.setChecked(true);

                        // 找到所属的RadioGroup并触发其选中状态变化
                        RadioGroup parentGroup = (RadioGroup) radioButton.getParent();
                        if (parentGroup != null) {
                            parentGroup.check(radioButton.getId());
                        }
                    } else {
                        // 对于其他类型的按钮，直接触发点击
                        selectedView.performClick();
                    }
                } else {
                    // 如果没有找到对应索引的按钮，使用原有的处理逻辑
                    handleQuestionModeKeyEvent();
                }
                return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    // 水平移动选择：实现左右键在所有按钮间切换
    private void moveSelectionHorizontally(int delta) {
        // 获取所有可交互的按钮（包括问题选项和底部操作按钮）
        List<View> allInteractiveViews = new ArrayList<>();

        // 如果是组预览模式，不添加问题选项按钮，只允许操作底部按钮
        if (!isGroupPreviewMode) {
            // 添加问题选项按钮
            if (!allRadioGroups.isEmpty()) {
                RadioGroup currentRadioGroup = allRadioGroups.get(0); // 只有一个问题，所以只有一个RadioGroup
                for (int i = 0; i < currentRadioGroup.getChildCount(); i++) {
                    if (currentRadioGroup.getChildAt(i) instanceof RadioButton) {
                        allInteractiveViews.add(currentRadioGroup.getChildAt(i));
                    }
                }
            }
        }

        // 添加底部操作按钮（按照上一页、下一页、扫描、相机、确认（组预览模式）、首页、语音标注（组预览模式）、通话的顺序）
        List<Button> bottomButtonsList = new ArrayList<>();
        bottomButtonsList.add(prevPageButton);
        bottomButtonsList.add(nextPageButton);
        bottomButtonsList.add(scanButton);
        bottomButtonsList.add(cameraButton);
        if (!isGroupPreviewMode) {
            bottomButtonsList.add(recognitionButton);
            bottomButtonsList.add(distanceButton);
            bottomButtonsList.add(calibrationButton);
        }
        // 只在组预览模式下添加确认按钮
        if (isGroupPreviewMode && confirmButton != null) {
            bottomButtonsList.add(confirmButton);
        }
        bottomButtonsList.add(backButton);
        // 只在组预览模式下添加语音标注按钮
        if (isGroupPreviewMode && voiceRemarkButton != null) {
            bottomButtonsList.add(voiceRemarkButton);
        }
        bottomButtonsList.add(guideButton);
        bottomButtonsList.add(videoCallButton);
        if(switchFlow!=null) bottomButtonsList.add(switchFlow);

        for (Button button : bottomButtonsList) {
            if (button != null) {
                allInteractiveViews.add(button);
            }
        }

        // 计算当前焦点位置
        int currentFocusIndex = currentSelectedButtonIndex;
        if (currentFocusIndex >= allInteractiveViews.size()) {
            currentFocusIndex = 0;
        }

        // 根据方向键更新焦点位置
        int newFocusIndex = currentFocusIndex + (delta > 0 ? 1 : -1);

        // 循环切换：到达末尾时回到开头，到达开头时回到末尾
        if (newFocusIndex < 0) {
            newFocusIndex = allInteractiveViews.size() - 1;
        } else if (newFocusIndex >= allInteractiveViews.size()) {
            newFocusIndex = 0;
        }
        // 更新当前选中按钮索引
        currentSelectedButtonIndex = newFocusIndex;
        // 更新视觉焦点
        updateVisualFocus();
    }

    // 选中视觉效果：实现所有按钮的统一焦点管理
    private void updateVisualFocus() {
        // 扫描模式下仅高亮扫描结果按钮
        if (isScanMode && scanResultPanel != null && scanResultPanel.getVisibility() == View.VISIBLE) {
            updateScanResultFocus();
            return;
        }
        // 获取所有可交互的按钮
        List<View> allInteractiveViews = new ArrayList<>();
        // 如果是组预览模式，不添加问题选项按钮，只允许操作底部按钮
        if (!isGroupPreviewMode) {
            // 添加问题选项按钮
            if (!allRadioGroups.isEmpty()) {
                RadioGroup currentRadioGroup = allRadioGroups.get(0); // 只有一个问题
                for (int i = 0; i < currentRadioGroup.getChildCount(); i++) {
                    if (currentRadioGroup.getChildAt(i) instanceof RadioButton) {
                        allInteractiveViews.add(currentRadioGroup.getChildAt(i));
                        // 重置所有RadioButton的背景
                        ((RadioButton) currentRadioGroup.getChildAt(i)).setBackgroundColor(Color.TRANSPARENT);
                    }
                }
            }
        } else {
            // 预览模式下，重置所有RadioButton的背景（但不添加到可交互列表）
            for (RadioGroup radioGroup : allRadioGroups) {
                for (int i = 0; i < radioGroup.getChildCount(); i++) {
                    if (radioGroup.getChildAt(i) instanceof RadioButton) {
                        ((RadioButton) radioGroup.getChildAt(i)).setBackgroundColor(Color.TRANSPARENT);
                    }
                }
            }
        }

        // 添加底部操作按钮
        // 根据模式决定是否包含确认按钮和语音标注按钮（只在组预览模式下显示）
        // 顺序：上一步、下一步、扫描、拍照、确认（组预览模式）、首页、语音标注（组预览模式）、通话
        List<Button> bottomButtonsList = new ArrayList<>();
        bottomButtonsList.add(prevPageButton);
        bottomButtonsList.add(nextPageButton);
        bottomButtonsList.add(scanButton);
        bottomButtonsList.add(cameraButton);
        if (!isGroupPreviewMode) {
            bottomButtonsList.add(recognitionButton);
            bottomButtonsList.add(distanceButton);
            bottomButtonsList.add(calibrationButton);
        }
        // 只在组预览模式下添加确认按钮
        if (isGroupPreviewMode && confirmButton != null) {
            bottomButtonsList.add(confirmButton);
        }
        bottomButtonsList.add(backButton);
        if (isGroupPreviewMode && voiceRemarkButton != null) {
            bottomButtonsList.add(voiceRemarkButton);
        }
        bottomButtonsList.add(guideButton);
        bottomButtonsList.add(videoCallButton);
        if(switchFlow!=null) bottomButtonsList.add(switchFlow);

        for (Button button : bottomButtonsList) {
            if (button != null) {
                allInteractiveViews.add(button);
                // 重置所有底部按钮的背景，使用 setBackground 完全替换默认背景
                button.setBackground(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            }
        }

        // 确保问题文本高亮
        for (TextView question : questionTextViews) {
            question.setTextColor(Color.parseColor("#CCCCCC"));
            question.setTypeface(null, Typeface.BOLD);
        }

        // 在预览模式下，确保焦点索引不指向RadioButton
        if (isGroupPreviewMode && currentSelectedButtonIndex < 0) {
            currentSelectedButtonIndex = 0; // 从第一个底部按钮开始
        }

        // 设置当前选中按钮的视觉效果
        if (currentSelectedButtonIndex >= 0 && currentSelectedButtonIndex < allInteractiveViews.size()) {
            View selectedView = allInteractiveViews.get(currentSelectedButtonIndex);

            if (selectedView instanceof RadioButton) {
                // 对于RadioButton，只高亮背景，不改变选中状态
                RadioButton radioButton = (RadioButton) selectedView;
                radioButton.setBackgroundColor(Color.parseColor("#805A61B2"));
            } else if (selectedView instanceof Button) {
                // 对于普通按钮，设置背景色表示焦点
                Button button = (Button) selectedView;
                // 语音标注、首页、通话按钮选中时使用黑色背景，其他按钮使用紫色背景
                if (button == voiceRemarkButton || button == backButton || button == videoCallButton) {
                    button.setBackground(new android.graphics.drawable.ColorDrawable(Color.parseColor("#80000000"))); // 黑色，50%透明度
                } else {
                    button.setBackground(new android.graphics.drawable.ColorDrawable(Color.parseColor("#80E6E6FA"))); // 紫色
                }
            }
        }
    }

    // 扫描结果按钮高亮
    private void updateScanResultFocus() {
        if (scanNormalButton != null)
            scanNormalButton.setBackgroundColor(Color.TRANSPARENT);
        if (scanAbnormalButton != null)
            scanAbnormalButton.setBackgroundColor(Color.TRANSPARENT);
        if (scanContinueButton != null)
            scanContinueButton.setBackgroundColor(Color.TRANSPARENT);
        if (scanBackButton != null)
            scanBackButton.setBackgroundColor(Color.TRANSPARENT);

        if (currentScanSelectedIndex == 0 && scanNormalButton != null) {
            scanNormalButton.setBackgroundColor(Color.parseColor("#80E6E6FA"));
        } else if (currentScanSelectedIndex == 1 && scanAbnormalButton != null) {
            scanAbnormalButton.setBackgroundColor(Color.parseColor("#80E6E6FA"));
        } else if (currentScanSelectedIndex == 2 && scanContinueButton != null) {
            scanContinueButton.setBackgroundColor(Color.parseColor("#80E6E6FA"));
        } else if (currentScanSelectedIndex == 3 && scanBackButton != null) {
            scanBackButton.setBackgroundColor(Color.parseColor("#80E6E6FA"));
        }
    }

    // 保存当前选择结果
    private void confirmCurrentSelectionAndMoveToNextRow() {
        if (currentRowIndex >= 0 && currentRowIndex < allRadioGroups.size()) {
            RadioGroup currentGroup = allRadioGroups.get(currentRowIndex);
            // 记录通过Enter键确认选中的行
            confirmedRowIndices.add(currentRowIndex);
        }
        // 移动到下一个问题
        if (currentQuestionIndex < totalQuestions - 1) {
            onNextPage();
        }

        updateVisualFocus();
    }

    // 统一封装 TTS 播报，确保初始化完成并传入非空 utteranceId
    // private void speakText(String text) {
    // if (tts == null || !isTtsReady) {
    // Log.w("CheckActivityBase", "TTS not ready, skip speak");
    // return;
    // }
    // String utteranceId = "utter_" + System.currentTimeMillis();
    // int result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId);
    // if (result == TextToSpeech.ERROR) {
    // Log.e("CheckActivityBase", "TTS speak failed");
    // }
    // }

    @Override
    protected void onResume() {
        super.onResume();
        distanceButton.setText("距离  " + opticalProfiles.distance() + " cm");
        isCameraPreviewVisible = false;
        if (cameraPreviewOverlay != null) {
            cameraPreviewOverlay.setVisibility(View.GONE);
            cameraPreviewOverlay.setAlpha(0f);
        }
        if (cameraPreview != null) {
            cameraPreview.setVisibility(View.GONE);
            cameraPreview.setAlpha(0f);
        }
        showAllMainContentAfterCamera();
        shouldKeepCameraHiddenOnResume = false;
    }

    @Override
    protected void onPause() {
        stopPrompt();
        cameraPreviewGeneration++;
        if (recognitionMode) {
            configureRecognitionPreview(false);
            if (cameraProvider != null) {
                cameraProvider.unbindAll();
                imageCapture = null;
            }
        }
        super.onPause();
        // 返回时由用户重新开启预览或实景识别
        shouldKeepCameraHiddenOnResume = true;
        if (cameraPreviewOverlay != null) {
            cameraPreviewOverlay.setVisibility(View.GONE);
            cameraPreviewOverlay.setAlpha(0f);
        }
        if (cameraPreview != null) {
            cameraPreview.setVisibility(View.GONE);
            cameraPreview.setAlpha(0f);
        }
    }

    /**
     * 处理图像进行检测
     */
    private void processImageForDetection(ImageProxy image) {
        isDetecting = true;

        // 在后台线程中处理图像
        new Thread(() -> {
            try {
                // 将ImageProxy转换为Bitmap，然后转为Base64
                String base64Image = convertImageProxyToBase64(image);
                image.close();

                if (base64Image != null && !base64Image.isEmpty()) {
                    // 调用检测API
                    callDetectionApi(base64Image);
                } else {
                    Log.w("CheckActivityBase", "图像转换为Base64失败");
                    isDetecting = false;
                }
            } catch (Exception e) {
                Log.e("CheckActivityBase", "处理图像失败", e);
                image.close();
                isDetecting = false;
            }
        }).start();
    }

    /**
     * 将ImageProxy转换为Base64编码的字符串
     */
    private String convertImageProxyToBase64(ImageProxy image) {
        try {
            // 获取Y、U、V平面
            ImageProxy.PlaneProxy[] planes = image.getPlanes();
            ImageProxy.PlaneProxy yPlane = planes[0];
            ImageProxy.PlaneProxy uPlane = planes[1];
            ImageProxy.PlaneProxy vPlane = planes[2];

            int ySize = yPlane.getBuffer().remaining();
            int uSize = uPlane.getBuffer().remaining();
            int vSize = vPlane.getBuffer().remaining();

            byte[] nv21 = new byte[ySize + uSize + vSize];

            // 复制Y平面
            yPlane.getBuffer().get(nv21, 0, ySize);

            // 复制UV平面
            vPlane.getBuffer().get(nv21, ySize, vSize);
            uPlane.getBuffer().get(nv21, ySize + vSize, uSize);

            // 使用YuvImage转换为JPEG
            YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21,
                    image.getWidth(), image.getHeight(), null);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            yuvImage.compressToJpeg(new Rect(0, 0, image.getWidth(), image.getHeight()),
                    80, outputStream);

            byte[] jpegData = outputStream.toByteArray();
            outputStream.close();

            // 转换为Base64
            return Base64.encodeToString(jpegData, Base64.NO_WRAP);
        } catch (Exception e) {
            Log.e("CheckActivityBase", "转换图像为Base64失败", e);
            return null;
        }
    }

    /**
     * 调用Python检测API
     */
    private void callDetectionApi(String base64Image) {
        try {
            // 构建请求体JSON
            JsonObject requestJson = new JsonObject();
            requestJson.addProperty("image", base64Image);

            // 创建RequestBody
            RequestBody body = RequestBody.create(
                    requestJson.toString(),
                    MediaType.parse("application/json; charset=utf-8"));

            // 使用Retrofit发送请求
            FileUploadService detectionService = RetrofitClient.getClient().create(FileUploadService.class);
            String detectionUrl = "http://" + ServerAddressStore.getServerIp() + ":" + DETECTION_API_PORT
                    + DETECTION_API_PATH;
            Call<ResponseBody> call = detectionService.detectCabinet(detectionUrl, body);

            call.enqueue(new Callback<ResponseBody>() {
                @Override
                public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                    isDetecting = false;
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            String responseData = response.body().string();
                            Log.d("CheckActivityBase", "检测响应: " + responseData);
                            handleDetectionResult(responseData);
                        } catch (IOException e) {
                            Log.e("CheckActivityBase", "读取检测响应失败", e);
                        }
                    } else {
                        Log.e("CheckActivityBase", "检测请求失败，状态码: " + response.code());
                    }
                }

                @Override
                public void onFailure(Call<ResponseBody> call, Throwable t) {
                    isDetecting = false;
                    Log.e("CheckActivityBase", "检测请求失败: " + t.getMessage());
                }
            });

        } catch (Exception e) {
            isDetecting = false;
            Log.e("CheckActivityBase", "调用检测API异常", e);
        }
    }

    /**
     * 处理检测结果
     */

    private long lastDetectedTime = 0; // 上次检测到机柜的时间（毫秒）
    private boolean isInCabinetArea = false; // 当前是否处于机柜区域
    private final Object detectionLock = new Object(); // 避免并发问题（可选，但推荐）

    // 长时间未检测到机柜提示相关
    private long firstDetectionAttemptTime = 0; // 首次检测尝试的时间（毫秒）
    private boolean hasEverDetectedCabinet = false; // 是否曾经检测到过机柜
    private boolean noCabinetWarningPlayed = false; // 是否已经播放过"未检测到机柜"提示
    private static final long NO_CABINET_WARNING_DELAY = 15000; // 开始检测15秒后若仍未检测到机柜则提示

    /**
     * 从YOLO检测响应JSON中解析检测框列表
     */
    private List<DetectionOverlayView.DetectionBox> parseDetectionBoxes(JsonObject jsonResponse) {
        List<DetectionOverlayView.DetectionBox> boxes = new ArrayList<>();
        try {
            if (!jsonResponse.has("detections"))
                return boxes;
            JsonObject detections = jsonResponse.getAsJsonObject("detections");

            for (String label : new String[] { "A", "B", "C" }) {
                if (!detections.has(label))
                    continue;
                JsonArray labelBoxes = detections.getAsJsonArray(label);
                for (int i = 0; i < labelBoxes.size(); i++) {
                    JsonObject bbox = labelBoxes.get(i).getAsJsonObject();
                    float xmin = bbox.get("xmin").getAsFloat();
                    float ymin = bbox.get("ymin").getAsFloat();
                    float xmax = bbox.get("xmax").getAsFloat();
                    float ymax = bbox.get("ymax").getAsFloat();

                    // 转为 x,y,w,h 格式（YOLO 640坐标空间）
                    DetectionOverlayView.DetectionBox box = new DetectionOverlayView.DetectionBox();
                    box.label = label;
                    box.x = xmin;
                    box.y = ymin;
                    box.w = xmax - xmin;
                    box.h = ymax - ymin;
                    box.conf = 0.85f; // 默认置信度（API未返回，后续可扩展）
                    boxes.add(box);
                }
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "解析检测框失败", e);
        }
        return boxes;
    }

    private void onKnobAction() {
        lastKnobActionTime = System.currentTimeMillis();
    }

    private void handleDetectionResult(String responseData) {
        try {
            JsonObject jsonResponse = JsonParser.parseString(responseData).getAsJsonObject();
            boolean success = jsonResponse.get("success").getAsBoolean();
            if (success) {
                int detectionCount = jsonResponse.get("detection_count").getAsInt();

                // 获取各标签的检测数量
                JsonObject labelCounts = jsonResponse.has("label_counts")
                        ? jsonResponse.getAsJsonObject("label_counts")
                        : null;

                int countA = 0;
                int countB = 0;
                if (labelCounts != null) {
                    countA = labelCounts.has("A") ? labelCounts.get("A").getAsInt() : 0;
                    countB = labelCounts.has("B") ? labelCounts.get("B").getAsInt() : 0;
                }

                final int finalCountA = countA;
                final int finalCountB = countB;

                runOnUiThread(() -> {
                    synchronized (detectionLock) {
                        long currentTime = System.currentTimeMillis();

                        // 记录首次检测尝试时间
                        if (firstDetectionAttemptTime == 0) {
                            firstDetectionAttemptTime = currentTime;
                        }

                        if (detectionCount > 0) {
                            // 检测到机柜
                            // 标记曾经检测到过机柜
                            if (!hasEverDetectedCabinet) {
                                hasEverDetectedCabinet = true;
                                Log.i("CheckActivityBase", "首次检测到列控机柜");
                            }
                            // 重置未检测到机柜的提示状态（允许下次进入时再次提示）
                            noCabinetWarningPlayed = false;

                            // 解析检测框 → 更新叠加层
                            List<DetectionOverlayView.DetectionBox> boxes = parseDetectionBoxes(jsonResponse);
                            if (detectionOverlay != null) {
                                detectionOverlay.updateDetections(boxes);
                            }

                            // 更新底部状态栏为"已检测到机柜"
                            updateDetectionStatus(true, finalCountA, finalCountB);

                            try {
                                String detailMsg = "检测到目标: ";
                                if (finalCountA > 0) {
                                    detailMsg += "A型机柜" + finalCountA + "个";
                                }
                                if (finalCountB > 0) {
                                    if (finalCountA > 0)
                                        detailMsg += ", ";
                                    detailMsg += "B型机柜" + finalCountB + "个";
                                }
                                // showToast(detailMsg);
                            } catch (Exception e) {
                                Log.w("CheckActivityBase", "Toast显示失败，但不影响功能", e);
                            }
                            Log.i("CheckActivityBase",
                                    "检测成功: A型=" + finalCountA + ", B型=" + finalCountB + ", 总计=" + detectionCount);

                            // 如果之前不在区域，现在首次检测到 → 播放语音提醒
                            if (!isInCabinetArea) {
                                audioPlayHelper.playAudio("join");
                                isInCabinetArea = true;
                            }
                            // 更新最后检测时间
                            lastDetectedTime = currentTime;
                        } else {
                            Log.d("CheckActivityBase", "未检测到列控机柜");

                            // 无检测结果 → 叠加层自动淡出（内部missCount机制）
                            if (detectionOverlay != null) {
                                detectionOverlay.updateDetections(null);
                            }

                            // 检查是否已经超过6秒未检测到（离开机柜区域）
                            if (isInCabinetArea && (currentTime - lastDetectedTime >= 3000)) {
                                audioPlayHelper.playAudio("leave");
                                isInCabinetArea = false;
                                // 重置时间，避免在当前轮重复触发离开语音
                                lastDetectedTime = 0;
                                // 离开机柜区域后更新状态栏
                                updateDetectionStatus(false, 0, 0);
                            }

                            // 长时间未检测到机柜提示：从开始检测到现在一直没检测到机柜
                            if (!hasEverDetectedCabinet && !noCabinetWarningPlayed
                                    && (currentTime - firstDetectionAttemptTime >= NO_CABINET_WARNING_DELAY)) {
                                audioPlayHelper.playAudio("no_cabinet");
                                noCabinetWarningPlayed = true;
                                // 更新底部状态栏为"未检测到机柜"
                                updateNoCabinetWarning();
                                Log.i("CheckActivityBase", "长时间未检测到机柜，已播报提示");
                            }
                        }
                    }
                });
            } else {
                String message = jsonResponse.get("message").getAsString();
                Log.e("CheckActivityBase", "检测失败: " + message);
            }
        } catch (Exception e) {
            Log.e("CheckActivityBase", "解析检测结果失败", e);
        }
    }

    /**
     * 更新底部检测状态栏——检测到机柜时
     * 
     * @param detected 是否检测到机柜
     * @param countA   A型机柜数量
     * @param countB   B型机柜数量
     */
    private void updateDetectionStatus(boolean detected, int countA, int countB) {
        if (detectionStatusBar == null || detectionStatusText == null || detectionStatusIcon == null) {
            return;
        }
        if (detected) {
            detectionStatusIcon.setText("✅");
            StringBuilder sb = new StringBuilder("已检测到机柜");
            if (countA > 0) {
                sb.append("  A型×").append(countA);
            }
            if (countB > 0) {
                sb.append("  B型×").append(countB);
            }
            detectionStatusText.setText(sb.toString());
            detectionStatusText.setTextColor(Color.parseColor("#80CBC4"));
        } else {
            detectionStatusIcon.setText("🔍");
            detectionStatusText.setText("检测中...");
            detectionStatusText.setTextColor(Color.parseColor("#81D4FA"));
        }
    }

    /**
     * 更新底部检测状态栏——长时间未检测到机柜警告
     */
    private void updateNoCabinetWarning() {
        if (detectionStatusBar == null || detectionStatusText == null || detectionStatusIcon == null) {
            return;
        }
        detectionStatusIcon.setText("⚠️");
        detectionStatusText.setText("未检测到机柜，请调整摄像头角度");
        detectionStatusText.setTextColor(Color.parseColor("#FFCC00"));
    }

    private boolean progressDiscarded;

    private void discardProgress() {
        if (progressDiscarded || currentSessionId == null) return;
        progressDiscarded = true;
        if (flowStore != null) flowStore.discard(currentSessionId);
        else {
            clearCachedAnswersForFreshSession();
            clearAllLocalImageInfo();
        }
    }

    @Override public void finish() {
        discardProgress();
        super.finish();
    }

    @Override
    protected void onDestroy() {
        // CLEAR_TOP (including Home from the guide) can finish us without finish().
        if (isFinishing() && !isChangingConfigurations()) discardProgress();
        if(flowSpeech!=null){flowSpeech.shutdown();flowSpeech=null;}
        if(patrolRecognition!=null)patrolRecognition.close();
        super.onDestroy();

        // 停止检测
        isDetecting = false;
        if (detectionHandler != null) {
            detectionHandler.removeCallbacksAndMessages(null);
        }

        if (cameraProvider != null) {
            cameraProvider.unbindAll();
            cameraProvider = null;
        }

        if (remarkDialog != null) remarkDialog.dismiss();

        // 清除检测叠加层
        if (detectionOverlay != null) {
            detectionOverlay.clear();
        }

        // 释放语音合成控件资源
        // if (tts != null) {
        // tts.shutdown();
        // }

        // 释放音频播放资源
        if (audioPlayHelper != null) {
            audioPlayHelper.release();
        }
        // 清理临时图片文件
        if (photoFile != null && photoFile.exists()) {
            boolean deleted = photoFile.delete();
            if (deleted) {
                Log.d("CheckActivityBase", "临时图片文件已删除");
            } else {
                Log.w("CheckActivityBase", "临时图片文件删除失败");
            }
        }
    }

    // 限制上下方向键
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            int keyCode = event.getKeyCode();
            if (keyCode == KeyEvent.KEYCODE_NAVIGATE_PREVIOUS) keyCode = KeyEvent.KEYCODE_DPAD_LEFT;
            if (keyCode == KeyEvent.KEYCODE_NAVIGATE_NEXT) keyCode = KeyEvent.KEYCODE_DPAD_RIGHT;
            if (keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) keyCode = KeyEvent.KEYCODE_ENTER;
            if (event.getRepeatCount() > 0 && (keyCode == KeyEvent.KEYCODE_ENTER
                    || keyCode == KeyEvent.KEYCODE_DPAD_CENTER)) return true;

            if (!recognitionMode && cameraPreviewOverlay != null
                    && cameraPreviewOverlay.getVisibility() == View.VISIBLE) {
                if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                        || keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER
                        || keyCode == KeyEvent.KEYCODE_NAVIGATE_NEXT || keyCode == KeyEvent.KEYCODE_NAVIGATE_PREVIOUS) {
                    handleCameraPreviewKeyEvent(keyCode);
                    return true;
                }
                if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN || keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                    return true;
                }
            }

            if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                    keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
                    keyCode == KeyEvent.KEYCODE_ENTER ||
                    keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                    keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                    keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                // 旋钮操作 → 抑制语音误触发
                onKnobAction();
                // 屏蔽上下方向键，不改变当前行
                if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN || keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                    return true;
                }
                // 将左右和确认键交给当前逻辑处理
                onKeyDown(keyCode, event);
                return true;
            }

        }
        return super.dispatchKeyEvent(event);
    }

}
