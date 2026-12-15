import { deleteNoContent, get, getPage, postNoContent, put } from './client'
import type {
  CourseNote,
  CourseNoteDetail,
  LearningRecordUpdateResult,
  StudentHome,
  StudentHomeCourse,
  StudyPlan,
} from '@/types/api/home'

export function fetchStudentHome() {
  return get<StudentHome>('/home')
}

export function markCourseCompleted(courseId: string, completed: boolean) {
  return put<LearningRecordUpdateResult>(`/me/learning-records/${courseId}`, { completed })
}

export function recordCourseView(courseId: string, page?: number) {
  return postNoContent('/me/course-views', {
    course_id: courseId,
    ...(page ? { page } : {}),
  })
}

export function fetchLearningHistory(params: {
  direction_id?: string
  stage_id?: string
  status?: 'completed' | 'learning'
  keyword?: string
  page?: number
  page_size?: number
}) {
  return getPage<StudentHomeCourse>('/me/learning-records', { params })
}

export function fetchCourseFavorites(params: {
  direction_id?: string
  stage_id?: string
  keyword?: string
  page?: number
  page_size?: number
}) {
  return getPage<StudentHomeCourse>('/me/course-favorites', { params })
}

export function addCourseFavorite(courseId: string) {
  return postNoContent(`/me/course-favorites/${courseId}`)
}

export function removeCourseFavorite(courseId: string) {
  return deleteNoContent(`/me/course-favorites/${courseId}`)
}

export function fetchStudyPlan() {
  return get<StudyPlan>('/me/study-plan')
}

export function updateStudyPlan(payload: { weekly_days: number; weekly_courses: number }) {
  return put<StudyPlan>('/me/study-plan', payload)
}

export function fetchCourseNotes(params: {
  direction_id?: string
  stage_id?: string
  keyword?: string
  page?: number
  page_size?: number
}) {
  return getPage<CourseNote>('/me/course-notes', { params })
}

export function fetchCourseNote(courseId: string) {
  return get<CourseNoteDetail | null>(`/me/course-notes/${courseId}`)
}

export function saveCourseNote(
  courseId: string,
  payload: { content: string; page?: number },
) {
  return put<CourseNoteDetail>(`/me/course-notes/${courseId}`, payload)
}

export function deleteCourseNote(courseId: string) {
  return deleteNoContent(`/me/course-notes/${courseId}`)
}