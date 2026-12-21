<template>
  <div class="rail-nav">
    <RouterLink class="brand" to="/">AR<span>〈列控巡检〉</span></RouterLink>
    <nav :class="{ open }">
      <RouterLink v-for="[url, label] in links" :key="url" :to="url" @click="open = false">{{
        label
      }}</RouterLink>
    </nav>
    <button class="menu" aria-label="切换导航" :aria-expanded="open" @click="open = !open">
      ☰
    </button>
    <button v-if="authStore.user?.id" @click="userLoginOut">退出登录</button
    ><RouterLink v-else class="enter" to="/user/login">登录</RouterLink>
  </div>
</template>
<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/authStore'
import { logout } from '@/api/yonghuguanli'
import { message } from 'ant-design-vue'
const authStore = useAuthStore(),
  router = useRouter(),
  open = ref(false)
watch(router.currentRoute, () => (open.value = false))
const links = [
  ['/admin/guide', '作业指导书'],
  ['/common/AIChart', 'AI 列控助手'],
  ['/admin/devices', '远程协助'],
  ['/admin/record', '巡检记录'],
  ['/common/echarts', '数据看板'],
  ['/admin/user-manager', '用户管理'],
] //用户注销登录
const userLoginOut = async () => {
  const res = await logout()
  if (res.data.code === 200) {
    //清除一下，网页缓存的数据
    authStore.clearAll()
    authStore.clearAuth()
    await router.push('/user/login')
  } else {
    authStore.clearAll()
    authStore.clearAuth()
    await router.push('/user/login')
    message.error('退出登录失败' + res.data.message)
  }
}
</script>
<style scoped>
.rail-nav,
nav {
  display: flex;
  align-items: center;
  gap: clamp(18px, 2.4vw, 42px);
}
.rail-nav {
  height: 100%;
  margin: auto;
  width: 87.5%;
  max-width: 1500px;
  line-height: 1.4;
}
a {
  color: #aaa;
  font-size: 16px;
}
a:hover,
.router-link-active {
  color: white;
}
.brand {
  margin-right: auto;
  color: white;
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 1px;
}
button,
.enter,
.enter:hover {
  background: #eee;
  color: #111;
  border: 0;
  border-radius: 10px;
  padding: 7px 17px;
  cursor: pointer;
  font-size: 14px;
}
.menu {
  display: none;
}
@media (max-width: 1020px) {
  .menu {
    display: block;
    color: white;
    background: none;
    font-size: 20px;
    padding: 4px;
  }
  nav {
    display: none;
  }
  nav.open {
    position: absolute;
    top: 64px;
    left: 0;
    right: 0;
    background: #171717;
    display: grid;
    grid-template-columns: 1fr 1fr;
    padding: 28px 6%;
    z-index: 99;
  }
  .brand {
    font-size: 18px;
  }
}
</style>
