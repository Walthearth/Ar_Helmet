package com.example.train_operate.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.util.Date;
import lombok.Data;

/**
 * 
 * @TableName tb_meeting_member
 */
@TableName(value ="tb_meeting_member")
@Data
public class MeetingMember implements Serializable {
    /**
     * 会议成员id
     */
    @TableId(type = IdType.AUTO)
    private Integer meetingMemberId;

    /**
     * 会议id
     */
    private String meetingNo;

    /**
     * 用户id
     */
    private Integer userId;

    /**
     * 用户昵称
     */
    private String nickName;

    /**
     * 用户加入会议时间
     */
    private Date joinTime;

    /**
     * 是否删除
     */
    private Integer isDelete;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}