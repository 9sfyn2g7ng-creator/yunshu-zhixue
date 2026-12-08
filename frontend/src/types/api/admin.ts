export interface OperationLog {
  id: string
  admin_user_id: string | null
  admin_name: string | null
  admin_account: string | null
  action: string
  object_type: string
  object_id: string | null
  detail: string | null
  request_id: string | null
  ip: string | null
  created_at: string
  deleted_at: string | null
  deleted_by: string | null
  deleted_by_name: string | null
}

export interface OperationLogQueryParams {
  admin_user_id?: string
  object_type?: string
  object_id?: string
  date_from?: string
  date_to?: string
  deleted?: boolean
  page?: number
  page_size?: number
}

export interface AdminUser {
  id: string
  account: string
  name: string
  role: string
  status: string
  last_login_at: string | null
  created_at: string | null
  updated_at: string | null
}

export interface AdminUserQueryParams {
  role?: string
  status?: string
  page?: number
  page_size?: number
}

export interface AdminUserCreatePayload {
  account: string
  password: string
  name: string
  role: string
}

export interface AdminUserUpdatePayload {
  name?: string
  role?: string
  updated_at: string
}

export interface AdminPasswordResetPayload {
  new_password: string
}

export interface AdminRole {
  role: string
  name: string
}

export interface OperationLogDeleteResult {
  deleted_count: number
}

export interface OperationLogRestoreResult {
  restored_count: number
}