<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  ArrowLeft,
  ChatDotRound,
  CircleCheck,
  DataAnalysis,
  EditPen,
  RefreshRight,
  View,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import SectionTabs from '@/components/common/SectionTabs.vue'
import AiChatDialog from '@/components/student/AiChatDialog.vue'
import AiDiagnosisDialog from '@/components/student/AiDiagnosisDialog.vue'
import {
  createPracticeSession,
  diagnoseWrongQuestions,
  explainWrongQuestion,
  fetchWrongQuestionDetail,
  fetchWrongQuestions,
} from '@/api/studentPractice'
import { describeApiError } from '@/types/api/common'
import type {
  WrongQuestionAiDiagnosisResult,
  WrongQuestionDetail,
  WrongQuestionGroup,
} from '@/types/api/practice'
import {
  difficultyLabel,
  formatAnswerValue,
  formatDateTime,
  optionLetter,
  questionTypeLabel,
} from '@/utils/practice'

const router = useRouter()

const groups = ref<WrongQuestionGroup[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = 20
const courseFilter = ref('')
const courseOptions = ref<Array<{ id: string; name: string }>>([])
const selected = ref<string[]>([])
const selectionMode = ref(false)
const loading = ref(false)
const starting = ref(false)
const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<WrongQuestionDetail | null>(null)

const aiDialogVisible = ref(false)
const aiLoading = ref(false)
const aiError = ref('')
const aiQuestionId = ref('')
const aiModelName = ref('')
const aiMessages = ref<Array<{ role: 'ai' | 'user'; content: string }>>([])
const aiSuggestions = ['再举一个例子', '这个知识点常见坑是什么？', '帮我总结成一句话']

const diagnosisVisible = ref(false)
const diagnosisLoading = ref(false)
const diagnosis = ref<WrongQuestionAiDiagnosisResult | null>(null)
const diagnosisError = ref('')

const selectedCount = computed(() => selected.value.length)
const hasData = computed(() => groups.value.length > 0)
const detailTitle = computed(() => {
  if (!detail.value) {
    return '错题解析'
  }
  return `${detail.value.question.course_name} · ${questionTypeLabel(detail.value.question.type)}`
})

async function load(): Promise<void> {
  selectionMode.value = false
  selected.value = []
  loading.value = true
  try {
    const result = await fetchWrongQuestions({
      course_id: courseFilter.value || undefined,
      page: page.value,
      page_size: pageSize,
    })
    groups.value = result.data.groups
    total.value = result.meta.total
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    loading.value = false
  }
}

async function loadCourseOptions(): Promise<void> {
  try {
    const result = await fetchWrongQuestions({ page: 1, page_size: 100 })
    const seen = new Set<string>()
    const options: Array<{ id: string; name: string }> = []
    for (const group of result.data.groups) {
      if (!seen.has(group.course_id)) {
        seen.add(group.course_id)
        options.push({ id: group.course_id, name: group.course_name })
      }
    }
    courseOptions.value = options
  } catch {
    courseOptions.value = []
  }
}

function groupIds(group: WrongQuestionGroup): string[] {
  return group.questions.map((item) => item.question.id)
}

function allSelected(group: WrongQuestionGroup): boolean {
  const ids = groupIds(group)
  return ids.length > 0 && ids.every((id) => selected.value.includes(id))
}

function toggleGroup(group: WrongQuestionGroup): void {
  const ids = groupIds(group)
  if (allSelected(group)) {
    selected.value = selected.value.filter((id) => !ids.includes(id))
  } else {
    selected.value = Array.from(new Set([...selected.value, ...ids]))
  }
}

function toggleQuestion(id: string): void {
  if (selected.value.includes(id)) {
    selected.value = selected.value.filter((item) => item !== id)
  } else {
    selected.value = [...selected.value, id]
  }
}

function enterSelection(): void {
  selected.value = []
  selectionMode.value = true
}

function exitSelection(): void {
  selectionMode.value = false
  selected.value = []
}

function selectAllVisible(): void {
  selected.value = Array.from(
    new Set(groups.value.flatMap((group) => groupIds(group))),
  )
}

function clearSelection(): void {
  selected.value = []
}

function onQuestionClick(questionId: string): void {
  if (selectionMode.value) {
    toggleQuestion(questionId)
    return
  }
  void openDetail(questionId)
}

async function startPractice(payload: {
  question_ids?: string[]
  scope_id?: string
}): Promise<void> {
  if (starting.value) {
    return
  }
  starting.value = true
  try {
    const created = await createPracticeSession({
      mode: 'wrong',
      order: 'random',
      question_ids: payload.question_ids ?? null,
      scope_id: payload.scope_id ?? null,
    })
    await router.push({ path: '/practice/quiz', query: { session_id: created.session.id } })
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    starting.value = false
  }
}

function practiceSelected(): void {
  if (!selected.value.length) {
    return
  }
  void startPractice({ question_ids: selected.value })
}

function practiceAll(): void {
  void startPractice({ scope_id: courseFilter.value || undefined })
}

function practiceGroup(group: WrongQuestionGroup): void {
  void startPractice({ scope_id: group.course_id })
}

async function openDetail(questionId: string): Promise<void> {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    detail.value = await fetchWrongQuestionDetail(questionId)
  } catch (error) {
    detailVisible.value = false
    ElMessage.error(describeApiError(error))
  } finally {
    detailLoading.value = false
  }
}

async function openAiExplain(questionId: string): Promise<void> {
  aiQuestionId.value = questionId
  aiDialogVisible.value = true
  aiMessages.value = []
  aiError.value = ''
  aiModelName.value = ''
  aiLoading.value = true
  try {
    const result = await explainWrongQuestion(questionId, {})
    aiModelName.value = result.model_name
    aiMessages.value = [{ role: 'ai', content: result.content }]
  } catch (error) {
    aiError.value = describeApiError(error)
  } finally {
    aiLoading.value = false
  }
}

async function sendAiQuestion(text: string): Promise<void> {
  const question = text.trim()
  if (!question || !aiQuestionId.value || aiLoading.value) {
    return
  }
  aiMessages.value.push({ role: 'user', content: question })
  aiError.value = ''
  aiLoading.value = true
  try {
    const result = await explainWrongQuestion(aiQuestionId.value, { question })
    aiModelName.value = result.model_name
    aiMessages.value.push({ role: 'ai', content: result.content })
  } catch (error) {
    aiError.value = describeApiError(error)
  } finally {
    aiLoading.value = false
  }
}

function retryAiExplain(): void {
  if (aiQuestionId.value) {
    void openAiExplain(aiQuestionId.value)
  }
}

function openDiagnosis(): void {
  diagnosisVisible.value = true
  void loadDiagnosis()
}

async function loadDiagnosis(): Promise<void> {
  diagnosisLoading.value = true
  diagnosisError.value = ''
  try {
    diagnosis.value = await diagnoseWrongQuestions({
      course_id: courseFilter.value || undefined,
    })
  } catch (error) {
    diagnosis.value = null
    diagnosisError.value = describeApiError(error)
  } finally {
    diagnosisLoading.value = false
  }
}

function detailOptionCorrect(optionIndex: number): boolean {
  const question = detail.value?.question
  if (!question) {
    return false
  }
  if (question.type === 'multiple') {
    return Array.isArray(question.answer) && question.answer.map(Number).includes(optionIndex)
  }
  return Number(question.answer) === optionIndex
}

function practiceDetailQuestion(): void {
  if (!detail.value) {
    return
  }
  const questionId = detail.value.question.id
  detailVisible.value = false
  void startPractice({ question_ids: [questionId] })
}

watch(courseFilter, () => {
  page.value = 1
  void load()
})

onMounted(() => {
  void loadCourseOptions()
  void load()
})
</script>

<template>
  <div class="page wrong-page">
    <PageHeader title="错题本">
      <template #title>
        <SectionTabs section="wrong-book" />
      </template>
      <template #actions>
        <el-button :icon="ArrowLeft" @click="router.push('/practice')">返回刷题</el-button>
        <el-button :icon="EditPen" type="primary" plain :disabled="!hasData" @click="practiceAll">
          全部重练
        </el-button>
      </template>
    </PageHeader>

    <section class="wrong-toolbar surface-card">
      <div class="toolbar-left">
        <el-select
          v-model="courseFilter"
          placeholder="按课程筛选"
          clearable
          class="course-select"
        >
          <el-option
            v-for="course in courseOptions"
            :key="course.id"
            :label="course.name"
            :value="course.id"
          />
        </el-select>
        <span class="muted">共 {{ total }} 道错题</span>
      </div>
      <div class="toolbar-right">
        <el-button
          v-if="!selectionMode"
          :icon="DataAnalysis"
          :disabled="!hasData"
          @click="openDiagnosis"
        >
          AI 薄弱点诊断
        </el-button>
        <template v-if="!selectionMode">
          <el-button :icon="CircleCheck" :disabled="!hasData" @click="enterSelection">
            批量选择
          </el-button>
        </template>
        <template v-else>
          <span class="selected-count">已选 {{ selectedCount }} 题</span>
          <el-button @click="selectAllVisible" :disabled="!groups.length">
            全选本页
          </el-button>
          <el-button @click="clearSelection" :disabled="!selectedCount">清空</el-button>
          <el-button
            type="primary"
            :icon="RefreshRight"
            :disabled="!selectedCount"
            :loading="starting"
            @click="practiceSelected"
          >
            重练选中
          </el-button>
          <el-button @click="exitSelection">退出选择</el-button>
        </template>
      </div>
    </section>

    <div v-loading="loading" class="wrong-list">
      <el-empty v-if="!loading && !hasData" description="错题本还是空的，先去刷题吧">
        <el-button type="primary" @click="router.push('/practice')">去刷题</el-button>
      </el-empty>

      <section v-for="group in groups" :key="group.course_id" class="wrong-group surface-card">
        <header class="group-head">
          <div class="group-title">
            <el-checkbox
              v-if="selectionMode"
              :model-value="allSelected(group)"
              :indeterminate="selected.some((id) => groupIds(group).includes(id)) && !allSelected(group)"
              @change="toggleGroup(group)"
            />
            <div>
              <h2>{{ group.course_name }}</h2>
              <span class="muted">{{ group.count }} 道错题</span>
            </div>
          </div>
          <el-button
            v-if="!selectionMode"
            link
            type="primary"
            :disabled="starting"
            @click="practiceGroup(group)"
          >
            重练本课程
          </el-button>
        </header>

        <div class="question-list">
          <div
            v-for="item in group.questions"
            :key="item.question.id"
            class="question-row"
            :class="{
              selected: selectionMode && selected.includes(item.question.id),
              selectable: selectionMode,
            }"
            @click="onQuestionClick(item.question.id)"
          >
            <el-checkbox
              v-if="selectionMode"
              :model-value="selected.includes(item.question.id)"
              @click.stop
              @change="toggleQuestion(item.question.id)"
            />
            <div class="question-body">
              <div class="question-meta">
                <el-tag size="small" effect="plain">{{ questionTypeLabel(item.question.type) }}</el-tag>
                <span class="muted">最近答错 {{ formatDateTime(item.last_wrong_at) }}</span>
              </div>
              <p class="question-stem">{{ item.question.stem }}</p>
            </div>
            <el-button
              link
              type="primary"
              :icon="View"
              class="detail-link"
              @click.stop="openDetail(item.question.id)"
            >
              查看解析
            </el-button>
          </div>
        </div>
      </section>
    </div>

    <div v-if="total > pageSize" class="wrong-pager">
      <el-pagination
        v-model:current-page="page"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        @current-change="load"
      />
    </div>

    <el-dialog
      v-model="detailVisible"
      :title="detailTitle"
      width="900px"
      align-center
      append-to-body
      class="detail-dialog"
      :close-on-click-modal="false"
    >
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="detail">
          <div class="detail-head">
            <div class="detail-meta">
              <el-tag effect="plain">{{ questionTypeLabel(detail.question.type) }}</el-tag>
              <el-tag effect="plain" type="info">{{ difficultyLabel(detail.question.difficulty) }}</el-tag>
              <span class="muted">最近答错 {{ formatDateTime(detail.last_wrong_at) }}</span>
            </div>
          </div>

          <pre class="detail-stem">{{ detail.question.stem }}</pre>

          <div v-if="detail.question.options?.length" class="detail-options">
            <div
              v-for="(option, optionIndex) in detail.question.options || []"
              :key="optionIndex"
              class="detail-option"
              :class="{ correct: detailOptionCorrect(optionIndex) }"
            >
              <span class="option-letter">{{ optionLetter(optionIndex) }}</span>
              <span class="option-text">{{ option }}</span>
              <span v-if="detailOptionCorrect(optionIndex)" class="option-flag">正确答案</span>
            </div>
          </div>

          <div class="detail-blocks">
            <section class="detail-block answer-block">
              <h4>正确答案</h4>
              <p class="detail-answer">
                {{ formatAnswerValue(detail.question.type, detail.question.answer, detail.question.options) }}
              </p>
            </section>

            <section v-if="detail.question.explanation" class="detail-block">
              <h4>解析</h4>
              <p class="detail-text">{{ detail.question.explanation }}</p>
            </section>

            <section
              v-if="detail.question.type === 'short' && detail.question.score_points?.length"
              class="detail-block"
            >
              <h4>得分点</h4>
              <ul class="score-point-list">
                <li v-for="point in detail.question.score_points" :key="point">{{ point }}</li>
              </ul>
            </section>
          </div>
        </template>
      </div>

      <template #footer>
        <div class="detail-footer">
          <el-button
            :icon="ChatDotRound"
            :disabled="!detail"
            @click="detail && openAiExplain(detail.question.id)"
          >
            问 AI
          </el-button>
          <el-button type="primary" :icon="RefreshRight" :disabled="!detail" @click="practiceDetailQuestion">
            重练本题
          </el-button>
        </div>
      </template>
    </el-dialog>

    <AiChatDialog
      v-model="aiDialogVisible"
      title="AI 错题讲解"
      subtitle="结合题目、解析和你的最近作答"
      :messages="aiMessages"
      :loading="aiLoading"
      :error="aiError"
      :model-name="aiModelName"
      :suggestions="aiSuggestions"
      @send="sendAiQuestion"
      @retry="retryAiExplain"
    />

    <AiDiagnosisDialog
      v-model="diagnosisVisible"
      :diagnosis="diagnosis"
      :loading="diagnosisLoading"
      :error="diagnosisError"
      @retry="loadDiagnosis"
    />
  </div>
</template>

<style scoped>
.wrong-page {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.wrong-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 18px 22px;
  border-radius: 16px;
}

.toolbar-left,
.toolbar-right {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
}

.course-select {
  width: 280px;
}

.selected-count {
  font-size: 13px;
  color: var(--brand-700);
}

.wrong-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 200px;
}

.wrong-group {
  padding: 20px 24px 12px;
  border-radius: 16px;
}

.group-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line-2);
}

.group-title {
  display: flex;
  align-items: center;
  gap: 12px;
}

.group-title h2 {
  font-size: 15px;
  font-weight: 650;
}

.group-title span {
  font-size: 12px;
}

.question-list {
  display: flex;
  flex-direction: column;
}

.question-row {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 17px 14px;
  border-radius: var(--radius-sm);
  border-bottom: 1px solid var(--line-2);
  cursor: pointer;
  transition: background var(--motion-fast) var(--ease-out),
    box-shadow var(--motion-fast) var(--ease-out);
}

.question-row:last-child {
  border-bottom: none;
}

.question-row:hover {
  background: var(--surface-2);
}

.question-row.selected {
  background: var(--brand-50);
  box-shadow: inset 3px 0 var(--brand);
}

.question-body {
  flex: 1;
  min-width: 0;
}

.question-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
}

.question-stem {
  margin-top: 7px;
  font-size: 14px;
  line-height: 1.75;
  color: var(--ink-2);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  word-break: break-word;
}

.detail-link {
  flex: none;
  margin-top: 6px;
}

.wrong-pager {
  display: flex;
  justify-content: flex-end;
}

.detail-body {
  min-height: 0;
}

.detail-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.detail-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}

.detail-stem {
  margin: 20px 0;
  font-family: var(--font);
  font-size: 17px;
  line-height: 1.85;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--ink);
}

.detail-options {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.detail-option {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  border: 1px solid var(--line-2);
  border-radius: var(--radius-sm);
  background: var(--surface-2);
  font-size: 14px;
  color: var(--ink-2);
}

.detail-option.correct {
  border-color: rgba(27, 175, 122, 0.4);
  background: var(--aqua-50);
  color: var(--ink);
}

.option-letter {
  display: inline-grid;
  place-items: center;
  width: 22px;
  height: 22px;
  border-radius: 6px;
  border: 1px solid var(--line);
  background: var(--surface);
  font-size: 12px;
  font-weight: 650;
  flex: none;
}

.option-text {
  flex: 1;
  line-height: 1.6;
}

.option-flag {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--aqua-50);
  color: var(--aqua);
}

.detail-blocks {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 20px;
}

.detail-block {
  padding: 16px 18px;
  border: 1px solid var(--line-2);
  border-radius: 12px;
  background: var(--surface-2);
}

.detail-block h4 {
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 500;
  color: var(--ink-3);
}

.detail-answer {
  font-size: 15px;
  font-weight: 600;
  line-height: 1.6;
  color: var(--aqua);
}

.detail-text {
  font-size: 14px;
  line-height: 1.8;
  color: var(--ink-2);
  white-space: pre-wrap;
  word-break: break-word;
}

.score-point-list {
  margin: 0;
  padding-left: 18px;
  font-size: 13px;
  line-height: 1.9;
  color: var(--ink-2);
}

@media (max-width: 1080px) {
  .wrong-toolbar {
    flex-direction: column;
    align-items: stretch;
  }

  .course-select {
    width: 100%;
  }
}

:global(.detail-dialog) {
  display: flex;
  flex-direction: column;
  max-height: calc(100vh - 48px);
  border-radius: 18px;
}

:global(.detail-dialog .el-dialog__header),
:global(.detail-dialog .el-dialog__footer) {
  flex: none;
}

:global(.detail-dialog .el-dialog__body) {
  flex: 1 1 auto;
  min-height: 0;
  max-height: none;
  overflow-y: auto;
}

.detail-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

@media (max-width: 760px) {
  .detail-options {
    grid-template-columns: 1fr;
  }

  .detail-head {
    align-items: flex-start;
    flex-direction: column;
  }
}

@media (max-width: 640px) {
  .wrong-group {
    padding: 16px 14px 8px;
  }

  .group-head {
    align-items: flex-start;
  }

  .question-row {
    flex-wrap: wrap;
    padding: 15px 8px;
  }

  .question-body {
    flex-basis: calc(100% - 40px);
  }

  .detail-link {
    margin: 0 0 0 38px;
  }

  .toolbar-right {
    gap: 8px;
  }
}
</style>
