import { ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchPublicSystemSettings } from '@/api/systemSettings'

export const useSystemStore = defineStore('system', () => {
  const platformName = ref('云枢智学')

  async function loadPublicSettings(): Promise<void> {
    try {
      const settings = await fetchPublicSystemSettings()
      if (settings.platform_name) {
        platformName.value = settings.platform_name
      }
    } catch {
      // 公共设置失败时使用默认平台名，不阻塞登录页与布局渲染。
    }
  }

  return { platformName, loadPublicSettings }
})