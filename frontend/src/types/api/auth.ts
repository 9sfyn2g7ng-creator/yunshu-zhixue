export type AccountType = 'phone' | 'email'

export interface StudentProfile {
  id: string
  nickname: string
  avatar_file_id: string | null
  avatar_url: string | null
  account_type: AccountType
  account_masked: string
  status: string
  created_at: string | null
  last_login_at: string | null
}

export interface StudentSession {
  access_token: string
  token_type: string
  expires_in: number
  student: StudentProfile
}

export interface TokenResponse {
  access_token: string
  token_type: string
  expires_in: number
}

export interface AdminProfile {
  id: string
  account: string
  name: string
  role: string
  status: string
  last_login_at: string | null
  created_at: string | null
  updated_at: string | null
}

export interface AdminSession {
  access_token: string
  token_type: string
  expires_in: number
  admin: AdminProfile
}

export interface VerificationCodeResponse {
  expires_in: number
  retry_after: number
}

export type VerificationPurpose = 'register' | 'login' | 'reset_password'

export interface VerificationCodePayload {
  account_type: AccountType
  account: string
  purpose: VerificationPurpose
}

export interface LoginPayload {
  login_type: 'password' | 'code'
  account_type: AccountType
  account: string
  password?: string
  verification_code?: string
}

export interface RegisterPayload {
  account_type: AccountType
  account: string
  verification_code: string
  password: string
  nickname?: string
  agreement: boolean
}

export interface PasswordResetPayload {
  account_type: AccountType
  account: string
  verification_code: string
  new_password: string
}

export interface AdminLoginPayload {
  account: string
  password: string
}

export interface FileAsset {
  id: string
  category: string
  original_name: string
  mime_type: string
  size_bytes: number
  access_scope: string
  signed_url: string
  expires_at: string
}