import { get } from './client'
import type { FileAsset } from '@/types/api/auth'
import type {
  DashboardQueryParams,
  DashboardSummary,
  DashboardTrend,
  DashboardTrendMetric,
} from '@/types/api/dashboard'

export function fetchDashboardSummary(params: DashboardQueryParams) {
  return get<DashboardSummary>('/admin/dashboard/summary', { params })
}

export function fetchDashboardTrend(params: DashboardQueryParams, metric: DashboardTrendMetric) {
  return get<DashboardTrend>('/admin/dashboard/trends', { params: { ...params, metric, granularity: 'day' } })
}

export function exportDashboard(params: DashboardQueryParams) {
  return get<FileAsset>('/admin/dashboard/export', { params: { ...params, format: 'csv' } })
}