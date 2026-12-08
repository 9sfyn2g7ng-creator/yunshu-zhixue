import type { Router } from 'vue-router'
import { APP_SCOPE } from '@/config/app'
import { useAuthStore } from '@/stores/auth'
import { useSystemStore } from '@/stores/system'

export function setupGuards(router: Router): void {
  router.beforeEach(async (to) => {
    const system = useSystemStore()
    const appLabel = APP_SCOPE === 'admin'
      ? `${system.platformName} · 管理后台`
      : system.platformName
    document.title = to.meta.title ? `${to.meta.title} · ${appLabel}` : appLabel

    const auth = useAuthStore()
    await auth.restore()

    if (to.meta.public) {
      if ((to.name === 'student-login' || to.name === 'student-register') && auth.isStudentAuthenticated) {
        return { name: 'student-home' }
      }
      if (to.name === 'admin-login' && auth.isAdminAuthenticated) {
        return { name: 'admin-dashboard' }
      }
      return true
    }

    if (to.meta.scope === 'admin' && !auth.isAdminAuthenticated) {
      return { name: 'admin-login', query: { redirect: to.fullPath } }
    }
    if (to.meta.scope === 'student' && !auth.isStudentAuthenticated) {
      return { name: 'student-login', query: { redirect: to.fullPath } }
    }
    const homeName =
      auth.admin?.role === 'customer_service' ? 'admin-students' : 'admin-dashboard'
    if (to.meta.superAdminOnly && auth.admin?.role !== 'super_admin') {
      return { name: homeName }
    }
    const allowedRoles = to.meta.roles
    if (Array.isArray(allowedRoles) && auth.admin && !allowedRoles.includes(auth.admin.role)) {
      return { name: homeName }
    }
    return true
  })
}