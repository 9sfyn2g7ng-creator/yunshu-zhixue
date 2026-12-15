import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

const backend = process.env.VITE_BACKEND_URL || 'http://127.0.0.1:8080'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const isAdmin = mode === 'admin'

  return {
    // GitHub Pages 等项目站点部署在子路径下时，通过 VITE_BASE_PATH 指定。
    base: env.VITE_BASE_PATH || '/',
    plugins: [vue()],
    define: {
      __APP_SCOPE__: JSON.stringify(isAdmin ? 'admin' : 'student'),
    },
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: {
      // 学员端 5173，管理端 5174；端口被占用时直接失败，避免静默换端口。
      port: isAdmin ? 5174 : 5173,
      strictPort: true,
      proxy: {
        '/api': { target: backend, changeOrigin: true },
        '/healthz': { target: backend, changeOrigin: true },
        '/readyz': { target: backend, changeOrigin: true },
      },
    },
    build: {
      // 学员端 / 管理端分别构建；基础库单独分包，便于浏览器缓存。
      outDir: isAdmin ? 'dist/admin' : 'dist/student',
      rollupOptions: {
        output: {
          manualChunks: {
            'vue-vendor': ['vue', 'vue-router', 'pinia', 'axios'],
            'element-plus': ['element-plus', '@element-plus/icons-vue'],
          },
        },
      },
      chunkSizeWarningLimit: 1200,
    },
  }
})