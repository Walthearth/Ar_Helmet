import axios from 'axios';
import { message } from 'ant-design-vue';
import { useAuthStore } from '@/stores/authStore.ts';
const myAxios = axios.create({
    baseURL: import.meta.env.VITE_BASE_URL,
    timeout: 10000,
    withCredentials: true
});
// 添加请求拦截器
myAxios.interceptors.request.use(function (config) {
    const authStore = useAuthStore();
    // 在发送请求之前将token放到请求头中
    if (authStore.token) {
        config.headers.Authorization = `${authStore.token}`;
    }
    return config;
}, function (error) {
    // 对请求错误做些什么
    return Promise.reject(error);
});
// 添加响应拦截器
myAxios.interceptors.response.use(function (response) {
    // 对响应数据做点什么
    //用户未登录，或者token信息失效，我们要重定向到登陆页
    const authStore = useAuthStore();
    //todo修改token失效的返回码
    if (response.data.code === 202) {
        if (
        // 避免重复跳转：排除获取登录信息的接口和当前已在登录页的情况
        !response.request.responseURL.includes('/user/login') &&
            //当前所在页面的路由
            !window.location.pathname.includes('/user/login')) {
            //清空缓存的token
            authStore.clearAll();
            authStore.clearAuth();
            message.warning("请先登录");
            setTimeout(() => {
                window.location.href = '/user/login?redirect=' + window.location.href;
            }, 100);
        }
    }
    return response;
}, function (error) {
    // 超出 2xx 范围的状态码都会触发该函数。
    // 对响应错误做点什么
    return Promise.reject(error);
});
export default myAxios;
