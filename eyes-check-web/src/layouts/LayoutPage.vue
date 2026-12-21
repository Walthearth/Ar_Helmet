<template>
  <router-view v-if="route.name === 'login'" />
  <a-layout
    v-else
    :class="{ 'fill-viewport':route.meta.fillViewport, workspace: route.meta.requiresAuth, analytics: route.path === '/common/echarts' }"
    id="layout-page"
    style="min-height: 100vh"
  >
    <a-layout-header class="header"><HeaderNav /></a-layout-header>
    <a-layout-content class="content" :class="{ 'no-padding': route.meta.noContentPadding }">
      <div v-if="page && !route.meta.fillViewport" class="work-heading">
        <div>
          <h1>{{ page[0] }}</h1>
          <p>{{ page[1] }}</p>
        </div>
        <RouterLink v-if="page[2]" :to="page[2]">{{ page[3] }} →</RouterLink>
      </div>
      <router-view />
    </a-layout-content>
    <a-layout-footer class="footer" v-if="showFooter">
      <p>© 2025 AR列控巡检后台管理系统 - 湖北汉十城际铁路有限责任公司</p>
    </a-layout-footer>
  </a-layout>
</template>
<script setup lang="ts">
import HeaderNav from '@/components/HeaderNav.vue'
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import './workspace.css'
const route = useRoute()
const pages: Record<string, string[]> = {
  '/admin/record': [
    '巡检记录',
    '按人员和日期查询巡检结果，查看异常项与识别可信度。',
    '/common/echarts',
    '数据看板',
  ],
  '/admin/guide': [
    '作业指导书',
    '选择作业类型，逐项查看检查步骤与设备示例。',
    '/common/AIChart',
    '询问 AI 助手',
  ],
  '/admin/devices': [
    '远程协助',
    '选择在线的现场终端，发起视频通话。',
    '/admin/guide',
    '查看作业指导书',
  ],
  '/admin/user-manager': ['用户管理', '管理平台账号与人员角色。'],
  '/admin/video-call': [
    '视频通话',
    '连接现场终端，核对画面与音频状态。',
    '/admin/devices',
    '设备列表',
  ],
}
const page = computed(() => pages[route.path])

// 根据当前路由的 meta 信息决定是否显示 footer
const showFooter = computed(() => {
  return !route.meta.requiresAuth && route.meta.showFooter !== false // 默认显示，只有明确设置为 false 时才隐藏
})
</script>

<style scoped>
#layout-page .header {
  background: #111;
  height: clamp(64px, 5.6vw, 76px);
  padding-inline: 0;
  color: unset;
  margin-bottom: 0;
}

#layout-page .content {
  padding: 25px;
  background-color: #ffffff;
}

/* 无 padding 的样式 */
#layout-page .content.no-padding {
  padding: 0 !important;
  margin-bottom: 0 !important;
}

#layout-page .footer {
  position: static;
  bottom: 0;
  left: 0;
  right: 0;
  font-weight: 700;
  text-align: center;
  padding: 40px 0 20px;
  border-top: 1px solid rgba(24, 144, 255, 0.2);
  color: #777;
  font-size: 14px;
}
</style>
