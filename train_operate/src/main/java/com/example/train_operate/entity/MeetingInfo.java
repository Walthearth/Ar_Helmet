package com.example.train_operate.entity;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

/**
 * 
 * @TableName tb_meeting_info
 */
@TableName(value ="tb_meeting_info")
@Data
public class MeetingInfo implements Serializable {
    /**
     * 会议室id
     */
    @TableId(type = IdType.AUTO)
    private Integer meetingId;

    /**
     * 会议号
     */
    private Long meetingNo;

    /**
     * 会议创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 会议结束时间
     */
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime endTime;

    /**
     * 会议创建人id
     */
    private Integer createUserId;

    /**
     * 会议状态(0代表会议正在进行，1代表会议结束）
     */
    private Integer meetingStatus;

    /**
     * 是否删除
     */
    private Integer isDelete;

    /**
     * 加入房间所需token
     */
    @TableField(exist = false)
    private String yunXinToken;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}