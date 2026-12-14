package com.example.train_operate.mapper;

import com.example.train_operate.dto.TaskIdNormalCountDTO;
import com.example.train_operate.entity.Host;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
* @author 21609
* @description 针对表【tb_host】的数据库操作Mapper
* @createDate 2025-08-13 17:06:39
* @Entity com.example.train_operate.entity.Host
*/
public interface HostMapper extends BaseMapper<Host> {

    /**
     * 获取单条试验检查正常的字段个数
     * @return
     */
    Integer selectNormalCount(@Param("hostId") Integer hostId);

    /**
     * 批量获取主机检查正常字段个数
     * @param hostIds
     * @return
     */
    List<TaskIdNormalCountDTO> selectNormalCountBatch(@Param("hostIds") List<Integer> hostIds);

    /**
     * 获取主机检查正常的字段个数
     * @return
     */
    Integer selectNormalTotalCount();

    /**
     * 获取主机检查异常的字段个数
     * @return
     */
    Integer selectAbnormalTotalCount();
}




