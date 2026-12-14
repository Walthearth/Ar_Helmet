package com.example.train_operate.mapper;

import com.example.train_operate.dto.TaskIdNormalCountDTO;
import com.example.train_operate.entity.Electric;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
* @author 21609
* @description 针对表【tb_electric】的数据库操作Mapper
* @createDate 2025-08-13 17:06:39
* @Entity com.example.train_operate.entity.Electric
*/
public interface ElectricMapper extends BaseMapper<Electric> {

    /**
     * 查询单条试验检查正常的字段个数
     * @return
     */
    Integer selectNormalCount(@Param("electricId") Integer electricId);

    /**
     * 批量获取电源检查正常字段个数
     * @param electricIds
     * @return
     */
    List<TaskIdNormalCountDTO> selectNormalCountBatch(@Param("electricIds") List<Integer> electricIds);

    /**
     * 查询电源设备检查正常的字段个数
     * @return
     */
    Integer selectNormalTotalCount();

    /**
     * 查询电源设备检查异常的字段个数
     * @return
     */
    Integer selectAbnormalTotalCount();
}




