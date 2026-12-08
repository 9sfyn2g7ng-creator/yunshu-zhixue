<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { Download, InfoFilled, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import AdminStatCard from '@/components/admin/AdminStatCard.vue'
import AdminToolbar from '@/components/admin/AdminToolbar.vue'
import {
  disableStudent,
  enableStudent,
  exportAdminStudents,
  fetchAdminStudentDetail,
  fetchAdminStudentInterviewSessions,
  fetchAdminStudentLearningRecords,
  fetchAdminStudentPracticeSessions,
  fetchAdminStudents,
  fetchAdminStudentStats,
  resetStudentPassword,
} from '@/api/adminStudents'
import { useAuthStore } from '@/stores/auth'
import { describeApiError } from '@/types/api/common'
import type {
  AdminInterviewSession,
  AdminLearningRecord,
  AdminPracticeSession,
  AdminStudentDetail,
  AdminStudentStats,
  AdminStudentSummary,
} from '@/types/api/student'

type TagType = 'success' | 'info' | 'warning' | 'danger' | 'primary'
type DetailTab = 'learning' | 'practice' | 'interview'

const auth = useAuthStore()
const isSuperAdmin = computed(() => auth.admin?.role === 'super_admin')
const footerPermissionText = computed(() =>
  isSuperAdmin.value
    ? '超管可禁用 / 启用、重置密码；客服仅可查看与重置密码'
    : '客服可查看学员与重置密码；禁用 / 启用仅超级管理员',
)

const stats = ref<AdminStudentStats>({ total: 0, active: 0, disabled: 0, cancelled: 0 })
const statsLoaded = ref(false)
const statCards = computed(() => [
  {
    label: '学员总数',
    value: statsLoaded.value ? String(stats.value.total) : '—',
    hint: '全部注册学员（含注销）',
    tone: 'brand' as const,
  },
  {
    label: '正常',
    value: statsLoaded.value ? String(stats.value.active) : '—',
    hint: '按账号状态统计',
    tone: 'aqua' as const,
  },
  {
    label: '已禁用',
    value: statsLoaded.value ? String(stats.value.disabled) : '—',
    hint: '禁用后无法登录',
    tone: 'red' as const,
  },
  {
    label: '已注销',
    value: statsLoaded.value ? String(stats.value.cancelled) : '—',
    hint: '匿名化后保留记录',
    tone: 'violet' as const,
  },
])

/* ---------------- 学员列表 ---------------- */

const students = ref<AdminStudentSummary[]>([])
const loading = ref(false)
const total = ref(0)
const page = ref(1)
const pageSize = 20
const filters = reactive({ keyword: '', status: 'all' })

async function loadStats(): Promise<void> {
  try {
    stats.value = await fetchAdminStudentStats()
    statsLoaded.value = true
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

async function loadStudents(target = page.value): Promise<void> {
  loading.value = true
  try {
    const result = await fetchAdminStudents({
      page: target,
      page_size: pageSize,
      keyword: filters.keyword.trim() || undefined,
      status: filters.status === 'all' ? undefined : filters.status,
    })
    students.value = result.items
    total.value = result.meta.total
    page.value = result.meta.page || target
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    loading.value = false
  }
}

function search(): void {
  void loadStudents(1)
}

function handlePageChange(target: number): void {
  void loadStudents(target)
}

const exporting = ref(false)

async function exportStudents(): Promise<void> {
  exporting.value = true
  try {
    const file = await exportAdminStudents({
      keyword: filters.keyword.trim() || undefined,
      status: filters.status === 'all' ? undefined : filters.status,
    })
    const link = document.createElement('a')
    link.href = file.signed_url
    link.target = '_blank'
    link.rel = 'noopener'
    link.click()
    ElMessage.success('导出文件已生成，正在打开下载链接')
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    exporting.value = false
  }
}

/* ---------------- 展示辅助 ---------------- */

function formatTime(value: string | null): string {
  if (!value) return '—'
  return new Date(value).toLocaleString('zh-CN', { hour12: false })
}

function initials(name: string | null): string {
  return (name || '学').trim().slice(0, 1)
}

function statusLabel(status: string): string {
  if (status === 'active') return '正常'
  if (status === 'disabled') return '已禁用'
  if (status === 'cancelled') return '已注销'
  return status || '—'
}

function statusTag(status: string): TagType {
  if (status === 'active') return 'success'
  if (status === 'disabled') return 'danger'
  return 'info'
}

const modeLabels: Record<string, string> = {
  stage: '阶段练习',
  course: '课程专项',
  wrong: '错题重练',
  exam: '模拟考试',
}

function modeLabel(mode: string): string {
  return modeLabels[mode] || mode
}

function practiceStatusLabel(status: string): string {
  if (status === 'in_progress') return '进行中'
  if (status === 'submitted') return '已提交'
  if (status === 'expired') return '已过期'
  return status || '—'
}

function practiceStatusTag(status: string): TagType {
  if (status === 'submitted') return 'success'
  if (status === 'in_progress') return 'warning'
  return 'info'
}

function gradingLabel(status: string): string {
  if (status === 'completed') return '已完成'
  if (status === 'pending') return '判分中'
  if (status === 'failed') return '判分失败'
  return '—'
}

function practiceResult(row: AdminPracticeSession): string {
  const result = row.result_summary
  if (!result) return '—'
  if (row.mode === 'exam') {
    return result.score === null ? '判分中' : `${result.score} 分`
  }
  return result.accuracy === null ? '—' : `${result.correct_count}/${row.question_count} · ${result.accuracy}%`
}

function interviewStatusLabel(status: string): string {
  if (status === 'in_progress') return '进行中'
  if (status === 'generating') return '生成报告中'
  if (status === 'completed') return '已完成'
  if (status === 'failed') return '生成失败'
  if (status === 'expired') return '已过期'
  return status || '—'
}

function interviewStatusTag(status: string): TagType {
  if (status === 'completed') return 'success'
  if (status === 'in_progress' || status === 'generating') return 'warning'
  if (status === 'failed') return 'danger'
  return 'info'
}

function difficultyLabel(difficulty: string): string {
  if (difficulty === 'basic') return '基础'
  if (difficulty === 'advanced') return '进阶'
  return difficulty || '—'
}

/* ---------------- 禁用 / 启用 ---------------- */

async function toggleStatus(row: AdminStudentSummary): Promise<void> {
  const disabling = row.status === 'active'
  try {
    await ElMessageBox.confirm(
      disabling
        ? '禁用后该学员将无法登录，历史学习、刷题与面试记录保留。'
        : '启用后该学员可以重新登录学习。',
      disabling ? '确认禁用该学员？' : '确认启用该学员？',
      {
        confirmButtonText: disabling ? '禁用' : '启用',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
  } catch {
    return
  }
  try {
    if (disabling) {
      await disableStudent(row.id)
      ElMessage.success('学员已禁用')
    } else {
      await enableStudent(row.id)
      ElMessage.success('学员已启用')
    }
    await Promise.all([loadStudents(page.value), loadStats()])
    if (detailVisible.value && selectedStudent.value?.id === row.id) {
      await loadDetail(row.id)
    }
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

/* ---------------- 重置密码 ---------------- */

const resetVisible = ref(false)
const resetTarget = ref<AdminStudentSummary | null>(null)
const resetFormRef = ref<FormInstance>()
const resetSaving = ref(false)
const resetForm = reactive({ password: '', confirm: '' })

const resetRules: FormRules = {
  password: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 64, message: '密码长度必须为 6-64 字符', trigger: 'blur' },
  ],
  confirm: [
    {
      validator: (_rule, value: string, callback) => {
        if (value !== resetForm.password) {
          callback(new Error('两次输入的密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

function openResetPassword(row: AdminStudentSummary): void {
  resetTarget.value = row
  resetForm.password = ''
  resetForm.confirm = ''
  resetVisible.value = true
  nextTick(() => resetFormRef.value?.clearValidate())
}

async function submitResetPassword(): Promise<void> {
  if (!resetTarget.value) return
  const valid = await resetFormRef.value?.validate().catch(() => false)
  if (!valid) return
  resetSaving.value = true
  try {
    await resetStudentPassword(resetTarget.value.id, { new_password: resetForm.password })
    ElMessage.success('密码已重置，该学员的登录状态已失效')
    resetVisible.value = false
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    resetSaving.value = false
  }
}

/* ---------------- 学员详情与记录 ---------------- */

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<AdminStudentDetail | null>(null)
const selectedStudent = ref<AdminStudentSummary | null>(null)
const detailTab = ref<DetailTab>('learning')
const recordPageSize = 10

const detailTitle = computed(() =>
  selectedStudent.value ? `学员详情 · ${selectedStudent.value.nickname || '学员'}` : '学员详情',
)
const recentDirectionText = computed(() => {
  const student = selectedStudent.value
  if (!student?.direction_name) return '暂无学习记录'
  return `${student.direction_name} · ${student.direction_progress_pct ?? 0}%`
})
const detailMetrics = computed(() => {
  const value = detail.value
  if (!value) return []
  return [
    { label: '已学完课程', value: value.learning_summary.completed_courses },
    { label: '练习次数', value: value.practice_summary.practice_count },
    { label: '模考次数', value: value.practice_summary.exam_count },
    { label: '模考平均分', value: value.practice_summary.exam_avg_score ?? '—' },
    { label: '错题数', value: value.practice_summary.wrong_count },
    { label: '面试次数', value: value.interview_summary.interview_count },
    { label: '面试平均分', value: value.interview_summary.avg_total_score ?? '—' },
  ]
})

const learning = reactive({
  items: [] as AdminLearningRecord[],
  total: 0,
  page: 1,
  status: 'all',
  loading: false,
  loaded: false,
})
const practice = reactive({
  items: [] as AdminPracticeSession[],
  total: 0,
  page: 1,
  loading: false,
  loaded: false,
})
const interview = reactive({
  items: [] as AdminInterviewSession[],
  total: 0,
  page: 1,
  loading: false,
  loaded: false,
})

function resetRecordState(): void {
  learning.items = []
  learning.total = 0
  learning.page = 1
  learning.loaded = false
  practice.items = []
  practice.total = 0
  practice.page = 1
  practice.loaded = false
  interview.items = []
  interview.total = 0
  interview.page = 1
  interview.loaded = false
}

async function loadDetail(id: string): Promise<void> {
  detailLoading.value = true
  try {
    detail.value = await fetchAdminStudentDetail(id)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    detailLoading.value = false
  }
}

async function loadLearning(target = 1): Promise<void> {
  if (!selectedStudent.value) return
  learning.loading = true
  try {
    const result = await fetchAdminStudentLearningRecords(selectedStudent.value.id, {
      page: target,
      page_size: recordPageSize,
      status: learning.status === 'all' ? undefined : learning.status,
    })
    learning.items = result.items
    learning.total = result.meta.total
    learning.page = result.meta.page || target
    learning.loaded = true
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    learning.loading = false
  }
}

async function loadPractice(target = 1): Promise<void> {
  if (!selectedStudent.value) return
  practice.loading = true
  try {
    const result = await fetchAdminStudentPracticeSessions(selectedStudent.value.id, {
      page: target,
      page_size: recordPageSize,
    })
    practice.items = result.items
    practice.total = result.meta.total
    practice.page = result.meta.page || target
    practice.loaded = true
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    practice.loading = false
  }
}

async function loadInterview(target = 1): Promise<void> {
  if (!selectedStudent.value) return
  interview.loading = true
  try {
    const result = await fetchAdminStudentInterviewSessions(selectedStudent.value.id, {
      page: target,
      page_size: recordPageSize,
    })
    interview.items = result.items
    interview.total = result.meta.total
    interview.page = result.meta.page || target
    interview.loaded = true
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    interview.loading = false
  }
}

function openDetail(row: AdminStudentSummary): void {
  selectedStudent.value = row
  detail.value = null
  detailTab.value = 'learning'
  learning.status = 'all'
  resetRecordState()
  detailVisible.value = true
  void loadDetail(row.id)
  void loadLearning(1)
}

function handleDetailClosed(): void {
  detail.value = null
  selectedStudent.value = null
  resetRecordState()
}

watch(detailTab, (tab) => {
  if (tab === 'practice' && !practice.loaded) {
    void loadPractice(1)
  } else if (tab === 'interview' && !interview.loaded) {
    void loadInterview(1)
  }
})

onMounted(() => {
  void loadStats()
  void loadStudents(1)
})
</script>

<template>
  <div class="admin-page">
    <AdminPageHeader title="学员管理">
      <template #actions>
        <el-tooltip content="按当前筛选导出全部匹配学员（CSV）" placement="top">
          <el-button :icon="Download" :loading="exporting" @click="exportStudents">导出学员</el-button>
        </el-tooltip>
      </template>
    </AdminPageHeader>

    <section class="admin-kpi-grid">
      <AdminStatCard
        v-for="item in statCards"
        :key="item.label"
        :label="item.label"
        :value="item.value"
        :hint="item.hint"
        :tone="item.tone"
      />
    </section>

    <AdminToolbar>
      <template #left>
        <el-input
          v-model="filters.keyword"
          :prefix-icon="Search"
          placeholder="搜索姓名、账号或方向"
          clearable
          style="width: 280px"
          @keyup.enter="search"
          @clear="search"
        />
      </template>
      <template #right>
        <el-select v-model="filters.status" style="width: 140px" @change="search">
          <el-option label="全部状态" value="all" />
          <el-option label="正常" value="active" />
          <el-option label="已禁用" value="disabled" />
          <el-option label="已注销" value="cancelled" />
        </el-select>
        <el-button :icon="Search" @click="search">搜索</el-button>
      </template>
    </AdminToolbar>

    <section class="surface-card admin-log-card">
      <el-table v-loading="loading" :data="students" class="admin-log-table">
        <el-table-column label="学员" min-width="210">
          <template #default="{ row }">
            <div class="student-cell">
              <el-avatar :size="32" class="student-avatar">{{ initials(row.nickname) }}</el-avatar>
              <div class="student-cell-copy">
                <strong>{{ row.nickname || '—' }}</strong>
                <span class="mono">{{ row.account_masked }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="方向" min-width="150">
          <template #default="{ row }">
            <span :class="{ muted: !row.direction_name }">{{ row.direction_name || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="学习进度" min-width="170">
          <template #default="{ row }">
            <div v-if="row.direction_progress_pct !== null" class="student-progress">
              <div class="student-progress-track">
                <span :style="{ width: `${row.direction_progress_pct}%` }" />
              </div>
              <span class="mono">{{ row.direction_progress_pct }}%</span>
            </div>
            <span v-else class="muted">暂无学习</span>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" min-width="170">
          <template #default="{ row }">{{ formatTime(row.created_at) }}</template>
        </el-table-column>
        <el-table-column label="最近活跃" min-width="170">
          <template #default="{ row }">{{ formatTime(row.last_login_at) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTag(row.status)" effect="light">
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">查看</el-button>
            <el-button
              v-if="isSuperAdmin && row.status !== 'cancelled'"
              link
              :type="row.status === 'active' ? 'danger' : 'success'"
              @click="toggleStatus(row)"
            >
              {{ row.status === 'active' ? '禁用' : '启用' }}
            </el-button>
            <el-button
              v-if="row.status !== 'cancelled'"
              link
              type="primary"
              @click="openResetPassword(row)"
            >
              重置密码
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无学员数据" :image-size="64">
            <p class="student-empty-desc">调整搜索关键词或状态筛选后重试。</p>
          </el-empty>
        </template>
      </el-table>
      <div class="admin-table-foot">
        <span>共 {{ total }} 条 · {{ footerPermissionText }}</span>
        <el-pagination
          small
          layout="prev, pager, next"
          :current-page="page"
          :page-size="pageSize"
          :total="total"
          @current-change="handlePageChange"
        />
      </div>
    </section>

    <div class="admin-footer-note">
      <el-icon><InfoFilled /></el-icon>
      <span>注销学员的身份信息已匿名化；禁用后无法登录，历史学习与答题记录保留。</span>
    </div>

    <el-drawer
      v-model="detailVisible"
      :title="detailTitle"
      size="760px"
      destroy-on-close
      @closed="handleDetailClosed"
    >
      <div v-loading="detailLoading" class="student-detail">
        <template v-if="detail">
          <div class="detail-identity">
            <el-avatar :size="44">{{ initials(detail.student.nickname) }}</el-avatar>
            <div class="detail-identity-copy">
              <strong>{{ detail.student.nickname || '—' }}</strong>
              <span class="mono muted">{{ detail.student.account_masked }}</span>
            </div>
            <el-tag :type="statusTag(detail.student.status)" effect="light">
              {{ statusLabel(detail.student.status) }}
            </el-tag>
          </div>

          <el-descriptions :column="3" border size="small" class="detail-descriptions">
            <el-descriptions-item label="注册时间">
              {{ formatTime(detail.student.created_at) }}
            </el-descriptions-item>
            <el-descriptions-item label="最近登录">
              {{ formatTime(detail.student.last_login_at) }}
            </el-descriptions-item>
            <el-descriptions-item label="最近学习方向">
              {{ recentDirectionText }}
            </el-descriptions-item>
          </el-descriptions>

          <section class="detail-metrics">
            <div v-for="metric in detailMetrics" :key="metric.label" class="detail-metric">
              <span>{{ metric.label }}</span>
              <strong>{{ metric.value }}</strong>
            </div>
          </section>

          <el-tabs v-model="detailTab" class="detail-tabs">
            <el-tab-pane label="学习记录" name="learning">
              <div class="record-toolbar">
                <el-select v-model="learning.status" size="small" style="width: 130px" @change="loadLearning(1)">
                  <el-option label="全部" value="all" />
                  <el-option label="已学完" value="completed" />
                  <el-option label="仅浏览" value="viewed" />
                </el-select>
                <span class="muted">共 {{ learning.total }} 条</span>
              </div>
              <el-table v-loading="learning.loading" :data="learning.items" size="small">
                <el-table-column label="课程" min-width="210">
                  <template #default="{ row }">
                    <div class="record-main">{{ row.course_name }}</div>
                    <div class="record-sub">{{ row.direction_name }} · {{ row.stage_name }}</div>
                  </template>
                </el-table-column>
                <el-table-column label="最近进入" width="150">
                  <template #default="{ row }">{{ formatTime(row.last_viewed_at) }}</template>
                </el-table-column>
                <el-table-column label="学完时间" width="150">
                  <template #default="{ row }">{{ formatTime(row.completed_at) }}</template>
                </el-table-column>
                <el-table-column label="状态" width="90">
                  <template #default="{ row }">
                    <el-tag size="small" :type="row.completed_at ? 'success' : 'info'" effect="light">
                      {{ row.completed_at ? '已学完' : '浏览过' }}
                    </el-tag>
                  </template>
                </el-table-column>
                <template #empty>
                  <el-empty description="暂无学习记录" :image-size="56" />
                </template>
              </el-table>
              <div class="record-pager">
                <el-pagination
                  small
                  layout="prev, pager, next"
                  :current-page="learning.page"
                  :page-size="recordPageSize"
                  :total="learning.total"
                  @current-change="loadLearning"
                />
              </div>
            </el-tab-pane>

            <el-tab-pane label="刷题记录" name="practice">
              <div class="record-toolbar">
                <span class="muted">共 {{ practice.total }} 条 · 不展示答案与解析</span>
              </div>
              <el-table v-loading="practice.loading" :data="practice.items" size="small">
                <el-table-column label="记录" min-width="190">
                  <template #default="{ row }">
                    <div class="record-main">{{ row.title }}</div>
                    <div class="record-sub">{{ modeLabel(row.mode) }}</div>
                  </template>
                </el-table-column>
                <el-table-column label="题量" width="60">
                  <template #default="{ row }">{{ row.question_count }}</template>
                </el-table-column>
                <el-table-column label="结果" width="130">
                  <template #default="{ row }">{{ practiceResult(row) }}</template>
                </el-table-column>
                <el-table-column label="状态" width="90">
                  <template #default="{ row }">
                    <el-tag size="small" :type="practiceStatusTag(row.status)" effect="light">
                      {{ practiceStatusLabel(row.status) }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="判分" width="90">
                  <template #default="{ row }">
                    <span :class="{ muted: row.grading_status === 'none' }">
                      {{ gradingLabel(row.grading_status) }}
                    </span>
                  </template>
                </el-table-column>
                <el-table-column label="提交时间" width="150">
                  <template #default="{ row }">{{ formatTime(row.submitted_at) }}</template>
                </el-table-column>
                <template #empty>
                  <el-empty description="暂无刷题记录" :image-size="56" />
                </template>
              </el-table>
              <div class="record-pager">
                <el-pagination
                  small
                  layout="prev, pager, next"
                  :current-page="practice.page"
                  :page-size="recordPageSize"
                  :total="practice.total"
                  @current-change="loadPractice"
                />
              </div>
            </el-tab-pane>

            <el-tab-pane label="面试记录" name="interview">
              <div class="record-toolbar">
                <span class="muted">共 {{ interview.total }} 条 · 客服不可查看报告正文与 PDF</span>
              </div>
              <el-table v-loading="interview.loading" :data="interview.items" size="small">
                <el-table-column label="方向" min-width="160">
                  <template #default="{ row }">
                    <div class="record-main">{{ row.direction_name }}</div>
                    <div class="record-sub">{{ difficultyLabel(row.difficulty) }}</div>
                  </template>
                </el-table-column>
                <el-table-column label="岗位 / 轮次" min-width="160">
                  <template #default="{ row }">
                    <div class="record-main">{{ row.position }}</div>
                    <div class="record-sub">{{ row.round }}</div>
                  </template>
                </el-table-column>
                <el-table-column label="状态" width="110">
                  <template #default="{ row }">
                    <el-tag size="small" :type="interviewStatusTag(row.status)" effect="light">
                      {{ interviewStatusLabel(row.status) }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="总分" width="80">
                  <template #default="{ row }">
                    {{ row.total_score === null ? '—' : `${row.total_score} 分` }}
                  </template>
                </el-table-column>
                <el-table-column label="开始 / 交卷" width="170">
                  <template #default="{ row }">
                    <div>{{ formatTime(row.started_at) }}</div>
                    <div class="record-sub">{{ formatTime(row.submitted_at) }}</div>
                  </template>
                </el-table-column>
                <template #empty>
                  <el-empty description="暂无面试记录" :image-size="56" />
                </template>
              </el-table>
              <div class="record-pager">
                <el-pagination
                  small
                  layout="prev, pager, next"
                  :current-page="interview.page"
                  :page-size="recordPageSize"
                  :total="interview.total"
                  @current-change="loadInterview"
                />
              </div>
            </el-tab-pane>
          </el-tabs>
        </template>
        <el-empty v-else-if="!detailLoading" description="学员详情加载失败" :image-size="64" />
      </div>
    </el-drawer>

    <el-dialog
      v-model="resetVisible"
      :title="`重置密码 · ${resetTarget?.nickname || '学员'}`"
      width="440px"
      :close-on-click-modal="false"
    >
      <el-form ref="resetFormRef" :model="resetForm" :rules="resetRules" label-position="top">
        <el-form-item label="新密码" prop="password">
          <el-input
            v-model="resetForm.password"
            type="password"
            show-password
            placeholder="6-64 位字符"
          />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirm">
          <el-input
            v-model="resetForm.confirm"
            type="password"
            show-password
            placeholder="请再次输入新密码"
          />
        </el-form-item>
        <p class="admin-dialog-hint">重置后该学员的登录状态会立即失效，需要使用新密码重新登录。</p>
      </el-form>
      <template #footer>
        <el-button @click="resetVisible = false">取消</el-button>
        <el-button type="primary" :loading="resetSaving" @click="submitResetPassword">确认重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.student-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.student-avatar {
  flex: none;
  background: var(--brand-50);
  color: var(--brand);
  font-weight: 700;
}

.student-cell-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  line-height: 1.4;
}

.student-cell-copy strong {
  overflow: hidden;
  color: var(--ink);
  font-size: 13px;
  font-weight: 650;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.student-cell-copy span {
  color: var(--muted);
  font-size: 12px;
}

.student-progress {
  display: flex;
  align-items: center;
  gap: 8px;
}

.student-progress-track {
  height: 6px;
  flex: 1;
  overflow: hidden;
  border-radius: 999px;
  background: var(--line-2);
}

.student-progress-track span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--brand), var(--aqua));
}

.student-progress .mono {
  flex: none;
  color: var(--ink-3);
  font-size: 12px;
}

.student-empty-desc {
  margin-top: 2px;
  color: var(--muted);
  font-size: 12px;
}

.student-detail {
  min-height: 320px;
}

.detail-identity {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line-2);
}

.detail-identity :deep(.el-avatar) {
  flex: none;
  background: var(--brand-50);
  color: var(--brand);
  font-weight: 700;
}

.detail-identity-copy {
  display: flex;
  flex: 1;
  min-width: 0;
  flex-direction: column;
  line-height: 1.45;
}

.detail-identity-copy strong {
  color: var(--ink);
  font-size: 15px;
  font-weight: 700;
}

.detail-identity-copy span {
  font-size: 12px;
}

.detail-descriptions {
  margin-top: 16px;
}

.detail-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  margin-top: 16px;
}

.detail-metric {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 10px 12px;
  border: 1px solid var(--line-2);
  border-radius: var(--radius-sm);
  background: var(--surface-2);
}

.detail-metric span {
  color: var(--muted);
  font-size: 12px;
}

.detail-metric strong {
  color: var(--ink);
  font-size: 18px;
  font-weight: 750;
}

.detail-tabs {
  margin-top: 16px;
}

.record-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 32px;
  margin-bottom: 8px;
  font-size: 12px;
}

.record-main {
  color: var(--ink);
  font-size: 12px;
  line-height: 1.45;
}

.record-sub {
  margin-top: 2px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.45;
}

.record-pager {
  display: flex;
  justify-content: flex-end;
  padding-top: 10px;
}

@media (max-width: 900px) {
  .detail-metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>