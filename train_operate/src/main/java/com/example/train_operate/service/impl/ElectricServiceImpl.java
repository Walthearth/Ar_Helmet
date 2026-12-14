package com.example.train_operate.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.train_operate.dto.TaskDTO;
import com.example.train_operate.dto.UserDTO;
import com.example.train_operate.entity.Electric;
import com.example.train_operate.service.ElectricService;
import com.example.train_operate.mapper.ElectricMapper;
import com.example.train_operate.util.Result;
import com.example.train_operate.util.UserHolder;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import static com.example.train_operate.util.FileUrlConstants.FILE_URL;

/**
* @author 21609
* @description 针对表【tb_electric】的数据库操作Service实现
* @createDate 2025-08-13 17:06:39
*/
@Service
public class ElectricServiceImpl extends ServiceImpl<ElectricMapper, Electric>
    implements ElectricService{

    @Resource
    private ElectricMapper electricMapper;

    /**
     * 添加电源设备检修任务
     * @param electric
     * @return
     */
    @Override
    public Result addElectric(Electric electric) {
        try{
            UserDTO user = UserHolder.getUser();
            Integer userId = user.getId();
            electric.setUserId(userId);
            String photoUrl = electric.getPhotoUrl();
            if(photoUrl != null && !photoUrl.isEmpty()){
                String substring = photoUrl.substring(FILE_URL.length());
                electric.setPhotoUrl(substring);
            }
            electricMapper.insert(electric);
            QueryWrapper<Electric> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("user_id", userId)
                    .orderByDesc("create_time")
                    .last("limit 1");
            Electric electric1 = electricMapper.selectOne(queryWrapper);
            return Result.ok(electric1).message("电源设备检修完成");
        }catch (Exception e){
            return Result.fail().message("出错了");
        }
    }

    /**
     * 根据id查询电源设备检修任务
     * @param electricId
     * @return
     */
    @Override
    public Result getElectricById(Integer electricId) {
        try{
            QueryWrapper<Electric> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("electric_id", electricId)
                    .eq("is_delete",0);
            Electric electric = electricMapper.selectOne(queryWrapper);
            if (electric == null){
                return Result.fail().message("没有此条电源设备检修信息");
            }
            String photoUrl = electric.getPhotoUrl();
            if(photoUrl != null && !photoUrl.isEmpty()){
                String url = FILE_URL + photoUrl;
                electric.setPhotoUrl(url);
            }
            return Result.ok(electric);
        }catch (Exception e){
            return Result.fail();
        }
    }

    /**
     * 修改电源设备检修任务
     * @param electric
     * @return
     */
    @Override
    public Result updateElectric(Electric electric) {
        try{
            String photoUrl = electric.getPhotoUrl();
            if(photoUrl != null && !photoUrl.isEmpty()){
                String substring = photoUrl.substring(FILE_URL.length());
                electric.setPhotoUrl(substring);
            }
            electricMapper.updateById(electric);
            Electric electric1 = electricMapper.selectById(electric.getElectricId());
            return Result.ok(electric1).message("修改成功");
        }catch (Exception e){
            return Result.fail().message("修改失败");
        }
    }


}




