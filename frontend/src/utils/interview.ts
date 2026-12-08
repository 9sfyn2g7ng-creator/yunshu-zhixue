import type {
  FollowUpStatus,
  InterviewDifficulty,
  InterviewStatus,
} from '@/types/api/interview'

export const INTERVIEW_DIFFICULTY_LABELS: Record<InterviewDifficulty, string> = {
  basic: '基础',
  advanced: '进阶',
}

export const INTERVIEW_STATUS_LABELS: Record<InterviewStatus, string> = {
  in_progress: '进行中',
  generating: '报告生成中',
  completed: '已完成',
  failed: '生成失败',
  expired: '已过期',
}

export const FOLLOW_UP_STATUS_LABELS: Record<FollowUpStatus, string> = {
  pending: '追问生成中',
  none: '无追问',
  ready: '待答追问',
  answered: '追问已答',
}

export function difficultyLabel(value: string | null): string {
  if (!value) return '—'
  return INTERVIEW_DIFFICULTY_LABELS[value as InterviewDifficulty] ?? value
}

export function interviewStatusLabel(value: string): string {
  return INTERVIEW_STATUS_LABELS[value as InterviewStatus] ?? value
}

export function statusTagType(
  status: InterviewStatus,
): 'success' | 'warning' | 'danger' | 'info' {
  if (status === 'completed') return 'success'
  if (status === 'in_progress' || status === 'generating') return 'warning'
  if (status === 'failed') return 'danger'
  return 'info'
}

export function formatScore(value: number | null | undefined): string {
  if (value === null || value === undefined) {
    return '—'
  }
  return Number(value).toFixed(1).replace(/\.0$/, '')
}