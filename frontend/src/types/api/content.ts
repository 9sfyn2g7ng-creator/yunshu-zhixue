export type ContentStatus = 'draft' | 'pending' | 'approved' | 'online' | 'offline'

export interface AdminDirection {
  id: string
  name: string
  description: string | null
  status: string
  sort_order: number
  stage_count: number
  course_count: number
  created_by: string | null
  updated_by: string | null
  reviewed_by: string | null
  reviewed_at: string | null
  reject_reason: string | null
  created_at: string | null
  updated_at: string | null
}

export interface AdminStage {
  id: string
  direction_id: string
  direction_name: string
  name: string
  description: string | null
  status: string
  sort_order: number
  course_count: number
  created_by: string | null
  updated_by: string | null
  reviewed_by: string | null
  reviewed_at: string | null
  reject_reason: string | null
  created_at: string | null
  updated_at: string | null
}

export interface AdminCourse {
  id: string
  stage_id: string
  stage_name: string
  direction_id: string
  direction_name: string
  name: string
  description: string | null
  cover_url: string | null
  cover_file_id: string | null
  cover_image_url: string | null
  bilibili_url: string
  bvid: string | null
  duration_seconds: number | null
  video_count: number
  up_name: string | null
  difficulty: string
  tags: string[] | null
  is_required: boolean
  is_recommended: boolean
  sort_order: number
  status: string
  created_by: string | null
  updated_by: string | null
  reviewed_by: string | null
  reviewed_at: string | null
  reject_reason: string | null
  created_at: string | null
  updated_at: string | null
}

export interface DirectionQueryParams {
  keyword?: string
  status?: string
  page?: number
  page_size?: number
}

export interface StageQueryParams {
  keyword?: string
  status?: string
  direction_id?: string
  page?: number
  page_size?: number
}

export interface CourseQueryParams {
  keyword?: string
  status?: string
  direction_id?: string
  stage_id?: string
  difficulty?: string
  page?: number
  page_size?: number
}

export interface DirectionPayload {
  name: string
  description: string | null
  sort_order: number
  updated_at?: string
}

export interface StagePayload {
  direction_id: string
  name: string
  description: string | null
  sort_order: number
  updated_at?: string
}

export interface BilibiliPreview {
  bilibili_url: string
  bvid: string | null
  name: string | null
  description: string | null
  up_name: string | null
  cover_url: string | null
  cover_file_id: string | null
  cover_image_url: string | null
  duration_seconds: number | null
  video_count: number
  category: string | null
  warnings: string[]
}

export interface CoursePayload {
  stage_id: string
  name: string
  description: string | null
  cover_url: string | null
  cover_file_id: string | null
  bilibili_url: string
  bvid: string | null
  duration_seconds: number | null
  video_count: number
  up_name: string | null
  difficulty: string
  tags: string[] | null
  is_required: boolean
  sort_order: number
  updated_at?: string
}

export interface ContentOptions {
  directions: Array<{ id: string; name: string; status: string; sort_order: number }>
  stages: Array<{
    id: string
    name: string
    direction_id: string
    direction_name: string
    status: string
    sort_order: number
  }>
  courses: Array<{
    id: string
    name: string
    stage_id: string
    stage_name: string
    direction_id: string
    direction_name: string
    cover_image_url: string | null
    status: string
    sort_order: number
  }>
}

export interface ContentOrderPayload {
  items: Array<{ id: string; sort_order: number }>
}

export interface ContentReviewPayload {
  decision: 'approve' | 'reject'
  reason?: string
}

export interface ContentStatusResult {
  status: string
}

export interface RecommendedCourses {
  course_ids: string[]
}