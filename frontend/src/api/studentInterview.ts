import { get, getPage, post, postNoContent } from './client'
import type {
  CreateInterviewPayload,
  InterviewAnswerSubmitResult,
  InterviewCreateResult,
  InterviewNextResult,
  InterviewReportPdf,
  InterviewReportStatus,
  InterviewSession,
  InterviewSessionSummary,
  InterviewSubmitResult,
} from '@/types/api/interview'

export function createInterviewSession(payload: CreateInterviewPayload) {
  return post<InterviewCreateResult>('/interview-sessions', payload)
}

export function fetchInterviewSessions(params: {
  status?: string
  direction_id?: string
  page?: number
  page_size?: number
}) {
  return getPage<InterviewSessionSummary>('/interview-sessions', { params })
}

export function fetchInterviewSession(id: string) {
  return get<InterviewSession>(`/interview-sessions/${id}`)
}

export function submitInterviewAnswer(
  sessionId: string,
  payload: { question_id: string; answer_text: string },
) {
  // 追问由真实模型生成，允许比默认 15 秒更长的等待；后端超时会自动回退规则追问。
  return post<InterviewAnswerSubmitResult>(
    `/interview-sessions/${sessionId}/answers`,
    payload,
    { timeout: 60000 },
  )
}

export function submitInterviewFollowUp(
  sessionId: string,
  questionId: string,
  payload: { answer_text: string },
) {
  return post<InterviewNextResult>(
    `/interview-sessions/${sessionId}/answers/${questionId}/follow-up`,
    payload,
  )
}

export function submitInterview(sessionId: string) {
  return post<InterviewSubmitResult>(`/interview-sessions/${sessionId}/submit`, {})
}

export function fetchInterviewReport(sessionId: string) {
  return get<InterviewReportStatus>(`/interview-sessions/${sessionId}/report`)
}

export function retryInterviewReport(sessionId: string) {
  return post<InterviewSubmitResult>(`/interview-sessions/${sessionId}/report/retry`, {})
}

export function fetchInterviewReportPdf(sessionId: string) {
  return get<InterviewReportPdf>(`/interview-sessions/${sessionId}/report/pdf`)
}

export function abandonInterviewSession(sessionId: string) {
  return postNoContent(`/interview-sessions/${sessionId}/abandon`)
}