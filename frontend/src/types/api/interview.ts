export type InterviewDifficulty = 'basic' | 'advanced'
export type InterviewStatus = 'in_progress' | 'generating' | 'completed' | 'failed' | 'expired'
export type FollowUpStatus = 'pending' | 'none' | 'ready' | 'answered'

export interface InterviewQuestion {
  id: string
  question_text: string
  difficulty: string | null
  position: string
  round: string
  type: 'main' | 'follow_up'
  parent_id: string | null
}

export interface InterviewAnswerDraft {
  question_id: string
  answer_text: string
  follow_up_question: string | null
  follow_up_answer: string | null
  follow_up_status: FollowUpStatus | null
  answered_at: string | null
  follow_up_answered_at: string | null
}

export interface InterviewSession {
  id: string
  direction_id: string
  difficulty: InterviewDifficulty
  position: string
  round: string
  status: InterviewStatus
  current_index: number
  started_at: string
  expires_at: string
  submitted_at: string | null
  last_activity_at: string
  questions: InterviewQuestion[]
  answers: InterviewAnswerDraft[]
  completed_questions: number
  total_questions: number
  can_submit: boolean
}

export interface CreateInterviewPayload {
  direction_id: string
  difficulty: InterviewDifficulty
}

export interface InterviewCreateResult {
  session: InterviewSession
  first_question: InterviewQuestion | null
  warnings: string[]
}

export interface InterviewAnswerSubmitResult {
  question_id: string
  follow_up_question: string | null
  follow_up_status: FollowUpStatus
  next_question: InterviewQuestion | null
  current_index: number
  can_submit: boolean
}

export interface InterviewNextResult {
  next_question: InterviewQuestion | null
  current_index: number
  can_submit: boolean
}

export interface InterviewSubmitResult {
  status: InterviewStatus
  report_status: InterviewStatus
}

export interface InterviewSessionSummary {
  id: string
  direction_id: string
  direction_name: string
  difficulty: InterviewDifficulty
  position: string
  round: string
  status: InterviewStatus
  total_score: number | null
  started_at: string
  submitted_at: string | null
  created_at: string
}

export interface InterviewQuestionReview {
  question_text: string
  answer_text: string
  follow_up_question: string | null
  follow_up_answer: string | null
  score: number
  comment: string | null
  reference_answer: string
}

export interface InterviewReport {
  id: string
  session_id: string
  report_no: string
  direction_id: string
  direction_name: string
  difficulty: InterviewDifficulty
  position: string
  round: string
  total_score: number
  basic_score: number
  project_score: number
  expression_score: number
  strengths: string | null
  weaknesses: string | null
  suggestions: string | null
  question_reviews: InterviewQuestionReview[]
  submitted_at: string | null
  generated_at: string
  prompt_version: string | null
  model_name: string | null
}

export interface InterviewReportStatus {
  status: InterviewStatus
  error_code: string | null
  report: InterviewReport | null
}

export interface InterviewReportPdf {
  file_id: string
  download_url: string
  expires_at: string
}