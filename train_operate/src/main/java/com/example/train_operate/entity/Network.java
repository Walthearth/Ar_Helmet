package com.example.train_operate.entity;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.context.annotation.Profile;

/**
 * 
 * @TableName tb_network
 */
@TableName(value ="tb_network")
@Data
public class Network implements Serializable {
    /**
     * 网络设备检修id
     */
    @TableId(type = IdType.AUTO)
    private Integer networkId;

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
     * 完成电源设备检修时间
     */
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 修改该任务时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    /**
     * 前一个任务id
     */
    private Integer previousTaskId;

    /**
     * 备注
     */
    private String remark;

    /**
     * 用户id
     */
    private Integer userId;

    /**
     * 照片url
     */
    private String photoUrl;

    /**
     * 是否删除
     */
    private Integer isDelete;

    /**
     * 任务类型
     */
    private Integer taskType;

    /**
     * 前一个任务类型
     */
    private Integer previousTaskType;

    /**
     * 正常个数
     */
    @TableField(exist = false)
    private Integer networkNormalNum;

    /**
     * 异常个数
     */
    @TableField(exist = false)
    private Integer networkExceptionNum;

    /**
     * 是否正常
     */
    @TableField(exist = false)
    private Integer networkIsNormal;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}