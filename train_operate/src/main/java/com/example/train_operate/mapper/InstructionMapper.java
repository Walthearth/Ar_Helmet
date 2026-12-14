package com.example.train_operate.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.train_operate.entity.Instruction;

import java.util.List;

public interface InstructionMapper extends BaseMapper<Instruction> {

    List<Instruction> list();
}
