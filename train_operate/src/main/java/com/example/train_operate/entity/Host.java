package com.example.train_operate.entity;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

/**
 * 
 * @TableName tb_host
 */
@TableName(value ="tb_host")
@Data
public class Host implements Serializable {
    /**
     * 列控主机等检查id
     */
    @TableId(type = IdType.AUTO)
    private Integer hostId;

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
     * 完成机柜检查时间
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
    private Integer hostNormalNum;

    /**
     * 异常个数
     */
    @TableField(exist = false)
    private Integer hostExceptionNum;

    /**
     * 是否正常
     */
    @TableField(exist = false)
    private Integer hostIsNormal;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}