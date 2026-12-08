import { get } from './client'
import type { StudentDirectionDetail, StudentDirectionSummary } from '@/types/api/catalog'

export function fetchStudentDirections() {
  return get<StudentDirectionSummary[]>('/learning-directions')
}

export function fetchStudentDirectionDetail(id: string) {
  return get<StudentDirectionDetail>(`/learning-directions/${id}`, {
    params: { include_progress: true },
  })
}