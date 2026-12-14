package com.example.train_operate.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName(value ="tb_centralized_maintenance_guidelines")
public class Examine {
    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer step;
    //步骤名称
    private String stepName;
    //步骤描述
    private String content;
    //AR引导
    private String arGuidance;
    //判断
    private String judgement;
    //取证
    private String evidence;
    //图片
    private String photoUrl;

    @TableField(exist = false)
    private String[] photoUrlList;

}
