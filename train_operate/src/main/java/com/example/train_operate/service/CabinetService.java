package com.example.train_operate.service;

import com.example.train_operate.entity.Cabinet;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.train_operate.util.Result;

/**
* @author 21609
* @description 针对表【tb_cabinet】的数据库操作Service
* @createDate 2025-08-13 17:06:39
*/
public interface CabinetService extends IService<Cabinet> {

    Result addCabinet(Cabinet cabinet);

    Result getCabinetById(Integer cabinetId);

    Result updateCabinet(Cabinet cabinet);
}
