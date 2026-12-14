<template>
  <div class="device-list-container">
    <!-- 连接状态 -->
    <div class="connection-status" :class="{ connected: isConnected }">
      <span class="status-dot"></span>
      {{ isConnected ? '已连接到服务器' : '连接中...' }}
    </div>

    <!-- 设备列表 -->
    <main class="main-content">
      <div class="devices-section">
        <h2>Android 设备 ({{ userStore.androidDevices.length }})</h2>

        <div v-if="userStore.androidDevices.length === 0" class="empty-state">
          <p>😴 暂无在线设备</p>
          <p class="hint">等待Android设备上线...</p>
        </div>

        <div v-else class="device-grid">
          <div
            v-for="device in userStore.androidDevices"
            :key="device.id"
            class="device-card"
            :class="{ busy: device.callStatus !== 'IDLE' }"
          >
            <div class="device-icon">🤖</div>
            <div class="device-info">
              <h3>{{ device.displayName }}</h3>
              <p class="device-username">@{{ device.userName }}</p>
              <span
                class="status-badge"
                :class="device.callStatus.toLowerCase()"
              >
                {{ getStatusText(device.callStatus) }}
              </span>
            </div>
            <button
              @click="handleCall(device)"
              class="btn-call"
              :disabled="device.callStatus !== 'IDLE' || calling"
            >
              {{ device.callStatus !== 'IDLE' ? '忙碌中' : '📞 呼叫' }}
            </button>
          </div>
        </div>
      </div>
    </main>

    <!-- 呼叫中遮罩 -->
    <div v-if="calling" class="call-overlay">
      <div class="call-modal">
        <div class="call-animation">
          <div class="phone-icon">📞</div>
          <div class="ripple"></div>
          <div class="ripple delay-1"></div>
          <div class="ripple delay-2"></div>
        </div>
        <h2>正在呼叫...</h2>
        <p class="calling-user">{{ callingUser?.displayName }}</p>
        <button @click="cancelCall" class="btn-cancel">取消呼叫</button>
      </div>
    </div>

    <!-- 来电遮罩 -->
    <div v-if="incomingCall" class="call-overlay">
      <div class="call-modal">
        <div class="incoming-animation">
          <div class="phone-icon ringing">📱</div>
        </div>
        <h2>来电</h2>
        <p class="calling-user">{{ incomingCall.callerName }}</p>
        <div class="call-actions">
          <button @click="rejectIncomingCall" class="btn-reject">
            ❌ 拒绝
          </button>
          <button @click="acceptIncomingCall" class="btn-accept">
            ✅ 接听
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '@/stores/authStore.ts'
import { useSignalingStore } from '../stores/signaling';

import { SignalingService } from '../services/SignalingService';
import type { OnlineUser } from '../stores/authStore.ts';


const router = useRouter();
const userStore = useAuthStore();
const signalingStore = useSignalingStore();

const isConnected = ref(false);
const calling = ref(false);
const callingUser = ref<OnlineUser | null>(null);
const incomingCall = ref<{ from: string; callerName: string; roomId?: string } | null>(null);
let signalingService: SignalingService | null = null;

onMounted(async () => {
  // 🔧 检查登录状态（从 userStore 或 localStorage）
  //更新用户信息
  userStore.initializeAuth();
  let user = userStore.currentUser;


  if (!user) {
    const currentUserStr = localStorage.getItem('user');
    if (currentUserStr) {
      user = JSON.parse(currentUserStr);
      userStore.updateUser(user);
      console.log('✅ 从 localStorage 恢复用户信息:', user.userName);
    }
  }

  if (!user) {
    console.log('❌ 未找到用户信息，跳转到登录页');
    router.push('/login');
    return;
  }

  console.log('✅ 用户信息已加载，准备初始化WebSocket');

  // 初始化WebSocket连接
  await initWebSocket();
});

onUnmounted(() => {
  // ⚠️ 不要断开 WebSocket 连接，因为 VideoCall 可能需要复用
  // if (signalingService) {
  //   signalingService.disconnect();
  // }
});

async function initWebSocket() {
  // 🔧 优先从 userStore 获取，如果没有则从 localStorage 获取
  let user = userStore.currentUser;

  if (!user) {
    const currentUserStr = localStorage.getItem('user');
    if (currentUserStr) {
      user = JSON.parse(currentUserStr);
      userStore.updateUser(user);
    }
  }

  if (!user) {
    console.error('❌ 无法获取用户信息');
    return;
  }

  console.log('✅ 初始化WebSocket，用户:', user.userName);
  const wsUrl = import.meta.env.VITE_CHAT_URL;
  signalingService = new SignalingService(wsUrl);
  // 保存到全局store供VideoCall使用
  signalingStore.signalingService = signalingService;

  try {
    await signalingService.connect();
    isConnected.value = true;
    // 发送登录消息
    signalingService.login(
      user.id.toString(),
      user.userName,
      user.displayName,
      user.deviceType
    );
    // 监听在线用户列表更新
    signalingService.on('online_users', (message) => {
      console.log('📩 收到在线用户列表消息:', message);
      if (message.data && message.data.users) {
        console.log('📋 在线用户数量:', message.data.users.length);
        console.log('📋 用户列表:', message.data.users);
        userStore.setOnlineUsers(message.data.users);
        console.log('✅ 已更新 userStore.onlineUsers');
      } else {
        console.warn('⚠️ online_users 消息格式不正确:', message);
      }
    });
    // 监听呼叫被接受
    signalingService.on('call_accepted', async (message) => {
      console.log('✅ 呼叫被接受:', message);
      console.log('📋 callingUser.value:', callingUser.value);
      console.log('📋 message.data:', message.data);

      calling.value = false;
      // 🔧 从callingUser或message中获取remoteUserId
      let remoteUserId: string | null = null;
      if (callingUser.value) {
        remoteUserId = String(callingUser.value.userId);
      } else if (message.data && message.data.from) {
        // 如果callingUser为空，尝试从消息中获取
        remoteUserId = message.data.from;
        console.log('⚠️ callingUser为空，从message.data.from获取remoteUserId:', remoteUserId);
      } else {
        console.error('❌ 无法获取remoteUserId: callingUser=', callingUser.value, ', message.data=', message.data);
        alert('收到接听消息但无法确定对方身份，请重试');
        return;
      }
      if (!remoteUserId || !user) {
        console.error('❌ remoteUserId或user为空:', { remoteUserId, user });
        return;
      }
      // 跳转到视频通话页面
      const roomId = `room_${user.id}_${remoteUserId}`;
      // 保存通话信息到sessionStorage供VideoCall使用
      sessionStorage.setItem('activeCall', JSON.stringify({
        roomId: roomId,
        remoteUserId: remoteUserId,
        userId: user.id,
        isInitiator: true  // Web是呼叫发起方，应该发送offer
      }));

      console.log('🚀 跳转到视频通话页面 (Web是呼叫方)');
      console.log('  - roomId:', roomId);
      console.log('  - remoteUserId:', remoteUserId);
      console.log('  - userId:', user.id);

      // 等待一小段时间确保Android收到接受消息
      await new Promise(resolve => setTimeout(resolve, 500));

      try {
        await router.push({
          name: 'videocall',
          query: {
            roomId: roomId,
            remoteUserId: remoteUserId,
            skipConnection: 'true'  // ✅ 复用现有WebSocket连接
          }
        });
        console.log('✅ 路由跳转成功');
      } catch (error) {
        console.error('❌ 路由跳转失败:', error);
        alert('跳转到视频通话页面失败，请重试');
      }
    });

    // 监听呼叫被拒绝
    signalingService.on('call_rejected', (message) => {
      console.log('Call rejected:', message);
      calling.value = false;
      callingUser.value = null;
      alert('对方拒绝了您的呼叫');
    });

    // 监听来电
    signalingService.on('incoming_call', (message) => {
      console.log('Incoming call:', message);
      if (message.data) {
        incomingCall.value = {
          from: message.data.from,
          callerName: message.data.callerName,
          // 优先使用来电方给出的房间号，缺失时再在接听时回退拼接
          roomId: message.data.roomId
        };
      }
    });

    // 监听挂断
    signalingService.on('hangup', (message) => {
      console.log('Call hangup:', message);
      calling.value = false;
      callingUser.value = null;
      incomingCall.value = null;
    });

  } catch (error) {
    console.error('WebSocket connection failed:', error);
    isConnected.value = false;
  }
}

function getStatusText(status: string): string {
  const statusMap: Record<string, string> = {
    'IDLE': '空闲',
    'CALLING': '呼叫中',
    'IN_CALL': '通话中'
  };
  return statusMap[status] || status;
}

function handleCall(device: OnlineUser) {
  // 🔧 从 userStore 或 localStorage 获取用户信息
  let user = userStore.currentUser;
  if (!user) {
    const currentUserStr = localStorage.getItem('user');
    if (currentUserStr) {
      user = JSON.parse(currentUserStr);
    }
  }

  if (!user || !signalingService) {
    console.error('❌ 呼叫失败：user=', user, 'signalingService=', signalingService);
    return;
  }

  console.log('📞 开始呼叫:', device.displayName);
  calling.value = true;
  callingUser.value = device;
  console.info("deviceId====>", device.userId);
  // 发送呼叫请求
  signalingService.call(
    String(user.id),
    String(device.userId),
    user.displayName
  );
}

function cancelCall() {
  // 🔧 从 userStore 或 localStorage 获取用户信息
  let user = userStore.currentUser;
  if (!user) {
    const currentUserStr = localStorage.getItem('user');
    if (currentUserStr) {
      user = JSON.parse(currentUserStr);
    }
  }

  if (!user || !signalingService || !callingUser.value) return;

  console.log('❌ 取消呼叫:', callingUser.value.displayName);
  // 发送挂断消息
  console.log("callingUser.value====>", callingUser.value);
  signalingService.hangup(String(user.id), String(callingUser.value.userId));

  calling.value = false;
  callingUser.value = null;
}

async function acceptIncomingCall() {
  // 🔧 从 userStore 或 localStorage 获取用户信息
  let user = userStore.currentUser;
  if (!user) {
    const currentUserStr = localStorage.getItem('user');
    if (currentUserStr) {
      user = JSON.parse(currentUserStr);
    }
  }

  if (!user || !signalingService || !incomingCall.value) {
    console.error('❌ 接听失败：user=', user, 'signalingService=', signalingService, 'incomingCall=', incomingCall.value);
    return;
  }

  console.log('✅ 接听来电，来自:', incomingCall.value.from);

  const fromUserId = incomingCall.value.from;
  // 优先采用来电消息中的 roomId（Android 呼叫时会带上），缺失时回退到“呼叫方在前”的拼接规则
  const roomId = incomingCall.value.roomId || `room_${fromUserId}_${user.id}`;
  incomingCall.value = null;

  // 发送接听消息
  console.log('📤 发送接听消息给:', fromUserId);
  signalingService.answerCall(user.id.toString(), fromUserId);

  // 不跳转页面，直接在当前页面建立视频连接
  console.log('🔧 开始建立视频连接...');

  // 保存SignalingService到sessionStorage供VideoCall使用
  // 🔧 注意：Web作为接听方，isInitiator应该为false
  sessionStorage.setItem('activeCall', JSON.stringify({
    roomId: roomId,
    remoteUserId: fromUserId,
    userId: user.id,
    isInitiator: false  // Web是接听方，不是发起方
  }));

  // 等待一小段时间确保Android收到接听消息
  await new Promise(resolve => setTimeout(resolve, 500));

  // 跳转到视频通话页面
  console.log('🚀 跳转到视频通话页面, roomId:', roomId);
  router.push({
    name: 'videocall',
    query: {
      roomId: roomId,
      remoteUserId: fromUserId,
      skipConnection: 'true'  // 标记：不要创建新连接
    }
  });
}

function rejectIncomingCall() {
  // 🔧 从 userStore 或 localStorage 获取用户信息
  let user = userStore.currentUser;
  if (!user) {
    const currentUserStr = localStorage.getItem('user');
    if (currentUserStr) {
      user = JSON.parse(currentUserStr);
    }
  }

  if (!user || !signalingService || !incomingCall.value) return;

  console.log('❌ 拒绝来电，来自:', incomingCall.value.from);

  // 发送拒绝消息
  signalingService.rejectCall(user.id.toString(), incomingCall.value.from, 'rejected');

  incomingCall.value = null;
}


</script>

<style scoped>
.device-list-container {
  min-height: 80vh;
  overflow: hidden;
  /*background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);*/
  background-color: #050d19;
  background-image: radial-gradient(circle at 50% 50%, #0b1a3a 0%, #050d19 100%);
}
.header h1 {
  font-size: 24px;
  font-weight: bold;
  color: #333;
  margin: 0;
}

.connection-status {
  max-width: 1200px;
  margin: 20px auto;
  padding: 12px 20px;
  background: rgba(255, 255, 255, 0.9);
  border-radius: 8px;
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  color: #666;
}




.connection-status.connected {
  color: #4caf50;
}

.status-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #ff9800;
  animation: pulse 2s infinite;
}

.connection-status.connected .status-dot {
  background: #4caf50;
}

@keyframes pulse {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.5;
  }
}

.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.devices-section h2 {
  color: white;
  font-size: 20px;
  margin-bottom: 20px;
}

.empty-state {
  background: rgba(255, 255, 255, 0.9);
  border-radius: 12px;
  padding: 60px 20px;
  text-align: center;
}

.empty-state p {
  font-size: 18px;
  margin: 10px 0;
}

.empty-state .hint {
  color: #999;
  font-size: 14px;
}

.device-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
}

.device-card {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 12px;
  padding: 24px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  transition: all 0.3s;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.device-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
}

.device-card.busy {
  opacity: 0.6;
}

.device-icon {
  font-size: 48px;
}

.device-info {
  text-align: center;
}

.device-info h3 {
  font-size: 18px;
  font-weight: 600;
  color: #333;
  margin: 0 0 8px 0;
}

.device-username {
  font-size: 14px;
  color: #999;
  margin: 0 0 12px 0;
}

.status-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}

.status-badge.idle {
  background: #e8f5e9;
  color: #4caf50;
}

.status-badge.calling {
  background: #fff3e0;
  color: #ff9800;
}

.status-badge.in_call {
  background: #ffebee;
  color: #f44336;
}

.btn-call {
  padding: 12px 32px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.btn-call:hover:not(:disabled) {
  transform: scale(1.05);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.btn-call:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* 呼叫遮罩 */
.call-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.85);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 1000;
}

.call-modal {
  background: white;
  border-radius: 24px;
  padding: 48px;
  text-align: center;
  max-width: 400px;
  width: 90%;
}

.call-animation {
  position: relative;
  width: 120px;
  height: 120px;
  margin: 0 auto 32px;
}

.phone-icon {
  font-size: 64px;
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  z-index: 2;
}

.phone-icon.ringing {
  animation: ring 1s infinite;
}

@keyframes ring {
  0%, 100% {
    transform: translate(-50%, -50%) rotate(0deg);
  }
  10%, 30% {
    transform: translate(-50%, -50%) rotate(-10deg);
  }
  20%, 40% {
    transform: translate(-50%, -50%) rotate(10deg);
  }
}

.ripple {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 120px;
  height: 120px;
  border-radius: 50%;
  border: 2px solid #667eea;
  transform: translate(-50%, -50%);
  animation: ripple 2s infinite;
  opacity: 0;
}

.ripple.delay-1 {
  animation-delay: 0.5s;
}

.ripple.delay-2 {
  animation-delay: 1s;
}

@keyframes ripple {
  0% {
    transform: translate(-50%, -50%) scale(0.5);
    opacity: 1;
  }
  100% {
    transform: translate(-50%, -50%) scale(1.5);
    opacity: 0;
  }
}

.incoming-animation {
  position: relative;
  width: 120px;
  height: 120px;
  margin: 0 auto 32px;
  display: flex;
  justify-content: center;
  align-items: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 50%;
}

.call-modal h2 {
  font-size: 24px;
  margin-bottom: 16px;
  color: #333;
}

.calling-user {
  font-size: 18px;
  color: #666;
  margin-bottom: 32px;
}

.btn-cancel {
  padding: 14px 48px;
  background: #f44336;
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.btn-cancel:hover {
  background: #d32f2f;
}

.call-actions {
  display: flex;
  gap: 16px;
  justify-content: center;
}

.btn-reject {
  padding: 14px 32px;
  background: #f44336;
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.btn-reject:hover {
  background: #d32f2f;
}

.btn-accept {
  padding: 14px 32px;
  background: #4caf50;
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.btn-accept:hover {
  background: #45a049;
}
</style>

