import { get, getPage, http, patch, post, postNoContent } from './client'
import type { ApiEnvelope, PageMeta } from '@/types/api/common'
import type {
  CreatePracticeSessionPayload,
  CreatePracticeSessionResult,
  PracticeResult,
  PracticeSession,
  PracticeSessionSummary,
  PracticeSubmitResult,
  PracticeTimerState,
  SavePracticeAnswerPayload,
  SavePracticeAnswerResult,
  SavePracticeAnswersPayload,
  SavePracticeAnswersResult,
  WrongQuestionAiDiagnosisResult,
  WrongQuestionAiExplainResult,
  WrongQuestionDetail,
  WrongQuestionGroups,
} from '@/types/api/practice'

export function createPracticeSession(payload: CreatePracticeSessionPayload) {
  return post<CreatePracticeSessionResult>('/practice-sessions', payload)
}

export function fetchPracticeSessions(params: {
  status?: string
  mode?: string
  direction_id?: string
  stage_id?: string
  course_id?: string
  question_count?: number
  start_date?: string
  end_date?: string
  sort?: 'recent' | 'result_desc' | 'result_asc'
  page?: number
  page_size?: number
}) {
  return getPage<PracticeSessionSummary>('/practice-sessions', { params })
}

export function fetchPracticeSession(id: string) {
  return get<PracticeSession>(`/practice-sessions/${id}`)
}

export function savePracticeAnswer(
  sessionId: string,
  questionId: string,
  payload: SavePracticeAnswerPayload,
) {
  return patch<SavePracticeAnswerResult>(
    `/practice-sessions/${sessionId}/answers/${questionId}`,
    payload,
  )
}

export function saveAllPracticeAnswers(sessionId: string, payload: SavePracticeAnswersPayload) {
  return patch<SavePracticeAnswersResult>(`/practice-sessions/${sessionId}/answers`, payload)
}

export function discardEmptyPracticeSession(sessionId: string) {
  return postNoContent(`/practice-sessions/${sessionId}/discard-if-empty`)
}

export function resumePracticeTimer(sessionId: string) {
  return post<PracticeTimerState>(`/practice-sessions/${sessionId}/timer/resume`)
}

export function pausePracticeTimer(sessionId: string) {
  return post<PracticeTimerState>(`/practice-sessions/${sessionId}/timer/pause`)
}

export function submitPracticeSession(sessionId: string) {
  return post<PracticeSubmitResult>(`/practice-sessions/${sessionId}/submit`, {})
}

export function fetchPracticeResult(sessionId: string) {
  return get<PracticeResult>(`/practice-sessions/${sessionId}/result`)
}

export function retryPracticeGrading(sessionId: string) {
  return post<PracticeSubmitResult>(`/practice-sessions/${sessionId}/grading/retry`, {})
}

export async function fetchWrongQuestions(params: {
  course_id?: string
  page?: number
  page_size?: number
}): Promise<{ data: WrongQuestionGroups; meta: PageMeta }> {
  const response = await http.get<ApiEnvelope<WrongQuestionGroups>>('/wrong-questions', { params })
  return {
    data: response.data.data,
    meta: response.data.meta as unknown as PageMeta,
  }
}

export function fetchWrongQuestionDetail(questionId: string) {
  return get<WrongQuestionDetail>(`/wrong-questions/${questionId}`)
}

export function explainWrongQuestion(
  questionId: string,
  payload: { question?: string },
) {
  return post<WrongQuestionAiExplainResult>(`/wrong-questions/${questionId}/ai-explain`, payload, {
    timeout: 60000,
  })
}

export function diagnoseWrongQuestions(payload: { course_id?: string; stage_id?: string }) {
  return post<WrongQuestionAiDiagnosisResult>('/wrong-questions/ai-diagnosis', payload, {
    timeout: 60000,
  })
}