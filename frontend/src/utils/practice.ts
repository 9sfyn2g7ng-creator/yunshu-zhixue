import type {
  PracticeComposition,
  PracticeGradingStatus,
  PracticeMode,
  PracticeStatus,
} from '@/types/api/practice'

export const PRACTICE_MODE_LABELS: Record<PracticeMode, string> = {
  stage: '阶段自由练习',
  course: '课程专项练习',
  wrong: '错题重练',
  exam: '模拟考试',
}

export const PRACTICE_STATUS_LABELS: Record<PracticeStatus, string> = {
  in_progress: '进行中',
  submitted: '已提交',
  expired: '已过期',
}

export const GRADING_STATUS_LABELS: Record<PracticeGradingStatus, string> = {
  none: '无需判分',
  pending: '判分中',
  completed: '判分完成',
  failed: '判分失败',
}

const QUESTION_TYPE_LABELS: Record<string, string> = {
  judgment: '判断题',
  single: '单选题',
  multiple: '多选题',
  short: '简答题',
}

const DIFFICULTY_LABELS: Record<string, string> = {
  basic: '基础',
  advanced: '进阶',
}

export function questionTypeLabel(type: string): string {
  return QUESTION_TYPE_LABELS[type] ?? type
}

export function difficultyLabel(difficulty: string): string {
  return DIFFICULTY_LABELS[difficulty] ?? difficulty
}

export function statusLabel(status: PracticeStatus): string {
  return PRACTICE_STATUS_LABELS[status] ?? status
}

export function gradingStatusLabel(status: PracticeGradingStatus): string {
  return GRADING_STATUS_LABELS[status] ?? status
}

export function formatClock(ms: number): string {
  const total = Math.max(0, Math.floor(ms / 1000))
  const hours = Math.floor(total / 3600)
  const minutes = Math.floor((total % 3600) / 60)
  const seconds = total % 60
  const two = (value: number) => String(value).padStart(2, '0')
  return hours > 0 ? `${hours}:${two(minutes)}:${two(seconds)}` : `${two(minutes)}:${two(seconds)}`
}

export function formatDurationText(ms: number): string {
  const total = Math.max(0, Math.round(ms / 1000))
  if (total < 60) {
    return `${total} 秒`
  }
  const minutes = Math.floor(total / 60)
  const seconds = total % 60
  return seconds > 0 ? `${minutes} 分 ${seconds} 秒` : `${minutes} 分钟`
}

export function formatDateTime(value: string | null | undefined): string {
  if (!value) {
    return '—'
  }
  return new Date(value).toLocaleString('zh-CN', { hour12: false })
}

export function optionLetter(index: number): string {
  return index >= 0 && index < 26 ? String.fromCharCode(65 + index) : String(index)
}

export function compositionSummary(composition: PracticeComposition | null | undefined): string {
  if (!composition) {
    return ''
  }
  const parts = [
    ['判断', composition.judgment],
    ['单选', composition.single],
    ['多选', composition.multiple],
    ['简答', composition.short],
  ]
    .filter(([, value]) => Number(value) > 0)
    .map(([label, value]) => `${label} ${value}`)
  return parts.join(' · ')
}

export function isAnsweredValue(type: string, value: unknown): boolean {
  if (value === null || value === undefined) {
    return false
  }
  if (type === 'short') {
    return typeof value === 'string' && value.trim().length > 0
  }
  if (type === 'multiple') {
    return Array.isArray(value) && value.length > 0
  }
  return typeof value === 'number'
}

export function formatAnswerValue(
  type: string,
  value: unknown,
  options: string[] | null | undefined,
): string {
  if (value === null || value === undefined) {
    return '未作答'
  }
  if (type === 'judgment' || type === 'single') {
    const index = Number(value)
    const text = options?.[index]
    return text ? `${optionLetter(index)}. ${text}` : `选项 ${index + 1}`
  }
  if (type === 'multiple') {
    if (!Array.isArray(value) || value.length === 0) {
      return '未作答'
    }
    return [...value]
      .map(Number)
      .sort((a, b) => a - b)
      .map((index) => {
        const text = options?.[index]
        return text ? `${optionLetter(index)}. ${text}` : optionLetter(index)
      })
      .join('；')
  }
  return String(value)
}