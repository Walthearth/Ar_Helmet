import { defineStore } from 'pinia'
import { ref } from 'vue'
export const useTaskStore = defineStore('taskStore', () => {

    const taskDetailList = ref([])

    const setTaskDetailList = (data: any) => {
      taskDetailList.value = data
    }

    const clearTaskDetailList = () => {
      taskDetailList.value = []
    }


    // 更新单个任务详情项
    const updateTaskDetailItem = (updatedItem: any) => {
      //防御性编程：校验taskDetailList是否为空，为null 以及校验taskDetailList是否为数组
      if (!taskDetailList.value || !Array.isArray(taskDetailList.value)) {
        return
      }
      // 根据不同的 ID 类型找到对应的项并更新
      const index = taskDetailList.value.findIndex((item: any) => {
        if (updatedItem.cabinetId && item.cabinetId === updatedItem.cabinetId) return true
        if (updatedItem.electricId && item.electricId === updatedItem.electricId) return true
        if (updatedItem.hostId && item.hostId === updatedItem.hostId) return true
        if (updatedItem.networkId && item.networkId === updatedItem.networkId) return true
        if (updatedItem.experimentId && item.experimentId === updatedItem.experimentId) return true
        return false
      })
      if (index !== -1) {
        // 合并更新后的数据
        taskDetailList.value[index] = { ...taskDetailList.value[index], ...updatedItem }
      }
    }

  return {
      taskDetailList,
      clearTaskDetailList,
      setTaskDetailList,
      updateTaskDetailItem,
  };
});
