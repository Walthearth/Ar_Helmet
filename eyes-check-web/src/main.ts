import { createApp } from 'vue'
import { createPinia } from 'pinia'
import Antd from 'ant-design-vue';
import 'ant-design-vue/dist/reset.css';
import App from './App.vue'
import router from './router'
import { useAuthStore } from '@/stores/authStore.ts'
import { IconFont } from '@/utils/iconfont';

const app = createApp(App)
// 挂载到全局对象
app.use(createPinia())
app.use(router)
app.use(Antd)
//添加图标
app.component('IconFont', IconFont);
app.mount('#app')

// 🔧 恢复登录状态（从 'currentUser' key 读取）
const currentUserStr = localStorage.getItem('user')
if (currentUserStr) {
  try {
    const user = JSON.parse(currentUserStr)
    const userStore = useAuthStore()
    userStore.updateUser(user)
    console.log('✅ 用户会话已恢复:', user.username)
  } catch (error) {
    console.error('❌ 恢复用户会话失败:', error)
    localStorage.removeItem('user')
  }
}

