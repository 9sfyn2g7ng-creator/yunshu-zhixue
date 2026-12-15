export type QuestionStatus = 'draft' | 'pending' | 'approved' | 'online' | 'offline'

export interface AdminQuestion {
  id: string
  course_id: string
  course_name: string | null
  direction_id: string | null
  direction_name: string | null
  stage_id: string | null
  stage_name: string | null
  type: string
  stem: string
  options: string[] | null
  answer: number | number[] | string | null
  explanation: string | null
  difficulty: string
  score_points: string[] | null
  status: string
  created_by: string | null
  updated_by: string | null
  reviewed_by: string | null
  reviewed_at: string | null
  reject_reason: string | null
  created_at: string | null
  updated_at: string | null
}

export interface AdminInterviewQuestion {
  id: string
  direction_id: string
  direction_name: string | null
  position: string
  difficulty: string
  round: string
  question_text: string
  reference_answer: string
  follow_up_hint: string | null
  status: string
  created_by: string | null
  updated_by: string | null
  reviewed_by: string | null
  reviewed_at: string | null
  reject_reason: string | null
  created_at: string | null
  updated_at: string | null
}

export interface QuestionQueryParams {
  keyword?: string
  type?: string
  status?: string
  course_id?: string
  page?: number
  page_size?: number
}

export interface InterviewQuestionQueryParams {
  keyword?: string
  status?: string
  direction_id?: string
  difficulty?: string
  page?: number
  page_size?: number
}

export interface ParsedQuestion {
  type: 'single' | 'multiple' | 'judgment' | 'short'
  stem: string
  options: string[]
  answer: number | number[] | string
  explanation: string | null
  difficulty: 'basic' | 'advanced'
  score_points: string[]
  warnings: string[]
}

export interface QuestionPayload {
  course_id: string
  type: string
  stem: string
  options: string[] | null
  answer: number | number[] | string
  explanation: string | null
  difficulty: string
  score_points: string[] | null
  updated_at?: string
}

export interface InterviewQuestionPayload {
  direction_id: string
  position: string
  difficulty: string
  round: string
  question_text: string
  reference_answer: string
  follow_up_hint: string | null
  updated_at?: string
}

export interface ReviewPayload {
  decision: 'approve' | 'reject'
  reason?: string
}

export interface StatusResult {
  status: string
}

export interface QuestionBankOptions {
  directions: Array<{ id: string; name: string; status: string }>
  courses: Array<{
    id: string
    name: string
    direction_id: string
    direction_name: string
    stage_id: string
    stage_name: string
    status: string
  }>
}
