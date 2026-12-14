package com.example.train_operate.controller;

import com.example.train_operate.dto.ExcelParamDTO;
import com.example.train_operate.service.impl.TaskServiceImpl;
import jakarta.servlet.http.HttpServletResponse;
import com.example.train_operate.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

@RestController
//@CrossOrigin
@Tag(name = "任务管理接口")
@RequestMapping("/task")
public class TaskController {

    @Resource
    private TaskServiceImpl taskService;

    /**
     * 查询任务详情列表
     * @return
     */
    @Operation(summary = "查询任务详情列表")
    @GetMapping("/selectTaskDetailList")
    public Result selectTaskDetailList(){
        return taskService.selectTaskDetailList();
    }

    /**
     * 查询巡检过程中正常数和异常数
     * @return
     */
    @Operation(summary = "查询巡检过程中正常数和异常数")
    @GetMapping("/selectTotalCount")
    public Result selectTotalCount(){
        return taskService.selectTotalCount();
    }

    /**
     * 管理员查询全部任务详情列表
     * @return
     */
    @Operation(summary = "管理员查询全部任务详情列表")
    @PostMapping("/selectAllTaskDetailList")
    public Result selectAllTaskDetailList(@RequestBody(required = false) ExcelParamDTO excelParamDTO){
        return taskService.selectAllTaskDetailList(excelParamDTO);
    }

    /**
     * 管理员删除某次任务
     * @return
     */
    @Operation(summary = "管理员删除某次任务")
    @DeleteMapping("/deleteTask/{id}")
    public Result deleteTask(@PathVariable("id") Integer id){
        return taskService.deleteTask(id);
    }

    /**
     * 管理员查询各机柜检修正常数
     * @return
     */
    @Operation(summary = "管理员查询各机柜检修正常数")
    @GetMapping("/selectAllTaskNormalCount")
    public Result selectAllTaskNormalCount(){
        return taskService.selectAllTaskNormalCount();
    }

    /**
     * 管理员查询各机柜检修异常数
     * @return
     */
    @Operation(summary = "管理员查询各机柜检修异常数")
    @GetMapping("/selectAllTaskAbnormalCount")
    public Result selectAllTaskAbnormalCount(){
        return taskService.selectAllTaskAbnormalCount();
    }

    /**
     * 将已完成的任务导出成excel
     * @param excelParamDTO
     * @return
     */
    @Operation(summary = "将完成的任务导出成excel")
    @PostMapping("/exportTaskExcel")
    public void exportTaskExcel(@RequestBody ExcelParamDTO excelParamDTO, HttpServletResponse response){
        taskService.exportTaskExcel(excelParamDTO, response);
    }
}
