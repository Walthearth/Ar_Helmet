package com.example.eyeandroidproject;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class IncomingCallActivity extends BaseVoiceActivity {

    public static final String RESULT_ANSWER = "answer";
    public static final String RESULT_REJECT = "reject";

    private TextView tvCallerName;
    private Button btnAnswer;
    private Button btnReject;

    private String callerName;
    private String fromUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_incoming_call);

        // 获取来电信息
        callerName = getIntent().getStringExtra("callerName");
        fromUserId = getIntent().getStringExtra("fromUserId");

        initViews();
    }

    private void initViews() {
        tvCallerName = findViewById(R.id.tv_caller_name);
        btnAnswer = findViewById(R.id.btn_answer);
        btnReject = findViewById(R.id.btn_reject);

        tvCallerName.setText(callerName != null ? callerName : "未知用户");

        btnAnswer.setOnClickListener(v -> handleAnswer());
        btnReject.setOnClickListener(v -> handleReject());
    }

    private void handleAnswer() {
        Intent resultIntent = new Intent();
        resultIntent.putExtra("action", RESULT_ANSWER);
        resultIntent.putExtra("fromUserId", fromUserId);
        setResult(RESULT_OK, resultIntent);
        finish();
    }

    private void handleReject() {
        Intent resultIntent = new Intent();
        resultIntent.putExtra("action", RESULT_REJECT);
        resultIntent.putExtra("fromUserId", fromUserId);
        setResult(RESULT_OK, resultIntent);
        finish();
    }

    @Override
    public void onBackPressed() {
        // 防止用户通过返回键关闭来电界面
        // 可选：也可以调用 handleReject()
    }

    @Override protected boolean handleExtraCommand(String cmd) {
        if ("接听".equals(cmd)) return press(btnAnswer);
        if ("拒绝".equals(cmd)) return press(btnReject);
        return false;
    }
}
