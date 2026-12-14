<template>
  <div class="video-call-container">
    <h1>WebRTC 视频通话</h1>

    <!-- 控制面板 -->
    <div class="control-panel">
      <div class="input-group">
        <label>房间号:</label>
        <input
          v-model="roomId"
          type="text"
          placeholder="输入房间号"
          :disabled="isConnected"
          @keyup.enter="connectSignaling"
        />
      </div>

      <div class="input-group">
        <label>用户ID:</label>
        <input v-model="userId" type="text" disabled />
      </div>

      <div class="button-group">
        <button v-if="!isConnected" @click="connectSignaling" class="btn btn-primary">
          加入房间
        </button>
        <button v-else @click="hangup" class="btn btn-danger">挂断</button>

        <button
          v-if="isConnected"
          @click="toggleAudio"
          :class="['btn', audioEnabled ? 'btn-success' : 'btn-warning']"
        >
          {{ audioEnabled ? '🎤 静音' : '🎤 取消静音' }}
        </button>

        <button
          v-if="isConnected"
          @click="toggleVideo"
          :class="['btn', videoEnabled ? 'btn-success' : 'btn-warning']"
        >
          {{ videoEnabled ? '📹 关闭视频' : '📹 开启视频' }}
        </button>
      </div>

      <div class="status">
        <span>连接状态: </span>
        <span :class="['status-badge', isConnected ? 'status-connected' : 'status-disconnected']">
          {{ connectionState }}
        </span>
      </div>
    </div>

    <!-- 视频显示区 - 全屏远程视频 + 悬浮本地视频 -->
    <div class="video-main-container">
      <!-- 主视频区域：对方的视频（可标注） -->
      <div class="main-video-wrapper">
        <div class="video-header">
          <div class="header-left">
            <span class="status-indicator" :class="{ active: isInCall }"></span>
            <h2>远程视频（可标注指导）</h2>
          </div>
          <div class="header-right">
            <span class="connection-status">{{ connectionState }}</span>
          </div>
        </div>

        <AnnotationCanvas
          ref="remoteAnnotationRef"
          :stream="remoteStream"
          @annotation="sendAnnotation"
          @ai-detection="sendAiDetection"
          class="main-video"
        />
      </div>

      <!-- 小窗口：本地视频 -->
      <div class="local-video-pip">
        <div class="pip-header">
          <span>我的画面</span>
        </div>
        <video
          ref="localVideoRef"
          autoplay
          muted
          playsinline
          class="pip-video"
        ></video>
      </div>
    </div>

    <!-- 使用说明 -->
    <div class="instructions">
      <h3>使用说明:</h3>
      <ol>
        <li>输入相同的房间号</li>
        <li>点击"加入房间"按钮</li>
        <li>允许浏览器访问摄像头和麦克风</li>
        <li>等待其他用户加入即可开始通话</li>
      </ol>
    </div>
  </div>
</template>


<script setup lang="ts">
//@ts-nocheck
import { ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useSignalingStore } from '../stores/signaling'
import { SignalingService } from '../services/SignalingService'
import { WebRTCService } from '../services/WebRTCService'
import AnnotationCanvas from '../components/AnnotationCanvas.vue'
import type { AnnotationData } from '../types/annotation'
import { getIceServers } from '@/api/xinlingfuwujiekou.ts'

// 状态管理
const roomId = ref('')
const userId = ref('')
const isConnected = ref(false)
const isInCall = ref(false)
const connectionState = ref('未连接')
const audioEnabled = ref(true)
const videoEnabled = ref(true)

// 视频元素引用
const localVideoRef = ref<HTMLVideoElement | null>(null)
// remoteVideoRef 不需要了，远程视频由 AnnotationCanvas 组件管理

// 媒体流引用
const localStream = ref<MediaStream | null>(null)
const remoteStream = ref<MediaStream | null>(null)

// 标注组件引用
const localAnnotationRef = ref<InstanceType<typeof AnnotationCanvas>>()
const remoteAnnotationRef = ref<InstanceType<typeof AnnotationCanvas>>()

// 服务实例
let signalingService: SignalingService | null = null
let webrtcService: WebRTCService | null = null

// 🔧 保存hangup监听器的引用，以便清理时移除
let hangupHandler: ((message: any) => void) | null = null
let annotationHandler: ((message: any) => void) | null = null

// 🔧 呼叫中（等待对方接听）的临时监听与超时
let pendingCallAcceptedHandler: ((message: any) => void) | null = null
let pendingCallRejectedHandler: ((message: any) => void) | null = null
let pendingCallTimeout: number | null = null

const clearPendingCall = () => {
  if (pendingCallAcceptedHandler && signalingService) {
    signalingService.off('call_accepted', pendingCallAcceptedHandler)
  }
  if (pendingCallRejectedHandler && signalingService) {
    signalingService.off('call_rejected', pendingCallRejectedHandler)
  }
  pendingCallAcceptedHandler = null
  pendingCallRejectedHandler = null
  if (pendingCallTimeout !== null) {
    window.clearTimeout(pendingCallTimeout)
    pendingCallTimeout = null
  }
}

// 🔧 统一释放本地媒体：停止所有轨道并清理引用/视频元素绑定
// 挂断、路由离开、页面刷新/关闭、重拨前都走这里，避免旧流占住摄像头导致 NotReadableError
const releaseLocalMedia = (reason = '') => {
  const streams = new Set<MediaStream>()
  if (localStream.value) streams.add(localStream.value)
  const svcStream = (webrtcService as any)?.localStream as MediaStream | undefined
  if (svcStream) streams.add(svcStream)

  streams.forEach((stream) => {
    stream.getTracks().forEach((track) => {
      if (track.readyState !== 'ended') track.stop()
      console.log('🛑 释放本地轨道:', track.kind, '状态:', track.readyState, reason ? `(${reason})` : '')
    })
  })

  localStream.value = null
  if (webrtcService) (webrtcService as any).localStream = null

  if (localVideoRef.value) {
    try {
      localVideoRef.value.pause()
    } catch {
      /* 元素可能已卸载 */
    }
    localVideoRef.value.srcObject = null
    localVideoRef.value.load()
  }
}

// 🔧 页面刷新/关闭时的兜底释放（此时 Vue 的 onUnmounted 不一定会触发）
const handlePageHide = () => {
  console.log('🧹 页面刷新/关闭，释放本地媒体设备')
  try {
    if (webrtcService) {
      webrtcService.dispose()
      webrtcService = null
    }
  } catch (error) {
    console.warn('清理 WebRTCService 失败:', error)
  }
  releaseLocalMedia('pagehide')
}

// 获取路由实例（必须在setup顶层）
const route = useRoute()
const router = useRouter()
const signalingStore = useSignalingStore()

// 从URL获取参数并自动连接
onMounted(async () => {
  // 从路由获取参数
  const skipConnection = route.query.skipConnection === 'true'
  roomId.value = (route.query.roomId as string) || ''
  let remoteUserId = route.query.remoteUserId as string

  // 必须从localStorage获取当前用户（与登录时一致）
  const currentUser = localStorage.getItem('user')
  if (currentUser) {
    const user = JSON.parse(currentUser)
	console.log("currentUser===>", user);
    userId.value = user.id
    console.log('✅ 使用已登录用户ID:', userId.value)
  } else {
    console.error('❌ 未找到登录用户信息')
    alert('请先登录')
    return
  }
  // 🔧 检查sessionStorage中是否有活跃通话（页面刷新后的恢复）
  const activeCallStr = sessionStorage.getItem('activeCall')
  console.info("activeCallStr====>", activeCallStr);
  let isRefreshRecovery = false

  if (activeCallStr) {
    try {
      const activeCall = JSON.parse(activeCallStr)
	  console.info("activeCall====>", activeCall);
      // 🔧 检查是否匹配当前用户
      if (activeCall.userId === userId.value) {
        console.log('🔄 检测到页面刷新，尝试恢复通话状态')
        isRefreshRecovery = true

        // 🔧 优先使用sessionStorage中的信息（更可靠）
        if (activeCall.roomId && activeCall.remoteUserId) {
          roomId.value = activeCall.roomId
          remoteUserId = activeCall.remoteUserId

          // 🔧 始终更新URL参数（确保URL与sessionStorage一致）
          if (route.query.roomId !== roomId.value || route.query.remoteUserId !== remoteUserId) {
            router.replace({
              name: 'videocall',
              query: {
                roomId: roomId.value,
                remoteUserId: remoteUserId,
                skipConnection: 'true'  // 标记复用连接
              }
            })
            console.log('✅ 已更新URL参数以恢复通话状态')
          }
          console.log('✅ 从sessionStorage恢复通话信息:', {
            roomId: roomId.value,
            remoteUserId: remoteUserId,
            isInitiator: activeCall.isInitiator
          })
        }
      } else {
        console.warn('⚠️ sessionStorage中的通话信息不匹配当前用户，清除')
        sessionStorage.removeItem('activeCall')
      }
    } catch (error) {
      console.error('❌ 解析activeCall失败:', error)
      sessionStorage.removeItem('activeCall')
    }
  }

  // 🔧 判断连接方式
  // 如果刷新恢复或skipConnection标记，尝试复用连接；否则如果有roomId，创建新连接
  if (isRefreshRecovery || skipConnection) {
    console.log('🔄 尝试复用或重新建立连接...', { isRefreshRecovery, skipConnection })

    // 尝试使用全局SignalingService
    if (signalingStore.signalingService) {
      const ws = (signalingStore.signalingService as any).ws
      // 🔧 检查WebSocket连接状态
      if (ws && ws.readyState === WebSocket.OPEN) {
        console.log('✅ 复用现有WebSocket连接（已连接）')
        signalingService = signalingStore.signalingService
        await setupWebRTCWithExistingConnection()
        return  // 🔧 成功连接，直接返回
      } else {
        console.warn('⚠️ WebSocket连接已断开（状态:', ws?.readyState, '），重新连接...')
      }
    } else {
      console.warn('⚠️ 全局SignalingService不存在，需要重新连接...')
    }

    // WebSocket已断开或不存在，需要重新连接
    console.log('🔧 调用reconnectAndSetup()重新连接...')
    await reconnectAndSetup()

  } else if (roomId.value) {
    // 方案B：没有匹配的 activeCall 时不再盲目 join 房间
    if (remoteUserId) {
      console.log('📞 无通话上下文，按呼叫流程向对方发起:', remoteUserId)
      await startCallToRemote(remoteUserId)
    } else {
      console.warn('⚠️ 缺少对方用户信息，无法发起呼叫')
      alert('缺少通话信息，请从设备列表发起或被叫接听')
      router.replace({ name: 'devices' })
    }
  } else {
    console.warn('⚠️ 没有房间ID且未检测到刷新恢复，无法建立连接')
    console.warn('  - roomId:', roomId.value)
    console.warn('  - remoteUserId:', remoteUserId)
    console.warn('  - activeCall:', activeCallStr)
  }
})

// 设置WebRTC回调
const setupWebRTCCallbacks = () => {
  if (!webrtcService || !signalingService) return

  webrtcService.onLocalStream((stream) => {
    console.log('✅ 本地流已获取, tracks:', stream.getTracks().length)
    localStream.value = stream
    if (localVideoRef.value) {
      localVideoRef.value.srcObject = stream
      console.log('✅ 本地视频元素已绑定')
    }
  })

  webrtcService.onRemoteStream((stream) => {
    console.log('✅ 远程流已获取, tracks:', stream.getTracks().length)
    stream.getTracks().forEach(track => {
      console.log(`  - Track: ${track.kind}, enabled: ${track.enabled}, readyState: ${track.readyState}`)
    })

    // 🔧 只需设置 remoteStream，AnnotationCanvas 组件会自动通过 watch 绑定视频
    remoteStream.value = stream
    console.log('✅ 远程流已设置，AnnotationCanvas 将自动显示')

    // 🔧 使用ref检查视频状态（带重试机制）
    const checkVideoStatus = (attempt = 0, maxAttempts = 10) => {
      // 等待一段时间让Vue渲染完成
      setTimeout(() => {
        // 🔧 优先使用ref访问，更可靠
        let videoElement: HTMLVideoElement | null = null

        // 方法1：通过ref访问AnnotationCanvas组件内部的video元素
        if (remoteAnnotationRef.value && typeof (remoteAnnotationRef.value as any).getVideoElement === 'function') {
          videoElement = (remoteAnnotationRef.value as any).getVideoElement()
        }

        // 方法2：如果ref方法失败，尝试querySelector（作为备用）
        if (!videoElement) {
          videoElement = document.querySelector('.annotation-container video') as HTMLVideoElement
        }

        if (videoElement) {
          console.log(`✅ 找到远程视频元素 (尝试 ${attempt + 1}/${maxAttempts}):`)
          console.log('  - srcObject:', videoElement.srcObject)
          console.log('  - paused:', videoElement.paused)
          console.log('  - readyState:', videoElement.readyState)
          console.log('  - videoWidth x videoHeight:', videoElement.videoWidth, 'x', videoElement.videoHeight)

          if (videoElement.paused && videoElement.readyState >= 2) {
            console.warn('⚠️ 视频处于暂停状态，尝试播放...')
            videoElement.play().catch(err => console.error('播放失败:', err))
          }
        } else {
          // 如果还没找到，且还有重试次数，继续重试
          if (attempt < maxAttempts - 1) {
            console.log(`⏳ 远程视频元素尚未渲染，${500}ms后重试 (${attempt + 1}/${maxAttempts})`)
            checkVideoStatus(attempt + 1, maxAttempts)
          } else {
            console.warn(`⚠️ 未找到远程视频元素（已重试${maxAttempts}次），可能AnnotationCanvas组件尚未挂载`)
            console.warn('   提示：如果视频正常显示，可以忽略此警告')
          }
        }
      }, attempt === 0 ? 500 : 500) // 第一次等待500ms，后续每次500ms
    }

    // 开始检查（最多重试10次，总共约5秒）
    checkVideoStatus()
  })

  // 监听标注消息
  annotationHandler = (message: any) => {
    console.log('收到标注消息:', message)
    if (remoteAnnotationRef.value && message.data) {
      remoteAnnotationRef.value.receiveAnnotation(message.data)
    }
  }
  signalingService.on('annotation', annotationHandler)

  // 监听挂断消息
  hangupHandler = (message: any) => {
    console.log('📞 收到挂断消息:', message)
    // 对方挂断，清理资源并返回主页
    handleHangup(false)  // false表示是对方挂断，不需要发送消息
  }
  signalingService.on('hangup', hangupHandler)

  webrtcService.onConnectionStateChange((state) => {
    console.log('🔗 连接状态变化:', state)
    connectionState.value = state
    if (state === 'connected') {
      isInCall.value = true
      console.log('✅ WebRTC连接已建立！')
    } else if (state === 'disconnected' || state === 'failed' || state === 'closed') {
      isInCall.value = false
      console.warn('❌ WebRTC连接断开:', state)
    }
  })

  // 🔧 暴露到全局供调试
  ;(window as any).__webrtcService = webrtcService
  ;(window as any).__signalingService = signalingService
  console.log('🛠️ 调试工具已挂载到 window.__webrtcService 和 window.__signalingService')
}

// 初始化WebRTC但不发送join消息
const initializeWebRTCWithoutJoin = async () => {
  if (!webrtcService) {
    throw new Error('WebRTCService未初始化')
  }

  const service: any = webrtcService

  // 手动设置roomId和userId
  service.roomId = roomId.value
  service.userId = userId.value

  // 🔧 复用守卫：已有存活轨道则直接复用，避免重复 getUserMedia 占住设备
  const existing = localStream.value
  if (existing && existing.getTracks().some((track) => track.readyState === 'live')) {
    console.log('♻️ 复用已有本地媒体流，跳过 getUserMedia, tracks:', existing.getTracks().length)
    service.localStream = existing
    if (service.onLocalStreamCallback) service.onLocalStreamCallback(existing)
    return
  }
  if (existing) {
    console.warn('⚠️ 已有本地流但轨道已结束，清理后重新获取')
    existing.getTracks().forEach((track) => {
      if (track.readyState !== 'ended') track.stop()
    })
    localStream.value = null
  }

  console.log('📹 请求摄像头和麦克风权限...')

  try {
    // 获取本地媒体流（添加更好的错误处理）
    const stream = await navigator.mediaDevices.getUserMedia({
      video: {
        width: { ideal: 1280 },
        height: { ideal: 720 },
      },
      audio: {
        echoCancellation: true,
        noiseSuppression: true,
      },
    })

    // 设置localStream到WebRTCService
    service.localStream = stream

    // 触发本地流回调
    if (service.onLocalStreamCallback) {
      service.onLocalStreamCallback(stream)
    }

    console.log('✅ 本地媒体流已获取（无join消息）, tracks:', stream.getTracks().length)
  } catch (error: any) {
    console.error('❌ 获取媒体流失败:', error)

    // 提供更友好的错误提示
    let errorMessage = '无法访问摄像头和麦克风'
    if (error.name === 'NotAllowedError' || error.name === 'PermissionDeniedError') {
      errorMessage = '请允许浏览器访问摄像头和麦克风权限'
    } else if (error.name === 'NotFoundError' || error.name === 'DevicesNotFoundError') {
      errorMessage = '未找到摄像头或麦克风设备'
    } else if (error.name === 'NotReadableError' || error.name === 'TrackStartError') {
      errorMessage = '摄像头或麦克风被其他应用占用'
    }

    alert(`${errorMessage}，请刷新页面重试`)
    throw error
  }
}

// 等待WebSocket连接就绪
async function waitForWebSocketConnection(maxAttempts = 30): Promise<boolean> {
  for (let i = 0; i < maxAttempts; i++) {
    if (signalingService && (signalingService as any).ws?.readyState === WebSocket.OPEN) {
      console.log('✅ WebSocket已连接')
      return true
    }
    console.log(`⏳ 等待WebSocket连接... (${i + 1}/${maxAttempts})`)
    await new Promise(resolve => setTimeout(resolve, 500))
  }
  return false
}

// 使用现有连接设置WebRTC
async function setupWebRTCWithExistingConnection() {
  if (!signalingService) {
    console.error('❌ SignalingService不存在')
    alert('信令服务未连接，请刷新页面重试')
    router.push({ name: 'devices' })
    return
  }

  try {
    console.log('🔧 开始设置WebRTC连接...')

    // 🔧 先清理旧的WebRTC资源（防止多次接听时资源累积）
    if (webrtcService) {
      console.warn('⚠️ 发现旧的WebRTCService，先清理')
      webrtcService.dispose()
      webrtcService = null
      console.log('✅ 旧的WebRTCService已清理')
    }

    // 🔧 清理旧的本地流
    if (localStream.value) {
      console.warn('⚠️ 发现旧的本地流，先停止')
      localStream.value.getTracks().forEach(track => {
        track.stop()
        console.log('🛑 停止旧轨道:', track.kind)
      })
      localStream.value = null
      console.log('✅ 旧的本地流已清理')
    }

    // 🔧 清理旧的远程流
    if (remoteStream.value) {
      console.warn('⚠️ 发现旧的远程流，先清理')
      remoteStream.value.getTracks().forEach(track => track.stop())
      remoteStream.value = null
      console.log('✅ 旧的远程流已清理')
    }

    // 等待WebSocket连接就绪
    console.log('⏳ 等待WebSocket连接就绪...')
    const wsConnected = await waitForWebSocketConnection()
    if (!wsConnected) {
      console.error('❌ WebSocket连接超时')
      alert('WebSocket连接失败，请刷新页面重试')
      router.push({ name: 'devices' })
      return
    }
    console.log('✅ WebSocket连接已就绪')

    // 获取 ICE 服务器配置
    console.log('🌐 获取ICE服务器配置...')
    const iceServers = await fetchIceServers()
    console.log('✅ ICE服务器配置已获取')

    // 创建 WebRTC 服务（使用现有的SignalingService）
    webrtcService = new WebRTCService(signalingService, { iceServers })
    console.log('✅ WebRTCService已创建')

    // 设置回调
    setupWebRTCCallbacks()
    console.log('✅ WebRTC回调已设置')

    // 🔧 检查是否是呼叫发起方（在获取媒体流之前检查）
    const activeCallStr = sessionStorage.getItem('activeCall')
    let isInitiator = false
    if (activeCallStr) {
      const activeCall = JSON.parse(activeCallStr)
      isInitiator = activeCall.isInitiator || false
      console.log('📋 通话角色:', isInitiator ? 'Web是呼叫发起方(Offer)' : 'Web是接听方(Answer)')
    }

    // 🔧 先获取本地媒体流（无论是否发起方都需要）
    console.log('📹 请求摄像头和麦克风权限...')
    try {
      await initializeWebRTCWithoutJoin()
      console.log('✅ 本地媒体流已获取')
    } catch (error: any) {
      console.error('❌ 获取本地媒体流失败:', error)
      // 如果获取失败，跳转回主页
      // initializeWebRTCWithoutJoin已经显示了错误提示
      router.push({ name: 'devices' })
      return
    }

    isConnected.value = true
    console.log('✅ WebRTC已准备好')

    const remoteUserId = route.query.remoteUserId as string
    if (remoteUserId) {
      if (isInitiator) {
        // 🔧 Web是呼叫发起方，先发送peer_ready等待Android准备好，然后发送offer
        console.log('📤 Web作为呼叫发起方，准备发送offer')

        // 🔧 确保WebRTCService有正确的通话信息
        webrtcService.setCallInfo(roomId.value, userId.value, remoteUserId)

        // 🔧 确保本地流已设置到WebRTCService
        if (localStream.value) {
          webrtcService.setLocalStream(localStream.value)
        } else {
          console.error('❌ 本地流未获取，无法创建PeerConnection')
          alert('本地媒体流获取失败，请刷新页面重试')
          router.push({ name: 'devices' })
          return
        }

        // 创建PeerConnection（包含本地流）
        webrtcService.createPeerConnection()
        console.log('✅ PeerConnection已创建（包含本地流）')

        // 等待PeerConnection初始化完成
        await new Promise(resolve => setTimeout(resolve, 500))

        // 🔧 先发送peer_ready通知Android端Web已准备好
        // Android端收到peer_ready后会创建PeerConnection并等待offer
        // 🔧 检查是否是重新连接（页面刷新）
        const activeCallStrForInitiator = sessionStorage.getItem('activeCall')
        const isReconnectForInitiator = activeCallStrForInitiator !== null

        console.log('📤 发送peer_ready消息...', isReconnectForInitiator ? '(重新连接)' : '(新连接)')
        signalingService.send({
          type: 'peer_ready',
          roomId: roomId.value,
          senderId: userId.value,
          data: {
            toUserId: remoteUserId,
            reconnect: isReconnectForInitiator  // 标记是否是重新连接
          }
        })
        console.log('✅ peer_ready已发送，等待Android准备好')

        // 等待Android创建PeerConnection（Android会在1.5秒后等待offer）
        // 但Android实际上是等待peer_ready后发送offer，这里需要修正
        // 实际上，当Web是发起方时，应该直接发送offer，Android应该能处理
        // 但我们先等待一小段时间，确保Android端的PeerConnection已创建
        await new Promise(resolve => setTimeout(resolve, 1000))

        // 创建并发送offer
        await webrtcService.createOffer()
        console.log('✅ Offer已发送给Android')
      } else {
        // Web是接听方，创建PeerConnection，然后发送peer_ready等待对方的offer
        console.log('📢 Web作为接听方，准备接收Android的offer')

        // 🔧 确保WebRTCService有正确的通话信息
        webrtcService.setCallInfo(roomId.value, userId.value, remoteUserId)

        // 🔧 确保本地流已设置到WebRTCService
        if (localStream.value) {
          webrtcService.setLocalStream(localStream.value)
        } else {
          console.error('❌ 本地流未获取，无法创建PeerConnection')
          alert('本地媒体流获取失败，请刷新页面重试')
          router.push({ name: 'devices' })
          return
        }

        // 🔧 先创建PeerConnection（会自动添加本地流），这样收到offer时就能立即处理
        console.log('🔧 创建PeerConnection...')
        webrtcService.createPeerConnection()
        console.log('✅ PeerConnection已创建（包含本地流），等待Android的offer')

        // 等待PeerConnection初始化完成
        await new Promise(resolve => setTimeout(resolve, 500))

        // 发送peer_ready通知Android端Web已准备好
        // 🔧 检查是否是重新连接（页面刷新）
        const activeCallStr = sessionStorage.getItem('activeCall')
        const isReconnect = activeCallStr !== null

        console.log('📤 发送peer_ready消息...', isReconnect ? '(重新连接)' : '(新连接)')
        signalingService.send({
          type: 'peer_ready',
          roomId: roomId.value,
          senderId: userId.value,
          data: {
            toUserId: remoteUserId,
            reconnect: isReconnect  // 标记是否是重新连接
          }
        })
        console.log('✅ peer_ready已发送，等待Android的offer')

        // 设置超时检测，如果30秒内没收到offer，提示用户
        setTimeout(() => {
          if (!isInCall.value && isConnected.value) {
            console.warn('⚠️ 30秒内未收到Android的offer，可能连接有问题')
            // 不自动挂断，让用户决定
          }
        }, 30000)
      }
    }
  } catch (error: any) {
    console.error('❌ 设置WebRTC失败:', error)
    let errorMessage = '设置WebRTC失败'
    if (error?.message) {
      errorMessage += ': ' + error.message
    }
    alert(errorMessage + '，请刷新页面重试')
    router.push({ name: 'devices' })
  }
}

// 🔧 重新连接并恢复通话（页面刷新后使用）
async function reconnectAndSetup() {
  console.log('🔄 开始重新连接并恢复通话...')

  try {
    // 获取当前用户信息用于重新登录
    const currentUser = localStorage.getItem('user')
    if (!currentUser) {
      throw new Error('未找到用户信息')
    }
    const user = JSON.parse(currentUser)

    // 检查是否有全局SignalingService，如果没有则创建新的
    if (!signalingStore.signalingService) {
      console.log('📡 创建新的SignalingService...')
      const wsUrl =import.meta.env.VITE_VIDEO_URL
      signalingService = new SignalingService(wsUrl)
      signalingStore.signalingService = signalingService
    } else {
      console.log('📡 复用现有的SignalingService')
      signalingService = signalingStore.signalingService
    }

    // 检查WebSocket连接状态，如果断开则重新连接
    if (!signalingService) {
      throw new Error('SignalingService不存在')
    }

    const ws = (signalingService as any).ws
    if (!ws || ws.readyState !== WebSocket.OPEN) {
      console.log('🔌 WebSocket已断开，重新连接...')
      await signalingService.connect()

      // 重新登录
      signalingService.login(
        user.id.toString(),
        user.userName,
        user.displayName,
        user.deviceType || 'WEB'
      )
      console.log('✅ 已重新登录')

      // 等待登录完成
      await new Promise(resolve => setTimeout(resolve, 500))
    } else {
      console.log('✅ WebSocket仍然连接中')
    }

    // 设置WebRTC连接
    await setupWebRTCWithExistingConnection()

    // 🔧 通知对方Web端已重新连接（页面刷新后）
    // 注意：这里不立即发送peer_ready，而是等待setupWebRTCWithExistingConnection完成
    // 因为setupWebRTCWithExistingConnection会根据角色决定是否发送offer
    // 如果是接听方，setupWebRTCWithExistingConnection会发送peer_ready等待Android的offer
    // 如果是发起方，setupWebRTCWithExistingConnection会发送peer_ready然后发送offer
    // 所以这里不需要额外发送peer_ready，setupWebRTCWithExistingConnection已经处理了
    console.log('✅ WebRTC已重新设置，等待setupWebRTCWithExistingConnection发送peer_ready')

  } catch (error: any) {
    console.error('❌ 重新连接失败:', error)
    alert('重新连接失败: ' + error.message)
    router.push({ name: 'devices' })
  }
}
// 发起呼叫：与设备列表一致，先发 call，等对方接听后再建立 WebRTC
async function startCallToRemote(remoteUserId: string) {
  if (!roomId.value) {
    alert('请输入房间号')
    return
  }
  if (pendingCallAcceptedHandler) {
    console.warn('⚠️ 已有呼叫正在进行中，忽略重复发起')
    return
  }

  const currentUser = localStorage.getItem('user')
  if (!currentUser) {
    alert('请先登录')
    router.replace({ name: 'devices' })
    return
  }
  const user = JSON.parse(currentUser)

  try {
    // 🔧 发起新呼叫前先释放旧资源，避免旧流占住摄像头（NotReadableError）
    if (webrtcService) {
      console.warn('⚠️ 发起呼叫前发现旧的 WebRTCService，先清理')
      try {
        webrtcService.dispose()
      } catch (error) {
        console.warn('清理旧 WebRTCService 失败:', error)
      }
      webrtcService = null
    }
    releaseLocalMedia('发起呼叫前清理')
    remoteStream.value = null

    // 复用或创建信令连接
    if (!signalingService || !signalingService.isConnected()) {
      const existing = signalingStore.signalingService
      if (existing && existing.isConnected()) {
        console.log('✅ 复用现有信令连接')
        signalingService = existing
      } else {
        if (signalingService) {
          try {
            signalingService.disconnect()
          } catch (error) {
            console.warn('断开旧 SignalingService 失败:', error)
          }
        }
        const wsUrl = import.meta.env.VITE_VIDEO_URL
        signalingService = new SignalingService(wsUrl)
        signalingStore.signalingService = signalingService
        await signalingService.connect()
        signalingService.login(
          String(user.id),
          user.userName,
          user.displayName || user.userName,
          user.deviceType || 'WEB'
        )
        await new Promise((resolve) => setTimeout(resolve, 500))
      }
    }

    if (!signalingService) {
      throw new Error('SignalingService 初始化失败')
    }

    // 与 Android 保持一致的房间号规则：呼叫方在前
    const callRoomId = `room_${user.id}_${remoteUserId}`
    roomId.value = callRoomId
    connectionState.value = '正在呼叫...'

    pendingCallAcceptedHandler = async (message: any) => {
      console.log('✅ 对方已接听:', message)
      clearPendingCall()
      sessionStorage.setItem('activeCall', JSON.stringify({
        roomId: callRoomId,
        remoteUserId,
        userId: user.id,
        isInitiator: true,
      }))
      try {
        await setupWebRTCWithExistingConnection()
      } catch (error) {
        console.error('❌ 接听后建立连接失败:', error)
        connectionState.value = '未连接'
      }
    }
    pendingCallRejectedHandler = (message: any) => {
      console.log('❌ 对方拒绝接听:', message)
      clearPendingCall()
      connectionState.value = '未连接'
      alert('对方拒绝了您的呼叫')
      router.replace({ name: 'devices' })
    }
    signalingService.on('call_accepted', pendingCallAcceptedHandler)
    signalingService.on('call_rejected', pendingCallRejectedHandler)
    pendingCallTimeout = window.setTimeout(() => {
      if (!pendingCallAcceptedHandler) return
      console.warn('⏰ 呼叫超时，对方未接听')
      clearPendingCall()
      connectionState.value = '未连接'
      alert('对方未接听')
      router.replace({ name: 'devices' })
    }, 30000)

    console.log('📞 发送呼叫请求:', { callRoomId, remoteUserId })
    signalingService.send({
      type: 'call',
      roomId: callRoomId,
      senderId: String(user.id),
      data: {
        from: String(user.id),
        to: remoteUserId,
        callerName: user.displayName || user.userName,
        roomId: callRoomId,
      },
    })
  } catch (error) {
    console.error('发起呼叫失败:', error)
    clearPendingCall()
    connectionState.value = '未连接'
    alert('发起呼叫失败: ' + error)
  }
}

// 兼容原“加入房间”按钮：不再裸 join，统一走呼叫流程
async function connectSignaling() {
  if (!roomId.value) {
    alert('请输入房间号')
    return
  }
  const remoteUserId = route.query.remoteUserId as string
  if (!remoteUserId) {
    alert('缺少对方用户信息，请从设备列表发起呼叫')
    router.replace({ name: 'devices' })
    return
  }
  await startCallToRemote(remoteUserId)
}

// 获取 ICE 服务器配置
async function fetchIceServers(): Promise<RTCIceServer[]> {
  try {
     const response = await  getIceServers()
    return response.data.data.iceServers
  } catch (error) {
    console.error('获取 ICE 服务器配置失败:', error)
    // 使用默认配置（包含 TURN 服务器以支持跨网段连接）
    return [
      { urls: 'stun:stun.l.google.com:19302' },
      { urls: 'stun:stun1.l.google.com:19302' },
      {
        urls: 'turn:openrelay.metered.ca:80',
        username: 'openrelayproject',
        credential: 'openrelayproject'
      },
      {
        urls: 'turn:openrelay.metered.ca:443',
        username: 'openrelayproject',
        credential: 'openrelayproject'
      }
    ]
  }
}

// 挂断通话
// 发送标注数据
const sendAnnotation = (data: AnnotationData) => {
  if (!signalingService) {
    console.warn('标注发送失败: 信令服务未连接')
    return
  }

  if (!isConnected.value) {
    console.warn('标注发送失败: 未加入房间')
    return
  }

  // 🔧 获取远程用户ID（Android端）
  const remoteUserId = route.query.remoteUserId as string
  if (!remoteUserId) {
    console.warn('标注发送失败: 未找到远程用户ID')
    return
  }

  const message = {
    type: 'annotation',
    roomId: roomId.value,
    senderId: userId.value,
    targetId: remoteUserId,  // 🔧 添加targetId确保消息正确路由到Android端
    data
  }

  console.log('📤 发送标注消息:', message)
  console.log('  - action:', data.action)
  console.log('  - toolType:', data.toolType)
  console.log('  - points:', data.points?.length || 0)

  signalingService.send(message)
}

// ===== AI 识别结果回传眼镜端（第一期：单样式、无开关） =====
// 编译期开关：置为 false 并重新构建即完全回到现状
const AI_SYNC_ENABLED = true
const AI_SYNC_MESSAGE_TYPE = 'annotation'   // 后端白名单限制，暂复用 annotation 通道
const AI_SYNC_ACTION = 'ai-detection'       // 与人工标注 action 不冲突
const AI_SYNC_MIN_INTERVAL = 500   // 最小发送间隔（ms），丢弃过期帧
// 眼镜端 2s 收不到新结果就会清空识别框：因此不做“结果未变化就不发”的去重，
// 每帧推理结果都发送（受上面的最小间隔约束），保证静止目标也能持续显示。
let aiSyncLastSentAt = 0
let aiSyncLastSentEmpty = true
// 诊断计数：定位“眼镜端收不到结果”到底卡在发送条件还是链路
const aiSendStats: Record<string, number> = {
  attempt: 0, sent: 0, skipInterval: 0, skipSame: 0, skipEmpty: 0, skipNotReady: 0, emptyFrames: 0,
}
let aiSendStatsAt = 0

const resetAiSyncState = () => {
  aiSyncLastSentAt = 0
  aiSyncLastSentEmpty = true
}

const sendAiDetection = (payload: any) => {
  if (!AI_SYNC_ENABLED) return
  aiSendStats.attempt += 1
  const now = Date.now()
  if (now - aiSendStatsAt > 3000) {
    aiSendStatsAt = now
    console.log('📊 AI发送统计', JSON.stringify(aiSendStats),
      'connected=', isConnected.value, 'state=', connectionState.value,
      'svc=', !!signalingService, 'target=', route.query.remoteUserId)
  }
  if (!signalingService || !isConnected.value) {
    aiSendStats.skipNotReady += 1
    return
  }

  const remoteUserId = route.query.remoteUserId as string
  if (!remoteUserId) {
    aiSendStats.skipNotReady += 1
    return
  }

  if (now - aiSyncLastSentAt < AI_SYNC_MIN_INTERVAL) {
    aiSendStats.skipInterval += 1
    return
  }

  const objects: any[] = payload?.objects || []
  if (objects.length === 0) aiSendStats.emptyFrames += 1
  // 眼镜端 2s 收不到新结果就会清空识别框，所以目标静止时也必须持续发送：
  // 非空结果每帧都发（仅受 500ms 最小间隔约束），空结果只在“由有变无”时发一次。
  if (objects.length === 0 && aiSyncLastSentEmpty) {
    aiSendStats.skipEmpty += 1
    return
  }

  aiSendStats.sent += 1
  console.log('📤 AI发送 seq=', payload?.seq, 'objects=', objects.length,
    'gap=', now - aiSyncLastSentAt, 'ms')

  aiSyncLastSentAt = now
  aiSyncLastSentEmpty = objects.length === 0

  signalingService.send({
    // 服务器 SignalingHandler 只转发白名单内的消息类型（新增类型会被回 UNKNOWN_TYPE），
    // 因此第一期复用 annotation 通道，以 action 区分；既有 action 的行为完全不变。
    // 待后端加入 ai_detection 后，只需把下面这行改成 'ai_detection'。
    type: AI_SYNC_MESSAGE_TYPE,
    roomId: roomId.value,
    senderId: userId.value,
    targetId: remoteUserId,
    data: { action: AI_SYNC_ACTION, ...payload },
  })
}

// 挂断通话的通用处理函数
const handleHangup = (sendHangupMessage: boolean = true) => {
  console.log('📞 挂断通话，sendHangupMessage:', sendHangupMessage)
  resetAiSyncState()

  // 发送挂断消息给对方（如果是主动挂断）
  if (sendHangupMessage && signalingService && roomId.value && userId.value) {
    const remoteUserId = route.query.remoteUserId as string
    if (remoteUserId) {
      console.log('📤 发送挂断消息给:', remoteUserId)
      signalingService.hangup(userId.value, remoteUserId)
    }
  }

  // 清除远程流（AnnotationCanvas会自动处理）
  remoteStream.value = null

  // 🔧 清除标注层
  // 先发送clear消息给对方（如果是主动挂断）
  if (sendHangupMessage && signalingService && roomId.value && userId.value) {
    const remoteUserId = route.query.remoteUserId as string
    if (remoteUserId) {
      console.log('📤 发送清除标注消息给:', remoteUserId)
      const clearMessage = {
        type: 'annotation',
        roomId: roomId.value,
        senderId: userId.value,
        targetId: remoteUserId,
        data: {
          action: 'clear',
          timestamp: Date.now()
        }
      }
      signalingService.send(clearMessage)
    }
  }

  // 清除本地标注（无论是否主动挂断都要清除）
  if (remoteAnnotationRef.value) {
    try {
      remoteAnnotationRef.value.clear()
      console.log('✅ 远程视频标注已清除')
    } catch (error) {
      console.warn('清除远程标注失败:', error)
    }
  }

  if (localAnnotationRef.value) {
    try {
      localAnnotationRef.value.clear()
      console.log('✅ 本地视频标注已清除')
    } catch (error) {
      console.warn('清除本地标注失败:', error)
    }
  }

  // 清理WebRTC资源
  if (webrtcService) {
    webrtcService.dispose()
    webrtcService = null
    console.log('✅ WebRTCService 已清理')
  }

  // 停止本地媒体流（必须在dispose之后，因为dispose可能会使用stream）
  releaseLocalMedia('挂断')
  console.log('✅ 本地媒体流已完全停止')

  // 🔧 移除SignalingService的监听器（防止重复绑定）
  if (signalingService) {
    if (hangupHandler) {
      signalingService.off('hangup', hangupHandler)
      hangupHandler = null
      console.log('✅ hangup 监听器已移除')
    }
    if (annotationHandler) {
      signalingService.off('annotation', annotationHandler)
      annotationHandler = null
      console.log('✅ annotation 监听器已移除')
    }
  }

  // 重置状态
  isConnected.value = false
  isInCall.value = false
  connectionState.value = '未连接'

  // 🔧 清除sessionStorage中的通话信息（挂断时才清除，刷新时不清除）
  if (sendHangupMessage) {
    sessionStorage.removeItem('activeCall')
    console.log('✅ 已清除sessionStorage中的通话信息')
  } else {
    console.log('⚠️ 对方挂断，保留sessionStorage（以防需要恢复）')
  }

  // 清除roomId和userId（可选）
  roomId.value = ''

  // 跳转回设备列表页面（主页）
  console.log('🏠 返回设备列表页面')
  router.push({ name: 'devices' })
}

// 挂断按钮点击处理
const hangup = () => {
  handleHangup(true)  // true表示主动挂断，需要发送消息
}

// 切换音频
const toggleAudio = () => {
  if (webrtcService) {
    audioEnabled.value = webrtcService.toggleAudio()
  }
}

// 切换视频
const toggleVideo = () => {
  if (webrtcService) {
    videoEnabled.value = webrtcService.toggleVideo()
  }
}

// 组件卸载时清理（不发送消息，不跳转）
onUnmounted(() => {
  console.log('🧹 组件卸载，清理资源')
  window.removeEventListener('pagehide', handlePageHide)
  window.removeEventListener('beforeunload', handlePageHide)
  clearPendingCall()

  // 清理WebRTC资源
  if (webrtcService) {
    webrtcService.dispose()
    webrtcService = null
  }

  // 停止本地媒体流
  releaseLocalMedia('组件卸载')

  remoteStream.value = null

  // 注意：不发送hangup消息，不跳转页面（因为可能是路由切换）
})

// 🔧 页面刷新/关闭时兜底释放摄像头与麦克风
onMounted(() => {
  window.addEventListener('pagehide', handlePageHide)
  window.addEventListener('beforeunload', handlePageHide)
})
</script>


<style scoped>
.video-call-container {
  /* 由 LayoutPage.fill-viewport 分配高度：整页占满视口，视频区可伸缩 */
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 12px 20px 16px;
  overflow: hidden;
  font-family: Arial, sans-serif;
}

.video-call-container > h1 {
  flex: 0 0 auto;
  text-align: left;
  color: #333;
  font-size: 16px;
  margin: 0;
}

.control-panel {
  flex: 0 0 auto;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px 14px;
  padding: 10px 16px;
  border-radius: 10px;
  margin-bottom: 0;
  background: linear-gradient(135deg, #ffffff 0%, #f8f9fa 100%);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
  border: 1px solid rgba(0, 0, 0, 0.06);
}

.input-group {
  margin-bottom: 0;
  display: flex;
  align-items: center;
  gap: 6px;
}

.input-group label {
  display: inline-block;
  width: auto;
  font-weight: bold;
  color: #555;
}

.input-group input {
  padding: 8px 12px;
  border: 1px solid #ddd;
  border-radius: 4px;
  width: 300px;
  font-size: 14px;
}

.input-group input:disabled {
  background: #e9ecef;
  cursor: not-allowed;
}

.button-group {
  margin: 0;
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.btn {
  padding: 12px 24px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  position: relative;
  overflow: hidden;
}

.btn::before {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 0;
  height: 0;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.3);
  transform: translate(-50%, -50%);
  transition: width 0.6s, height 0.6s;
}

.btn:hover:not(:disabled)::before {
  width: 300px;
  height: 300px;
}

.btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 8px 16px rgba(0, 0, 0, 0.15);
}

.btn:active:not(:disabled) {
  transform: translateY(0);
}

.btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn-primary {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.btn-primary:hover:not(:disabled) {
  background: linear-gradient(135deg, #5568d3 0%, #63397a 100%);
}

.btn-danger {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
  color: white;
}

.btn-danger:hover:not(:disabled) {
  background: linear-gradient(135deg, #e67eeb 0%, #db3e51 100%);
}

.btn-success {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
  color: white;
}

.btn-success:hover:not(:disabled) {
  background: linear-gradient(135deg, #3a8fe0 0%, #00c8d8 100%);
}

.btn-warning {
  background: linear-gradient(135deg, #fa709a 0%, #fee140 100%);
  color: white;
}

.btn-warning:hover:not(:disabled) {
  background: linear-gradient(135deg, #e05681 0%, #e4c22d 100%);
}

.status {
  margin: 0;
  display: flex;
  align-items: center;
  font-size: 14px;
  color: #666;
}

.status-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 12px;
  font-weight: bold;
  margin-left: 10px;
}

.status-connected {
  background: #d4edda;
  color: #155724;
}

.status-disconnected {
  background: #f8d7da;
  color: #721c24;
}

/* 主视频容器 - 占据剩余高度（高度由 flex 分配，不写死像素） */
.video-main-container {
  position: relative;
  flex: 1 1 auto;
  min-height: 240px;
  width: 100%;
  margin-bottom: 0;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
}

/* 主视频包装器 */
.main-video-wrapper {
  position: relative;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #1e1e1e 0%, #2d2d2d 100%);
}

/* 视频顶部标题栏 */
.video-header {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 60px;
  background: linear-gradient(180deg, rgba(0, 0, 0, 0.8) 0%, rgba(0, 0, 0, 0) 100%);
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 24px;
  z-index: 10;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-left h2 {
  margin: 0;
  color: white;
  font-size: 18px;
  font-weight: 500;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.5);
}

.status-indicator {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #6c757d;
  box-shadow: 0 0 0 4px rgba(108, 117, 125, 0.2);
  transition: all 0.3s ease;
}

.status-indicator.active {
  background: #28a745;
  box-shadow: 0 0 0 4px rgba(40, 167, 69, 0.3);
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%, 100% {
    box-shadow: 0 0 0 4px rgba(40, 167, 69, 0.3);
  }
  50% {
    box-shadow: 0 0 0 8px rgba(40, 167, 69, 0.1);
  }
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.connection-status {
  color: white;
  font-size: 14px;
  font-weight: 500;
  padding: 6px 14px;
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(10px);
  border-radius: 20px;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.3);
}

/* 主视频画面 */
.main-video {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

/* 画中画：本地视频小窗口 */
.local-video-pip {
  position: absolute;
  top: 80px;
  right: 24px;
  width: 240px;
  height: 180px;
  background: #000;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.4);
  border: 3px solid rgba(255, 255, 255, 0.15);
  z-index: 20;
  transition: all 0.3s ease;
}

.local-video-pip:hover {
  transform: scale(1.05);
  border-color: rgba(66, 185, 131, 0.6);
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.5);
}

.pip-header {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 32px;
  background: linear-gradient(180deg, rgba(0, 0, 0, 0.8) 0%, rgba(0, 0, 0, 0) 100%);
  display: flex;
  align-items: center;
  padding: 0 12px;
  z-index: 1;
}

.pip-header span {
  color: white;
  font-size: 12px;
  font-weight: 500;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.8);
}

.pip-video {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.instructions {
  flex: 0 0 auto;
  background: #e7f3ff;
  padding: 10px 16px;
  border-radius: 8px;
  border-left: 4px solid #007bff;
}

.instructions h3 {
  margin: 0;
  font-size: 14px;
  color: #007bff;
}

.instructions ol {
  margin: 6px 0 0;
  padding-left: 20px;
  display: flex;
  flex-wrap: wrap;
  gap: 4px 24px;
}

.instructions li {
  margin: 0;
  color: #555;
  font-size: 13px;
}

@media (max-width: 768px) {
  .video-main-container {
    min-height: 200px;
  }

  .local-video-pip {
    width: 160px;
    height: 120px;
    top: 70px;
    right: 16px;
  }

  .input-group input {
    width: 100%;
    max-width: 300px;
  }

  .button-group {
    flex-direction: column;
  }

  .btn {
    width: 100%;
  }
}

/* 矮屏优先保证视频可见：隐藏说明区 */
@media (max-height: 760px) {
  .instructions {
    display: none;
  }
}
</style>


