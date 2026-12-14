//package com.example.train_operate.dto;
//
//import com.baomidou.mybatisplus.annotation.FieldFill;
//import com.baomidou.mybatisplus.annotation.IdType;
//import com.baomidou.mybatisplus.annotation.TableField;
//import com.baomidou.mybatisplus.annotation.TableId;
//import com.fasterxml.jackson.annotation.JsonFormat;
//import lombok.Data;
//
//import java.time.LocalDateTime;
//
//@Data
//public class UserListDTO {
//
//    /**
//     * 主键id
//     */
//    @TableId(type = IdType.AUTO)
//    private Integer id;
//
//    /**
//     * 用户名
//     */
//    private String userName;
//
//    /**
//     * 身份
//     */
//    private Integer identity;
//
//    /**
//     * 显示名称
//     */
//    private String displayName;
//
//
//    /**
//     * 创建时间
//     */
//    @TableField(fill = FieldFill.INSERT)
//    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
//    private LocalDateTime createTime;
//
//}
