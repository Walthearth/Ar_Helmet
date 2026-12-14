package com.example.train_operate.controller;

import com.example.train_operate.entity.Examine;
import com.example.train_operate.service.CentralizedMaintenanceGuidelinesService;
import com.example.train_operate.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
//@CrossOrigin
@Tag(name = "集中检修指导书接口")
@RequestMapping("/CentralizedMaintenanceGuidelines")
public class CentralizedMaintenanceGuidelinesController {
    @Autowired
    private CentralizedMaintenanceGuidelinesService centralizedMaintenanceGuidelinesService;
    @GetMapping("/getCentralizedMaintenanceGuidelines")
    public Result getCentralizedMaintenanceGuidelines(@RequestParam("step") Integer step){
        return centralizedMaintenanceGuidelinesService.getCentralizedMaintenanceGuidelinesByStep(step);
    }
    @PostMapping("/addCentralizedMaintenanceGuidelines")
    public Result addCentralizedMaintenanceGuidelines(@RequestBody Examine examine){
        return centralizedMaintenanceGuidelinesService.addCentralizedMaintenanceGuidelines(examine);
    }
    @PutMapping("/updateCentralizedMaintenanceGuidelines")
    public Result updateCentralizedMaintenanceGuidelines(@RequestBody Examine examine){
        return centralizedMaintenanceGuidelinesService.updateCentralizedMaintenanceGuidelines(examine);
    }
    @DeleteMapping("/deleteCentralizedMaintenanceGuidelines")
    public Result deleteCentralizedMaintenanceGuidelines(@RequestParam("step") Integer step){
        return centralizedMaintenanceGuidelinesService.deleteCentralizedMaintenanceGuidelines( step);
    }
    @GetMapping("/listDailyInspectionJudgment")
    public Result listCentralizedMaintenanceGuidelines(){
        return centralizedMaintenanceGuidelinesService.listCentralizedMaintenanceGuidelines();
    }

    /**
     * 删除集中检修指导书图片
     * @param step
     * @param photoIndex
     * @return
     */
    @PutMapping("/deleteGuidelinesPhoto")
    @Operation(summary = "删除集中检修指导书图片")
    public Result deleteGuidelinesPhoto(@RequestParam("step") Integer step, @RequestParam("photoIndex") Integer photoIndex){
        return centralizedMaintenanceGuidelinesService.deleteGuidelinesPhoto(step, photoIndex);
    }
}
