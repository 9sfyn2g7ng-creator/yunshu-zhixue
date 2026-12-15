<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ArrowDown, ArrowUp, InfoFilled, Plus, Search, Upload } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type UploadFile } from 'element-plus'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import AdminToolbar from '@/components/admin/AdminToolbar.vue'
import CourseImportDialog from '@/components/admin/CourseImportDialog.vue'
import CourseCover from '@/components/common/CourseCover.vue'
import { uploadFile } from '@/api/files'
import {
  createCourse,
  createDirection,
  createStage,
  fetchContentOptions,
  fetchCourseDetail,
  fetchCourses,
  fetchDirectionDetail,
  fetchDirections,
  fetchRecommendedCourses,
  fetchStageDetail,
  fetchStages,
  offlineCourse,
  offlineDirection,
  offlineStage,
  orderCourses,
  orderDirections,
  orderStages,
  previewBilibiliCourse,
  publishCourse,
  publishDirection,
  publishStage,
  reviewCourse,
  reviewDirection,
  reviewStage,
  submitCourseReview,
  submitDirectionReview,
  submitStageReview,
  updateCourse,
  updateDirection,
  updateRecommendedCourses,
  updateStage,
} from '@/api/adminContent'
import { useAuthStore } from '@/stores/auth'
import { describeApiError } from '@/types/api/common'
import type {
  AdminCourse,
  AdminDirection,
  AdminStage,
  ContentOptions,
  ContentReviewPayload,
} from '@/types/api/content'

type TabKey = 'directions' | 'stages' | 'courses' | 'recommended'
type FormKind = 'directions' | 'stages' | 'courses'
type TagType = 'success' | 'info' | 'warning' | 'danger' | 'primary'

const auth = useAuthStore()
const isSuperAdmin = computed(() => auth.admin?.role === 'super_admin')
const isContentOperator = computed(() => auth.admin?.role === 'content_operator')
const canEditContent = computed(() => isContentOperator.value || isSuperAdmin.value)

const route = useRoute()
const tabParam = route.query.tab
const initialTab: TabKey =
  tabParam === 'stages' || tabParam === 'courses' || tabParam === 'recommended'
    ? tabParam
    : 'directions'
const activeTab = ref<TabKey>(initialTab)
const tabs = [
  { key: 'directions' as const, label: '方向' },
  { key: 'stages' as const, label: '阶段' },
  { key: 'courses' as const, label: '课程' },
  { key: 'recommended' as const, label: '推荐视频' },
]
const pageSize = 100

/* ---------------- 选项与列表 ---------------- */

const contentOptions = ref<ContentOptions>({ directions: [], stages: [], courses: [] })
const optionsLoading = ref(false)
const directionOptions = computed(() => contentOptions.value.directions)
const stageOptions = computed(() => contentOptions.value.stages)
const courseOptions = computed(() => contentOptions.value.courses)
const courseMap = computed(() =>
  new Map(contentOptions.value.courses.map((course) => [course.id, course])),
)
const optionsHint = computed(() => {
  if (optionsLoading.value) return '加载方向 / 阶段 / 课程…'
  return `${contentOptions.value.directions.length} 个方向 · ${contentOptions.value.stages.length} 个阶段 · ${contentOptions.value.courses.length} 门课程`
})

const directionFilters = reactive({ keyword: '', status: 'all' })
const stageFilters = reactive({ keyword: '', status: 'all', directionId: '' })
const courseFilters = reactive({
  keyword: '',
  status: 'all',
  directionId: '',
  stageId: '',
  difficulty: 'all',
})

const activeKeyword = computed({
  get: () => {
    if (activeTab.value === 'directions') return directionFilters.keyword
    if (activeTab.value === 'stages') return stageFilters.keyword
    return courseFilters.keyword
  },
  set: (value: string) => {
    if (activeTab.value === 'directions') directionFilters.keyword = value
    else if (activeTab.value === 'stages') stageFilters.keyword = value
    else courseFilters.keyword = value
  },
})

const activeStatus = computed({
  get: () => {
    if (activeTab.value === 'directions') return directionFilters.status
    if (activeTab.value === 'stages') return stageFilters.status
    return courseFilters.status
  },
  set: (value: string) => {
    if (activeTab.value === 'directions') directionFilters.status = value
    else if (activeTab.value === 'stages') stageFilters.status = value
    else courseFilters.status = value
  },
})

const directions = ref<AdminDirection[]>([])
const directionsTotal = ref(0)
const directionsLoading = ref(false)

const stages = ref<AdminStage[]>([])
const stagesTotal = ref(0)
const stagesLoading = ref(false)

const courses = ref<AdminCourse[]>([])
const coursesTotal = ref(0)
const coursesLoading = ref(false)

async function loadOptions(): Promise<void> {
  optionsLoading.value = true
  try {
    contentOptions.value = await fetchContentOptions()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    optionsLoading.value = false
  }
}

async function loadDirections(): Promise<void> {
  directionsLoading.value = true
  try {
    const result = await fetchDirections({
      page: 1,
      page_size: pageSize,
      keyword: directionFilters.keyword.trim() || undefined,
      status: directionFilters.status === 'all' ? undefined : directionFilters.status,
    })
    directions.value = result.items
    directionsTotal.value = result.meta.total
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    directionsLoading.value = false
  }
}

async function loadStages(): Promise<void> {
  stagesLoading.value = true
  try {
    const result = await fetchStages({
      page: 1,
      page_size: pageSize,
      keyword: stageFilters.keyword.trim() || undefined,
      status: stageFilters.status === 'all' ? undefined : stageFilters.status,
      direction_id: stageFilters.directionId || undefined,
    })
    stages.value = result.items
    stagesTotal.value = result.meta.total
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    stagesLoading.value = false
  }
}

async function loadCourses(): Promise<void> {
  coursesLoading.value = true
  try {
    const result = await fetchCourses({
      page: 1,
      page_size: pageSize,
      keyword: courseFilters.keyword.trim() || undefined,
      status: courseFilters.status === 'all' ? undefined : courseFilters.status,
      direction_id: courseFilters.directionId || undefined,
      stage_id: courseFilters.stageId || undefined,
      difficulty: courseFilters.difficulty === 'all' ? undefined : courseFilters.difficulty,
    })
    courses.value = result.items
    coursesTotal.value = result.meta.total
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    coursesLoading.value = false
  }
}

function loadCurrent(): void {
  if (activeTab.value === 'directions') void loadDirections()
  else if (activeTab.value === 'stages') void loadStages()
  else if (activeTab.value === 'courses') void loadCourses()
  else void loadRecommended()
}

function search(): void {
  loadCurrent()
}

watch(activeTab, () => {
  loadCurrent()
})

/* ---------------- 展示辅助 ---------------- */

function formatTime(value: string | null): string {
  if (!value) return '—'
  return new Date(value).toLocaleString('zh-CN', { hour12: false })
}

function statusLabel(status: string): string {
  if (status === 'draft') return '草稿'
  if (status === 'pending') return '待审核'
  if (status === 'approved') return '待上架'
  if (status === 'online') return '已上架'
  if (status === 'offline') return '已下架'
  return status || '—'
}

function statusTag(status: string): TagType {
  if (status === 'online') return 'success'
  if (status === 'approved') return 'primary'
  if (status === 'pending') return 'warning'
  if (status === 'offline') return 'danger'
  return 'info'
}

function difficultyLabel(difficulty: string): string {
  if (difficulty === 'basic') return '基础'
  if (difficulty === 'advanced') return '进阶'
  return difficulty || '—'
}

function stageLabel(stage: { name: string; direction_name: string }): string {
  return `${stage.direction_name} · ${stage.name}`
}

/* ---------------- 排序 ---------------- */

function filtersAllowMove(): boolean {
  if (activeTab.value === 'directions') {
    return !directionFilters.keyword.trim() && directionFilters.status === 'all'
  }
  if (activeTab.value === 'stages') {
    return !stageFilters.keyword.trim() && stageFilters.status === 'all'
  }
  if (activeTab.value === 'courses') {
    return !courseFilters.keyword.trim()
      && courseFilters.status === 'all'
      && courseFilters.difficulty === 'all'
  }
  return false
}

function directionIndex(row: AdminDirection): number {
  return directions.value.findIndex((item) => item.id === row.id)
}

function stageGroup(row: AdminStage): AdminStage[] {
  return stages.value.filter((item) => item.direction_id === row.direction_id)
}

function courseGroup(row: AdminCourse): AdminCourse[] {
  return courses.value.filter((item) => item.stage_id === row.stage_id)
}

function canMoveUp(row: AdminDirection | AdminStage | AdminCourse): boolean {
  if (!filtersAllowMove()) return false
  if (activeTab.value === 'directions') {
    return directionIndex(row as AdminDirection) > 0
  }
  if (activeTab.value === 'stages') {
    const group = stageGroup(row as AdminStage)
    return group.findIndex((item) => item.id === row.id) > 0
  }
  const group = courseGroup(row as AdminCourse)
  return group.findIndex((item) => item.id === row.id) > 0
}

function canMoveDown(row: AdminDirection | AdminStage | AdminCourse): boolean {
  if (!filtersAllowMove()) return false
  if (activeTab.value === 'directions') {
    const index = directionIndex(row as AdminDirection)
    return index >= 0 && index < directions.value.length - 1
  }
  if (activeTab.value === 'stages') {
    const group = stageGroup(row as AdminStage)
    const index = group.findIndex((item) => item.id === row.id)
    return index >= 0 && index < group.length - 1
  }
  const group = courseGroup(row as AdminCourse)
  const index = group.findIndex((item) => item.id === row.id)
  return index >= 0 && index < group.length - 1
}

async function moveDirection(row: AdminDirection, delta: number): Promise<void> {
  const index = directionIndex(row)
  const target = index + delta
  if (index < 0 || target < 0 || target >= directions.value.length) return
  const next = [...directions.value]
  ;[next[index], next[target]] = [next[target], next[index]]
  directions.value = next
  try {
    await orderDirections({
      items: next.map((item, i) => ({ id: item.id, sort_order: i + 1 })),
    })
    ElMessage.success('排序已保存')
    await loadDirections()
  } catch (error) {
    ElMessage.error(describeApiError(error))
    await loadDirections()
  }
}

async function moveStage(row: AdminStage, delta: number): Promise<void> {
  const group = [...stageGroup(row)]
  const index = group.findIndex((item) => item.id === row.id)
  const target = index + delta
  if (index < 0 || target < 0 || target >= group.length) return
  ;[group[index], group[target]] = [group[target], group[index]]
  try {
    await orderStages({
      items: group.map((item, i) => ({ id: item.id, sort_order: i + 1 })),
    })
    ElMessage.success('排序已保存')
    await loadStages()
  } catch (error) {
    ElMessage.error(describeApiError(error))
    await loadStages()
  }
}

async function moveCourse(row: AdminCourse, delta: number): Promise<void> {
  const group = [...courseGroup(row)]
  const index = group.findIndex((item) => item.id === row.id)
  const target = index + delta
  if (index < 0 || target < 0 || target >= group.length) return
  ;[group[index], group[target]] = [group[target], group[index]]
  try {
    await orderCourses({
      items: group.map((item, i) => ({ id: item.id, sort_order: i + 1 })),
    })
    ElMessage.success('排序已保存')
    await loadCourses()
  } catch (error) {
    ElMessage.error(describeApiError(error))
    await loadCourses()
  }
}

function moveRow(row: AdminDirection | AdminStage | AdminCourse, delta: number): void {
  if (activeTab.value === 'directions') {
    void moveDirection(row as AdminDirection, delta)
  } else if (activeTab.value === 'stages') {
    void moveStage(row as AdminStage, delta)
  } else if (activeTab.value === 'courses') {
    void moveCourse(row as AdminCourse, delta)
  }
}

/* ---------------- 新增 / 编辑 ---------------- */

const formKind = ref<FormKind>('directions')
const formMode = ref<'create' | 'edit'>('create')
const formVisible = ref(false)
const formSaving = ref(false)
const editingId = ref<string | null>(null)
const directionFormRef = ref<FormInstance>()
const stageFormRef = ref<FormInstance>()
const courseFormRef = ref<FormInstance>()

const directionForm = reactive({
  name: '',
  description: '',
  sortOrder: 0,
  updatedAt: null as string | null,
})
const stageForm = reactive({
  directionId: '',
  name: '',
  description: '',
  sortOrder: 0,
  updatedAt: null as string | null,
})
const courseForm = reactive({
  stageId: '',
  name: '',
  description: '',
  coverUrl: '',
  coverFileId: null as string | null,
  coverPreview: '',
  bilibiliUrl: '',
  bvid: '',
  durationSeconds: undefined as number | undefined,
  videoCount: 0,
  upName: '',
  difficulty: 'basic',
  tags: [] as string[],
  isRequired: true,
  sortOrder: 0,
  updatedAt: null as string | null,
})

const coverUploading = ref(false)
const bilibiliLoading = ref(false)
const coverDisplay = computed(() => courseForm.coverPreview || courseForm.coverUrl || '')
const editingRejectReason = ref<string | null>(null)

const directionRules: FormRules = {
  name: [
    { required: true, message: '请输入方向名称', trigger: 'blur' },
    { max: 100, message: '方向名称不能超过 100 字符', trigger: 'blur' },
  ],
}
const stageRules: FormRules = {
  directionId: [{ required: true, message: '请选择所属方向', trigger: 'change' }],
  name: [
    { required: true, message: '请输入阶段名称', trigger: 'blur' },
    { max: 100, message: '阶段名称不能超过 100 字符', trigger: 'blur' },
  ],
}
const courseRules: FormRules = {
  stageId: [{ required: true, message: '请选择所属阶段', trigger: 'change' }],
  name: [
    { required: true, message: '请输入课程名称', trigger: 'blur' },
    { max: 200, message: '课程名称不能超过 200 字符', trigger: 'blur' },
  ],
  bilibiliUrl: [
    { required: true, message: '请输入 B 站链接', trigger: 'blur' },
    { max: 500, message: 'B 站链接不能超过 500 字符', trigger: 'blur' },
  ],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }],
}

const formTitle = computed(() => {
  const label = formKind.value === 'directions' ? '方向' : formKind.value === 'stages' ? '阶段' : '课程'
  return `${formMode.value === 'create' ? '新增' : '编辑'}${label}`
})

function resetDirectionForm(): void {
  directionForm.name = ''
  directionForm.description = ''
  directionForm.sortOrder = 0
  directionForm.updatedAt = null
  nextTick(() => directionFormRef.value?.clearValidate())
}

function resetStageForm(): void {
  stageForm.directionId = stageFilters.directionId || directionOptions.value[0]?.id || ''
  stageForm.name = ''
  stageForm.description = ''
  stageForm.sortOrder = 0
  stageForm.updatedAt = null
  nextTick(() => stageFormRef.value?.clearValidate())
}

async function handleCoverUpload(uploadFileItem: UploadFile): Promise<void> {
  const raw = uploadFileItem.raw
  if (!raw) return
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(raw.type)) {
    ElMessage.warning('封面只支持 JPEG / PNG / WebP')
    return
  }
  if (raw.size > 5 * 1024 * 1024) {
    ElMessage.warning('封面不能超过 5MB')
    return
  }
  coverUploading.value = true
  try {
    const asset = await uploadFile('course_cover', raw)
    courseForm.coverFileId = asset.id
    courseForm.coverPreview = `/api/v1/course-covers/${asset.id}`
    ElMessage.success('封面已上传')
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    coverUploading.value = false
  }
}

function removeCover(): void {
  courseForm.coverFileId = null
  courseForm.coverPreview = ''
}

async function fetchBilibiliInfo(): Promise<void> {
  const url = courseForm.bilibiliUrl.trim()
  if (!url) {
    ElMessage.warning('请先填写 B 站链接')
    return
  }
  bilibiliLoading.value = true
  try {
    const data = await previewBilibiliCourse(url)
    const keptName = Boolean(courseForm.name.trim())
    const keptDescription = Boolean(courseForm.description.trim())
    const keptCover = Boolean(courseForm.coverFileId || courseForm.coverUrl.trim())

    courseForm.bilibiliUrl = data.bilibili_url
    courseForm.bvid = data.bvid || courseForm.bvid
    courseForm.upName = data.up_name || courseForm.upName
    courseForm.durationSeconds = data.duration_seconds ?? courseForm.durationSeconds
    courseForm.videoCount = data.video_count
    if (!keptName && data.name) {
      courseForm.name = data.name
    }
    if (!keptDescription && data.description) {
      courseForm.description = data.description
    }
    if (data.cover_file_id && !keptCover) {
      courseForm.coverFileId = data.cover_file_id
      courseForm.coverPreview =
        data.cover_image_url || `/api/v1/course-covers/${data.cover_file_id}`
      courseForm.coverUrl = ''
    } else if (data.cover_url && !keptCover) {
      courseForm.coverUrl = data.cover_url
    }

    const kept = [
      keptName ? '课程名称' : '',
      keptDescription ? '课程简介' : '',
      keptCover ? '封面' : '',
    ].filter(Boolean)
    ElMessage.success(
      kept.length
        ? `B 站信息已读取，保留了你已填写的${kept.join('、')}`
        : 'B 站信息已读取并填充',
    )
    const warnings = [...(data.warnings || [])]
    if (kept.length) {
      warnings.push(`${kept.join('、')}未被覆盖，如需更新请先清空对应字段`)
    }
    if (warnings.length) {
      ElMessage({
        type: 'warning',
        message: warnings.join('；'),
        duration: 6000,
        showClose: true,
      })
    }
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    bilibiliLoading.value = false
  }
}

function resetCourseForm(): void {
  courseForm.stageId = courseFilters.stageId || stageOptions.value[0]?.id || ''
  courseForm.name = ''
  courseForm.description = ''
  courseForm.coverUrl = ''
  courseForm.coverFileId = null
  courseForm.coverPreview = ''
  courseForm.bilibiliUrl = ''
  courseForm.bvid = ''
  courseForm.durationSeconds = undefined
  courseForm.videoCount = 0
  courseForm.upName = ''
  courseForm.difficulty = 'basic'
  courseForm.tags = []
  courseForm.isRequired = true
  courseForm.sortOrder = 0
  courseForm.updatedAt = null
  nextTick(() => courseFormRef.value?.clearValidate())
}

function openCreate(): void {
  if (activeTab.value === 'recommended') {
    openAddRecommended()
    return
  }
  formKind.value = activeTab.value as FormKind
  formMode.value = 'create'
  editingId.value = null
  editingRejectReason.value = null
  if (formKind.value === 'directions') resetDirectionForm()
  else if (formKind.value === 'stages') resetStageForm()
  else resetCourseForm()
  formVisible.value = true
}

function openEditDirection(row: AdminDirection): void {
  formKind.value = 'directions'
  formMode.value = 'edit'
  editingId.value = row.id
  directionForm.name = row.name
  directionForm.description = row.description || ''
  directionForm.sortOrder = row.sort_order
  directionForm.updatedAt = row.updated_at
  editingRejectReason.value = row.reject_reason
  formVisible.value = true
  nextTick(() => directionFormRef.value?.clearValidate())
}

function openEditStage(row: AdminStage): void {
  formKind.value = 'stages'
  formMode.value = 'edit'
  editingId.value = row.id
  stageForm.directionId = row.direction_id
  stageForm.name = row.name
  stageForm.description = row.description || ''
  stageForm.sortOrder = row.sort_order
  stageForm.updatedAt = row.updated_at
  editingRejectReason.value = row.reject_reason
  formVisible.value = true
  nextTick(() => stageFormRef.value?.clearValidate())
}

function openEditCourse(row: AdminCourse): void {
  formKind.value = 'courses'
  formMode.value = 'edit'
  editingId.value = row.id
  courseForm.stageId = row.stage_id
  courseForm.name = row.name
  courseForm.description = row.description || ''
  courseForm.coverUrl = row.cover_url || ''
  courseForm.coverFileId = row.cover_file_id
  courseForm.coverPreview = row.cover_file_id ? (row.cover_image_url || '') : ''
  courseForm.bilibiliUrl = row.bilibili_url
  courseForm.bvid = row.bvid || ''
  courseForm.durationSeconds = row.duration_seconds ?? undefined
  courseForm.videoCount = row.video_count
  courseForm.upName = row.up_name || ''
  courseForm.difficulty = row.difficulty
  courseForm.tags = row.tags ? [...row.tags] : []
  courseForm.isRequired = row.is_required
  courseForm.sortOrder = row.sort_order
  courseForm.updatedAt = row.updated_at
  editingRejectReason.value = row.reject_reason
  formVisible.value = true
  nextTick(() => courseFormRef.value?.clearValidate())
}

async function refreshAfterMutation(): Promise<void> {
  await loadOptions()
  loadCurrent()
}

async function submitDirection(): Promise<void> {
  const valid = await directionFormRef.value?.validate().catch(() => false)
  if (!valid) return
  formSaving.value = true
  try {
    const payload = {
      name: directionForm.name.trim(),
      description: directionForm.description.trim() || null,
      sort_order: directionForm.sortOrder,
      updated_at: formMode.value === 'edit' ? directionForm.updatedAt || undefined : undefined,
    }
    if (formMode.value === 'create') {
      await createDirection(payload)
      ElMessage.success('方向已保存为草稿')
    } else if (editingId.value) {
      const saved = await updateDirection(editingId.value, payload)
      ElMessage.success(saved.status === 'draft' ? '方向已更新，需重新提交审核' : '方向已更新')
    }
    formVisible.value = false
    await refreshAfterMutation()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    formSaving.value = false
  }
}

async function submitStage(): Promise<void> {
  const valid = await stageFormRef.value?.validate().catch(() => false)
  if (!valid) return
  formSaving.value = true
  try {
    const payload = {
      direction_id: stageForm.directionId,
      name: stageForm.name.trim(),
      description: stageForm.description.trim() || null,
      sort_order: stageForm.sortOrder,
      updated_at: formMode.value === 'edit' ? stageForm.updatedAt || undefined : undefined,
    }
    if (formMode.value === 'create') {
      await createStage(payload)
      ElMessage.success('阶段已保存为草稿')
    } else if (editingId.value) {
      const saved = await updateStage(editingId.value, payload)
      ElMessage.success(saved.status === 'draft' ? '阶段已更新，需重新提交审核' : '阶段已更新')
    }
    formVisible.value = false
    await refreshAfterMutation()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    formSaving.value = false
  }
}

async function submitCourse(): Promise<void> {
  const valid = await courseFormRef.value?.validate().catch(() => false)
  if (!valid) return
  if (courseForm.tags.length > 20) {
    ElMessage.warning('标签最多 20 个')
    return
  }
  if (courseForm.tags.some((tag) => tag.trim().length === 0 || tag.trim().length > 50)) {
    ElMessage.warning('标签不能为空且每个不超过 50 字符')
    return
  }
  formSaving.value = true
  try {
    const payload = {
      stage_id: courseForm.stageId,
      name: courseForm.name.trim(),
      description: courseForm.description.trim() || null,
      cover_url: courseForm.coverUrl.trim() || null,
      cover_file_id: courseForm.coverFileId,
      bilibili_url: courseForm.bilibiliUrl.trim(),
      bvid: courseForm.bvid.trim() || null,
      duration_seconds: courseForm.durationSeconds ?? null,
      video_count: courseForm.videoCount ?? 0,
      up_name: courseForm.upName.trim() || null,
      difficulty: courseForm.difficulty,
      tags: courseForm.tags.length ? courseForm.tags.map((tag) => tag.trim()) : null,
      is_required: courseForm.isRequired,
      sort_order: courseForm.sortOrder,
      updated_at: formMode.value === 'edit' ? courseForm.updatedAt || undefined : undefined,
    }
    if (formMode.value === 'create') {
      await createCourse(payload)
      ElMessage.success('课程已保存为草稿')
    } else if (editingId.value) {
      const saved = await updateCourse(editingId.value, payload)
      ElMessage.success(saved.status === 'draft' ? '课程已更新，需重新提交审核' : '课程已更新')
    }
    formVisible.value = false
    await refreshAfterMutation()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    formSaving.value = false
  }
}

function submitForm(): void {
  if (formKind.value === 'directions') void submitDirection()
  else if (formKind.value === 'stages') void submitStage()
  else void submitCourse()
}

/* ---------------- 详情 ---------------- */

const detailVisible = ref(false)
const detailLoading = ref(false)
const detailKind = ref<FormKind>('directions')
const directionDetail = ref<AdminDirection | null>(null)
const stageDetail = ref<AdminStage | null>(null)
const courseDetail = ref<AdminCourse | null>(null)

const detailTitle = computed(() => {
  if (detailKind.value === 'directions') return '方向详情'
  if (detailKind.value === 'stages') return '阶段详情'
  return '课程详情'
})

async function openDetail(row: AdminDirection | AdminStage | AdminCourse, kind: FormKind): Promise<void> {
  detailKind.value = kind
  detailVisible.value = true
  detailLoading.value = true
  directionDetail.value = null
  stageDetail.value = null
  courseDetail.value = null
  try {
    if (kind === 'directions') {
      directionDetail.value = await fetchDirectionDetail(row.id)
    } else if (kind === 'stages') {
      stageDetail.value = await fetchStageDetail(row.id)
    } else {
      courseDetail.value = await fetchCourseDetail(row.id)
    }
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    detailLoading.value = false
  }
}

/* ---------------- 审核 / 下架 ---------------- */

async function submitForReview(row: AdminDirection | AdminStage | AdminCourse, kind: FormKind): Promise<void> {
  try {
    await ElMessageBox.confirm('提交后进入待审核，审核前不可上架。', '提交审核？', {
      confirmButtonText: '提交审核',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    if (kind === 'directions') await submitDirectionReview(row.id)
    else if (kind === 'stages') await submitStageReview(row.id)
    else await submitCourseReview(row.id)
    ElMessage.success('已提交审核')
    await refreshAfterMutation()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

const reviewVisible = ref(false)
const reviewSaving = ref(false)
const reviewTarget = ref<{ id: string; kind: FormKind; title: string; coverUrl: string | null } | null>(null)
const reviewForm = reactive<{ decision: 'approve' | 'reject'; reason: string }>({
  decision: 'approve',
  reason: '',
})

function openReview(row: AdminDirection | AdminStage | AdminCourse, kind: FormKind): void {
  reviewTarget.value = {
    id: row.id,
    kind,
    title: row.name,
    coverUrl: kind === 'courses'
      ? (row as AdminCourse).cover_image_url || (row as AdminCourse).cover_url
      : null,
  }
  reviewForm.decision = 'approve'
  reviewForm.reason = ''
  reviewVisible.value = true
}

async function submitReviewDecision(): Promise<void> {
  if (!reviewTarget.value) return
  if (reviewForm.decision === 'reject' && !reviewForm.reason.trim()) {
    ElMessage.warning('驳回时必须填写原因')
    return
  }
  reviewSaving.value = true
  try {
    const payload: ContentReviewPayload = {
      decision: reviewForm.decision,
      reason: reviewForm.decision === 'reject' ? reviewForm.reason.trim() : undefined,
    }
    if (reviewTarget.value.kind === 'directions') {
      await reviewDirection(reviewTarget.value.id, payload)
    } else if (reviewTarget.value.kind === 'stages') {
      await reviewStage(reviewTarget.value.id, payload)
    } else {
      await reviewCourse(reviewTarget.value.id, payload)
    }
    ElMessage.success(reviewForm.decision === 'approve' ? '审核通过，等待内容运营上架' : '已驳回，内容回到草稿')
    reviewVisible.value = false
    await refreshAfterMutation()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    reviewSaving.value = false
  }
}

async function publish(row: AdminDirection | AdminStage | AdminCourse, kind: FormKind): Promise<void> {
  try {
    await ElMessageBox.confirm('上架后学员端即可访问该内容。', '确认上架？', {
      confirmButtonText: '上架',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    if (kind === 'directions') await publishDirection(row.id)
    else if (kind === 'stages') await publishStage(row.id)
    else await publishCourse(row.id)
    ElMessage.success('已上架')
    await refreshAfterMutation()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

async function offline(row: AdminDirection | AdminStage | AdminCourse, kind: FormKind): Promise<void> {
  try {
    await ElMessageBox.confirm('下架后学员端不再可见，历史学习记录保留。', '确认下架？', {
      confirmButtonText: '下架',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    if (kind === 'directions') await offlineDirection(row.id)
    else if (kind === 'stages') await offlineStage(row.id)
    else await offlineCourse(row.id)
    ElMessage.success('已下架')
    await refreshAfterMutation()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

/* ---------------- 首页推荐 ---------------- */

const recommendedIds = ref<string[]>([])
const recommendedLoading = ref(false)
const recommendedSaving = ref(false)
const recommendedAddVisible = ref(false)
const recommendedAddSelection = ref<string[]>([])
const recommendedDragIndex = ref<number | null>(null)
const recommendedOverIndex = ref<number | null>(null)

const recommendedRows = computed(() => {
  const rows: ContentOptions['courses'] = []
  for (const id of recommendedIds.value) {
    const course = courseMap.value.get(id)
    if (course) rows.push(course)
  }
  return rows
})
const addableCourses = computed(() =>
  contentOptions.value.courses.filter(
    (course) => course.status === 'online' && !recommendedIds.value.includes(course.id),
  ),
)

async function loadRecommended(): Promise<void> {
  recommendedLoading.value = true
  try {
    const result = await fetchRecommendedCourses()
    recommendedIds.value = result.course_ids
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    recommendedLoading.value = false
  }
}

function openAddRecommended(): void {
  recommendedAddSelection.value = []
  recommendedAddVisible.value = true
}

function confirmAddRecommended(): void {
  if (!recommendedAddSelection.value.length) {
    ElMessage.warning('请选择要推荐的课程')
    return
  }
  const next = [...recommendedIds.value]
  for (const id of recommendedAddSelection.value) {
    if (!next.includes(id)) next.push(id)
  }
  if (next.length > 20) {
    ElMessage.warning('首页推荐最多 20 门课程')
    return
  }
  recommendedIds.value = next
  recommendedAddVisible.value = false
}

function moveRecommended(index: number, delta: number): void {
  const target = index + delta
  if (target < 0 || target >= recommendedIds.value.length) return
  const next = [...recommendedIds.value]
  ;[next[index], next[target]] = [next[target], next[index]]
  recommendedIds.value = next
}

function moveRecommendedTo(from: number, to: number): void {
  const length = recommendedIds.value.length
  if (from === to || from < 0 || from >= length || to < 0) return
  const next = [...recommendedIds.value]
  const [moved] = next.splice(from, 1)
  next.splice(Math.min(to, next.length), 0, moved)
  recommendedIds.value = next
}

function pinRecommended(index: number): void {
  if (index <= 0) return
  const next = [...recommendedIds.value]
  const [pinned] = next.splice(index, 1)
  next.unshift(pinned)
  recommendedIds.value = next
}

function startRecommendedDrag(index: number, event: DragEvent): void {
  recommendedDragIndex.value = index
  if (event.dataTransfer) {
    event.dataTransfer.effectAllowed = 'move'
    event.dataTransfer.setData('text/plain', String(index))
  }
}

function recommendedRowFromEvent(event: DragEvent): HTMLTableRowElement | null {
  const target = event.target as HTMLElement | null
  const row = target?.closest('tr')
  if (!row || !row.closest('tbody')) return null
  return row as HTMLTableRowElement
}

function recommendedRowIndex(event: DragEvent): number | null {
  const row = recommendedRowFromEvent(event)
  if (!row) return null
  const rows = Array.from(row.closest('tbody')?.children || []).filter(
    (item) => item.tagName === 'TR',
  )
  const index = rows.indexOf(row)
  return index >= 0 ? index : null
}

function onRecommendedDragOver(event: DragEvent): void {
  if (recommendedDragIndex.value === null) return
  recommendedOverIndex.value = recommendedRowIndex(event)
}

function onRecommendedDragLeave(event: DragEvent): void {
  const current = event.currentTarget as HTMLElement | null
  const related = event.relatedTarget as Node | null
  if (current && related && current.contains(related)) return
  recommendedOverIndex.value = null
}

function endRecommendedDrag(): void {
  recommendedDragIndex.value = null
  recommendedOverIndex.value = null
}

function dropRecommended(event: DragEvent): void {
  event.preventDefault()
  const from = recommendedDragIndex.value
  const row = recommendedRowFromEvent(event)
  if (from === null || from < 0 || !row) {
    endRecommendedDrag()
    return
  }
  const rows = Array.from(row.closest('tbody')?.children || []).filter(
    (item) => item.tagName === 'TR',
  )
  const overIndex = rows.indexOf(row)
  if (overIndex < 0) {
    endRecommendedDrag()
    return
  }
  const rect = row.getBoundingClientRect()
  let target = overIndex + (event.clientY > rect.top + rect.height / 2 ? 1 : 0)
  if (from < target) {
    target -= 1
  }
  moveRecommendedTo(from, target)
  endRecommendedDrag()
}

function recommendedRowClass({ rowIndex }: { rowIndex: number }): string {
  return rowIndex === recommendedOverIndex.value ? 'is-drag-over' : ''
}

function removeRecommended(index: number): void {
  recommendedIds.value.splice(index, 1)
}

async function saveRecommended(): Promise<void> {
  if (recommendedIds.value.length > 20) {
    ElMessage.warning('首页推荐最多 20 门课程')
    return
  }
  recommendedSaving.value = true
  try {
    const result = await updateRecommendedCourses(recommendedIds.value)
    recommendedIds.value = result.course_ids
    ElMessage.success('首页推荐已保存')
    await Promise.all([loadOptions(), loadCourses(), loadRecommended()])
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    recommendedSaving.value = false
  }
}

/* ---------------- Excel 导入 ---------------- */

const importVisible = ref(false)

function onCoursesImported(): void {
  void refreshAfterMutation()
}

/* ---------------- 生命周期 ---------------- */

const newLabel = computed(() => {
  if (activeTab.value === 'directions') return '新增方向'
  if (activeTab.value === 'stages') return '新增阶段'
  if (activeTab.value === 'courses') return '新增课程'
  return '添加推荐'
})

onMounted(() => {
  void loadOptions()
  if (activeTab.value === 'stages') {
    void loadStages()
  } else if (activeTab.value === 'courses') {
    void loadCourses()
  } else if (activeTab.value === 'recommended') {
    void loadRecommended()
  } else {
    void loadDirections()
  }
})
</script>

<template>
  <div class="admin-page">
    <AdminPageHeader title="内容管理">
      <template #actions>
        <template v-if="isContentOperator">
          <el-button :icon="Upload" @click="importVisible = true">Excel 导入课程</el-button>
          <el-button
            v-if="activeTab === 'recommended'"
            type="primary"
            :loading="recommendedSaving"
            @click="saveRecommended"
          >
            保存推荐
          </el-button>
          <el-button type="primary" :icon="Plus" @click="openCreate">
            {{ newLabel }}
          </el-button>
        </template>
        <el-tag v-else effect="plain">审核模式 · 可编辑 / 审核 / 紧急下架，不能上架</el-tag>
      </template>
    </AdminPageHeader>

    <div class="admin-tabs-row">
      <el-tabs v-model="activeTab">
        <el-tab-pane v-for="tab in tabs" :key="tab.key" :label="tab.label" :name="tab.key" />
      </el-tabs>
      <span class="admin-tabs-hint">{{ optionsHint }}</span>
    </div>

    <AdminToolbar v-if="activeTab !== 'recommended'">
      <template #left>
        <el-input
          v-model="activeKeyword"
          :prefix-icon="Search"
          placeholder="搜索名称或所属方向"
          clearable
          style="width: 280px"
          @keyup.enter="search"
          @clear="search"
        />
      </template>
      <template #right>
        <el-select
          v-if="activeTab === 'stages'"
          v-model="stageFilters.directionId"
          style="width: 160px"
          clearable
          placeholder="全部方向"
          @change="search"
        >
          <el-option
            v-for="direction in directionOptions"
            :key="direction.id"
            :label="direction.name"
            :value="direction.id"
          />
        </el-select>
        <template v-if="activeTab === 'courses'">
          <el-select
            v-model="courseFilters.directionId"
            style="width: 150px"
            clearable
            placeholder="全部方向"
            @change="search"
          >
            <el-option
              v-for="direction in directionOptions"
              :key="direction.id"
              :label="direction.name"
              :value="direction.id"
            />
          </el-select>
          <el-select
            v-model="courseFilters.stageId"
            style="width: 170px"
            clearable
            placeholder="全部阶段"
            @change="search"
          >
            <el-option
              v-for="stage in stageOptions"
              :key="stage.id"
              :label="`#${stage.id} ${stageLabel(stage)}`"
              :value="stage.id"
            />
          </el-select>
          <el-select v-model="courseFilters.difficulty" style="width: 120px" @change="search">
            <el-option label="全部难度" value="all" />
            <el-option label="基础" value="basic" />
            <el-option label="进阶" value="advanced" />
          </el-select>
        </template>
        <el-select v-model="activeStatus" style="width: 130px" @change="search">
          <el-option label="全部状态" value="all" />
          <el-option label="草稿" value="draft" />
          <el-option label="待审核" value="pending" />
          <el-option label="待上架" value="approved" />
          <el-option label="已上架" value="online" />
          <el-option label="已下架" value="offline" />
        </el-select>
        <el-button :icon="Search" @click="search">搜索</el-button>
      </template>
    </AdminToolbar>

    <AdminToolbar v-else>
      <template #left>
        <span class="muted">首页推荐最多 20 门已上架课程，拖动右侧序号或使用按钮调整顺序，调整后点「保存推荐」生效。</span>
      </template>
      <template #right>
        <el-button v-if="isContentOperator" :icon="Plus" @click="openAddRecommended">
          添加推荐
        </el-button>
        <span v-else class="muted">仅内容运营可调整推荐</span>
      </template>
    </AdminToolbar>

    <section v-if="activeTab === 'directions'" class="surface-card admin-log-card">
      <el-table v-loading="directionsLoading" :data="directions" class="admin-log-table">
        <el-table-column label="方向" min-width="260">
          <template #default="{ row }">
            <div class="content-title">{{ row.name }}</div>
            <div class="content-sub">{{ row.description || '暂无简介' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="阶段数" width="90">
          <template #default="{ row }">{{ row.stage_count }}</template>
        </el-table-column>
        <el-table-column label="课程数" width="90">
          <template #default="{ row }">{{ row.course_count }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTag(row.status)" effect="light">
              {{ statusLabel(row.status) }}
            </el-tag>
            <el-tooltip v-if="row.reject_reason" :content="row.reject_reason" placement="top">
              <span class="reject-hint">已驳回</span>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column label="排序" width="120">
          <template #default="{ row }">
            <div class="sort-cell">
              <span class="mono">{{ row.sort_order }}</span>
              <el-button
                link
                :icon="ArrowUp"
                :disabled="!canMoveUp(row)"
                @click="moveRow(row, -1)"
              />
              <el-button
                link
                :icon="ArrowDown"
                :disabled="!canMoveDown(row)"
                @click="moveRow(row, 1)"
              />
            </div>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" min-width="160">
          <template #default="{ row }">{{ formatTime(row.updated_at) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="330" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row, 'directions')">查看</el-button>
            <el-button
              v-if="canEditContent"
              link
              type="primary"
              @click="openEditDirection(row)"
            >
              编辑
            </el-button>
            <el-button
              v-if="isContentOperator && (row.status === 'draft' || row.status === 'offline')"
              link
              type="warning"
              @click="submitForReview(row, 'directions')"
            >
              提交审核
            </el-button>
            <el-button
              v-if="isSuperAdmin && row.status === 'pending'"
              link
              type="success"
              @click="openReview(row, 'directions')"
            >
              审核
            </el-button>
            <el-button
              v-if="isContentOperator && row.status === 'approved'"
              link
              type="success"
              @click="publish(row, 'directions')"
            >
              上架
            </el-button>
            <el-button
              v-if="canEditContent && row.status === 'online'"
              link
              type="danger"
              @click="offline(row, 'directions')"
            >
              下架
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无方向" :image-size="64">
            <p class="content-empty">先新增方向，再创建阶段与课程。</p>
          </el-empty>
        </template>
      </el-table>
      <div class="admin-table-foot">
        <span>共 {{ directionsTotal }} 条 · 草稿 / 待审核 / 待上架 / 已上架 / 已下架</span>
      </div>
    </section>

    <section v-else-if="activeTab === 'stages'" class="surface-card admin-log-card">
      <el-table v-loading="stagesLoading" :data="stages" class="admin-log-table">
        <el-table-column label="阶段" min-width="240">
          <template #default="{ row }">
            <div class="content-title">{{ row.name }}</div>
            <div class="content-sub">ID {{ row.id }} · {{ row.description || '暂无简介' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="所属方向" width="170">
          <template #default="{ row }">{{ row.direction_name }}</template>
        </el-table-column>
        <el-table-column label="课程数" width="90">
          <template #default="{ row }">{{ row.course_count }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTag(row.status)" effect="light">
              {{ statusLabel(row.status) }}
            </el-tag>
            <el-tooltip v-if="row.reject_reason" :content="row.reject_reason" placement="top">
              <span class="reject-hint">已驳回</span>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column label="排序" width="120">
          <template #default="{ row }">
            <div class="sort-cell">
              <span class="mono">{{ row.sort_order }}</span>
              <template v-if="isContentOperator">
                <el-button link :icon="ArrowUp" :disabled="!canMoveUp(row)" @click="moveRow(row, -1)" />
                <el-button link :icon="ArrowDown" :disabled="!canMoveDown(row)" @click="moveRow(row, 1)" />
              </template>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" min-width="160">
          <template #default="{ row }">{{ formatTime(row.updated_at) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="330" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row, 'stages')">查看</el-button>
            <el-button
              v-if="canEditContent"
              link
              type="primary"
              @click="openEditStage(row)"
            >
              编辑
            </el-button>
            <el-button
              v-if="isContentOperator && (row.status === 'draft' || row.status === 'offline')"
              link
              type="warning"
              @click="submitForReview(row, 'stages')"
            >
              提交审核
            </el-button>
            <el-button
              v-if="isSuperAdmin && row.status === 'pending'"
              link
              type="success"
              @click="openReview(row, 'stages')"
            >
              审核
            </el-button>
            <el-button
              v-if="isContentOperator && row.status === 'approved'"
              link
              type="success"
              @click="publish(row, 'stages')"
            >
              上架
            </el-button>
            <el-button
              v-if="canEditContent && row.status === 'online'"
              link
              type="danger"
              @click="offline(row, 'stages')"
            >
              下架
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无阶段" :image-size="64">
            <p class="content-empty">阶段必须归属一个方向，请先创建方向。</p>
          </el-empty>
        </template>
      </el-table>
      <div class="admin-table-foot">
        <span>共 {{ stagesTotal }} 条 · 阶段在所属方向内排序；超管审核，内容运营上架 / 下架</span>
      </div>
    </section>

    <section v-else-if="activeTab === 'courses'" class="surface-card admin-log-card">
      <el-table v-loading="coursesLoading" :data="courses" class="admin-log-table">
        <el-table-column label="课程" min-width="280">
          <template #default="{ row }">
            <div class="course-cell">
              <CourseCover
                class="course-thumb"
                :src="row.cover_image_url || row.cover_url"
                :alt="row.name"
                :fallback-text="row.name.slice(0, 1)"
              />
              <div class="course-cell-copy">
                <div class="content-title">{{ row.name }}</div>
                <div class="content-sub">
                  ID {{ row.id }} · {{ row.up_name || 'UP 主未填写' }} · {{ row.video_count }} P
                </div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="所属阶段" min-width="190">
          <template #default="{ row }">
            <div class="content-main">{{ row.stage_name }}</div>
            <div class="content-sub">{{ row.direction_name }}</div>
          </template>
        </el-table-column>
        <el-table-column label="难度" width="90">
          <template #default="{ row }">
            <div>{{ difficultyLabel(row.difficulty) }}</div>
            <div class="content-sub">{{ row.is_required ? '必修' : '选修' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="推荐" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.is_recommended" size="small" type="primary" effect="light">推荐</el-tag>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTag(row.status)" effect="light">
              {{ statusLabel(row.status) }}
            </el-tag>
            <el-tooltip v-if="row.reject_reason" :content="row.reject_reason" placement="top">
              <span class="reject-hint">已驳回</span>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column label="排序" width="120">
          <template #default="{ row }">
            <div class="sort-cell">
              <span class="mono">{{ row.sort_order }}</span>
              <template v-if="isContentOperator">
                <el-button link :icon="ArrowUp" :disabled="!canMoveUp(row)" @click="moveRow(row, -1)" />
                <el-button link :icon="ArrowDown" :disabled="!canMoveDown(row)" @click="moveRow(row, 1)" />
              </template>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" min-width="160">
          <template #default="{ row }">{{ formatTime(row.updated_at) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="330" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row, 'courses')">查看</el-button>
            <el-button
              v-if="canEditContent"
              link
              type="primary"
              @click="openEditCourse(row)"
            >
              编辑
            </el-button>
            <el-button
              v-if="isContentOperator && (row.status === 'draft' || row.status === 'offline')"
              link
              type="warning"
              @click="submitForReview(row, 'courses')"
            >
              提交审核
            </el-button>
            <el-button
              v-if="isSuperAdmin && row.status === 'pending'"
              link
              type="success"
              @click="openReview(row, 'courses')"
            >
              审核
            </el-button>
            <el-button
              v-if="isContentOperator && row.status === 'approved'"
              link
              type="success"
              @click="publish(row, 'courses')"
            >
              上架
            </el-button>
            <el-button
              v-if="canEditContent && row.status === 'online'"
              link
              type="danger"
              @click="offline(row, 'courses')"
            >
              下架
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无课程" :image-size="64">
            <p class="content-empty">课程必须归属一个阶段；也可以使用 Excel 批量导入。</p>
          </el-empty>
        </template>
      </el-table>
      <div class="admin-table-foot">
        <span>共 {{ coursesTotal }} 条 · 课程在所属阶段内排序；超管审核，内容运营上架 / 下架</span>
      </div>
    </section>

    <section v-else class="surface-card admin-log-card">
      <div
        class="recommend-table-wrap"
        @dragover.prevent="onRecommendedDragOver"
        @dragleave="onRecommendedDragLeave"
        @drop="dropRecommended"
      >
      <el-table
        v-loading="recommendedLoading"
        :data="recommendedRows"
        :row-class-name="recommendedRowClass"
        class="admin-log-table"
      >
        <el-table-column label="封面" width="100">
          <template #default="{ row }">
            <div class="recommend-cover">
              <CourseCover
                :src="row.cover_image_url"
                :alt="row.name"
                :fallback-text="row.name.slice(0, 1)"
              />
            </div>
          </template>
        </el-table-column>
        <el-table-column label="课程" min-width="260">
          <template #default="{ row }">
            <div class="content-title">{{ row.name }}</div>
            <div class="content-sub">{{ row.direction_name }} · {{ row.stage_name }}</div>
          </template>
        </el-table-column>
        <el-table-column label="所属阶段" min-width="200">
          <template #default="{ row }">
            <div class="content-main">{{ row.stage_name }}</div>
            <div class="content-sub">{{ row.direction_name }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" type="success" effect="light">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="顺序" width="90">
          <template #default="{ $index }">
            <span
              v-if="isContentOperator"
              class="order-number"
              draggable="true"
              title="拖动调整顺序"
              @dragstart="startRecommendedDrag($index, $event)"
              @dragend="endRecommendedDrag"
            >
              {{ $index + 1 }}
            </span>
            <span v-else class="mono">{{ $index + 1 }}</span>
          </template>
        </el-table-column>
        <el-table-column v-if="isContentOperator" label="操作" width="300">
          <template #default="{ $index }">
            <el-button link type="primary" :disabled="$index === 0" @click="pinRecommended($index)">
              置顶
            </el-button>
            <el-button link :disabled="$index === 0" @click="moveRecommended($index, -1)">上移</el-button>
            <el-button
              link
              :disabled="$index === recommendedRows.length - 1"
              @click="moveRecommended($index, 1)"
            >
              下移
            </el-button>
            <el-button link type="danger" @click="removeRecommended($index)">移除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无首页推荐" :image-size="64">
            <p class="content-empty">从已上架课程中选择最多 20 门，保存后学员端首页展示。</p>
          </el-empty>
        </template>
      </el-table>
      </div>
      <div class="admin-table-foot">
        <span>共 {{ recommendedIds.length }} 门 · 拖动序号或置顶后点击「保存推荐」生效</span>
      </div>
    </section>

    <div class="admin-footer-note">
      <el-icon><InfoFilled /></el-icon>
      <span>内容采用草稿 / 待审核 / 已上架 / 已下架四态；只下架、不物理删除，历史学习记录保留。</span>
    </div>

    <el-dialog
      v-model="formVisible"
      :title="formTitle"
      width="720px"
      :close-on-click-modal="false"
      @closed="formKind === 'directions' ? resetDirectionForm() : formKind === 'stages' ? resetStageForm() : resetCourseForm()"
    >
      <el-alert
        v-if="editingRejectReason"
        class="reject-alert"
        type="error"
        :closable="false"
        :title="`驳回原因：${editingRejectReason}`"
      />
      <el-form
        v-if="formKind === 'directions'"
        ref="directionFormRef"
        :model="directionForm"
        :rules="directionRules"
        label-position="top"
      >
        <el-form-item label="方向名称" prop="name">
          <el-input v-model="directionForm.name" maxlength="100" placeholder="如 AI 全栈开发" />
        </el-form-item>
        <el-form-item label="方向简介">
          <el-input
            v-model="directionForm.description"
            type="textarea"
            :rows="4"
            maxlength="5000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="directionForm.sortOrder" :min="0" :max="9999" style="width: 180px" />
        </el-form-item>
      </el-form>

      <el-form
        v-else-if="formKind === 'stages'"
        ref="stageFormRef"
        :model="stageForm"
        :rules="stageRules"
        label-position="top"
      >
        <el-form-item label="所属方向" prop="directionId">
          <el-select v-model="stageForm.directionId" placeholder="请选择方向" style="width: 100%">
            <el-option
              v-for="direction in directionOptions"
              :key="direction.id"
              :label="direction.name"
              :value="direction.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="阶段名称" prop="name">
          <el-input v-model="stageForm.name" maxlength="100" placeholder="如 基础入门" />
        </el-form-item>
        <el-form-item label="阶段简介">
          <el-input
            v-model="stageForm.description"
            type="textarea"
            :rows="4"
            maxlength="5000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="stageForm.sortOrder" :min="0" :max="9999" style="width: 180px" />
        </el-form-item>
      </el-form>

      <el-form
        v-else
        ref="courseFormRef"
        :model="courseForm"
        :rules="courseRules"
        label-position="top"
      >
        <div class="form-grid-2">
          <el-form-item label="所属阶段" prop="stageId">
            <el-select v-model="courseForm.stageId" filterable placeholder="请选择阶段" style="width: 100%">
              <el-option
                v-for="stage in stageOptions"
                :key="stage.id"
                :label="`#${stage.id} ${stageLabel(stage)}`"
                :value="stage.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="课程名称" prop="name">
            <el-input v-model="courseForm.name" maxlength="200" placeholder="请输入课程名称" />
          </el-form-item>
        </div>
        <el-form-item label="课程简介">
          <el-input
            v-model="courseForm.description"
            type="textarea"
            :rows="3"
            maxlength="5000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="B 站链接" prop="bilibiliUrl">
          <div class="bilibili-link-field">
            <el-input
              v-model="courseForm.bilibiliUrl"
              maxlength="500"
              placeholder="https://www.bilibili.com/video/BV... 或 b23.tv 短链"
              @keyup.enter="fetchBilibiliInfo"
            />
            <el-button
              :loading="bilibiliLoading"
              :disabled="bilibiliLoading || !courseForm.bilibiliUrl.trim()"
              @click="fetchBilibiliInfo"
            >
              读取 B 站信息
            </el-button>
          </div>
          <span class="bilibili-link-hint">
            自动填充名称、简介、UP 主、封面、总时长、P 数；所属阶段、难度、是否必修、排序、标签仍需手动确认。
          </span>
        </el-form-item>
        <div class="form-grid-2">
          <el-form-item label="BV 号">
            <el-input v-model="courseForm.bvid" maxlength="32" placeholder="选填" />
          </el-form-item>
          <el-form-item label="UP 主">
            <el-input v-model="courseForm.upName" maxlength="100" placeholder="选填" />
          </el-form-item>
        </div>
        <div class="form-grid-2">
          <el-form-item label="课程封面">
            <div class="cover-editor">
              <CourseCover
                v-if="coverDisplay"
                class="cover-preview"
                :src="coverDisplay"
                alt="课程封面"
                fallback-text="封面"
              />
              <div v-else class="cover-preview-fallback">暂无封面</div>
              <div class="cover-controls">
                <el-upload
                  :show-file-list="false"
                  :auto-upload="false"
                  accept="image/jpeg,image/png,image/webp"
                  :on-change="handleCoverUpload"
                >
                  <el-button :icon="Upload" :loading="coverUploading">上传封面</el-button>
                </el-upload>
                <el-button v-if="courseForm.coverFileId" text type="danger" @click="removeCover">
                  移除上传
                </el-button>
              </div>
              <el-input
                v-model="courseForm.coverUrl"
                maxlength="500"
                placeholder="或填写 B 站封面外链"
              />
              <span class="cover-hint">上传封面优先；未上传时使用 B 站外链。</span>
            </div>
          </el-form-item>
          <el-form-item label="难度" prop="difficulty">
            <el-select v-model="courseForm.difficulty" style="width: 100%">
              <el-option label="基础" value="basic" />
              <el-option label="进阶" value="advanced" />
            </el-select>
          </el-form-item>
        </div>
        <div class="form-grid-2">
          <el-form-item label="总时长（秒）">
            <el-input-number v-model="courseForm.durationSeconds" :min="0" style="width: 100%" />
          </el-form-item>
          <el-form-item label="P 数">
            <el-input-number v-model="courseForm.videoCount" :min="0" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="标签">
          <el-select
            v-model="courseForm.tags"
            multiple
            filterable
            allow-create
            default-first-option
            placeholder="输入后回车添加，最多 20 个"
            style="width: 100%"
          />
        </el-form-item>
        <div class="form-grid-2">
          <el-form-item label="是否必修">
            <el-switch v-model="courseForm.isRequired" active-text="必修" inactive-text="选修" />
          </el-form-item>
          <el-form-item label="排序">
            <el-input-number v-model="courseForm.sortOrder" :min="0" :max="9999" style="width: 180px" />
          </el-form-item>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="formSaving" @click="submitForm">保存草稿</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" :title="detailTitle" size="680px" destroy-on-close>
      <div v-loading="detailLoading" class="content-detail">
        <template v-if="detailKind === 'directions' && directionDetail">
          <div class="detail-head">
            <el-tag :type="statusTag(directionDetail.status)" effect="light">
              {{ statusLabel(directionDetail.status) }}
            </el-tag>
            <span class="muted">排序 {{ directionDetail.sort_order }}</span>
          </div>
          <h3>{{ directionDetail.name }}</h3>
          <p class="detail-text">{{ directionDetail.description || '暂无简介' }}</p>
          <el-descriptions :column="2" border size="small" class="mt-16">
            <el-descriptions-item label="阶段数">{{ directionDetail.stage_count }}</el-descriptions-item>
            <el-descriptions-item label="课程数">{{ directionDetail.course_count }}</el-descriptions-item>
            <el-descriptions-item label="更新时间">{{ formatTime(directionDetail.updated_at) }}</el-descriptions-item>
            <el-descriptions-item label="审核时间">{{ formatTime(directionDetail.reviewed_at) }}</el-descriptions-item>
          </el-descriptions>
          <div v-if="directionDetail.reject_reason" class="detail-reject">
            驳回原因：{{ directionDetail.reject_reason }}
          </div>
        </template>

        <template v-else-if="detailKind === 'stages' && stageDetail">
          <div class="detail-head">
            <el-tag :type="statusTag(stageDetail.status)" effect="light">
              {{ statusLabel(stageDetail.status) }}
            </el-tag>
            <span class="muted">{{ stageDetail.direction_name }} · 排序 {{ stageDetail.sort_order }}</span>
          </div>
          <h3>{{ stageDetail.name }}</h3>
          <p class="detail-text">{{ stageDetail.description || '暂无简介' }}</p>
          <el-descriptions :column="2" border size="small" class="mt-16">
            <el-descriptions-item label="课程数">{{ stageDetail.course_count }}</el-descriptions-item>
            <el-descriptions-item label="更新时间">{{ formatTime(stageDetail.updated_at) }}</el-descriptions-item>
            <el-descriptions-item label="审核时间">{{ formatTime(stageDetail.reviewed_at) }}</el-descriptions-item>
          </el-descriptions>
          <div v-if="stageDetail.reject_reason" class="detail-reject">
            驳回原因：{{ stageDetail.reject_reason }}
          </div>
        </template>

        <template v-else-if="detailKind === 'courses' && courseDetail">
          <div class="detail-head">
            <el-tag :type="statusTag(courseDetail.status)" effect="light">
              {{ statusLabel(courseDetail.status) }}
            </el-tag>
            <el-tag effect="plain">{{ difficultyLabel(courseDetail.difficulty) }}</el-tag>
            <el-tag v-if="courseDetail.is_required" effect="plain">必修</el-tag>
            <el-tag v-if="courseDetail.is_recommended" type="primary" effect="light">首页推荐</el-tag>
          </div>
          <CourseCover
            v-if="courseDetail.cover_image_url || courseDetail.cover_url"
            class="detail-cover"
            :src="courseDetail.cover_image_url || courseDetail.cover_url"
            :alt="courseDetail.name"
            :fallback-text="courseDetail.name.slice(0, 1)"
          />
          <h3>{{ courseDetail.name }}</h3>
          <p class="detail-text">{{ courseDetail.description || '暂无简介' }}</p>
          <el-descriptions :column="2" border size="small" class="mt-16">
            <el-descriptions-item label="所属阶段">
              {{ courseDetail.direction_name }} · {{ courseDetail.stage_name }}
            </el-descriptions-item>
            <el-descriptions-item label="UP 主">{{ courseDetail.up_name || '—' }}</el-descriptions-item>
            <el-descriptions-item label="P 数">{{ courseDetail.video_count }}</el-descriptions-item>
            <el-descriptions-item label="总时长">
              {{ courseDetail.duration_seconds === null ? '—' : `${courseDetail.duration_seconds} 秒` }}
            </el-descriptions-item>
            <el-descriptions-item label="BV 号">{{ courseDetail.bvid || '—' }}</el-descriptions-item>
            <el-descriptions-item label="排序">{{ courseDetail.sort_order }}</el-descriptions-item>
            <el-descriptions-item label="更新时间">{{ formatTime(courseDetail.updated_at) }}</el-descriptions-item>
            <el-descriptions-item label="审核时间">{{ formatTime(courseDetail.reviewed_at) }}</el-descriptions-item>
          </el-descriptions>
          <div v-if="courseDetail.reject_reason" class="detail-reject">
            驳回原因：{{ courseDetail.reject_reason }}
          </div>
          <div class="detail-block">
            <h4>B 站链接</h4>
            <a :href="courseDetail.bilibili_url" target="_blank" rel="noopener">
              {{ courseDetail.bilibili_url }}
            </a>
          </div>
          <div class="detail-block">
            <h4>标签</h4>
            <div v-if="courseDetail.tags?.length" class="tag-list">
              <el-tag v-for="tag in courseDetail.tags" :key="tag" effect="plain">{{ tag }}</el-tag>
            </div>
            <p v-else class="detail-text">暂无标签</p>
          </div>
        </template>

        <el-empty v-else-if="!detailLoading" description="详情加载失败" :image-size="64" />
      </div>
    </el-drawer>

    <el-dialog v-model="reviewVisible" title="审核内容" width="520px" :close-on-click-modal="false">
      <p v-if="reviewTarget" class="review-title">{{ reviewTarget.title }}</p>
      <CourseCover
        v-if="reviewTarget?.coverUrl"
        class="review-cover"
        :src="reviewTarget.coverUrl"
        :alt="reviewTarget.title"
        fallback-text="封面"
      />
      <el-form label-position="top">
        <el-form-item label="审核结果">
          <el-radio-group v-model="reviewForm.decision">
            <el-radio value="approve">通过（待上架）</el-radio>
            <el-radio value="reject">驳回修改</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="reviewForm.decision === 'reject'" label="驳回原因">
          <el-input
            v-model="reviewForm.reason"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            placeholder="请说明需要修改的内容"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button
          :type="reviewForm.decision === 'approve' ? 'success' : 'danger'"
          :loading="reviewSaving"
          @click="submitReviewDecision"
        >
          {{ reviewForm.decision === 'approve' ? '通过（待上架）' : '确认驳回' }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="recommendedAddVisible" title="添加首页推荐" width="560px">
      <el-select
        v-model="recommendedAddSelection"
        multiple
        filterable
        placeholder="选择已上架课程"
        style="width: 100%"
      >
        <el-option
          v-for="course in addableCourses"
          :key="course.id"
          :label="`${course.name}（${course.direction_name} · ${course.stage_name}）`"
          :value="course.id"
        >
          <div class="add-course-option">
            <div class="add-course-cover">
              <CourseCover
                :src="course.cover_image_url"
                :alt="course.name"
                :fallback-text="course.name.slice(0, 1)"
              />
            </div>
            <span>{{ course.name }}（{{ course.direction_name }} · {{ course.stage_name }}）</span>
          </div>
        </el-option>
      </el-select>
      <p class="muted mt-12">最多 20 门；保存后在“首页推荐”列表中调整顺序。</p>
      <template #footer>
        <el-button @click="recommendedAddVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmAddRecommended">添加</el-button>
      </template>
    </el-dialog>

    <CourseImportDialog v-model="importVisible" @imported="onCoursesImported" />
  </div>
</template>

<style scoped>
.recommend-cover {
  width: 72px;
  height: 46px;
  overflow: hidden;
  border-radius: 8px;
  background: var(--surface-2);
}

.order-number {
  display: inline-grid;
  width: 28px;
  height: 28px;
  place-items: center;
  border-radius: 6px;
  color: var(--ink-2);
  font-variant-numeric: tabular-nums;
  cursor: grab;
  user-select: none;
  transition: color 160ms ease, background-color 160ms ease;
}

.order-number:hover {
  color: var(--brand);
  background: var(--brand-50);
}

.order-number:active {
  cursor: grabbing;
}

:deep(.admin-log-table tr.is-drag-over > td) {
  background: var(--brand-50) !important;
}

:deep(.admin-log-table tr.is-drag-over > td:first-child) {
  box-shadow: inset 3px 0 0 var(--brand);
}

.add-course-option {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.add-course-cover {
  width: 48px;
  height: 30px;
  flex: none;
  overflow: hidden;
  border-radius: 5px;
  background: var(--surface-2);
}

.add-course-option span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.content-title {
  color: var(--ink);
  font-size: 13px;
  font-weight: 600;
  line-height: 1.5;
}

.content-main {
  color: var(--ink);
  font-size: 12px;
}

.content-sub {
  margin-top: 3px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.5;
}

.content-empty {
  margin-top: 2px;
  color: var(--muted);
  font-size: 12px;
}

.sort-cell {
  display: flex;
  align-items: center;
  gap: 2px;
}

.sort-cell .mono {
  min-width: 22px;
  color: var(--ink-3);
  font-size: 12px;
}

.form-grid-2 {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

.content-detail {
  min-height: 260px;
}

.detail-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.content-detail h3 {
  font-size: 18px;
  font-weight: 750;
}

.detail-text {
  margin-top: 8px;
  color: var(--ink-2);
  font-size: 13px;
  line-height: 1.75;
  white-space: pre-wrap;
  word-break: break-word;
}

.detail-block {
  margin-top: 16px;
  padding: 14px 16px;
  border: 1px solid var(--line-2);
  border-radius: var(--radius-sm);
  background: var(--surface-2);
}

.detail-block h4 {
  color: var(--ink-3);
  font-size: 12px;
  font-weight: 650;
}

.detail-block a {
  display: inline-block;
  margin-top: 6px;
  color: var(--brand);
  font-size: 12px;
  word-break: break-all;
}

.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}

.detail-reject {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: var(--radius-sm);
  background: var(--red-50);
  color: var(--red);
  font-size: 12px;
}

.review-title {
  margin-bottom: 14px;
  padding: 12px 14px;
  border-radius: var(--radius-sm);
  background: var(--surface-2);
  color: var(--ink-2);
  font-size: 13px;
}

.mt-12 {
  margin-top: 12px;
}

.mt-16 {
  margin-top: 16px;
}

.course-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.course-thumb {
  width: 88px;
  height: 52px;
  flex: none;
  overflow: hidden;
  border-radius: 8px;
  background: var(--surface-2);
}

.course-thumb-fallback {
  display: grid;
  width: 100%;
  height: 100%;
  place-items: center;
  background: linear-gradient(135deg, var(--brand-50), var(--aqua-50));
  color: var(--brand);
  font-size: 18px;
  font-weight: 750;
}

.course-cell-copy {
  min-width: 0;
}

.cover-editor {
  display: flex;
  width: 100%;
  flex-direction: column;
  gap: 8px;
}

.cover-preview {
  width: 220px;
  height: 124px;
  overflow: hidden;
  border-radius: 10px;
  background: var(--surface-2);
}

.cover-preview-fallback {
  display: grid;
  width: 220px;
  height: 124px;
  place-items: center;
  border: 1px dashed var(--line);
  border-radius: 10px;
  background: var(--surface-2);
  color: var(--muted);
  font-size: 12px;
}

.cover-controls {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cover-hint {
  color: var(--muted);
  font-size: 12px;
}

.bilibili-link-field {
  display: flex;
  width: 100%;
  align-items: center;
  gap: 10px;
}

.bilibili-link-field :deep(.el-input) {
  flex: 1;
  min-width: 0;
}

.bilibili-link-hint {
  display: block;
  margin-top: 6px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.5;
}

.detail-cover {
  width: 100%;
  height: 220px;
  margin-bottom: 14px;
  overflow: hidden;
  border-radius: var(--radius-sm);
  background: var(--surface-2);
}

.detail-cover-fallback {
  display: grid;
  width: 100%;
  height: 100%;
  place-items: center;
  background: linear-gradient(135deg, var(--brand-50), var(--aqua-50));
  color: var(--brand);
  font-size: 28px;
  font-weight: 750;
}

.review-cover {
  width: 100%;
  height: 180px;
  margin-bottom: 14px;
  overflow: hidden;
  border-radius: var(--radius-sm);
  background: var(--surface-2);
}

.reject-alert {
  margin-bottom: 14px;
}

.reject-hint {
  margin-left: 6px;
  color: var(--red);
  font-size: 12px;
  font-weight: 650;
  cursor: help;
}

@media (max-width: 900px) {
  .form-grid-2 {
    grid-template-columns: 1fr;
  }
}
</style>