package com.example.eyeandroidproject.Utils;

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.util.Log;

/** Bound only while a camera page is resumed. No camera frames or microphone data cross IPC. */
public final class CameraVoiceService extends Service {
    public static final int LISTEN = 1, COMMAND = 2, DICTATE = 3;
    private VoiceRecognitionHelper engine;
    private Messenger client;
    private final Messenger endpoint = new Messenger(new Handler(Looper.getMainLooper(), msg -> {
        if (msg.what == LISTEN && msg.replyTo != null) {
            client = msg.replyTo;
            if (engine == null) {
                engine = new VoiceRecognitionHelper(this);
                engine.startListening(new VoiceRecognitionHelper.VoiceCommandListener() {
                    @Override public void onCommand(String text) {
                        Messenger dest = client;
                        if (dest == null) return;
                        Message out = Message.obtain(null, COMMAND);
                        out.getData().putString("text", text);
                        try { dest.send(out); }
                        catch (RemoteException e) { Log.w("CameraVoice", "Page disconnected"); }
                    }
                    @Override public void onError(String error) { Log.w("CameraVoice", error); }
                });
            }
            engine.setDictating(msg.arg1 == 1);
        } else if (msg.what == DICTATE && engine != null) {
            engine.setDictating(msg.arg1 == 1);
        }
        return true;
    }));

    @Override public IBinder onBind(Intent intent) { return endpoint.getBinder(); }
    @Override public boolean onUnbind(Intent intent) {
        client = null;
        if (engine != null) engine.release();
        engine = null;
        return false;
    }
}
