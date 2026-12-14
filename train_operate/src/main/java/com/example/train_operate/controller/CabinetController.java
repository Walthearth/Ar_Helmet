package com.example.train_operate.controller;

import com.example.train_operate.entity.Cabinet;
import com.example.train_operate.service.CabinetService;
import com.example.train_operate.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;



@RestController
//@CrossOrigin
@Tag(name = "机柜外观检查任务接口")
@RequestMapping("/cabinet")
public class CabinetController {

    @Resource
    private CabinetService cabinetService;

    /**
     * 添加机柜外观检查任务
     * @param cabinet
     * @return
     */
    @PostMapping("/addCabinet")
    @Operation(summary = "添加机柜外观检查任务")
    public Result addCabinet(@RequestBody Cabinet cabinet){
        return cabinetService.addCabinet(cabinet);
    }

    /**
     * 根据id查询机柜外观检查任务
     * @param cabinetId
     * @return
     */
    @GetMapping("/getCabinetById/{cabinetId}")
    @Operation(summary = "根据id查询机柜外观检查任务")
    public Result getCabinetById(@PathVariable("cabinetId") Integer cabinetId){
        return cabinetService.getCabinetById(cabinetId);
    }
    /**
     * 修改机柜外观检查任务
     * @param cabinet
     * @return
     */
    @PutMapping("/updateCabinet")
    @Operation(summary = "修改机柜外观检查任务")
    public Result updateCabinet(@RequestBody Cabinet cabinet){
        return cabinetService.updateCabinet(cabinet);
    }

}
