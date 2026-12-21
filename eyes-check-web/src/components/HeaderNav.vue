<template>
  <a-row id="header-nav" :wrap="false">
    <!--项目的logo和标题-->
    <a-col flex="200px">
      <div class="logoBox">
        <img src="../assets/logo.png" />
        <div class="title">AR智慧巡检后台管理</div>
      </div>
    </a-col>

    <!-- 中间导航条    -->
    <a-col flex="auto">
      <EllipsisOutlined>
        <a-menu v-model:selectedKeys="current" mode="horizontal" :items="items" @click="selectNav"  overflowedIndicator=""/>
      </EllipsisOutlined>
    </a-col>

    <!--  头像  -->
    <a-col flex="150px">
      <div class="loginShowBox">

        <div class="headerMain" v-if="authStore.user?.id">
          <a-dropdown>
            <a class="ant-dropdown-link" @click.prevent>
              <div class="header-box">
                <a-avatar size="large"   style="background-color: orange; vertical-align: middle">
                  {{ authStore.user.userName }}
                </a-avatar>
              </div>
            </a>
            <template #overlay>
              <a-menu>
                <a-menu-item @click="userLoginOut">
                  <a href="javascript:;">注销登录</a>
                </a-menu-item>
              </a-menu>
            </template>
          </a-dropdown>

          <div class="user-name">
            {{ authStore.user.userName ?? '无名' }}
          </div>
        </div>
        <div v-else>
          <a-button type="primary" href="/user/login">登录</a-button>
        </div>
      </div>
    </a-col>
  </a-row>
</template>

<script lang="ts" setup>
import { h, ref } from 'vue'
import { HomeOutlined, PictureOutlined,RobotOutlined,ReconciliationOutlined,UsergroupDeleteOutlined,DatabaseOutlined,PhoneOutlined} from '@ant-design/icons-vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/authStore.ts'
import { logout } from '@/api/yonghuguanli.ts'
import { message } from 'ant-design-vue'

//获取存储中的用户信息
const authStore = useAuthStore()

const items = [
  {
    key: '/',
    icon: () => h(HomeOutlined),
    label: '主页',
    title: '主页',
  },
  {
    key: '/common/echarts',
    icon: () => h(DatabaseOutlined),
    label: '可视化数据',
    title: '可视化数据',
  },
  {
    key: '/common/AIChart',
    icon: () => h(RobotOutlined),
    label: 'AI列控助手',
    title: 'AI列控助手',
  },
  {
    key: '/admin/record',
    icon: () => h(ReconciliationOutlined),
    label: '巡检记录',
    title: '巡检记录',
  },
  {
    key: '/admin/user-manager',
    icon: () => h(UsergroupDeleteOutlined),
    label: '用户管理',
    title: '用户管理',
  },
  {
    key: '/admin/guide',
    icon: () => h(PictureOutlined),
    label: '作业指导书',
    title: '作业指导书',
  },
  {
    key: '/admin/devices',
    icon: () => h(PhoneOutlined),
    label: '远程协助',
    title: '远程协助',
  },

]
const router = useRouter()
//导航栏点击事件
const current = ref<string[]>(['/'])
//路由跳转前执行，我们可以获取到的路径
router.afterEach((to) => {
  current.value = [to.path]
})
//页面跳转
const selectNav = ({key}:{key:string}) => {
  router.push(key)
}

//用户注销登录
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
#header-nav .logoBox {
  width: 100%;
  height: 60px;
  display: flex;
  flex-flow: row nowrap;
  align-items: center;
}

#header-nav .logoBox img {
  width: 30px;
  height: 30px;
  margin-right: 15px;
}

#header-nav .title {
  font-weight: 700;
}
#header-nav .loginShowBox {
  display: flex;
  height: 100%;
  flex-flow: row nowrap;
}
#header-nav .headerMain {
  display: flex;
  width: 100%;
  flex-flow: row nowrap;
}
#header-nav .loginShowBox .header-box {
  height: 30px;
  width: 30px;
  margin-right: 30px;
  font-weight: 700;
}

#header-nav .loginShowBox .user-name {
  height: 30px;
}

#header-nav .header-box img {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  overflow: hidden;
}
</style>
