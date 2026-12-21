package com.example.eyeandroidproject.Utils;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.example.eyeandroidproject.Utils.VoiceCommands.*;

public class VoiceCommandsTest {
    @Test public void inspectionAnswersMustBeUnambiguous() {
        for (String word : new String[]{"正常", "没问题", "没有异常", "无异常"})
            assertEquals(word, Answer.NORMAL, answer(word));
        for (String word : new String[]{"异常", "不正常", "有问题", "故障"})
            assertEquals(word, Answer.ABNORMAL, answer(word));
        for (String word : new String[]{"", "正常吗", "正常还是异常", "不要选正常", "下一步"})
            assertEquals(word, Answer.NONE, answer(word));
    }

    @Test public void onlyNavigationMayRunBeforeFinalRecognition() {
        for (String word : new String[]{"下一步", "上 一 步。", "下一页", "上一页"})
            assertTrue(word, isFastNavigation(word));
        for (String word : new String[]{"不正常", "正常", "异常", "登录", "退出登录", "提交", "确认", "不要下一步"})
            assertFalse(word, isFastNavigation(word));
    }

    @Test public void spokenIndicesFollowScreenOrder() {
        assertEquals(0, itemIndex("呼叫第一位"));
        assertEquals(1, itemIndex("呼叫第2个用户"));
        assertEquals(2, itemIndex("第三个流程"));
        assertEquals(9, itemIndex("第十条记录"));
        assertEquals(11, itemIndex("打开第十二项"));
        assertEquals(26, itemIndex("第二十七步"));
        for (String cmd : new String[]{"呼叫", "呼叫第零位", "第0项", "呼叫第二位和第三位", "9999999999", "上一页"})
            assertEquals(cmd, -1, itemIndex(cmd));
    }
}
