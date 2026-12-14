package com.example.train_operate.entity;


import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;


/**
 *
 * @TableName tb_instruction
 */
@TableName(value ="tb_instruction")
@Data
public class Instruction {

    /**
     * 故障描述，或ID
     */
    private String faultDescription;
    @TableId(type = IdType.AUTO)
    private Integer faultId;



    /**
     * 原因分析
     */
    private String causeAnalysis;

    /**
     * 处理措施详细步骤
     */
    private String step;


}
