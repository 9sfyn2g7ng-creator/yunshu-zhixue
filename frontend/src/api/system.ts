import axios from 'axios'

export interface HealthResponse {
  status: string
  service?: string
  time?: string
}

export interface ReadyResponse {
  status: string
  checks?: Record<string, string>
}

export async function checkHealth(): Promise<HealthResponse> {
  const response = await axios.get<HealthResponse>('/healthz', { timeout: 3000 })
  return response.data
}

export async function checkReady(): Promise<ReadyResponse> {
  const response = await axios.get<ReadyResponse>('/readyz', {
    timeout: 3000,
    validateStatus: (status) => status === 200 || status === 503,
  })
  return response.data
}