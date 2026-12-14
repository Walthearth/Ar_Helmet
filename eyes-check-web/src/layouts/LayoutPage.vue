<template>
  <a-layout id="layout-page" :class="{ 'fill-viewport': route.meta.fillViewport }" style="min-height: 100vh; " >
    <a-layout-header class ="header"><HeaderNav/></a-layout-header>
    <a-layout-content class = "content" :class="{ 'no-padding': route.meta.noContentPadding } ">
      <router-view/>
    </a-layout-content>
    <a-layout-footer class="footer" v-if="showFooter" >
      <p>© 2025 AR列控巡检后台管理系统 - 湖北汉十城际铁路有限责任公司</p>
      <p>联系我们: info@vr-inspection.com | 400-123-4567</p>
    </a-layout-footer>
  </a-layout>
</template>
<script setup lang="ts">

import HeaderNav from '@/components/HeaderNav.vue'
import { computed } from 'vue'
import { useRoute } from 'vue-router'
const route = useRoute()

// 根据当前路由的 meta 信息决定是否显示 footer
const showFooter = computed(() => {
  return route.meta.showFooter !== false // 默认显示，只有明确设置为 false 时才隐藏
})

</script>

<style scoped>
#layout-page  .header{
  background-color: #ffffff;
  padding-inline: 20px;
  color: unset;
  margin-bottom: 10px;
}

#layout-page .content{
  margin-bottom: 30px;
  padding: 25px;
  background-color:#ffffff;
}


/* 无 padding 的样式 */
#layout-page .content.no-padding {
  padding: 0 !important;
  margin-bottom: 0 !important;
}

/* 通话页：整个布局占满视口，内容区作为可伸缩主区域（不产生双滚动条） */
#layout-page.fill-viewport {
  height: 100vh;
  height: 100dvh;
  overflow: hidden;
}

#layout-page.fill-viewport .content {
  flex: 1 1 auto;
  min-height: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

#layout-page.fill-viewport .content > * {
  flex: 1 1 auto;
  min-height: 0;
}


#layout-page .footer{
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  font-weight: 700;
  text-align: center;
  padding: 40px 0 20px;
  border-top: 1px solid rgba(24, 144, 255, 0.2);
  color: #3b82f6;
  font-size: 14px;
}




</style>
