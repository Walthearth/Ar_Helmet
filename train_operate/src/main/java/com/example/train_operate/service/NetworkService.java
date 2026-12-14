package com.example.train_operate.service;

import com.example.train_operate.entity.Network;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.train_operate.util.Result;

/**
* @author 21609
* @description 针对表【tb_network】的数据库操作Service
* @createDate 2025-08-13 17:06:39
*/
public interface NetworkService extends IService<Network> {

    Result addNetwork(Network network);

    Result getNetworkById(Integer networkId);

    Result updateNetwork(Network network);
}
