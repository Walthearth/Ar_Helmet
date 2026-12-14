/**
 * 全局信令服务管理
 */
// @ts-nocheck
import { defineStore } from 'pinia';
import { ref } from 'vue';
import { SignalingService } from '../services/SignalingService';


export const useSignalingStore = defineStore('signaling', () => {
  // 全局唯一的SignalingService实例
  const signalingService = ref<SignalingService | null>(null);

  /**
   * 创建或获取SignalingService
   */
  function getOrCreateService(): SignalingService {
    if (!signalingService.value) {
      const wsUrl = import.meta.env.VITE_CHAT_URL as string | undefined;
      if (!wsUrl) {
        throw new Error('VITE_CHAT_URL 未配置，请在 .env 文件中设置 WebSocket 地址');
      }
      const service = new SignalingService(wsUrl);
      signalingService.value = service as SignalingService;
    }
    return signalingService.value;
  }

  /**
   * 断开连接
   */
  function disconnect() {
    if (signalingService.value) {
      signalingService.value.disconnect();
      signalingService.value = null;
    }
  }

  return {
    signalingService,
    getOrCreateService,
    disconnect,
  };
});

