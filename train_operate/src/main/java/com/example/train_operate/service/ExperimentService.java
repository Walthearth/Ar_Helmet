package com.example.train_operate.service;

import com.example.train_operate.entity.Experiment;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.train_operate.util.Result;

/**
* @author 21609
* @description 针对表【tb_experiment】的数据库操作Service
* @createDate 2025-08-13 17:06:39
*/
public interface ExperimentService extends IService<Experiment> {

    Result addExperiment(Experiment experiment);

    Result getExperimentById(Integer experimentId);

    Result updateExperiment(Experiment experiment);
}
