import axios, {
  type AxiosError,
  type AxiosRequestConfig,
  type InternalAxiosRequestConfig,
} from 'axios'
import {
  ApiError,
  type ApiEnvelope,
  type ApiErrorBody,
  type PageMeta,
  type Scope,
} from '@/types/api/common'
import { getAccessToken, setAccessToken } from './session'
import { APP_SCOPE } from '@/config/app'

export const API_BASE = '/api/v1'

/** 用于 refresh 等不能被 401 拦截器递归处理的请求。 */
export const rawHttp = axios.create({
  baseURL: API_BASE,
  withCredentials: true,
  timeout: 15000,
})

export const http = axios.create({
  baseURL: API_BASE,
  withCredentials: true,
  timeout: 15000,
})

function scopeOf(url?: string): Scope {
  if (url?.startsWith('/admin')) {
    return 'admin'
  }
  // /files 是学员端与后台共用的上传入口，按当前构建入口选择会话域。
  if (url?.startsWith('/files') && APP_SCOPE === 'admin') {
    return 'admin'
  }
  return 'student'
}

http.interceptors.request.use((config) => {
  // 登录 / 注册 / 刷新 / 退出不携带旧 token，避免过期凭证干扰公开接口。
  if (!isAuthEndpoint(config.url ?? '')) {
    const scope = scopeOf(config.url)
    const token = getAccessToken(scope)
    if (token) {
      config.headers.set('Authorization', `Bearer ${token}`)
    }
  }
  return config
})

const refreshing: Partial<Record<Scope, Promise<string>>> = {}

export async function refreshAccessToken(scope: Scope): Promise<string> {
  const existing = refreshing[scope]
  if (existing) {
    return existing
  }
  const path = scope === 'admin' ? '/admin/auth/refresh' : '/auth/refresh'
  const promise = rawHttp
    .post<ApiEnvelope<{ access_token: string }>>(path)
    .then((response) => {
      const token = response.data.data.access_token
      setAccessToken(scope, token)
      return token
    })
    .finally(() => {
      delete refreshing[scope]
    })
  refreshing[scope] = promise
  return promise
}

function isAuthEndpoint(url: string): boolean {
  return (
    url.includes('/auth/login') ||
    url.includes('/auth/register') ||
    url.includes('/auth/refresh') ||
    url.includes('/auth/logout') ||
    url.includes('/auth/verification-codes') ||
    url.includes('/auth/password-reset')
  )
}

function toApiError(error: AxiosError<ApiErrorBody>): ApiError {
  const status = error.response?.status
  const body = error.response?.data
  const code = body?.error?.code ?? (status ? `HTTP_${status}` : 'NETWORK_ERROR')
  const message =
    body?.error?.message ??
    (status ? '请求失败，请稍后重试' : '无法连接服务器，请确认后端已启动')
  return new ApiError(message, code, status, body?.error?.details ?? [], body?.request_id)
}

http.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ApiErrorBody>) => {
    const config = error.config as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined
    const url = config?.url ?? ''
    const scope = scopeOf(url)

    if (error.response?.status === 401 && config && !config._retry && !isAuthEndpoint(url)) {
      config._retry = true
      try {
        const token = await refreshAccessToken(scope)
        config.headers.set('Authorization', `Bearer ${token}`)
        return http.request(config)
      } catch {
        window.dispatchEvent(new CustomEvent('auth:expired', { detail: { scope } }))
      }
    }

    return Promise.reject(toApiError(error))
  },
)

export async function get<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
  const response = await http.get<ApiEnvelope<T>>(url, config)
  return response.data.data
}

export async function getPage<T>(
  url: string,
  config?: AxiosRequestConfig,
): Promise<{ items: T[]; meta: PageMeta }> {
  const response = await http.get<ApiEnvelope<T[]>>(url, config)
  return {
    items: response.data.data,
    meta: response.data.meta as unknown as PageMeta,
  }
}

export async function post<T>(
  url: string,
  data?: unknown,
  config?: AxiosRequestConfig,
): Promise<T> {
  const response = await http.post<ApiEnvelope<T>>(url, data, config)
  return response.data.data
}

export async function patch<T>(
  url: string,
  data?: unknown,
  config?: AxiosRequestConfig,
): Promise<T> {
  const response = await http.patch<ApiEnvelope<T>>(url, data, config)
  return response.data.data
}

export async function put<T>(
  url: string,
  data?: unknown,
  config?: AxiosRequestConfig,
): Promise<T> {
  const response = await http.put<ApiEnvelope<T>>(url, data, config)
  return response.data.data
}

/** 用于 204 No Content 接口，例如 logout。 */
export async function postNoContent(
  url: string,
  data?: unknown,
  config?: AxiosRequestConfig,
): Promise<void> {
  await http.post(url, data, config)
}

/** 用于 204 No Content 的 DELETE 接口。 */
export async function deleteNoContent(
  url: string,
  config?: AxiosRequestConfig,
): Promise<void> {
  await http.delete(url, config)
}