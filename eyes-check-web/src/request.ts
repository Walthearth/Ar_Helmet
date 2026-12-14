import axios from 'axios'
import { message } from 'ant-design-vue'
import { useAuthStore } from '@/stores/authStore.ts'
import router from '@/router'

const myAxios = axios.create({
  baseURL: import.meta.env.VITE_BASE_URL,
  timeout: 20000,
  withCredentials: true
});

// 添加请求拦截器
myAxios.interceptors.request.use(function (config) {
  const authStore  = useAuthStore()
  if (authStore.token) {
    config.headers.Authorization = `${authStore.token}`
  }
  return config;
}, function (error) {
  return Promise.reject(error);
});

// 防止重复跳转登录页
let loginRedirectPending = false;

// 添加响应拦截器
myAxios.interceptors.response.use(function (response) {
  const  authStore = useAuthStore()

  if (response.config.responseType === 'blob') {
    return response;
  }

  if (response.data && response.data.code === 202) {
    if (
      !response.request.responseURL.includes('/user/login') &&
      !window.location.pathname.includes('/user/login') &&
      !loginRedirectPending
    ) {
      loginRedirectPending = true;
      authStore.clearAuth();
      message.warning("登录已过期，请重新登录");
      router.push({ path: '/user/login', query: { redirect: window.location.pathname } }).finally(() => {
        loginRedirectPending = false;
      });
    }
  }

  return response;

}, function (error) {
  return Promise.reject(error);
});

export default myAxios;
