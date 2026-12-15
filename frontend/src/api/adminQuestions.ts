import { get, getPage, http, patch, post } from './client'
import type { ApiEnvelope } from '@/types/api/common'
import type { ImportResult } from '@/types/api/import'
import type {
  AdminInterviewQuestion,
  AdminQuestion,
  InterviewQuestionPayload,
  InterviewQuestionQueryParams,
  ParsedQuestion,
  QuestionBankOptions,
  QuestionPayload,
  QuestionQueryParams,
  ReviewPayload,
  StatusResult,
} from '@/types/api/question'

export function fetchQuestionBankOptions() {
  return get<QuestionBankOptions>('/admin/question-bank/options')
}

export function fetchAdminQuestions(params: QuestionQueryParams) {
  return getPage<AdminQuestion>('/admin/questions', { params })
}

export function fetchAdminQuestionDetail(id: string) {
  return get<AdminQuestion>(`/admin/questions/${id}`)
}

export function createQuestion(payload: QuestionPayload) {
  return post<AdminQuestion>('/admin/questions', payload)
}

export function parseQuestionText(text: string) {
  return post<ParsedQuestion>('/admin/questions/parse-text', { text }, { timeout: 60000 })
}

export async function parseQuestionImage(file: File): Promise<ParsedQuestion> {
  const form = new FormData()
  form.append('file', file)
  const response = await http.post<ApiEnvelope<ParsedQuestion>>(
    '/admin/questions/parse-image',
    form,
    { timeout: 60000 },
  )
  return response.data.data
}

export function updateQuestion(id: string, payload: QuestionPayload) {
  return patch<AdminQuestion>(`/admin/questions/${id}`, payload)
}

export function submitQuestionReview(id: string) {
  return post<StatusResult>(`/admin/questions/${id}/submit-review`)
}

export function publishQuestion(id: string) {
  return post<StatusResult>(`/admin/questions/${id}/publish`)
}

export function reviewQuestion(id: string, payload: ReviewPayload) {
  return post<StatusResult>(`/admin/questions/${id}/review`, payload)
}

export function offlineQuestion(id: string) {
  return post<StatusResult>(`/admin/questions/${id}/offline`)
}

export function fetchAdminInterviewQuestions(params: InterviewQuestionQueryParams) {
  return getPage<AdminInterviewQuestion>('/admin/interview-questions', { params })
}

export function fetchAdminInterviewQuestionDetail(id: string) {
  return get<AdminInterviewQuestion>(`/admin/interview-questions/${id}`)
}

export function createInterviewQuestion(payload: InterviewQuestionPayload) {
  return post<AdminInterviewQuestion>('/admin/interview-questions', payload)
}

export function updateInterviewQuestion(id: string, payload: InterviewQuestionPayload) {
  return patch<AdminInterviewQuestion>(`/admin/interview-questions/${id}`, payload)
}

export function submitInterviewQuestionReview(id: string) {
  return post<StatusResult>(`/admin/interview-questions/${id}/submit-review`)
}

export function publishInterviewQuestion(id: string) {
  return post<StatusResult>(`/admin/interview-questions/${id}/publish`)
}

export function reviewInterviewQuestion(id: string, payload: ReviewPayload) {
  return post<StatusResult>(`/admin/interview-questions/${id}/review`, payload)
}

export function offlineInterviewQuestion(id: string) {
  return post<StatusResult>(`/admin/interview-questions/${id}/offline`)
}

export async function downloadQuestionTemplate(kind: 'questions' | 'interview-questions'): Promise<Blob> {
  const response = await http.get(`/admin/imports/${kind}/template`, { responseType: 'blob' })
  return response.data as Blob
}

export function importQuestions(kind: 'questions' | 'interview-questions', fileId: string) {
  return post<ImportResult>(`/admin/imports/${kind}`, { file_id: fileId }, { timeout: 60000 })
}