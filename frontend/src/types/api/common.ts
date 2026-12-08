export type Scope = 'student' | 'admin'

export interface ApiEnvelope<T> {
  data: T
  meta: Record<string, unknown>
  request_id: string
}

export interface ApiErrorDetail {
  field?: string
  message: string
}

export interface ApiErrorBody {
  error: {
    code: string
    message: string
    details?: ApiErrorDetail[]
  }
  request_id?: string
}

export interface PageMeta {
  page: number
  page_size: number
  total: number
}

export class ApiError extends Error {
  readonly code: string
  readonly status?: number
  readonly details: ApiErrorDetail[]
  readonly requestId?: string

  constructor(message: string, code: string, status?: number, details: ApiErrorDetail[] = [], requestId?: string) {
    super(message)
    this.name = 'ApiError'
    this.code = code
    this.status = status
    this.details = details
    this.requestId = requestId
  }
}

export function isApiError(value: unknown): value is ApiError {
  return value instanceof ApiError
}

export function describeApiError(value: unknown): string {
  if (isApiError(value)) {
    const requestPart = value.requestId ? ` · ${value.requestId}` : ''
    return `${value.message}（${value.code}${requestPart}）`
  }
  if (value instanceof Error) {
    return value.message
  }
  return '请求失败，请稍后重试'
}