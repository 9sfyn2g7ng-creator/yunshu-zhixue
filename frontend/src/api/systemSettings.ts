import axios from 'axios'
import { get, patch } from './client'
import type { ApiEnvelope } from '@/types/api/common'
import type {
  PublicSystemSettings,
  SystemSettings,
  SystemSettingsUpdatePayload,
} from '@/types/api/system'

export function fetchSystemSettings() {
  return get<SystemSettings>('/admin/system-settings')
}

export function updateSystemSettings(payload: SystemSettingsUpdatePayload) {
  return patch<SystemSettings>('/admin/system-settings', payload)
}

export async function fetchPublicSystemSettings(): Promise<PublicSystemSettings> {
  const response = await axios.get<ApiEnvelope<PublicSystemSettings>>(
    '/api/v1/system-settings/public',
    { timeout: 5000 },
  )
  return response.data.data
}