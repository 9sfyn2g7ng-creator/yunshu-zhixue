import { getPage, post } from './client'
import type {
  OperationLog,
  OperationLogDeleteResult,
  OperationLogQueryParams,
  OperationLogRestoreResult,
} from '@/types/api/admin'

export function fetchOperationLogs(params: OperationLogQueryParams) {
  return getPage<OperationLog>('/admin/operation-logs', { params })
}

export function deleteOperationLogs(ids: string[]) {
  return post<OperationLogDeleteResult>('/admin/operation-logs/batch-delete', { ids })
}

export function restoreOperationLogs(ids: string[]) {
  return post<OperationLogRestoreResult>('/admin/operation-logs/batch-restore', { ids })
}