package com.example.eyeandroidproject.PatroExamine;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import java.util.Collections;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** H4000 optical overlay. The camera feeds inference only, never a display surface. */
final class PatrolRecognitionPreview implements SensorEventListener {
    private static final String TAG="PatrolRecognition";
    private static final int EXPIRY_MS=800;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final OpticalProfiles profiles;
    private final Overlay overlay;
    private final SensorManager sensors;
    private ImageAnalysis analysis;
    private volatile int generation;
    private volatile long blockedUntil;
    private int cm;
    private OpticalMap map;
    private String geometry,mode;
    private final Runnable expire;
    // Inference thread only
    private PatrolObjectDetector detector;
    private long nextFrame;

    PatrolRecognitionPreview(ViewGroup root,OpticalProfiles profiles) {
        this.profiles=profiles;
        sensors=(SensorManager)root.getContext().getSystemService(Context.SENSOR_SERVICE);
        overlay=new Overlay(root.getContext());
        expire=()->overlay.clear("等待新帧");
        overlay.setVisibility(View.GONE);
        overlay.setElevation(root.getResources().getDisplayMetrics().density);
        root.addView(overlay,new ViewGroup.LayoutParams(-1,-1));
    }

    ImageAnalysis start() {
        int id=++generation;
        geometry=null;
        blockedUntil=0;
        cm=profiles.distance();
        overlay.setVisibility(View.VISIBLE);
        overlay.clear("正在启动实景识别");
        analysis=OpticalFrames.create(overlay.getDisplay().getRotation());
        if(sensors!=null) {
            Sensor gyro=sensors.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
            if(gyro!=null) sensors.registerListener(this,gyro,SensorManager.SENSOR_DELAY_GAME,ui);
        }
        analysis.setAnalyzer(worker,image->analyze(image,id));
        return analysis;
    }

    void changeDistance() {
        cm=profiles.distance();
        if(analysis!=null) {
            geometry=null;
            overlay.clear("正在更新距离");
        }
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if(analysis==null) return;
        float[] v=event.values;
        // Hide stale geometry during a turn; no claim of world tracking.
        if(v[0]*v[0]+v[1]*v[1]+v[2]*v[2]>.04f) {
            blockedUntil=SystemClock.elapsedRealtime()+180;
            ui.removeCallbacks(expire);
            overlay.clear("转动中 · 暂停标框");
        }
    }
    @Override public void onAccuracyChanged(Sensor sensor,int accuracy) {}

    void stop() {
        ++generation;
        if(sensors!=null) sensors.unregisterListener(this);
        ui.removeCallbacks(expire);
        overlay.clear("");
        overlay.setVisibility(View.GONE);
        if(analysis!=null) {
            analysis.clearAnalyzer();
            analysis=null;
            worker.execute(()->{
                if(detector!=null) { detector.close(); detector=null; }
                nextFrame=0;
            });
        }
    }

    void close() {
        stop();
        worker.shutdown();
    }

    private void analyze(ImageProxy image,int id) {
        long time=SystemClock.elapsedRealtime();
        Bitmap frame=null;
        try {
            if(id!=generation || time<blockedUntil || time<nextFrame) return;
            nextFrame=time+180;
            String key=OpticalFrames.geometry(image);
            frame=OpticalFrames.upright(image);
            // Back camera 4.71 mm, active area 6.4 x 4.8 mm; fallback only for extrapolation.
            double fy=4.71/Math.min(4.8,6.4*frame.getHeight()/frame.getWidth());
            if(detector==null) detector=new PatrolObjectDetector(overlay.getContext().getAssets());
            List<PatrolObjectDetector.Detection> results=detector.detect(frame);
            ui.post(()->{
                if(generation!=id || time<blockedUntil) return;
                if(!key.equals(geometry)) {
                    geometry=key;
                    TreeMap<Integer,OpticalMap> calibrated=profiles.load(key);
                    map=OpticalMap.at(calibrated,cm,fy);
                    mode=map==null?"未标定":calibrated.containsKey(cm)?"已标定":
                            calibrated.floorKey(cm)!=null && calibrated.ceilingKey(cm)!=null?"插值":"估算";
                    Log.i(TAG,"Analysis only "+key+" "+mode+" "+cm+"cm, objects="+results.size()
                            +" elapsed="+(SystemClock.elapsedRealtime()-time)+"ms");
                }
                long ttl=EXPIRY_MS-(SystemClock.elapsedRealtime()-time);
                ui.removeCallbacks(expire);
                if(ttl<=0) {
                    overlay.clear("帧延迟过高 · 暂停标框");
                    return;
                }
                overlay.map=map;
                overlay.boxes=map==null? Collections.emptyList():results;
                overlay.message(cm+" cm  ·  "+mode+"  ·  检出 "+results.size()+" 项"
                        +(map==null?"   请先进行视野标定":""));
                overlay.invalidate();
                ui.postDelayed(expire,ttl);
            });
        } catch(Exception | LinkageError ex) {
            Log.e(TAG,"Analysis failed",ex);
            ui.post(()->{
                if(id!=generation) return;
                stop();
                overlay.setVisibility(View.VISIBLE);
                overlay.clear("实景识别不可用，请关闭后重试");
            });
        } finally {
            if(frame!=null) frame.recycle();
            image.close();
        }
    }

    private static final class Overlay extends View {
        final Paint stroke=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint text=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path=new Path();
        List<PatrolObjectDetector.Detection> boxes=Collections.emptyList();
        OpticalMap map;
        String status="";

        Overlay(Context context) {
            super(context);
            setBackgroundColor(Color.BLACK);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(4);
            stroke.setColor(0xff42ffc2);
            text.setColor(Color.WHITE);
            text.setTextSize(30);
            text.setFakeBoldText(true);
        }

        void message(String msg) {
            if(!status.equals(msg)) {
                status=msg;
                setContentDescription(msg);
                invalidate();
            }
        }

        void clear(String msg) {
            if(!boxes.isEmpty()) invalidate();
            boxes=Collections.emptyList();
            message(msg);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.scale(getWidth()/1920f,getHeight()/1080f);
            for(PatrolObjectDetector.Detection box:boxes) {
                float x=(float)map.x(box.left,box.top)*1920;
                float y=(float)map.y(box.left,box.top)*1080;
                path.reset();
                path.moveTo(x,y);
                path.lineTo((float)map.x(box.right,box.top)*1920,(float)map.y(box.right,box.top)*1080);
                path.lineTo((float)map.x(box.right,box.bottom)*1920,(float)map.y(box.right,box.bottom)*1080);
                path.lineTo((float)map.x(box.left,box.bottom)*1920,(float)map.y(box.left,box.bottom)*1080);
                path.close();
                canvas.drawPath(path,stroke);
                if(x>=0 && x<1920 && y>=0 && y<1080)
                    canvas.drawText(box.label+" "+Math.round(box.score*100)+"%",x,Math.max(40,y-10),text);
            }
            canvas.drawText(status,42,87,text);
        }
    }
}
