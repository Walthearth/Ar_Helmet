package com.example.train_operate.controller;

import com.example.train_operate.entity.Electric;
import com.example.train_operate.service.ElectricService;
import com.example.train_operate.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;



@RestController
//@CrossOrigin
@Tag(name = "电源设备检修任务接口")
@RequestMapping("/electric")
public class ElectricController {

    @Resource
    private ElectricService electricService;

    /**
     * 添加电源设备检修任务
     * @param electric
     * @return
     */
    @PostMapping("/addElectric")
    @Operation(summary = "添加电源设备检修任务")
    public Result addElectric(@RequestBody Electric electric){
        return electricService.addElectric(electric);
    }

    /**
     * 根据id查询电源设备检修任务
     * @param electricId
     * @return
     */
    @GetMapping("/getElectricById/{electricId}")
    @Operation(summary = "根据id查询电源设备检修任务")
    public Result getElectricById(@PathVariable("electricId") Integer electricId){
        return electricService.getElectricById(electricId);
    }

    /**
     * 修改电源设备检修任务
     * @param electric
     * @return
     */
    @PutMapping("/updateElectric")
    @Operation(summary = "修改电源设备检修任务")
    public Result updateElectric(@RequestBody Electric electric){
        return electricService.updateElectric(electric);
    }
}
