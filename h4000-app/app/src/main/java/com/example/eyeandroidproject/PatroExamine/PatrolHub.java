package com.example.eyeandroidproject.PatroExamine;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.*;
import android.view.*;
import android.widget.*;
import com.example.eyeandroidproject.BaseVoiceActivity;
import com.example.eyeandroidproject.R;
import com.google.gson.*;
import java.util.*;
import retrofit2.Call;
import static com.example.eyeandroidproject.PatroExamine.PatrolStore.*;

public class PatrolHub extends BaseVoiceActivity {
    private PatrolStore store;
    private String mode,cache;
    private LinearLayout panel;
    private ScrollView scroll;
    private TextView heading;
    private Call<JsonObject> request;
    private final android.os.Handler timer=new android.os.Handler(Looper.getMainLooper());
    private final Runnable poll=()->refresh(false);
    private boolean inFront,offline;
    private JsonObject showing;
    private int pos;
    private final List<View> actions=new ArrayList<>();
    private AlertDialog dialog;

    private boolean wide(){return getResources().getConfiguration().screenWidthDp>=1000;}
    private LinearLayout footer, header;
    private TextView status;
    private ImageView icon;
    private View highlighted;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout box(boolean horizontal){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        return l;
    }
    private TextView text(String s,int size){
        TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);
        t.setPadding(0,dp(6),0,dp(6));return t;
    }
    private void highlight(View v){
        if(highlighted!=null)highlighted.setSelected(false);
        highlighted=v;
        if(v!=null)v.setSelected(true);
    }
    private void action(View v,String name,Runnable run){
        v.setContentDescription(name);
        v.setOnClickListener(view->{
            highlight(view);
            view.setActivated(true);
            view.postDelayed(()->view.setActivated(false),getResources().getInteger(R.integer.action_button_feedback_ms));
            run.run();
        });
        v.setOnFocusChangeListener((view,has)->{if(has)highlight(view);});
        actions.add(v);
    }
    private void nav(String title,Runnable run){
        Button b=(Button)getLayoutInflater().inflate(R.layout.patrol_action,footer,false);
        action(b,title,run);
        b.setText(title);
        if(!wide())b.setTextSize(17);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
        lp.setMargins(dp(10),0,dp(10),0);
        footer.addView(b,lp);
    }
    private void buildPage(){
        getWindow().setStatusBarColor(0xff0f0f0f);
        getWindow().setNavigationBarColor(0xff0f0f0f);
        LinearLayout root=box(false);
        root.setBackgroundResource(R.drawable.tech_bg_dark);
        int pad=dp(wide()?52:18);
        root.setPadding(pad,dp(wide()?28:8),pad,dp(wide()?38:12));
        header=box(true);
        icon=new ImageView(this);
        icon.setColorFilter(0xffff7919);
        int edge=dp(wide()?42:28);
        header.addView(icon,new LinearLayout.LayoutParams(edge,edge));
        heading=text("",wide()?30:21);
        heading.setTextColor(0xffff8c33);
        heading.setTypeface(null,android.graphics.Typeface.BOLD);
        heading.setPadding(dp(16),0,dp(12),0);
        heading.setMaxLines(2);
        heading.setEllipsize(android.text.TextUtils.TruncateAt.END);
        header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        status=text("",wide()?21:16);
        status.setGravity(Gravity.END);
        status.setMaxWidth(getResources().getDisplayMetrics().widthPixels/3);
        header.addView(status);
        root.addView(header,new LinearLayout.LayoutParams(-1,-2));
        scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        panel=box(false);
        scroll.addView(panel,new ScrollView.LayoutParams(-1,-2));
        LinearLayout.LayoutParams content=new LinearLayout.LayoutParams(-1,0,1);
        content.setMargins(0,dp(14),0,dp(16));
        root.addView(scroll,content);
        footer=box(true);
        root.addView(footer,new LinearLayout.LayoutParams(wide()?dp(855):-1,-2));
        setContentView(root);
    }
    protected void onCreate(Bundle b){
        super.onCreate(b);
        store=new PatrolStore(this);
        mode=getIntent().getStringExtra("mode");if(mode==null)mode="tasks";
        buildPage();
        cache=store.catalog.getString("content",null);
        if("step".equals(mode)){
            String task=getIntent().getStringExtra("task");
            String book=store.prefs(store.taskName(task)).getString("book",null);
            if(book==null){finish();return;}
            showing=parse(book);pos=getIntent().getIntExtra("position",0);guide();
        }
    }
    private void clear(String title){
        heading.setText(title);
        icon.setImageResource(showing!=null||"manual".equals(mode)?R.drawable.ic_manual:R.drawable.ic_inspection);
        panel.removeAllViews();footer.removeAllViews();
        panel.setGravity(Gravity.CENTER);
        actions.clear();highlight(null);
        status.setText("");
        scroll.scrollTo(0,0);
    }
    private void syncLabel(String state){
        status.setTextColor(offline?0xffffb05c:0xffe6edf5);
        status.setText(state);
    }
    protected void onResume(){
        super.onResume();inFront=true;
        if("tasks".equals(mode))store.discardUnfinished();
        if(showing==null){menu("正在同步");refresh(true);}
    }
    protected void onPause(){
        inFront=false;timer.removeCallbacks(poll);if(request!=null)request.cancel();super.onPause();
    }
    private void refresh(boolean manual){
        timer.removeCallbacks(poll);
        if(request!=null)request.cancel();
        request=store.api.books(store.user.getToken());
        request.enqueue(new PatrolStore.Handler(){
            void success(JsonElement data){
                if(!inFront)return;
                String fresh=data.toString();boolean changed=!fresh.equals(cache);
                cache=fresh;offline=false;
                if(changed)store.catalog.edit().putString("content",cache).apply();
                if(showing==null){
                    if(changed)menu("已同步");
                    else syncLabel("已同步");
                    timer.postDelayed(poll,15000);
                }
            }
            void failed(String reason){
                if(!inFront||showing!=null)return;
                offline=true;
                String state=reason+(cache==null?"":"，使用已缓存版本");
                if(manual)menu(state);
                else syncLabel(state);
                timer.postDelayed(poll,60000);
            }
        });
    }
    private String title(){return "manual".equals(mode)?"作业指导书":"任务巡检";}
    private void menu(String state){
        clear(title());syncLabel(state);
        boolean manual="manual".equals(mode);
        if(cache!=null){
            JsonObject data=parse(cache);
            String def=str(data,"defaultId");
            LinearLayout row=box(true);
            int h=getResources().getConfiguration().screenHeightDp;
            int cardHeight=dp(Math.min(440,Math.max(200,Math.round(h*.48f))));
            for(int k=0;k<2;k++)for(JsonElement e:data.getAsJsonArray("books")){
                JsonObject book=e.getAsJsonObject();
                String id=str(book,"id"),name=str(book,"name");
                boolean first=def.equals(id);
                if(first!=(k==0))continue;
                View card=getLayoutInflater().inflate(R.layout.patrol_flow_card,row,false);
                ((ImageView)card.findViewById(R.id.flowIcon)).setImageResource(
                        "bogie".equals(id)?R.drawable.ic_flow_bogie:
                        "daily".equals(id)?R.drawable.ic_flow_daily:R.drawable.ic_flow_signal);
                ((TextView)card.findViewById(R.id.flowName)).setText(name);
                ((TextView)card.findViewById(R.id.flowStats)).setText(
                        book.getAsJsonArray("q").size()+" 项　·　V1."+(book.get("version").getAsInt()-1));
                card.findViewById(R.id.defaultBadge).setVisibility(first?View.VISIBLE:View.GONE);
                action(card,name,()->{
                    if(manual){showing=book;pos=0;guide();}
                    else confirm(book);
                });
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,cardHeight,1);
                lp.setMargins(dp(10),dp(10),dp(10),dp(10));
                row.addView(card,lp);
            }
            panel.addView(row,new LinearLayout.LayoutParams(-1,-2));
        }else panel.addView(text(offline?"暂无缓存，请检查连接后重新同步":"正在获取巡检流程…",24));
        nav("返回",this::finish);
        nav("重新同步",()->{syncLabel("正在同步");refresh(true);});
        if(manual)nav("原列控指导书",()->startActivity(new Intent(this,ManualListActivity.class)));
        else nav("原版列控巡检",()->startActivity(new Intent(this,CheckActivityBase.class)));
        if(cache!=null)highlight(actions.get(0));
    }
    static AlertDialog confirmAction(android.app.Activity host,String title,String note,String accept,Runnable run){
        AlertDialog d=new AlertDialog.Builder(host,android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(title).setMessage(note).setNegativeButton("取消",null)
                .setPositiveButton(accept,(dialog,which)->run.run()).show();
        d.getWindow().setBackgroundDrawableResource(R.drawable.patrol_dialog);
        TextView message=d.findViewById(android.R.id.message);
        if(message!=null){message.setTextColor(Color.WHITE);message.setTextSize(21);}
        int pad=Math.round(18*host.getResources().getDisplayMetrics().density);
        for(int id:new int[]{-1,-2}){
            Button btn=d.getButton(id);
            btn.setBackgroundTintList(null);
            btn.setBackgroundResource(R.drawable.call_action_button_background);
            btn.setTextColor(host.getColorStateList(R.color.call_action_button_text));
            btn.setTextSize(20);
            btn.setPadding(pad,0,pad,0);
            if(btn.getLayoutParams() instanceof ViewGroup.MarginLayoutParams){
                ViewGroup.MarginLayoutParams lp=(ViewGroup.MarginLayoutParams)btn.getLayoutParams();
                lp.setMargins(pad/3,pad/3,pad/3,pad/3);
                btn.setLayoutParams(lp);
            }
        }
        return d;
    }
    private void confirm(JsonObject b){
        if(dialog!=null&&dialog.isShowing())return;
        String notice=offline?"当前使用离线缓存。\n":"";
        if(!"ctcs".equals(str(b,"id")))notice+="本模板仅供演示复核。\n";
        dialog=confirmAction(this,label(b),notice+"退出或切换流程时将清除未提交的进度。",
                "开始巡检",()->open(store.create(b)));
    }
    private void open(String task){
        if(task==null){Toast.makeText(this,"任务未能保存",Toast.LENGTH_SHORT).show();return;}
        startActivity(new Intent(this,CheckActivityBase.class).putExtra("task",task));
    }
    private void guide(){
        int n=showing.getAsJsonArray("q").size();
        JsonObject item=step(showing,pos);
        clear(label(showing)+"　/　"+str(item,"g"));
        status.setTextColor(0xffffa34d);
        status.setText("第 "+(pos+1)+" / "+n+" 项");
        TextView question=text(str(item,"title")+"　·　"+str(item,"q"),wide()?30:21);
        question.setTypeface(null,android.graphics.Typeface.BOLD);
        question.setPadding(dp(14),dp(12),dp(14),dp(26));
        panel.addView(question,new LinearLayout.LayoutParams(-1,-2));
        String[] names={"检查内容","AR 引导","识别判据","取证要求"};
        for(int i=0;i<names.length;i++){
            LinearLayout field=box(true);
            field.setBackgroundResource(R.drawable.patrol_field);
            field.setPadding(dp(24),dp(wide()?18:6),dp(22),dp(wide()?18:6));
            TextView key=text(names[i],wide()?24:18);
            key.setTypeface(null,android.graphics.Typeface.BOLD);
            key.setTextColor(0xffff912e);
            field.addView(key,new LinearLayout.LayoutParams(dp(wide()?170:112),-2));
            TextView value=text(item.getAsJsonArray("guide").get(i).getAsString(),wide()?24:18);
            value.setLineSpacing(0,1.14f);
            field.addView(value,new LinearLayout.LayoutParams(0,-2,1));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
            lp.bottomMargin=dp(13);
            panel.addView(field,lp);
        }
        nav("返回",this::onBackPressed);
        nav("上一步",()->{if(pos>0){pos--;guide();}});
        actions.get(1).setEnabled(pos>0);
        nav("下一步",()->{if(pos+1<n){pos++;guide();}});
        actions.get(2).setEnabled(pos+1<n);
        scroll.post(()->scroll.scrollTo(0,0));
    }
    public void onBackPressed(){
        if(showing!=null&&"manual".equals(mode)){showing=null;menu("正在同步");refresh(true);}
        else super.onBackPressed();
    }
    protected boolean handleExtraCommand(String cmd){
        if(dialog!=null&&dialog.isShowing()){
            if(cmd.equals("确认")||cmd.equals("开始巡检"))dialog.getButton(-1).performClick();
            if(cmd.equals("取消"))dialog.dismiss();
            return true;
        }
        String key=cmd.equals("车辆巡检")?"货车转向架":cmd.equals("列控巡检")?"列控集中检修":cmd;
        if(key.isEmpty())return false;
        for(View b:actions)if(b.isEnabled() && b.getContentDescription().toString().contains(key)){b.performClick();return true;}
        return false;
    }
    private void moveFocus(int delta){
        if(actions.isEmpty())return;
        int i=actions.indexOf(highlighted);
        if(i<0)i=delta>0?-1:0;
        for(int step=0;step<actions.size();step++){
            i=Math.floorMod(i+delta,actions.size());
            View next=actions.get(i);
            if(next.isEnabled()){
                next.requestFocusFromTouch();
                highlight(next);
                break;
            }
        }
    }
    public boolean onGenericMotionEvent(MotionEvent e){
        if(e.getAction()==MotionEvent.ACTION_SCROLL){
            float d=e.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if(d==0)d=e.getAxisValue(MotionEvent.AXIS_SCROLL);
            if(d!=0){moveFocus(d>0?1:-1);return true;}
        }
        return super.onGenericMotionEvent(e);
    }
    public boolean dispatchKeyEvent(KeyEvent e){
        switch(e.getKeyCode()){
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_NAVIGATE_NEXT:
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_NAVIGATE_PREVIOUS:
                if(e.getAction()==KeyEvent.ACTION_DOWN)moveFocus(
                    e.getKeyCode()==KeyEvent.KEYCODE_DPAD_RIGHT||e.getKeyCode()==KeyEvent.KEYCODE_NAVIGATE_NEXT?1:-1);
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                if(highlighted!=null && highlighted.isEnabled()){
                    if(e.getAction()==KeyEvent.ACTION_DOWN && e.getRepeatCount()==0)highlighted.performClick();
                    return true;
                }
                break;
        }
        return super.dispatchKeyEvent(e);
    }
}
