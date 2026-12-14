package com.example.train_operate.service;

import com.example.train_operate.entity.Electric;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.train_operate.util.Result;

/**
* @author 21609
* @description 针对表【tb_electric】的数据库操作Service
* @createDate 2025-08-13 17:06:39
*/
public interface ElectricService extends IService<Electric> {

    Result addElectric(Electric electric);

    Result getElectricById(Integer electricId);

    Result updateElectric(Electric electric);
}
