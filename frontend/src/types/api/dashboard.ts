export interface DashboardSummary {
  students: {
    total_registered: number
    active_students: number
    cancelled_students: number
    new_students: number
  }
  activity: {
    dau: number
    wau: number
  }
  learning: {
    completed_courses: number
    stage_completion_rate: number
    direction_completion_rate: number
    directions: Array<{ id: string; name: string; completion_rate: number }>
  }
  practice: {
    practice_count: number
    exam_count: number
    exam_avg_score: number | null
    exam_pass_rate: number
    wrong_total: number
  }
  interview: {
    interview_count: number
    avg_total_score: number | null
    avg_basic_score: number | null
    avg_project_score: number | null
    avg_expression_score: number | null
    report_download_count: number
  }
  course_views: Array<{
    id: string
    name: string
    direction_name: string
    stage_name: string
    viewer_count: number
    completed_count: number
  }>
  meta: {
    date_from: string
    date_to: string
    direction_id: string | null
    stage_id: string | null
    self_reported: boolean
  }
}

export interface DashboardQueryParams {
  date_from?: string
  date_to?: string
  direction_id?: string
  stage_id?: string
}

export type DashboardTrendMetric = 'active_users' | 'practice_count' | 'interview_count'

export interface DashboardTrend {
  metric: string
  points: Array<{ date: string; value: number }>
}