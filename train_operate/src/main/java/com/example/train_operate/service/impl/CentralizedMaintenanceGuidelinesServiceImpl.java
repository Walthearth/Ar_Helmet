package com.example.train_operate.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.train_operate.entity.Cabinet;
import com.example.train_operate.entity.Examine;
import com.example.train_operate.mapper.CentralizedMaintenanceGuidelinesMapper;
import com.example.train_operate.service.CentralizedMaintenanceGuidelinesService;
import com.example.train_operate.util.ArrayRemoveUtil;
import com.example.train_operate.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.example.train_operate.util.FileUrlConstants.FILE_URL;

@Service
public class CentralizedMaintenanceGuidelinesServiceImpl extends ServiceImpl<CentralizedMaintenanceGuidelinesMapper, Examine> implements CentralizedMaintenanceGuidelinesService {
    @Autowired
    private CentralizedMaintenanceGuidelinesMapper centralizedMaintenanceGuidelinesMapper;

    @Override
    public Result addCentralizedMaintenanceGuidelines(Examine centralizedMaintenanceGuidelines) {
        try {
            if (centralizedMaintenanceGuidelinesMapper.findByStep(centralizedMaintenanceGuidelines.getStep()) != null) {
                return Result.fail().message("已有此步骤，请勿重复添加");
            }
            centralizedMaintenanceGuidelinesMapper.addByStep(centralizedMaintenanceGuidelines);
            return Result.ok().message("添加成功");
        }catch (Exception e)
        {
            return Result.fail().message(e.getMessage());
        }
    }

    @Override
    public Result updateCentralizedMaintenanceGuidelines(Examine centralizedMaintenanceGuidelines) {
        try{
            if(centralizedMaintenanceGuidelinesMapper.findByStep(centralizedMaintenanceGuidelines.getStep())==null){
                Result.ok(centralizedMaintenanceGuidelinesMapper.addByStep(centralizedMaintenanceGuidelines)).message("修改成功");
            }
            return Result.ok(centralizedMaintenanceGuidelinesMapper.updateByStep(centralizedMaintenanceGuidelines)).message("修改成功");
        } catch (Exception e){
            return Result.fail().message("修改失败！");
        }

    }

    @Override
    public Result deleteCentralizedMaintenanceGuidelines(Integer step) {
        try {
            Examine examine = centralizedMaintenanceGuidelinesMapper.findByStep(step);
            if (examine == null) {
                return Result.fail().message("没有此步骤");
            }
            centralizedMaintenanceGuidelinesMapper.deleteByStep(step);
            return Result.ok().message("删除成功");
        }catch (Exception e)
        {
            return Result.fail().message("出问题了");
        }
    }

    @Override
    public Result getCentralizedMaintenanceGuidelinesByStep(Integer step) {
        try {
            Examine examine = centralizedMaintenanceGuidelinesMapper.findByStep(step);
            if (examine == null) {
                return Result.fail().message("没有此步骤");
            }
            String photoUrl = examine.getPhotoUrl();
            if(photoUrl != null && !photoUrl.isEmpty()){
                String[] photoUrlList = photoUrl.split(",");
                examine.setPhotoUrlList(photoUrlList);
            } else {
                examine.setPhotoUrlList(new String[0]);
            }
            return Result.ok(examine);
        }catch (Exception e)
        {
            return Result.fail().message("出问题了");
        }
    }

    @Override
    public Result listCentralizedMaintenanceGuidelines() {
        try{
            List<Examine> examineList = centralizedMaintenanceGuidelinesMapper.findAll();
            examineList.forEach(examine -> {
                String photoUrl = examine.getPhotoUrl();
                if (photoUrl != null && !photoUrl.isEmpty()){
                    String[] photoUrlList = photoUrl.split(",");
                    examine.setPhotoUrlList(photoUrlList);
                } else {
                    examine.setPhotoUrlList(new String[0]);
                }
            });
            return Result.ok(examineList);
        } catch (Exception e){
            return Result.fail().message("查询失败！");
        }
    }

    /**
     * 删除列控主机检修任务图片
     * @param step
     * @param photoIndex
     * @return
     */
    @Override
    public Result deleteGuidelinesPhoto(Integer step, Integer photoIndex) {
        try{
            Examine examine = centralizedMaintenanceGuidelinesMapper.findByStep(step);
            if(examine == null){
                return Result.fail().message("未查询到数据！");
            }
            String photoUrl = examine.getPhotoUrl();
            if(photoUrl != null && !photoUrl.isEmpty()){
                String[] photoUrlList = photoUrl.split(",");
                if(photoUrlList.length < photoIndex || photoIndex <= 0){
                    return Result.fail().message("请选择正确的图片");
                }
                photoUrlList = ArrayRemoveUtil.removeElement(photoUrlList, photoIndex - 1);
                examine.setPhotoUrl(String.join(",", photoUrlList));
                centralizedMaintenanceGuidelinesMapper.updateByStep(examine);
                return Result.ok().message("删除成功");
            } else {
                return Result.fail().message("未查询到图片信息！");
            }
        } catch (Exception e){
            return Result.fail().message("删除失败！");
        }
    }
}
