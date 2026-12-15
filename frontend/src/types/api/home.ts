export interface StudentHomeCourse {
  id: string
  name: string
  description: string | null
  cover_url: string | null
  bilibili_url: string
  bvid: string | null
  duration_seconds: number | null
  video_count: number
  last_page: number | null
  up_name: string | null
  difficulty: string
  tags: string[] | null
  is_required: boolean
  is_completed: boolean
  stage_id: string
  stage_name: string
  direction_id: string
  direction_name: string
  is_favorited: boolean
  favorited_at: string | null
  last_viewed_at: string | null
  completed_at: string | null
}

export interface StudentHomeDirection {
  id: string
  name: string
  description: string | null
  stage_count: number
  course_count: number
  completed_courses: number
  progress_pct: number
}

export interface ContinueLearning {
  course: StudentHomeCourse
  stage: { id: string; name: string }
  direction: { id: string; name: string }
  reason: string
  stage_completed: number
  stage_total: number
  stage_progress_pct: number
}

export interface StudentHomeSummary {
  completed_courses: number
  practice_count: number
  wrong_count: number
  interview_count: number
}

export interface StudentHome {
  continue_learning: ContinueLearning | null
  directions: StudentHomeDirection[]
  recommended_courses: StudentHomeCourse[]
  summary: StudentHomeSummary
}

export interface LearningProgress {
  stage_id: string
  stage_name: string
  direction_id: string
  direction_name: string
  total_required: number
  completed_required: number
  progress_pct: number
}

export interface LearningRecordUpdateResult {
  course_id: string
  completed_at: string | null
  last_viewed_at: string | null
  progress: LearningProgress | null
}

export interface StudyPlanWeek {
  start_date: string
  end_date: string
  study_days: number
  completed_courses: number
  days_percent: number
  courses_percent: number
}

export interface StudyPlan {
  weekly_days: number
  weekly_courses: number
  week: StudyPlanWeek
  streak: {
    current_days: number
    longest_days: number
  }
}

export interface CourseNote {
  course: StudentHomeCourse
  content: string
  page: number | null
  updated_at: string | null
}

export interface CourseNoteDetail {
  content: string
  page: number | null
  updated_at: string | null
}