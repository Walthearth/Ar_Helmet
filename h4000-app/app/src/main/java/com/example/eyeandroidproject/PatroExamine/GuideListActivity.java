package com.example.eyeandroidproject.PatroExamine;

import com.example.eyeandroidproject.BaseVoiceActivity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eyeandroidproject.API.GuideApiService;
import com.example.eyeandroidproject.API.RetrofitClient;
import com.example.eyeandroidproject.R;
import com.example.eyeandroidproject.Manager.UserInfoManager;
import com.example.eyeandroidproject.OV.LoginResponse;
import com.example.eyeandroidproject.OV.guide.FaultInstructionDTO;
import com.example.eyeandroidproject.OV.guide.GuideStepDTO;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GuideListActivity extends BaseVoiceActivity implements StepAdapter.OnStepClickListener, FaultAdapter.OnFaultClickListener {

    public static final String EXTRA_TYPE = "type"; // routine | maintenance | fault

    private RecyclerView recyclerView;
    private View progressBar;
    private TextView tvEmpty;
    private StepAdapter stepAdapter;
    private FaultAdapter faultAdapter;
    private final List<GuideData.StepItem> stepItems = new ArrayList<>();
    private final List<GuideData.FaultItem> faultItems = new ArrayList<>();
    private GuideApiService guideApiService;
    private String currentType = "routine";
    private String authToken;
    // 旋钮（DPAD）导航：列表当前选中项索引
    private int selectedListIndex = 0;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_guide_list);


        ImageButton btnBack = findViewById(R.id.btn_back);
        TextView tvTitle = findViewById(R.id.tv_page_title);
        TextView tvIntro = findViewById(R.id.tv_intro);
        recyclerView = findViewById(R.id.rv_list);
        progressBar = findViewById(R.id.progress_bar);
        tvEmpty = findViewById(R.id.tv_empty);// 设置状态栏透明并让内容延伸到状态栏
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
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        // 物理滚轮：视图级监听先于 RecyclerView 原生滚轮消费，驱动选中项高亮
        recyclerView.setOnGenericMotionListener(this::onRecyclerViewScroll);

        btnBack.setOnClickListener(v -> finish());

        guideApiService = RetrofitClient.getClient().create(GuideApiService.class);
        authToken = new UserInfoManager(this).getToken();
        if (authToken == null || authToken.isEmpty()) {
            Toast.makeText(this, "请先登录后再查看指导内容", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        currentType = getIntent().getStringExtra(EXTRA_TYPE);
        if (currentType == null) currentType = "routine";

        switch (currentType) {
            case "routine": {
                tvTitle.setText("日常巡检");
                tvIntro.setText(GuideData.getRoutineIntro());
                stepAdapter = new StepAdapter(stepItems, this);
                recyclerView.setAdapter(stepAdapter);
                loadRoutineSteps();
                break;
            }
            case "maintenance": {
                tvTitle.setText("集中检修内容");
                tvIntro.setText(GuideData.getMaintenanceIntro());
                stepAdapter = new StepAdapter(stepItems, this);
                recyclerView.setAdapter(stepAdapter);
                loadMaintenanceSteps();
                break;
            }
            case "fault": {
                tvTitle.setText("故障判断分析");
                tvIntro.setText("");
                faultAdapter = new FaultAdapter(faultItems, this);
                recyclerView.setAdapter(faultAdapter);
                loadFaultInstructions();
                break;
            }
        }
    }

    @Override
    public void onStepClick(GuideData.StepItem item) {
        Intent intent = new Intent(this, GuideDetailActivity.class);
        intent.putExtra(GuideDetailActivity.EXTRA_MODE, "step");
        intent.putExtra(GuideDetailActivity.EXTRA_STEP, item);
        startActivity(intent);
    }

    /**
     * 旋钮（DPAD）导航：上下方向键移动列表选中项，确认键打开选中项详情。
     * 滚轮/编码器发送 NAVIGATE_NEXT/PREVIOUS、SCROLL_FORWARD/BACKWARD，与方向键等效。
     * 列表为空时方向键交还系统处理。
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        Log.d("WheelDebug", "key: action=" + event.getAction() + " code=" + event.getKeyCode()
                + " repeat=" + event.getRepeatCount() + " src=0x" + Integer.toHexString(event.getSource()));
        if (event.getAction() == KeyEvent.ACTION_DOWN
                && recyclerView != null
                && recyclerView.getVisibility() == View.VISIBLE
                && recyclerView.getLayoutManager() instanceof LinearLayoutManager) {
            LinearLayoutManager lm = (LinearLayoutManager) recyclerView.getLayoutManager();
            int count = recyclerView.getAdapter() != null ? recyclerView.getAdapter().getItemCount() : 0;
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_DPAD_DOWN:
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                case KeyEvent.KEYCODE_NAVIGATE_NEXT:
                    if (count > 0 && selectedListIndex < count - 1) {
                        selectedListIndex++;
                        updateListSelection(lm, true);
                    }
                    return true;
                case KeyEvent.KEYCODE_DPAD_UP:
                case KeyEvent.KEYCODE_DPAD_LEFT:
                case KeyEvent.KEYCODE_NAVIGATE_PREVIOUS:
                    if (count > 0 && selectedListIndex > 0) {
                        selectedListIndex--;
                        updateListSelection(lm, true);
                    }
                    return true;
                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_DPAD_CENTER:
                    View itemView = lm.findViewByPosition(selectedListIndex);
                    if (itemView != null) {
                        itemView.performClick();
                    }
                    return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    /** 物理滚轮/编码器：读取鼠标滚轮轴与旋转编码器轴，移动列表选中项 */
    private boolean onRecyclerViewScroll(View v, MotionEvent event) {
        Log.d("WheelDebug", "rv-motion: action=" + event.getAction() + " src=0x"
                + Integer.toHexString(event.getSource()));
        if (event.getAction() == MotionEvent.ACTION_SCROLL
                && recyclerView.getAdapter() != null) {
            float vScroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if (vScroll == 0) {
                vScroll = event.getAxisValue(MotionEvent.AXIS_SCROLL);
            }
            int count = recyclerView.getAdapter().getItemCount();
            if (vScroll > 0 && selectedListIndex < count - 1) {
                selectedListIndex++;
                updateListSelection((LinearLayoutManager) recyclerView.getLayoutManager(), true);
                return true;
            } else if (vScroll < 0 && selectedListIndex > 0) {
                selectedListIndex--;
                updateListSelection((LinearLayoutManager) recyclerView.getLayoutManager(), true);
                return true;
            }
        }
        return false;
    }

    /**
     * 滚轮/编码器通用滚动事件兜底（事件落在列表区域外时走到这里）：移动列表选中项。
     */
    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        Log.d("WheelDebug", "activity-motion: action=" + event.getAction() + " src=0x"
                + Integer.toHexString(event.getSource()));
        if (event.getAction() == MotionEvent.ACTION_SCROLL
                && recyclerView != null
                && recyclerView.getVisibility() == View.VISIBLE
                && recyclerView.getAdapter() != null) {
            float vScroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if (vScroll == 0) {
                vScroll = event.getAxisValue(MotionEvent.AXIS_SCROLL);
            }
            int count = recyclerView.getAdapter().getItemCount();
            if (vScroll > 0 && selectedListIndex < count - 1) {
                selectedListIndex++;
                updateListSelection((LinearLayoutManager) recyclerView.getLayoutManager(), true);
                return true;
            } else if (vScroll < 0 && selectedListIndex > 0) {
                selectedListIndex--;
                updateListSelection((LinearLayoutManager) recyclerView.getLayoutManager(), true);
                return true;
            }
        }
        return super.onGenericMotionEvent(event);
    }

    /** 更新列表选中项的高亮状态并滚动到可见位置 */
    private void updateListSelection(LinearLayoutManager lm, boolean smooth) {
        for (int i = 0; i < lm.getChildCount(); i++) {
            lm.getChildAt(i).setSelected(false);
        }
        View itemView = lm.findViewByPosition(selectedListIndex);
        if (itemView != null) {
            itemView.setSelected(true);
        }
        Log.d("WheelDebug", "select index=" + selectedListIndex + " found=" + (itemView != null)
                + " children=" + lm.getChildCount());
        if (smooth) {
            recyclerView.smoothScrollToPosition(selectedListIndex);
        } else {
            recyclerView.scrollToPosition(selectedListIndex);
        }
    }

    @Override
    public void onFaultClick(GuideData.FaultItem item) {
        Intent intent = new Intent(this, GuideDetailActivity.class);
        intent.putExtra(GuideDetailActivity.EXTRA_MODE, "fault");
        intent.putExtra(GuideDetailActivity.EXTRA_FAULT, item);
        startActivity(intent);
    }

    private void loadRoutineSteps() {
        showLoading(true);
        guideApiService.getDailyInspectionSteps(authToken).enqueue(new Callback<LoginResponse<List<GuideStepDTO>>>() {
            @Override
            public void onResponse(Call<LoginResponse<List<GuideStepDTO>>> call, Response<LoginResponse<List<GuideStepDTO>>> response) {
                showLoading(false);
                if (handleStepResponse(response)) return;
                showEmptyMessage(true, "暂无日常巡检数据");
            }

            @Override
            public void onFailure(Call<LoginResponse<List<GuideStepDTO>>> call, Throwable t) {
                showLoading(false);
                showEmptyMessage(true, "获取日常巡检失败");
                Toast.makeText(GuideListActivity.this, "获取日常巡检失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadMaintenanceSteps() {
        showLoading(true);
        guideApiService.getCentralizedMaintenanceSteps(authToken).enqueue(new Callback<LoginResponse<List<GuideStepDTO>>>() {
            @Override
            public void onResponse(Call<LoginResponse<List<GuideStepDTO>>> call, Response<LoginResponse<List<GuideStepDTO>>> response) {
                showLoading(false);
                if (handleStepResponse(response)) return;
                showEmptyMessage(true, "暂无集中检修内容");
            }

            @Override
            public void onFailure(Call<LoginResponse<List<GuideStepDTO>>> call, Throwable t) {
                showLoading(false);
                showEmptyMessage(true, "获取集中检修失败");
                Toast.makeText(GuideListActivity.this, "获取集中检修失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadFaultInstructions() {
        showLoading(true);
        guideApiService.getFaultInstructions(authToken).enqueue(new Callback<LoginResponse<List<FaultInstructionDTO>>>() {
            @Override
            public void onResponse(Call<LoginResponse<List<FaultInstructionDTO>>> call, Response<LoginResponse<List<FaultInstructionDTO>>> response) {
                showLoading(false);
                if (response.isSuccessful() && response.body() != null && response.body().getCode() != null && response.body().getCode() == 200) {
                    updateFaultList(response.body().getData());
                    return;
                }
                showEmptyMessage(true, "暂无故障判断数据");
            }

            @Override
            public void onFailure(Call<LoginResponse<List<FaultInstructionDTO>>> call, Throwable t) {
                showLoading(false);
                showEmptyMessage(true, "获取故障判断失败");
                Toast.makeText(GuideListActivity.this, "获取故障判断失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private boolean handleStepResponse(Response<LoginResponse<List<GuideStepDTO>>> response) {
        if (response.isSuccessful() && response.body() != null && response.body().getCode() != null && response.body().getCode() == 200) {
            updateStepList(response.body().getData());
            return true;
        }
        return false;
    }

    private void updateStepList(List<GuideStepDTO> data) {
        stepItems.clear();
        if (data != null) {
            int fallbackIndex = 1;
            for (GuideStepDTO dto : data) {
                int displayIndex = dto.getStep() > 0 ? dto.getStep() : fallbackIndex;
                String[] images = extractImages(dto);
                stepItems.add(new GuideData.StepItem(
                        displayIndex,
                        dto.getStepName(),
                        dto.getContent(),
                        dto.getArGuidance(),
                        dto.getJudgement(),
                        dto.getEvidence(),
                        images[0],
                        images[1]
                ));
                fallbackIndex++;
            }
        }
        if (stepAdapter != null) {
            stepAdapter.notifyDataSetChanged();
        }
        resetListSelection();
        showEmptyMessage(stepItems.isEmpty(), currentType.equals("routine") ? "暂无日常巡检数据" : "暂无集中检修内容");
    }

    private void updateFaultList(List<FaultInstructionDTO> data) {
        faultItems.clear();
        if (data != null) {
            int fallbackIndex = 1;
            for (FaultInstructionDTO dto : data) {
                int index = dto.getFaultId() > 0 ? dto.getFaultId() : fallbackIndex;
                faultItems.add(new GuideData.FaultItem(
                        index,
                        dto.getFaultDescription(),
                        dto.getCauseAnalysis(),
                        dto.getMeasures()
                ));
                fallbackIndex++;
            }
        }
        if (faultAdapter != null) {
            faultAdapter.notifyDataSetChanged();
        }
        resetListSelection();
        showEmptyMessage(faultItems.isEmpty(), "暂无故障判断数据");
    }

    /** 数据刷新后重置旋钮选中项到第一项 */
    private void resetListSelection() {
        selectedListIndex = 0;
        recyclerView.post(() -> {
            if (recyclerView.getLayoutManager() instanceof LinearLayoutManager) {
                updateListSelection((LinearLayoutManager) recyclerView.getLayoutManager(), false);
            }
        });
    }

    private void showLoading(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (tvEmpty != null && show) {
            tvEmpty.setVisibility(View.GONE);
        }
    }

    private void showEmptyMessage(boolean show, String message) {
        if (tvEmpty == null) return;
        tvEmpty.setText(message);
        tvEmpty.setVisibility(show ? View.VISIBLE : View.GONE);
        if (recyclerView != null) {
            recyclerView.setVisibility(show ? View.GONE : View.VISIBLE);
        }
    }

    private String[] extractImages(GuideStepDTO dto) {
        String first = null;
        String second = null;
        if (dto.getPhotoUrlList() != null && !dto.getPhotoUrlList().isEmpty()) {
            first = dto.getPhotoUrlList().get(0);
            if (dto.getPhotoUrlList().size() > 1) {
                second = dto.getPhotoUrlList().get(1);
            }
        } else if (dto.getPhotoUrl() != null && !dto.getPhotoUrl().isEmpty()) {
            String[] arr = dto.getPhotoUrl().split(",");
            if (arr.length > 0) first = arr[0].trim();
            if (arr.length > 1) second = arr[1].trim();
        }
        return new String[]{first, second};
    }

    @Override protected boolean handleExtraCommand(String cmd) {
        if (recyclerView.getAdapter() == null || !recyclerView.isShown()) return false;
        int count = recyclerView.getAdapter().getItemCount();
        int delta = ("上一个".equals(cmd) || "上一项".equals(cmd)) ? -1 :
                ("下一个".equals(cmd) || "下一项".equals(cmd)) ? 1 : 0;
        if (delta != 0 && count > 0) {
            selectedListIndex = Math.max(0, Math.min(count - 1, selectedListIndex + delta));
            updateListSelection((LinearLayoutManager) recyclerView.getLayoutManager(), true);
            return true;
        }
        int i = "打开".equals(cmd) || "确认".equals(cmd) ? selectedListIndex :
                com.example.eyeandroidproject.Utils.VoiceCommands.itemIndex(cmd);
        if (i < 0 || i >= count) return false;
        if ("fault".equals(currentType)) onFaultClick(faultItems.get(i));
        else onStepClick(stepItems.get(i));
        return true;
    }
}
