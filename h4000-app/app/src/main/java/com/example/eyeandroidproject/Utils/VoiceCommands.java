package com.example.eyeandroidproject.Utils;

public final class VoiceCommands {
    private VoiceCommands() {}

    public enum Answer { NONE, NORMAL, ABNORMAL }

    // 只允许完整的前后翻页口令提前执行。答题、登录、提交均等待最终结果。
    public static boolean isFastNavigation(String text) {
        switch (text.replaceAll("[\\p{Punct}\\s，。！？、]", "")) {
            case "下一步": case "上一步": case "下一页": case "上一页": return true;
            default: return false;
        }
    }

    // 已由 BaseVoiceActivity 去除标点和空白，禁止用子串判断相反的结论。
    public static Answer answer(String command) {
        switch (command) {
            case "正常": case "没问题": case "没有问题":
            case "无异常": case "没有异常": case "一切正常":
                return Answer.NORMAL;
            case "异常": case "不正常": case "有异常": case "故障":
            case "有故障": case "有问题": case "问题":
                return Answer.ABNORMAL;
            default:
                return Answer.NONE;
        }
    }

    /** One-based spoken indices. Do not guess a target if the phrase is ambiguous. */
    public static int itemIndex(String phrase) {
        String n = phrase.replaceFirst("^(查看|打开|选择|呼叫|拨打)", "")
                .replaceFirst("^第", "").replaceFirst("(条记录|个用户|个流程|个模块|条|项|个|号|步|组|位)$", "");
        if (n.matches("[1-9][0-9]{0,3}")) return Integer.parseInt(n) - 1;
        n = n.replace('两', '二');
        if (!n.matches("[一二三四五六七八九]?十[一二三四五六七八九]?|[一二三四五六七八九]")) return -1;
        String digits = "零一二三四五六七八九";
        int pos = n.indexOf('十');
        if (pos < 0) return digits.indexOf(n) - 1;
        int tens = pos == 0 ? 1 : digits.indexOf(n.charAt(0));
        return tens * 10 + (pos == n.length() - 1 ? 0 : digits.indexOf(n.charAt(pos+1))) - 1;
    }

}
