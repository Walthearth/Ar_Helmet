<template>
  <div class="container record-page">

    <div class="stats-summary">
      <div class="stat-card total">
        <div class="stat-label">总巡检项</div>
        <div class="stat-value">{{recodeData.totalCount}}</div>
        <div class="stat-desc">已完成</div>
      </div>
      <div class="stat-card normal">
        <div class="stat-label">正常项</div>
        <div class="stat-value">{{recodeData.normalCount}}</div>
        <div class="stat-desc">{{ normalRate }}%正常率</div>
      </div>
      <div class="stat-card abnormal">
        <div class="stat-label">异常项</div>
        <div class="stat-value">{{recodeData.abnormalCount}}</div>
        <div class="stat-desc">需立即处理</div>
      </div>
      <div class="stat-card confidence-summary">
        <div class="stat-label">平均可信度</div>
        <div class="stat-value">{{ avgConfidence }}%</div>
        <div class="stat-desc">{{ confidenceSummary }}</div>
      </div>
    </div>

    <div class="data—Operations">
      <div class="searchRecodeDateBox">
         <a-space size="middle">
           <a-select
             ref="select"
             v-model:value="selectUserId"
             style="width: 120px"
             @focus="focus"
             placeholder="选择用户"
             @change="handleChangeUser"
             :options="userList"
           >
           </a-select>
           <a-range-picker
             style="width: 400px"
             show-time
             v-model:value="rangePickerValue"
             :placeholder="['开始时间', '结束时间']"
             format="YYYY-MM-DD HH:mm:ss"
             :presets="rangePresets"
             @change="onRangeChange"
           />
           <a-button type="primary" @click="searchRecodeDataList"><SearchOutlined /> 搜索</a-button>
         </a-space>
      </div>

      <div class="button-box">
        <a-button @click="openDownLoadModel" class="out-data" type="primary" ghost> <DownloadOutlined />数据导出</a-button>
      </div>

    </div>
    <div class="inspection-list" >
      <div class="list-header">
        <div>用户信息</div>
        <div>正常数量</div>
        <div>异常数量</div>
        <div>巡检时间</div>
        <div>可信度</div>
      </div>

     <div class="loading-style" v-if="loading">
       <a-spin size="large" tip="数据加载中..."/>
     </div>

      <div v-else class="list-item" v-for="(item,index) in recodeListDate"  :key="index"  @click="getDetailRecode(item.taskDetailList)">
        <div class="user-info">
          <div class="avatar">{{item.userName}}</div>
          <div class="user-details">
            <div class="username">{{item.userName}}</div>
            <div class="department">巡检技术员</div>
          </div>
        </div>
        <div class="count normal-count">{{item.normalTaskCount}}</div>
        <div class="count abnormal-count">{{item.abnormalTaskCount}}</div>
        <div class="time">
          <span class="status-indicator status-normal"></span>
          {{item.taskDetailList[0].createTime}}
        </div>
        <div class="confidence-cell">
          <a-tooltip :title="getConfidenceTooltip(item)">
            <span :class="['confidence-badge', getConfidenceClass(item.confidence)]">
              {{ item.confidence ?? '-' }}
            </span>
          </a-tooltip>
        </div>
      </div>
    </div>
   <!-- 导出信息收集模块-->
    <a-modal v-model:open="outMessageModel"
             title="导出数据信息"
             okText="导出数据"
             cancelText="取消"
    @ok="finishDownLoad"
    @cancel="closeDownLoadModel">

      <a-space>
        <a-select
          ref="select"
          v-model:value="selectUserId"
          style="width: 120px"
          @focus="focus"
          placeholder="选择用户"
          @change="handleChangeUser"
          :options="userList"
        >
        </a-select>
      </a-space>
      <div class="cip" style="height: 20px"></div>
      <a-space direction="vertical" :size="12">
        <a-range-picker
          style="width: 400px"
          show-time
          v-model:value="rangePickerValue"
          :placeholder="['开始时间', '结束时间']"
          format="YYYY-MM-DD HH:mm:ss"
          :presets="rangePresets"
          @change="onRangeChange"
        />
      </a-space>
    </a-modal>


  </div>
</template>

<script setup lang="ts">
// @ts-nocheck
//进行列表数据请求
//查询方法
import { exportTaskExcel, selectAllTaskDetailList } from '@/api/renwuguanlijiekou.ts'
import { onMounted, ref, computed } from 'vue'
import { message } from 'ant-design-vue'
import { useRouter } from 'vue-router'
import {DownloadOutlined, SearchOutlined} from '@ant-design/icons-vue';
import { useTaskStore } from '@/stores/taskStore.ts'
import dayjs, { Dayjs } from 'dayjs';
import type { SelectProps } from 'ant-design-vue'
import { getUserList } from '@/api/yonghuguanli.ts'

import { saveAs } from 'file-saver';


onMounted(()=>{
  getRecodeListData()
  getAllUser()
})

const  recodeListDate = ref([])
const  recodeData = ref({})
const loading = ref(false)

const normalRate = computed(() => {
  const total = Number((recodeData.value as any)?.totalCount ?? 0)
  const normal = Number((recodeData.value as any)?.normalCount ?? 0)
  if (!total) return '0.0'
  return (normal / total * 100).toFixed(1)
})

// 计算平均可信度
const avgConfidence = computed(() => {
  const list = (recodeData.value as any)?.inspectionRecordList ?? []
  if (!list.length) return '--'
  const total = list.reduce((sum: number, item: any) => sum + (item.confidence ?? 0), 0)
  return Math.round(total / list.length)
})

// 可信度概要描述
const confidenceSummary = computed(() => {
  const avg = avgConfidence.value
  if (avg === '--') return '暂无数据'
  if (avg >= 80) return '巡检质量可靠'
  if (avg >= 60) return '需关注改进'
  return '巡检质量存疑'
})

// 获取可信度样式类
const getConfidenceClass = (score: number) => {
  if (score == null) return 'confidence-none'
  if (score >= 80) return 'confidence-high'
  if (score >= 60) return 'confidence-mid'
  return 'confidence-low'
}

// 获取可信度浮动提示
const getConfidenceTooltip = (item: any) => {
  const factors = item.confidenceFactors
  if (!factors || !factors.length) return '暂无详细评估'
  return '评估因素:\n' + factors.map((f: string) => '• ' + f).join('\n')
}

const  getRecodeListData = async () => {
  loading.value = true
  try {
    const res  =  await selectAllTaskDetailList(outMessage.value)
    // 如果数据请求成功
    console.log(res)
    if (res.data.code === 200 && res.data.data) {
      recodeData.value = res.data.data
      recodeListDate.value = res.data.data.inspectionRecordList ?? [];
    }else {
      message.error(res.data.message)
    }
  }catch (error) {
    message.error('数据加载错误:', error)
  }finally {
    loading.value = false
  }
}
const taskStore = useTaskStore()
const router = useRouter()
//点击事件，将数据传入到详情页
const getDetailRecode =  (taskDetailList:any) => {
  taskStore.setTaskDetailList(taskDetailList)
  router.push({
    path:'/admin/recordDetail',
  })

}
//数据搜索
const searchRecodeDataList = () => {
    getRecodeListData()
}

//导出数据模块
const outMessageModel = ref<boolean>(false)

//展示模态框
const  openDownLoadModel = ()=>{
  //打开model的时候数据清空
  outMessage.value.userId = null
  outMessage.value.startTime = ''
  outMessage.value.endTime = ''
  // 清空表单控件(id的选择)
  selectUserId.value = undefined  // 清除下拉框选择
  // 清空日期选择器
  rangePickerValue.value = null
  outMessageModel.value = true
}
//关闭模态框
const  closeDownLoadModel = ()=>{
  //打开model的时候数据清空
  outMessage.value.userId = null
  outMessage.value.startTime = ''
  outMessage.value.endTime = ''
  // 清空表单控件(id的选择)
  selectUserId.value = undefined  // 清除下拉框选择
  // 清空日期选择器
  rangePickerValue.value = null
  outMessageModel.value = true

  outMessageModel.value = false
}


//创建数据导出的 信息收集的接口
interface OutMessageModel  {
    userId:number|null,
    startTime:string,
    endTime:string,
}
// 或者使用 ref 包装对象
const outMessage = ref<OutMessageModel>({
  userId: null,
  startTime: '',
  endTime: ''
})

const  selectUserId = ref<number>()
const focus = () => {}
//user选择
const userList = ref<SelectProps['options']>([]);
const getAllUser = async () => {
  loading.value = true
  try {
    const res  =  await getUserList()
    // 如果数据请求成功
    if (res.data.code === 200 && res.data.data) {
      userList.value = res.data.data.map(user => ({
        label:user.userName,
        value:user.id
      }))
    }else {
      message.error(res.data.message)
    }
  }catch (error) {
    message.error('数据加载错误:', error)
  }finally {
    loading.value = false
  }
}
const handleChangeUser = (value: string) => {
  selectUserId.value = value
  outMessage.value.userId = value
};

//日期范围选择器的值
type RangeValue = [Dayjs, Dayjs] | null;
const rangePickerValue = ref<RangeValue>(null)
//用于数据导出日期选择
const onRangeChange = (dates: RangeValue, dateStrings: string[]) => {
  if (dates) {
    outMessage.value.startTime = dateStrings[0];
    outMessage.value.endTime = dateStrings[1];
  } else {
    outMessage.value.startTime = '';
    outMessage.value.endTime = '';
  }
};
const rangePresets = ref([
  { label: '最新7天数据', value: [dayjs().add(-7, 'd'), dayjs()] },
  { label: '最新14天数据', value: [dayjs().add(-14, 'd'), dayjs()] },
  { label: '最新30天数据', value: [dayjs().add(-30, 'd'), dayjs()] },
  { label: '最新90天数据', value: [dayjs().add(-90, 'd'), dayjs()] },
]);


//确认导出按扭
const finishDownLoad = async ()=>{
  loading.value = true
  console.log(outMessage.value)
  try {
    const res  =  await exportTaskExcel(outMessage.value, {
      responseType: 'blob' // 重要：告诉axios接收二进制数据
    })
    // 如果数据请求成功
    console.log("文件数据",res)
    if (res.status === 200 && res.data) {
      // 检查响应类型，确保是 Excel 文件
      const contentType = res.headers['content-type'] || ''
      if (contentType.includes('application/json')) {
        // 如果返回的是 JSON，说明可能是错误信息，需要读取 blob 内容
        const reader = new FileReader()
        reader.onload = () => {
          try {
            const errorData = JSON.parse(reader.result as string)
            message.error(errorData.message || '导出失败')
          } catch{
            message.error('导出失败')
          }
        }
        reader.readAsText(res.data)
      } else {
        // 下载文件
        saveAs(res.data, `巡检记录_${outMessage.value.startTime}-${outMessage.value.endTime}的数据.xlsx`)
        message.success('导出成功')
        closeDownLoadModel()
      }
    }else {
      message.error('导出失败')
    }
  }catch (error) {
    console.error('导出错误:', error)
    message.error('数据加载错误: ' + (error.message || '未知错误'))
  }finally {
    loading.value = false
  }
}




</script>

<style scoped>
.container {
  width: 100%;
  margin: 0 auto;
  overflow-x: hidden;
}


.stats-summary {
  display: flex;
  justify-content: space-between;
  margin-bottom: 30px;
  gap: 20px;
  min-height: 120px;
}

.stat-card {
  flex: 1;
  background: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 4px 6px rgba(0, 0, 0, 0.05);
  text-align: center;
  transition:
    transform 0.3s ease,
    box-shadow 0.3s ease;
}

.stat-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 10px 15px rgba(0, 0, 0, 0.1);
}

.stat-card.total {
  border-top: 4px solid #8b5cf6;
}

.stat-card.normal {
  border-top: 4px solid #3b82f6;
}

.stat-card.abnormal {
  border-top: 4px solid #ef4444;
}

.stat-value {
  font-size: 2.2rem;
  font-weight: 700;
  margin: 10px 0;
}

.stat-label {
  color: #64748b;
  font-size: 0.9rem;
}


.data—Operations{
  width: 100%;
  padding: 10px;
  box-sizing: border-box;
  height: 50px;
  display: flex;
  flex-flow: row nowrap;
  justify-content: space-between;
}



.inspection-list {
  background: white;
  border-radius: 12px;
  min-height: 450px;
  box-shadow: 0 4px 6px rgba(0, 0, 0, 0.05);
  overflow: hidden;
  position: relative;
}

.inspection-list .loading-style{
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
}

.list-header {
  display: grid;
  grid-template-columns: 2fr 0.8fr 0.8fr 1.5fr 0.8fr;
  padding: 18px 24px;
  background: #f1f5f9;
  font-weight: 600;
  color: #475569;
  border-bottom: 1px solid #e2e8f0;
}

.list-item {
  display: grid;
  grid-template-columns: 2fr 0.8fr 0.8fr 1.5fr 0.8fr;
  padding: 20px 24px;
  border-bottom: 1px solid #f1f5f9;
  transition: background-color 0.2s ease;
}

.list-item:hover {
  background-color: #f8fafc;
}

.list-item:last-child {
  border-bottom: none;
}

.user-info {
  display: flex;
  align-items: center;
}

.avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: linear-gradient(135deg, #3b82f6, #8b5cf6);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 600;
  margin-right: 12px;
}

.user-details {
  display: flex;
  flex-direction: column;
}

.username {
  font-weight: 600;
  color: #1e293b;
}

.department {
  font-size: 0.85rem;
  color: #64748b;
}

.count {
  display: flex;
  align-items: center;
  font-weight: 600;
  font-size: 1.1rem;
}

.normal-count {
  color: #3b82f6;
}

.abnormal-count {
  color: #ef4444;
}

.time {
  color: #64748b;
  display: flex;
  align-items: center;
}

.status-indicator {
  display: inline-block;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  margin-right: 8px;
}

.status-normal {
  background-color: #10b981;
}

.status-warning {
  background-color: #f59e0b;
}

.status-critical {
  background-color: #ef4444;
}

/* 可信度样式 */
.stat-card.confidence-summary {
  border-top: 4px solid #10b981;
}

.confidence-cell {
  display: flex;
  align-items: center;
}

.confidence-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 20px;
  font-weight: 700;
  font-size: 0.95rem;
  min-width: 40px;
  text-align: center;
}

.confidence-high {
  background: #d1fae5;
  color: #065f46;
}

.confidence-mid {
  background: #fef3c7;
  color: #92400e;
}

.confidence-low {
  background: #fee2e2;
  color: #991b1b;
}

.confidence-none {
  background: #f1f5f9;
  color: #94a3b8;
}

@media (max-width: 768px) {
  .stats-summary {
    flex-direction: column;
  }

  .list-header,
  .list-item {
    grid-template-columns: 1fr;
    gap: 10px;
  }

  .list-header {
    display: none;
  }
}
</style>
