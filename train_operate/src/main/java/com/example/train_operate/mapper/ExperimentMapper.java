package com.example.train_operate.mapper;

import com.example.train_operate.dto.ExcelExportDTO;
import com.example.train_operate.dto.ExcelParamDTO;
import com.example.train_operate.dto.TaskIdNormalCountDTO;
import com.example.train_operate.entity.Experiment;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
* @author 21609
* @description 针对表【tb_experiment】的数据库操作Mapper
* @createDate 2025-08-13 17:06:39
* @Entity com.example.train_operate.entity.Experiment
*/
public interface ExperimentMapper extends BaseMapper<Experiment> {

    /**
     * 获取单条试验检查正常的字段个数
     * @return
     */
    Integer selectNormalCount(@Param("experimentId") Integer experimentId);

    /**
     * 批量获取试验检查正常字段个数
     * @param experimentIds
     * @return
     */
    List<TaskIdNormalCountDTO> selectNormalCountBatch(@Param("experimentIds") List<Integer> experimentIds);

    /**
     * 获取试验检查正常的字段个数
     * @return
     */
    Integer selectNormalTotalCount();

    /**
     * 获取试验检查异常的字段个数
     * @return
     */
    Integer selectAbnormalTotalCount();

    /**
     * excel导出
     * @param excelParamDTO
     * @return
     */
    List<ExcelExportDTO> exportTaskExcel(ExcelParamDTO excelParamDTO);
}




