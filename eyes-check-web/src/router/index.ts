import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import LoginView from '@/views/LoginView.vue'
import RegisterView from '@/views/RegisterView.vue'
import { useAuthStore } from '@/stores/authStore.ts'
import DeviceList from '@/views/DeviceList.vue'
import VideoCall from '@/views/VideoCall.vue'


const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
      meta: { requiresAuth: false,
               showFooter: false,
               noContentPadding: true
      }  // 公开页面，不需要登录
    },
    {
      path:'/user/login',
      name:'login',
      component: LoginView,
      meta: { requiresAuth: false ,
        showFooter: false,
        noContentPadding: true}  // 公开页面，不需要登录
    },
    {
      path:'/user/register',
      name:'register',
      component: RegisterView,
      meta: { requiresAuth: false ,
        showFooter: false,
        noContentPadding: true}  // 公开页面，不需要登录
    },
    {
      path: '/admin/devices',
      name: 'devices',
      component: DeviceList,
      meta: { requiresAuth: true }
    },
    {
      path: '/admin/video-call',
      name: 'videocall',
      component: VideoCall,
      // 通话页占满视口：隐藏页脚、去掉内容区留白，避免首屏还要滚动才看到视频
      meta: { requiresAuth: true, showFooter: false, noContentPadding: true, fillViewport: true }
    },
    {
      path: '/about',
      name: 'about',
      component: () => import('@/views/AboutView.vue'),
      meta: { requiresAuth: false }  // 公开页面，不需要登录
    },
    {
      path: '/user/mine',
      name: 'mine',
      component: () => import('@/views/user/MineView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/admin/user-manager',
      name: 'UserManager',
      component: () => import('@/views/admin/UserManager.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/admin/guide',
      name: 'guide',
      component: () => import('@/views/admin/GuideBookView.vue'),
      meta: { requiresAuth: true ,
             showFooter: false,
             noContentPadding: true}
    },
    {
      path: '/common/echarts',
      name: 'myEcharts',
      component: () => import('@/views/common/EchartGraphView.vue'),
      meta: { requiresAuth: true ,
              showFooter: false,
              noContentPadding: true
      }
    },
    {
      path: '/admin/record',
      name: 'record',
      component: () => import('@/views/admin/InspectionRecord.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/admin/recordDetail',
      name: 'recodeDetail',
      component: () => import('@/views/admin/RecodeDetail.vue'),
      meta: { requiresAuth: true }
    },

    {
      path: '/common/AIChart',
      name: 'AIChart',
      component: () => import('@/views/common/TrainControlAIAssistant.vue'),
      meta: { requiresAuth: true,
        showFooter: false,
        noContentPadding: true}
    },

    {
      path: '/admin/test',
      name: 'test',
      component: () => import('@/views/admin/TestPage.vue'),
      meta: { requiresAuth: true,
              showFooter: false,
              noContentPadding: true}
    },
  ],
})

//路由跳转时进行用户数据信息的验证
router.beforeEach((to, from, next) => {
  const authStore =  useAuthStore()
  //检查目标路由是否需要认证
  const requiresAuth = to.meta.requiresAuth
  //需要认证，且未登录
  if (requiresAuth && !authStore.isAuthenticated) {
    // 需要认证但未登录，跳转到登录页
    next({path:'/user/login', query:{next:to.path}})
  }else if (!requiresAuth && authStore.isAuthenticated && to.path === '/user/login') {
    // 已登录用户访问登录页，重定向到首页或其他页面
    next('/')
  } else {
    // 其他情况正常放行
    next()
  }
})

export default router
