<template>
  <div class="app-container">
    <!-- 流程展示区域 -->
    <div class="process-container">
      <!-- 任务类型切换按钮 -->
      <div class="process-header">
        <div
          class="task-selector"
          :class="{ 'centralized-active': selectedTask === 'centralized' }"
        >
          <button
            class="task-btn"
            :class="{ active: selectedTask === 'daily' }"
            @click="selectTask('daily')"
          >
            <i class="fas fa-calendar-day"></i> 日常巡检任务
          </button>
          <button
            class="task-btn"
            :class="{ active: selectedTask === 'centralized' }"
            @click="selectTask('centralized')"
          >
            <i class="fas fa-tools"></i> 集中检修任务
          </button>
        </div>
      </div>

      <div class="steps-container">
        <div v-if="currentData.length > 0">
          <div class="step-card">
            <button class="edit-btn" @click="openEditModal(currentStep)">
              <i class="fas fa-edit"></i> 编辑
            </button>

            <div class="step-header">
              <div class="step-number">{{ currentStep.step }}</div>
              <div class="step-name">{{ currentStep.stepName }}</div>
            </div>

            <div class="step-content">
              {{ currentStep.content }}
            </div>

            <div class="step-detail">
              <div class="detail-label"><i class="fas fa-vr-cardboard"></i> AR引导</div>
              <div class="detail-content">{{ currentStep.arGuidance }}</div>
            </div>

            <div class="step-detail">
              <div class="detail-label"><i class="fas fa-check-circle"></i> 识别判据</div>
              <div class="detail-content">{{ currentStep.judgement }}</div>
            </div>

            <div class="step-detail">
              <div class="detail-label"><i class="fas fa-camera"></i> 取证要求</div>
              <div class="detail-content">{{ currentStep.evidence }}</div>
              <div class="detail-image">
                <a-card :hoverable="false" style="width: 100%">
                  <!-- 空状态提示 -->
                  <div v-if="currentStep.photoUrlList === null" class="empty-state">
                    <a-empty description="暂无图片" />
                  </div>

                  <a-flex v-else horizontal gap="middle">
                    <div class="imageBox"  v-for="(item, index) in currentStep.photoUrlList">
                      <a-image
                        :key="index"
                        :width="200"
                        :src="localPhotoSrc(item)"
                      />
                      <DeleteFilled class="delete-btn-icon" @click="deleteImage(currentStep.step as number,index)"/>
                    </div>
                  </a-flex>
                </a-card>
              </div>
            </div>

            <div class="navigation">
              <button class="nav-btn" @click="prevStep" :disabled="currentStepIndex === 0">
                <i class="fas fa-arrow-left"></i> 上一步
              </button>
              <button
                class="nav-btn"
                @click="nextStep"
                :disabled="currentStepIndex === currentData.length - 1"
              >
                下一步 <i class="fas fa-arrow-right"></i>
              </button>
            </div>
          </div>
        </div>

        <div v-else class="empty-state">
          <i class="fas fa-clipboard-list"></i>
          <p>暂无任务数据</p>
        </div>
      </div>
    </div>
  </div>

  <!-- 编辑模态框 -->
  <div class="modal-overlay" v-if="showEditModal" @click.self="closeEditModal">
    <div class="modal-content">
      <div class="modal-header">
        <h2 class="modal-title">编辑步骤信息</h2>
        <button class="close-btn" @click="closeEditModal">
          <i class="fas fa-times"></i>
        </button>
      </div>

      <div class="form-group">
        <label class="form-label">步骤名称</label>
        <input type="text" class="form-input" v-model="editingStep.stepName" />
      </div>

      <div class="form-group">
        <label class="form-label">步骤内容</label>
        <textarea class="form-textarea" v-model="editingStep.content"></textarea>
      </div>

      <div class="form-group">
        <label class="form-label">AR引导</label>
        <textarea class="form-textarea" v-model="editingStep.arGuidance"></textarea>
      </div>

      <div class="form-group">
        <label class="form-label">识别判据</label>
        <textarea class="form-textarea" v-model="editingStep.judgement"></textarea>
      </div>

      <div class="form-group">
        <label class="form-label">取证要求</label>
        <textarea class="form-textarea" v-model="editingStep.evidence"></textarea>
      </div>

      <div class="form-group">
        <label class="form-label">图片上传</label>
        <PictureUpload :on-success="getSuccessMessage" />
      </div>

      <div class="modal-actions">
        <button class="cancel-btn" @click="closeEditModal">取消</button>
        <button class="save-btn" @click="saveStep">保存更改</button>
      </div>
    </div>
  </div>


<!--  //模态框（确认删除）-->
  <a-modal v-model:open="open" okText="确认" cancelText="取消"  title="提示" @ok="handleDeleteOk">
    <p>确定是否删除该图片？</p>
  </a-modal>

</template>

<script setup lang="ts">
//@ts-nocheck
import { computed, onMounted, ref } from 'vue'
import { message } from 'ant-design-vue'
import {DeleteFilled} from '@ant-design/icons-vue';
import {
  deleteGuidelinesPhoto,
  listDailyInspectionJudgment,
  updateDailyInspectionJudgment
} from '@/api/richangxunjianzhidaoshujiekou.ts'
import {
  deleteGuidelinesPhoto1,
  listCentralizedMaintenanceGuidelines,
  updateCentralizedMaintenanceGuidelines
} from '@/api/jizhongjianxiuzhidaoshujiekou.ts'
import PictureUpload from '@/components/upload/PictureUpload.vue'
import { localPhotoSrc } from '@/utils/localPhotoSrc'

// 任务类型选择
const selectedTask = ref<'daily' | 'centralized'>('daily')

//日常巡检任务
const dailyData = ref<API.Inspection[]>([])

//集中检修数据列表
const centralizedData = ref<API.Inspection[]>([])

onMounted(() => {
  getDailyData()
  getCentralizedData()
})

//获取日常检修数据列表
const getDailyData = async () => {
  const res = await listDailyInspectionJudgment()
  if (res.data.code === 200 && res.data.data) {
    dailyData.value = res.data.data ?? []
  } else {
    message.error(res.data.message)
  }
}

//获取集中检修数据列表
const getCentralizedData = async () => {
  const res = await listCentralizedMaintenanceGuidelines()
  if (res.data.code === 200 && res.data.data) {
    centralizedData.value = res.data.data ?? []
  } else {
    message.error(res.data.message)
  }
}

// 当前步骤索引
const currentStepIndex = ref(0)

// 编辑相关状态
const showEditModal = ref(false)
const editingStep = ref<Partial<API.Inspection>>({})
const editingStepIndex = ref(-1)

// 计算属性：当前选中的任务数据
const currentData = computed(() => {
  return selectedTask.value === 'daily' ? dailyData.value : centralizedData.value
})

// 计算属性：当前步骤
const currentStep = computed(() => {
  return currentData.value[currentStepIndex.value] || ({} as API.Inspection)
})

// 选择任务类型
const selectTask = (type: 'daily' | 'centralized') => {
  selectedTask.value = type
  currentStepIndex.value = 0
}

// 上一步
const prevStep = () => {
  if (currentStepIndex.value > 0) {
    currentStepIndex.value--
  }
}

// 下一步
const nextStep = () => {
  if (currentStepIndex.value < currentData.value.length - 1) {
    currentStepIndex.value++
  }
}

// 打开编辑模态框
const openEditModal = (step: API.Inspection) => {
  editingStep.value = { ...step }
  editingStepIndex.value = currentStepIndex.value
  showEditModal.value = true
}

// 关闭编辑模态框
const closeEditModal = () => {
  showEditModal.value = false
  editingStep.value = {}
  editingStepIndex.value = -1
}

const open = ref<boolean>(false);
const nowStep =ref<number>(0)
const nowIndex =ref<number>(0)
//删除图标
const deleteImage = (step:number,index:number)=>{
  //点击删除图标：将模块框打开
  open.value = true
  nowStep.value = step
  nowIndex.value = index
}


const loading = ref<boolean>(false);
const handleDeleteOk =async ()=>{
   loading.value = true
   try {
     let res: any = null // 改用 let 声明
     if(selectedTask.value === 'daily'){
         res = await deleteGuidelinesPhoto({
         step:nowStep.value,
         photoIndex:nowIndex.value+1,
       })
     }else {
       res = await deleteGuidelinesPhoto1({
         step:nowStep.value,
         photoIndex:nowIndex.value+1,
       })
     }
     console.log(res)
     if (res.data.code === 200) {
       message.success("数据删除成功")
       //刷新数据
       if(selectedTask.value === 'daily'){
         await  getDailyData()
       }else {
         await getCentralizedData()
       }

     }else {
       message.error("数据删除失败")
     }
   }catch(err){
     console.error('删除图片失败:', err)
     message.error("删除请求失败")
   }finally{
     open.value = false
     loading.value = false
   }
}


const getSuccessMessage = (value: string) => {
  //当成功获取到图片时候
  if (value) {
    //将图片的信息保存到editingStep中
    const oldPhotoList = editingStep.value.photoUrlList
    oldPhotoList?.push(value)
    editingStep.value.photoUrl = oldPhotoList?.join()
  } else {
    message.error('图片上传失败')
  }
}

// 保存步骤更改
const saveStep = async () => {
  if (editingStepIndex.value >= 0 && editingStep.value) {
    currentData.value[editingStepIndex.value] = { ...editingStep.value } as API.Inspection
    if (selectedTask.value === 'daily') {
      const res = await updateDailyInspectionJudgment(
        currentData.value[editingStepIndex.value],
      )
      if (res.data.code === 200) {
        message.success(res.data.message)
      } else {
        message.error(res.data.message)
      }
    } else {
      const res = await updateCentralizedMaintenanceGuidelines(
        currentData.value[editingStepIndex.value],
      )
      if (res.data.code === 200) {
        message.success(res.data.message)
      } else {
        message.error(res.data.message)
      }
    }
  }
  closeEditModal()
}
</script>

<style scoped>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
  font-family: 'Segoe UI', 'Microsoft YaHei', sans-serif;
  /* 新增稳定布局属性 */
  line-height: 1.4;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

.app-container {
  width: 100%;
  margin: 0 auto;
  max-width: 100%;
  overflow-x: hidden;
  contain: layout style paint;
}

.process-container {
  background: white;
  overflow: hidden;
  min-height: 400px; /* 确保最小高度 */
}

.process-header {
  background: white;
  display: flex;
  justify-content: center;
  border-bottom: 1px solid #e2e8f0;
}

.task-selector {
  display: flex;
  background: white;
  border-radius: 6px;
  padding: 8px;
  /*box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);*/
  max-width: 500px;
  position: relative;
  overflow: hidden;
}

.task-selector::before {
  content: '';
  position: absolute;
  top: 8px;
  left: 8px;
  height: calc(100% - 16px);
  width: calc(50% - 8px);
  background: #3b77ff;
  border-radius: 12px;
  transition: transform 0.4s cubic-bezier(0.16, 1, 0.3, 1);
  transform: translateX(0);
}

.task-selector.centralized-active::before {
  transform: translateX(100%);
}

.task-btn {
  flex: 1;
  padding: 14px 24px;
  border: none;
  width: 300px;
  background: transparent;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 600;
  font-size: 1rem;
  transition: all 0.3s ease;
  position: relative;
  z-index: 1;
  color: #3b77ff;
}

.task-btn.active {
  color: white;
}

.steps-container {
  padding: 30px;
}

.step-card {
  border-left: 5px solid #3b77ff;
  padding: 25px;
  margin-bottom: 25px;
  background: white;
  border-radius: 0 12px 12px 0;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  transition:
    transform 0.3s,
    box-shadow 0.3s;
  position: relative;
}

/*.step-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.1);
}*/

.step-header {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
}

.step-number {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: #3b77ff;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
  margin-right: 15px;
  font-size: 1.1rem;
  box-shadow: 0 4px 10px rgba(108, 92, 231, 0.3);
}

.step-name {
  font-size: 1.3rem;
  font-weight: 600;
  color: #2d3748;
}

.step-content {
  margin-bottom: 20px;
  color: #4a5568;
  line-height: 1.7;
  font-size: 1.05rem;
}

.step-detail {
  background: white;
  padding: 18px;
  border-radius: 10px;
  margin-bottom: 15px;
  border-left: 4px solid #3b77ff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.detail-label {
  font-weight: 600;
  color: #3b77ff;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.detail-label i {
  font-size: 1.1rem;
}

.detail-content {
  color: #555;
  line-height: 1.6;
}

.detail-image {
  display: flex;
}

.detail-image .imageBox {
  position: relative;
}

.detail-image .delete-btn-icon {
  position: absolute;
  top: 5px;
  right: 8px;
  width: 15px;
  height: 15px;
  color: #9c9696;
}

.detail-image .delete-btn-icon:hover {
  color: #ed6262;
}



.empty-state {
  text-align: center;
  padding: 40px 20px;
  color: #999;
}

.navigation {
  display: flex;
  justify-content: space-between;
  margin-top: 30px;
}

.nav-btn {
  padding: 12px 28px;
  background: #3b77ff;
  color: white;
  border: none;
  border-radius: 10px;
  cursor: pointer;
  font-weight: 600;
  font-size: 1rem;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  gap: 8px;
  box-shadow: 0 4px 12px rgba(108, 92, 231, 0.3);
}

.nav-btn:hover {
  background: #5b4bd4;
  transform: translateY(-2px);
  box-shadow: 0 6px 15px rgba(108, 92, 231, 0.4);
}

.nav-btn:disabled {
  background: #cbd5e0;
  cursor: not-allowed;
  transform: none;
  box-shadow: none;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: #a0aec0;
}

.empty-state i {
  font-size: 4rem;
  margin-bottom: 20px;
  color: #cbd5e0;
}

.edit-btn {
  position: absolute;
  top: 20px;
  right: 20px;
  background: #3b77ff;
  color: white;
  border: none;
  border-radius: 8px;
  padding: 8px 16px;
  cursor: pointer;
  font-weight: 500;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  gap: 6px;
  box-shadow: 0 2px 8px rgba(108, 92, 231, 0.3);
}

.edit-btn:hover {
  background: #5b4bd4;
  transform: translateY(-2px);
}

.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  padding: 20px;
}

.modal-content {
  background: white;
  border-radius: 16px;
  padding: 30px;
  width: 100%;
  max-width: 700px;
  max-height: 90vh;
  overflow-y: auto;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.2);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 25px;
  padding-bottom: 15px;
  border-bottom: 1px solid #e2e8f0;
}

.modal-title {
  font-size: 1.5rem;
  font-weight: 600;
  color: #2d3748;
}

.close-btn {
  background: none;
  border: none;
  font-size: 1.5rem;
  cursor: pointer;
  color: #a0aec0;
  transition: color 0.3s;
}

.close-btn:hover {
  color: #718096;
}

.form-group {
  margin-bottom: 20px;
}

.form-label {
  display: block;
  margin-bottom: 8px;
  font-weight: 600;
  color: #4a5568;
}

.form-input,
.form-textarea {
  width: 100%;
  padding: 12px 16px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  font-size: 1rem;
  transition:
    border 0.3s,
    box-shadow 0.3s;
}

.form-input:focus,
.form-textarea:focus {
  outline: none;
  border-color: #3b77ff;
  box-shadow: 0 0 0 3px rgba(108, 92, 231, 0.2);
}

.form-textarea {
  min-height: 120px;
  resize: vertical;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 15px;
  margin-top: 30px;
}

.cancel-btn,
.save-btn {
  padding: 12px 24px;
  border: none;
  border-radius: 10px;
  cursor: pointer;
  font-weight: 600;
  font-size: 1rem;
  transition: all 0.3s;
}

.cancel-btn {
  background: #e2e8f0;
  color: #4a5568;
}

.cancel-btn:hover {
  background: #cbd5e0;
}

.save-btn {
  background: #3b77ff;
  color: white;
  box-shadow: 0 4px 12px rgba(108, 92, 231, 0.3);
}

.save-btn:hover {
  background: #5b4bd4;
  transform: translateY(-2px);
}

@media (max-width: 768px) {
  .app-container {
    padding: 0 10px;
  }

  .process-header {
    padding: 15px 20px;
  }

  .steps-container {
    padding: 20px;
  }

  .step-card {
    padding: 20px;
  }

  .step-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .step-number {
    margin-bottom: 10px;
  }

  .modal-content {
    padding: 20px;
  }
}
</style>
