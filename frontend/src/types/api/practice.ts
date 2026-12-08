export type PracticeMode = 'stage' | 'course' | 'wrong' | 'exam'
export type PracticeOrder = 'sequence' | 'random'
export type PracticeStatus = 'in_progress' | 'submitted' | 'expired'
export type PracticeGradingStatus = 'none' | 'pending' | 'completed' | 'failed'

export interface PracticeQuestion {
  id: string
  course_id: string
  type: string
  stem: string
  options: string[] | null
  difficulty: string
}

export interface PracticeAnswerFeedback {
  is_correct: boolean
  score: number
  max_score: number
  correct_answer: string
  explanation: string | null
  score_points: string[] | null
  score_point_hits: Array<{ point: string; hit: boolean }> | null
  ai_comment: string | null
}

export interface PracticeAnswerDraft {
  question_id: string
  answer_value: unknown
  saved_at: string | null
  feedback: PracticeAnswerFeedback | null
}

export interface PracticeSession {
  id: string
  mode: PracticeMode
  stage_id: string | null
  course_id: string | null
  title: string
  order_type: PracticeOrder
  question_count: number
  current_index: number
  elapsed_ms: number
  timer_state: 'running' | 'paused'
  status: PracticeStatus
  grading_status: PracticeGradingStatus
  submitted_at: string | null
  deadline_at: string | null
  expires_at: string | null
  last_activity_at: string
  questions: PracticeQuestion[]
  answers: PracticeAnswerDraft[]
}

export interface PracticeComposition {
  judgment: number
  single: number
  multiple: number
  short: number
}

export interface CreatePracticeSessionPayload {
  mode: PracticeMode
  scope_id?: string | null
  count?: number
  order?: PracticeOrder
  question_ids?: string[] | null
  source_session_id?: string | null
}

export interface CreatePracticeSessionResult {
  session: PracticeSession
  warnings: string[]
  composition: PracticeComposition
}

export interface SavePracticeAnswerPayload {
  answer_value: unknown
  current_index?: number
}

export interface SavePracticeAnswerResult {
  question_id: string
  answer_value: unknown
  saved_at: string | null
  feedback: PracticeAnswerFeedback | null
}

export interface SavePracticeAnswersPayload {
  answers: Array<{ question_id: string; answer_value: unknown }>
  current_index?: number
}

export interface SavePracticeAnswersResult {
  saved_count: number
  saved_at: string
}

export interface PracticeTimerState {
  timer_state: 'running' | 'paused'
  elapsed_ms: number
  last_resumed_at: string | null
  expires_at: string | null
  server_time: string
}

export interface PracticeSubmitResult {
  result_id: string
  status: PracticeStatus
  grading_status: PracticeGradingStatus
  submitted_at: string | null
}

export interface PracticeResultSummary {
  correct_count: number
  accuracy: number
  score: number | null
  total: number
}

export interface PracticeSessionSummary {
  id: string
  mode: PracticeMode
  title: string
  question_count: number
  status: PracticeStatus
  grading_status: PracticeGradingStatus
  elapsed_ms: number
  submitted_at: string | null
  created_at: string
  last_activity_at: string
  result_summary: PracticeResultSummary | null
}

export interface PracticeTypeStat {
  type: string
  total: number
  correct: number
  accuracy: number
}

export interface PracticeReviewQuestion extends PracticeQuestion {
  answer: unknown
  explanation: string | null
  score_points: string[] | null
}

export interface PracticeReviewItem {
  question: PracticeReviewQuestion
  answer_value: unknown
  score: number | null
  max_score: number
  is_correct: boolean | null
  score_point_hits: Array<{ point: string; hit: boolean }> | null
  ai_comment: string | null
  judged_at: string | null
}

export interface PracticeResult {
  session_id: string
  mode: PracticeMode
  status: PracticeStatus
  grading_status: PracticeGradingStatus
  question_count: number
  correct_count: number
  accuracy: number
  score: number | null
  total: number
  by_type: PracticeTypeStat[]
  review: PracticeReviewItem[]
  submitted_at: string | null
  grading_error: string | null
  elapsed_ms: number
}

export interface WrongQuestionPublic {
  id: string
  type: string
  stem: string
}

export interface WrongQuestionItem {
  question: WrongQuestionPublic
  last_wrong_at: string
}

export interface WrongQuestionGroup {
  course_id: string
  course_name: string
  count: number
  questions: WrongQuestionItem[]
}

export interface WrongQuestionGroups {
  groups: WrongQuestionGroup[]
}

export interface WrongQuestionDetail {
  question: {
    id: string
    course_id: string
    course_name: string
    type: string
    stem: string
    options: string[] | null
    difficulty: string
    answer: unknown
    explanation: string | null
    score_points: string[] | null
  }
  last_wrong_at: string
}

export interface WrongQuestionAiExplainResult {
  content: string
  model_name: string
  prompt_version: string
}

export interface WrongQuestionAiDiagnosisCourse {
  course_id: string
  course_name: string
  stage_name: string
  count: number
}

export interface WrongQuestionAiDiagnosisResult {
  question_count: number
  courses: WrongQuestionAiDiagnosisCourse[]
  summary: string
  weak_points: string[]
  error_patterns: string[]
  suggestions: string[]
  model_name: string
  prompt_version: string | null
}