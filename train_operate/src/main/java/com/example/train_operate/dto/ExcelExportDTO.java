package com.example.train_operate.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ExcelExportDTO {

    /**
     * 用户id
     */
    private Integer userId;
    /**
     * 记录主备状态
     */
    private Integer preparationStatus;

    /**
     * 核对计数器值和名称标记
     */
    private Integer counterLabel;

    /**
     * 检查LEU的输出自动倒换是否正常
     */
    private Integer automaticSwitching;

    /**
     * 系统图像中设备的图示状态
     */
    private Integer equipmentDiagram;

    /**
     * 设备之间连接线状态
     */
    private Integer deviceConnections;

    /**
     * 报警实时窗信息
     */
    private Integer alarmWindow;

    /**
     * 任务完成时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    /**
     * 安全数据网交换机设备状态灯
     */
    private Integer switchLight;

    /**
     * 两路电源指示灯
     */
    private Integer indicatorLight;

    /**
     * 光口
     */
    private Integer opticalPort;

    /**
     * 电口指示灯
     */
    private Integer electricalLight;

    /**
     * 配线
     */
    private Integer wiring;

    /**
     * 查看列控中心主机、输入输出接口、通信接口单元、维修机、LEU等指示灯显示是否正常
     */
    private Integer hostLight;

    /**
     * 维修机软件是否工作正常
     */
    private Integer maintenanceSoftware;

    /**
     * 列控中心主机维修机等的光纤通信状态
     */
    private Integer fiberCommunicationStatus;

    /**
     * 控中心CTC自律机串口通信，维修机与集中检测等的网口通信状态
     */
    private Integer networkCommunicationStatus;

    /**
     * 列控中心与联锁，与邻站列控通过安全数据网的通信状态
     */
    private Integer securityCommunicationStatus;

    /**
     * 列控中心与LEU有源应答器的通信状态
     */
    private Integer responderCommunicationStatus;

    /**
     * 电源端子排设备电源插头是否插接良好
     */
    private Integer electricPlug;

    /**
     * 测量电源电压值是否正常
     */
    private Integer voltageValue;

    /**
     * 查看工作是否正常有无过热现象
     */
    private Integer overheatingPhenomenon;

    /**
     * 检查电源风扇并除尘
     */
    private Integer electricFan;

    /**
     * 风扇机柜通风是否正常
     */
    private Integer fanCabinet;

    /**
     * 各铭牌是否完整清晰
     */
    private Integer nameplate;

    /**
     * 设备安装插接是否牢固
     */
    private Integer deviceConnection;

    /**
     * 机柜门挡板有无破损
     */
    private Integer cabinetDoorPanel;

    /**
     * 连接线缆焊线通信光纤输入输出线缆的紧固状态
     */
    private Integer cableFastening;

    /**
     * 检查地线防雷单元是否正常
     */
    private Integer groundingUnit;

}
