package com.example.eyeandroidproject;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.view.WindowCompat;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

/**
 * 静态指导书界面
 * 用于展示多页的操作指导书，支持翻页功能
 */
public class StaticGuideActivity extends BaseVoiceActivity {

    // UI 组件
    private Button btnBack;
    private Button btnPrevPage;
    private Button btnNextPage;
    private TextView tvGuideTitle;
    private TextView tvPageIndicator;
    private ImageView ivGuideImage;
    private TextView tvImageLabel;
    private TextView tvImageDescription;
    private TextView tvContentTitle;
    private TextView tvContentDetail;
    private CardView cardNotice;
    private TextView tvNoticeContent;
    private CardView cardKeyPoints;
    private TextView tvKeyPointsContent;

    // 数据
    private List<GuidePage> guidePages;
    private int currentPageIndex = 0;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_static_guide);

        // 设置沉浸式状态栏
        setupStatusBar();

        // 初始化视图
        initViews();

        // 初始化数据
        initData();

        // 获取起始页码（如果有的话）
        int startPage = getIntent().getIntExtra("start_page", 0);
        if (startPage >= 0 && startPage < guidePages.size()) {
            currentPageIndex = startPage;
        }

        // 显示指定页面
        displayPage(currentPageIndex);
        // 设置按钮监听
        setupListeners();
    }

    /**
     * 设置沉浸式状态栏
     */
    private void setupStatusBar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            );
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                    .setAppearanceLightStatusBars(false);
        }
    }

    /**
     * 初始化视图组件
     */
    private void initViews() {
        btnBack = findViewById(R.id.btn_back);
        btnPrevPage = findViewById(R.id.btn_prev_page);
        btnNextPage = findViewById(R.id.btn_next_page);
        tvGuideTitle = findViewById(R.id.tv_guide_title);
        tvPageIndicator = findViewById(R.id.tv_page_indicator);
        ivGuideImage = findViewById(R.id.iv_guide_image);
        tvImageLabel = findViewById(R.id.tv_image_label);
        tvImageDescription = findViewById(R.id.tv_image_description);
//        tvContentTitle = findViewById(R.id.tv_content_title);
        tvContentDetail = findViewById(R.id.tv_content_detail);
        cardNotice = findViewById(R.id.card_notice);
        tvNoticeContent = findViewById(R.id.tv_notice_content);
        cardKeyPoints = findViewById(R.id.card_key_points);
        tvKeyPointsContent = findViewById(R.id.tv_key_points_content);
    }

    /**
     * 初始化指导书数据
     * 这里使用示例数据，实际使用时可以从Intent、数据库或网络获取
     */
    private void initData() {
        guidePages = new ArrayList<>();

        // 示例数据 - 第1页
        GuidePage page1 = new GuidePage();
        page1.setPageNumber(1);
        page1.setTitle("F486-4板");
        page1.setImageResId(R.drawable.f486_4);
        page1.setImageLabel("F486-4板");
        page1.setContentTitle("启动前准备工作");
        page1.setContentDetail(
                "D7：灭灯表示系统正常运行，亮灯表示系统停机                     D0：亮表示1系，灭表示2系\n" +
                "D1：亮表示主系，灭表示备系                                  D2：亮表示两系不同步，灭表示两系同步\n" +
                "D3：亮表示执行控制功能，灭表示控制功能停止                     D4：亮表示APL开始执行，灭表示APL停止执行\n" +
                "D5：预留                                                 D6：亮表示数据连接成功，灭表示数据连接失败\n" +
                "WT：闪表示看门狗状态                                       B0：亮表示VME总线正常，灭表示VME总线出错\n" +
                "FLH、FLL：闪表示总线时钟状态                                ICcard：放置CF卡的卡槽\n" +
                "SW1、SW2：运行方式设置开关，两开关必须设置成相同状态            MON：9针D型插座，调试用接口\n" +
                "MI、DC、MR、IM、VM、II、VI：表示硬件工作状态                 RES：系统复位开关\n" +
                "BER：灭表示外部RAM访问总线好，亮表示外部RAM访问总线出错"
        );
        page1.setNoticeContent("无");
        page1.setKeyPointsContent("• 各指示灯的亮灭情况");
        guidePages.add(page1);

        // 示例数据 - 第2页
        GuidePage page2 = new GuidePage();
        page2.setPageNumber(2);
        page2.setTitle("CANIF板");
        page2.setImageResId(R.drawable.canif);
        page2.setImageLabel("CANIF板");
        page2.setContentTitle("正确的启动流程");
        page2.setContentDetail(
                "WDT：闪亮表示本板CPU按F486板CPU定周期亮灭          ASR：亮表示F486与CANA总线连接完好，灭表示F486与CANA总线断开\n" +
                "BSR：亮表示F486与CANB总线连接完好，灭表示F486与CANB总线断开\n" +
                "CANA通信状态：\n" +
                "T：闪表示CANA发送正常，常亮或常灭表示CANA发送故障    R：闪表示CANA接收正常，常亮或常灭表示CANA接收故障\n" +
                "CANB通信状态：\n" +
                "T：闪表示CANB发送正常，常亮或常灭表示CANB发送故障    R：闪表示CANB接收正常，常亮或常灭表示CANB接收故障\n" +
                "D0：CAN周期处理，闪表示正确，亮或灭表示故障          D1：CAN初始化处理，灭表示正确，亮表示故障\n" +
                "D2：闪表示正确，亮或灭表示故障                     D3：闪表示正确，亮或灭表示故障\n" +
                "D4：CAN通信状态，闪表示正确，亮或灭表示故障          D5：CANIF正常工作，亮表示正确，灭表示故障\n" +
                "D6：CANCPRAM中断处理，闪表示正确，亮或灭表示故障     D7：CAN动作停止，灭表示正确，亮表示故障"
        );
        page2.setNoticeContent("无");
        page2.setKeyPointsContent("• CANA通信状态\n• CANB通信状态\n• 指示灯状态");
        guidePages.add(page2);

        // 示例数据 - 第3页
        GuidePage page3 = new GuidePage();
        page3.setPageNumber(3);
        page3.setTitle("CANIO板");
        page3.setImageResId(R.drawable.canio);
        page3.setImageLabel("CANIO板");
        page3.setContentTitle("设备参数配置");
        page3.setContentDetail(
                "CN1：CANA总线通信\n\n" +
                "CN2：CANA总线测试口\n\n" +
                "CN3：CANB总线通信\n\n" +
                "CN4：CANB总线测试口"
        );
        page3.setNoticeContent("CNI、CN2、CN3、CN4为9芯RDED-9S-LN（孔）插头，管脚2为CANL,管脚7为CANH，3为GND");
        page3.setKeyPointsContent("无");
        guidePages.add(page3);

        // 示例数据 - 第4页
        GuidePage page4 = new GuidePage();
        page4.setPageNumber(4);
        page4.setTitle("VHSC26板");
        page4.setImageResId(R.drawable.vhsc26);
        page4.setImageLabel("VHSC26板");
        page4.setContentTitle("常规操作指南");
        page4.setContentDetail(
                "FSV（绿灯）：正常时点灯                           PWL(绿灯)LAN电源开状态：正常时点灯\n" +
                "ST：\n" +
                "(绿灯)RX_RLED：接收中时点灯                       (绿灯)TX_TLED：发送中时点灯\n" +
                "(绿灯)RX_RMLED：单位数据接收中时点灯               (绿灯)TX_TMLED：单位数据发送中时点灯\n" +
                "(红灯)RX_RERR：接收存储器出错时点灯                (红灯)TX_BLED：备份发送时电灯\n" +
                "(红灯)TX_TMER：发送存储器出错时点灯                (红灯)RX_RSER：接收中断出错时点灯\n" +
                "(黄灯)：备用                                    (黄灯)LNKLD：没有光纤接收时点灯\n" +
                "SW2：基本地址设置开关                             SW1：LAN电源开关"
        );
        page4.setNoticeContent("SW2在同一系内按左”4”右“5”设置!");
        page4.setKeyPointsContent("• FSV灯光状态\n• PWL灯光状态");
        guidePages.add(page4);

        // 示例数据 - 第5页
        GuidePage page5 = new GuidePage();
        page5.setPageNumber(5);
        page5.setTitle("IPU6板");
        page5.setImageResId(R.drawable.ipu6);
        page5.setImageLabel("IPU6板");
        page5.setContentTitle("安全关机步骤");
        page5.setContentDetail(
                "PW：电源指示灯\n" +
                "SW：电源开关\n" +
                "打开：SW向上推\n" +
                "关闭：SW向下推"
        );
        page5.setNoticeContent("开关电源扳时，用手握住开关柄轻轻向外拉出，然后再上下扳动，不可直接用力扳动!");
        page5.setKeyPointsContent("• 电源指示灯\n• 电源开关");
        guidePages.add(page5);

        // 示例数据 - 第6页
        GuidePage page6 = new GuidePage();
        page6.setPageNumber(6);
        page6.setTitle("Z2ETH板");
        page6.setImageResId(R.drawable.z2eth);
        page6.setImageLabel("Z2ETH板");
        page6.setContentTitle("安全关机步骤");
        page6.setContentDetail(
                "DO：邮箱检测，邮箱R读入时,没有反转异常则ON.对应邮箱R标识的处理结束、邮箱L写入后OFF\n" +
                "D1：DPRAM读入处理中，邮箱R的读入要求标识为ON、并且读入要求计数器有更新时ON。对应读入要求的处理（在本地缓冲内的复写)结束、将状态写入邮箱L、读入完成计数器更新OFF\n" +
                "D2：DPRAM写入处理中，邮箱R的写入要求标识为ON、并且写入要求计数器有更新时ON。对应写入要求的处理结束，将状态写入邮箱L，写入完成计数器更新后OFF\n" +
                "D3：DPRAM状态写入处理，邮箱R的状态写入要求标识为ON、并且状态写入要求计数器有更新时ON对应状态写入要求的处理结束、将状态写入邮箱L。状态写入完成计数器更新后OFF\n" +
                "D4：数据块处理中，复写在本地缓冲的数据块的处理（块的检查、对子进程的分配等)中ON处理结束后OFF\n" +
                "D5：发送完成（ALT)，在子进程发完包的时机ALT                   D6：接收完成（ALT)，在子进程收完包的时机ALT\n" +
                "D7：主环ALT，主环巡回一周时ALT\n" +
                "WT：WDT，有任何一个读入、写入、状态写入要求时对WDT清零、保持点灯、在一定的时间内没有检测到上述要求时灭灯\n" +
                "SW1、SW2：SW1和SW2固定配置为0"
        );
        page6.setNoticeContent("测试端口，不对用户开放！");
        page6.setKeyPointsContent("• DPRAM读入写入时标识为ON");
        guidePages.add(page6);

        // 示例数据 - 第7页
        GuidePage page7 = new GuidePage();
        page7.setPageNumber(7);
        page7.setTitle("FSIO板");
        page7.setImageResId(R.drawable.fsio);
        page7.setImageLabel("FSIO板");
        page7.setContentTitle("安全关机步骤");
        page7.setContentDetail(
                "D0：LED输出，闪表示正确，亮或灭表示故障                             D1：初始化处理，闪表示正确，亮表示开始初始化，灭表示初始化进程完成\n" +
                "D2：DPRAM读故障，闪表示正确，亮表示开始读DPRAM，灭表示读DPRAM完成      D3：DPRAM写故障，闪表示正确，亮表示开始写DPRAM，灭表示写DPRAM完成\n" +
                "D4：MTC Tx/Rx处理，灭表示正确，亮表示DPRAM初始化未完成               D5：传输速率，亮或灭表示正确，亮(1. 2MBPS)、灭(307.2KBPS)\n" +
                "D6：中断MTC Tx/Rx，闪表示正确，亮表示开始中断处理，灭表示中断处理结束    D7：系统错误，灭表示正确，亮表示RAM检查错误\n" +
                "WT：闪灯表示运行正常，灭灯表示停止运行\n" +
                "1T：本系线路1发送                                                2T：本系线路2发送\n" +
                "1R(左)：本系线路1接收:1R(右):它系线路1接收                          2R(左)：本系线路2接收:2R(右):它系线路2接收\n" +
                "3T：本系线路3发送                       3R(左):本系线路3接收                    3R(右)：它系线路3接收"
        );
        page7.setNoticeContent("ET线路1发送、接收信息状态表示(闪表示有数据传送，灭表示无数据传送)，ET线路2发送、接收信息状态表示(闪表示有数据传送，灭表示无数据传送)，ET线路3发送、接收信息状态表示(闪表示有数据传送，灭表示无数据传送)");
        page7.setKeyPointsContent("• WT灯光状态");
        guidePages.add(page7);

        // 示例数据 - 第8页
        GuidePage page8 = new GuidePage();
        page8.setPageNumber(8);
        page8.setTitle("FIO7P板");
        page8.setImageResId(R.drawable.fio7p);
        page8.setImageLabel("FIO7P板");
        page8.setContentTitle("安全关机步骤");
        page8.setContentDetail(
                "CAN9：预留                       CAN7：预留                        CAN8：预留\n" +
                "CN1T：ET Line1(单向输出)                             CN1R：ET Line1(单向输入)\n" +
                "CN2T：ET Line2(单向输出)                             CN2R：ET Line2(单向输入)\n" +
                "CN3T：ET Line3(单向输出)                             CN3R：ET Line3(单向输入)\n" +
                "CN51T：输出(与控制台和监视器连接)                       CN51R：输入(与控制台和监视器连接)\n" +
                "CN61T：预留                                         CN61R：预留"
        );
        page8.setNoticeContent("无");
        page8.setKeyPointsContent("无");
        guidePages.add(page8);
    }

    /**
     * 设置按钮监听器
     */
    private void setupListeners() {
        // 设置焦点监听器
        setupFocusListeners();
        
        // 返回按钮
        btnBack.setOnClickListener(v -> {
            // 添加点击高亮效果
            highlightButton(btnBack);
            finish(); // 关闭当前界面，返回到之前的界面
        });

        // 上一页按钮
        btnPrevPage.setOnClickListener(v -> {
            // 添加点击高亮效果
            highlightButton(btnPrevPage);
            if (currentPageIndex > 0) {
                currentPageIndex--;
                displayPage(currentPageIndex);
            } else {
                Toast.makeText(this, "已经是第一页了", Toast.LENGTH_SHORT).show();
            }
        });

        // 下一页按钮
        btnNextPage.setOnClickListener(v -> {
            // 添加点击高亮效果
            highlightButton(btnNextPage);
            if (currentPageIndex < guidePages.size() - 1) {
                currentPageIndex++;
                displayPage(currentPageIndex);
            } else {
                Toast.makeText(this, "已经是最后一页了", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * 设置按钮焦点监听器
     * 当按钮获得焦点时显示鲜明的背景颜色
     */
    private void setupFocusListeners() {
        // 为返回按钮设置焦点监听
        btnBack.setOnFocusChangeListener((v, hasFocus) -> {
            Button button = (Button) v;
            if (hasFocus) {
                // 获得焦点：设置鲜明的渐变背景（蓝紫色渐变）
//                button.setBackgroundColor(Color.parseColor("#6C63FF"));
                button.setBackgroundResource(R.drawable.bg_guide_button);
                button.setTextColor(Color.WHITE);
                button.setElevation(12f);
                button.setScaleX(1.05f);
                button.setScaleY(1.05f);
            } else {
                // 失去焦点：恢复原始背景
                button.setBackgroundColor(Color.TRANSPARENT);
                button.setTextColor(Color.parseColor("#FF6D00"));
                button.setElevation(0f);
                button.setScaleX(1.0f);
                button.setScaleY(1.0f);
            }
        });

        // 为上一页按钮设置焦点监听
        btnPrevPage.setOnFocusChangeListener((v, hasFocus) -> {
            Button button = (Button) v;
            if (hasFocus) {
                // 获得焦点：设置鲜明的渐变背景（青色渐变）
                button.setBackgroundResource(R.drawable.bg_guide_button);
                button.setTextColor(Color.WHITE);
                button.setElevation(12f);
                button.setScaleX(1.05f);
                button.setScaleY(1.05f);
            } else {
                // 失去焦点：恢复原始背景
                button.setBackgroundColor(Color.TRANSPARENT);
                button.setTextColor(Color.parseColor("#FF6D00"));
                button.setElevation(0f);
                button.setScaleX(1.0f);
                button.setScaleY(1.0f);
            }
        });

        // 为下一页按钮设置焦点监听
        btnNextPage.setOnFocusChangeListener((v, hasFocus) -> {
            Button button = (Button) v;
            if (hasFocus) {
                // 获得焦点：设置鲜明的渐变背景（橙红色渐变）
                button.setBackgroundResource(R.drawable.bg_guide_button);
                button.setTextColor(Color.WHITE);
                button.setElevation(12f);
                button.setScaleX(1.05f);
                button.setScaleY(1.05f);
            } else {
                // 失去焦点：恢复原始背景
                button.setBackgroundColor(Color.TRANSPARENT);
                button.setTextColor(Color.parseColor("#FF6D00"));
                button.setElevation(0f);
                button.setScaleX(1.0f);
                button.setScaleY(1.0f);
            }
        });

        // 设置按钮可获得焦点
        btnBack.setFocusable(true);
        btnBack.setFocusableInTouchMode(true);
        btnPrevPage.setFocusable(true);
        btnPrevPage.setFocusableInTouchMode(true);
        btnNextPage.setFocusable(true);
        btnNextPage.setFocusableInTouchMode(true);
    }

    /**
     * 按钮点击高亮效果（带颜色变化）
     */
    private void highlightButton(Button button) {
        // 保存原始颜色
        final int originalTextColor = button.getCurrentTextColor();
        
        // 高亮效果：改变文字颜色为亮橙色
        button.setTextColor(0xFFFFAA00);
        
        // 同时改变透明度
        button.setAlpha(0.7f);
        
        // 200毫秒后恢复原状
        button.postDelayed(() -> {
            button.setTextColor(originalTextColor);
            button.setAlpha(1.0f);
        }, 200);
    }
    


    /**
     * 显示指定页面
     */
    private void displayPage(int pageIndex) {
        if (pageIndex < 0 || pageIndex >= guidePages.size()) {
            return;
        }

        GuidePage page = guidePages.get(pageIndex);

        // 更新页码指示
        tvPageIndicator.setText(String.format("第 %d 页 / 共 %d 页", 
                pageIndex + 1, guidePages.size()));

        // 更新标题
        if (page.getTitle() != null) {
            tvGuideTitle.setText(page.getTitle());
        }

        // 更新图片
        if (page.getImageResId() != 0) {
            Glide.with(this)
                    .load(page.getImageResId())
//                    .placeholder(R.drawable.ic_manual)
                    .into(ivGuideImage);
        } else if (page.getImageUrl() != null && !page.getImageUrl().isEmpty()) {
            Glide.with(this)
                    .load(page.getImageUrl())
//                    .placeholder(R.drawable.ic_manual)
                    .into(ivGuideImage);
        }

        // 更新图片标签
        if (page.getImageLabel() != null) {
            tvImageLabel.setText(page.getImageLabel());
        }

        // 更新图片说明
        if (page.getImageDescription() != null && !page.getImageDescription().isEmpty()) {
            tvImageDescription.setVisibility(View.VISIBLE);
            tvImageDescription.setText(page.getImageDescription());
        } else {
            tvImageDescription.setVisibility(View.GONE);
        }

        // 更新内容标题
//        if (page.getContentTitle() != null) {
//            tvContentTitle.setText(page.getContentTitle());
//        }

        // 更新内容详情
        if (page.getContentDetail() != null) {
            tvContentDetail.setText(page.getContentDetail());
            // 设置等宽字体以保持格式对齐
            tvContentDetail.setTypeface(android.graphics.Typeface.MONOSPACE);
        }

        // 更新注意事项
        if (page.getNoticeContent() != null && !page.getNoticeContent().isEmpty()) {
            cardNotice.setVisibility(View.VISIBLE);
            tvNoticeContent.setText(page.getNoticeContent());
        } else {
            cardNotice.setVisibility(View.GONE);
        }

        // 更新关键点
        if (page.getKeyPointsContent() != null && !page.getKeyPointsContent().isEmpty()) {
            cardKeyPoints.setVisibility(View.VISIBLE);
            tvKeyPointsContent.setText(page.getKeyPointsContent());
        } else {
            cardKeyPoints.setVisibility(View.GONE);
        }

        // 更新按钮状态
        updateButtonStates();
    }

    /**
     * 更新按钮状态（启用/禁用）
     */
    private void updateButtonStates() {
        // 第一页时禁用上一页按钮
        btnPrevPage.setEnabled(currentPageIndex > 0);
        btnPrevPage.setAlpha(currentPageIndex > 0 ? 1.0f : 0.5f);

        // 最后一页时禁用下一页按钮
        btnNextPage.setEnabled(currentPageIndex < guidePages.size() - 1);
        btnNextPage.setAlpha(currentPageIndex < guidePages.size() - 1 ? 1.0f : 0.5f);
    }

    /**
     * 指导书页面数据模型
     */
    public static class GuidePage {
        private int pageNumber;
        private String title;
        private int imageResId;
        private String imageUrl;
        private String imageLabel;
        private String imageDescription;
        private String contentTitle;
        private String contentDetail;
        private String noticeContent;
        private String keyPointsContent;

        // Getters and Setters
        public int getPageNumber() {
            return pageNumber;
        }

        public void setPageNumber(int pageNumber) {
            this.pageNumber = pageNumber;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public int getImageResId() {
            return imageResId;
        }

        public void setImageResId(int imageResId) {
            this.imageResId = imageResId;
        }

        public String getImageUrl() {
            return imageUrl;
        }

        public void setImageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
        }

        public String getImageLabel() {
            return imageLabel;
        }

        public void setImageLabel(String imageLabel) {
            this.imageLabel = imageLabel;
        }

        public String getImageDescription() {
            return imageDescription;
        }

        public void setImageDescription(String imageDescription) {
            this.imageDescription = imageDescription;
        }

        public String getContentTitle() {
            return contentTitle;
        }

        public void setContentTitle(String contentTitle) {
            this.contentTitle = contentTitle;
        }

        public String getContentDetail() {
            return contentDetail;
        }

        public void setContentDetail(String contentDetail) {
            this.contentDetail = contentDetail;
        }

        public String getNoticeContent() {
            return noticeContent;
        }

        public void setNoticeContent(String noticeContent) {
            this.noticeContent = noticeContent;
        }

        public String getKeyPointsContent() {
            return keyPointsContent;
        }

        public void setKeyPointsContent(String keyPointsContent) {
            this.keyPointsContent = keyPointsContent;
        }
    }

    @Override protected boolean handleExtraCommand(String cmd) {
        switch (cmd) {
            case "上一页": case "上一步": return press(btnPrevPage);
            case "下一页": case "下一步": return press(btnNextPage);
            default: return false;
        }
    }
}
