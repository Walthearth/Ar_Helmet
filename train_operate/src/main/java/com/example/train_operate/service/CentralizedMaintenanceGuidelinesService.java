package com.example.train_operate.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.train_operate.entity.Examine;
import com.example.train_operate.util.Result;

public interface CentralizedMaintenanceGuidelinesService extends IService<Examine> {
    Result addCentralizedMaintenanceGuidelines(Examine examine);
    Result updateCentralizedMaintenanceGuidelines(Examine examine);
    Result deleteCentralizedMaintenanceGuidelines(Integer step);
    Result getCentralizedMaintenanceGuidelinesByStep(Integer step);
    Result listCentralizedMaintenanceGuidelines();

    Result deleteGuidelinesPhoto(Integer step, Integer photoIndex);
}
