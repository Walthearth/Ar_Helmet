<template>
  <a-config-provider :locale="zhCN">
    <LayoutPage/>
  </a-config-provider>

</template>
<script setup lang="ts">
import LayoutPage from '@/layouts/LayoutPage.vue'

import zhCN from 'ant-design-vue/es/locale/zh_CN';
import dayjs from 'dayjs';
import 'dayjs/locale/zh-cn';
dayjs.locale('zh-cn');



</script>

<style scoped>


</style>
