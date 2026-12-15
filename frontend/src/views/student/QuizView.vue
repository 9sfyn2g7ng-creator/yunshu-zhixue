<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Clock } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  discardEmptyPracticeSession,
  fetchPracticeSession,
  pausePracticeTimer,
  resumePracticeTimer,
  saveAllPracticeAnswers,
  savePracticeAnswer,
  submitPracticeSession,
} from '@/api/studentPractice'
import { getAccessToken } from '@/api/session'
import { describeApiError } from '@/types/api/common'
import type {
  PracticeAnswerFeedback,
  PracticeQuestion,
  PracticeSession,
} from '@/types/api/practice'
import {
  PRACTICE_MODE_LABELS,
  difficultyLabel,
  formatClock,
  isAnsweredValue,
  optionLetter,
  questionTypeLabel,
} from '@/utils/practice'

const route = useRoute()
const router = useRouter()

const sessionId = computed(() => String(route.query.session_id || ''))
const session = ref<PracticeSession | null>(null)
const loading = ref(true)
const index = ref(0)
const answers = reactive<Record<string, unknown>>({})
const feedback = reactive<Record<string, PracticeAnswerFeedback | null>>({})
const submitting = ref(false)
const manualSaving = ref(false)
const autoSubmitted = ref(false)

const timerBase = ref(0)
const timerRunning = ref(false)
const resumedAt = ref(0)
const now = ref(Date.now())
let tickHandle: number | undefined
const saveHandles: Record<string, number> = {}

const questions = computed(() => session.value?.questions ?? [])
const total = computed(() => questions.value.length)
const currentQuestion = computed<PracticeQuestion | null>(() => questions.value[index.value] ?? null)
const currentFeedback = computed(() =>
  currentQuestion.value ? feedback[currentQuestion.value.id] : null,
)
const isExam = computed(() => session.value?.mode === 'exam')
const answeredCount = computed(
  () =>
    questions.value.filter((question) => isAnsweredValue(question.type, answers[question.id]))
      .length,
)
const progressPercent = computed(() =>
  total.value === 0 ? 0 : Math.round((answeredCount.value / total.value) * 100),
)

const currentAnswer = computed<any>({
  get: () => (currentQuestion.value ? answers[currentQuestion.value.id] : null),
  set: (value) => {
    if (currentQuestion.value) {
      answers[currentQuestion.value.id] = value
    }
  },
})

const displayedElapsed = computed(
  () => timerBase.value + (timerRunning.value ? Math.max(0, now.value - resumedAt.value) : 0),
)

const deadline = computed(() => {
  const value = session.value?.deadline_at
  return value ? new Date(value).getTime() : 0
})
const remainingMs = computed(() => (deadline.value ? Math.max(0, deadline.value - now.value) : 0))
const timeText = computed(() =>
  isExam.value ? formatClock(remainingMs.value) : formatClock(displayedElapsed.value),
)
const timeDanger = computed(() => isExam.value && remainingMs.value > 0 && remainingMs.value < 5 * 60 * 1000)

async function load(): Promise<void> {
  if (!sessionId.value) {
    await router.replace('/practice')
    return
  }
  loading.value = true
  try {
    const data = await fetchPracticeSession(sessionId.value)
    session.value = data
    index.value = Math.min(Math.max(0, data.current_index), Math.max(0, data.questions.length - 1))
    for (const question of data.questions) {
      answers[question.id] =
        question.type === 'multiple' ? [] : question.type === 'short' ? '' : null
    }
    for (const draft of data.answers) {
      const question = data.questions.find((item) => item.id === draft.question_id)
      if (!question) continue
      if (question.type === 'multiple') {
        answers[question.id] = Array.isArray(draft.answer_value) ? draft.answer_value : []
      } else if (question.type === 'short') {
        answers[question.id] = typeof draft.answer_value === 'string' ? draft.answer_value : ''
      } else {
        answers[question.id] = draft.answer_value ?? null
      }
      feedback[question.id] = draft.feedback
    }
    if (data.status === 'submitted') {
      await router.replace({ path: '/practice/result', query: { session_id: data.id } })
      return
    }
    if (data.status === 'expired') {
      ElMessage.warning('该轮练习已过期，请重新开始')
      await router.replace('/practice')
      return
    }
    startTick()
    if (!isExam.value) {
      await startTimer()
    }
  } catch (error) {
    ElMessage.error(describeApiError(error))
    await router.replace('/practice')
  } finally {
    loading.value = false
  }
}

function startTick(): void {
  if (tickHandle) {
    window.clearInterval(tickHandle)
  }
  now.value = Date.now()
  tickHandle = window.setInterval(() => {
    now.value = Date.now()
    if (isExam.value && remainingMs.value <= 0 && !autoSubmitted.value && !submitting.value) {
      autoSubmitted.value = true
      ElMessage.warning('考试时间已到，正在自动交卷')
      void doSubmit(true)
    }
  }, 1000)
}

async function startTimer(): Promise<void> {
  if (!session.value || isExam.value) {
    return
  }
  try {
    const state = await resumePracticeTimer(session.value.id)
    timerBase.value = state.elapsed_ms
    resumedAt.value = Date.now()
    timerRunning.value = true
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

async function pauseTimerSilently(): Promise<void> {
  if (!session.value || isExam.value || !timerRunning.value) {
    return
  }
  try {
    const state = await pausePracticeTimer(session.value.id)
    timerBase.value = state.elapsed_ms
    timerRunning.value = false
  } catch {
    // 离开页面时暂停失败不阻断导航，服务端仍会在提交时结算。
  }
}

function onVisibilityChange(): void {
  if (!session.value || isExam.value) {
    return
  }
  if (document.hidden) {
    void pauseTimerSilently()
  } else {
    void startTimer()
  }
}

function sendPauseBeacon(): void {
  if (!session.value || isExam.value || !timerRunning.value) {
    return
  }
  const token = getAccessToken('student')
  if (!token) {
    return
  }
  void fetch(`/api/v1/practice-sessions/${session.value.id}/timer/pause`, {
    method: 'POST',
    keepalive: true,
    headers: { Authorization: `Bearer ${token}` },
  }).catch(() => undefined)
}

function queueSave(question: PracticeQuestion): void {
  if (saveHandles[question.id]) {
    window.clearTimeout(saveHandles[question.id])
  }
  saveHandles[question.id] = window.setTimeout(() => {
    delete saveHandles[question.id]
    void persistAnswer(question, index.value)
  }, 450)
}

function onAnswerInput(): void {
  if (currentQuestion.value) {
    queueSave(currentQuestion.value)
  }
}

function payableValue(question: PracticeQuestion, value: unknown): unknown {
  if (question.type === 'multiple') {
    return Array.isArray(value) ? value : []
  }
  if (question.type === 'short') {
    return typeof value === 'string' ? value : ''
  }
  return value ?? null
}

async function persistAnswer(question: PracticeQuestion, currentIndex: number): Promise<void> {
  if (!session.value) {
    return
  }
  try {
    const result = await savePracticeAnswer(session.value.id, question.id, {
      answer_value: payableValue(question, answers[question.id]),
      current_index: currentIndex,
    })
    if (question.type === 'multiple' && !Array.isArray(result.answer_value)) {
      answers[question.id] = []
    } else {
      answers[question.id] = result.answer_value
    }
    feedback[question.id] = result.feedback
    session.value.current_index = currentIndex
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

async function saveAllAnswers(): Promise<void> {
  if (!session.value || manualSaving.value || submitting.value) {
    return
  }
  const items = questions.value
    .map((question) => ({
      question,
      value: payableValue(question, answers[question.id]),
    }))
    .filter((item) => isAnsweredValue(item.question.type, item.value))
    .map((item) => ({
      question_id: item.question.id,
      answer_value: item.value,
    }))
  if (!items.length) {
    ElMessage.warning('本轮还没有作答任何题目')
    return
  }
  for (const [questionId, handle] of Object.entries(saveHandles)) {
    window.clearTimeout(handle)
    delete saveHandles[questionId]
  }
  manualSaving.value = true
  try {
    const result = await saveAllPracticeAnswers(session.value.id, {
      answers: items,
      current_index: index.value,
    })
    if (session.value) {
      session.value.current_index = index.value
    }
    ElMessage.success(`已保存本轮 ${result.saved_count} 道题`)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    manualSaving.value = false
  }
}

async function discardEmpty(): Promise<void> {
  if (!session.value || session.value.status !== 'in_progress') {
    return
  }
  // 只要本轮有人工作答，就不在退出时删除；保存请求可能仍在进行。
  if (answeredCount.value > 0 || manualSaving.value) {
    return
  }
  try {
    await discardEmptyPracticeSession(session.value.id)
  } catch {
    // 退出时清理失败不阻断导航；空记录仍会被练习历史过滤。
  }
}

async function flushPending(currentIndex: number): Promise<void> {
  const pending = Object.keys(saveHandles)
  for (const questionId of pending) {
    window.clearTimeout(saveHandles[questionId])
    delete saveHandles[questionId]
    const question = questions.value.find((item) => item.id === questionId)
    if (question) {
      await persistAnswer(question, currentIndex)
    }
  }
}

async function go(target: number): Promise<void> {
  if (target < 0 || target >= total.value || target === index.value) {
    return
  }
  const previous = currentQuestion.value
  index.value = target
  if (previous && saveHandles[previous.id]) {
    window.clearTimeout(saveHandles[previous.id])
    delete saveHandles[previous.id]
    void persistAnswer(previous, target)
  }
  const next = currentQuestion.value
  if (next) {
    void persistAnswer(next, target)
  }
}

function previous(): void {
  void go(index.value - 1)
}

function next(): void {
  void go(index.value + 1)
}

async function confirmSubmit(): Promise<void> {
  if (submitting.value) {
    return
  }
  const unanswered = total.value - answeredCount.value
  const message =
    unanswered > 0
      ? `还有 ${unanswered} 题未作答，未答题按 0 分计。提交后不可修改，确认提交吗？`
      : '提交后不可修改答案，确认提交吗？'
  try {
    await ElMessageBox.confirm(message, isExam.value ? '交卷确认' : '提交练习', {
      type: 'warning',
      confirmButtonText: '确认提交',
      cancelButtonText: '继续作答',
      closeOnClickModal: false,
    })
  } catch {
    return
  }
  await doSubmit(false)
}

async function doSubmit(auto: boolean): Promise<void> {
  if (submitting.value || !session.value) {
    return
  }
  submitting.value = true
  try {
    if (!auto) {
      await flushPending(index.value)
      if (!isExam.value) {
        await pauseTimerSilently()
      }
    }
    await submitPracticeSession(session.value.id)
    if (tickHandle) {
      window.clearInterval(tickHandle)
      tickHandle = undefined
    }
    await router.replace({ path: '/practice/result', query: { session_id: session.value.id } })
  } catch (error) {
    ElMessage.error(describeApiError(error))
    submitting.value = false
  }
}

async function exitQuiz(): Promise<void> {
  await pauseTimerSilently()
  await flushPending(index.value)
  await discardEmpty()
  await router.push('/practice')
}

function optionIndex(offset: number): number {
  return offset
}

onMounted(() => {
  document.addEventListener('visibilitychange', onVisibilityChange)
  window.addEventListener('pagehide', sendPauseBeacon)
  void load()
})

onBeforeUnmount(() => {
  document.removeEventListener('visibilitychange', onVisibilityChange)
  window.removeEventListener('pagehide', sendPauseBeacon)
  if (tickHandle) {
    window.clearInterval(tickHandle)
    tickHandle = undefined
  }
  for (const handle of Object.values(saveHandles)) {
    window.clearTimeout(handle)
  }
  void pauseTimerSilently()
  void discardEmpty()
})
</script>

<template>
  <div class="quiz-page" v-loading="loading">
    <header class="quiz-top">
      <div class="quiz-heading">
        <el-button
          :icon="ArrowLeft"
          circle
          aria-label="退出答题"
          title="退出答题"
          @click="exitQuiz"
        />
        <div>
          <h1>{{ session?.title || '答题' }}</h1>
          <div class="quiz-sub">
            <el-tag v-if="session" size="small" effect="plain">
              {{ PRACTICE_MODE_LABELS[session.mode] }}
            </el-tag>
            <span>第 {{ index + 1 }} / {{ total }} 题</span>
            <span>已答 {{ answeredCount }} / {{ total }}</span>
          </div>
        </div>
      </div>
      <div class="quiz-clock" :class="{ danger: timeDanger }">
        <el-icon><Clock /></el-icon>
        <div>
          <span>{{ isExam ? '剩余时间' : '本轮用时' }}</span>
          <strong>{{ timeText }}</strong>
        </div>
        <el-tag v-if="!isExam && !timerRunning" size="small" type="info">已暂停</el-tag>
      </div>
    </header>

    <div class="quiz-body">
      <aside class="quiz-side surface-card">
        <div class="side-head">
          <div>
            <strong>答题卡</strong>
            <span class="muted">已答 {{ answeredCount }} / {{ total }}</span>
          </div>
          <el-progress
            type="circle"
            :percentage="progressPercent"
            :width="54"
            :stroke-width="6"
            aria-label="答题进度"
          />
        </div>
        <div class="nav-grid">
          <button
            v-for="(question, questionIndex) in questions"
            :key="question.id"
            type="button"
            class="nav-item"
            :class="{
              answered: isAnsweredValue(question.type, answers[question.id]),
              current: questionIndex === index,
            }"
            @click="go(questionIndex)"
          >
            {{ questionIndex + 1 }}
          </button>
        </div>
        <div class="side-actions">
          <el-button
            size="large"
            :loading="manualSaving"
            @click="saveAllAnswers"
          >
            保存全部
          </el-button>
          <el-button
            type="primary"
            size="large"
            :loading="submitting"
            @click="confirmSubmit"
          >
            {{ isExam ? '交卷' : '提交练习' }}
          </el-button>
        </div>
        <p class="side-hint">保存全部会保存本轮所有已作答题目；提交后不可修改。</p>
      </aside>

      <main v-if="currentQuestion" class="quiz-main surface-card">
        <div class="question-head">
          <div class="question-tags">
            <el-tag effect="dark">{{ questionTypeLabel(currentQuestion.type) }}</el-tag>
            <el-tag effect="plain">{{ difficultyLabel(currentQuestion.difficulty) }}</el-tag>
            <el-tag v-if="currentFeedback" :type="currentFeedback.is_correct ? 'success' : 'danger'" effect="plain">
              {{ currentFeedback.is_correct ? '回答正确' : '回答错误' }}
            </el-tag>
          </div>
          <span class="muted">第 {{ index + 1 }} 题</span>
        </div>

        <pre class="question-stem">{{ currentQuestion.stem }}</pre>

        <div class="answer-area">
          <el-radio-group
            v-if="currentQuestion.type === 'judgment' || currentQuestion.type === 'single'"
            v-model="currentAnswer"
            class="option-group"
            @change="onAnswerInput"
          >
            <el-radio
              v-for="(option, optionIndexValue) in currentQuestion.options || []"
              :key="optionIndexValue"
              :value="optionIndex(optionIndexValue)"
              class="option-item"
            >
              <span class="option-letter">{{ optionLetter(optionIndexValue) }}</span>
              <span>{{ option }}</span>
            </el-radio>
          </el-radio-group>

          <el-checkbox-group
            v-else-if="currentQuestion.type === 'multiple'"
            v-model="currentAnswer"
            class="option-group"
            @change="onAnswerInput"
          >
            <el-checkbox
              v-for="(option, optionIndexValue) in currentQuestion.options || []"
              :key="optionIndexValue"
              :value="optionIndex(optionIndexValue)"
              class="option-item"
            >
              <span class="option-letter">{{ optionLetter(optionIndexValue) }}</span>
              <span>{{ option }}</span>
            </el-checkbox>
          </el-checkbox-group>

          <el-input
            v-else
            v-model="currentAnswer"
            type="textarea"
            :rows="8"
            maxlength="5000"
            show-word-limit
            placeholder="请作答，尽量覆盖关键得分点……"
            @input="onAnswerInput"
          />
        </div>

        <el-alert
          v-if="currentFeedback"
          class="feedback"
          :type="currentFeedback.is_correct ? 'success' : 'error'"
          :closable="false"
          show-icon
        >
          <template #title>
            {{ currentFeedback.is_correct ? '回答正确' : '回答错误' }}
            <span class="feedback-score">
              得分 {{ currentFeedback.score }} / {{ currentFeedback.max_score }}
            </span>
          </template>
          <div class="feedback-body">
            <p><strong>正确答案：</strong>{{ currentFeedback.correct_answer }}</p>
            <p v-if="currentFeedback.explanation">
              <strong>解析：</strong>{{ currentFeedback.explanation }}
            </p>
            <div v-if="currentFeedback.score_point_hits?.length" class="feedback-points">
              <span
                v-for="hit in currentFeedback.score_point_hits"
                :key="hit.point"
                class="point"
                :class="{ hit: hit.hit }"
              >
                {{ hit.hit ? '✓' : '×' }} {{ hit.point }}
              </span>
            </div>
            <p v-if="currentFeedback.ai_comment">
              <strong>点评：</strong>{{ currentFeedback.ai_comment }}
            </p>
          </div>
        </el-alert>

        <footer class="question-footer">
          <el-button :disabled="index === 0" @click="previous">上一题</el-button>
          <span class="muted">作答自动保存，可随时切换题目</span>
          <el-button :disabled="index >= total - 1" type="primary" plain @click="next">下一题</el-button>
        </footer>
      </main>

      <el-empty v-else description="题目加载中" />
    </div>
  </div>
</template>

<style scoped>
.quiz-page {
  min-height: calc(100vh - 68px);
  padding: 22px 40px 60px;
  max-width: 1320px;
  margin: 0 auto;
}

.quiz-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 18px;
}

.quiz-heading {
  display: flex;
  align-items: center;
  gap: 14px;
}

.quiz-heading h1 {
  font-size: 20px;
  font-weight: 650;
  letter-spacing: -0.01em;
}

.quiz-sub {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 6px;
  font-size: 13px;
  color: var(--ink-3);
}

.quiz-clock {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  border-radius: var(--radius-md);
  background: var(--surface);
  border: 1px solid var(--line);
  box-shadow: var(--shadow-xs);
  color: var(--ink-2);
}

.quiz-clock > .el-icon {
  font-size: 20px;
  color: var(--brand);
}

.quiz-clock div {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.quiz-clock span {
  font-size: 12px;
  color: var(--ink-3);
}

.quiz-clock strong {
  font-size: 20px;
  font-variant-numeric: tabular-nums;
  letter-spacing: 0.02em;
}

.quiz-clock.danger {
  border-color: var(--red);
  color: var(--red);
}

.quiz-clock.danger > .el-icon,
.quiz-clock.danger strong {
  color: var(--red);
}

.quiz-body {
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr);
  gap: 18px;
  align-items: start;
}

.quiz-side {
  position: sticky;
  top: 92px;
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.side-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.side-head > div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.side-head span {
  font-size: 12px;
}

.nav-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 7px;
}

.nav-item {
  height: 34px;
  border-radius: 8px;
  border: 1px solid var(--line);
  background: var(--surface);
  color: var(--ink-3);
  font-size: 13px;
  cursor: pointer;
  transition: transform 160ms var(--ease-out), border-color 160ms ease, background-color 160ms ease, color 160ms ease, box-shadow 160ms ease;
}

.nav-item:hover {
  transform: translateY(-2px);
  border-color: var(--brand-100);
  box-shadow: var(--shadow-xs);
}

.nav-item.answered {
  border-color: var(--brand-100);
  background: var(--brand-50);
  color: var(--brand-700);
}

.nav-item.current {
  border-color: var(--brand);
  background: var(--el-color-primary-dark-2);
  color: #fff;
  box-shadow: 0 4px 12px rgba(42, 120, 214, 0.3);
}

@media (prefers-reduced-motion: reduce) {
  .nav-item { transition: none; }
  .nav-item:hover { transform: none; }
}

.side-actions {
  display: grid;
  grid-template-columns: 1fr 1.15fr;
  gap: 8px;
}

.side-actions :deep(.el-button) {
  width: 100%;
  margin: 0;
}

.side-hint {
  font-size: 12px;
  line-height: 1.6;
  color: var(--ink-3);
  margin-top: -6px;
}

.quiz-main {
  padding: 26px 30px 20px;
  min-height: 560px;
  display: flex;
  flex-direction: column;
}

.question-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 18px;
}

.question-tags {
  display: flex;
  align-items: center;
  gap: 8px;
}

.question-stem {
  margin: 0;
  font-family: var(--font);
  font-size: 17px;
  line-height: 1.85;
  color: var(--ink);
  white-space: pre-wrap;
  word-break: break-word;
}

.answer-area {
  margin-top: 24px;
  flex: 1;
}

.option-group {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 10px;
  width: 100%;
}

.option-item {
  margin: 0;
  padding: 14px 16px;
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  transition: all 0.15s ease;
  height: auto;
  width: 100%;
  display: flex;
  align-items: flex-start;
  justify-content: flex-start;
  text-align: left;
}

.option-item:hover {
  border-color: var(--brand-100);
  background: var(--brand-50);
}

.option-item :deep(.el-radio__label),
.option-item :deep(.el-checkbox__label) {
  display: inline-flex;
  align-items: baseline;
  justify-content: flex-start;
  flex: 1;
  gap: 10px;
  white-space: normal;
  line-height: 1.6;
  font-size: 14px;
  color: var(--ink-2);
  text-align: left;
}

.option-item :deep(.el-radio__input.is-checked + .el-radio__label),
.option-item :deep(.el-checkbox__input.is-checked + .el-checkbox__label) {
  color: var(--ink);
}

.option-letter {
  display: inline-grid;
  place-items: center;
  width: 24px;
  height: 24px;
  border-radius: 7px;
  background: var(--surface-2);
  border: 1px solid var(--line);
  font-size: 12px;
  font-weight: 650;
  color: var(--ink-3);
  flex: none;
}

.option-item :deep(.el-radio__input.is-checked) + .el-radio__label .option-letter,
.option-item :deep(.el-checkbox__input.is-checked) + .el-checkbox__label .option-letter {
  background: var(--el-color-primary-dark-2);
  border-color: var(--brand);
  color: #fff;
}

.feedback {
  margin-top: 22px;
  border-radius: var(--radius-md);
  align-items: flex-start;
}

.feedback-score {
  margin-left: 10px;
  font-size: 12px;
  font-weight: 500;
  opacity: 0.82;
}

.feedback-body {
  margin-top: 8px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  line-height: 1.7;
}

.feedback-body strong {
  font-weight: 650;
}

.feedback-points {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 4px 0;
}

.point {
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 12px;
  background: var(--red-50);
  color: var(--red);
}

.point.hit {
  background: var(--aqua-50);
  color: var(--aqua);
}

.question-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 26px;
  padding-top: 18px;
  border-top: 1px solid var(--line-2);
  font-size: 13px;
}

@media (max-width: 1080px) {
  .quiz-page {
    padding: 20px 20px 48px;
  }

  .quiz-body {
    grid-template-columns: 1fr;
  }

  .quiz-side {
    position: static;
  }

  .nav-grid {
    grid-template-columns: repeat(8, 1fr);
  }
}
</style>
