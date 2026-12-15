import { get, getPage, http, patch, post, put } from './client'
import type { ImportResult } from '@/types/api/import'
import type {
  AdminCourse,
  AdminDirection,
  AdminStage,
  BilibiliPreview,
  ContentOptions,
  ContentOrderPayload,
  ContentReviewPayload,
  ContentStatusResult,
  CoursePayload,
  CourseQueryParams,
  DirectionPayload,
  DirectionQueryParams,
  RecommendedCourses,
  StagePayload,
  StageQueryParams,
} from '@/types/api/content'

export function fetchContentOptions() {
  return get<ContentOptions>('/admin/content/options')
}

export function fetchDirections(params: DirectionQueryParams) {
  return getPage<AdminDirection>('/admin/learning-directions', { params })
}

export function fetchDirectionDetail(id: string) {
  return get<AdminDirection>(`/admin/learning-directions/${id}`)
}

export function createDirection(payload: DirectionPayload) {
  return post<AdminDirection>('/admin/learning-directions', payload)
}

export function updateDirection(id: string, payload: DirectionPayload) {
  return patch<AdminDirection>(`/admin/learning-directions/${id}`, payload)
}

export function submitDirectionReview(id: string) {
  return post<ContentStatusResult>(`/admin/learning-directions/${id}/submit-review`)
}

export function publishDirection(id: string) {
  return post<ContentStatusResult>(`/admin/learning-directions/${id}/publish`)
}

export function reviewDirection(id: string, payload: ContentReviewPayload) {
  return post<ContentStatusResult>(`/admin/learning-directions/${id}/review`, payload)
}

export function offlineDirection(id: string) {
  return post<ContentStatusResult>(`/admin/learning-directions/${id}/offline`)
}

export function orderDirections(payload: ContentOrderPayload) {
  return patch<void>('/admin/learning-directions/order', payload)
}

export function fetchStages(params: StageQueryParams) {
  return getPage<AdminStage>('/admin/learning-stages', { params })
}

export function fetchStageDetail(id: string) {
  return get<AdminStage>(`/admin/learning-stages/${id}`)
}

export function createStage(payload: StagePayload) {
  return post<AdminStage>('/admin/learning-stages', payload)
}

export function updateStage(id: string, payload: StagePayload) {
  return patch<AdminStage>(`/admin/learning-stages/${id}`, payload)
}

export function submitStageReview(id: string) {
  return post<ContentStatusResult>(`/admin/learning-stages/${id}/submit-review`)
}

export function publishStage(id: string) {
  return post<ContentStatusResult>(`/admin/learning-stages/${id}/publish`)
}

export function reviewStage(id: string, payload: ContentReviewPayload) {
  return post<ContentStatusResult>(`/admin/learning-stages/${id}/review`, payload)
}

export function offlineStage(id: string) {
  return post<ContentStatusResult>(`/admin/learning-stages/${id}/offline`)
}

export function orderStages(payload: ContentOrderPayload) {
  return patch<void>('/admin/learning-stages/order', payload)
}

export function fetchCourses(params: CourseQueryParams) {
  return getPage<AdminCourse>('/admin/courses', { params })
}

export function fetchCourseDetail(id: string) {
  return get<AdminCourse>(`/admin/courses/${id}`)
}

export function createCourse(payload: CoursePayload) {
  return post<AdminCourse>('/admin/courses', payload)
}

export function previewBilibiliCourse(url: string) {
  return post<BilibiliPreview>('/admin/courses/bilibili/preview', { url })
}

export function updateCourse(id: string, payload: CoursePayload) {
  return patch<AdminCourse>(`/admin/courses/${id}`, payload)
}

export function submitCourseReview(id: string) {
  return post<ContentStatusResult>(`/admin/courses/${id}/submit-review`)
}

export function publishCourse(id: string) {
  return post<ContentStatusResult>(`/admin/courses/${id}/publish`)
}

export function reviewCourse(id: string, payload: ContentReviewPayload) {
  return post<ContentStatusResult>(`/admin/courses/${id}/review`, payload)
}

export function offlineCourse(id: string) {
  return post<ContentStatusResult>(`/admin/courses/${id}/offline`)
}

export function orderCourses(payload: ContentOrderPayload) {
  return patch<void>('/admin/courses/order', payload)
}

export function fetchRecommendedCourses() {
  return get<RecommendedCourses>('/admin/recommended-courses')
}

export function updateRecommendedCourses(courseIds: string[]) {
  return put<RecommendedCourses>('/admin/recommended-courses', { course_ids: courseIds })
}

export async function downloadCourseTemplate(): Promise<Blob> {
  const response = await http.get('/admin/imports/courses/template', { responseType: 'blob' })
  return response.data as Blob
}

export function importCourses(fileId: string) {
  return post<ImportResult>('/admin/imports/courses', { file_id: fileId }, { timeout: 60000 })
}