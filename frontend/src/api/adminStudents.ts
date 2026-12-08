import { get, getPage, postNoContent } from './client'
import type { AdminPasswordResetPayload } from '@/types/api/admin'
import type { FileAsset } from '@/types/api/auth'
import type {
  AdminInterviewSession,
  AdminLearningRecord,
  AdminLearningRecordQueryParams,
  AdminPracticeSession,
  AdminStudentDetail,
  AdminStudentQueryParams,
  AdminStudentStats,
  AdminStudentSummary,
} from '@/types/api/student'

export function fetchAdminStudentStats() {
  return get<AdminStudentStats>('/admin/students/stats')
}

export function fetchAdminStudents(params: AdminStudentQueryParams) {
  return getPage<AdminStudentSummary>('/admin/students', { params })
}

export function fetchAdminStudentDetail(id: string) {
  return get<AdminStudentDetail>(`/admin/students/${id}`)
}

export function exportAdminStudents(params: Pick<AdminStudentQueryParams, 'keyword' | 'status'>) {
  return get<FileAsset>('/admin/students/export', { params })
}

export function fetchAdminStudentLearningRecords(
  id: string,
  params: AdminLearningRecordQueryParams,
) {
  return getPage<AdminLearningRecord>(`/admin/students/${id}/learning-records`, { params })
}

export function fetchAdminStudentPracticeSessions(
  id: string,
  params: { page?: number; page_size?: number },
) {
  return getPage<AdminPracticeSession>(`/admin/students/${id}/practice-sessions`, { params })
}

export function fetchAdminStudentInterviewSessions(
  id: string,
  params: { page?: number; page_size?: number },
) {
  return getPage<AdminInterviewSession>(`/admin/students/${id}/interview-sessions`, { params })
}

export function disableStudent(id: string) {
  return postNoContent(`/admin/students/${id}/disable`)
}

export function enableStudent(id: string) {
  return postNoContent(`/admin/students/${id}/enable`)
}

export function resetStudentPassword(id: string, payload: AdminPasswordResetPayload) {
  return postNoContent(`/admin/students/${id}/reset-password`, payload)
}