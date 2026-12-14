package com.example.train_operate.controller;
import com.example.train_operate.entity.Experiment;
import com.example.train_operate.service.ExperimentService;
import com.example.train_operate.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;


@RestController
//@CrossOrigin
@Tag(name = "系统实验任务接口")
@RequestMapping("/experiment")
public class ExperimentController {

    @Resource
    private ExperimentService experimentService;

    /**
     * 添加系统实验任务
     * @param experiment
     * @return
     */
    @PostMapping("/addExperiment")
    @Operation(summary = "添加系统实验任务")
    public Result addExperiment(@RequestBody Experiment experiment){
        return experimentService.addExperiment(experiment);
    }

    /**
     * 根据id查询系统实验任务
     * @param experimentId
     * @return
     */
    @GetMapping("/getExperimentById/{experimentId}")
    @Operation(summary = "根据id查询系统实验数据")
    public Result getExperimentById(@PathVariable("experimentId") Integer experimentId){
        return experimentService.getExperimentById(experimentId);
    }

    /**
     * 修改系统实验任务
     * @param experiment
     * @return
     */
    @PutMapping("/updateExperiment")
    @Operation(summary = "修改系统实验数据")
    public Result updateExperiment(@RequestBody Experiment experiment){
        return experimentService.updateExperiment(experiment);
    }
}
