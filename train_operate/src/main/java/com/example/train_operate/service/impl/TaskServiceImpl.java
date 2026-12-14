package com.example.train_operate.service.impl;

import cn.hutool.core.date.DateRange;
import cn.hutool.core.date.DateTime;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.train_operate.dto.*;
import com.example.train_operate.dto.TaskIdNormalCountDTO;
import com.example.train_operate.entity.*;
import com.example.train_operate.mapper.*;
import com.example.train_operate.service.TaskService;
import com.example.train_operate.util.Result;
import com.example.train_operate.util.UserHolder;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.codehaus.jackson.map.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.FileOutputStream;
import java.io.PrintStream;
import java.io.File;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.http.HttpServletResponse;
import java.util.stream.Collectors;

import static com.example.train_operate.util.FileUrlConstants.FILE_URL;
import static com.example.train_operate.util.FileUrlPatterns.EXCEL_URL_LOCAL;
import static com.example.train_operate.util.FileUrlPatterns.FILE_SEPARATOR;

@Service
@Slf4j
public class TaskServiceImpl implements TaskService {

    @Resource
    private CabinetMapper cabinetMapper;

    @Resource
    private ElectricMapper electricMapper;

    @Resource
    private ExperimentMapper experimentMapper;

    @Resource
    private HostMapper hostMapper;

    @Resource
    private NetworkMapper networkMapper;

    @Resource
    private UserMapper userMapper;

    /**
     * 查询任务详情列表
     * @return
     */
    @Override
    public Result selectTaskDetailList() {
        UserDTO user = UserHolder.getUser();
        Integer userId = user.getId();
        try {
            QueryWrapper<Experiment> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("user_id", userId)
                    .eq("is_delete", 0)
                    .orderByDesc("create_time");
            List<Experiment> experimentList = experimentMapper.selectList(queryWrapper);
            if (experimentList == null || experimentList.isEmpty()) {
                return Result.fail().message("未查询到巡检记录");
            }

            List<Integer> experimentIds = experimentList.stream()
                    .map(Experiment::getExperimentId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            Map<Integer, Integer> experimentNormalCountMap = experimentIds.isEmpty()
                    ? Collections.emptyMap()
                    : experimentMapper.selectNormalCountBatch(experimentIds).stream()
                    .collect(Collectors.toMap(TaskIdNormalCountDTO::getTaskId, TaskIdNormalCountDTO::getNormalCount, (a, b) -> a));

            List<Integer> networkIds = experimentList.stream()
                    .map(Experiment::getPreviousTaskId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            Map<Integer, Network> networkMap = networkIds.isEmpty()
                    ? Collections.emptyMap()
                    : networkMapper.selectBatchIds(networkIds).stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(Network::getNetworkId, n -> n, (a, b) -> a));
            Map<Integer, Integer> networkNormalCountMap = networkIds.isEmpty()
                    ? Collections.emptyMap()
                    : networkMapper.selectNormalCountBatch(networkIds).stream()
                    .collect(Collectors.toMap(TaskIdNormalCountDTO::getTaskId, TaskIdNormalCountDTO::getNormalCount, (a, b) -> a));

            List<Integer> hostIds = networkMap.values().stream()
                    .map(Network::getPreviousTaskId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            Map<Integer, Host> hostMap = hostIds.isEmpty()
                    ? Collections.emptyMap()
                    : hostMapper.selectBatchIds(hostIds).stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(Host::getHostId, h -> h, (a, b) -> a));
            Map<Integer, Integer> hostNormalCountMap = hostIds.isEmpty()
                    ? Collections.emptyMap()
                    : hostMapper.selectNormalCountBatch(hostIds).stream()
                    .collect(Collectors.toMap(TaskIdNormalCountDTO::getTaskId, TaskIdNormalCountDTO::getNormalCount, (a, b) -> a));

            List<Integer> electricIds = hostMap.values().stream()
                    .map(Host::getPreviousTaskId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            Map<Integer, Electric> electricMap = electricIds.isEmpty()
                    ? Collections.emptyMap()
                    : electricMapper.selectBatchIds(electricIds).stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(Electric::getElectricId, e -> e, (a, b) -> a));
            Map<Integer, Integer> electricNormalCountMap = electricIds.isEmpty()
                    ? Collections.emptyMap()
                    : electricMapper.selectNormalCountBatch(electricIds).stream()
                    .collect(Collectors.toMap(TaskIdNormalCountDTO::getTaskId, TaskIdNormalCountDTO::getNormalCount, (a, b) -> a));

            List<Integer> cabinetIds = electricMap.values().stream()
                    .map(Electric::getPreviousTaskId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            Map<Integer, Cabinet> cabinetMap = cabinetIds.isEmpty()
                    ? Collections.emptyMap()
                    : cabinetMapper.selectBatchIds(cabinetIds).stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(Cabinet::getCabinetId, c -> c, (a, b) -> a));
            Map<Integer, Integer> cabinetNormalCountMap = cabinetIds.isEmpty()
                    ? Collections.emptyMap()
                    : cabinetMapper.selectNormalCountBatch(cabinetIds).stream()
                    .collect(Collectors.toMap(TaskIdNormalCountDTO::getTaskId, TaskIdNormalCountDTO::getNormalCount, (a, b) -> a));

            List<TaskDetailDTO> experimentDetailList = new ArrayList<>();
            int totalNormalCount = 0;
            int totalAbnormalCount = 0;

            for (Experiment experiment : experimentList) {
                int normalTaskCount = 0;
                int abnormalTaskCount = 0;
                List<Object> list = new ArrayList<>();

                Integer normalCount3 = experimentNormalCountMap.getOrDefault(experiment.getExperimentId(), 0);
                experiment.setExperimentNormalNum(normalCount3);
                experiment.setExperimentExceptionNum(6 - normalCount3);
                if (normalCount3 == 6) {
                    experiment.setExperimentIsNormal(1);
                    normalTaskCount++;
                } else {
                    experiment.setExperimentIsNormal(0);
                    abnormalTaskCount++;
                }
                String experimentUrl = experiment.getPhotoUrl();
                if (experimentUrl != null && !experimentUrl.isEmpty()) {
                    experiment.setPhotoUrl(resolvePhotoUrl(experimentUrl));
                }
                list.add(experiment);

                Network network = networkMap.get(experiment.getPreviousTaskId());
                if (network != null) {
                    Integer normalCount2 = networkNormalCountMap.getOrDefault(network.getNetworkId(), 0);
                    network.setNetworkNormalNum(normalCount2);
                    network.setNetworkExceptionNum(5 - normalCount2);
                    if (normalCount2 == 5) {
                        network.setNetworkIsNormal(1);
                        normalTaskCount++;
                    } else {
                        network.setNetworkIsNormal(0);
                        abnormalTaskCount++;
                    }
                    String networkUrl = network.getPhotoUrl();
                    if (networkUrl != null && !networkUrl.isEmpty()) {
                        network.setPhotoUrl(resolvePhotoUrl(networkUrl));
                    }
                    list.add(network);
                }

                Host host = network == null ? null : hostMap.get(network.getPreviousTaskId());
                if (host != null) {
                    Integer normalCount1 = hostNormalCountMap.getOrDefault(host.getHostId(), 0);
                    host.setHostNormalNum(normalCount1);
                    host.setHostExceptionNum(6 - normalCount1);
                    if (normalCount1 == 6) {
                        host.setHostIsNormal(1);
                        normalTaskCount++;
                    } else {
                        host.setHostIsNormal(0);
                        abnormalTaskCount++;
                    }
                    String hostUrl = host.getPhotoUrl();
                    if (hostUrl != null && !hostUrl.isEmpty()) {
                        host.setPhotoUrl(resolvePhotoUrl(hostUrl));
                    }
                    list.add(host);
                }

                Electric electric = host == null ? null : electricMap.get(host.getPreviousTaskId());
                if (electric != null) {
                    Integer normalCount = electricNormalCountMap.getOrDefault(electric.getElectricId(), 0);
                    electric.setElectricNormalNum(normalCount);
                    electric.setElectricExceptionNum(4 - normalCount);
                    if (normalCount == 4) {
                        electric.setElectricIsNormal(1);
                        normalTaskCount++;
                    } else {
                        electric.setElectricIsNormal(0);
                        abnormalTaskCount++;
                    }
                    String electricUrl = electric.getPhotoUrl();
                    if (electricUrl != null && !electricUrl.isEmpty()) {
                        electric.setPhotoUrl(resolvePhotoUrl(electricUrl));
                    }
                    list.add(electric);
                }

                Cabinet cabinet = electric == null ? null : cabinetMap.get(electric.getPreviousTaskId());
                if (cabinet != null) {
                    Integer cabinetNormalNum = cabinetNormalCountMap.getOrDefault(cabinet.getCabinetId(), 0);
                    cabinet.setCabinetNormalNum(cabinetNormalNum);
                    cabinet.setCabinetExceptionNum(6 - cabinetNormalNum);
                    if (cabinetNormalNum == 6) {
                        cabinet.setCabinetIsNormal(1);
                        normalTaskCount++;
                    } else {
                        cabinet.setCabinetIsNormal(0);
                        abnormalTaskCount++;
                    }
                    String cabinetUrl = cabinet.getPhotoUrl();
                    if (cabinetUrl != null && !cabinetUrl.isEmpty()) {
                        cabinet.setPhotoUrl(resolvePhotoUrl(cabinetUrl));
                    }
                    list.add(cabinet);
                }

                Collections.reverse(list);
                TaskDetailDTO taskDetailDTO = new TaskDetailDTO();
                taskDetailDTO.setTaskDetailList(list);
                taskDetailDTO.setTaskCount(5);
                taskDetailDTO.setNormalTaskCount(normalTaskCount);
                taskDetailDTO.setAbnormalTaskCount(abnormalTaskCount);
                // 计算巡检可信度
                calculateConfidence(taskDetailDTO);
                experimentDetailList.add(taskDetailDTO);

                if (abnormalTaskCount == 0) {
                    totalNormalCount++;
                } else {
                    totalAbnormalCount++;
                }
            }

            InspectionRecordDTO inspectionRecordDTO = new InspectionRecordDTO();
            inspectionRecordDTO.setInspectionRecordList(experimentDetailList);
            inspectionRecordDTO.setTotalCount(experimentDetailList.size());
            inspectionRecordDTO.setNormalCount(totalNormalCount);
            inspectionRecordDTO.setAbnormalCount(totalAbnormalCount);
            return Result.ok(inspectionRecordDTO);
        } catch (Exception e) {
            log.error("selectTaskDetailList查询失败, userId={}", userId, e);
            return Result.fail().message("巡检任务查询失败！");
        }
    }

    /**
     * 查询巡检任务正常数和异常数
     * @return
     */
    @Override
    public Result selectTotalCount() {
        Integer totalNormalCount = 0, totalAbnormalCount = 0;
        try{
            Integer cabinetNormalCount = cabinetMapper.selectNormalTotalCount();
            totalNormalCount += cabinetNormalCount;
            Integer cabinetAbnormalCount = cabinetMapper.selectAbnormalTotalCount();
            totalAbnormalCount += cabinetAbnormalCount;
            Integer electricNormalCount = electricMapper.selectNormalTotalCount();
            totalNormalCount += electricNormalCount;
            Integer electricAbnormalCount = electricMapper.selectAbnormalTotalCount();
            totalAbnormalCount += electricAbnormalCount;
            Integer hostNormalCount = hostMapper.selectNormalTotalCount();
            totalNormalCount += hostNormalCount;
            Integer hostAbnormalCount = hostMapper.selectAbnormalTotalCount();
            totalAbnormalCount += hostAbnormalCount;
            Integer networkNormalCount = networkMapper.selectNormalTotalCount();
            totalNormalCount += networkNormalCount;
            Integer networkAbnormalCount = networkMapper.selectAbnormalTotalCount();
            totalAbnormalCount += networkAbnormalCount;
            Integer experimentNormalCount = experimentMapper.selectNormalTotalCount();
            totalNormalCount += experimentNormalCount;
            Integer experimentAbnormalCount = experimentMapper.selectAbnormalTotalCount();
            totalAbnormalCount += experimentAbnormalCount;
            NormalAndAbnormalCountDTO normalAndAbnormalCountDTO = new NormalAndAbnormalCountDTO();
            normalAndAbnormalCountDTO.setTotalNormalCount(totalNormalCount);
            normalAndAbnormalCountDTO.setTotalAbnormalCount(totalAbnormalCount);
            return Result.ok(normalAndAbnormalCountDTO);
        } catch (Exception e){
            return Result.fail().message("查询失败！");
        }
    }

    /**
     * 查询所有任务详情列表
     * @return
     */
    @Override
    public Result selectAllTaskDetailList(ExcelParamDTO excelParamDTO) {
        try {
            QueryWrapper<Experiment> queryWrapper = new QueryWrapper<>();
            if (excelParamDTO != null) {
                if (excelParamDTO.getUserId() != null) {
                    queryWrapper.eq("user_id", excelParamDTO.getUserId());
                }
                if (excelParamDTO.getStartTime() != null && excelParamDTO.getEndTime() != null) {
                    queryWrapper.ge("update_time", excelParamDTO.getStartTime())
                            .le("update_time", excelParamDTO.getEndTime());
                }
            }
            queryWrapper.eq("is_delete", 0)
                    .orderByDesc("create_time");
            List<Experiment> experimentList = experimentMapper.selectList(queryWrapper);
            if (experimentList == null || experimentList.isEmpty()) {
                return Result.fail().message("未查询到巡检记录");
            }

            List<Integer> experimentIds = experimentList.stream()
                    .map(Experiment::getExperimentId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            Map<Integer, Integer> experimentNormalCountMap = experimentIds.isEmpty()
                    ? Collections.emptyMap()
                    : experimentMapper.selectNormalCountBatch(experimentIds).stream()
                    .collect(Collectors.toMap(TaskIdNormalCountDTO::getTaskId, TaskIdNormalCountDTO::getNormalCount, (a, b) -> a));

            List<Integer> networkIds = experimentList.stream()
                    .map(Experiment::getPreviousTaskId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            Map<Integer, Network> networkMap = networkIds.isEmpty()
                    ? Collections.emptyMap()
                    : networkMapper.selectBatchIds(networkIds).stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(Network::getNetworkId, network -> network, (a, b) -> a));
            Map<Integer, Integer> networkNormalCountMap = networkIds.isEmpty()
                    ? Collections.emptyMap()
                    : networkMapper.selectNormalCountBatch(networkIds).stream()
                    .collect(Collectors.toMap(TaskIdNormalCountDTO::getTaskId, TaskIdNormalCountDTO::getNormalCount, (a, b) -> a));

            List<Integer> hostIds = networkMap.values().stream()
                    .map(Network::getPreviousTaskId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            Map<Integer, Host> hostMap = hostIds.isEmpty()
                    ? Collections.emptyMap()
                    : hostMapper.selectBatchIds(hostIds).stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(Host::getHostId, host -> host, (a, b) -> a));
            Map<Integer, Integer> hostNormalCountMap = hostIds.isEmpty()
                    ? Collections.emptyMap()
                    : hostMapper.selectNormalCountBatch(hostIds).stream()
                    .collect(Collectors.toMap(TaskIdNormalCountDTO::getTaskId, TaskIdNormalCountDTO::getNormalCount, (a, b) -> a));

            List<Integer> electricIds = hostMap.values().stream()
                    .map(Host::getPreviousTaskId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            Map<Integer, Electric> electricMap = electricIds.isEmpty()
                    ? Collections.emptyMap()
                    : electricMapper.selectBatchIds(electricIds).stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(Electric::getElectricId, electric -> electric, (a, b) -> a));
            Map<Integer, Integer> electricNormalCountMap = electricIds.isEmpty()
                    ? Collections.emptyMap()
                    : electricMapper.selectNormalCountBatch(electricIds).stream()
                    .collect(Collectors.toMap(TaskIdNormalCountDTO::getTaskId, TaskIdNormalCountDTO::getNormalCount, (a, b) -> a));

            List<Integer> cabinetIds = electricMap.values().stream()
                    .map(Electric::getPreviousTaskId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            Map<Integer, Cabinet> cabinetMap = cabinetIds.isEmpty()
                    ? Collections.emptyMap()
                    : cabinetMapper.selectBatchIds(cabinetIds).stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(Cabinet::getCabinetId, cabinet -> cabinet, (a, b) -> a));
            Map<Integer, Integer> cabinetNormalCountMap = cabinetIds.isEmpty()
                    ? Collections.emptyMap()
                    : cabinetMapper.selectNormalCountBatch(cabinetIds).stream()
                    .collect(Collectors.toMap(TaskIdNormalCountDTO::getTaskId, TaskIdNormalCountDTO::getNormalCount, (a, b) -> a));

            Set<Integer> userIds = cabinetMap.values().stream()
                    .map(Cabinet::getUserId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            Map<Integer, User> userMap = userIds.isEmpty()
                    ? Collections.emptyMap()
                    : userMapper.selectBatchIds(userIds).stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(User::getId, user -> user, (a, b) -> a));

            List<TaskDetailDTO> experimentDetailList = new ArrayList<>();
            int totalCount = 0;
            int totalNormalCount = 0;
            int totalAbnormalCount = 0;

            for (Experiment experiment : experimentList) {
                Integer taskCount = 5;
                int normalTaskCount = 0;
                int abnormalTaskCount = 0;
                List<Object> list = new ArrayList<>();

                Integer normalCount3 = experimentNormalCountMap.getOrDefault(experiment.getExperimentId(), 0);
                experiment.setExperimentNormalNum(normalCount3);
                experiment.setExperimentExceptionNum(6 - normalCount3);
                if (normalCount3 == 6) {
                    experiment.setExperimentIsNormal(1);
                    normalTaskCount++;
                } else {
                    experiment.setExperimentIsNormal(0);
                    abnormalTaskCount++;
                }
                String url = experiment.getPhotoUrl();
                if (url != null && !url.isEmpty()) {
                    experiment.setPhotoUrl(resolvePhotoUrl(url));
}
                list.add(experiment);

                Network network = networkMap.get(experiment.getPreviousTaskId());
                if (network != null) {
                    Integer normalCount2 = networkNormalCountMap.getOrDefault(network.getNetworkId(), 0);
                    network.setNetworkNormalNum(normalCount2);
                    network.setNetworkExceptionNum(5 - normalCount2);
                    if (normalCount2 == 5) {
                        network.setNetworkIsNormal(1);
                        normalTaskCount++;
                    } else {
                        network.setNetworkIsNormal(0);
                        abnormalTaskCount++;
                    }
                    String url1 = network.getPhotoUrl();
                    if (url1 != null && !url1.isEmpty()) {
                        network.setPhotoUrl(resolvePhotoUrl(url1));
                    }
                    list.add(network);
                }

                Host host = network == null ? null : hostMap.get(network.getPreviousTaskId());
                if (host != null) {
                    Integer normalCount1 = hostNormalCountMap.getOrDefault(host.getHostId(), 0);
                    host.setHostNormalNum(normalCount1);
                    host.setHostExceptionNum(6 - normalCount1);
                    if (normalCount1 == 6) {
                        host.setHostIsNormal(1);
                        normalTaskCount++;
                    } else {
                        host.setHostIsNormal(0);
                        abnormalTaskCount++;
                    }
                    String url2 = host.getPhotoUrl();
                    if (url2 != null && !url2.isEmpty()) {
                        host.setPhotoUrl(resolvePhotoUrl(url2));
                    }
                    list.add(host);
                }

                Electric electric = host == null ? null : electricMap.get(host.getPreviousTaskId());
                if (electric != null) {
                    Integer normalCount = electricNormalCountMap.getOrDefault(electric.getElectricId(), 0);
                    electric.setElectricNormalNum(normalCount);
                    electric.setElectricExceptionNum(4 - normalCount);
                    if (normalCount == 4) {
                        electric.setElectricIsNormal(1);
                        normalTaskCount++;
                    } else {
                        electric.setElectricIsNormal(0);
                        abnormalTaskCount++;
                    }
                    String url3 = electric.getPhotoUrl();
                    if (url3 != null && !url3.isEmpty()) {
                        electric.setPhotoUrl(resolvePhotoUrl(url3));
                    }
                    list.add(electric);
                }

                Cabinet cabinet = electric == null ? null : cabinetMap.get(electric.getPreviousTaskId());
                if (cabinet != null) {
                    Integer cabinetNormalNum = cabinetNormalCountMap.getOrDefault(cabinet.getCabinetId(), 0);
                    cabinet.setCabinetNormalNum(cabinetNormalNum);
                    cabinet.setCabinetExceptionNum(6 - cabinetNormalNum);
                    if (cabinetNormalNum == 6) {
                        cabinet.setCabinetIsNormal(1);
                        normalTaskCount++;
                    } else {
                        cabinet.setCabinetIsNormal(0);
                        abnormalTaskCount++;
                    }
                    String url4 = cabinet.getPhotoUrl();
                    if (url4 != null && !url4.isEmpty()) {
                        cabinet.setPhotoUrl(resolvePhotoUrl(url4));
                    }
                    list.add(cabinet);
                }

                Collections.reverse(list);
                TaskDetailDTO taskDetailDTO = new TaskDetailDTO();
                taskDetailDTO.setTaskDetailList(list);
                taskDetailDTO.setTaskCount(taskCount);
                taskDetailDTO.setNormalTaskCount(normalTaskCount);
                taskDetailDTO.setAbnormalTaskCount(abnormalTaskCount);

                if (cabinet != null) {
                    User user = userMap.get(cabinet.getUserId());
                    if (user != null) {
                        taskDetailDTO.setUserName(user.getUserName());
                    }
                }
                // 计算巡检可信度
                calculateConfidence(taskDetailDTO);
                experimentDetailList.add(taskDetailDTO);
                totalCount++;
                if (abnormalTaskCount == 0) {
                    totalNormalCount++;
                } else {
                    totalAbnormalCount++;
                }
            }

            InspectionRecordDTO inspectionRecordDTO = new InspectionRecordDTO();
            inspectionRecordDTO.setInspectionRecordList(experimentDetailList);
            inspectionRecordDTO.setTotalCount(totalCount);
            inspectionRecordDTO.setNormalCount(totalNormalCount);
            inspectionRecordDTO.setAbnormalCount(totalAbnormalCount);
            return Result.ok(inspectionRecordDTO);
        } catch (Exception e) {
            return Result.fail().message("巡检任务查询失败！");
        }
    }

    /**
     * 管理员删除某次任务
     * @param id
     * @return
     */
    @Override
    @Transactional
    public Result deleteTask(Integer id) {
        try{
            Cabinet cabinet = cabinetMapper.selectById(id);
            if(cabinet != null){
                return Result.fail().message("任务不存在！");
            }
            cabinet.setIsDelete(1);
            cabinetMapper.updateById(cabinet);
            QueryWrapper<Electric> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("previous_task_id", cabinet.getCabinetId())
                    .eq("previous_task_type", 1)
                    .eq("is_delete", 0);
            Electric electric = electricMapper.selectOne(queryWrapper);
            electric.setIsDelete(1);
            electricMapper.updateById(electric);
            QueryWrapper<Host> queryWrapper1 = new QueryWrapper<>();
            queryWrapper1.eq("previous_task_id", electric.getElectricId())
                    .eq("previous_task_type", 2)
                    .eq("is_delete", 0);
            Host host = hostMapper.selectOne(queryWrapper1);
            host.setIsDelete(1);
            hostMapper.updateById(host);
            QueryWrapper<Network> queryWrapper2 = new QueryWrapper<>();
            queryWrapper2.eq("previous_task_id", host.getHostId())
                    .eq("previous_task_type", 3)
                    .eq("is_delete", 0);
            Network network = networkMapper.selectOne(queryWrapper2);
            network.setIsDelete(1);
            networkMapper.updateById(network);
            QueryWrapper<Experiment> queryWrapper3 = new QueryWrapper<>();
            queryWrapper3.eq("previous_task_id", network.getNetworkId())
                    .eq("previous_task_type", 4)
                    .eq("is_delete", 0);
            Experiment experiment = experimentMapper.selectOne(queryWrapper3);
            experiment.setIsDelete(1);
            experimentMapper.updateById(experiment);
            return Result.ok().message("删除成功");
        } catch (Exception e){
            return Result.fail().message("删除失败！");
        }
    }

    /**
     * 管理员查询各机柜检修正常数
     * @return
     */
    @Override
    public Result selectAllTaskNormalCount() {
        TaskNormalCountDTO taskNormalCountDTO = new TaskNormalCountDTO();
        try{
            Integer cabinetNormalCount = cabinetMapper.selectNormalTotalCount();
            Integer electricNormalCount = electricMapper.selectNormalTotalCount();
            Integer hostNormalCount = hostMapper.selectNormalTotalCount();
            Integer networkNormalCount = networkMapper.selectNormalTotalCount();
            Integer experimentNormalCount = experimentMapper.selectNormalTotalCount();
            taskNormalCountDTO.setCabinetNormalCount(cabinetNormalCount);
            taskNormalCountDTO.setElectricNormalCount(electricNormalCount);
            taskNormalCountDTO.setHostNormalCount(hostNormalCount);
            taskNormalCountDTO.setNetworkNormalCount(networkNormalCount);
            taskNormalCountDTO.setExperimentNormalCount(experimentNormalCount);
            return Result.ok(taskNormalCountDTO);
        } catch (Exception e){
            return Result.fail().message("查询失败！");
        }
    }

    /**
     * 管理员查询各机柜检修异常数
     * @return
     */
    @Override
    public Result selectAllTaskAbnormalCount() {
        TaskAbnormalCountDTO taskAbnormalCountDTO = new TaskAbnormalCountDTO();
        try{
            Integer cabinetAbnormalCount = cabinetMapper.selectAbnormalTotalCount();
            Integer electricAbnormalCount = electricMapper.selectAbnormalTotalCount();
            Integer hostAbnormalCount = hostMapper.selectAbnormalTotalCount();
            Integer networkAbnormalCount = networkMapper.selectAbnormalTotalCount();
            Integer experimentAbnormalCount = experimentMapper.selectAbnormalTotalCount();
            taskAbnormalCountDTO.setCabinetAbnormalCount(cabinetAbnormalCount);
            taskAbnormalCountDTO.setElectricAbnormalCount(electricAbnormalCount);
            taskAbnormalCountDTO.setHostAbnormalCount(hostAbnormalCount);
            taskAbnormalCountDTO.setNetworkAbnormalCount(networkAbnormalCount);
            taskAbnormalCountDTO.setExperimentAbnormalCount(experimentAbnormalCount);
            return Result.ok(taskAbnormalCountDTO);
        } catch (Exception e) {
            return Result.fail().message("查询失败！");
        }
    }

//    /**
//     * 将已完成的任务导出成excel表格
//     * @param excelParamDTO
//     * @return
//     */
//    @Override
//    public Result exportTaskExcel(ExcelParamDTO excelParamDTO) {
//        try {
//            List<ExcelExportDTO> excelExportDTOList = experimentMapper.exportTaskExcel(excelParamDTO);
//            if (excelExportDTOList == null || excelExportDTOList.isEmpty()) {
//                return Result.fail().message("未查询到数据");
//            }
//            User user = userMapper.selectById(excelParamDTO.getUserId());
//            String userName = user.getUserName();
//            List<ExcelDTO> excelDTOList = new ArrayList<>();
//            Long count = 1L;
//            for(ExcelExportDTO e : excelExportDTOList){
//                ExcelDTO dto = new ExcelDTO();
//                dto.setUserName(userName);
//                dto.setId(count);
//                dto.setFanCabinet(e.getFanCabinet() != null && e.getFanCabinet() == 1 ? "正常" : "异常");
//                dto.setNameplate(e.getNameplate() != null && e.getNameplate() == 1 ? "正常" : "异常");
//                dto.setDeviceConnection(e.getDeviceConnection() != null && e.getDeviceConnection() == 1 ? "正常" : "异常");
//                dto.setCabinetDoorPanel(e.getCabinetDoorPanel() != null && e.getCabinetDoorPanel() == 1 ? "正常" : "异常");
//                dto.setCableFastening(e.getCableFastening() != null && e.getCableFastening() == 1 ? "正常" : "异常");
//                dto.setGroundingUnit(e.getGroundingUnit() != null && e.getGroundingUnit() == 1 ? "正常" : "异常");
//                dto.setElectricPlug(e.getElectricPlug() != null && e.getElectricPlug() == 1 ? "正常" : "异常");
//                dto.setVoltageValue(e.getVoltageValue() != null && e.getVoltageValue() == 1 ? "正常" : "异常");
//                dto.setOverheatingPhenomenon(e.getOverheatingPhenomenon() != null && e.getOverheatingPhenomenon() == 1 ? "正常" : "异常");
//                dto.setElectricFan(e.getElectricFan() != null && e.getElectricFan() == 1 ? "正常" : "异常");
//                dto.setMaintenanceSoftware(e.getMaintenanceSoftware() != null && e.getMaintenanceSoftware() == 1 ? "正常" : "异常");
//                dto.setFiberCommunicationStatus(e.getFiberCommunicationStatus() != null && e.getFiberCommunicationStatus() == 1 ? "正常" : "异常");
//                dto.setNetworkCommunicationStatus(e.getNetworkCommunicationStatus() != null && e.getNetworkCommunicationStatus() == 1 ? "正常" : "异常");
//                dto.setSecurityCommunicationStatus(e.getSecurityCommunicationStatus() != null && e.getSecurityCommunicationStatus() == 1 ? "正常" : "异常");
//                dto.setResponderCommunicationStatus(e.getResponderCommunicationStatus() != null && e.getResponderCommunicationStatus() == 1 ? "正常" : "异常");
//                dto.setSwitchLight(e.getSwitchLight() != null && e.getSwitchLight() == 1 ? "正常" : "异常");
//                dto.setIndicatorLight(e.getIndicatorLight() != null && e.getIndicatorLight() == 1 ? "正常" : "异常");
//                dto.setOpticalPort(e.getOpticalPort() != null && e.getOpticalPort() == 1 ? "正常" : "异常");
//                dto.setElectricalLight(e.getElectricalLight() != null && e.getElectricalLight() == 1 ? "正常" : "异常");
//                dto.setWiring(e.getWiring() != null && e.getWiring() == 1 ? "正常" : "异常");
//                dto.setPreparationStatus(e.getPreparationStatus() != null && e.getPreparationStatus() == 1 ? "正常" : "异常");
//                dto.setCounterLabel(e.getCounterLabel() != null && e.getCounterLabel() == 1 ? "正常" : "异常");
//                dto.setAutomaticSwitching(e.getAutomaticSwitching() != null && e.getAutomaticSwitching() == 1 ? "正常" : "异常");
//                dto.setEquipmentDiagram(e.getEquipmentDiagram() != null && e.getEquipmentDiagram() == 1 ? "正常" : "异常");
//                dto.setDeviceConnections(e.getDeviceConnections() != null && e.getDeviceConnections() == 1 ? "正常" : "异常");
//                dto.setAlarmWindow(e.getAlarmWindow() != null && e.getAlarmWindow() == 1 ? "正常" : "异常");
//                DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
//                dto.setTaskFinishTime(e.getUpdateTime().format(fmt));
//                excelDTOList.add(dto);
//                count++;
//            }
//            String excelName = UUID.randomUUID().toString().replace("-", "");
//            String datePath = new DateTime().toString("yyyy/MM/dd");
//            // construct path using Paths to avoid separator issues on different OS/environments
//            Path excelPath = Paths.get(EXCEL_URL_LOCAL, datePath, excelName + ".xlsx");
//            // ensure parent directories exist (create if missing)
//            Path parent = excelPath.getParent();
//            if (parent != null && !Files.exists(parent)) {
//                Files.createDirectories(parent);
//            }
//            // write using NIO OutputStream with try-with-resources to ensure proper close
//            try (OutputStream out = Files.newOutputStream(excelPath)) {
//                EasyExcel.write(out, ExcelDTO.class)
//                        .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
//                        .autoCloseStream(Boolean.TRUE)
//                        .sheet("列控巡检记录列表")
//                        .doWrite(excelDTOList);
//            }
//            // return saved file path for caller to use/download if needed
//            return Result.ok(excelPath.toString()).message("excel文档导出成功");
//        }catch (Exception e){
//            e.printStackTrace();
//            return Result.fail(e).message("excel文档导出失败");
//        }
//    }

    /**
     * 将已完成的任务直接写入 HTTP 响应，触发浏览器下载（不在服务器保存文件）
     */

    public void exportTaskExcel(ExcelParamDTO excelParamDTO, HttpServletResponse response) {
        try {
            List<ExcelExportDTO> excelExportDTOList = experimentMapper.exportTaskExcel(excelParamDTO);
            if (excelExportDTOList == null || excelExportDTOList.isEmpty()) {
                Map<String, Object> map = new HashMap<>();
                map.put("code", 201);
                map.put("data", null);
                map.put("message", "未查询到数据");
                String json = (new ObjectMapper()).writeValueAsString(map);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write(json);
                return;
            }

            List<ExcelDTO> excelDTOList = new ArrayList<>();
            Long count = 1L;
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            for(ExcelExportDTO e : excelExportDTOList){
                ExcelDTO dto = new ExcelDTO();
                User user = userMapper.selectById(e.getUserId());
                dto.setUserName(user.getUserName());
                dto.setId(count);
                dto.setFanCabinet(e.getFanCabinet() != null && e.getFanCabinet() == 1 ? "正常" : "异常");
                dto.setNameplate(e.getNameplate() != null && e.getNameplate() == 1 ? "正常" : "异常");
                dto.setDeviceConnection(e.getDeviceConnection() != null && e.getDeviceConnection() == 1 ? "正常" : "异常");
                dto.setCabinetDoorPanel(e.getCabinetDoorPanel() != null && e.getCabinetDoorPanel() == 1 ? "正常" : "异常");
                dto.setCableFastening(e.getCableFastening() != null && e.getCableFastening() == 1 ? "正常" : "异常");
                dto.setGroundingUnit(e.getGroundingUnit() != null && e.getGroundingUnit() == 1 ? "正常" : "异常");
                dto.setElectricPlug(e.getElectricPlug() != null && e.getElectricPlug() == 1 ? "正常" : "异常");
                dto.setVoltageValue(e.getVoltageValue() != null && e.getVoltageValue() == 1 ? "正常" : "异常");
                dto.setOverheatingPhenomenon(e.getOverheatingPhenomenon() != null && e.getOverheatingPhenomenon() == 1 ? "正常" : "异常");
                dto.setElectricFan(e.getElectricFan() != null && e.getElectricFan() == 1 ? "正常" : "异常");
                dto.setMaintenanceSoftware(e.getMaintenanceSoftware() != null && e.getMaintenanceSoftware() == 1 ? "正常" : "异常");
                dto.setFiberCommunicationStatus(e.getFiberCommunicationStatus() != null && e.getFiberCommunicationStatus() == 1 ? "正常" : "异常");
                dto.setNetworkCommunicationStatus(e.getNetworkCommunicationStatus() != null && e.getNetworkCommunicationStatus() == 1 ? "正常" : "异常");
                dto.setSecurityCommunicationStatus(e.getSecurityCommunicationStatus() != null && e.getSecurityCommunicationStatus() == 1 ? "正常" : "异常");
                dto.setResponderCommunicationStatus(e.getResponderCommunicationStatus() != null && e.getResponderCommunicationStatus() == 1 ? "正常" : "异常");
                dto.setSwitchLight(e.getSwitchLight() != null && e.getSwitchLight() == 1 ? "正常" : "异常");
                dto.setIndicatorLight(e.getIndicatorLight() != null && e.getIndicatorLight() == 1 ? "正常" : "异常");
                dto.setOpticalPort(e.getOpticalPort() != null && e.getOpticalPort() == 1 ? "正常" : "异常");
                dto.setElectricalLight(e.getElectricalLight() != null && e.getElectricalLight() == 1 ? "正常" : "异常");
                dto.setWiring(e.getWiring() != null && e.getWiring() == 1 ? "正常" : "异常");
                dto.setHostLight(e.getHostLight() != null && e.getHostLight() == 1 ? "正常" : "异常");
                dto.setPreparationStatus(e.getPreparationStatus() != null && e.getPreparationStatus() == 1 ? "正常" : "异常");
                dto.setCounterLabel(e.getCounterLabel() != null && e.getCounterLabel() == 1 ? "正常" : "异常");
                dto.setAutomaticSwitching(e.getAutomaticSwitching() != null && e.getAutomaticSwitching() == 1 ? "正常" : "异常");
                dto.setEquipmentDiagram(e.getEquipmentDiagram() != null && e.getEquipmentDiagram() == 1 ? "正常" : "异常");
                dto.setDeviceConnections(e.getDeviceConnections() != null && e.getDeviceConnections() == 1 ? "正常" : "异常");
                dto.setAlarmWindow(e.getAlarmWindow() != null && e.getAlarmWindow() == 1 ? "正常" : "异常");
                dto.setTaskFinishTime(e.getUpdateTime().format(fmt));
                excelDTOList.add(dto);
                count++;
            }

            // setup response headers for download
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            String fileName = "列控巡检记录表-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".xlsx";
            String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8.name()).replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + encodedFileName);
            // write to response output stream (do NOT close servlet output stream)
            OutputStream out = response.getOutputStream();
            EasyExcel.write(out, ExcelDTO.class)
                    .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                    .autoCloseStream(Boolean.FALSE)
                    .sheet("列控巡检记录列表")
                    .doWrite(excelDTOList);
            out.flush();
            Map<String, Object> map = new HashMap<>();
            map.put("code", 201);
            map.put("data", null);
            map.put("message", null);
            String json = (new ObjectMapper()).writeValueAsString(map);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(json);
        } catch (Exception ex) {
            try {
                Map<String, Object> map = new HashMap<>();
                map.put("code", 201);
                map.put("data", null);
                map.put("message", "excel导出失败");
                String json = (new ObjectMapper()).writeValueAsString(map);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write(json);
            } catch (Exception e){

            }

        }
    }


//
//    public Result selectTaskList(){
//        UserDTO user = UserHolder.getUser();
//        Integer userId = user.getId();
//        QueryWrapper<Cabinet> queryWrapper = new QueryWrapper<>();
//        queryWrapper.eq("user_id", userId)
//                .eq("is_delete", 0)
//                .eq("previous_task_id", 0);
//        List<Cabinet> cabinets = cabinetMapper.selectList(queryWrapper);
//        List<TaskDTO> taskDTOList = new ArrayList<>();
//        TaskDTO taskDTO = new TaskDTO();
//        if(cabinets != null || !cabinets.isEmpty()){
//            cabinets.forEach(cabinet -> {
//                taskDTO.setTaskType(cabinet.getTaskType());
//                taskDTO.setTaskId(cabinet.getCabinetId());
//                taskDTOList.add(taskDTO);
//            });
//        }
//        QueryWrapper<Electric> queryWrapper1 = new QueryWrapper<>();
//        queryWrapper1.eq("user_id", userId)
//                .eq("is_delete", 0)
//                .eq("previous_task_id", 0);
//        List<Electric> electrics = electricMapper.selectList(queryWrapper1);
//        if(electrics != null || !electrics.isEmpty()){
//            electrics.forEach(electric -> {
//                taskDTO.setTaskType(electric.getTaskType());
//                taskDTO.setTaskId(electric.getElectricId());
//                taskDTOList.add(taskDTO);
//            });
//        }
//        QueryWrapper<Host> queryWrapper2 = new QueryWrapper<>();
//        queryWrapper2.eq("user_id", userId)
//                .eq("is_delete", 0)
//                .eq("previous_task_id", 0);
//        List<Host> hosts = hostMapper.selectList(queryWrapper2);
//        if(hosts != null || !hosts.isEmpty()){
//            hosts.forEach(host -> {
//                taskDTO.setTaskType(host.getTaskType());
//                taskDTO.setTaskId(host.getHostId());
//                taskDTOList.add(taskDTO);
//            });
//        }
//        QueryWrapper<Network> queryWrapper3 = new QueryWrapper<>();
//        queryWrapper3.eq("user_id", userId)
//                .eq("is_delete", 0)
//                .eq("previous_task_id", 0);
//
//    }

    /**
     * 智能解析图片URL：避免重复拼接前缀
     */
    private String resolvePhotoUrl(String storedUrl) {
        if (storedUrl == null || storedUrl.isEmpty()) {
            return storedUrl;
        }
        // 已经是绝对路径或完整URL，直接返回
        if (storedUrl.startsWith("/") || storedUrl.startsWith("http://") || storedUrl.startsWith("https://")) {
            return storedUrl;
        }
        // 仅存储了相对路径，补全前缀
        return FILE_URL + storedUrl;
    }

    /**
     * 计算巡检可信度评分
     * 评分维度：巡检时长、异常处理时间、拍照证据、备注完整性
     */
    private void calculateConfidence(TaskDetailDTO dto) {
        List<Object> list = dto.getTaskDetailList();
        List<String> factors = new ArrayList<>();
        int score = 100;

        if (list == null || list.isEmpty()) {
            dto.setConfidence(0);
            dto.setConfidenceLabel("无数据");
            dto.setConfidenceFactors(factors);
            return;
        }

        try {
            // 收集各模块的时间和状态
            LocalDateTime firstTime = null;
            LocalDateTime lastTime = null;
            LocalDateTime prevTime = null;
            int photoModules = 0;
            int totalModules = list.size();
            int modulesWithPhoto = 0;
            int modulesWithException = 0;
            int quickHandleCount = 0;
            int noRemarkCount = 0;

            for (Object obj : list) {
                try {
                    // 反射获取通用字段
                    LocalDateTime createTime = (LocalDateTime) obj.getClass().getMethod("getCreateTime").invoke(obj);
                    String photoUrl = (String) obj.getClass().getMethod("getPhotoUrl").invoke(obj);
                    String remark = (String) obj.getClass().getMethod("getRemark").invoke(obj);

                    if (createTime != null) {
                        if (firstTime == null || createTime.isBefore(firstTime)) {
                            firstTime = createTime;
                        }
                        if (lastTime == null || createTime.isAfter(lastTime)) {
                            lastTime = createTime;
                        }

                        // 检查是否异常（尝试获取 *IsNormal 字段）
                        Boolean isNormal = null;
                        try {
                            // 尝试通用方法名
                            java.lang.reflect.Method[] methods = obj.getClass().getMethods();
                            for (java.lang.reflect.Method m : methods) {
                                String name = m.getName();
                                if (name.endsWith("IsNormal") && m.getReturnType() == Integer.class) {
                                    Integer val = (Integer) m.invoke(obj);
                                    isNormal = val != null && val == 1;
                                    break;
                                }
                            }
                        } catch (Exception ignored) {}

                        if (isNormal != null && !isNormal) {
                            modulesWithException++;
                            if (remark == null || remark.trim().isEmpty()) {
                                noRemarkCount++;
                            }
                            // 检查处理时间：与前一个模块的时间差
                            if (prevTime != null) {
                                long seconds = Duration.between(prevTime, createTime).getSeconds();
                                if (seconds < 30) {
                                    quickHandleCount++;
                                }
                            }
                        }
                        prevTime = createTime;
                    }

                    if (photoUrl != null && !photoUrl.isEmpty()) {
                        modulesWithPhoto++;
                    }
                } catch (Exception ignored) {
                    // 单个模块解析失败不影响整体
                }
            }

            // === 维度1: 巡检时长 (满分扣减, 最多-30) ===
            if (firstTime != null && lastTime != null) {
                long totalSeconds = Duration.between(firstTime, lastTime).getSeconds();
                long totalMinutes = totalSeconds / 60;
                if (totalMinutes < 5) {
                    int deduct = (int) ((5 - totalMinutes) * 6); // 每分钟扣6分
                    deduct = Math.min(deduct, 30);
                    score -= deduct;
                    factors.add("巡检时长过短(" + totalMinutes + "分钟) -" + deduct);
                } else {
                    factors.add("巡检时长充足(" + totalMinutes + "分钟)");
                }
            }

            // === 维度2: 异常处理过快 (满分扣减, 最多-20) ===
            if (quickHandleCount > 0) {
                int deduct = quickHandleCount * 10;
                deduct = Math.min(deduct, 20);
                score -= deduct;
                factors.add("异常处理过快(" + quickHandleCount + "项) -" + deduct);
            }

            // === 维度3: 缺少拍照证据 (满分扣减, 最多-50) ===
            int missingPhotoCount = totalModules - modulesWithPhoto;
            if (missingPhotoCount > 0) {
                int deduct = missingPhotoCount * 10;
                deduct = Math.min(deduct, 50);
                score -= deduct;
                factors.add("缺少拍照证据(" + missingPhotoCount + "/" + totalModules + ") -" + deduct);
            } else {
                factors.add("拍照证据完整(" + totalModules + "/" + totalModules + ")");
            }

            // === 维度4: 异常未备注 (满分扣减, 最多-15) ===
            if (noRemarkCount > 0) {
                int deduct = noRemarkCount * 5;
                deduct = Math.min(deduct, 15);
                score -= deduct;
                factors.add("异常未备注(" + noRemarkCount + "项) -" + deduct);
            }

            // 确保分数在 0-100 范围内
            score = Math.max(0, Math.min(100, score));

            dto.setConfidence(score);
            if (score >= 80) {
                dto.setConfidenceLabel("高");
            } else if (score >= 60) {
                dto.setConfidenceLabel("中");
            } else {
                dto.setConfidenceLabel("低");
            }
            dto.setConfidenceFactors(factors);

        } catch (Exception e) {
            log.error("计算置信度失败", e);
            dto.setConfidence(0);
            dto.setConfidenceLabel("评分异常");
            dto.setConfidenceFactors(factors);
        }
    }
}
