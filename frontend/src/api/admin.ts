import { post, postNoContent } from './client'
import type { AdminLoginPayload, AdminSession } from '@/types/api/auth'

export function loginAdmin(payload: AdminLoginPayload) {
  return post<AdminSession>('/admin/auth/login', payload)
}

export function logoutAdmin() {
  return postNoContent('/admin/auth/logout')
}