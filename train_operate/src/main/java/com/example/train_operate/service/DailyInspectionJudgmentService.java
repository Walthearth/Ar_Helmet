package com.example.train_operate.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.train_operate.entity.Inspection;
import com.example.train_operate.util.Result;

public interface DailyInspectionJudgmentService extends IService<Inspection> {
    Result addDailyInspectionJudgment(Inspection inspection);
    Result updateDailyInspectionJudgment(Inspection inspection);
    Result deleteDailyInspectionJudgment(Integer step);
    Result getDailyInspectionJudgmentByStep(Integer step);
    Result ListDailyInspectionJudgment();

    Result deleteJudgmentPhoto(Integer step, Integer photoIndex);
}

