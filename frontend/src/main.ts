import { createApp, type Component } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus, { ElMessage } from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import 'element-plus/dist/index.css'
import '@/styles/tokens.css'
import '@/styles/app.css'
import '@/styles/admin.css'
import '@/styles/student-aurora.css'
import '@/styles/admin-clean.css'
import App from './App.vue'
import router from './router'
import { setupGuards } from './router/guards'
import { useAuthStore } from './stores/auth'
import { useSystemStore } from './stores/system'
import { APP_SCOPE } from './config/app'
import type { Scope } from './types/api/common'

const app = createApp(App)
document.documentElement.classList.toggle('student-aurora', APP_SCOPE === 'student')
document.documentElement.classList.toggle('admin-clean', APP_SCOPE === 'admin')
const pinia = createPinia()

app.use(pinia)
app.use(ElementPlus, { locale: zhCn })

const systemStore = useSystemStore()

for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component as Component)
}

setupGuards(router)

window.addEventListener('auth:expired', (event) => {
  const scope = (event as CustomEvent<{ scope: Scope }>).detail?.scope
  if (scope !== APP_SCOPE) {
    return
  }
  const auth = useAuthStore()
  if (scope === 'admin') {
    auth.clearAdmin()
    void router.replace({ name: 'admin-login' })
  } else {
    auth.clearStudent()
    void router.replace({ name: 'student-login' })
  }
  ElMessage.warning('登录状态已失效，请重新登录')
})

void (async () => {
  if (import.meta.env.VITE_DEMO === 'true') {
    const { installDemo } = await import('./demo')
    installDemo()
  }
  // 演示模式必须先安装演示数据层，再启动路由，避免守卫提前发起真实请求。
  app.use(router)
  await systemStore.loadPublicSettings()
  document.title = APP_SCOPE === 'admin'
    ? `${systemStore.platformName} · 管理后台`
    : systemStore.platformName
  app.mount('#app')
})()
