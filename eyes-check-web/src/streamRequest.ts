// src/utils/streamRequest.js
// 流式请求的基础路径（可与Axios的相同或不同）
import { useAuthStore } from '@/stores/authStore.ts'
//不同环境下的STREAM_BASE_URL是不一样的
const STREAM_BASE_URL = import.meta.env.VITE_STREAM_API_BASE_URL;
/**
 * 专用的流式请求函数
 * @param {string} path - API路径（如 '/ai/chat'）
 * @param chatId
 * @param text
 * @param {object} options - 请求配置，同fetch的init对象
 * @returns {Promise<Response>} - 返回原始的Response对象，以便调用方处理流
 */

// 为options参数定义明确的接口
interface StreamRequestOptions {
  method?: string;
  headers?: Record<string, string>;
  body?: any;
  // 其他fetch支持的属性
}

export async function fetchStream(
  path:string,
  chatId:string|number,
  text:any,
  options:StreamRequestOptions = {}) {
  // 1. 检查基础URL是否配置
  if (!STREAM_BASE_URL) {
    console.warn('警告: VITE_STREAM_API_BASE_URL 未设置，使用默认路径');
  }
  const authStore =  useAuthStore()
  // 构建完整路径
  const fullPath = `${STREAM_BASE_URL}${path.startsWith('/') ? path : '/' + path}`;
  // 2. 手动拼接完整URL
  const url = new URL(fullPath, window.location.origin);

  if (chatId) {
    url.searchParams.append('chatId', typeof chatId === 'string' ? chatId : chatId+"");
  }
  // 3. 合并配置，确保SSE必需的请求头
  const defaultOptions = {
    method: 'POST',
    headers: {
      'Accept': 'text/event-stream', // 关键：告知服务器需要流
      'Authorization':`${authStore.token}`
    },
    // 流式请求通常不设超时，或设置一个很长的超时
    // timeout: 0,
    body: text instanceof FormData? text : new URLSearchParams({prompt:text})
  };
  const mergedOptions = {
    ...defaultOptions,
    ...options,
    headers: {
      ...defaultOptions.headers,
      ...options.headers,
    },
  };

  // 4. 发起请求并返回Response对象（不在这里检查response.ok，让调用方处理）
  const response = await fetch(url, mergedOptions);

  // 注意：这里不检查response.ok，让调用方可以读取错误响应体
  // 只检查response是否存在
  if (!response) {
    throw new Error('请求失败：无法获取响应');
  }

  return response; // 返回原始Response，让调用方用 response.body.getReader() 读取流
}
