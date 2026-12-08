import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchMe, loginStudent as apiLoginStudent, logoutStudent as apiLogoutStudent, registerStudent as apiRegisterStudent } from '@/api/auth'
import { loginAdmin as apiLoginAdmin, logoutAdmin as apiLogoutAdmin } from '@/api/admin'
import { refreshAccessToken } from '@/api/client'
import { clearAccessToken, setAccessToken, tokenState } from '@/api/session'
import { APP_SCOPE } from '@/config/app'
import type {
  AdminLoginPayload,
  AdminProfile,
  LoginPayload,
  RegisterPayload,
  StudentProfile,
} from '@/types/api/auth'

const ADMIN_PROFILE_KEY = 'ys_admin_profile'

function loadAdminProfile(): AdminProfile | null {
  try {
    const raw = localStorage.getItem(ADMIN_PROFILE_KEY)
    return raw ? (JSON.parse(raw) as AdminProfile) : null
  } catch {
    return null
  }
}

function saveAdminProfile(profile: AdminProfile | null): void {
  if (profile) {
    localStorage.setItem(ADMIN_PROFILE_KEY, JSON.stringify(profile))
  } else {
    localStorage.removeItem(ADMIN_PROFILE_KEY)
  }
}

export const useAuthStore = defineStore('auth', () => {
  const student = ref<StudentProfile | null>(null)
  const admin = ref<AdminProfile | null>(loadAdminProfile())
  const initialized = ref(false)
  let restorePromise: Promise<void> | null = null

  const isStudentAuthenticated = computed(() => Boolean(tokenState.student))
  const isAdminAuthenticated = computed(() => Boolean(tokenState.admin))

  async function loginStudent(payload: LoginPayload): Promise<StudentProfile> {
    const session = await apiLoginStudent(payload)
    setAccessToken('student', session.access_token)
    student.value = session.student
    initialized.value = true
    return session.student
  }

  async function registerStudent(payload: RegisterPayload): Promise<StudentProfile> {
    const session = await apiRegisterStudent(payload)
    setAccessToken('student', session.access_token)
    student.value = session.student
    initialized.value = true
    return session.student
  }

  async function loginAdmin(payload: AdminLoginPayload): Promise<AdminProfile> {
    const session = await apiLoginAdmin(payload)
    setAccessToken('admin', session.access_token)
    admin.value = session.admin
    saveAdminProfile(session.admin)
    initialized.value = true
    return session.admin
  }

  function clearStudent(): void {
    clearAccessToken('student')
    student.value = null
  }

  function clearAdmin(): void {
    clearAccessToken('admin')
    admin.value = null
    saveAdminProfile(null)
  }

  function patchAdminProfile(profile: AdminProfile): void {
    admin.value = profile
    saveAdminProfile(profile)
  }

  function patchStudentProfile(profile: StudentProfile): void {
    student.value = profile
  }

  async function logoutStudent(): Promise<void> {
    try {
      await apiLogoutStudent()
    } finally {
      clearStudent()
    }
  }

  async function logoutAdmin(): Promise<void> {
    try {
      await apiLogoutAdmin()
    } finally {
      clearAdmin()
    }
  }

  /**
   * 页面刷新后通过 httpOnly refresh Cookie 恢复内存中的 access token。
   * 学员与后台会话域相互独立，互不影响。
   */
  async function restore(): Promise<void> {
    if (initialized.value) {
      return
    }
    if (restorePromise) {
      return restorePromise
    }
    restorePromise = (async () => {
      try {
        if (APP_SCOPE === 'admin') {
          if (!tokenState.admin) {
            try {
              await refreshAccessToken('admin')
            } catch {
              // 没有可用的后台会话。
            }
          }
          if (tokenState.admin && !admin.value) {
            admin.value = loadAdminProfile()
          }
        } else {
          if (!tokenState.student) {
            try {
              await refreshAccessToken('student')
            } catch {
              // 没有可用的学员会话，保持未登录状态。
            }
          }
          if (tokenState.student) {
            try {
              student.value = await fetchMe()
            } catch {
              clearStudent()
            }
          }
        }
      } finally {
        initialized.value = true
        restorePromise = null
      }
    })()
    return restorePromise
  }

  return {
    student,
    admin,
    initialized,
    isStudentAuthenticated,
    isAdminAuthenticated,
    loginStudent,
    registerStudent,
    loginAdmin,
    logoutStudent,
    logoutAdmin,
    clearStudent,
    clearAdmin,
    patchAdminProfile,
    patchStudentProfile,
    restore,
  }
})