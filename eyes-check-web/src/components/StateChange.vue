<template>
  <a-modal v-model:open="isShowChange" title="判断数据更新" @ok="handleSubmit" @cancel="handleCancel">
    <div v-for="(value, key) in processedData" :key="key">
      <div style="margin-bottom: 8px; font-weight: 500; color: #262626;">
        {{ formatTitle(key) }}：
      </div>
      <a-radio-group
        v-model:value="answers[key]"
        @change="handleChange(key, $event)"
        style="margin-bottom: 16px;"
      >
        <a-radio :style="radioStyle" :value="1">正常</a-radio>
        <a-radio :style="radioStyle" :value="0">异常</a-radio>
      </a-radio-group>
    </div>

    <div style="margin-top: 8px; font-weight: 500; color: #262626; margin-bottom: 8px;">
      备注：
    </div>
    <a-textarea
      v-model:value="remark"
      placeholder="请输入备注信息，如无可不填"
      :auto-size="{ minRows: 3, maxRows: 6 }"
      allow-clear
    />
  </a-modal>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { updateNetwork } from '@/api/wangluoshebaojianxiurenwujiekou.ts'
import { updateHost } from '@/api/liekongzhujijianxiurenwujiekou.ts'
import { updateExperiment } from '@/api/xitongshiyanrenwujiekou.ts'
import { updateElectric } from '@/api/diyuanshebaojianxiurenwujiekou.ts'
import { updateCabinet } from '@/api/jiguiwaiguanjiancharenwujiekou.ts'
import { useTaskStore } from '@/stores/taskStore.ts'
//获取外界接收的数据
interface Props {
  isShowChange?: boolean;
  cabinet?:API.Cabinet | undefined;
  electric?:API.Electric | undefined;
  host?:API.Host | undefined;
  network?:API.Network | undefined;
  experiment?:API.Experiment | undefined;
}

const  props = withDefaults(defineProps<Props>(), {
    isShowChange: false,
})


//对v-model事件进行事件定义(给父组件中使用的)
const emit = defineEmits<{
  'update:isShowChange': [isShowChange: boolean]
  'submit': [answers: Record<string, number>]
}>()

//复制参数副本，使用计算属性复制(数据来源props)（触发源头）
const isShowChange = computed({
  //父组件传入数据时触发
  get: () => props.isShowChange,
  //子组件更新数据时触发（调用事件会通知父组件）
  set:(value)=> emit('update:isShowChange', value)
})
// 监听模态框打开，确保数据被处理
watch(() => props.isShowChange, (isOpen) => {
  if (isOpen) {
    // 当模态框打开时，重新处理数据
    const data = props.cabinet || props.electric || props.host || props.network || props.experiment
    if (data) {
      handleDataChange(data)
      remark.value = (data as any).remark || ''
    }
  }
})
//类型守卫函数
// 类型守卫函数
function isCabinet(data: any): data is API.Cabinet {
  return data && typeof data === 'object' && 'cabinetId' in data
}
function isElectric(data: any): data is API.Electric {
  return data && typeof data === 'object' && 'electricId' in data
}
function isHost(data: any): data is API.Host {
  return data && typeof data === 'object' && 'hostId' in data
}
function isNetwork(data: any): data is API.Network {
  return data && typeof data === 'object' && 'networkId' in data
}
function isExperiment(data: any): data is API.Experiment {
  return data && typeof data === 'object' && 'experimentId' in data
}

//保存原始数据
const olderData = ref<any>({})
// 响应式变量存储处理后的数据
const processedData = ref<Record<string, number>>({})
// 存储用户选择的答案
const answers = ref<Record<string, number>>({})
const remark = ref('')
// 当前数据类型
const currentDataType = ref<'cabinet' | 'electric' | 'host' | 'network' | 'experiment' | null>(null)
// 获取 taskStore
const taskStore = useTaskStore()
// 数据处理函数
function handleDataChange(newData: API.Cabinet|API.Electric|API.Host|API.Network|API.Experiment) {
  if (newData) {
    // 在这里处理传入的数据
    olderData.value = newData
    // 更新当前数据类型
    if (isCabinet(newData)) {
      currentDataType.value = 'cabinet'
    } else if (isElectric(newData)) {
      currentDataType.value = 'electric'
    } else if (isHost(newData)) {
      currentDataType.value = 'host'
    } else if (isNetwork(newData)) {
      currentDataType.value = 'network'
    } else if (isExperiment(newData)) {
      currentDataType.value = 'experiment'
    }
    processedData.value = processData(newData);
  }
}

// 监听所有可能传入的对象
watch(() => props.cabinet, handleDataChange, { immediate: true });
watch(() => props.electric, handleDataChange, { immediate: true });
watch(() => props.host, handleDataChange, { immediate: true });
watch(() => props.network, handleDataChange, { immediate: true });
watch(() => props.experiment, handleDataChange, { immediate: true });

// 监听processedData变化，初始化answers
watch(processedData, (newData) => {
  if (newData && Object.keys(newData).length > 0) {
    initializeAnswers(newData)
  }
}, { deep: true })



// 示例数据处理函数
function processData(data: API.Cabinet|API.Electric|API.Host|API.Network|API.Experiment) {
  // 根据你的业务逻辑处理数据
  const cabinetResult: WEBAPI.CabinetResult = {
    fanCabinet:0,
    nameplate: 0,
    deviceConnection: 0,
    cabinetDoorPanel:0,
    cableFastening:0,
    groundingUnit:0,
  }
  const electricResult: WEBAPI.ElectricResult ={
    electricPlug: 0,
    voltageValue: 0,
    overheatingPhenomenon: 0,
    electricFan: 0,
  }
  const hostResult: WEBAPI.HostResult={
    hostLight:0,
    maintenanceSoftware:0,
    fiberCommunicationStatus: 0,
    networkCommunicationStatus: 0,
    securityCommunicationStatus: 0,
    responderCommunicationStatus: 0
  }
  const networkResult: WEBAPI.NetWorkResult ={
    switchLight:0 ,
    indicatorLight:0 ,
    opticalPort: 0,
    electricalLight:0 ,
    wiring:0 ,
  }
  const experimentResult: WEBAPI.ExperimentResult ={
    preparationStatus: 0,
    counterLabel: 0,
    automaticSwitching: 0,
    equipmentDiagram: 0,
    deviceConnection: 0,
    alarmWindow: 0,
  }

  if (isCabinet(data)) {
    cabinetResult.fanCabinet = data.fanCabinet
    cabinetResult.nameplate = data.nameplate
    cabinetResult.deviceConnection = data.deviceConnection
    cabinetResult.cabinetDoorPanel =data.cabinetDoorPanel
    cabinetResult.cableFastening =data.cableFastening
    cabinetResult.groundingUnit =data.groundingUnit
    return cabinetResult
  }
  else if (isElectric(data)) {
    electricResult.electricPlug = data.electricPlug
    electricResult.voltageValue =data.voltageValue
    electricResult.overheatingPhenomenon = data.overheatingPhenomenon
    electricResult.electricFan =data.electricFan
    return electricResult
  }
  else if (isHost(data)) {
    hostResult.hostLight = data.hostLight
    hostResult.maintenanceSoftware = data.maintenanceSoftware
    hostResult.fiberCommunicationStatus=data.fiberCommunicationStatus
    hostResult.networkCommunicationStatus=data.networkCommunicationStatus
    hostResult.securityCommunicationStatus=data.securityCommunicationStatus
    hostResult.responderCommunicationStatus=data.responderCommunicationStatus
    return hostResult
  }
  else if (isNetwork(data)) {
    networkResult.switchLight = data.switchLight
    networkResult.indicatorLight =data.indicatorLight
    networkResult.opticalPort =data.opticalPort
    networkResult.electricalLight=data.electricalLight
    networkResult.wiring =data.wiring
    return networkResult
  }

  else if (isExperiment(data)) {
    experimentResult.preparationStatus = data.preparationStatus
    experimentResult.counterLabel=data.counterLabel
    experimentResult.automaticSwitching=data.automaticSwitching
    experimentResult.equipmentDiagram=data.equipmentDiagram
    experimentResult.deviceConnection=data.deviceConnection
    experimentResult.alarmWindow=data.alarmWindow
    return experimentResult
  }
}

// 初始化answers，将processedData的值反向设置（0->1, 1->0）
function initializeAnswers(data: Record<string, number>) {
  const newAnswers: Record<string, number> = {}
  Object.keys(data).forEach(key => {
    newAnswers[key] = data[key] // 直接使用原值
  })
  answers.value = newAnswers
  console.log('Initialized answers:', answers.value)
}

// 处理radio变化
function handleChange(key: string, event: any) {
  const value = event.target.value
  answers.value[key] = value
  console.log(`Changed ${key} to ${value}`)
}

// 格式化标题（将驼峰转换为中文）
function formatTitle(key: string): string {
  // 处理相同的 key 在不同类型中对应不同标题的情况
  if (key === 'deviceConnection' && currentDataType.value) {
    if (currentDataType.value === 'cabinet') {
      return '设备安装接线是否牢固'
    } else if (currentDataType.value === 'experiment') {
      return '检查设备之间连接线状态'
    }
  }

  const titleMap: Record<string, string> = {
    // Cabinet
    fanCabinet: '外观清洁，风扇，机柜通风是否正常',
    nameplate: '各铭牌是否完整清晰',
    cabinetDoorPanel: '机柜门档板有无破损',
    cableFastening: '电源适配器及线缆，电缆，接地线，通信线缆输入输出线缆的连接是否正常',
    groundingUnit: '系统防雷单元是否正常',

    // Electric
    electricPlug: '电源端子排设备，电源插头是否正常',
    voltageValue: '测量电源电压值是否正常',
    overheatingPhenomenon: '查看电源工作有无过热现象',
    electricFan: '是否检查电源模块的风扇，并除尘',

    // Host
    hostLight:'检查看列控中心主机单元，输入输出接口，通信接口单元，维修机，LEU等指示灯显示是否正常',
    maintenanceSoftware: '维修机检测',
    fiberCommunicationStatus: '列控中心主机，维修机，输入输出接口单元的光纤通信状态是否正常',
    networkCommunicationStatus: '列控中心与CTC自律机串口通信，维修机与集中检测，ZWP2000和维修机的网口通信状态是否正常',
    securityCommunicationStatus: '列控中心与联锁，与邻站列控，通过安全数据网的通信状态是否正常',
    responderCommunicationStatus: '列控中心与LEU有源应答器的通信状态是否正常',

    // Network
    switchLight: '安全数据网交换机设备状态是否正常',
    indicatorLight: '两路电源指示灯是否正常',
    opticalPort: '光口指示灯是否正常',
    electricalLight: '电口指示灯是否正常',
    wiring: '配线是否正常',
    // Experiment
    preparationStatus: '列控中心主机A、B机重启，倒机，双套冗余试验，并记录主设备状态',
    counterLabel: 'LEU报文测试，核对计数器值，与维护机核对应答器编号一致，在分线盘有源应答器接线位置处进行应答机名称标记核对',
    automaticSwitching: 'LEU冗余切换实验，切断其中一个LEU电源，检查LEU的输出自动倒换是否正常',
    equipmentDiagram: '检查系统图形中设备的图示状态',
    alarmWindow: '检查报警事实窗信息是否正常',
  }

  return titleMap[key] || key
}
//确认提交
const handleSubmit=async ()=>{
  console.log('提交的答案:', answers.value)
// 验证是否所有选项都已选择
  const hasUnanswered = Object.values(answers.value).some(value => value === undefined || value === null)
  if (hasUnanswered) {
    message.warning('请完成所有问题的选择')
    return
  }
// 发送到父组件
  emit('submit', answers.value)
//直接进行数据的提交。
  Object.assign(olderData.value, answers.value, {
    remark: remark.value?.trim() || '无',
  })
  //todo进行数据请求。
  console.log("最终收集的数据",olderData.value)
  const success = await updateData(olderData.value)
  // 只有在更新成功后才关闭模态框
  if (success) {
    isShowChange.value = false
  }
}

//数据请求函数
const updateData = async (value): Promise<boolean> => {
  try {
    let res:any
    if ("networkId" in value){
     res = await updateNetwork(value)
   }else if ("hostId" in value){
     res = await updateHost(value)
   }else if ("experimentId" in value){
     res = await updateExperiment(value)
   }else if ("electricId" in value){
     res = await updateElectric(value)
   }else if ("cabinetId" in value){
     res = await updateCabinet(value)
   }
    // 如果数据请求成功
    if (res.data.code === 200) {
      message.success("数据更新成功")
      // 同步更新 pinia store 中的数据
      taskStore.updateTaskDetailItem(value)
      return true
    }else {
      message.error(res?.data.message)
      return false
    }
  }catch (error) {
    message.error('数据更新失败:', error)
    return false
  }
}

//取消提交
const handleCancel = ()=>{
  isShowChange.value = false
  remark.value = ''
}
//单选框的样式
const radioStyle = reactive({
  display: 'flex',
  height: '30px',
  lineHeight: '30px',
});

</script>

<style scoped>

</style>
