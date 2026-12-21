/**
 * WebRTC 服务
 * 负责 WebRTC 连接管理和媒体流处理
 */

import type { SignalingService } from './SignalingService'

export interface WebRTCConfig {
  iceServers: RTCIceServer[]
}

export class WebRTCService {
  private peerConnection: RTCPeerConnection | null = null
  private pendingIce: RTCIceCandidate[] = []
  private localStream: MediaStream | null = null
  private remoteStream: MediaStream | null = null
  private roomId: string = ''
  private userId: string = ''
  private remoteUserId: string = ''
  private isInitiator: boolean = false

  private onLocalStreamCallback?: (stream: MediaStream) => void
  private onRemoteStreamCallback?: (stream: MediaStream) => void
  private onConnectionStateChangeCallback?: (state: string) => void

  constructor(
    private signalingService: SignalingService,
    private config: WebRTCConfig,
  ) {
    this.setupSignalingHandlers()
  }

  /**
   * 设置信令处理器
   */
  private setupSignalingHandlers() {
    this.signalingService.on('joined', (message) => this.handleJoined(message))
    this.signalingService.on('new_user', (message) => this.handleNewUser(message))
    this.signalingService.on('offer', (message) => this.handleOffer(message))
    this.signalingService.on('answer', (message) => this.handleAnswer(message))
    this.signalingService.on('candidate', (message) => this.handleCandidate(message))
    this.signalingService.on('ice_candidate', (message) => this.handleCandidate(message))
    this.signalingService.on('user_left', (message) => this.handleUserLeft(message))
    this.signalingService.on('error', (message) => this.handleError(message))
  }

  /**
   * 加入房间
   */
  async joinRoom(roomId: string, userId: string): Promise<void> {
    this.roomId = roomId
    this.userId = userId

    // 获取本地媒体流
    await this.getLocalStream()

    // 发送加入房间消息
    this.signalingService.send({
      type: 'join',
      roomId: roomId,
      senderId: userId,
      data: {
        clientType: 'web',
      },
    })
  }

  /**
   * 离开房间
   */
  leaveRoom() {
    // 发送离开消息
    if (this.roomId && this.userId) {
      this.signalingService.send({
        type: 'leave',
        roomId: this.roomId,
        senderId: this.userId,
      })
    }

    // 关闭连接
    this.closeConnection()
  }

  /**
   * 获取本地媒体流
   */
  private async getLocalStream(): Promise<void> {
    try {
      this.localStream = await navigator.mediaDevices.getUserMedia({
        video: {
          width: { ideal: 1280 },
          height: { ideal: 720 },
        },
        audio: {
          echoCancellation: true,
          noiseSuppression: true,
        },
      })

      if (this.onLocalStreamCallback) {
        this.onLocalStreamCallback(this.localStream)
      }
    } catch (error) {
      console.error('Error getting local stream:', error)
      throw error
    }
  }

  /**
   * 创建 PeerConnection（内部方法）
   */
  private _createPeerConnection() {
    console.log('🔧 创建 PeerConnection...')
    // 使用自动选择最佳连接方式（STUN/TURN）
    const config: RTCConfiguration = {
      iceServers: this.config.iceServers,
      // 移除 iceTransportPolicy，让浏览器自动选择最佳连接方式
    }
    console.log('🔧 ICE服务器配置:', this.config.iceServers)
    this.peerConnection = new RTCPeerConnection(config)

    // 添加本地流
    if (this.localStream) {
      console.log('🔧 添加本地流到 PeerConnection, tracks:', this.localStream.getTracks().length)
      this.localStream.getTracks().forEach((track) => {
        console.log('  - 添加轨道:', track.kind, track.label)
        this.peerConnection!.addTrack(track, this.localStream!)
      })
      console.log('✅ 本地流已添加到 PeerConnection')
    } else {
      console.warn('⚠️ 本地流未设置，无法添加到 PeerConnection')
    }

    // 处理 ICE candidates
    let iceCandidatesSent = 0
    this.peerConnection.onicecandidate = (event) => {
      if (event.candidate) {
        iceCandidatesSent++
        console.log(`🔍 Web 生成 ICE Candidate #${iceCandidatesSent}:`, event.candidate.candidate)
        this.signalingService.send({
          type: 'ice_candidate',  // 🔧 改为 ice_candidate 与Android端保持一致
          roomId: this.roomId,
          senderId: this.userId,
          targetId: this.remoteUserId,
          data: {
            candidate: event.candidate.candidate,
            sdpMid: event.candidate.sdpMid,
            sdpMLineIndex: event.candidate.sdpMLineIndex,
            toUserId: this.remoteUserId,  // 🔧 添加 toUserId 字段
          },
        })
      } else {
        console.log(`✅ ICE候选收集完成，共发送 ${iceCandidatesSent} 个候选`)
      }
    }

    // 处理远程流
    this.peerConnection.ontrack = (event) => {
      console.log('🎥 收到远程轨道:', event.track.kind, '标签:', event.track.label)
      console.log('🎥 远程流数量:', event.streams?.length)
      
      // 🔧 Unified Plan 模式下，event.streams 可能为空，需要手动创建流
      if (event.streams && event.streams[0]) {
        this.remoteStream = event.streams[0]
        console.log('✅ 使用 event.streams[0] 作为远程流')
      } else {
        // 如果没有流，创建一个新的 MediaStream
        if (!this.remoteStream) {
          this.remoteStream = new MediaStream()
          console.log('🔧 创建新的 MediaStream 用于远程流')
        }
        // 添加轨道到远程流
        this.remoteStream.addTrack(event.track)
        console.log('✅ 轨道已添加到远程流:', event.track.kind)
      }
      
      console.log('✅ 远程流已设置, tracks:', this.remoteStream.getTracks().map(t => t.kind).join(', '))
      
      // 触发回调
      if (this.onRemoteStreamCallback) {
        this.onRemoteStreamCallback(this.remoteStream)
        console.log('✅ 远程流回调已触发')
      } else {
        console.warn('⚠️ 远程流回调未设置！')
      }
    }

    // 连接状态变化
    this.peerConnection.onconnectionstatechange = () => {
      const state = this.peerConnection?.connectionState || 'unknown'
      console.log('Connection state:', state)
      if (this.onConnectionStateChangeCallback) {
        this.onConnectionStateChangeCallback(state)
      }
    }

    // ICE 连接状态变化
    this.peerConnection.oniceconnectionstatechange = () => {
      console.log('ICE connection state:', this.peerConnection?.iceConnectionState)
    }
  }

  /**
   * 创建并发送 Offer（内部方法）
   */
  private async _createOffer() {
    if (!this.peerConnection) return

    try {
      const offer = await this.peerConnection.createOffer()
      await this.peerConnection.setLocalDescription(offer)

      this.signalingService.send({
        type: 'offer',
        roomId: this.roomId,
        senderId: this.userId,
        targetId: this.remoteUserId,
        data: {
          sdp: offer.sdp,
          type: offer.type,
          toUserId: this.remoteUserId,  // 🔧 添加 toUserId 字段
        },
      })
    } catch (error) {
      console.error('Error creating offer:', error)
    }
  }

  /**
   * 处理加入成功
   */
  private handleJoined(message: any) {
    console.log('Joined room:', message)
    this.isInitiator = message.data.isInitiator

    // 如果房间里已经有其他人，作为主动方创建连接
    if (!this.isInitiator) {
      const participants = message.data.participants as string[]
      this.remoteUserId = participants.find((id) => id !== this.userId) || ''
    }
  }

  /**
   * 处理新用户加入
   */
  private async handleNewUser(message: any) {
    console.log('New user joined:', message)
    this.remoteUserId = message.senderId

    // 作为主动方，创建 offer
    this._createPeerConnection()
    await this._createOffer()
  }

  /**
   * 处理 Offer
   */
  private async handleOffer(message: any) {
    console.log('📩 收到 Offer，来自:', message.senderId)
    console.log('📩 Offer 数据:', message.data)
    this.remoteUserId = message.senderId

    // 🔧 如果PeerConnection不存在，创建它（接听方可能已经创建了）
    if (!this.peerConnection) {
      console.log('🔧 PeerConnection不存在，创建新的 PeerConnection 以处理 Offer')
      this._createPeerConnection()
      // 等待PeerConnection完全初始化
      await new Promise(resolve => setTimeout(resolve, 200))
    } else {
      console.log('✅ 使用已存在的 PeerConnection 处理 Offer')
      
      // 🔧 检查PeerConnection状态，如果状态不对可能需要重新创建
      const state = this.peerConnection.signalingState
      console.log('📋 PeerConnection 信令状态:', state)
      
      // 如果状态是closed或已经设置了remoteDescription，可能需要重新创建
      if (state === 'closed') {
        console.warn('⚠️ PeerConnection已关闭，重新创建')
        this.peerConnection.close()
        this.peerConnection = null
        this._createPeerConnection()
        await new Promise(resolve => setTimeout(resolve, 200))
      } else if (this.peerConnection.remoteDescription) {
        console.warn('⚠️ PeerConnection已有remoteDescription，可能需要重新创建')
        // 不重新创建，直接尝试设置
      }
    }

    try {
      // 🔧 确保PeerConnection状态正确
      if (!this.peerConnection || this.peerConnection.signalingState === 'closed') {
        throw new Error('PeerConnection状态无效')
      }
      
      console.log('🔧 设置远程描述 (offer)...')
      const offer = new RTCSessionDescription({
        type: 'offer',
        sdp: message.data.sdp,
      })
      
      await this.applyRemoteDescription(offer)
      console.log('✅ 远程描述已设置，当前信令状态:', this.peerConnection!.signalingState)

      console.log('🔧 创建 Answer...')
      const answer = await this.peerConnection!.createAnswer()
      console.log('✅ Answer已创建，类型:', answer.type)
      
      await this.peerConnection!.setLocalDescription(answer)
      console.log('✅ 本地描述 (answer) 已设置，当前信令状态:', this.peerConnection!.signalingState)

      console.log('📤 发送 Answer 给:', this.remoteUserId)
      this.signalingService.send({
        type: 'answer',
        roomId: this.roomId,
        senderId: this.userId,
        targetId: this.remoteUserId,
        data: {
          sdp: answer.sdp,
          type: answer.type,
          toUserId: this.remoteUserId,  // 🔧 添加 toUserId 字段
        },
      })
      console.log('✅ Answer 已发送')
    } catch (error: any) {
      console.error('❌ 处理 Offer 失败:', error)
      console.error('错误详情:', error.message)
      
      // 🔧 如果失败，尝试重新创建PeerConnection并重试（仅一次）
      if (this.peerConnection && error.name !== 'InvalidStateError') {
        console.log('🔄 尝试重新创建PeerConnection并重试...')
        try {
          this.peerConnection.close()
          this.peerConnection = null
          
          // 重新创建
          this._createPeerConnection()
          await new Promise(resolve => setTimeout(resolve, 200))
          
          // 重试设置offer
          await this.applyRemoteDescription(
            new RTCSessionDescription({
              type: 'offer',
              sdp: message.data.sdp,
            })
          )
          const answer = await this.peerConnection!.createAnswer()
          await this.peerConnection!.setLocalDescription(answer)
          
          this.signalingService.send({
            type: 'answer',
            roomId: this.roomId,
            senderId: this.userId,
            targetId: this.remoteUserId,
            data: {
              sdp: answer.sdp,
              type: answer.type,
              toUserId: this.remoteUserId,
            },
          })
          console.log('✅ 重试成功，Answer已发送')
        } catch (retryError) {
          console.error('❌ 重试也失败:', retryError)
        }
      }
    }
  }

  /**
   * 处理 Answer
   */
  private async handleAnswer(message: any) {
    console.log('📩 收到 Answer，来自:', message.senderId)
    console.log('📩 Answer 数据:', message.data)

    // 🔧 检查Answer SDP内容
    const sdp = message.data.sdp
    console.log('========== 检查 Answer SDP ==========')
    const hasVideo = sdp.includes('m=video')
    const hasAudio = sdp.includes('m=audio')
    const hasSendrecv = sdp.includes('a=sendrecv')
    const hasRecvonly = sdp.includes('a=recvonly')
    console.log('✅ SDP包含视频:', hasVideo ? '是' : '❌ 否')
    console.log('✅ SDP包含音频:', hasAudio ? '是' : '❌ 否')
    console.log('📡 媒体方向: sendrecv=', hasSendrecv, ', recvonly=', hasRecvonly)
    
    // 提取m=video和m=audio行
    const lines = sdp.split('\n')
    lines.forEach((line: string) => {
      if (line.startsWith('m=video') || line.startsWith('m=audio')) {
        console.log('  📋', line.trim())
      }
    })
    console.log('=====================================')

    try {
      console.log('🔧 设置远程描述 (answer)...')
      await this.applyRemoteDescription(
        new RTCSessionDescription({
          type: 'answer',
          sdp: message.data.sdp,
        }),
      )
      console.log('✅ 远程描述 (answer) 已设置，WebRTC连接应该开始协商')
    } catch (error) {
      console.error('❌ 处理 Answer 失败:', error)
    }
  }

  // WebSocket 可以在 setRemoteDescription 完成前连续送达多条候选。
  private async applyRemoteDescription(description: RTCSessionDescriptionInit) {
    const pc = this.peerConnection
    if (!pc) throw new Error('PeerConnection 未初始化')
    await pc.setRemoteDescription(description)
    if (pc !== this.peerConnection) throw new DOMException('通话已切换', 'InvalidStateError')
    const pending = this.pendingIce.splice(0)
    for (const candidate of pending) {
      if (pc !== this.peerConnection) throw new DOMException('通话已切换', 'InvalidStateError')
      await this.addCandidate(pc, candidate)
    }
  }

  private async addCandidate(pc: RTCPeerConnection, candidate: RTCIceCandidate) {
    try {
      await pc.addIceCandidate(candidate)
    } catch (error) {
      console.warn('添加 ICE Candidate 失败', error)
    }
  }

  private async handleCandidate(message: any) {
    if (this.remoteUserId && message.senderId && String(message.senderId) !== String(this.remoteUserId)) return
    try {
      const candidate = new RTCIceCandidate({
        candidate: message.data.candidate,
        sdpMid: message.data.sdpMid,
        sdpMLineIndex: message.data.sdpMLineIndex,
      })
      const pc = this.peerConnection
      if (!pc?.remoteDescription) {
        if (this.pendingIce.length < 128) this.pendingIce.push(candidate)
        return
      }
      await this.addCandidate(pc, candidate)
    } catch (error) {
      console.warn('无效的 ICE Candidate', error)
    }
  }

  /**
   * 处理用户离开
   */
  private handleUserLeft(message: any) {
    console.log('User left:', message)
    if (message.data.userId === this.remoteUserId) {
      this.closeConnection()
    }
  }

  /**
   * 处理错误
   */
  private handleError(message: any) {
    console.error('Signaling error:', message.data)
    alert(`错误: ${message.data.message}`)
  }

  /**
   * 关闭连接
   */
  private closeConnection() {
    this.pendingIce.length = 0
    console.log('🧹 关闭 PeerConnection 连接')
    
    if (this.peerConnection) {
      // 🔧 清空所有事件监听器，防止内存泄漏
      this.peerConnection.onicecandidate = null
      this.peerConnection.ontrack = null
      this.peerConnection.onconnectionstatechange = null
      this.peerConnection.oniceconnectionstatechange = null
      this.peerConnection.onicegatheringstatechange = null
      this.peerConnection.onsignalingstatechange = null
      
      // 关闭连接
      this.peerConnection.close()
      this.peerConnection = null
      console.log('✅ PeerConnection 已关闭并清空事件监听器')
    }

    if (this.remoteStream) {
      this.remoteStream.getTracks().forEach((track) => {
        track.stop()
        console.log('🛑 停止远程轨道:', track.kind)
      })
      this.remoteStream = null
    }

    this.remoteUserId = ''
  }

  /**
   * 停止本地流
   */
  stopLocalStream() {
    if (this.localStream) {
      this.localStream.getTracks().forEach((track) => track.stop())
      this.localStream = null
    }
  }

  /**
   * 切换音频
   */
  toggleAudio(): boolean {
    if (this.localStream) {
      const audioTrack = this.localStream.getAudioTracks()[0]
      if (audioTrack) {
        audioTrack.enabled = !audioTrack.enabled
        return audioTrack.enabled
      }
    }
    return false
  }

  /**
   * 切换视频
   */
  toggleVideo(): boolean {
    if (this.localStream) {
      const videoTrack = this.localStream.getVideoTracks()[0]
      if (videoTrack) {
        videoTrack.enabled = !videoTrack.enabled
        return videoTrack.enabled
      }
    }
    return false
  }

  /**
   * 设置回调函数
   */
  onLocalStream(callback: (stream: MediaStream) => void) {
    this.onLocalStreamCallback = callback
  }

  onRemoteStream(callback: (stream: MediaStream) => void) {
    this.onRemoteStreamCallback = callback
  }

  onConnectionStateChange(callback: (state: string) => void) {
    this.onConnectionStateChangeCallback = callback
  }

  /**
   * 获取本地流
   */
  getLocalMediaStream(): MediaStream | null {
    return this.localStream
  }

  /**
   * 获取远程流
   */
  getRemoteMediaStream(): MediaStream | null {
    return this.remoteStream
  }

  /**
   * 设置通话信息（用于刷新后恢复通话）
   */
  setCallInfo(roomId: string, userId: string, remoteUserId: string) {
    this.roomId = roomId
    this.userId = userId
    this.remoteUserId = remoteUserId
    console.log('✅ 通话信息已设置:', { roomId, userId, remoteUserId })
  }

  /**
   * 设置本地流（用于刷新后恢复通话）
   */
  setLocalStream(stream: MediaStream | null) {
    this.localStream = stream
    if (stream) {
      console.log('✅ 本地流已设置, tracks:', stream.getTracks().length)
      if (this.onLocalStreamCallback) {
        this.onLocalStreamCallback(stream)
      }
    } else {
      console.log('✅ 本地流已清除')
    }
  }

  /**
   * 公开的创建PeerConnection方法（用于刷新后重新建立连接）
   */
  createPeerConnection() {
    this._createPeerConnection()
  }

  /**
   * 公开的创建Offer方法（用于刷新后重新建立连接）
   */
  async createOffer() {
    return this._createOffer()
  }

  /**
   * 移除所有信令监听器
   */
  private removeSignalingHandlers() {
    if (this.signalingService) {
      this.signalingService.off('joined', this.handleJoined)
      this.signalingService.off('new_user', this.handleNewUser)
      this.signalingService.off('offer', this.handleOffer)
      this.signalingService.off('answer', this.handleAnswer)
      this.signalingService.off('candidate', this.handleCandidate)
      this.signalingService.off('ice_candidate', this.handleCandidate)
      this.signalingService.off('user_left', this.handleUserLeft)
      this.signalingService.off('error', this.handleError)
      console.log('✅ 已移除所有信令监听器')
    }
  }

  /**
   * 清理资源
   */
  dispose() {
    console.log('🧹 开始清理 WebRTCService 资源')
    
    // 移除信令监听器
    this.removeSignalingHandlers()
    
    // 关闭连接
    this.closeConnection()
    
    // 停止本地流
    this.stopLocalStream()
    
    // 清空回调
    this.onLocalStreamCallback = undefined
    this.onRemoteStreamCallback = undefined
    this.onConnectionStateChangeCallback = undefined
    
    // 重置状态
    this.roomId = ''
    this.userId = ''
    this.remoteUserId = ''
    this.isInitiator = false
    
    console.log('✅ WebRTCService 资源已完全清理')
  }
}


