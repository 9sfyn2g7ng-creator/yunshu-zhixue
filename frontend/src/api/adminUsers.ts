import { get, getPage, patch, post, postNoContent } from './client'
import type {
  AdminPasswordResetPayload,
  AdminRole,
  AdminUser,
  AdminUserCreatePayload,
  AdminUserQueryParams,
  AdminUserUpdatePayload,
} from '@/types/api/admin'

export function fetchAdminUsers(params: AdminUserQueryParams) {
  return getPage<AdminUser>('/admin/admin-users', { params })
}

export function createAdminUser(payload: AdminUserCreatePayload) {
  return post<AdminUser>('/admin/admin-users', payload)
}

export function updateAdminUser(id: string, payload: AdminUserUpdatePayload) {
  return patch<AdminUser>(`/admin/admin-users/${id}`, payload)
}

export function disableAdminUser(id: string) {
  return postNoContent(`/admin/admin-users/${id}/disable`)
}

export function enableAdminUser(id: string) {
  return postNoContent(`/admin/admin-users/${id}/enable`)
}

export function resetAdminPassword(id: string, payload: AdminPasswordResetPayload) {
  return postNoContent(`/admin/admin-users/${id}/reset-password`, payload)
}

export function fetchAdminRoles() {
  return get<AdminRole[]>('/admin/roles')
}