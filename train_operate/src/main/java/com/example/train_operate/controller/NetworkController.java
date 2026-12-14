package com.example.train_operate.controller;

import com.example.train_operate.entity.Network;
import com.example.train_operate.service.NetworkService;
import com.example.train_operate.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;



@RestController
//@CrossOrigin
@Tag(name = "网络设备检修任务接口")
@RequestMapping("/network")
public class NetworkController {

    @Resource
    private NetworkService networkService;

    /**
     * 添加网络设备检修任务
     * @param network
     * @return
     */
    @PostMapping("/addNetwork")
    @Operation(summary = "添加网络设备检修任务")
    public Result addNetwork(@RequestBody Network network){
        return networkService.addNetwork(network);
    }

    /**
     * 通过网络设备检修任务id查询网络设备检修任务
     * @param networkId
     * @return
     */
    @GetMapping("/getNetworkById/{networkId}")
    @Operation(summary = "通过网络设备检修任务id查询网络设备检修任务")
    public Result getNetworkById(@PathVariable("networkId") Integer networkId){
        return networkService.getNetworkById(networkId);
    }

    /**
     * 修改网络设备检修任务
     * @param network
     * @return
     */
    @PutMapping("/updateNetwork")
    @Operation(summary = "修改网络设备检修任务")
    public Result updateNetwork(@RequestBody Network network){
        return networkService.updateNetwork(network);
    }
}
