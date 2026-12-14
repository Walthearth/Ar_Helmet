<template>
  <div class="detail-root">
    <a-spin :spinning="!isDataReady" tip="加载中..." class="spin-full">

      <!-- 数据为空时显示提示 -->
      <div v-if="isEmpty" class="empty-state">
        <div class="empty-icon">📋</div>
        <h2>暂无巡检记录数据</h2>
        <p>请从巡检记录列表页进入</p>
        <a-button type="primary" @click="$router.push('/admin/record')">返回列表</a-button>
      </div>

      <template v-if="isDataReady">
        <div class="slide-wrapper">


      <div v-show="currentIndex === 0" class="container">
        <div class="main-content">
          <div class="image-section">
            <div class="image-title">
              <i class="fas fa-camera"></i>
              设备图示
            </div>
            <div class="image-container" v-if="!taskDetailList[0]?.photoUrl || taskDetailList[0].photoUrl == ''">
              <div class="image-placeholder">
                <i class="fas fa-image"></i>
                <p>识别的柜台图像</p>
                <p>设备图像将在此处显示</p>
              </div>
            </div>

            <div v-else class="image-container">
              <img :src="inspectionPhotoSrc(taskDetailList[0].photoUrl)" @error="e => e.target.src = 'data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22500%22 height=%22400%22%3E%3Crect fill=%22%231a1f36%22 width=%22100%25%22 height=%22100%25%22 rx=%228%22/%3E%3Crect x=%22200%22 y=%22130%22 width=%22100%22 height=%22100%22 rx=%2212%22 fill=%22none%22 stroke=%22%234A90D9%22 stroke-width=%222%22/%3E%3Ccircle cx=%22230%22 cy=%22160%22 r=%2212%22 fill=%22%234A90D9%22/%3E%3Cpolygon points=%22230,175 270,180 270,210 230,215%22 fill=%22none%22 stroke=%22%234A90D9%22 stroke-width=%222%22/%3E%3Ctext x=%2250%25%22 y=%22320%22 fill=%22%23668899%22 text-anchor=%22middle%22 font-size=%2218%22%3E%E6%9A%82%E6%97%A0%E5%9B%BE%E7%89%87%3C/text%3E%3Ctext x=%2250%25%22 y=%22350%22 fill=%22%23445566%22 text-anchor=%22middle%22 font-size=%2214%22%3E%E8%AF%B7%E5%9C%A8%E5%B7%A1%E6%A3%80%E6%97%B6%E6%8B%8D%E7%85%A7%E4%B8%8A%E4%BC%A0%3C/text%3E%3C/svg%3E'" style="max-width:500px" />
            </div>
          </div>

          <div class="inspection-section">
            <div class="topTitle">
              <div class="section-title">
                <i class="fas fa-clipboard-list"></i>
                巡检项目状态
              </div>

              <div>
                <a-button type="primary" ghost @click="openChangeModel(taskDetailList[0], 0)">
                  <FormOutlined />
                  修改状态
                </a-button>
              </div>
            </div>

            <StateChange v-if="taskDetailList[0]" :cabinet="taskDetailList[0]" v-model:is-show-change="isShowChange0"/>

            <div class="status-cards">
              <div class="status-card normal">
                <div class="card-title">正常项目</div>
                <div class="card-value">{{ taskDetailList[0].cabinetNormalNum }}</div>
                <div class="card-desc">运行状态良好</div>
              </div>

              <div class="status-card abnormal">
                <div class="card-title">异常项目</div>
                <div class="card-value">{{ taskDetailList[0].cabinetExceptionNum }}</div>
                <div class="card-desc">需要关注处理</div>
              </div>
            </div>

            <div class="remark-box">备注：{{ taskDetailList[0].remark || '无' }}</div>

            <div class="inspection-list">
              <div class="list-header">
                <div class="item-name">巡检项目</div>
                <div class="item-status">状态</div>
                <div class="item-time">检查时间</div>
              </div>

              <div class="list-item">
                <div class="item-name">外观清洁，风扇，机柜通风是否正常</div>
                <div
                  class="item-status"
                  :class="taskDetailList[0].fanCabinet == 0 ? 'status-abnormal' : 'status-normal'"
                >
                  {{ taskDetailList[0].fanCabinet == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[0].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">各铭牌是否完整清晰</div>
                <div
                  class="item-status"
                  :class="taskDetailList[0].nameplate == 0 ? 'status-abnormal' : 'status-normal'"
                >
                  {{ taskDetailList[0].nameplate == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[0].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">设备安装接线是否牢固</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[0].deviceConnection == 0 ? 'status-abnormal' : 'status-normal'
                  "
                >
                  {{ taskDetailList[0].deviceConnection == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[0].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">机柜门挡板有无破损</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[0].cabinetDoorPanel == 0 ? 'status-abnormal' : 'status-normal'
                  "
                >
                  {{ taskDetailList[0].cabinetDoorPanel == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[0].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">电源适配器及线缆，电缆，接地线，通信线缆输入输出线缆的连接是否正常</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[0].cableFastening == 0 ? 'status-abnormal' : 'status-normal'
                  "
                >
                  {{ taskDetailList[0].cableFastening == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[0].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">系统防雷单元是否正常</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[0].groundingUnit == 0 ? 'status-abnormal' : 'status-normal'
                  "
                >
                  {{ taskDetailList[0].groundingUnit == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[0].createTime }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div v-show="currentIndex === 1" class="container">
        <div class="main-content">
          <div class="image-section">
            <div class="image-title">
              <i class="fas fa-camera"></i>
              设备图示
            </div>
            <div class="image-container" v-if="!taskDetailList[1]?.photoUrl || taskDetailList[1].photoUrl == ''">
              <div class="image-placeholder">
                <i class="fas fa-image"></i>
                <p>拍照的机柜图像</p>
                <p>设备图像将在此处显示</p>
              </div>
            </div>

            <div v-else class="image-container">
              <img :src="inspectionPhotoSrc(taskDetailList[1].photoUrl)" @error="e => e.target.src = 'data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22500%22 height=%22400%22%3E%3Crect fill=%22%231a1f36%22 width=%22100%25%22 height=%22100%25%22 rx=%228%22/%3E%3Crect x=%22200%22 y=%22130%22 width=%22100%22 height=%22100%22 rx=%2212%22 fill=%22none%22 stroke=%22%234A90D9%22 stroke-width=%222%22/%3E%3Ccircle cx=%22230%22 cy=%22160%22 r=%2212%22 fill=%22%234A90D9%22/%3E%3Cpolygon points=%22230,175 270,180 270,210 230,215%22 fill=%22none%22 stroke=%22%234A90D9%22 stroke-width=%222%22/%3E%3Ctext x=%2250%25%22 y=%22320%22 fill=%22%23668899%22 text-anchor=%22middle%22 font-size=%2218%22%3E%E6%9A%82%E6%97%A0%E5%9B%BE%E7%89%87%3C/text%3E%3Ctext x=%2250%25%22 y=%22350%22 fill=%22%23445566%22 text-anchor=%22middle%22 font-size=%2214%22%3E%E8%AF%B7%E5%9C%A8%E5%B7%A1%E6%A3%80%E6%97%B6%E6%8B%8D%E7%85%A7%E4%B8%8A%E4%BC%A0%3C/text%3E%3C/svg%3E'" style="max-width:500px" />
            </div>
          </div>

          <div class="inspection-section">
            <div class="topTitle">
              <div class="section-title">
                <i class="fas fa-clipboard-list"></i>
                巡检项目状态
              </div>

              <div>
                <a-button type="primary" ghost @click="openChangeModel(taskDetailList[1], 1)">
                  <FormOutlined />
                  修改状态
                </a-button>
              </div>
            </div>
            <StateChange v-if="taskDetailList[1]" :electric="taskDetailList[1]" v-model:is-show-change="isShowChange1"/>

            <div class="status-cards">
              <div class="status-card normal">
                <div class="card-title">正常项目</div>
                <div class="card-value">{{ taskDetailList[1].electricNormalNum }}</div>
                <div class="card-desc">运行状态良好</div>
              </div>

              <div class="status-card abnormal">
                <div class="card-title">异常项目</div>
                <div class="card-value">{{ taskDetailList[1].electricExceptionNum }}</div>
                <div class="card-desc">需要关注处理</div>
              </div>
            </div>

            <div class="remark-box">备注：{{ taskDetailList[1].remark || '无' }}</div>

            <div class="inspection-list">
              <div class="list-header">
                <div class="item-name">巡检项目</div>
                <div class="item-status">状态</div>
                <div class="item-time">检查时间</div>
              </div>

              <div class="list-item">
                <div class="item-name">电源端子排设备，电源插头是否正常</div>
                <div
                  class="item-status"
                  :class="taskDetailList[1].electricPlug == 0 ? 'status-abnormal' : 'status-normal'"
                >
                  {{ taskDetailList[1].electricPlug == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[1].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">测量电源电压值是否正常</div>
                <div
                  class="item-status"
                  :class="taskDetailList[1].voltageValue == 0 ? 'status-abnormal' : 'status-normal'"
                >
                  {{ taskDetailList[1].voltageValue == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[1].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">查看电源工作有无过热现象</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[1].overheatingPhenomenon == 0
                      ? 'status-abnormal'
                      : 'status-normal'
                  "
                >
                  {{ taskDetailList[1].overheatingPhenomenon == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[1].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">是否检查电源模块的风扇，并除尘</div>
                <div
                  class="item-status"
                  :class="taskDetailList[1].electricFan == 0 ? 'status-abnormal' : 'status-normal'"
                >
                  {{ taskDetailList[1].electricFan == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[1].createTime }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div v-show="currentIndex === 2" class="container">
        <div class="main-content">
          <div class="image-section">
            <div class="image-title">
              <i class="fas fa-camera"></i>
              设备图示
            </div>
            <div class="image-container" v-if="!taskDetailList[2]?.photoUrl || taskDetailList[2].photoUrl == ''">
              <div class="image-placeholder">
                <i class="fas fa-image"></i>
                <p>识别的柜台图像</p>
                <p>设备图像将在此处显示</p>
              </div>
            </div>

            <div v-else class="image-container">
              <img :src="inspectionPhotoSrc(taskDetailList[2].photoUrl)" @error="e => e.target.src = 'data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22500%22 height=%22400%22%3E%3Crect fill=%22%231a1f36%22 width=%22100%25%22 height=%22100%25%22 rx=%228%22/%3E%3Crect x=%22200%22 y=%22130%22 width=%22100%22 height=%22100%22 rx=%2212%22 fill=%22none%22 stroke=%22%234A90D9%22 stroke-width=%222%22/%3E%3Ccircle cx=%22230%22 cy=%22160%22 r=%2212%22 fill=%22%234A90D9%22/%3E%3Cpolygon points=%22230,175 270,180 270,210 230,215%22 fill=%22none%22 stroke=%22%234A90D9%22 stroke-width=%222%22/%3E%3Ctext x=%2250%25%22 y=%22320%22 fill=%22%23668899%22 text-anchor=%22middle%22 font-size=%2218%22%3E%E6%9A%82%E6%97%A0%E5%9B%BE%E7%89%87%3C/text%3E%3Ctext x=%2250%25%22 y=%22350%22 fill=%22%23445566%22 text-anchor=%22middle%22 font-size=%2214%22%3E%E8%AF%B7%E5%9C%A8%E5%B7%A1%E6%A3%80%E6%97%B6%E6%8B%8D%E7%85%A7%E4%B8%8A%E4%BC%A0%3C/text%3E%3C/svg%3E'" style="max-width:500px" />
            </div>
          </div>

          <div class="inspection-section">
            <div class="topTitle">
              <div class="section-title">
                <i class="fas fa-clipboard-list"></i>
                巡检项目状态
              </div>

              <div>
                <a-button type="primary" ghost @click="openChangeModel(taskDetailList[2], 2)">
                  <FormOutlined />
                  修改状态
                </a-button>
              </div>
            </div>
            <StateChange v-if="taskDetailList[2]" :host="taskDetailList[2]" v-model:is-show-change="isShowChange2"/>

            <div class="status-cards">
              <div class="status-card normal">
                <div class="card-title">正常项目</div>
                <div class="card-value">{{ taskDetailList[2].hostNormalNum }}</div>
                <div class="card-desc">运行状态良好</div>
              </div>

              <div class="status-card abnormal">
                <div class="card-title">异常项目</div>
                <div class="card-value">{{ taskDetailList[2].hostExceptionNum }}</div>
                <div class="card-desc">需要关注处理</div>
              </div>
            </div>

            <div class="remark-box">备注：{{ taskDetailList[2].remark || '无' }}</div>

            <div class="inspection-list">
              <div class="list-header">
                <div class="item-name">巡检项目</div>
                <div class="item-status">状态</div>
                <div class="item-time">检查时间</div>
              </div>


              <div class="list-item">
                <div class="item-name">检查看列控中心主机单元，输入输出接口，通信接口单元，维修机，LEU等指示灯显示是否正常</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[2].hostLight == 0 ? 'status-abnormal' : 'status-normal'
                  "
                >
                  {{ taskDetailList[2].hostLight == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[2].createTime }}</div>
              </div>


              <div class="list-item">
                <div class="item-name">维修机检测</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[2].maintenanceSoftware == 0 ? 'status-abnormal' : 'status-normal'
                  "
                >
                  {{ taskDetailList[2].maintenanceSoftware == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[2].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">列控中心主机，维修机，输入输出接口单元的光纤通信状态是否正常</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[2].fiberCommunicationStatus == 0
                      ? 'status-abnormal'
                      : 'status-normal'
                  "
                >
                  {{ taskDetailList[2].fiberCommunicationStatus == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[2].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">
                  列控中心与CTC自律机串口通信，维修机与集中检测，ZWP2000和维修机的网口通信状态是否正常
                </div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[2].networkCommunicationStatus == 0
                      ? 'status-abnormal'
                      : 'status-normal'
                  "
                >
                  {{ taskDetailList[2].networkCommunicationStatus == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[2].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">列控中心与联锁，与邻站列控，通过安全数据网的通信状态是否正常</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[2].securityCommunicationStatus == 0
                      ? 'status-abnormal'
                      : 'status-normal'
                  "
                >
                  {{ taskDetailList[2].securityCommunicationStatus == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[2].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">列控中心与LEU有源应答器的通信状态是否正常</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[2].responderCommunicationStatus == 0
                      ? 'status-abnormal'
                      : 'status-normal'
                  "
                >
                  {{ taskDetailList[2].responderCommunicationStatus == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[2].createTime }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div v-show="currentIndex === 3" class="container">
        <div class="main-content">
          <div class="image-section">
            <div class="image-title">
              <i class="fas fa-camera"></i>
              设备图示
            </div>
            <div class="image-container" v-if="!taskDetailList[3]?.photoUrl || taskDetailList[3].photoUrl == ''">
              <div class="image-placeholder">
                <i class="fas fa-image"></i>
                <p>识别的柜台图像</p>
                <p>设备图像将在此处显示</p>
              </div>
            </div>

            <div v-else class="image-container">
              <img :src="inspectionPhotoSrc(taskDetailList[3].photoUrl)" @error="e => e.target.src = 'data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22500%22 height=%22400%22%3E%3Crect fill=%22%231a1f36%22 width=%22100%25%22 height=%22100%25%22 rx=%228%22/%3E%3Crect x=%22200%22 y=%22130%22 width=%22100%22 height=%22100%22 rx=%2212%22 fill=%22none%22 stroke=%22%234A90D9%22 stroke-width=%222%22/%3E%3Ccircle cx=%22230%22 cy=%22160%22 r=%2212%22 fill=%22%234A90D9%22/%3E%3Cpolygon points=%22230,175 270,180 270,210 230,215%22 fill=%22none%22 stroke=%22%234A90D9%22 stroke-width=%222%22/%3E%3Ctext x=%2250%25%22 y=%22320%22 fill=%22%23668899%22 text-anchor=%22middle%22 font-size=%2218%22%3E%E6%9A%82%E6%97%A0%E5%9B%BE%E7%89%87%3C/text%3E%3Ctext x=%2250%25%22 y=%22350%22 fill=%22%23445566%22 text-anchor=%22middle%22 font-size=%2214%22%3E%E8%AF%B7%E5%9C%A8%E5%B7%A1%E6%A3%80%E6%97%B6%E6%8B%8D%E7%85%A7%E4%B8%8A%E4%BC%A0%3C/text%3E%3C/svg%3E'" style="max-width:500px" />
            </div>
          </div>

          <div class="inspection-section">
            <div class="topTitle">
              <div class="section-title">
                <i class="fas fa-clipboard-list"></i>
                巡检项目状态
              </div>

              <div>
                <a-button type="primary" ghost @click="openChangeModel(taskDetailList[3], 3)">
                  <FormOutlined />
                  修改状态
                </a-button>
              </div>
            </div>

            <StateChange v-if="taskDetailList[3]" :network="taskDetailList[3]" v-model:is-show-change="isShowChange3"/>

            <div class="status-cards">
              <div class="status-card normal">
                <div class="card-title">正常项目</div>
                <div class="card-value">{{ taskDetailList[3].networkNormalNum }}</div>
                <div class="card-desc">运行状态良好</div>
              </div>

              <div class="status-card abnormal">
                <div class="card-title">异常项目</div>
                <div class="card-value">{{ taskDetailList[3].networkExceptionNum }}</div>
                <div class="card-desc">需要关注处理</div>
              </div>
            </div>

            <div class="remark-box">备注：{{ taskDetailList[3].remark || '无' }}</div>

            <div class="inspection-list">
              <div class="list-header">
                <div class="item-name">巡检项目</div>
                <div class="item-status">状态</div>
                <div class="item-time">检查时间</div>
              </div>

              <div class="list-item">
                <div class="item-name">安全数据网交换机设备状态是否正常</div>
                <div
                  class="item-status"
                  :class="taskDetailList[3].switchLight == 0 ? 'status-abnormal' : 'status-normal'"
                >
                  {{ taskDetailList[3].switchLight == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[3].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">两路电源指示灯是否正常</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[3].indicatorLight == 0 ? 'status-abnormal' : 'status-normal'
                  "
                >
                  {{ taskDetailList[3].indicatorLight == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[3].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">光口指示灯是否正常</div>
                <div
                  class="item-status"
                  :class="taskDetailList[3].opticalPort == 0 ? 'status-abnormal' : 'status-normal'"
                >
                  {{ taskDetailList[3].opticalPort == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[3].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">电口指示灯是否正常</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[3].electricalLight == 0 ? 'status-abnormal' : 'status-normal'
                  "
                >
                  {{ taskDetailList[3].electricalLight == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[3].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">配线是否正常</div>
                <div
                  class="item-status"
                  :class="taskDetailList[3].wiring == 0 ? 'status-abnormal' : 'status-normal'"
                >
                  {{ taskDetailList[3].wiring == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[3].createTime }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div v-show="currentIndex === 4" class="container">
        <div class="main-content">
          <div class="image-section">
            <div class="image-title">
              <i class="fas fa-camera"></i>
              设备图示
            </div>
            <div class="image-container" v-if="!taskDetailList[4]?.photoUrl || taskDetailList[4].photoUrl == ''">
              <div class="image-placeholder">
                <i class="fas fa-image"></i>
                <p>识别的柜台图像</p>
                <p>设备图像将在此处显示</p>
              </div>
            </div>

            <div v-else class="image-container">
              <img :src="inspectionPhotoSrc(taskDetailList[4].photoUrl)" @error="e => e.target.src = 'data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22500%22 height=%22400%22%3E%3Crect fill=%22%231a1f36%22 width=%22100%25%22 height=%22100%25%22 rx=%228%22/%3E%3Crect x=%22200%22 y=%22130%22 width=%22100%22 height=%22100%22 rx=%2212%22 fill=%22none%22 stroke=%22%234A90D9%22 stroke-width=%222%22/%3E%3Ccircle cx=%22230%22 cy=%22160%22 r=%2212%22 fill=%22%234A90D9%22/%3E%3Cpolygon points=%22230,175 270,180 270,210 230,215%22 fill=%22none%22 stroke=%22%234A90D9%22 stroke-width=%222%22/%3E%3Ctext x=%2250%25%22 y=%22320%22 fill=%22%23668899%22 text-anchor=%22middle%22 font-size=%2218%22%3E%E6%9A%82%E6%97%A0%E5%9B%BE%E7%89%87%3C/text%3E%3Ctext x=%2250%25%22 y=%22350%22 fill=%22%23445566%22 text-anchor=%22middle%22 font-size=%2214%22%3E%E8%AF%B7%E5%9C%A8%E5%B7%A1%E6%A3%80%E6%97%B6%E6%8B%8D%E7%85%A7%E4%B8%8A%E4%BC%A0%3C/text%3E%3C/svg%3E'" style="max-width:500px" />
            </div>
          </div>

          <div class="inspection-section">
            <div class="topTitle">
              <div class="section-title">
                <i class="fas fa-clipboard-list"></i>
                巡检项目状态
              </div>

              <div>
                <a-button type="primary" ghost @click="openChangeModel(taskDetailList[4], 4)">
                  <FormOutlined />
                  修改状态
                </a-button>
              </div>
            </div>

            <StateChange v-if="taskDetailList[4]" :experiment="taskDetailList[4]" v-model:is-show-change="isShowChange4"/>

            <div class="status-cards">
              <div class="status-card normal">
                <div class="card-title">正常项目</div>
                <div class="card-value">{{ taskDetailList[4].experimentNormalNum }}</div>
                <div class="card-desc">运行状态良好</div>
              </div>

              <div class="status-card abnormal">
                <div class="card-title">异常项目</div>
                <div class="card-value">{{ taskDetailList[4].experimentExceptionNum }}</div>
                <div class="card-desc">需要关注处理</div>
              </div>
            </div>

            <div class="remark-box">备注：{{ taskDetailList[4].remark || '无' }}</div>

            <div class="inspection-list">
              <div class="list-header">
                <div class="item-name">巡检项目</div>
                <div class="item-status">状态</div>
                <div class="item-time">检查时间</div>
              </div>
              <div class="list-item">
                <div class="item-name">列控中心主机A、B机重启，倒机，双套冗余试验，并记录主设备状态</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[4].preparationStatus == 0 ? 'status-abnormal' : 'status-normal'
                  "
                >
                  {{ taskDetailList[4].preparationStatus == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[4].createTime }}</div>
              </div>
              <div class="list-item">
                <div class="item-name">LEU报文测试，核对计数器值，与维护机核对应答器编号一致，在分线盘有源应答器接线位置处进行应答机名称标记核对</div>
                <div
                  class="item-status"
                  :class="taskDetailList[4].counterLabel == 0 ? 'status-abnormal' : 'status-normal'"
                >
                  {{ taskDetailList[4].counterLabel == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[4].createTime }}</div>
              </div>
              <div class="list-item">
                <div class="item-name">LEU冗余切换实验，切断其中一个LEU电源，检查LEU的输出自动倒换是否正常</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[4].automaticSwitching == 0 ? 'status-abnormal' : 'status-normal'
                  "
                >
                  {{ taskDetailList[4].automaticSwitching == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[4].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">检查系统图形中设备的图示状态</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[4].equipmentDiagram == 0 ? 'status-abnormal' : 'status-normal'
                  "
                >
                  {{ taskDetailList[4].equipmentDiagram == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[4].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">检查设备之间连接线状态</div>
                <div
                  class="item-status"
                  :class="
                    taskDetailList[4].deviceConnection == 0 ? 'status-abnormal' : 'status-normal'
                  "
                >
                  {{ taskDetailList[4].deviceConnection == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[4].createTime }}</div>
              </div>

              <div class="list-item">
                <div class="item-name">检查报警事实窗信息是否正常</div>
                <div
                  class="item-status"
                  :class="taskDetailList[4].alarmWindow == 0 ? 'status-abnormal' : 'status-normal'"
                >
                  {{ taskDetailList[4].alarmWindow == 0 ? '异常' : '正常' }}
                </div>
                <div class="item-time">{{ taskDetailList[4].createTime }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>

        <div class="page-nav">
          <a-space>
            <a-button type="primary" @click="prev">上一页</a-button>
            <a-button type="primary" @click="next">下一页</a-button>
          </a-space>
        </div>

      </div>
      </template>

    </a-spin>

    <!--模态框-->
  </div>

</template>
<script lang="ts" setup>
//@ts-nocheck
import { onUnmounted, ref, computed } from 'vue'
import { useTaskStore } from '@/stores/taskStore.ts'
import { storeToRefs } from 'pinia'
import { FormOutlined } from '@ant-design/icons-vue'
import StateChange from '@/components/StateChange.vue'
import { message } from 'ant-design-vue'
import { localPhotoSrc as inspectionPhotoSrc } from '@/utils/localPhotoSrc'
const taskStore = useTaskStore()
const { taskDetailList } = storeToRefs(taskStore)

// 检查数据是否准备好（至少需要5个元素）
const isDataReady = computed(() => {
  return taskDetailList.value && Array.isArray(taskDetailList.value) && taskDetailList.value.length >= 5
})

// 数据完全为空（用户直接访问此页面而非从列表页进入）
const isEmpty = computed(() => {
  return !isDataReady.value && (!taskDetailList.value || taskDetailList.value.length === 0)
})

onUnmounted(() => {
  taskStore.clearTaskDetailList()
})

// 手动翻页 — 不再依赖 a-carousel 组件
const currentIndex = ref<number>(0)
const totalSlides = computed(() => taskDetailList.value?.length || 0)

const goTo = (idx: number) => {
  currentIndex.value = idx
}

const next = () => {
  const total = taskDetailList.value?.length || 0
  if (currentIndex.value + 1 >= total) {
    message.warn("已经是最后一页了")
    return
  }
  currentIndex.value++
}

const prev = () => {
  if (currentIndex.value <= 0) {
    message.warn("已经是第一页了")
    return
  }
  currentIndex.value--
}

const collectData = ref<any>({})

const isShowChange0 = ref(false)
const isShowChange1 = ref(false)
const isShowChange2 = ref(false)
const isShowChange3 = ref(false)
const isShowChange4 = ref(false)
//打开模态框
const openChangeModel = (value, index) => {
  console.log('收集的数据', value, index)
  collectData.value = value
  //调用方法打开模态框
  switch (index) {
    case 0:
      isShowChange0.value = true
      break
    case 1:
      isShowChange1.value = true
      break
    case 2:
      isShowChange2.value = true
      break
    case 3:
      isShowChange3.value = true
      break
    case 4:
      isShowChange4.value = true
      break
  }
}
</script>
<style scoped>
/* For demo */
/* 在style标签最前面添加重置样式 */

/* 详情页根容器 — 填满内容区，flex 布局 */
.detail-root {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 120px);
}

.spin-full {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
}

/* 空数据提示 */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 50vh;
  color: #fff;
  text-align: center;
}
.empty-icon {
  font-size: 64px;
  margin-bottom: 16px;
}
.empty-state h2 {
  color: #e1e8f0;
  margin-bottom: 8px;
}
.empty-state p {
  color: #8899aa;
  margin-bottom: 20px;
}

/* 手动翻页容器 — 内容滚动，按钮下方固定 */
.slide-wrapper {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
  padding-bottom: 40px;
}

/* 翻页按钮 — 底部固定，不影响内容 */
.page-nav {
  display: flex;
  justify-content: center;
  padding: 8px 0 12px;
  flex-shrink: 0;
}

.container {
  width: 80%;
  margin: 0 auto;
  padding: 20px;
}

header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
  padding: 15px 25px;
  background: linear-gradient(135deg, #ffffff 0%, #f0f2f5 100%);
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(106, 17, 203, 0.1);
  position: relative;
  overflow: hidden;
}

header::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 4px;
  background: linear-gradient(90deg, #6a11cb 0%, #2575fc 100%);
}

.main-content {
  display: flex;
  gap: 25px;
  margin-bottom: 30px;
}

.image-section {
  flex: 1;
  background-color: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 4px 20px rgba(106, 17, 203, 0.1);
  display: flex;
  flex-direction: column;
}

.image-title {
  font-size: 18px;
  margin-bottom: 15px;
  color: #6a11cb;
  font-weight: 600;
  display: flex;
  align-items: center;
}

.image-title i {
  margin-right: 8px;
  font-size: 20px;
}

.image-container {
  flex: 1;
  background-color: #f8f9fa;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  position: relative;
  min-height: 400px;
}

.image-placeholder {
  text-align: center;
  color: #999;
}

.image-placeholder i {
  font-size: 60px;
  margin-bottom: 15px;
  color: #6a11cb;
  opacity: 0.5;
}

.inspection-section {
  flex: 1;
  background-color: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 4px 20px rgba(106, 17, 203, 0.1);
}

.topTitle {
  display: flex;
  flex-flow: row nowrap;
  justify-content: space-between;
}

.section-title {
  font-size: 18px;
  margin-bottom: 20px;
  color: #6a11cb;
  font-weight: 600;
  display: flex;
  align-items: center;
}

.section-title i {
  margin-right: 8px;
  font-size: 20px;
}

.status-cards {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 15px;
}

.status-card {
  padding: 15px;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  transition: transform 0.3s ease;
}

.status-card:hover {
  transform: translateY(-5px);
}

.normal {
  background: linear-gradient(135deg, #e6f7ff 0%, #f0f9ff 100%);
  border-left: 4px solid #2575fc;
}

.abnormal {
  background: linear-gradient(135deg, #fff2f0 0%, #fff7f6 100%);
  border-left: 4px solid #ff4d4f;
}

.card-title {
  font-size: 14px;
  color: #666;
  margin-bottom: 8px;
}

.card-value {
  font-size: 24px;
  font-weight: bold;
  margin-bottom: 5px;
}

.normal .card-value {
  color: #2575fc;
}

.abnormal .card-value {
  color: #ff4d4f;
}

.card-desc {
  font-size: 12px;
  color: #999;
}

.remark-box {
  margin-top: 12px;
  margin-bottom: 10px;
  padding: 10px 12px;
  border-radius: 8px;
  background: #f8f9fc;
  color: #555;
  font-size: 14px;
  line-height: 1.6;
  border: 1px solid #eef0f5;
}

.inspection-list {
  margin-top: 25px;
}

.list-header {
  display: flex;
  justify-content: space-between;
  padding: 10px 0;
  border-bottom: 1px solid #eee;
  font-weight: 600;
  color: #6a11cb;
}

.list-item {
  display: flex;
  justify-content: space-between;
  padding: 12px 0;
  border-bottom: 1px solid #f5f5f5;
  transition: background-color 0.2s;
}

.list-item:hover {
  background-color: #f9f9f9;
}

.item-name {
  flex: 2;
}

.item-status {
  flex: 1;
  text-align: center;
  border-radius: 4px;
  padding: 4px 8px;
  font-size: 12px;
  font-weight: 500;
}

.status-normal {
  background-color: #e6f7ff;
  color: #1890ff;
}

.status-abnormal {
  background-color: #fff2f0;
  color: #ff4d4f;
}

.item-time {
  flex: 1;
  text-align: right;
  color: #999;
  font-size: 12px;
}

footer {
  text-align: center;
  padding: 15px;
  color: #999;
  font-size: 14px;
  border-top: 1px solid #eee;
  margin-top: 20px;
}

/* 科技感装饰元素 */
.tech-bg {
  position: absolute;
  width: 100%;
  height: 100%;
  top: 0;
  left: 0;
  z-index: -1;
  opacity: 0.05;
  background:
    radial-gradient(circle at 20% 30%, #6a11cb 0%, transparent 50%),
    radial-gradient(circle at 80% 70%, #2575fc 0%, transparent 50%);
}

.pulse {
  display: inline-block;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #6a11cb;
  margin-right: 8px;
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0% {
    transform: scale(0.95);
    box-shadow: 0 0 0 0 rgba(106, 17, 203, 0.7);
  }

  70% {
    transform: scale(1);
    box-shadow: 0 0 0 10px rgba(106, 17, 203, 0);
  }

  100% {
    transform: scale(0.95);
    box-shadow: 0 0 0 0 rgba(106, 17, 203, 0);
  }
}

/* 响应式设计 */
@media (max-width: 768px) {
  .main-content {
    flex-direction: column;
  }

  .status-cards {
    grid-template-columns: 1fr;
  }
}
</style>
