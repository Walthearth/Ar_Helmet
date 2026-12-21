package com.example.eyeandroidproject.constants;

import com.baidu.speech.asr.SpeechConstant;
import com.example.eyeandroidproject.BuildConfig;

import java.util.LinkedHashMap;
import java.util.Map;

public class BuildVoiceConfig {
    public static String getAk() {
        return BuildConfig.BAIDU_ASR_API_KEY;
    }

    public static String getSk() {
        return BuildConfig.BAIDU_ASR_SECRET_KEY;
    }

    public static String getAppId() {
        return BuildConfig.BAIDU_ASR_APP_ID;
    }

    public static boolean isConfigured() {
        return !getAppId().isEmpty() && !getAk().isEmpty() && !getSk().isEmpty();
    }

    public static Map<String, Object> getParam() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(SpeechConstant.APP_ID, getAppId());
        params.put(SpeechConstant.APP_KEY, getAk());
        params.put(SpeechConstant.SECRET, getSk());
        // 在线 ASR 语言模型参数（必须）
        params.put(SpeechConstant.LANGUAGE, "zh");  // 中文
        params.put(SpeechConstant.SAMPLE_RATE, 16000);  // 16kHz 采样率
        return params;
    }
}
