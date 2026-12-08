<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, EditPen, SwitchButton, Upload } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { cancelAccount, fetchMe, updateMe } from '@/api/auth'
import { uploadFile } from '@/api/files'
import { fetchInterviewSessions } from '@/api/studentInterview'
import { fetchPracticeSessions } from '@/api/studentPractice'
import { describeApiError } from '@/types/api/common'
import { useLogoutConfirm } from '@/composables/useLogoutConfirm'
import { useAuthStore } from '@/stores/auth'
import type { StudentProfile } from '@/types/api/auth'
import type { InterviewSessionSummary } from '@/types/api/interview'
import type { PracticeSessionSummary } from '@/types/api/practice'
import {
  difficultyLabel,
  formatScore,
  interviewStatusLabel,
  statusTagType,
} from '@/utils/interview'
import { PRACTICE_MODE_LABELS, formatDateTime, formatDurationText } from '@/utils/practice'
import PageHeader from '@/components/common/PageHeader.vue'

const router = useRouter()
const auth = useAuthStore()
const { confirmLogout } = useLogoutConfirm()
const profile = ref<StudentProfile | null>(auth.student)
const loading = ref(false)
const practiceHistory = ref<PracticeSessionSummary[]>([])
const interviewHistory = ref<InterviewSessionSummary[]>([])

const editVisible = ref(false)
const editSaving = ref(false)
const editNickname = ref('')
const avatarFileId = ref('')
const avatarPreview = ref('')
const avatarUploading = ref(false)
const avatarInput = ref<HTMLInputElement | null>(null)

const cancelVisible = ref(false)
const cancelConfirmed = ref(false)
const cancelPassword = ref('')
const cancelLoading = ref(false)

const initial = computed(() => profile.value?.nickname?.slice(0, 1) || '学')

function formatTime(value: string | null): string {
  if (!value) return '—'
  return new Date(value).toLocaleString('zh-CN', { hour12: false })
}

async function load(): Promise<void> {
  loading.value = true
  try {
    profile.value = await fetchMe()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    loading.value = false
  }
}

async function logout(): Promise<void> {
  if (!(await confirmLogout('student'))) {
    return
  }
  await auth.logoutStudent()
  ElMessage.success('已退出登录')
  await router.replace('/login')
}

function openEdit(): void {
  editNickname.value = profile.value?.nickname || ''
  avatarFileId.value = profile.value?.avatar_file_id || ''
  avatarPreview.value = profile.value?.avatar_url || ''
  editVisible.value = true
}

function triggerAvatarUpload(): void {
  avatarInput.value?.click()
}

async function onAvatarSelected(event: Event): Promise<void> {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    ElMessage.warning('头像仅支持 JPG / PNG / WebP')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('头像不能超过 2MB')
    return
  }
  avatarUploading.value = true
  try {
    const asset = await uploadFile('avatar', file)
    avatarFileId.value = asset.id
    avatarPreview.value = asset.signed_url
    ElMessage.success('头像已上传，保存后生效')
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    avatarUploading.value = false
  }
}

async function saveProfile(): Promise<void> {
  const nickname = editNickname.value.trim()
  if (!nickname) {
    ElMessage.warning('昵称不能为空')
    return
  }
  if (editSaving.value) return
  editSaving.value = true
  try {
    const updated = await updateMe({
      nickname,
      avatar_file_id: avatarFileId.value || undefined,
    })
    profile.value = updated
    auth.patchStudentProfile(updated)
    editVisible.value = false
    ElMessage.success('资料已更新')
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    editSaving.value = false
  }
}

function openCancel(): void {
  cancelConfirmed.value = false
  cancelPassword.value = ''
  cancelVisible.value = true
}

async function confirmCancel(): Promise<void> {
  if (!cancelConfirmed.value || !cancelPassword.value.trim() || cancelLoading.value) return
  cancelLoading.value = true
  try {
    await cancelAccount({
      password: cancelPassword.value,
      confirmation: true,
    })
    auth.clearStudent()
    ElMessage.success('账号已注销')
    await router.replace('/login')
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    cancelLoading.value = false
  }
}

async function loadPracticeHistory(): Promise<void> {
  try {
    const result = await fetchPracticeSessions({ status: 'submitted', page: 1, page_size: 5 })
    practiceHistory.value = result.items
  } catch {
    practiceHistory.value = []
  }
}

function practiceResult(row: PracticeSessionSummary): string {
  if (row.mode === 'exam') {
    return `${row.result_summary?.score ?? 0} 分`
  }
  return `${row.result_summary?.accuracy ?? 0}%`
}

function openPracticeResult(row: PracticeSessionSummary): void {
  void router.push({ path: '/practice/result', query: { session_id: row.id } })
}

async function loadInterviewHistory(): Promise<void> {
  try {
    const result = await fetchInterviewSessions({ page: 1, page_size: 5 })
    interviewHistory.value = result.items
  } catch {
    interviewHistory.value = []
  }
}

function openInterview(row: InterviewSessionSummary): void {
  if (row.status === 'in_progress') {
    void router.push({ path: '/interview/session', query: { session_id: row.id } })
    return
  }
  if (row.status !== 'expired') {
    void router.push({ path: '/interview/report', query: { session_id: row.id } })
  }
}

onMounted(() => {
  if (!profile.value) {
    void load()
  }
  void loadPracticeHistory()
  void loadInterviewHistory()
})
</script>

<template>
  <div class="page">
    <PageHeader title="个人中心">
      <template #actions>
        <el-button :icon="SwitchButton" @click="logout">退出登录</el-button>
      </template>
    </PageHeader>

    <section class="profile-card surface-card" v-loading="loading">
      <div class="profile-head">
        <el-avatar
          :size="72"
          :src="profile?.avatar_url || undefined"
          :alt="profile?.nickname || '学员头像'"
        >
          {{ initial }}
        </el-avatar>
        <div>
          <h2>{{ profile?.nickname || '学员' }}</h2>
          <p class="muted">{{ profile?.account_masked || '—' }}</p>
        </div>
        <div class="profile-head-actions">
          <el-tag
            class="status-tag"
            :type="profile?.status === 'active' ? 'success' : 'info'"
            effect="light"
          >
            {{ profile?.status === 'active' ? '正常' : profile?.status || '未知' }}
          </el-tag>
          <el-button :icon="EditPen" @click="openEdit">编辑资料</el-button>
        </div>
      </div>

      <el-descriptions :column="2" border class="profile-desc">
        <el-descriptions-item label="学员 ID">{{ profile?.id || '—' }}</el-descriptions-item>
        <el-descriptions-item label="账号类型">
          {{ profile?.account_type === 'email' ? '邮箱' : '手机号' }}
        </el-descriptions-item>
        <el-descriptions-item label="脱敏账号">{{ profile?.account_masked || '—' }}</el-descriptions-item>
        <el-descriptions-item label="账号状态">{{ profile?.status || '—' }}</el-descriptions-item>
        <el-descriptions-item label="注册时间">{{ formatTime(profile?.created_at || null) }}</el-descriptions-item>
        <el-descriptions-item label="最近登录">{{ formatTime(profile?.last_login_at || null) }}</el-descriptions-item>
      </el-descriptions>

      </section>

    <section class="danger-card surface-card">
      <div>
        <h2>注销账号</h2>
        <p>
          注销后账号将匿名化，手机号、邮箱、头像会被清除；学习、刷题、面试记录保留用于统计，
          但账号无法恢复登录。
        </p>
      </div>
      <el-button type="danger" plain @click="openCancel">注销账号</el-button>
    </section>

    <section class="practice-card surface-card">
      <div class="practice-head">
        <div>
          <h2>刷题记录</h2>
          <p class="muted">最近 5 次已提交的练习与模考，可查看逐题结果。</p>
        </div>
        <el-button link type="primary" @click="router.push('/practice')">查看全部</el-button>
      </div>

      <el-empty v-if="!practiceHistory.length" description="还没有练习记录" :image-size="70">
        <el-button size="small" type="primary" plain @click="router.push('/practice')">去刷题</el-button>
      </el-empty>

      <div v-else class="practice-list">
        <button
          v-for="row in practiceHistory"
          :key="row.id"
          type="button"
          class="practice-row"
          @click="openPracticeResult(row)"
        >
          <div class="practice-main">
            <strong>{{ row.title }}</strong>
            <span>
              {{ PRACTICE_MODE_LABELS[row.mode] }} ·
              {{ formatDateTime(row.submitted_at || row.created_at) }} ·
              用时 {{ formatDurationText(row.elapsed_ms) }}
            </span>
          </div>
          <span class="practice-score">{{ practiceResult(row) }}</span>
          <el-icon class="practice-arrow"><ArrowRight /></el-icon>
        </button>
      </div>
    </section>

    <section class="practice-card surface-card">
      <div class="practice-head">
        <div>
          <h2>面试记录</h2>
          <p class="muted">最近 5 次 AI 面试，可继续进行中的面试或查看报告。</p>
        </div>
        <el-button link type="primary" @click="router.push('/interview')">去面试</el-button>
      </div>

      <el-empty v-if="!interviewHistory.length" description="还没有面试记录" :image-size="70">
        <el-button size="small" type="primary" plain @click="router.push('/interview')">
          开始面试
        </el-button>
      </el-empty>

      <div v-else class="practice-list">
        <button
          v-for="row in interviewHistory"
          :key="row.id"
          type="button"
          class="practice-row"
          @click="openInterview(row)"
        >
          <div class="practice-main">
            <strong>{{ row.direction_name }}</strong>
            <span>
              {{ difficultyLabel(row.difficulty) }} · {{ row.position }} ·
              {{ formatDateTime(row.submitted_at || row.created_at) }}
            </span>
          </div>
          <el-tag size="small" :type="statusTagType(row.status)">
            {{ interviewStatusLabel(row.status) }}
          </el-tag>
          <span class="practice-score">
            {{ row.status === 'completed' ? `${formatScore(row.total_score)} 分` : '—' }}
          </span>
          <el-icon class="practice-arrow"><ArrowRight /></el-icon>
        </button>
      </div>
    </section>

    <el-dialog
      v-model="editVisible"
      title="编辑资料"
      width="520px"
      append-to-body
      :close-on-click-modal="false"
    >
      <div class="avatar-editor">
        <el-avatar
          :size="72"
          :src="avatarPreview || undefined"
          :alt="editNickname || '学员头像'"
        >
          {{ initial }}
        </el-avatar>
        <div class="avatar-editor-copy">
          <el-button
            :icon="Upload"
            :loading="avatarUploading"
            @click="triggerAvatarUpload"
          >
            上传头像
          </el-button>
          <p class="muted">支持 JPG / PNG / WebP，不超过 2MB；保存后生效。</p>
        </div>
        <input
          ref="avatarInput"
          type="file"
          accept="image/jpeg,image/png,image/webp"
          hidden
          @change="onAvatarSelected"
        />
      </div>

      <el-form label-position="top" class="edit-form">
        <el-form-item label="昵称">
          <el-input
            v-model="editNickname"
            maxlength="50"
            show-word-limit
            placeholder="请输入昵称"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="editSaving"
          :disabled="!editNickname.trim()"
          @click="saveProfile"
        >
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="cancelVisible"
      title="注销账号"
      width="540px"
      append-to-body
      :close-on-click-modal="false"
    >
      <el-alert
        type="error"
        :closable="false"
        show-icon
        title="注销后无法恢复"
      >
        账号将匿名化，手机号、邮箱、头像会被清除；学习、刷题、面试记录保留用于统计。
        你将被立即退出登录。
      </el-alert>
      <el-input
        v-model="cancelPassword"
        class="cancel-password"
        type="password"
        show-password
        autocomplete="current-password"
        placeholder="请输入当前密码以确认身份"
      />
      <el-checkbox v-model="cancelConfirmed" class="cancel-check">
        我已知晓并确认注销账号
      </el-checkbox>
      <template #footer>
        <el-button @click="cancelVisible = false">取消</el-button>
        <el-button
          type="danger"
          :loading="cancelLoading"
          :disabled="!cancelConfirmed || !cancelPassword.trim()"
          @click="confirmCancel"
        >
          确认注销
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.profile-card {
  padding: 32px;
}

.profile-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 18px;
  padding-bottom: 24px;
  border-bottom: 1px solid var(--line-2);
}

.profile-head-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-left: auto;
}

.profile-head h2 {
  font-size: 22px;
  font-weight: 650;
}

.profile-head p {
  margin-top: 6px;
  font-size: 14px;
}

.status-tag {
  margin-left: 0;
}

.profile-desc {
  margin-top: 24px;
}

.danger-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  margin-top: 20px;
  padding: 22px 32px;
  border-color: rgba(208, 59, 59, 0.18);
}

.danger-card h2 {
  color: var(--red);
  font-size: 16px;
  font-weight: 650;
}

.danger-card p {
  max-width: 760px;
  margin-top: 6px;
  color: var(--ink-3);
  font-size: 13px;
  line-height: 1.8;
}

.danger-card .el-button {
  flex: none;
}

.avatar-editor {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
}

.avatar-editor-copy {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
}

.avatar-editor-copy p {
  font-size: 12px;
}

.edit-form {
  margin-top: 4px;
}

.cancel-password {
  margin-top: 16px;
}

.cancel-check {
  margin-top: 16px;
}

.practice-card {
  margin-top: 20px;
  padding: 26px 32px;
}

.practice-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line-2);
}

.practice-head h2 {
  font-size: 17px;
  font-weight: 650;
}

.practice-head p {
  margin-top: 5px;
  font-size: 13px;
}

.practice-list {
  display: flex;
  flex-direction: column;
}

.practice-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 13px 4px;
  border: none;
  border-bottom: 1px solid var(--line-2);
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition: background 0.15s ease;
}

.practice-row:last-child {
  border-bottom: none;
}

.practice-row:hover {
  background: var(--surface-2);
}

.practice-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.practice-main strong {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink);
}

.practice-main span {
  font-size: 12px;
  color: var(--ink-3);
}

.practice-score {
  font-size: 14px;
  font-weight: 650;
  color: var(--brand-700);
  font-variant-numeric: tabular-nums;
}

.practice-arrow {
  color: var(--muted);
}

@media (max-width: 760px) {
  .danger-card {
    align-items: flex-start;
    flex-direction: column;
  }

  .profile-head-actions {
    margin-left: 0;
  }
}
</style>