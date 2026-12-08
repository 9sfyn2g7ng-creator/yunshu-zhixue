import { http } from './client'
import type { ApiEnvelope } from '@/types/api/common'
import type { FileAsset } from '@/types/api/auth'

export type UploadCategory = 'avatar' | 'question_image' | 'course_cover' | 'import_file'

export async function uploadFile(category: UploadCategory, file: File): Promise<FileAsset> {
  const form = new FormData()
  form.append('category', category)
  form.append('file', file)
  const response = await http.post<ApiEnvelope<FileAsset>>('/files', form)
  return response.data.data
}