import { ElMessageBox } from 'element-plus'

export type LogoutScope = 'student' | 'admin'

const COPY = {
  student: {
    title: '确认退出登录？',
    message: '退出后需要重新输入账号和密码才能继续学习。',
  },
  admin: {
    title: '确认退出管理后台？',
    message: '退出后需要重新登录后台才能继续管理。',
  },
}

export function useLogoutConfirm() {
  async function confirmLogout(scope: LogoutScope): Promise<boolean> {
    try {
      await ElMessageBox.confirm(COPY[scope].message, COPY[scope].title, {
        confirmButtonText: '退出登录',
        cancelButtonText: '取消',
        type: 'warning',
        closeOnClickModal: false,
        distinguishCancelAndClose: true,
      })
      return true
    } catch {
      return false
    }
  }

  return { confirmLogout }
}