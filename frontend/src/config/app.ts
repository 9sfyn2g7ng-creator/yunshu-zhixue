export type AppScope = 'student' | 'admin'

/**
 * 由 Vite mode 注入：
 * - vite --mode student -> student
 * - vite --mode admin   -> admin
 */
export const APP_SCOPE: AppScope = __APP_SCOPE__

const protocol = window.location.protocol
const hostname = window.location.hostname
const origin = `${protocol}//${hostname}`

/**
 * 学员端地址，供管理端「返回学员端」使用。
 * 学员端不提供管理端入口。
 * 开发默认 5173；生产默认 80/443；可用 VITE_STUDENT_APP_URL 覆盖。
 */
export const studentAppUrl =
  import.meta.env.VITE_STUDENT_APP_URL || (import.meta.env.DEV ? `${origin}:5173` : origin)