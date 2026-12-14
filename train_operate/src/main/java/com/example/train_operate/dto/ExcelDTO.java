package com.example.train_operate.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.*;
import com.alibaba.excel.enums.poi.HorizontalAlignmentEnum;
import com.alibaba.excel.enums.poi.VerticalAlignmentEnum;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@HeadStyle(horizontalAlignment = HorizontalAlignmentEnum.CENTER, verticalAlignment = VerticalAlignmentEnum.CENTER)
@HeadFontStyle(fontName = "微软雅黑", fontHeightInPoints = 11)
@HeadRowHeight(value = 25)
@ContentFontStyle(fontName = "微软雅黑", fontHeightInPoints = 11)
@ContentRowHeight(value = 30)
@ContentStyle(horizontalAlignment = HorizontalAlignmentEnum.CENTER, verticalAlignment = VerticalAlignmentEnum.CENTER)
public class ExcelDTO {

    /**
     * 编号
     */
    @ExcelProperty(value = "编号", index = 0)
    private Long id;

    /**
     * 用户名
     */
    @ExcelProperty(value = "用户名", index = 1)
    private String userName;

    /**
     * 风扇机柜通风是否正常
     */
    @ExcelProperty(value = "风扇机柜通风是否正常", index = 2)
    private String fanCabinet;

    /**
     * 各铭牌是否完整清晰
     */
    @ExcelProperty(value = "各铭牌是否完整清晰", index = 3)
    private String nameplate;

    /**
     * 设备安装插接是否牢固
     */
    @ExcelProperty(value = "设备安装插件是否牢固", index = 4)
    private String deviceConnection;

    /**
     * 机柜门挡板有无破损
     */
    @ExcelProperty(value = "机柜门挡板有无破损", index = 5)
    private String cabinetDoorPanel;

    /**
     * 连接线缆焊线通信光纤输入输出线缆的紧固状态
     */
    @ExcelProperty(value = "输入输出线缆的紧固状态", index = 6)
    private String cableFastening;

    /**
     * 检查地线防雷单元是否正常
     */
    @ExcelProperty(value = "地线防雷单元是否正常", index = 7)
    private String groundingUnit;

    /**
     * 电源端子排设备电源插头是否插接良好
     */
    @ExcelProperty(value = "电源插头是否插接良好", index = 8)
    private String electricPlug;

    /**
     * 测量电源电压值是否正常
     */
    @ExcelProperty(value = "电源电压值是否正常", index = 9)
    private String voltageValue;

    /**
     * 查看工作是否正常有无过热现象
     */
    @ExcelProperty(value = "工作是否正常有无过热现象", index = 10)
    private String overheatingPhenomenon;

    /**
     * 检查电源风扇并除尘
     */
    @ExcelProperty(value = "电源风扇并除尘", index = 11)
    private String electricFan;

    /**
     * 维修机软件是否工作正常
     */
    @ExcelProperty(value = "维修机软件是否工作正常", index = 12)
    private String maintenanceSoftware;

    /**
     * 列控中心主机维修机等的光纤通信状态
     */
    @ExcelProperty(value = "光纤通信状态", index = 13)
    private String fiberCommunicationStatus;

    /**
     * 控中心CTC自律机串口通信，维修机与集中检测等的网口通信状态
     */
    @ExcelProperty(value = "网口通信状态", index = 14)
    private String networkCommunicationStatus;

    /**
     * 列控中心与联锁，与邻站列控通过安全数据网的通信状态
     */
    @ExcelProperty(value = "安全数据网的通信状态", index = 15)
    private String securityCommunicationStatus;

    /**
     * 列控中心与LEU有源应答器的通信状态
     */
    @ExcelProperty(value = "列控中心与LEU有源应答器的通信状态", index = 16)
    private String responderCommunicationStatus;

    /**
     * 安全数据网交换机设备状态灯
     */
    @ExcelProperty(value = "交换机设备状态灯", index = 17)
    private String switchLight;

    /**
     * 两路电源指示灯
     */
    @ExcelProperty(value = "两路电源指示灯", index = 18)
    private String indicatorLight;

    /**
     * 光口
     */
    @ExcelProperty(value = "光口", index = 19)
    private String opticalPort;

    /**
     * 电口指示灯
     */
    @ExcelProperty(value = "电口指示灯", index = 20)
    private String electricalLight;

    /**
     * 配线
     */
    @ExcelProperty(value = "配线", index = 21)
    private String wiring;

    /**
     * 查看列控中心主机、输入输出接口、通信接口单元、维修机、LEU等指示灯显示是否正常
     */
    @ExcelProperty(value = "查看列控中心主机、LEU等指示灯显示是否正常", index = 22)
    private String hostLight;

    /**
     * 记录主备状态
     */
    @ExcelProperty(value = "记录主备状态", index = 23)
    private String preparationStatus;

    /**
     * 核对计数器值和名称标记
     */
    @ExcelProperty(value = "核对计数器值和名称标记", index = 24)
    private String counterLabel;

    /**
     * 检查LEU的输出自动倒换是否正常
     */
    @ExcelProperty(value = "LEU的输出自动倒换是否正常", index = 25)
    private String automaticSwitching;

    /**
     * 系统图像中设备的图示状态
     */
    @ExcelProperty(value = "系统图像中设备的图示状态", index = 26)
    private String equipmentDiagram;

    /**
     * 设备之间连接线状态
     */
    @ExcelProperty(value = "设备之间连接线状态", index = 27)
    private String deviceConnections;

    /**
     * 报警实时窗信息
     */
    @ExcelProperty(value = "报警实时窗信息", index = 28)
    private String alarmWindow;

    /**
     * 任务完成时间
     */
    @ExcelProperty(value = "任务完成时间", index = 29)
    private String taskFinishTime;
}
