package com.example.eyeandroidproject.Utils;

import android.content.Context;
import android.media.MediaPlayer;
import android.util.Log;
import com.example.eyeandroidproject.R;
import java.util.HashMap;

/**
 * 语音播放核心类
 */
public class AudioPlayHelper {
    private static final String TAG = "AudioPlayHelper";
    private Context context;
    private MediaPlayer mediaPlayer;
    
    // 音频文件映射表：key -> 资源ID
    private HashMap<String, Integer> audioMap;
    
    public AudioPlayHelper(Context context) {
        this.context = context;
        initAudioMap();
    }
    /**
     *
     * 初始化音频文件映射
     * 根据您的实际文件名进行修改
     */
    private void initAudioMap() {
        audioMap = new HashMap<>();
        // 假设您的音频文件放在res/raw目录下
        // 文件名示例：welcome.mp3, weather.mp3, service.mp3, success.mp3
        audioMap.put("fanCabinet", R.raw.fan_cabinet);
        audioMap.put("nameplate", R.raw.nameplate);
        audioMap.put("deviceConnection", R.raw.device_connection);
        audioMap.put("cabinetDoorPanel", R.raw.cabinet_door_panel);
        audioMap.put("cableFastening", R.raw.cable_fastening);
        audioMap.put("groundingUnit", R.raw.grounding_unit);


        audioMap.put("powerTerminal", R.raw.power_terminal);
        audioMap.put("voltageMeasurement", R.raw.voltage_measurement);
        audioMap.put("heatPhenomenon", R.raw.heat_phenomenon);
        audioMap.put("fanDustRemoval", R.raw.fan_dust_removal);


        audioMap.put("hostLight",R.raw.host_light);
        audioMap.put("maintenanceSoftware", R.raw.maintenance_software);
        audioMap.put("fiberCommunicationStatus", R.raw.fiber_communication_status);
        audioMap.put("networkCommunicationStatus", R.raw.network_communication_status);
        audioMap.put("securityCommunicationStatus", R.raw.security_communication_status);
        audioMap.put("responderCommunicationStatus", R.raw.responder_communication_status);


        audioMap.put("switchStatus", R.raw.switch_status);
        audioMap.put("powerIndicator", R.raw.power_indicator);
        audioMap.put("opticalPortIndicator", R.raw.optical_port_indicator);
        audioMap.put("electricalPortIndicator", R.raw.electrical_port_indicator);
        audioMap.put("wiringStatus", R.raw.wiring_status);

        audioMap.put("redundancyTest", R.raw.redundancy_test);
        audioMap.put("counterValue", R.raw.counter_value);
        audioMap.put("outputAutoSwitch", R.raw.output_auto_switch);
        audioMap.put("deviceStatus", R.raw.device_status);
        audioMap.put("connectionLineStatus", R.raw.connection_line_status);
        audioMap.put("alarmInfo", R.raw.alarm_info);
        // 可以继续添加更多映射
        // audioMap.put("key", R.raw.your_audio_file);
        //正常，异常的音频处理。
        audioMap.put("no_error",R.raw.no_error);
        audioMap.put("error_one",R.raw.error_one);
        audioMap.put("error_two",R.raw.error_two);
        audioMap.put("error_three",R.raw.error_three);
        audioMap.put("error_four",R.raw.error_four);
        audioMap.put("error_five",R.raw.error_five);
        audioMap.put("error_six",R.raw.error_six);

        //检测进入和离开区域
        audioMap.put("join",R.raw.join);
        audioMap.put("leave",R.raw.leave);

        //长时间未检测到机柜
        audioMap.put("no_cabinet",R.raw.no_cabinet);
    }
    
    /**
     * 播放音频
     * @param audioKey 音频key，对应initAudioMap中定义的key
     */
    public void playAudio(String audioKey) {

        
        if (!audioMap.containsKey(audioKey)) {
            Log.e(TAG, "Audio key not found: " + audioKey);
            return;
        }
        
        playResource(audioMap.get(audioKey));
    }

    public void playResource(int resId) {
        stop();
        
        try {
            mediaPlayer = MediaPlayer.create(context, resId);
            
            if (mediaPlayer == null) {
                Log.e(TAG, "Failed to create MediaPlayer for resId: " + resId);
                return;
            }
            
            // 设置播放完成监听
            mediaPlayer.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    if (mp == mediaPlayer) releaseMediaPlayer();
                    Log.d(TAG, "Playback completed");
                }
            });
            
            // 设置错误监听
            mediaPlayer.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer mp, int what, int extra) {
                    Log.e(TAG, "MediaPlayer error: " + what + ", extra: " + extra);
                    if (mp == mediaPlayer) releaseMediaPlayer();
                    return false;
                }
            });

            //播放录音
            mediaPlayer.start();
            Log.i(TAG, "播放巡检提示: " + context.getResources().getResourceEntryName(resId));
            
        } catch (Exception e) {
            Log.e(TAG, "Error playing audio: " + e.getMessage());
            releaseMediaPlayer();
        }
    }
    
    /**
     * 停止播放
     */
    public void stop() {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.stop();
        }
        releaseMediaPlayer();
    }
    
    /**
     * 释放MediaPlayer资源
     */
    private void releaseMediaPlayer() {
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
    
    /**
     * 添加新的音频映射
     * @param key 音频key
     * @param resId 资源ID
     */
    public void addAudioMapping(String key, int resId) {
        audioMap.put(key, resId);
    }
    
    /**
     * 获取当前是否正在播放
     */
    public boolean isPlaying() {
        return mediaPlayer != null && mediaPlayer.isPlaying();
    }
    
    /**
     * 清理资源
     */
    public void release() {
        stop();
        audioMap.clear();
    }
}