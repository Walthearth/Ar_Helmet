import { fileURLToPath, URL } from 'node:url';
import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';
import vueDevTools from 'vite-plugin-vue-devtools';
// https://vite.dev/config/
export default defineConfig(({ mode }) => {
    const isDevelopment = mode === 'development';
    return {
        build: {
            commonjsOptions: {
                transformMixedEsModules: true
            }
        },
        //代理配置（前端对跨域的解决）
        server: isDevelopment ? {
            proxy: {
                '/api': {
                    target: 'http://localhost:8706',
                    changeOrigin: true,
                    logLevel: 'debug', // 开启调试日志，在终端查看代理匹配情况
                }
            }
        } : {},
        plugins: [
            vue(),
            vueDevTools(),
        ],
        resolve: {
            alias: {
                '@': fileURLToPath(new URL('./src', import.meta.url))
            },
        },
    };
});
