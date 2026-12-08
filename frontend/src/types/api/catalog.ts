import type { StudentHomeCourse } from './home'

export interface StudentDirectionSummary {
  id: string
  name: string
  description: string | null
  stage_count: number
  course_count: number
  completed_courses: number
  progress_pct: number
}

export interface StudentStageDetail {
  id: string
  name: string
  description: string | null
  course_count: number
  required_course_count: number
  completed_required: number
  progress_pct: number
  courses: StudentHomeCourse[]
}

export interface StudentDirectionDetail {
  direction: {
    id: string
    name: string
    description: string | null
    stage_count: number
    course_count: number
    completed_courses: number
    progress_pct: number
  }
  stages: StudentStageDetail[]
}