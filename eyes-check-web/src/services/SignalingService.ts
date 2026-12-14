/**
 * WebSocket 信令服务
 * 负责与服务器的 WebSocket 通信
 */

export interface SignalMessage {
  type: string
  roomId?: string
  senderId?: string
  targetId?: string
  data?: any
}

export type MessageHandler = (message: SignalMessage) => void

export class SignalingService {
  private ws: WebSocket | null = null
  private messageHandlers: Map<string, MessageHandler[]> = new Map()
  private reconnectAttempts = 0
  private maxReconnectAttempts = 5
  private reconnectTimeout: number | null = null
  // 存储登录信息，用于自动重新登录
  private loginInfo: { userId: string; username: string; displayName: string; deviceType: string } | null = null

  constructor(private serverUrl: string) {}

  /**
   * 连接到信令服务器
   */
  connect(): Promise<void> {
    return new Promise((resolve, reject) => {
      try {
        console.log('Connecting to signaling server:', this.serverUrl)
        this.ws = new WebSocket(this.serverUrl)

        this.ws.onopen = () => {
          console.log('WebSocket connected')
          this.reconnectAttempts = 0

          // 🔧 自动重新登录（如果之前有登录信息）
          if (this.loginInfo) {
            console.log('🔄 自动重新登录:', this.loginInfo.username)
            this.send({
              type: 'login',
              data: this.loginInfo
            })
          }
          resolve()
        }

        this.ws.onmessage = (event) => {
          try {
            const message: SignalMessage = JSON.parse(event.data)
            console.log('Received message:', message)
            this.handleMessage(message)
          } catch (error) {
            console.error('Error parsing message:', error)
          }
        }

        this.ws.onerror = (error) => {
          console.error('WebSocket error:', error)
          reject(error)
        }

        this.ws.onclose = () => {
          console.log('WebSocket closed')
          this.handleReconnect()
        }
      } catch (error) {
        reject(error)
      }
    })
  }

  /**
   * 断开连接
   */
  disconnect() {
    if (this.reconnectTimeout) {
      clearTimeout(this.reconnectTimeout)
      this.reconnectTimeout = null
    }

    if (this.ws) {
      this.ws.close()
      this.ws = null
    }

    this.messageHandlers.clear()
    // ⚠️ 不清除登录信息，因为可能需要自动重新登录
    // this.loginInfo = null
  }

  /**
   * 发送消息
   */
  send(message: SignalMessage) {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify(message))
      console.log('Sent message:', message)
    } else {
      console.error('WebSocket is not connected')
    }
  }

  /**
   * 注册消息处理器
   */
  on(messageType: string, handler: MessageHandler) {
    if (!this.messageHandlers.has(messageType)) {
      this.messageHandlers.set(messageType, [])
    }
    this.messageHandlers.get(messageType)!.push(handler)
  }

  /**
   * 移除消息处理器
   */
  off(messageType: string, handler: MessageHandler) {
    const handlers = this.messageHandlers.get(messageType)
    if (handlers) {
      const index = handlers.indexOf(handler)
      if (index > -1) {
        handlers.splice(index, 1)
      }
    }
  }

  /**
   * 处理收到的消息
   */
  private handleMessage(message: SignalMessage) {
    const handlers = this.messageHandlers.get(message.type)
    if (handlers) {
      handlers.forEach((handler) => handler(message))
    }

    // 通用消息处理器
    const allHandlers = this.messageHandlers.get('*')
    if (allHandlers) {
      allHandlers.forEach((handler) => handler(message))
    }
  }

  /**
   * 处理重连
   */
  private handleReconnect() {
    if (this.reconnectAttempts < this.maxReconnectAttempts) {
      this.reconnectAttempts++
      const delay = Math.min(1000 * Math.pow(2, this.reconnectAttempts), 10000)

      console.log(`Attempting to reconnect in ${delay}ms (attempt ${this.reconnectAttempts})`)

      this.reconnectTimeout = window.setTimeout(() => {
        this.connect().catch((error) => {
          console.error('Reconnect failed:', error)
        })
      }, delay)
    } else {
      console.error('Max reconnect attempts reached')
    }
  }

  /**
   * 检查连接状态
   */
  isConnected(): boolean {
    return this.ws !== null && this.ws.readyState === WebSocket.OPEN
  }

  /**
   * 发送登录消息
   */
  login(userId: string, username: string, displayName: string, deviceType: string) {
    // 保存登录信息，用于自动重新登录
    this.loginInfo = {
      userId,
      username,
      displayName,
      deviceType
    }

    this.send({
      type: 'login',
      data: this.loginInfo
    })
  }

  /**
   * 发起呼叫
   */
  call(fromUserId: string, toUserId: string, callerName: string) {
    this.send({
      type: 'call',
      data: {
        from: fromUserId,
        to: toUserId,
        callerName
      }
    })
  }

  /**
   * 接听呼叫
   */
  answerCall(fromUserId: string, toUserId: string) {
    this.send({
      type: 'call_answer',
      data: {
        from: fromUserId,
        to: toUserId
      }
    })
  }

  /**
   * 拒绝呼叫
   */
  rejectCall(fromUserId: string, toUserId: string, reason: string = 'rejected') {
    this.send({
      type: 'call_reject',
      data: {
        from: fromUserId,
        to: toUserId,
        reason
      }
    })
  }

  /**
   * 挂断通话
   */
  hangup(fromUserId: string, toUserId: string) {
    this.send({
      type: 'hangup',
      data: {
        from: fromUserId,
        to: toUserId
      }
    })
  }
}


