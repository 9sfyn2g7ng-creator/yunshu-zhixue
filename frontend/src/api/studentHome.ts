import { get, postNoContent, put } from './client'
import type { LearningRecordUpdateResult, StudentHome } from '@/types/api/home'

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