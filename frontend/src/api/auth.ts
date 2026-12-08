import { get, patch, post, postNoContent } from './client'
import type {
  LoginPayload,
  PasswordResetPayload,
  RegisterPayload,
  StudentProfile,
  StudentSession,
  VerificationCodePayload,
  VerificationCodeResponse,
} from '@/types/api/auth'

export function sendVerificationCode(payload: VerificationCodePayload) {
  return post<VerificationCodeResponse>('/auth/verification-codes', payload)
}

export function loginStudent(payload: LoginPayload) {
  return post<StudentSession>('/auth/login', payload)
}

export function registerStudent(payload: RegisterPayload) {
  return post<StudentSession>('/auth/register', payload)
}

export function fetchMe() {
  return get<StudentProfile>('/me')
}

export function updateMe(payload: { nickname?: string; avatar_file_id?: string }) {
  return patch<StudentProfile>('/me', payload)
}

export function cancelAccount(payload: { password: string; confirmation: boolean }) {
  return postNoContent('/me/cancel', payload)
}

export function logoutStudent() {
  return postNoContent('/auth/logout')
}

export function resetPassword(payload: PasswordResetPayload) {
  return postNoContent('/auth/password-reset', payload)
}