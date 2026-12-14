package com.example.eyeandroidproject;

import android.content.Context;
import android.content.Intent;

/**
 * 静态指导书启动辅助类
 * 提供快捷方法在应用的任何地方启动静态指导书界面
 */
public class StaticGuideHelper {

    /**
     * 启动静态指导书界面（使用默认示例数据）
     *
     * @param context 上下文
     */
    public static void launchStaticGuide(Context context) {
        Intent intent = new Intent(context, StaticGuideActivity.class);
        context.startActivity(intent);
    }

    /**
     * 启动静态指导书界面并指定指导书类型
     *
     * @param context   上下文
     * @param guideType 指导书类型（用于加载不同的数据）
     */
    public static void launchStaticGuide(Context context, String guideType) {
        Intent intent = new Intent(context, StaticGuideActivity.class);
        intent.putExtra("guide_type", guideType);
        context.startActivity(intent);
    }

    /**
     * 启动静态指导书界面并指定起始页码
     *
     * @param context   上下文
     * @param startPage 起始页码（从0开始）
     */
    public static void launchStaticGuide(Context context, int startPage) {
        Intent intent = new Intent(context, StaticGuideActivity.class);
        intent.putExtra("start_page", startPage);
        context.startActivity(intent);
    }

    // 预定义的指导书类型常量
    public static final String GUIDE_TYPE_EQUIPMENT_START = "equipment_start";     // 设备启动指导
    public static final String GUIDE_TYPE_EQUIPMENT_STOP = "equipment_stop";       // 设备关闭指导
    public static final String GUIDE_TYPE_MAINTENANCE = "maintenance";             // 设备维护指导
    public static final String GUIDE_TYPE_TROUBLESHOOTING = "troubleshooting";     // 故障排查指导
    public static final String GUIDE_TYPE_SAFETY = "safety";                       // 安全操作指导
}
