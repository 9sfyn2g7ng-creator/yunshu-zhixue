export interface SystemSettings {
  platform_name: string
  verification_code_ttl_seconds: number
  verification_code_resend_seconds: number
  verification_code_daily_limit: number
  login_fail_limit: number
  login_fail_window_minutes: number
  timezone: string
  file_storage: string
  password_min_length: number
  password_max_length: number
  operation_log_retention_days: number
}

export interface SystemSettingsUpdatePayload {
  platform_name: string
  verification_code_ttl_seconds: number
  verification_code_resend_seconds: number
  verification_code_daily_limit: number
  login_fail_limit: number
  login_fail_window_minutes: number
}

export interface PublicSystemSettings {
  platform_name: string
}