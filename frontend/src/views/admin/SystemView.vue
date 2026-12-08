<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import type { Component } from 'vue'
import { useRouter } from 'vue-router'
import { Collection, Delete, InfoFilled, Lock, Plus, Refresh, Search, User } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import AdminToolbar from '@/components/admin/AdminToolbar.vue'
import { deleteOperationLogs, fetchOperationLogs, restoreOperationLogs } from '@/api/adminLogs'
import { fetchSystemSettings, updateSystemSettings } from '@/api/systemSettings'
import {
  createAdminUser,
  disableAdminUser,
  enableAdminUser,
  fetchAdminRoles,
  fetchAdminUsers,
  resetAdminPassword,
  updateAdminUser,
} from '@/api/adminUsers'
import { useAuthStore } from '@/stores/auth'
import { useSystemStore } from '@/stores/system'
import type { AdminRole, AdminUser, OperationLog } from '@/types/api/admin'
import type { SystemSettings } from '@/types/api/system'
import { describeApiError } from '@/types/api/common'

const auth = useAuthStore()
const system = useSystemStore()
const router = useRouter()
const activeTab = ref('users')

const tabs = [
  { key: 'users', label: '系统用户' },
  { key: 'roles', label: '角色权限' },
  { key: 'logs', label: '操作日志' },
  { key: 'settings', label: '系统设置' },
]

const canViewLogs = computed(() => auth.admin?.role === 'super_admin')
const visibleTabs = computed(() =>
  canViewLogs.value ? tabs : tabs.filter((tab) => tab.key !== 'logs'),
)
const tabsHint = computed(() => {
  if (activeTab.value === 'logs') return '可软删除 · 保留 180 天'
  if (activeTab.value === 'settings') return '保存后立即生效'
  return '仅超级管理员'
})

type TagType = 'success' | 'info' | 'warning' | 'danger' | 'primary'

const roleLabels: Record<string, string> = {
  super_admin: '超级管理员',
  content_operator: '内容运营',
  customer_service: '客服',
}

const roleOptions = [
  { value: 'super_admin', label: '超级管理员' },
  { value: 'content_operator', label: '内容运营' },
  { value: 'customer_service', label: '客服' },
]

const roleDescriptions: Record<string, string> = {
  super_admin: '全部后台功能；内容 / 题目审核与下架、学员禁用启用、系统管理、看板、报告与 PDF。',
  content_operator: '内容与题库维护、提交审核、排序、导入；不能审核 / 下架、禁用学员或进入系统管理。',
  customer_service: '学员列表与详情概览、学习 / 刷题 / 面试记录概览、重置密码；不能查看报告正文与 PDF。',
}

const roleIcons: Record<string, Component> = {
  super_admin: Lock,
  content_operator: Collection,
  customer_service: User,
}

function roleLabel(role: string): string {
  return roleLabels[role] || role
}

function roleTagType(role: string): TagType {
  if (role === 'super_admin') return 'primary'
  if (role === 'content_operator') return 'warning'
  if (role === 'customer_service') return 'success'
  return 'info'
}

function roleIcon(role: string): Component {
  return roleIcons[role] || User
}

function roleTone(role: string): string {
  if (role === 'content_operator') return 'violet'
  if (role === 'customer_service') return 'aqua'
  return ''
}

function formatTime(value: string | null): string {
  if (!value) return '—'
  return new Date(value).toLocaleString('zh-CN', { hour12: false })
}

/* ---------------- 系统用户 ---------------- */

const adminUsers = ref<AdminUser[]>([])
const usersLoading = ref(false)
const usersTotal = ref(0)
const userPage = ref(1)
const userPageSize = 20
const userRoleFilter = ref('all')
const userStatusFilter = ref('all')
const currentAdminId = computed(() => auth.admin?.id)

const userDialogVisible = ref(false)
const userDialogMode = ref<'create' | 'edit'>('create')
const editingUser = ref<AdminUser | null>(null)
const userFormRef = ref<FormInstance>()
const userSaving = ref(false)
const userForm = reactive({
  account: '',
  name: '',
  role: 'content_operator',
  password: '',
})

const userRules: FormRules = {
  account: [
    { required: true, message: '请输入登录账号', trigger: 'blur' },
    { max: 100, message: '登录账号不能超过 100 字符', trigger: 'blur' },
  ],
  name: [
    { required: true, message: '请输入显示名', trigger: 'blur' },
    { max: 50, message: '显示名不能超过 50 字符', trigger: 'blur' },
  ],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }],
}

const passwordRules = [
  { required: true, message: '请输入初始密码', trigger: 'blur' },
  { min: 6, max: 64, message: '密码长度必须为 6-64 字符', trigger: 'blur' },
]

async function loadAdminUsers(page = userPage.value): Promise<void> {
  usersLoading.value = true
  try {
    const result = await fetchAdminUsers({
      page,
      page_size: userPageSize,
      role: userRoleFilter.value === 'all' ? undefined : userRoleFilter.value,
      status: userStatusFilter.value === 'all' ? undefined : userStatusFilter.value,
    })
    adminUsers.value = result.items
    usersTotal.value = result.meta.total
    userPage.value = page
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    usersLoading.value = false
  }
}

function resetUserForm(): void {
  userForm.account = ''
  userForm.name = ''
  userForm.role = 'content_operator'
  userForm.password = ''
  nextTick(() => userFormRef.value?.clearValidate())
}

function openCreateUser(): void {
  userDialogMode.value = 'create'
  editingUser.value = null
  resetUserForm()
  userDialogVisible.value = true
}

function openEditUser(row: AdminUser): void {
  userDialogMode.value = 'edit'
  editingUser.value = row
  userForm.account = row.account
  userForm.name = row.name
  userForm.role = row.role
  userForm.password = ''
  userDialogVisible.value = true
  nextTick(() => userFormRef.value?.clearValidate())
}

async function submitUser(): Promise<void> {
  const valid = await userFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  userSaving.value = true
  try {
    if (userDialogMode.value === 'create') {
      await createAdminUser({
        account: userForm.account.trim(),
        password: userForm.password,
        name: userForm.name.trim(),
        role: userForm.role,
      })
      ElMessage.success('后台用户已创建')
    } else if (editingUser.value) {
      if (!editingUser.value.updated_at) {
        ElMessage.error('缺少更新时间，请刷新列表后重试')
        return
      }
      const updated = await updateAdminUser(editingUser.value.id, {
        name: userForm.name.trim(),
        role: userForm.role,
        updated_at: editingUser.value.updated_at,
      })
      ElMessage.success('后台用户已更新')
      if (updated.id === auth.admin?.id) {
        auth.patchAdminProfile(updated)
        if (updated.role !== 'super_admin') {
          ElMessage.warning('角色已变更，已退出系统管理')
          await router.replace('/admin/dashboard')
        }
      }
    }
    userDialogVisible.value = false
    await loadAdminUsers()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    userSaving.value = false
  }
}

async function toggleUserStatus(row: AdminUser): Promise<void> {
  const disabling = row.status === 'active'
  try {
    await ElMessageBox.confirm(
      disabling
        ? '停用后该账号将无法登录，历史操作日志保留。'
        : '启用后该账号可以重新登录后台。',
      disabling ? '确认停用该后台用户？' : '确认启用该后台用户？',
      {
        confirmButtonText: disabling ? '停用' : '启用',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
  } catch {
    return
  }
  try {
    if (disabling) {
      await disableAdminUser(row.id)
      ElMessage.success('后台用户已停用')
    } else {
      await enableAdminUser(row.id)
      ElMessage.success('后台用户已启用')
    }
    await loadAdminUsers()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

/* ---------------- 重置密码 ---------------- */

const resetDialogVisible = ref(false)
const resetTarget = ref<AdminUser | null>(null)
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

function openResetPassword(row: AdminUser): void {
  resetTarget.value = row
  resetForm.password = ''
  resetForm.confirm = ''
  resetDialogVisible.value = true
  nextTick(() => resetFormRef.value?.clearValidate())
}

async function submitResetPassword(): Promise<void> {
  if (!resetTarget.value) {
    return
  }
  const valid = await resetFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  resetSaving.value = true
  try {
    await resetAdminPassword(resetTarget.value.id, { new_password: resetForm.password })
    ElMessage.success('密码已重置，该账号的登录状态已失效')
    resetDialogVisible.value = false
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    resetSaving.value = false
  }
}

/* ---------------- 角色权限 ---------------- */

const adminRoles = ref<AdminRole[]>([])
const rolesLoading = ref(false)

async function loadAdminRoles(): Promise<void> {
  rolesLoading.value = true
  try {
    adminRoles.value = await fetchAdminRoles()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    rolesLoading.value = false
  }
}

function showRoleInfo(role: AdminRole): void {
  void ElMessageBox.alert(
    roleDescriptions[role.role] || '固定角色，不提供自定义权限。',
    `角色说明 · ${role.name}`,
    { confirmButtonText: '知道了' },
  )
}

/* ---------------- 操作日志 ---------------- */

const logs = ref<OperationLog[]>([])
const logsLoading = ref(false)
const logsTotal = ref(0)
const logPage = ref(1)
const logPageSize = 20
const logAdminUserId = ref('')
const logObjectId = ref('')
const logStatus = ref<'active' | 'deleted'>('active')
const logObjectType = ref('all')
const logDateRange = ref<[string, string] | null>(null)
const logBatchMode = ref(false)
const selectedLogs = ref<OperationLog[]>([])

const actionLabels: Record<string, string> = {
  login: '登录',
  logout: '退出',
  create: '新建',
  update: '编辑',
  review: '审核',
  submit_review: '提交审核',
  publish: '上架',
  offline: '下架',
  disable: '停用',
  enable: '启用',
  reset_password: '重置密码',
  delete_operation_log: '删除日志',
  restore_operation_log: '恢复日志',
  update_settings: '修改设置',
  import: '导入',
  export: '导出',
  upload: '上传',
}

function actionLabel(action: string): string {
  return actionLabels[action] || action
}

function actionTag(action: string): TagType {
  if (action === 'login') return 'info'
  if (action === 'create' || action === 'enable' || action === 'restore_operation_log') return 'success'
  if (action === 'disable' || action === 'delete_operation_log') return 'danger'
  if (action === 'review') return 'primary'
  if (action === 'update' || action === 'reset_password' || action === 'update_settings') return 'warning'
  return 'info'
}

const objectLabels: Record<string, string> = {
  admin_user: '后台用户',
  learning_direction: '方向',
  learning_stage: '阶段',
  course: '课程',
  question: '题目',
  interview_question: '面试题',
  recommended_course: '首页推荐',
  student: '学员',
  operation_log: '操作日志',
  system_setting: '系统设置',
  import: '导入',
  interview_report: '面试报告',
}

function isSelectableLog(row: OperationLog): boolean {
  if (logStatus.value === 'deleted') {
    return true
  }
  return row.action !== 'delete_operation_log' && row.action !== 'restore_operation_log'
}

function handleLogSelection(rows: OperationLog[]): void {
  selectedLogs.value = rows
}

function enterLogBatchMode(): void {
  logBatchMode.value = true
  selectedLogs.value = []
}

function exitLogBatchMode(): void {
  logBatchMode.value = false
  selectedLogs.value = []
}

function onLogStatusChange(): void {
  exitLogBatchMode()
  void loadLogs(1)
}

async function deleteSelectedLogs(): Promise<void> {
  const count = selectedLogs.value.length
  if (count === 0) {
    return
  }
  try {
    await ElMessageBox.confirm(
      `确认删除选中的 ${count} 条操作日志？删除后进入“已删除”列表，可恢复；删除操作本身会写入日志。`,
      '删除操作日志',
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
  } catch {
    return
  }
  try {
    const result = await deleteOperationLogs(selectedLogs.value.map((log) => log.id))
    ElMessage.success(`已删除 ${result.deleted_count} 条操作日志`)
    exitLogBatchMode()
    await loadLogs(1)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

async function restoreSelectedLogs(): Promise<void> {
  const count = selectedLogs.value.length
  if (count === 0) {
    return
  }
  try {
    await ElMessageBox.confirm(
      `确认恢复选中的 ${count} 条操作日志？恢复后重新出现在“未删除”列表，恢复操作会写入日志。`,
      '恢复操作日志',
      {
        confirmButtonText: '恢复',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
  } catch {
    return
  }
  try {
    const result = await restoreOperationLogs(selectedLogs.value.map((log) => log.id))
    ElMessage.success(`已恢复 ${result.restored_count} 条操作日志`)
    exitLogBatchMode()
    await loadLogs(1)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

function objectLabel(objectType: string): string {
  return objectLabels[objectType] || objectType
}

async function loadLogs(page = logPage.value): Promise<void> {
  if (!canViewLogs.value) {
    return
  }
  logsLoading.value = true
  try {
    const result = await fetchOperationLogs({
      page,
      page_size: logPageSize,
      deleted: logStatus.value === 'deleted',
      admin_user_id: logAdminUserId.value.trim() || undefined,
      object_id: logObjectId.value.trim() || undefined,
      object_type: logObjectType.value === 'all' ? undefined : logObjectType.value,
      date_from: logDateRange.value?.[0],
      date_to: logDateRange.value?.[1],
    })
    logs.value = result.items
    logsTotal.value = result.meta.total
    logPage.value = page
    selectedLogs.value = []
    logBatchMode.value = false
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    logsLoading.value = false
  }
}

/* ---------------- 系统设置 ---------------- */

const settingsLoading = ref(false)
const settingsSaving = ref(false)
const settingsFormRef = ref<FormInstance>()
const settingsForm = reactive({
  platformName: '',
  verificationCodeTtlSeconds: 300,
  verificationCodeResendSeconds: 60,
  verificationCodeDailyLimit: 10,
  loginFailLimit: 10,
  loginFailWindowMinutes: 5,
})
const settingsReadonly = reactive({
  timezone: 'Asia/Shanghai',
  fileStorage: '',
  passwordMinLength: 6,
  passwordMaxLength: 64,
  operationLogRetentionDays: 180,
})
const settingsRules: FormRules = {
  platformName: [
    { required: true, message: '请输入平台名称', trigger: 'blur' },
    { max: 50, message: '平台名称不能超过 50 字符', trigger: 'blur' },
  ],
}

function applySettings(data: SystemSettings): void {
  settingsForm.platformName = data.platform_name
  settingsForm.verificationCodeTtlSeconds = data.verification_code_ttl_seconds
  settingsForm.verificationCodeResendSeconds = data.verification_code_resend_seconds
  settingsForm.verificationCodeDailyLimit = data.verification_code_daily_limit
  settingsForm.loginFailLimit = data.login_fail_limit
  settingsForm.loginFailWindowMinutes = data.login_fail_window_minutes
  settingsReadonly.timezone = data.timezone
  settingsReadonly.fileStorage = data.file_storage
  settingsReadonly.passwordMinLength = data.password_min_length
  settingsReadonly.passwordMaxLength = data.password_max_length
  settingsReadonly.operationLogRetentionDays = data.operation_log_retention_days
  nextTick(() => settingsFormRef.value?.clearValidate())
}

async function loadSystemSettings(): Promise<void> {
  settingsLoading.value = true
  try {
    applySettings(await fetchSystemSettings())
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    settingsLoading.value = false
  }
}

async function saveSystemSettings(): Promise<void> {
  const valid = await settingsFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  settingsSaving.value = true
  try {
    const data = await updateSystemSettings({
      platform_name: settingsForm.platformName.trim(),
      verification_code_ttl_seconds: settingsForm.verificationCodeTtlSeconds,
      verification_code_resend_seconds: settingsForm.verificationCodeResendSeconds,
      verification_code_daily_limit: settingsForm.verificationCodeDailyLimit,
      login_fail_limit: settingsForm.loginFailLimit,
      login_fail_window_minutes: settingsForm.loginFailWindowMinutes,
    })
    applySettings(data)
    await system.loadPublicSettings()
    document.title = `系统设置 · ${system.platformName} · 管理后台`
    ElMessage.success('系统设置已保存')
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    settingsSaving.value = false
  }
}

/* ---------------- 生命周期 ---------------- */

watch(activeTab, (tab) => {
  if (tab === 'users') {
    void loadAdminUsers(1)
  } else if (tab === 'roles') {
    void loadAdminRoles()
  } else if (tab === 'logs') {
    void loadLogs(1)
  } else if (tab === 'settings') {
    void loadSystemSettings()
  }
})

onMounted(() => {
  if (auth.admin?.role !== 'super_admin') {
    void router.replace('/admin/dashboard')
    return
  }
  void loadAdminUsers(1)
})
</script>

<template>
  <div class="admin-page">
    <AdminPageHeader title="系统管理" />

    <div class="admin-tabs-row">
      <el-tabs v-model="activeTab">
        <el-tab-pane v-for="tab in visibleTabs" :key="tab.key" :label="tab.label" :name="tab.key" />
      </el-tabs>
      <span class="admin-tabs-hint">{{ tabsHint }}</span>
    </div>

    <template v-if="activeTab === 'users'">
      <AdminToolbar>
        <template #left>
          <el-select v-model="userRoleFilter" style="width: 150px">
            <el-option label="全部角色" value="all" />
            <el-option v-for="role in roleOptions" :key="role.value" :label="role.label" :value="role.value" />
          </el-select>
          <el-select v-model="userStatusFilter" style="width: 140px">
            <el-option label="全部状态" value="all" />
            <el-option label="正常" value="active" />
            <el-option label="已停用" value="disabled" />
          </el-select>
          <el-button :icon="Search" @click="loadAdminUsers(1)">查询</el-button>
        </template>
        <template #right>
          <el-button :icon="Refresh" :loading="usersLoading" @click="loadAdminUsers(userPage)">
            刷新
          </el-button>
          <el-button type="primary" :icon="Plus" @click="openCreateUser">新增后台用户</el-button>
        </template>
      </AdminToolbar>

      <section class="surface-card admin-log-card">
        <el-table v-loading="usersLoading" :data="adminUsers" class="admin-log-table">
          <el-table-column label="用户" min-width="200">
            <template #default="{ row }">
              <div class="admin-user-cell">
                <strong>{{ row.name }}</strong>
                <span class="mono">{{ row.account }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="角色" width="140">
            <template #default="{ row }">
              <el-tag size="small" :type="roleTagType(row.role)" effect="light">
                {{ roleLabel(row.role) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 'active' ? 'success' : 'info'" effect="light">
                {{ row.status === 'active' ? '正常' : '已停用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="最近登录" min-width="180">
            <template #default="{ row }">{{ formatTime(row.last_login_at) }}</template>
          </el-table-column>
          <el-table-column label="创建时间" min-width="180">
            <template #default="{ row }">{{ formatTime(row.created_at) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="260" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEditUser(row)">编辑</el-button>
              <el-button
                link
                :type="row.status === 'active' ? 'danger' : 'success'"
                :disabled="row.status === 'active' && row.id === currentAdminId"
                @click="toggleUserStatus(row)"
              >
                {{ row.status === 'active' ? '停用' : '启用' }}
              </el-button>
              <el-button link type="primary" @click="openResetPassword(row)">重置密码</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty description="暂无后台用户" :image-size="64" />
          </template>
        </el-table>
        <div class="admin-table-foot">
          <span>共 {{ usersTotal }} 条 · 不能停用自己或最后一个超级管理员</span>
          <el-pagination
            small
            layout="prev, pager, next"
            :current-page="userPage"
            :page-size="userPageSize"
            :total="usersTotal"
            @current-change="loadAdminUsers"
          />
        </div>
      </section>

      <div class="admin-footer-note">
        <el-icon><InfoFilled /></el-icon>
        <span>后台账号与学员账号使用独立会话域；停用后立即失效，历史操作日志保留。</span>
      </div>
    </template>

    <template v-else-if="activeTab === 'roles'">
      <section v-loading="rolesLoading" class="admin-role-grid">
        <article v-for="role in adminRoles" :key="role.role" class="admin-role-card surface-card">
          <span class="admin-role-icon" :class="roleTone(role.role)">
            <el-icon :size="20"><component :is="roleIcon(role.role)" /></el-icon>
          </span>
          <h3>{{ role.name }}</h3>
          <p>{{ roleDescriptions[role.role] || '固定角色，不提供自定义权限。' }}</p>
          <div class="admin-role-meta">
            <span class="muted">固定角色，不提供自定义权限</span>
            <el-button size="small" @click="showRoleInfo(role)">查看说明</el-button>
          </div>
        </article>
      </section>

      <el-empty
        v-if="!rolesLoading && adminRoles.length === 0"
        description="暂无角色数据"
        :image-size="64"
      />

      <div class="admin-footer-note">
        <el-icon><InfoFilled /></el-icon>
        <span>角色固定为超级管理员、内容运营、客服；未明确授予的权限默认不可用。</span>
      </div>
    </template>

    <template v-else-if="activeTab === 'logs'">
      <AdminToolbar>
        <template #left>
          <el-select v-model="logStatus" style="width: 120px" @change="onLogStatusChange">
            <el-option label="未删除" value="active" />
            <el-option label="已删除" value="deleted" />
          </el-select>
          <el-input
            v-model="logAdminUserId"
            placeholder="操作人 ID"
            clearable
            style="width: 130px"
          />
          <el-input
            v-model="logObjectId"
            placeholder="对象 ID"
            clearable
            style="width: 150px"
          />
          <el-select v-model="logObjectType" style="width: 150px">
            <el-option label="全部对象" value="all" />
            <el-option label="后台用户" value="admin_user" />
            <el-option label="课程" value="course" />
            <el-option label="题目" value="question" />
            <el-option label="学员" value="student" />
            <el-option label="操作日志" value="operation_log" />
            <el-option label="系统设置" value="system_setting" />
          </el-select>
          <el-date-picker
            v-model="logDateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 260px"
          />
        </template>
        <template #right>
          <el-button type="primary" :icon="Search" @click="loadLogs(1)">查询</el-button>
          <template v-if="!logBatchMode">
            <el-button :icon="Delete" @click="enterLogBatchMode">
              {{ logStatus === 'deleted' ? '批量恢复' : '批量删除' }}
            </el-button>
          </template>
          <template v-else>
            <span class="muted">已选 {{ selectedLogs.length }} 条</span>
            <el-button
              v-if="logStatus === 'deleted'"
              type="success"
              :disabled="selectedLogs.length === 0"
              @click="restoreSelectedLogs"
            >
              恢复选中
            </el-button>
            <el-button
              v-else
              type="danger"
              :disabled="selectedLogs.length === 0"
              @click="deleteSelectedLogs"
            >
              删除选中
            </el-button>
            <el-button @click="exitLogBatchMode">退出批量</el-button>
          </template>
          <el-button :icon="Refresh" :loading="logsLoading" @click="loadLogs(logPage)">刷新</el-button>
        </template>
      </AdminToolbar>

      <section class="surface-card admin-log-card">
        <el-table
          v-loading="logsLoading"
          :data="logs"
          class="admin-log-table"
          @selection-change="handleLogSelection"
        >
          <el-table-column
            v-if="logBatchMode"
            type="selection"
            width="50"
            :selectable="isSelectableLog"
          />
          <el-table-column label="时间" min-width="180">
            <template #default="{ row }">{{ formatTime(row.created_at) }}</template>
          </el-table-column>
          <el-table-column label="操作人" min-width="170">
            <template #default="{ row }">
              <div class="log-operator">
                <strong>{{ row.admin_name || `#${row.admin_user_id}` }}</strong>
                <span v-if="row.admin_account" class="mono">{{ row.admin_account }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column v-if="logStatus === 'deleted'" label="删除信息" min-width="180">
            <template #default="{ row }">
              <div class="log-operator">
                <strong>{{ row.deleted_by_name || `#${row.deleted_by}` }}</strong>
                <span>{{ formatTime(row.deleted_at) }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-tag size="small" :type="actionTag(row.action)" effect="light">
                {{ actionLabel(row.action) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="对象" min-width="190">
            <template #default="{ row }">
              <span>{{ objectLabel(row.object_type) }}</span>
              <span v-if="row.object_id" class="mono muted log-object-id">{{ row.object_id }}</span>
            </template>
          </el-table-column>
          <el-table-column label="IP" min-width="130">
            <template #default="{ row }">
              <span class="mono muted">{{ row.ip || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="request_id" min-width="210">
            <template #default="{ row }">
              <span class="mono muted">{{ row.request_id || '—' }}</span>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty description="暂无操作日志" :image-size="64" />
          </template>
        </el-table>
        <div class="admin-table-foot">
          <span>
            共 {{ logsTotal }} 条 · 只保留最近 180 天 ·
            {{ logStatus === 'deleted' ? '已删除日志可恢复' : '进入批量模式后可软删除' }}
          </span>
          <el-pagination
            small
            layout="prev, pager, next"
            :current-page="logPage"
            :page-size="logPageSize"
            :total="logsTotal"
            @current-change="loadLogs"
          />
        </div>
      </section>

      <div class="admin-footer-note">
        <el-icon><InfoFilled /></el-icon>
        <span>默认不显示勾选和删除按钮；进入批量模式后才能操作。删除为软删除，可在“已删除”中恢复；删除和恢复都会写入审计日志，且这两类记录不可再删除。</span>
      </div>
    </template>

    <template v-else>
      <el-form
        ref="settingsFormRef"
        v-loading="settingsLoading"
        :model="settingsForm"
        :rules="settingsRules"
        label-position="top"
      >
        <section class="admin-settings-grid">
          <article class="admin-setting-card surface-card">
            <h3>基础设置</h3>
            <p class="admin-setting-sub">平台名称保存后全站生效；时区、文件存储与日志保留为部署配置，当前只读。</p>
            <div class="admin-field-row">
              <div class="admin-field">
                <label>平台名称</label>
                <el-form-item prop="platformName" class="admin-inline-form-item">
                  <el-input v-model="settingsForm.platformName" maxlength="50" placeholder="请输入平台名称" />
                </el-form-item>
              </div>
              <div class="admin-field">
                <label>数据时区</label>
                <el-input :model-value="settingsReadonly.timezone" disabled />
              </div>
            </div>
            <div class="admin-field-row">
              <div class="admin-field">
                <label>操作日志保留</label>
                <el-input :model-value="`${settingsReadonly.operationLogRetentionDays} 天`" disabled />
              </div>
              <div class="admin-field">
                <label>文件存储</label>
                <el-input :model-value="settingsReadonly.fileStorage" disabled />
              </div>
            </div>
          </article>

          <article class="admin-setting-card surface-card">
            <h3>安全与限流</h3>
            <p class="admin-setting-sub">保存后立即作用于验证码与登录限流；超出范围会被拒绝。</p>
            <div class="admin-field-row">
              <div class="admin-field">
                <label>验证码有效期（秒）</label>
                <el-input-number
                  v-model="settingsForm.verificationCodeTtlSeconds"
                  :min="60"
                  :max="900"
                  :step="30"
                  controls-position="right"
                  style="width: 100%"
                />
              </div>
              <div class="admin-field">
                <label>验证码重发间隔（秒）</label>
                <el-input-number
                  v-model="settingsForm.verificationCodeResendSeconds"
                  :min="30"
                  :max="600"
                  :step="10"
                  controls-position="right"
                  style="width: 100%"
                />
              </div>
            </div>
            <div class="admin-field-row">
              <div class="admin-field">
                <label>单账号单日验证码上限</label>
                <el-input-number
                  v-model="settingsForm.verificationCodeDailyLimit"
                  :min="1"
                  :max="100"
                  controls-position="right"
                  style="width: 100%"
                />
              </div>
              <div class="admin-field">
                <label>登录失败次数上限</label>
                <el-input-number
                  v-model="settingsForm.loginFailLimit"
                  :min="1"
                  :max="100"
                  controls-position="right"
                  style="width: 100%"
                />
              </div>
            </div>
            <div class="admin-field-row">
              <div class="admin-field">
                <label>登录失败统计窗口（分钟）</label>
                <el-input-number
                  v-model="settingsForm.loginFailWindowMinutes"
                  :min="1"
                  :max="60"
                  controls-position="right"
                  style="width: 100%"
                />
              </div>
              <div class="admin-field">
                <label>密码长度</label>
                <el-input
                  :model-value="`${settingsReadonly.passwordMinLength}–${settingsReadonly.passwordMaxLength} 字符`"
                  disabled
                />
              </div>
            </div>
          </article>
        </section>

        <div class="admin-settings-actions">
          <el-button type="primary" :loading="settingsSaving" @click="saveSystemSettings">
            保存设置
          </el-button>
          <span class="muted">平台名称保存后全站生效；其余配置保存后立即生效。</span>
        </div>
      </el-form>

      <div class="admin-footer-note">
        <el-icon><InfoFilled /></el-icon>
        <span>时区、文件存储、密码长度与日志保留属于部署 / 固定策略，本次不在页面修改；修改设置会写入操作日志。</span>
      </div>
    </template>

    <el-dialog
      v-model="userDialogVisible"
      :title="userDialogMode === 'create' ? '新增后台用户' : '编辑后台用户'"
      width="480px"
      :close-on-click-modal="false"
      @closed="resetUserForm"
    >
      <el-form ref="userFormRef" :model="userForm" :rules="userRules" label-position="top">
        <el-form-item label="登录账号" prop="account">
          <el-input
            v-model="userForm.account"
            :disabled="userDialogMode === 'edit'"
            placeholder="请输入登录账号"
          />
        </el-form-item>
        <el-form-item label="显示名" prop="name">
          <el-input v-model="userForm.name" maxlength="50" placeholder="请输入显示名" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="userForm.role" style="width: 100%">
            <el-option v-for="role in roleOptions" :key="role.value" :label="role.label" :value="role.value" />
          </el-select>
        </el-form-item>
        <el-form-item
          v-if="userDialogMode === 'create'"
          label="初始密码"
          prop="password"
          :rules="passwordRules"
        >
          <el-input
            v-model="userForm.password"
            type="password"
            show-password
            placeholder="6-64 位字符"
          />
        </el-form-item>
        <p v-else class="admin-dialog-hint">账号不可修改；如需更换密码，请使用列表中的“重置密码”。</p>
      </el-form>
      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="userSaving" @click="submitUser">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="resetDialogVisible"
      :title="`重置密码 · ${resetTarget?.name || ''}`"
      width="440px"
      :close-on-click-modal="false"
    >
      <el-form ref="resetFormRef" :model="resetForm" :rules="resetRules" label-position="top">
        <el-form-item label="新密码" prop="password">
          <el-input v-model="resetForm.password" type="password" show-password placeholder="6-64 位字符" />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirm">
          <el-input v-model="resetForm.confirm" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
        <p class="admin-dialog-hint">重置后该账号的 refresh 会话会立即失效，需要使用新密码重新登录。</p>
      </el-form>
      <template #footer>
        <el-button @click="resetDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="resetSaving" @click="submitResetPassword">确认重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>