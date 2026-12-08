import { reactive } from 'vue'
import type { Scope } from '@/types/api/common'

/**
 * Access token 只保存在内存中；页面刷新后通过 httpOnly refresh Cookie 恢复。
 */
export const tokenState = reactive<Record<Scope, string | null>>({
  student: null,
  admin: null,
})

export function setAccessToken(scope: Scope, token: string): void {
  tokenState[scope] = token
}

export function getAccessToken(scope: Scope): string | null {
  return tokenState[scope]
}

export function clearAccessToken(scope: Scope): void {
  tokenState[scope] = null
}

export function clearAllAccessTokens(): void {
  tokenState.student = null
  tokenState.admin = null
}