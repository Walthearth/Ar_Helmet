package com.example.train_operate.service;


import com.example.train_operate.dto.ExcelParamDTO;
import com.example.train_operate.util.Result;
import jakarta.servlet.http.HttpServletResponse;

public interface TaskService {
    Result selectTaskDetailList();

    Result selectTotalCount();

    Result selectAllTaskDetailList(ExcelParamDTO excelParamDTO);

    Result deleteTask(Integer id);

    Result selectAllTaskNormalCount();

    Result selectAllTaskAbnormalCount();

    void exportTaskExcel(ExcelParamDTO excelParamDTO, HttpServletResponse response);
}
