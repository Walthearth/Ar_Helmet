package com.example.train_operate.controller;

import com.example.train_operate.entity.Host;
import com.example.train_operate.service.HostService;
import com.example.train_operate.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;



@RestController
//@CrossOrigin
@Tag(name = "列控主机检修任务接口")
@RequestMapping("/host")
public class HostController {

    @Resource
    private HostService hostService;

    /**
     * 添加列控主机检修任务
     * @param host
     * @return
     */
    @PostMapping("/addHost")
    @Operation(summary = "添加列控主机检修任务")
    public Result addHost(@RequestBody Host host){
        return hostService.addHost(host);
    }

    /**
     * 根据id查询列控主机检修任务
     * @param hostId
     * @return
     */
    @GetMapping("/getHostById/{hostId}")
    @Operation(summary = "根据id查询列控主机检修任务")
    public Result getHostById(@PathVariable("hostId") Integer hostId){
        return hostService.getHostById(hostId);
    }

    /**
     * 修改列控主机检修任务
     * @param host
     * @return
     */
    @PutMapping("/updateHost")
    @Operation(summary = "修改列控主机检修任务")
    public Result updateHost(@RequestBody Host host){
        return hostService.updateHost(host);
    }
}
