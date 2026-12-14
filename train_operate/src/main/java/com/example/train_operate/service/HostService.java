package com.example.train_operate.service;

import com.example.train_operate.entity.Host;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.train_operate.util.Result;

/**
* @author 21609
* @description 针对表【tb_host】的数据库操作Service
* @createDate 2025-08-13 17:06:39
*/
public interface HostService extends IService<Host> {

    Result addHost(Host host);

    Result getHostById(Integer hostId);

    Result updateHost(Host host);
}
