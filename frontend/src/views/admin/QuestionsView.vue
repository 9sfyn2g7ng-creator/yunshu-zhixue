<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { Download, InfoFilled, MagicStick, Plus, Search, Upload } from '@element-plus/icons-vue'
import {
  ElMessage,
  ElMessageBox,
  type FormInstance,
  type FormRules,
  type UploadFile,
} from 'element-plus'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import AdminToolbar from '@/components/admin/AdminToolbar.vue'
import {
  createInterviewQuestion,
  createQuestion,
  downloadQuestionTemplate,
  fetchAdminInterviewQuestionDetail,
  fetchAdminInterviewQuestions,
  fetchAdminQuestionDetail,
  fetchAdminQuestions,
  fetchQuestionBankOptions,
  importQuestions,
  offlineInterviewQuestion,
  offlineQuestion,
  parseQuestionImage,
  parseQuestionText,
  publishInterviewQuestion,
  publishQuestion,
  reviewInterviewQuestion,
  reviewQuestion,
  submitInterviewQuestionReview,
  submitQuestionReview,
  updateInterviewQuestion,
  updateQuestion,
} from '@/api/adminQuestions'
import { uploadFile } from '@/api/files'
import { useAuthStore } from '@/stores/auth'
import { describeApiError } from '@/types/api/common'
import type { ImportErrorRow, ImportResult } from '@/types/api/import'
import type {
  AdminInterviewQuestion,
  AdminQuestion,
  ParsedQuestion,
  QuestionBankOptions,
  ReviewPayload,
} from '@/types/api/question'

type TabKey = 'practice' | 'interview'
type TagType = 'success' | 'info' | 'warning' | 'danger' | 'primary'

const auth = useAuthStore()
const isSuperAdmin = computed(() => auth.admin?.role === 'super_admin')
const isContentOperator = computed(() => auth.admin?.role === 'content_operator')
const canEditContent = computed(() => isContentOperator.value || isSuperAdmin.value)

const activeTab = ref<TabKey>('practice')
const tabs = [
  { key: 'practice' as const, label: '刷题题库' },
  { key: 'interview' as const, label: '面试题库' },
]

const options = ref<QuestionBankOptions>({ directions: [], courses: [] })
const optionsLoading = ref(false)
const courseOptions = computed(() => options.value.courses)
const directionOptions = computed(() => options.value.directions)
const optionsHint = computed(() => {
  if (optionsLoading.value) return '加载方向 / 课程…'
  if (!options.value.courses.length && !options.value.directions.length) {
    return '暂无方向 / 课程，请先创建内容'
  }
  return `${options.value.courses.length} 门课程 · ${options.value.directions.length} 个方向`
})

const filters = reactive({
  keyword: '',
  type: 'all',
  status: 'all',
  directionId: '',
  difficulty: 'all',
})
const pageSize = 20

/* ---------------- 列表 ---------------- */

const practiceRows = ref<AdminQuestion[]>([])
const practiceTotal = ref(0)
const practicePage = ref(1)
const practiceLoading = ref(false)

const interviewRows = ref<AdminInterviewQuestion[]>([])
const interviewTotal = ref(0)
const interviewPage = ref(1)
const interviewLoading = ref(false)

async function loadOptions(): Promise<void> {
  optionsLoading.value = true
  try {
    options.value = await fetchQuestionBankOptions()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    optionsLoading.value = false
  }
}

async function loadPractice(target = practicePage.value): Promise<void> {
  practiceLoading.value = true
  try {
    const result = await fetchAdminQuestions({
      page: target,
      page_size: pageSize,
      keyword: filters.keyword.trim() || undefined,
      type: filters.type === 'all' ? undefined : filters.type,
      status: filters.status === 'all' ? undefined : filters.status,
    })
    practiceRows.value = result.items
    practiceTotal.value = result.meta.total
    practicePage.value = result.meta.page || target
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    practiceLoading.value = false
  }
}

async function loadInterview(target = interviewPage.value): Promise<void> {
  interviewLoading.value = true
  try {
    const result = await fetchAdminInterviewQuestions({
      page: target,
      page_size: pageSize,
      keyword: filters.keyword.trim() || undefined,
      status: filters.status === 'all' ? undefined : filters.status,
      direction_id: filters.directionId || undefined,
      difficulty: filters.difficulty === 'all' ? undefined : filters.difficulty,
    })
    interviewRows.value = result.items
    interviewTotal.value = result.meta.total
    interviewPage.value = result.meta.page || target
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    interviewLoading.value = false
  }
}

function loadList(target = 1): void {
  if (activeTab.value === 'practice') {
    void loadPractice(target)
  } else {
    void loadInterview(target)
  }
}

function search(): void {
  loadList(1)
}

function handlePageChange(target: number): void {
  if (activeTab.value === 'practice') {
    void loadPractice(target)
  } else {
    void loadInterview(target)
  }
}

watch(activeTab, () => {
  filters.keyword = ''
  filters.type = 'all'
  filters.status = 'all'
  filters.directionId = ''
  filters.difficulty = 'all'
  loadList(1)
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

function typeLabel(type: string): string {
  if (type === 'judgment') return '判断题'
  if (type === 'single') return '单选题'
  if (type === 'multiple') return '多选题'
  if (type === 'short') return '简答题'
  return type || '—'
}

function difficultyLabel(difficulty: string): string {
  if (difficulty === 'basic') return '基础'
  if (difficulty === 'advanced') return '进阶'
  return difficulty || '—'
}

function optionLetter(index: number): string {
  return String.fromCharCode(65 + index)
}

function questionOptions(question: AdminQuestion): string[] {
  if (question.type === 'judgment') {
    return ['正确', '错误']
  }
  return question.options || []
}

function isCorrectOption(question: AdminQuestion, index: number): boolean {
  if (question.type === 'single') return question.answer === index
  if (question.type === 'multiple') {
    return Array.isArray(question.answer) && question.answer.includes(index)
  }
  if (question.type === 'judgment') {
    const correctIndex = question.answer === 1 || question.answer === '1' ? 0 : 1
    return index === correctIndex
  }
  return false
}

function practiceAnswerText(question: AdminQuestion): string {
  if (question.type === 'judgment') {
    return question.answer === 1 || question.answer === '1' ? '正确' : '错误'
  }
  if (question.type === 'single') {
    const index = typeof question.answer === 'number' ? question.answer : Number(question.answer)
    return `${optionLetter(index)}. ${questionOptions(question)[index] ?? '—'}`
  }
  if (question.type === 'multiple') {
    const indexes = Array.isArray(question.answer) ? question.answer : []
    return indexes
      .map((index) => `${optionLetter(index)}. ${questionOptions(question)[index] ?? '—'}`)
      .join('；')
  }
  return typeof question.answer === 'string' ? question.answer : '—'
}

/* ---------------- 新增 / 编辑 ---------------- */

const formKind = ref<TabKey>('practice')
const formMode = ref<'create' | 'edit'>('create')
const formVisible = ref(false)
const formSaving = ref(false)
const editingId = ref<string | null>(null)
const editingRejectReason = ref<string | null>(null)
const practiceFormRef = ref<FormInstance>()
const interviewFormRef = ref<FormInstance>()

const practiceForm = reactive({
  courseId: '',
  type: 'single',
  stem: '',
  options: ['', ''] as string[],
  judgmentAnswer: 1 as number,
  singleAnswer: 0 as number,
  multipleAnswer: [] as number[],
  shortAnswer: '',
  explanation: '',
  difficulty: 'basic',
  scorePoints: ['', '', ''] as string[],
  updatedAt: null as string | null,
})

const interviewForm = reactive({
  directionId: '',
  position: '',
  difficulty: 'basic',
  round: '初试',
  questionText: '',
  referenceAnswer: '',
  followUpHint: '',
  updatedAt: null as string | null,
})

const parseVisible = ref(false)
const parseMode = ref<'text' | 'image'>('text')
const parseText = ref('')
const parseFile = ref<File | null>(null)
const parsePreviewUrl = ref('')
const parseLoading = ref(false)

const practiceRules: FormRules = {
  courseId: [{ required: true, message: '请选择所属课程', trigger: 'change' }],
  type: [{ required: true, message: '请选择题型', trigger: 'change' }],
  stem: [
    { required: true, message: '请输入题干', trigger: 'blur' },
    { max: 5000, message: '题干不能超过 5000 字符', trigger: 'blur' },
  ],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }],
}

const interviewRules: FormRules = {
  directionId: [{ required: true, message: '请选择所属方向', trigger: 'change' }],
  position: [
    { required: true, message: '请输入岗位', trigger: 'blur' },
    { max: 100, message: '岗位不能超过 100 字符', trigger: 'blur' },
  ],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }],
  round: [
    { required: true, message: '请输入轮次', trigger: 'blur' },
    { max: 20, message: '轮次不能超过 20 字符', trigger: 'blur' },
  ],
  questionText: [
    { required: true, message: '请输入题目', trigger: 'blur' },
    { max: 5000, message: '题目不能超过 5000 字符', trigger: 'blur' },
  ],
  referenceAnswer: [
    { required: true, message: '请输入参考答案', trigger: 'blur' },
    { max: 5000, message: '参考答案不能超过 5000 字符', trigger: 'blur' },
  ],
  followUpHint: [{ max: 2000, message: '追问提示不能超过 2000 字符', trigger: 'blur' }],
}

const formTitle = computed(() => {
  const label = formKind.value === 'practice' ? '刷题题目' : '面试题目'
  return `${formMode.value === 'create' ? '新增' : '编辑'}${label}`
})

function resetPracticeForm(): void {
  practiceForm.courseId = ''
  practiceForm.type = 'single'
  practiceForm.stem = ''
  practiceForm.options = ['', '']
  practiceForm.judgmentAnswer = 1
  practiceForm.singleAnswer = 0
  practiceForm.multipleAnswer = []
  practiceForm.shortAnswer = ''
  practiceForm.explanation = ''
  practiceForm.difficulty = 'basic'
  practiceForm.scorePoints = ['', '', '']
  practiceForm.updatedAt = null
  nextTick(() => practiceFormRef.value?.clearValidate())
}

function resetInterviewForm(): void {
  interviewForm.directionId = ''
  interviewForm.position = ''
  interviewForm.difficulty = 'basic'
  interviewForm.round = '初试'
  interviewForm.questionText = ''
  interviewForm.referenceAnswer = ''
  interviewForm.followUpHint = ''
  interviewForm.updatedAt = null
  nextTick(() => interviewFormRef.value?.clearValidate())
}

function clearParseInput(): void {
  if (parsePreviewUrl.value) {
    URL.revokeObjectURL(parsePreviewUrl.value)
  }
  parseText.value = ''
  parseFile.value = null
  parsePreviewUrl.value = ''
  parseMode.value = 'text'
}

function openParseDialog(): void {
  clearParseInput()
  parseVisible.value = true
}

function resetParseDialog(): void {
  clearParseInput()
}

function onParseImageChange(uploadFileItem: UploadFile): void {
  const raw = uploadFileItem.raw
  if (!raw) return
  if (!['image/jpeg', 'image/png', 'image/webp', 'image/gif'].includes(raw.type)) {
    ElMessage.warning('题目截图只支持 JPG / PNG / WebP / GIF')
    return
  }
  if (raw.size > 5 * 1024 * 1024) {
    ElMessage.warning('题目截图不能超过 5MB')
    return
  }
  if (parsePreviewUrl.value) {
    URL.revokeObjectURL(parsePreviewUrl.value)
  }
  parseFile.value = raw
  parsePreviewUrl.value = URL.createObjectURL(raw)
}

function hasPracticeContent(): boolean {
  return Boolean(
    practiceForm.stem.trim() ||
      practiceForm.explanation.trim() ||
      practiceForm.shortAnswer.trim() ||
      practiceForm.options.some((item) => item.trim()) ||
      practiceForm.scorePoints.some((item) => item.trim()),
  )
}

async function applyParsedQuestion(data: ParsedQuestion): Promise<void> {
  if (hasPracticeContent()) {
    try {
      await ElMessageBox.confirm(
        '识别结果会覆盖当前题目内容，是否继续？',
        '应用识别结果',
        {
          type: 'warning',
          confirmButtonText: '覆盖',
          cancelButtonText: '取消',
        },
      )
    } catch {
      return
    }
  }

  practiceForm.type = data.type
  practiceForm.stem = data.stem
  practiceForm.explanation = data.explanation || ''
  practiceForm.difficulty = data.difficulty === 'advanced' ? 'advanced' : 'basic'

  if (data.type === 'single' || data.type === 'multiple') {
    practiceForm.options = data.options.length >= 2 ? [...data.options] : ['', '']
    practiceForm.shortAnswer = ''
    practiceForm.scorePoints = ['', '', '']
    if (data.type === 'single') {
      practiceForm.singleAnswer = typeof data.answer === 'number' ? data.answer : 0
      practiceForm.multipleAnswer = []
    } else {
      practiceForm.multipleAnswer = Array.isArray(data.answer)
        ? data.answer.map((item) => Number(item)).filter((item) => Number.isInteger(item))
        : []
      practiceForm.singleAnswer = 0
    }
  } else if (data.type === 'judgment') {
    practiceForm.options = ['', '']
    practiceForm.judgmentAnswer = data.answer === 0 || data.answer === '0' ? 0 : 1
    practiceForm.singleAnswer = 0
    practiceForm.multipleAnswer = []
    practiceForm.shortAnswer = ''
    practiceForm.scorePoints = ['', '', '']
  } else {
    practiceForm.options = ['', '']
    practiceForm.shortAnswer = typeof data.answer === 'string' ? data.answer : ''
    practiceForm.scorePoints = data.score_points.length
      ? [...data.score_points]
      : ['', '', '']
    practiceForm.singleAnswer = 0
    practiceForm.multipleAnswer = []
  }

  nextTick(() => practiceFormRef.value?.clearValidate())
  parseVisible.value = false
  ElMessage.success('识别结果已填入，请核对后保存')
  if (data.warnings.length) {
    ElMessage({
      type: 'warning',
      message: data.warnings.join('；'),
      duration: 6000,
      showClose: true,
    })
  }
}

async function submitParse(): Promise<void> {
  if (parseMode.value === 'text') {
    const text = parseText.value.trim()
    if (!text) {
      ElMessage.warning('请先粘贴题目文本')
      return
    }
    parseLoading.value = true
    try {
      const data = await parseQuestionText(text)
      if (!parseVisible.value || !formVisible.value) return
      await applyParsedQuestion(data)
    } catch (error) {
      ElMessage.error(describeApiError(error))
    } finally {
      parseLoading.value = false
    }
    return
  }

  const file = parseFile.value
  if (!file) {
    ElMessage.warning('请先选择题目截图')
    return
  }
  parseLoading.value = true
  try {
    const data = await parseQuestionImage(file)
    if (!parseVisible.value || !formVisible.value) return
    await applyParsedQuestion(data)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    parseLoading.value = false
  }
}

function openCreate(): void {
  formKind.value = activeTab.value
  formMode.value = 'create'
  editingId.value = null
  editingRejectReason.value = null
  if (formKind.value === 'practice') {
    resetPracticeForm()
  } else {
    resetInterviewForm()
  }
  formVisible.value = true
}

function openEditPractice(row: AdminQuestion): void {
  formKind.value = 'practice'
  formMode.value = 'edit'
  editingId.value = row.id
  practiceForm.courseId = row.course_id
  practiceForm.type = row.type
  practiceForm.stem = row.stem
  practiceForm.options = row.options && row.options.length >= 2 ? [...row.options] : ['', '']
  practiceForm.explanation = row.explanation || ''
  practiceForm.difficulty = row.difficulty
  practiceForm.updatedAt = row.updated_at
  editingRejectReason.value = row.reject_reason
  practiceForm.judgmentAnswer =
    row.type === 'judgment' && typeof row.answer === 'number' ? row.answer : 1
  practiceForm.singleAnswer =
    row.type === 'single' && typeof row.answer === 'number' ? row.answer : 0
  practiceForm.multipleAnswer =
    row.type === 'multiple' && Array.isArray(row.answer) ? row.answer : []
  practiceForm.shortAnswer = typeof row.answer === 'string' ? row.answer : ''
  practiceForm.scorePoints =
    row.score_points && row.score_points.length >= 3 ? [...row.score_points] : ['', '', '']
  formVisible.value = true
  nextTick(() => practiceFormRef.value?.clearValidate())
}

function openEditInterview(row: AdminInterviewQuestion): void {
  formKind.value = 'interview'
  formMode.value = 'edit'
  editingId.value = row.id
  interviewForm.directionId = row.direction_id
  interviewForm.position = row.position
  interviewForm.difficulty = row.difficulty
  interviewForm.round = row.round
  interviewForm.questionText = row.question_text
  interviewForm.referenceAnswer = row.reference_answer
  interviewForm.followUpHint = row.follow_up_hint || ''
  interviewForm.updatedAt = row.updated_at
  editingRejectReason.value = row.reject_reason
  formVisible.value = true
  nextTick(() => interviewFormRef.value?.clearValidate())
}

function onTypeChange(): void {
  if (practiceForm.type === 'single' || practiceForm.type === 'multiple') {
    if (practiceForm.options.length < 2) {
      practiceForm.options = ['', '']
    }
    practiceForm.singleAnswer = Math.min(
      practiceForm.singleAnswer,
      Math.max(practiceForm.options.length - 1, 0),
    )
    practiceForm.multipleAnswer = practiceForm.multipleAnswer.filter(
      (index) => index < practiceForm.options.length,
    )
  }
}

function addOption(): void {
  if (practiceForm.options.length < 8) {
    practiceForm.options.push('')
  }
}

function removeOption(index: number): void {
  if (practiceForm.options.length <= 2) return
  practiceForm.options.splice(index, 1)
  if (practiceForm.singleAnswer >= practiceForm.options.length) {
    practiceForm.singleAnswer = 0
  }
  practiceForm.multipleAnswer = practiceForm.multipleAnswer.filter(
    (item) => item < practiceForm.options.length,
  )
}

function addScorePoint(): void {
  if (practiceForm.scorePoints.length < 5) {
    practiceForm.scorePoints.push('')
  }
}

function removeScorePoint(index: number): void {
  if (practiceForm.scorePoints.length <= 3) return
  practiceForm.scorePoints.splice(index, 1)
}

function buildPracticePayload() {
  const isShort = practiceForm.type === 'short'
  const options =
    isShort || practiceForm.type === 'judgment' ? null : practiceForm.options.map((item) => item.trim())
  let answer: number | number[] | string = ''
  if (practiceForm.type === 'judgment') {
    answer = practiceForm.judgmentAnswer
  } else if (practiceForm.type === 'single') {
    answer = practiceForm.singleAnswer
  } else if (practiceForm.type === 'multiple') {
    answer = [...practiceForm.multipleAnswer].sort((a, b) => a - b)
  } else {
    answer = practiceForm.shortAnswer.trim()
  }
  return {
    course_id: practiceForm.courseId,
    type: practiceForm.type,
    stem: practiceForm.stem.trim(),
    options,
    answer,
    explanation: practiceForm.explanation.trim() || null,
    difficulty: practiceForm.difficulty,
    score_points: isShort
      ? practiceForm.scorePoints.map((item) => item.trim()).filter(Boolean)
      : null,
    updated_at: formMode.value === 'edit' ? practiceForm.updatedAt || undefined : undefined,
  }
}

function validatePracticeForm(): string | null {
  if (practiceForm.type === 'single' || practiceForm.type === 'multiple') {
    const filled = practiceForm.options.map((item) => item.trim())
    if (filled.length < 2 || filled.length > 8 || filled.some((item) => !item)) {
      return '请填写 2-8 个完整选项'
    }
    if (practiceForm.type === 'single' && practiceForm.singleAnswer >= filled.length) {
      return '请选择有效的单选答案'
    }
    if (practiceForm.type === 'multiple' && practiceForm.multipleAnswer.length < 2) {
      return '多选题至少选择两个答案'
    }
  }
  if (practiceForm.type === 'short') {
    if (!practiceForm.shortAnswer.trim()) return '请输入简答参考答案'
    const points = practiceForm.scorePoints.map((item) => item.trim()).filter(Boolean)
    if (points.length < 3 || points.length > 5) {
      return '简答题需要 3-5 个非空得分点'
    }
  }
  return null
}

async function submitPractice(): Promise<void> {
  const valid = await practiceFormRef.value?.validate().catch(() => false)
  if (!valid) return
  const message = validatePracticeForm()
  if (message) {
    ElMessage.warning(message)
    return
  }
  formSaving.value = true
  try {
    const payload = buildPracticePayload()
    if (formMode.value === 'create') {
      await createQuestion(payload)
      ElMessage.success('刷题题目已保存为草稿')
    } else if (editingId.value) {
      const saved = await updateQuestion(editingId.value, payload)
      ElMessage.success(saved.status === 'draft' ? '题目已更新，需重新提交审核' : '题目已更新')
    }
    formVisible.value = false
    await loadPractice(practicePage.value)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    formSaving.value = false
  }
}

async function submitInterview(): Promise<void> {
  const valid = await interviewFormRef.value?.validate().catch(() => false)
  if (!valid) return
  formSaving.value = true
  try {
    const payload = {
      direction_id: interviewForm.directionId,
      position: interviewForm.position.trim(),
      difficulty: interviewForm.difficulty,
      round: interviewForm.round.trim(),
      question_text: interviewForm.questionText.trim(),
      reference_answer: interviewForm.referenceAnswer.trim(),
      follow_up_hint: interviewForm.followUpHint.trim() || null,
      updated_at: formMode.value === 'edit' ? interviewForm.updatedAt || undefined : undefined,
    }
    if (formMode.value === 'create') {
      await createInterviewQuestion(payload)
      ElMessage.success('面试题目已保存为草稿')
    } else if (editingId.value) {
      const saved = await updateInterviewQuestion(editingId.value, payload)
      ElMessage.success(saved.status === 'draft' ? '题目已更新，需重新提交审核' : '题目已更新')
    }
    formVisible.value = false
    await loadInterview(interviewPage.value)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    formSaving.value = false
  }
}

function submitForm(): void {
  if (formKind.value === 'practice') {
    void submitPractice()
  } else {
    void submitInterview()
  }
}

/* ---------------- 详情 ---------------- */

const detailVisible = ref(false)
const detailLoading = ref(false)
const detailKind = ref<TabKey>('practice')
const practiceDetail = ref<AdminQuestion | null>(null)
const interviewDetail = ref<AdminInterviewQuestion | null>(null)

async function openDetail(row: AdminQuestion | AdminInterviewQuestion): Promise<void> {
  detailKind.value = activeTab.value
  detailVisible.value = true
  detailLoading.value = true
  practiceDetail.value = null
  interviewDetail.value = null
  try {
    if (detailKind.value === 'practice') {
      practiceDetail.value = await fetchAdminQuestionDetail(row.id)
    } else {
      interviewDetail.value = await fetchAdminInterviewQuestionDetail(row.id)
    }
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    detailLoading.value = false
  }
}

/* ---------------- 状态动作 ---------------- */

async function submitForReview(row: AdminQuestion | AdminInterviewQuestion): Promise<void> {
  try {
    await ElMessageBox.confirm('提交后题目进入待审核，审核前不可上架。', '提交审核？', {
      confirmButtonText: '提交审核',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    if (activeTab.value === 'practice') {
      await submitQuestionReview(row.id)
    } else {
      await submitInterviewQuestionReview(row.id)
    }
    ElMessage.success('已提交审核')
    loadList(activeTab.value === 'practice' ? practicePage.value : interviewPage.value)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

const reviewVisible = ref(false)
const reviewSaving = ref(false)
const reviewTarget = ref<{ id: string; kind: TabKey; title: string } | null>(null)
const reviewForm = reactive<{ decision: 'approve' | 'reject'; reason: string }>({
  decision: 'approve',
  reason: '',
})

function openReview(row: AdminQuestion | AdminInterviewQuestion, kind: TabKey): void {
  reviewTarget.value = {
    id: row.id,
    kind,
    title: 'stem' in row ? row.stem : row.question_text,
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
    const payload: ReviewPayload = {
      decision: reviewForm.decision,
      reason: reviewForm.decision === 'reject' ? reviewForm.reason.trim() : undefined,
    }
    if (reviewTarget.value.kind === 'practice') {
      await reviewQuestion(reviewTarget.value.id, payload)
    } else {
      await reviewInterviewQuestion(reviewTarget.value.id, payload)
    }
    ElMessage.success(reviewForm.decision === 'approve' ? '审核通过，等待内容运营上架' : '已驳回，题目回到草稿')
    reviewVisible.value = false
    loadList(activeTab.value === 'practice' ? practicePage.value : interviewPage.value)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    reviewSaving.value = false
  }
}

async function publish(row: AdminQuestion | AdminInterviewQuestion): Promise<void> {
  try {
    await ElMessageBox.confirm('上架后学员端练习 / 面试即可抽取该题。', '确认上架？', {
      confirmButtonText: '上架',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    if (activeTab.value === 'practice') {
      await publishQuestion(row.id)
    } else {
      await publishInterviewQuestion(row.id)
    }
    ElMessage.success('题目已上架')
    loadList(activeTab.value === 'practice' ? practicePage.value : interviewPage.value)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

async function offline(row: AdminQuestion | AdminInterviewQuestion): Promise<void> {
  try {
    await ElMessageBox.confirm(
      '下架后学员端不再抽取该题，历史答题记录保留；刷题题目下架会同步移出错题本。',
      '确认下架？',
      {
        confirmButtonText: '下架',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
  } catch {
    return
  }
  try {
    if (activeTab.value === 'practice') {
      await offlineQuestion(row.id)
    } else {
      await offlineInterviewQuestion(row.id)
    }
    ElMessage.success('题目已下架')
    loadList(activeTab.value === 'practice' ? practicePage.value : interviewPage.value)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

/* ---------------- Excel 导入 ---------------- */

const importVisible = ref(false)
const importKind = ref<'questions' | 'interview-questions'>('questions')
const importFile = ref<File | null>(null)
const importFileList = ref<UploadFile[]>([])
const importLoading = ref(false)
const templateLoading = ref(false)
const importResult = ref<ImportResult | null>(null)

function openImport(): void {
  importKind.value = activeTab.value === 'practice' ? 'questions' : 'interview-questions'
  importFile.value = null
  importFileList.value = []
  importResult.value = null
  importVisible.value = true
}

function handleImportFileChange(file: UploadFile): void {
  const raw = file.raw
  if (!raw) return
  if (!raw.name.toLowerCase().endsWith('.xlsx')) {
    ElMessage.warning('只支持 .xlsx 文件')
    importFileList.value = []
    importFile.value = null
    return
  }
  if (raw.size > 5 * 1024 * 1024) {
    ElMessage.warning('导入文件不能超过 5MB')
    importFileList.value = []
    importFile.value = null
    return
  }
  importFile.value = raw
  importFileList.value = [file]
  importResult.value = null
}

function handleImportFileRemove(): void {
  importFile.value = null
  importFileList.value = []
}

async function downloadTemplate(): Promise<void> {
  templateLoading.value = true
  try {
    const blob = await downloadQuestionTemplate(importKind.value)
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = importKind.value === 'questions' ? '刷题题库导入模板.xlsx' : '面试题库导入模板.xlsx'
    link.click()
    URL.revokeObjectURL(url)
    ElMessage.success('模板已开始下载')
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    templateLoading.value = false
  }
}

async function startImport(): Promise<void> {
  if (!importFile.value) {
    ElMessage.warning('请先选择 .xlsx 文件')
    return
  }
  importLoading.value = true
  try {
    const asset = await uploadFile('import_file', importFile.value)
    const result = await importQuestions(importKind.value, asset.id)
    importResult.value = result
    if (result.batch.status === 'failed') {
      ElMessage.error(result.batch.message)
    } else if (result.batch.status === 'partial') {
      ElMessage.warning(result.batch.message)
    } else {
      ElMessage.success(result.batch.message)
    }
    if (result.batch.success_rows > 0) {
      loadList(1)
    }
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    importLoading.value = false
  }
}

function importStatusLabel(status: string): string {
  if (status === 'succeeded') return '导入完成'
  if (status === 'partial') return '部分成功'
  if (status === 'failed') return '导入失败'
  if (status === 'running') return '导入中'
  return status || '—'
}

function importStatusTag(status: string): TagType {
  if (status === 'succeeded') return 'success'
  if (status === 'partial') return 'warning'
  if (status === 'failed') return 'danger'
  return 'info'
}

function importErrorText(row: ImportErrorRow): string {
  return row.errors.map((item) => `${item.field}：${item.message}`).join('；')
}

function resetImportDialog(): void {
  importFile.value = null
  importFileList.value = []
  importResult.value = null
}

onMounted(() => {
  void loadOptions()
  void loadPractice(1)
})
</script>

<template>
  <div class="admin-page">
    <AdminPageHeader title="题库管理">
      <template #actions>
        <template v-if="isContentOperator">
          <el-button :icon="Upload" @click="openImport">Excel 导入</el-button>
          <el-button type="primary" :icon="Plus" @click="openCreate">
            新增{{ activeTab === 'practice' ? '刷题题目' : '面试题目' }}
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

    <AdminToolbar>
      <template #left>
        <el-input
          v-model="filters.keyword"
          :prefix-icon="Search"
          :placeholder="activeTab === 'practice' ? '搜索题干、课程或方向' : '搜索题目、岗位或方向'"
          clearable
          style="width: 280px"
          @keyup.enter="search"
          @clear="search"
        />
      </template>
      <template #right>
        <el-select
          v-if="activeTab === 'practice'"
          v-model="filters.type"
          style="width: 130px"
          @change="search"
        >
          <el-option label="全部题型" value="all" />
          <el-option label="判断题" value="judgment" />
          <el-option label="单选题" value="single" />
          <el-option label="多选题" value="multiple" />
          <el-option label="简答题" value="short" />
        </el-select>
        <el-select
          v-else
          v-model="filters.directionId"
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
        <el-select
          v-if="activeTab === 'interview'"
          v-model="filters.difficulty"
          style="width: 120px"
          @change="search"
        >
          <el-option label="全部难度" value="all" />
          <el-option label="基础" value="basic" />
          <el-option label="进阶" value="advanced" />
        </el-select>
        <el-select v-model="filters.status" style="width: 130px" @change="search">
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

    <section v-if="activeTab === 'practice'" class="surface-card admin-log-card">
      <el-table v-loading="practiceLoading" :data="practiceRows" class="admin-log-table">
        <el-table-column label="题目" min-width="300">
          <template #default="{ row }">
            <div class="question-stem">{{ row.stem }}</div>
            <div class="question-sub">{{ row.explanation ? '含解析' : '暂无解析' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="题型" width="100">
          <template #default="{ row }">{{ typeLabel(row.type) }}</template>
        </el-table-column>
        <el-table-column label="所属课程" min-width="180">
          <template #default="{ row }">
            <div class="question-main">{{ row.course_name || '—' }}</div>
            <div class="question-sub">{{ row.direction_name || '—' }} · {{ row.stage_name || '—' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="难度" width="90">
          <template #default="{ row }">{{ difficultyLabel(row.difficulty) }}</template>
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
        <el-table-column label="操作" width="340" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">查看</el-button>
            <el-button
              v-if="canEditContent"
              link
              type="primary"
              @click="openEditPractice(row)"
            >
              编辑
            </el-button>
            <el-button
              v-if="isContentOperator && (row.status === 'draft' || row.status === 'offline')"
              link
              type="warning"
              @click="submitForReview(row)"
            >
              提交审核
            </el-button>
            <el-button
              v-if="isSuperAdmin && row.status === 'pending'"
              link
              type="success"
              @click="openReview(row, 'practice')"
            >
              审核
            </el-button>
            <el-button
              v-if="isContentOperator && row.status === 'approved'"
              link
              type="success"
              @click="publish(row)"
            >
              上架
            </el-button>
            <el-button
              v-if="canEditContent && row.status === 'online'"
              link
              type="danger"
              @click="offline(row)"
            >
              下架
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无刷题题目" :image-size="64">
            <p class="question-empty-desc">新增题目或通过 Excel 导入，题目保存后为草稿，需提交审核。</p>
          </el-empty>
        </template>
      </el-table>
      <div class="admin-table-foot">
        <span>共 {{ practiceTotal }} 条 · 草稿 / 待审核 / 待上架 / 已上架 / 已下架；超管审核，内容运营上架 / 下架</span>
        <el-pagination
          small
          layout="prev, pager, next"
          :current-page="practicePage"
          :page-size="pageSize"
          :total="practiceTotal"
          @current-change="handlePageChange"
        />
      </div>
    </section>

    <section v-else class="surface-card admin-log-card">
      <el-table v-loading="interviewLoading" :data="interviewRows" class="admin-log-table">
        <el-table-column label="题目" min-width="320">
          <template #default="{ row }">
            <div class="question-stem">{{ row.question_text }}</div>
            <div class="question-sub">{{ row.position }} · {{ row.round }}</div>
          </template>
        </el-table-column>
        <el-table-column label="方向" width="150">
          <template #default="{ row }">{{ row.direction_name || '—' }}</template>
        </el-table-column>
        <el-table-column label="难度" width="90">
          <template #default="{ row }">{{ difficultyLabel(row.difficulty) }}</template>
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
        <el-table-column label="操作" width="340" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">查看</el-button>
            <el-button
              v-if="canEditContent"
              link
              type="primary"
              @click="openEditInterview(row)"
            >
              编辑
            </el-button>
            <el-button
              v-if="isContentOperator && (row.status === 'draft' || row.status === 'offline')"
              link
              type="warning"
              @click="submitForReview(row)"
            >
              提交审核
            </el-button>
            <el-button
              v-if="isSuperAdmin && row.status === 'pending'"
              link
              type="success"
              @click="openReview(row, 'interview')"
            >
              审核
            </el-button>
            <el-button
              v-if="isContentOperator && row.status === 'approved'"
              link
              type="success"
              @click="publish(row)"
            >
              上架
            </el-button>
            <el-button
              v-if="canEditContent && row.status === 'online'"
              link
              type="danger"
              @click="offline(row)"
            >
              下架
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无面试题目" :image-size="64">
            <p class="question-empty-desc">新增题目或通过 Excel 导入，题目保存后为草稿，需提交审核。</p>
          </el-empty>
        </template>
      </el-table>
      <div class="admin-table-foot">
        <span>共 {{ interviewTotal }} 条 · 草稿 / 待审核 / 待上架 / 已上架 / 已下架；超管审核，内容运营上架 / 下架</span>
        <el-pagination
          small
          layout="prev, pager, next"
          :current-page="interviewPage"
          :page-size="pageSize"
          :total="interviewTotal"
          @current-change="handlePageChange"
        />
      </div>
    </section>

    <div class="admin-footer-note">
      <el-icon><InfoFilled /></el-icon>
      <span>题目采用草稿 / 待审核 / 已上架 / 已下架四态；上架题目编辑后会回到草稿，需重新提交审核。</span>
    </div>

    <el-dialog
      v-model="formVisible"
      :title="formTitle"
      width="760px"
      :close-on-click-modal="false"
      @closed="formKind === 'practice' ? resetPracticeForm() : resetInterviewForm()"
    >
      <el-alert
        v-if="editingRejectReason"
        class="reject-alert"
        type="error"
        :closable="false"
        :title="`驳回原因：${editingRejectReason}`"
      />
      <el-form
        v-if="formKind === 'practice'"
        ref="practiceFormRef"
        :model="practiceForm"
        :rules="practiceRules"
        label-position="top"
      >
        <div class="parse-toolbar">
          <el-button :icon="MagicStick" @click="openParseDialog">一键识别</el-button>
          <span class="muted">
            粘贴题目文本或上传截图，自动填充题型、题干、选项、答案和解析；所属课程仍需手动选择。
          </span>
        </div>
        <div class="form-grid-2">
          <el-form-item label="所属课程" prop="courseId">
            <el-select
              v-model="practiceForm.courseId"
              filterable
              placeholder="请选择课程"
              style="width: 100%"
            >
              <el-option
                v-for="course in courseOptions"
                :key="course.id"
                :label="`#${course.id} ${course.name}（${course.direction_name} · ${course.stage_name}）`"
                :value="course.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="题型" prop="type">
            <el-select v-model="practiceForm.type" style="width: 100%" @change="onTypeChange">
              <el-option label="判断题" value="judgment" />
              <el-option label="单选题" value="single" />
              <el-option label="多选题" value="multiple" />
              <el-option label="简答题" value="short" />
            </el-select>
          </el-form-item>
        </div>

        <el-form-item label="题干" prop="stem">
          <el-input
            v-model="practiceForm.stem"
            type="textarea"
            :rows="5"
            maxlength="5000"
            show-word-limit
            placeholder="支持 Markdown、代码块与题目图片"
          />
        </el-form-item>

        <el-form-item
          v-if="practiceForm.type === 'single' || practiceForm.type === 'multiple'"
          label="选项（2-8 个）"
        >
          <div class="option-editor">
            <div
              v-for="(_, index) in practiceForm.options"
              :key="index"
              class="option-editor-row"
            >
              <span class="option-letter">{{ optionLetter(index) }}</span>
              <el-input
                v-model="practiceForm.options[index]"
                :placeholder="`选项 ${optionLetter(index)}`"
                maxlength="500"
              />
              <el-button
                text
                type="danger"
                :disabled="practiceForm.options.length <= 2"
                @click="removeOption(index)"
              >
                删除
              </el-button>
            </div>
            <el-button
              text
              type="primary"
              :disabled="practiceForm.options.length >= 8"
              @click="addOption"
            >
              + 添加选项
            </el-button>
          </div>
        </el-form-item>

        <el-form-item
          v-if="practiceForm.type === 'judgment'"
          label="判断题选项"
        >
          <div class="judgment-options">
            <el-input model-value="正确" disabled />
            <el-input model-value="错误" disabled />
          </div>
        </el-form-item>

        <el-form-item label="答案">
          <el-radio-group v-if="practiceForm.type === 'judgment'" v-model="practiceForm.judgmentAnswer">
            <el-radio :value="1">正确</el-radio>
            <el-radio :value="0">错误</el-radio>
          </el-radio-group>
          <el-radio-group
            v-else-if="practiceForm.type === 'single'"
            v-model="practiceForm.singleAnswer"
          >
            <el-radio
              v-for="(_, index) in practiceForm.options"
              :key="index"
              :value="index"
            >
              {{ optionLetter(index) }}
            </el-radio>
          </el-radio-group>
          <el-checkbox-group
            v-else-if="practiceForm.type === 'multiple'"
            v-model="practiceForm.multipleAnswer"
          >
            <el-checkbox
              v-for="(_, index) in practiceForm.options"
              :key="index"
              :value="index"
            >
              {{ optionLetter(index) }}
            </el-checkbox>
          </el-checkbox-group>
          <el-input
            v-else
            v-model="practiceForm.shortAnswer"
            type="textarea"
            :rows="4"
            maxlength="5000"
            show-word-limit
            placeholder="请输入简答参考答案"
          />
        </el-form-item>

        <el-form-item v-if="practiceForm.type === 'short'" label="得分点（3-5 个）">
          <div class="option-editor">
            <div
              v-for="(_, index) in practiceForm.scorePoints"
              :key="index"
              class="option-editor-row"
            >
              <span class="option-letter">{{ index + 1 }}</span>
              <el-input
                v-model="practiceForm.scorePoints[index]"
                placeholder="得分点描述"
                maxlength="500"
              />
              <el-button
                text
                type="danger"
                :disabled="practiceForm.scorePoints.length <= 3"
                @click="removeScorePoint(index)"
              >
                删除
              </el-button>
            </div>
            <el-button
              text
              type="primary"
              :disabled="practiceForm.scorePoints.length >= 5"
              @click="addScorePoint"
            >
              + 添加得分点
            </el-button>
          </div>
        </el-form-item>

        <el-form-item label="解析">
          <el-input
            v-model="practiceForm.explanation"
            type="textarea"
            :rows="3"
            maxlength="5000"
            show-word-limit
            placeholder="选填，支持 Markdown"
          />
        </el-form-item>

        <el-form-item label="难度" prop="difficulty">
          <el-radio-group v-model="practiceForm.difficulty">
            <el-radio value="basic">基础</el-radio>
            <el-radio value="advanced">进阶</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <el-form
        v-else
        ref="interviewFormRef"
        :model="interviewForm"
        :rules="interviewRules"
        label-position="top"
      >
        <div class="form-grid-2">
          <el-form-item label="所属方向" prop="directionId">
            <el-select
              v-model="interviewForm.directionId"
              filterable
              placeholder="请选择方向"
              style="width: 100%"
            >
              <el-option
                v-for="direction in directionOptions"
                :key="direction.id"
                :label="direction.name"
                :value="direction.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="难度" prop="difficulty">
            <el-select v-model="interviewForm.difficulty" style="width: 100%">
              <el-option label="基础" value="basic" />
              <el-option label="进阶" value="advanced" />
            </el-select>
          </el-form-item>
        </div>
        <div class="form-grid-2">
          <el-form-item label="岗位" prop="position">
            <el-input v-model="interviewForm.position" maxlength="100" placeholder="如 Java 开发" />
          </el-form-item>
          <el-form-item label="轮次" prop="round">
            <el-input v-model="interviewForm.round" maxlength="20" placeholder="如 初试 / 复试" />
          </el-form-item>
        </div>
        <el-form-item label="题目" prop="questionText">
          <el-input
            v-model="interviewForm.questionText"
            type="textarea"
            :rows="5"
            maxlength="5000"
            show-word-limit
            placeholder="请输入面试题目"
          />
        </el-form-item>
        <el-form-item label="参考答案" prop="referenceAnswer">
          <el-input
            v-model="interviewForm.referenceAnswer"
            type="textarea"
            :rows="5"
            maxlength="5000"
            show-word-limit
            placeholder="请输入参考答案"
          />
        </el-form-item>
        <el-form-item label="追问提示" prop="followUpHint">
          <el-input
            v-model="interviewForm.followUpHint"
            type="textarea"
            :rows="3"
            maxlength="2000"
            show-word-limit
            placeholder="选填，供 AI 追问参考"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="formSaving" @click="submitForm">保存草稿</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="parseVisible"
      title="一键识别题目"
      width="640px"
      :close-on-click-modal="false"
      @closed="resetParseDialog"
    >
      <el-tabs v-model="parseMode">
        <el-tab-pane label="粘贴文本" name="text">
          <el-input
            v-model="parseText"
            type="textarea"
            :rows="10"
            maxlength="20000"
            show-word-limit
            placeholder="粘贴完整题目，建议包含题干、选项、答案和解析。例如：&#10;单选题&#10;Java 中 int 占多少字节？&#10;A. 2&#10;B. 4&#10;C. 8&#10;D. 16&#10;答案：B&#10;解析：int 是 32 位有符号整数。"
          />
        </el-tab-pane>
        <el-tab-pane label="上传截图" name="image">
          <div class="parse-upload">
            <el-upload
              :show-file-list="false"
              :auto-upload="false"
              accept="image/jpeg,image/png,image/webp,image/gif"
              :on-change="onParseImageChange"
            >
              <el-button :icon="Upload">选择题目截图</el-button>
            </el-upload>
            <span class="muted">支持 JPG / PNG / WebP / GIF，最大 5MB</span>
          </div>
          <img v-if="parsePreviewUrl" :src="parsePreviewUrl" alt="题目截图预览" class="parse-preview" />
        </el-tab-pane>
      </el-tabs>
      <p class="parse-hint">
        AI 只负责提取和填充；题型、难度、得分点需要人工确认，所属课程仍需手动选择。
      </p>
      <template #footer>
        <el-button :disabled="parseLoading" @click="parseVisible = false">取消</el-button>
        <el-button type="primary" :loading="parseLoading" @click="submitParse">
          开始识别
        </el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="题目详情" size="700px" destroy-on-close>
      <div v-loading="detailLoading" class="question-detail">
        <template v-if="detailKind === 'practice' && practiceDetail">
          <div class="detail-head">
            <el-tag :type="statusTag(practiceDetail.status)" effect="light">
              {{ statusLabel(practiceDetail.status) }}
            </el-tag>
            <el-tag effect="plain">{{ typeLabel(practiceDetail.type) }}</el-tag>
            <el-tag effect="plain">{{ difficultyLabel(practiceDetail.difficulty) }}</el-tag>
          </div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="所属课程">
              {{ practiceDetail.course_name || '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="方向 / 阶段">
              {{ practiceDetail.direction_name || '—' }} · {{ practiceDetail.stage_name || '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="更新时间">
              {{ formatTime(practiceDetail.updated_at) }}
            </el-descriptions-item>
            <el-descriptions-item label="审核时间">
              {{ formatTime(practiceDetail.reviewed_at) }}
            </el-descriptions-item>
          </el-descriptions>
          <div v-if="practiceDetail.reject_reason" class="detail-reject">
            驳回原因：{{ practiceDetail.reject_reason }}
          </div>
          <section class="detail-block">
            <h4>题干</h4>
            <p class="detail-text">{{ practiceDetail.stem }}</p>
          </section>
          <section v-if="practiceDetail.type !== 'short'" class="detail-block">
            <h4>选项与答案</h4>
            <div
              v-for="(option, index) in questionOptions(practiceDetail)"
              :key="index"
              class="detail-option"
              :class="{ correct: isCorrectOption(practiceDetail, index) }"
            >
              <span class="option-letter">{{ optionLetter(index) }}</span>
              <span>{{ option }}</span>
            </div>
            <p class="detail-answer">答案：{{ practiceAnswerText(practiceDetail) }}</p>
          </section>
          <section v-else class="detail-block">
            <h4>参考答案</h4>
            <p class="detail-text">{{ practiceAnswerText(practiceDetail) }}</p>
            <h4 class="mt-12">得分点</h4>
            <ol class="detail-list">
              <li v-for="(point, index) in practiceDetail.score_points || []" :key="index">
                {{ point }}
              </li>
            </ol>
          </section>
          <section class="detail-block">
            <h4>解析</h4>
            <p class="detail-text">{{ practiceDetail.explanation || '暂无解析' }}</p>
          </section>
        </template>

        <template v-else-if="detailKind === 'interview' && interviewDetail">
          <div class="detail-head">
            <el-tag :type="statusTag(interviewDetail.status)" effect="light">
              {{ statusLabel(interviewDetail.status) }}
            </el-tag>
            <el-tag effect="plain">{{ difficultyLabel(interviewDetail.difficulty) }}</el-tag>
            <el-tag effect="plain">{{ interviewDetail.position }} · {{ interviewDetail.round }}</el-tag>
          </div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="所属方向">
              {{ interviewDetail.direction_name || '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="更新时间">
              {{ formatTime(interviewDetail.updated_at) }}
            </el-descriptions-item>
            <el-descriptions-item label="审核时间">
              {{ formatTime(interviewDetail.reviewed_at) }}
            </el-descriptions-item>
            <el-descriptions-item label="状态">{{ statusLabel(interviewDetail.status) }}</el-descriptions-item>
          </el-descriptions>
          <div v-if="interviewDetail.reject_reason" class="detail-reject">
            驳回原因：{{ interviewDetail.reject_reason }}
          </div>
          <section class="detail-block">
            <h4>题目</h4>
            <p class="detail-text">{{ interviewDetail.question_text }}</p>
          </section>
          <section class="detail-block">
            <h4>参考答案</h4>
            <p class="detail-text">{{ interviewDetail.reference_answer }}</p>
          </section>
          <section class="detail-block">
            <h4>追问提示</h4>
            <p class="detail-text">{{ interviewDetail.follow_up_hint || '暂无' }}</p>
          </section>
        </template>

        <el-empty v-else-if="!detailLoading" description="题目详情加载失败" :image-size="64" />
      </div>
    </el-drawer>

    <el-dialog
      v-model="reviewVisible"
      title="审核题目"
      width="520px"
      :close-on-click-modal="false"
    >
      <p v-if="reviewTarget" class="review-question">{{ reviewTarget.title }}</p>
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

    <el-dialog
      v-model="importVisible"
      :title="`Excel 导入 · ${activeTab === 'practice' ? '刷题题库' : '面试题库'}`"
      width="720px"
      :close-on-click-modal="false"
      @closed="resetImportDialog"
    >
      <div class="import-toolbar">
        <el-button :icon="Download" :loading="templateLoading" @click="downloadTemplate">
          下载导入模板
        </el-button>
        <span class="muted">单次最多 500 行，文件 ≤5MB；导入只产生草稿。</span>
      </div>

      <el-upload
        drag
        :auto-upload="false"
        :limit="1"
        accept=".xlsx"
        :file-list="importFileList"
        :on-change="handleImportFileChange"
        :on-remove="handleImportFileRemove"
      >
        <div class="import-drop">
          <el-icon :size="28"><Upload /></el-icon>
          <p>将 .xlsx 文件拖到此处，或点击选择文件</p>
        </div>
      </el-upload>

      <div class="import-actions">
        <el-button type="primary" :loading="importLoading" @click="startImport">开始导入</el-button>
      </div>

      <template v-if="importResult">
        <div class="import-result">
          <div class="import-result-head">
            <el-tag :type="importStatusTag(importResult.batch.status)" effect="light">
              {{ importStatusLabel(importResult.batch.status) }}
            </el-tag>
            <strong>{{ importResult.batch.message }}</strong>
          </div>
          <div class="import-counts">
            <span>总行数 <b>{{ importResult.batch.total_rows }}</b></span>
            <span>成功 <b>{{ importResult.batch.success_rows }}</b></span>
            <span>失败 <b>{{ importResult.batch.error_rows }}</b></span>
          </div>
          <el-button
            v-if="importResult.batch.error_report_url"
            link
            type="primary"
            tag="a"
            :href="importResult.batch.error_report_url"
            target="_blank"
            rel="noopener"
          >
            下载错误报告
          </el-button>
        </div>

        <el-table
          v-if="importResult.errors.length"
          :data="importResult.errors.slice(0, 20)"
          size="small"
          class="import-error-table"
        >
          <el-table-column label="行号" width="70">
            <template #default="{ row }">{{ row.row_no }}</template>
          </el-table-column>
          <el-table-column label="错误" min-width="420">
            <template #default="{ row }">{{ importErrorText(row) }}</template>
          </el-table-column>
        </el-table>
        <p v-if="importResult.errors.length > 20" class="muted import-more">
          仅展示前 20 条错误，完整明细请下载错误报告。
        </p>
      </template>

      <template #footer>
        <el-button @click="importVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.question-stem {
  display: -webkit-box;
  overflow: hidden;
  color: var(--ink);
  font-size: 13px;
  line-height: 1.55;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.question-main {
  color: var(--ink);
  font-size: 12px;
}

.question-sub {
  margin-top: 3px;
  color: var(--muted);
  font-size: 12px;
}

.question-empty-desc {
  margin-top: 2px;
  color: var(--muted);
  font-size: 12px;
}

.form-grid-2 {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

.parse-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 18px;
  padding: 12px 14px;
  border: 1px dashed var(--line);
  border-radius: 10px;
  background: var(--surface-2);
}

.parse-toolbar .muted {
  font-size: 12px;
  line-height: 1.5;
}

.parse-upload {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.parse-preview {
  display: block;
  max-width: 100%;
  max-height: 360px;
  margin-top: 14px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fff;
  object-fit: contain;
}

.parse-hint {
  margin-top: 10px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.5;
}

.option-editor {
  display: flex;
  width: 100%;
  flex-direction: column;
  gap: 8px;
}

.option-editor-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.option-letter {
  display: inline-grid;
  width: 24px;
  height: 24px;
  flex: none;
  place-items: center;
  border-radius: 6px;
  background: var(--brand-50);
  color: var(--brand);
  font-size: 12px;
  font-weight: 700;
}

.judgment-options {
  display: grid;
  width: 100%;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.question-detail {
  min-height: 240px;
}

.detail-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 14px;
}

.detail-block {
  margin-top: 18px;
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

.detail-block h4 + .detail-text,
.detail-block h4 + .detail-list {
  margin-top: 8px;
}

.detail-text {
  color: var(--ink);
  font-size: 13px;
  line-height: 1.75;
  white-space: pre-wrap;
  word-break: break-word;
}

.detail-option {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 6px 0;
  color: var(--ink-2);
  font-size: 13px;
}

.detail-option.correct {
  color: var(--aqua);
  font-weight: 650;
}

.detail-answer {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid var(--line-2);
  color: var(--ink);
  font-size: 13px;
  font-weight: 600;
}

.detail-list {
  padding-left: 18px;
  color: var(--ink-2);
  font-size: 13px;
  line-height: 1.8;
}

.mt-12 {
  margin-top: 12px;
}

.detail-reject {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: var(--radius-sm);
  background: var(--red-50);
  color: var(--red);
  font-size: 12px;
}

.review-question {
  display: -webkit-box;
  overflow: hidden;
  margin-bottom: 14px;
  padding: 12px 14px;
  border-radius: var(--radius-sm);
  background: var(--surface-2);
  color: var(--ink-2);
  font-size: 13px;
  line-height: 1.6;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
}

.import-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
  font-size: 12px;
}

.import-drop {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  color: var(--muted);
  font-size: 12px;
}

.import-drop p {
  margin: 0;
}

.import-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.import-result {
  margin-top: 16px;
  padding: 14px 16px;
  border: 1px solid var(--line-2);
  border-radius: var(--radius-sm);
  background: var(--surface-2);
}

.import-result-head {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
}

.import-counts {
  display: flex;
  gap: 18px;
  margin-top: 10px;
  color: var(--ink-3);
  font-size: 12px;
}

.import-counts b {
  color: var(--ink);
}

.import-error-table {
  margin-top: 12px;
}

.import-more {
  margin-top: 8px;
  font-size: 12px;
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