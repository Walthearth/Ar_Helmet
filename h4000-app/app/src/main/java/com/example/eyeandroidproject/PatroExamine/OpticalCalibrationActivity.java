package com.example.eyeandroidproject.PatroExamine;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import androidx.activity.EdgeToEdge;
import com.example.eyeandroidproject.BaseVoiceActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Manual, wearer-specific alignment. Never persists camera frames or partial measurements. */
public final class OpticalCalibrationActivity extends BaseVoiceActivity {
    private static final String TAG="OpticalCalibration";
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final CalibrationDot finder=new CalibrationDot();
    private final CalibrationDot.Stable stable=new CalibrationDot.Stable();
    private final double[][] samples=new double[OpticalMap.TARGETS.length][];
    private final Runnable timeout=()->stop("标定超时，未更改已有数据");
    private OpticalProfiles profiles;
    private Board board;
    private ProcessCameraProvider provider;
    private ImageAnalysis analysis;
    private int cm,index;
    private volatile int session;
    private boolean running,found;
    private long acceptAfter;
    private String geometry,notice="";
    private OpticalMap candidate;
    private int[] pixels=new int[0];

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        profiles=new OpticalProfiles(this);
        cm=profiles.distance();
        board=new Board(this);
        setContentView(board);
    }

    private void start() {
        if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA},1);
            return;
        }
        running=true;
        notice="";
        geometry=null;
        index=0;
        candidate=null;
        stable.reset();
        found=false;
        board.invalidate();
        int id=++session;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ui.postDelayed(timeout,180000);
        // Allow the patrol screen's ASR session to finish releasing.
        ui.postDelayed(()->{
            if (session!=id) return;
            var future=ProcessCameraProvider.getInstance(this);
            future.addListener(()->{
                if(session!=id) return;
                try {
                    provider=future.get();
                    analysis=OpticalFrames.create(board.getDisplay().getRotation());
                    analysis.setAnalyzer(worker,image->analyze(image,id));
                    provider.bindToLifecycle(this,CameraSelector.DEFAULT_BACK_CAMERA,analysis);
                } catch(Exception ex) {
                    Log.e(TAG,"Camera unavailable",ex);
                    stop("相机不可用，请重试");
                }
            },ContextCompat.getMainExecutor(this));
        },1000);
    }

    private void analyze(ImageProxy image,int id) {
        long captured=SystemClock.elapsedRealtime();
        Bitmap frame=null;
        try {
            if (id!=session) return;
            String key=OpticalFrames.geometry(image);
            frame=OpticalFrames.upright(image);
            int w=frame.getWidth(), h=frame.getHeight();
            if(pixels.length<w*h) pixels=new int[w*h];
            frame.getPixels(pixels,0,w,0,0,w,h);
            double[] p=finder.find(pixels,w,h);
            ui.post(()->{
                if(id!=session || captured<acceptAfter) return;
                if(geometry==null) {
                    geometry=key;
                    Log.i(TAG,"Calibration stream "+key);
                } else if(!geometry.equals(key)) {
                    stop("相机方向变化，请重试");
                    return;
                }
                found=p!=null;
                stable.push(p,captured);
                board.invalidate();
            });
        } catch(RuntimeException error) {
            Log.e(TAG,"Frame unavailable",error);
            ui.post(()->{ if(id==session) stop("无法读取图像，请重试"); });
        } finally {
            if(frame!=null) frame.recycle();
            image.close();
        }
    }

    private void stop(String message) {
        session++;
        running=false;
        ui.removeCallbacks(timeout);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if(analysis!=null) {
            analysis.clearAnalyzer();
            provider.unbind(analysis);
            analysis=null;
        }
        notice=message;
        board.invalidate();
    }

    private void confirm() {
        long now=SystemClock.elapsedRealtime();
        if(now<acceptAfter) return;
        if(!running) {start();return;}
        double[] point=stable.read(now);
        if(point==null) return;
        if(candidate!=null) {
            if(candidate.error(point,OpticalMap.TARGETS[0])>.028) return;
            profiles.save(geometry,cm,candidate);
            profiles.distance(cm);
            stop("");
            android.widget.Toast.makeText(this,cm+" cm 标定已保存",android.widget.Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        if(index>0 && Math.hypot(samples[index-1][0]-point[0],samples[index-1][1]-point[1])<.018) {
            notice="请移动头部，将十字对准同一个圆点";
            board.invalidate();
            return;
        }
        notice="";
        samples[index++]=point;
        if(index==samples.length) {
            candidate=OpticalMap.fit(samples);
            if(candidate==null) {
                stop("九点偏差过大，请重新标定");
                return;
            }
        }
        acceptAfter=now+350;
        found=false;
        stable.reset();
        board.invalidate();
    }

    private void move(int direction) {
        if(!running) {
            int[] options=OpticalMap.DISTANCES;
            for(int i=0;i<options.length;i++) {
                if(options[i]==cm) {
                    cm=options[(i+options.length+direction)%options.length];
                    break;
                }
            }
        } else if(direction<0 && index>0) {
            index--;
            candidate=null;
            stable.reset();
            acceptAfter=SystemClock.elapsedRealtime()+250;
        }
        notice="";
        board.invalidate();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        boolean press=event.getAction()==KeyEvent.ACTION_DOWN && event.getRepeatCount()==0;
        switch(event.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_NAVIGATE_PREVIOUS:
                if(press) move(-1);
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_NAVIGATE_NEXT:
                if(press) move(1);
                return true;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if(press) confirm();
                return true;
            default: return super.dispatchKeyEvent(event);
        }
    }

    @Override public void onBackPressed() {
        if(running) stop("已取消，原标定保留");
        else super.onBackPressed();
    }

    @Override protected void onPause() {
        if(running) stop("标定已中断，按确认重新开始");
        super.onPause();
    }

    @Override protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        worker.shutdown();
        super.onDestroy();
    }

    private final class Board extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final int mint=0xff4df5ca, blue=0xffa4dfff, amber=0xffffcd71;
        Board(Context c) {
            super(c);
            setBackgroundColor(Color.BLACK);
            setOnClickListener(v->confirm());
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if(e.getAction()==MotionEvent.ACTION_UP) {
                float x=e.getX()/getWidth();
                if(e.getY()>getHeight()*.86f && x>.78f) onBackPressed();
                else if(!running && x<.38f) move(-1);
                else if(!running && x>.62f) move(1);
                else if(running && x<.22f && e.getY()>getHeight()*.86f) move(-1);
                else performClick();
            }
            return true;
        }

        private void line(Canvas c,String s,float y,int size,int color) {
            p.setColor(color);
            p.setStyle(Paint.Style.FILL);
            p.setTextSize(size);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText(s,960,y,p);
        }

        @Override protected void onDraw(Canvas canvas) {
            canvas.scale(getWidth()/1920f,getHeight()/1080f);
            if(!running) {
                line(canvas,"H4000    /    实景识别",155,34,blue);
                line(canvas,"九点视野标定",255,62,Color.WHITE);
                line(canvas,"将洋红色圆点固定在白底上，保持眼睛到圆点的距离",370,38,Color.WHITE);
                line(canvas,"转动旋钮选距离，按下开始",440,36,blue);
                line(canvas,"‹      "+cm+" cm      ›",570,72,mint);
                line(canvas,"转头让十字对准圆心，稳定后逐点按确认",685,38,Color.WHITE);
                line(canvas,notice.isEmpty()?"完成九点后再次对准中心，确认才会保存":notice,763,34,amber);
                line(canvas,"确认开始",929,44,mint);
                p.setColor(blue);
                p.setTextSize(31);
                canvas.drawText("返回退出",1660,1000,p);
                return;
            }
            long now=SystemClock.elapsedRealtime();
            double[] point=stable.read(now);
            boolean review=candidate!=null;
            boolean ready=point!=null && (!review || candidate.error(point,OpticalMap.TARGETS[0])<=.028);
            double[] target=OpticalMap.TARGETS[review?0:index];
            float x=1920*(float)target[0],y=1080*(float)target[1];
            p.setColor(ready?mint:amber);
            p.setStrokeWidth(4);
            p.setStyle(Paint.Style.STROKE);
            canvas.drawCircle(x,y,26,p);
            for(int sign:new int[]{-1,1}) {
                canvas.drawLine(x+sign*8,y,x+sign*45,y,p);
                canvas.drawLine(x,y+sign*8,x,y+sign*45,p);
            }
            if(review && point!=null) {
                p.setColor(blue);
                canvas.drawCircle((float)candidate.x(point[0],point[1])*1920,
                        (float)candidate.y(point[0],point[1])*1080,36,p);
            }
            line(canvas,(review?"中心复核":"标定   "+(index+1)+" / 9")+"      ·      "+cm+" cm",108,41,Color.WHITE);
            String message=geometry==null?"正在启动相机":!found?"寻找白底洋红圆点":point==null?"请保持稳定":
                    review?(ready?"蓝圈与圆点重合后，按确认保存":"将十字重新对准圆心，偏差过大请重试"):"对准圆心后按确认";
            line(canvas,notice.isEmpty()?message:notice,942,37,ready?mint:amber);
            line(canvas,"左旋撤销上一步                                      返回取消",1022,30,blue);
        }
    }

    @Override protected boolean useCameraVoiceService() { return true; }

    @Override protected boolean handleExtraCommand(String cmd) {
        switch (cmd) {
            case "开始标定": case "确认开始": if (!running) confirm(); return true;
            case "确认": case "确认标定": confirm(); return true;
            case "确认保存": if (running && candidate != null) confirm(); return true;
            case "上一步": case "上一个距离": move(-1); return true;
            case "下一步": case "下一个距离": if (!running) move(1); return true;
            case "取消": case "取消标定": onBackPressed(); return true;
            default: return false;
        }
    }
}
