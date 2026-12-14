import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

interface User {
  id: number;
  userName: string;
  displayName: string;
  deviceType: string;
  userId: string;
}

export interface OnlineUser extends User {
  callStatus: 'IDLE' | 'CALLING' | 'IN_CALL';
}

export const useAuthStore = defineStore('auth', () => {

  // 状态
  const token = ref(localStorage.getItem('token') || null)
  //用户信息
  const user = ref(JSON.parse(localStorage.getItem('user') || 'null'))
  // Getter
  //计算属性后的token值如果 token.value 为 falsy（null/undefined/""），返回 true(双感叹号将值变为boolean类型)// 是否已登录
  const isAuthenticated = computed(() => !!token.value)
  // 当前用户
  const currentUser = computed(() => user.value)
  // Actions（将登录数据保存到浏览器）传入用户信息
  const setAuth = (authData:any) => {
    token.value = authData.token
    user.value = authData
    // 保存到 localStorage
    localStorage.setItem('token', authData.token)
    localStorage.setItem('user', JSON.stringify(authData))
  }
  //清除token数据和缓存数据
  const clearAuth = () => {
    token.value = null
    user.value = null
    // 清除 localStorage
    localStorage.removeItem('token')
    localStorage.removeItem('user')
  }
  //更新token数据
  const updateToken = (newToken:any) => {
    token.value = newToken
    localStorage.setItem('token', newToken)
  }
  //更新用户数据
  const updateUser = (userData:any) => {
    user.value = userData
    localStorage.setItem('user', JSON.stringify(userData))
  }
  // 初始化时从 localStorage 恢复状态(初始化时，保存用户数据到pinia)
  const initializeAuth = () => {
    const storedToken = localStorage.getItem('token')
    const storedUser = localStorage.getItem('user')
    if (storedToken) {
      token.value = storedToken
    }
    if (storedUser) {
      user.value = JSON.parse(storedUser)
    }
  }
  //添加的信息
  // 在线用户列表
  const onlineUsers = ref<OnlineUser[]>([]);
  // Android设备列表
  const androidDevices = computed(() =>
    onlineUsers.value.filter(user => user.deviceType === 'ANDROID')
  );
  // Web用户列表
  const webUsers = computed(() =>
    onlineUsers.value.filter(user => user.deviceType === 'WEB')
  );
  /**
   * 更新在线用户列表
   */
  function setOnlineUsers(users: OnlineUser[]) {
    // 过滤掉当前用户自己
    onlineUsers.value = users.filter(
      user => user.id !== currentUser.value?.id
    );
  }
  /**
   * 获取指定用户
   */
  function getUserById(userId: number): OnlineUser | undefined {
    return onlineUsers.value.find(user => user.id === userId);
  }
  /**
   * 更新用户状态
   */
  function updateUserStatus(userId: number, status: 'IDLE' | 'CALLING' | 'IN_CALL') {
    const user = onlineUsers.value.find(u => u.id === userId);
    if (user) {
      user.callStatus = status;
    }
  }
  /**
   * 清空数据
   */
  function clearAll() {
    user.value = null;
    onlineUsers.value = [];
  }
  return {
    token,
    user,

    //Getter
    androidDevices,
    webUsers,
    isAuthenticated,
    currentUser,
    onlineUsers,

    setAuth,
    clearAuth,
    updateToken,
    updateUser,
    initializeAuth,
    setOnlineUsers,
    getUserById,
    updateUserStatus,
    clearAll,

  }
})
