export interface AdminStudentStats {
  total: number
  active: number
  disabled: number
  cancelled: number
}

export interface AdminStudentSummary {
  id: string
  nickname: string
  account_masked: string
  status: string
  created_at: string | null
  last_login_at: string | null
  completed_courses: number
  practice_count: number
  interview_count: number
  direction_id: string | null
  direction_name: string | null
  direction_progress_pct: number | null
}

export interface AdminStudentQueryParams {
  keyword?: string
  status?: string
  page?: number
  page_size?: number
}

export interface AdminStudentProfile {
  id: string
  nickname: string
  avatar_url: string | null
  account_masked: string
  status: string
  created_at: string | null
  last_login_at: string | null
}

export interface StageProgress {
  direction_id: string
  direction_name: string
  stage_id: string
  stage_name: string
  total_required_courses: number
  completed_required_courses: number
  progress_pct: number
}

export interface LearningSummary {
  completed_courses: number
  stages: StageProgress[]
}

export interface PracticeSummary {
  practice_count: number
  exam_count: number
  exam_avg_score: number | null
  wrong_count: number
}

export interface InterviewSummary {
  interview_count: number
  avg_total_score: number | null
  latest_report_id: string | null
}

export interface AdminStudentDetail {
  student: AdminStudentProfile
  learning_summary: LearningSummary
  practice_summary: PracticeSummary
  interview_summary: InterviewSummary
}

export interface AdminLearningRecord {
  course_id: string
  course_name: string
  direction_id: string
  direction_name: string
  stage_id: string
  stage_name: string
  last_viewed_at: string | null
  completed_at: string | null
}

export interface AdminPracticeResultSummary {
  correct_count: number
  accuracy: number | null
  score: number | null
  total: number
}

export interface AdminPracticeSession {
  id: string
  mode: string
  title: string
  question_count: number
  status: string
  grading_status: string
  elapsed_ms: number
  submitted_at: string | null
  created_at: string | null
  last_activity_at: string | null
  result_summary: AdminPracticeResultSummary | null
}

export interface AdminInterviewSession {
  id: string
  direction_id: string
  direction_name: string
  difficulty: string
  position: string
  round: string
  status: string
  total_score: number | null
  started_at: string | null
  submitted_at: string | null
  created_at: string | null
}

export interface AdminLearningRecordQueryParams {
  status?: string
  page?: number
  page_size?: number
}