package com.example.eyeandroidproject.Utils;

import com.example.eyeandroidproject.R;

/** 按题干而非题号选择录音，避免流程重新排序或编辑后播报旧内容。 */
public final class PatrolPrompts {
    private PatrolPrompts() {}

    public static int forQuestion(String question) {
        switch (question.replaceAll("[\\s，。？、；：,.?!！;:]", "")) {
            case "外观清洁风扇机柜通风是否正常": return R.raw.patrol_prompt_ctcs_1;
            case "各铭牌是否完整清晰": return R.raw.patrol_prompt_ctcs_2;
            case "设备安装接线是否牢固": return R.raw.patrol_prompt_ctcs_3;
            case "机柜门挡板有无破损": return R.raw.patrol_prompt_ctcs_4;
            case "电源适配器及线缆电缆接地线通信线缆输入输出线缆的连接是否正常": return R.raw.patrol_prompt_ctcs_5;
            case "系统防雷单元是否正常": return R.raw.patrol_prompt_ctcs_6;
            case "电源端子排设备电源插头是否正常": return R.raw.patrol_prompt_ctcs_7;
            case "测量电源电压值是否正常": return R.raw.patrol_prompt_ctcs_8;
            case "查看电源工作有无过热现象": return R.raw.patrol_prompt_ctcs_9;
            case "是否检查电源模块的风扇并除尘": return R.raw.patrol_prompt_ctcs_10;
            case "检查列控中心主机单元输入输出接口通信接口单元维修机LEU等指示灯显示是否正常": return R.raw.patrol_prompt_ctcs_11;
            case "维修机检测": return R.raw.patrol_prompt_ctcs_12;
            case "列控中心主机维修机输入输出接口单元的光纤通信状态是否正常": return R.raw.patrol_prompt_ctcs_13;
            case "列控中心CTC自律机串口通信维修机与集中检测ZWP2000和维修机的网口通信状态是否正常": return R.raw.patrol_prompt_ctcs_14;
            case "列控中心与联锁与邻站列控通过安全数据网的通信状态是否正常": return R.raw.patrol_prompt_ctcs_15;
            case "列控中心与LEU有源应答器的通信状态是否正常": return R.raw.patrol_prompt_ctcs_16;
            case "安全数据网交换机设备状态是否正常": return R.raw.patrol_prompt_ctcs_17;
            case "两路电源指示灯是否正常": return R.raw.patrol_prompt_ctcs_18;
            case "光口指示灯是否正常": return R.raw.patrol_prompt_ctcs_19;
            case "电口指示灯是否正常": return R.raw.patrol_prompt_ctcs_20;
            case "配线是否正常": return R.raw.patrol_prompt_ctcs_21;
            case "列控中心主机AB机重启倒机双套冗余试验并记录主设备状态": return R.raw.patrol_prompt_ctcs_22;
            case "LEU报文测试核对计数器值与维护机核对应答器编号一致在分线盘有源应答器接线位置处进行应答机名称标记核对": return R.raw.patrol_prompt_ctcs_23;
            case "LEU冗余切换实验切断其中一个LEU电源检查LEU的输出自动倒换是否正常": return R.raw.patrol_prompt_ctcs_24;
            case "检查系统图像中设备的图示状态": return R.raw.patrol_prompt_ctcs_25;
            case "检查设备之间连接线状态": return R.raw.patrol_prompt_ctcs_26;
            case "检查报警实时窗信息是否正常": return R.raw.patrol_prompt_ctcs_27;
            case "车号与工单是否一致": return R.raw.patrol_prompt_bogie_1;
            case "转向架位置与工单是否一致": return R.raw.patrol_prompt_bogie_2;
            case "转向架型号与工单是否一致": return R.raw.patrol_prompt_bogie_3;
            case "侧架可见部位是否完好": return R.raw.patrol_prompt_bogie_4;
            case "摇枕可见部位是否完好": return R.raw.patrol_prompt_bogie_5;
            case "下心盘检查记录是否对应本架": return R.raw.patrol_prompt_bogie_6;
            case "轮对编号与装用记录是否一致": return R.raw.patrol_prompt_bogie_7;
            case "车轮踏面检查结果是否合格": return R.raw.patrol_prompt_bogie_8;
            case "轮缘测量结果是否合格": return R.raw.patrol_prompt_bogie_9;
            case "轴承外观是否完好": return R.raw.patrol_prompt_bogie_10;
            case "枕簧选配记录是否对应本架": return R.raw.patrol_prompt_bogie_11;
            case "枕簧数量是否符合配置要求": return R.raw.patrol_prompt_bogie_12;
            case "各枕簧是否正确入槽": return R.raw.patrol_prompt_bogie_13;
            case "承载鞍型号是否符合装用要求": return R.raw.patrol_prompt_bogie_14;
            case "承载鞍安装位置是否正确": return R.raw.patrol_prompt_bogie_15;
            case "承载鞍与导框间隙是否合格": return R.raw.patrol_prompt_bogie_16;
            case "制动梁外观是否完好": return R.raw.patrol_prompt_bogie_17;
            case "闸瓦磨耗测量结果是否合格": return R.raw.patrol_prompt_bogie_18;
            case "闸瓦是否安装到位": return R.raw.patrol_prompt_bogie_19;
            case "闸瓦插销是否安装到位": return R.raw.patrol_prompt_bogie_20;
            case "制动装置防脱件是否齐全": return R.raw.patrol_prompt_bogie_21;
            case "装用配件标识与记录是否一致": return R.raw.patrol_prompt_bogie_22;
            case "规定的紧固件是否齐全": return R.raw.patrol_prompt_bogie_23;
            case "规定的防松标记是否完整": return R.raw.patrol_prompt_bogie_24;
            case "规定的检测报告是否齐全": return R.raw.patrol_prompt_bogie_25;
            case "待复核问题是否全部核清": return R.raw.patrol_prompt_bogie_26;
            case "交验资料是否已备齐": return R.raw.patrol_prompt_bogie_27;
            default: return 0;
        }
    }
}
