<template>
  <div class="dashboard-container">
    <header class="dashboard-header">
      <h1>AR列控巡检数据中心</h1>
      <div class="header-decoration"></div>
    </header>

    <div class="chart-grid">
      <div class="chart-card">
        <div class="card-corner corner-tl"></div>
        <div class="card-corner corner-br"></div>
        <v-chart class="chart" :option="normalOption" autoresize />
      </div>

      <div class="chart-card">
        <div class="card-corner corner-tl"></div>
        <div class="card-corner corner-br"></div>
        <v-chart class="chart" :option="totalOption" autoresize />
      </div>

      <div class="chart-card">
        <div class="card-corner corner-tl"></div>
        <div class="card-corner corner-br"></div>
        <v-chart class="chart" :option="abnormalOption" autoresize />
      </div>

      <div class="chart-card full-width">
        <div class="card-corner corner-tl"></div>
        <div class="card-corner corner-br"></div>
        <v-chart class="chart" :option="compareOption" autoresize />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, reactive } from 'vue'
import { use } from 'echarts/core';
import { CanvasRenderer } from 'echarts/renderers';
import { PieChart, BarChart } from 'echarts/charts';
import {
  TitleComponent,
  TooltipComponent,
  LegendComponent,
  GridComponent
} from 'echarts/components';
import VChart, { THEME_KEY } from 'vue-echarts';
import * as echarts from 'echarts/core';
import {
  selectAllTaskAbnormalCount,
  selectAllTaskNormalCount,
  selectTotalCount,
} from '@/api/renwuguanlijiekou.js'
import { message } from 'ant-design-vue' // 用于 graphic 渐变

// 1. 注册 ECharts 组件
use([
  CanvasRenderer,
  PieChart,
  BarChart,
  TitleComponent,
  TooltipComponent,
  LegendComponent,
  GridComponent
]);

// 2. 定义数据源
const categories = ['机柜', '电力', '主机', '网络', '实验'];

interface NormalCountData {
  cabinetNormalCount: number;
  electricNormalCount: number;
  hostNormalCount: number;
  networkNormalCount: number;
  experimentNormalCount: number;
}

interface AbnormalCountData {
  cabinetAbnormalCount: number;
  electricAbnormalCount: number;
  hostAbnormalCount: number;
  networkAbnormalCount: number;
  experimentAbnormalCount: number;
}

interface TotalCountData {
  totalNormalCount: number;
  totalAbnormalCount: number;
}

const dataNormalRaw = ref<NormalCountData>({
  "cabinetNormalCount": 0,
  "electricNormalCount": 0,
  "hostNormalCount": 0,
  "networkNormalCount": 0,
  "experimentNormalCount": 0
})

const dataAbnormalRaw = ref<AbnormalCountData>({
  "cabinetAbnormalCount": 0,
  "electricAbnormalCount": 0,
  "hostAbnormalCount": 0,
  "networkAbnormalCount": 0,
  "experimentAbnormalCount": 0
})

const dataTotalRaw = ref<TotalCountData>({
  "totalNormalCount": 0,
  "totalAbnormalCount": 0
})

// 添加加载状态
const loading = reactive({
  normal: false,
  abnormal: false,
  total: false
})
const error = ref(null)

onMounted(async () => {
  try {
    // 并行加载所有数据
    await Promise.all([
      getDataNormal(),
      getDataAbnormal(),
      getTotalData()
    ])
    console.log('所有数据加载完成')
  } catch (err) {
    error.value = err.message || '数据加载失败'
    message.error(`数据加载失败: ${error.value}`)
  }
})


//获取正常数据
const getDataNormal = async () => {
  loading.normal = true
  try {
    const res  =  await selectAllTaskNormalCount()
    if (res.data.code === 200 && res.data.data) {
      dataNormalRaw.value = res.data.data as NormalCountData;
      console.log("我是正常数据",dataNormalRaw.value)
    }else {
      message.error(res.data.message)
    }
  }catch (err) {
    console.error('获取正常数据失败:', err)
    message.error(`获取正常数据失败: ${err.message}`)
    // 保持初始数据或设置默认值
  } finally {
    loading.normal = false
  }
}


//获取异常数据
const getDataAbnormal = async () => {
  loading.abnormal = true
  try {
    const res  =  await selectAllTaskAbnormalCount()
    if (res.data.code === 200 && res.data.data) {
      dataAbnormalRaw.value = res.data.data as AbnormalCountData;
      console.log("我是异常数据",dataAbnormalRaw.value)
    }else {
      message.error(res.data.message)
    }
  } catch (err) {
    console.error('获取异常数据失败:', err)
    message.error(`获取异常数据失败: ${err.message}`)
  } finally {
    loading.abnormal = false
  }


}
//获取总数据
const getTotalData = async () => {
  loading.total = true
  try {
    const res  =  await selectTotalCount()
    if (res.data.code === 200 && res.data.data) {
      dataTotalRaw.value = res.data.data as TotalCountData;
      console.log("我是总数据",dataTotalRaw.value)
    }else {
      message.error(res.data.message)
    }
  }catch (err) {
    console.error('获取总数据失败:', err)
    message.error(`获取总数据失败: ${err.message}`)
  } finally {
    loading.total = false
  }
}

// 数据转换处理
const dataNormalArr = computed(() => {
  const data = dataNormalRaw.value;
  return [
    data.cabinetNormalCount || 0,
    data.electricNormalCount || 0,
    data.hostNormalCount || 0,
    data.networkNormalCount || 0,
    data.experimentNormalCount || 0
  ];
});

const dataAbnormalArr = computed(() => {
  const data = dataAbnormalRaw.value;
  return [
    data.cabinetAbnormalCount || 0,
    data.electricAbnormalCount || 0,
    data.hostAbnormalCount || 0,
    data.networkAbnormalCount || 0,
    data.experimentAbnormalCount || 0
  ];
});

// 3. 配置项构建
// 通用颜色变量
const colorCyan = '#00f2ff';
const colorPurple = '#bd34fe';
const textColor = '#bce2e8';

// --- 图表 1: 正常分布 (玫瑰图) ---
const normalOption = computed(() => ({
  backgroundColor: 'transparent',
  title: { text: '正常设备分布', left: 'center', textStyle: { color: '#fff' } },
  tooltip: { trigger: 'item' },
  legend: { bottom: '0%', textStyle: { color: textColor }, icon: 'circle' },
  series: [
    {
      name: '正常数量',
      type: 'pie',
      radius: [20, 80],
      center: ['50%', '55%'],
      roseType: 'area',
      itemStyle: {
        borderRadius: 5,
        shadowBlur: 10,
        shadowColor: 'rgba(0, 242, 255, 0.5)'
      },
      // 蓝色系调色盘
      color: ['#00f2ff', '#00c2ff', '#0091ff', '#366efd', '#5e5ce6'],
      data: categories.map((name, i) => ({ value: dataNormalArr.value[i], name }))
    }
  ]
}));

// --- 图表 2: 总量概览 (环形图) ---
const totalOption = computed(() => ({
  backgroundColor: 'transparent',
  title: {
    text: `{num|${dataTotalRaw.value.totalNormalCount + dataTotalRaw.value.totalAbnormalCount}}\n{desc|总巡检数}`,
    left: 'center',
    top: 'center',
    textStyle: {
      rich: {
        num: { color: '#fff', fontSize: 28, fontWeight: 'bold', padding: [0, 0, 5, 0] },
        desc: { color: textColor, fontSize: 14 }
      }
    }
  },
  tooltip: { trigger: 'item' },
  series: [
    {
      name: '巡检状态',
      type: 'pie',
      radius: ['60%', '75%'],
      label: { show: false },
      data: [
        {
          value: dataTotalRaw.value.totalNormalCount,
          name: '正常',
          itemStyle: { color: colorCyan, shadowBlur: 15, shadowColor: colorCyan }
        },
        {
          value: dataTotalRaw.value.totalAbnormalCount,
          name: '异常',
          itemStyle: { color: colorPurple, shadowBlur: 15, shadowColor: colorPurple }
        }
      ]
    }
  ]
}));

// --- 图表 3: 异常分布 (横向柱状图) ---
const abnormalOption = computed(() => ({
  backgroundColor: 'transparent',
  title: { text: '异常设备分布', left: 'center', textStyle: { color: '#fff' } },
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { top: '15%', bottom: '5%', left: '3%', right: '8%', containLabel: true },
  xAxis: {
    type: 'value',
    splitLine: { lineStyle: { color: 'rgba(255,255,255,0.1)' } },
    axisLabel: { color: textColor }
  },
  yAxis: {
    type: 'category',
    data: categories,
    axisLine: { show: false },
    axisTick: { show: false },
    axisLabel: { color: textColor }
  },
  series: [
    {
      name: '异常数量',
      type: 'bar',
      data: dataAbnormalArr.value,
      barWidth: '50%',
      itemStyle: {
        color: new echarts.graphic.LinearGradient(1, 0, 0, 0, [
          { offset: 0, color: colorPurple },
          { offset: 1, color: '#41295a' }
        ]),
        borderRadius: [0, 10, 10, 0]
      }
    }
  ]
}));

// --- 图表 4: 综合对比 (分组柱状图) ---
const compareOption = computed(() => ({
  backgroundColor: 'transparent',
  title: { text: '全类目状态对比', left: '20', top: '10', textStyle: { color: '#fff' } },
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  legend: { right: '20', top: '10', textStyle: { color: textColor } },
  grid: { top: '25%', bottom: '10%', left: '3%', right: '3%', containLabel: true },
  xAxis: {
    type: 'category',
    data: categories,
    axisLine: { lineStyle: { color: colorCyan } },
    axisLabel: { color: textColor, fontSize: 14, margin: 15 }
  },
  yAxis: {
    type: 'value',
    splitLine: { lineStyle: { type: 'dashed', color: 'rgba(255,255,255,0.1)' } },
    axisLabel: { color: textColor }
  },
  series: [
    {
      name: '正常',
      type: 'bar',
      data: dataNormalArr.value,
      barWidth: '15%',
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: colorCyan },
          { offset: 1, color: 'rgba(0, 242, 255, 0.01)' }
        ]),
        borderRadius: [4, 4, 0, 0]
      }
    },
    {
      name: '异常',
      type: 'bar',
      data: dataAbnormalArr.value,
      barWidth: '15%',
      barGap: '50%',
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: colorPurple },
          { offset: 1, color: 'rgba(189, 52, 254, 0.01)' }
        ]),
        borderRadius: [4, 4, 0, 0]
      }
    }
  ]
}));
</script>

<style scoped>
/* 容器样式：科技黑背景 */
.dashboard-container {
  width: 100%;
  height: 100vh; /* 全屏 */
  background-color: #050d19;
  background-image: radial-gradient(circle at 50% 50%, #0b1a3a 0%, #050d19 100%);
  color: #fff;
  display: flex;
  flex-direction: column;
  padding: 20px;
  box-sizing: border-box;
  overflow: hidden;
}

/* 标题栏 */
.dashboard-header {
  text-align: center;
  margin-bottom: 20px;
  position: relative;
}
.dashboard-header h1 {
  margin: 0;
  font-size: 28px;
  color: #00f2ff;
  letter-spacing: 3px;
  text-shadow: 0 0 10px rgba(0, 242, 255, 0.6);
  font-family: 'Microsoft YaHei', sans-serif;
}
.header-decoration {
  height: 1px;
  background: linear-gradient(90deg, transparent, #00f2ff, transparent);
  margin-top: 10px;
}

/* 栅格布局 */
.chart-grid {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  grid-template-rows: 45% 1fr;
  gap: 20px;
  flex: 1;
  min-height: 0; /* 防止溢出 */
}

/* 图表卡片 */
.chart-card {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(64, 158, 255, 0.15);
  position: relative;
  padding: 10px;
  display: flex;
  flex-direction: column;
}

.full-width {
  grid-column: 1 / -1; /* 跨越所有列 */
}

/* 图表组件撑满容器 */
.chart {
  width: 100%;
  height: 100%;
  flex: 1;
}

/* 装饰性角标 (增加科技感) */
.card-corner {
  position: absolute;
  width: 10px;
  height: 10px;
  border-color: #00f2ff;
  border-style: solid;
}
.corner-tl {
  top: -1px; left: -1px;
  border-width: 2px 0 0 2px;
}
.corner-br {
  bottom: -1px; right: -1px;
  border-width: 0 2px 2px 0;
  border-color: #bd34fe;
}
</style>
