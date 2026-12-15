<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, CircleClose, Microphone, Promotion, RefreshRight } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import {
  abandonInterviewSession,
  fetchInterviewSession,
  submitInterview,
  submitInterviewAnswer,
} from '@/api/studentInterview'
import { describeApiError } from '@/types/api/common'
import type {
  InterviewAnswerDraft,
  InterviewQuestion,
  InterviewSession,
} from '@/types/api/interview'
import { difficultyLabel } from '@/utils/interview'
import { formatDateTime } from '@/utils/practice'

const route = useRoute()
const router = useRouter()

const sessionId = computed(() => String(route.query.session_id || ''))
const session = ref<InterviewSession | null>(null)
const loading = ref(true)
const submitting = ref(false)
const answerText = ref('')
const recording = ref(false)
let recognition: any = null

const currentQuestion = computed<InterviewQuestion | null>(() => {
  const value = session.value
  if (!value) return null
  return value.questions[value.current_index] ?? null
})
const currentAnswer = computed<InterviewAnswerDraft | null>(() => {
  if (!session.value || !currentQuestion.value) return null
  return session.value.answers.find((item) => item.question_id === currentQuestion.value?.id) ?? null
})
const totalQuestions = computed(() => session.value?.total_questions ?? 5)
const completedCount = computed(() => session.value?.completed_questions ?? 0)
const canSubmit = computed(() => session.value?.can_submit ?? false)
const followUpPending = computed(
  () => !canSubmit.value && currentAnswer.value?.follow_up_status === 'pending',
)
const showInput = computed(() => !canSubmit.value && !currentAnswer.value)
const isFollowUp = computed(() => currentQuestion.value?.type === 'follow_up')
const inputPlaceholder = computed(() =>
  isFollowUp.value
    ? '这是 AI 追问，请结合刚才的回答补充具体实现、技术取舍、排错过程或量化结果……'
    : '建议按“背景 - 方案 - 结果”组织回答，突出你负责的部分与量化结果……',
)
const speechSupported = computed(
  () =>
    typeof window !== 'undefined' &&
    Boolean((window as any).SpeechRecognition || (window as any).webkitSpeechRecognition),
)
const progressPercent = computed(() =>
  totalQuestions.value <= 0
    ? 0
    : Math.round((completedCount.value / totalQuestions.value) * 100),
)

function stepStatus(index: number): 'answered' | 'followup' | 'current' | 'pending' {
  const value = session.value
  if (!value) return 'pending'
  const question = value.questions[index]
  const answer = value.answers.find((item) => item.question_id === question.id)
  if (answer) {
    if (answer.follow_up_status === 'pending') {
      return 'followup'
    }
    return 'answered'
  }
  return index === value.current_index ? 'current' : 'pending'
}

function stepLabel(index: number): string {
  const status = stepStatus(index)
  if (status === 'answered') return '已完成'
  if (status === 'followup') return '追问中'
  if (status === 'current') return '当前'
  return '未开始'
}

async function load(silent = false): Promise<void> {
  if (!sessionId.value) {
    await router.replace('/interview')
    return
  }
  if (!silent) loading.value = true
  try {
    const data = await fetchInterviewSession(sessionId.value)
    session.value = data
    if (data.status === 'expired') {
      ElMessage.warning('面试已过期，请重新开始')
      await router.replace('/interview')
      return
    }
    if (data.status === 'generating' || data.status === 'completed' || data.status === 'failed') {
      await router.replace({ path: '/interview/report', query: { session_id: data.id } })
      return
    }
    answerText.value = ''
  } catch (error) {
    ElMessage.error(describeApiError(error))
    await router.replace('/interview')
  } finally {
    if (!silent) loading.value = false
  }
}

async function submitCurrentAnswer(): Promise<void> {
  if (!session.value || !currentQuestion.value || submitting.value) return
  if (!answerText.value.trim()) {
    ElMessage.warning('请先填写作答')
    return
  }
  submitting.value = true
  stopRecording()
  try {
    await submitInterviewAnswer(session.value.id, {
      question_id: currentQuestion.value.id,
      answer_text: answerText.value,
    })
    answerText.value = ''
    await load(true)
  } catch (error) {
    ElMessage.error(describeApiError(error))
    await load(true)
  } finally {
    submitting.value = false
  }
}

async function retryGenerateFollowUp(): Promise<void> {
  if (!session.value || !currentQuestion.value || !currentAnswer.value || submitting.value) return
  submitting.value = true
  try {
    await submitInterviewAnswer(session.value.id, {
      question_id: currentQuestion.value.id,
      answer_text: currentAnswer.value.answer_text,
    })
    await load(true)
  } catch (error) {
    ElMessage.error(describeApiError(error))
    await load(true)
  } finally {
    submitting.value = false
  }
}

function submitActiveAnswer(): void {
  void submitCurrentAnswer()
}

async function finishInterview(): Promise<void> {
  if (!session.value || submitting.value) return
  try {
    await ElMessageBox.confirm(
      '交卷后不可修改作答，报告将异步生成。确认交卷吗？',
      '交卷确认',
      { confirmButtonText: '确认交卷', cancelButtonText: '继续检查', type: 'warning' },
    )
  } catch {
    return
  }
  submitting.value = true
  stopRecording()
  try {
    await submitInterview(session.value.id)
    await router.replace({ path: '/interview/report', query: { session_id: session.value.id } })
  } catch (error) {
    ElMessage.error(describeApiError(error))
    submitting.value = false
  }
}

async function endInterview(): Promise<void> {
  if (!session.value) return
  try {
    await ElMessageBox.confirm(
      '结束后本轮面试不会保留，已作答内容也会删除，且无法恢复。确认结束面试吗？',
      '结束面试',
      {
        confirmButtonText: '结束并删除',
        cancelButtonText: '继续面试',
        type: 'warning',
        closeOnClickModal: false,
      },
    )
  } catch {
    return
  }
  stopRecording()
  try {
    await abandonInterviewSession(session.value.id)
    ElMessage.success('面试已结束，本轮记录未保留')
    await router.replace('/interview')
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

function backToConfig(): void {
  stopRecording()
  void router.push('/interview')
}

function toggleRecording(): void {
  if (recording.value) {
    stopRecording()
    return
  }
  const SpeechCtor = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition
  if (!SpeechCtor) {
    ElMessage.warning('当前浏览器不支持语音转写，请使用 Chrome / Edge 或直接文字作答')
    return
  }
  recognition = new SpeechCtor()
  recognition.lang = 'zh-CN'
  recognition.interimResults = false
  recognition.continuous = true
  const base = answerText.value
  let committed = ''
  recognition.onresult = (event: any) => {
    for (let i = event.resultIndex; i < event.results.length; i += 1) {
      if (event.results[i].isFinal) {
        committed += event.results[i][0].transcript
      }
    }
    if (committed) {
      answerText.value = base + committed
    }
  }
  recognition.onerror = () => {
    ElMessage.error('语音转写失败，请检查麦克风权限或改用文字作答')
    recording.value = false
  }
  recognition.onend = () => {
    recording.value = false
  }
  recognition.start()
  recording.value = true
}

function stopRecording(): void {
  if (recognition) {
    try {
      recognition.stop()
    } catch {
      // ignore
    }
    recognition = null
  }
  recording.value = false
}

onMounted(() => {
  void load()
})

onBeforeUnmount(() => {
  stopRecording()
})
</script>

<template>
  <div class="interview-session-page" v-loading="loading">
    <PageHeader
      :title="session ? `面试进行中 · 第 ${(session.current_index ?? 0) + 1} / ${session.total_questions || 5} 题` : '面试进行中'"
    >
      <template #actions>
        <el-button :icon="ArrowLeft" @click="backToConfig">退出面试</el-button>
        <el-button type="danger" plain :icon="CircleClose" @click="endInterview">结束面试</el-button>
      </template>
    </PageHeader>

    <template v-if="session">
      <section class="progress-card surface-card">
        <div class="progress-head">
          <div>
            <span class="eyebrow">{{ session.position }} · {{ session.round }}</span>
            <strong>{{ progressPercent }}% 完成</strong>
          </div>
          <span class="muted">开始于 {{ formatDateTime(session.started_at) }} · 24 小时内可继续</span>
        </div>
        <div class="step-row">
          <div
            v-for="(question, index) in session.questions"
            :key="question.id"
            class="step"
            :class="stepStatus(index)"
          >
            <span class="step-index">{{ index + 1 }}</span>
            <span class="step-label">{{ stepLabel(index) }}</span>
          </div>
        </div>
      </section>

      <section v-if="canSubmit" class="finish-card surface-card">
        <div class="finish-icon">
          <el-icon :size="28"><Promotion /></el-icon>
        </div>
        <h2>{{ session.total_questions || 5 }} 道题已完成</h2>
        <p>交卷后系统会结合每道题的回答（含 AI 追问），生成总分、基础知识 / 项目经验 / 表达逻辑三项能力分与逐题点评。</p>
        <el-button type="primary" size="large" :loading="submitting" @click="finishInterview">
          交卷并生成报告
        </el-button>
      </section>

      <section v-else-if="currentQuestion" class="question-card surface-card">
        <div class="question-head">
          <div class="question-tags">
            <el-tag effect="dark">第 {{ session.current_index + 1 }} 题</el-tag>
            <el-tag v-if="isFollowUp" type="warning" effect="plain">AI 追问</el-tag>
            <el-tag effect="plain">{{ difficultyLabel(currentQuestion.difficulty) }}</el-tag>
          </div>
          <span class="muted">共 {{ session.total_questions }} 题 · 开放题最多 1 次追问</span>
        </div>

        <pre class="question-text">{{ currentQuestion.question_text }}</pre>

        <div v-if="currentAnswer && followUpPending" class="submitted-answer">
          <span>你的回答</span>
          <p>{{ currentAnswer.answer_text }}</p>
        </div>

        <div v-if="followUpPending" class="follow-up-pending">
          <el-alert
            type="warning"
            :closable="false"
            show-icon
            title="AI 正在判断是否需要追问"
          >
            本题回答已保存。若长时间没有进入下一题，可以重试。
            <div class="follow-up-retry">
              <el-button size="small" :loading="submitting" @click="retryGenerateFollowUp">
                重试生成追问
              </el-button>
            </div>
          </el-alert>
        </div>

        <div v-if="showInput" class="answer-block">
          <div class="answer-label">
            <span>你的作答</span>
            <el-button
              v-if="speechSupported"
              size="small"
              :type="recording ? 'danger' : 'primary'"
              plain
              :icon="Microphone"
              @click="toggleRecording"
            >
              {{ recording ? '停止录音' : '语音输入' }}
            </el-button>
          </div>
          <el-input
            v-model="answerText"
            type="textarea"
            :rows="10"
            maxlength="5000"
            show-word-limit
            :placeholder="inputPlaceholder"
          />
          <p class="voice-note">
            <el-icon><Microphone /></el-icon>
            语音仅用于实时转写，音频不保存、不入库；提交后不可修改。
          </p>
          <div class="answer-actions">
            <el-button type="primary" size="large" :loading="submitting" @click="submitActiveAnswer">
              提交本题
            </el-button>
          </div>
        </div>

        <div v-else-if="!followUpPending" class="completed-question">
          <p>本题已完成，正在进入下一题。</p>
          <el-button :icon="RefreshRight" @click="load(true)">刷新进度</el-button>
        </div>
      </section>
    </template>

    <el-empty v-else-if="!loading" description="面试不存在或已结束">
      <el-button type="primary" @click="router.push('/interview')">返回面试入口</el-button>
    </el-empty>
  </div>
</template>

<style scoped>
.interview-session-page {
  max-width: 1080px;
  margin: 0 auto;
  padding: 26px 40px 64px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.progress-card {
  padding: 20px 24px;
}

.progress-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 16px;
}

.progress-head > div {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.eyebrow {
  font-size: 12px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: var(--violet);
}

.progress-head strong {
  font-size: 18px;
}

.step-row {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px;
}

.step {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--line-2);
  background: var(--surface-2);
  color: var(--ink-3);
  font-size: 12px;
  transition: border-color 180ms ease, background-color 180ms ease, color 180ms ease, transform 180ms var(--ease-out);
}

.step.answered {
  border-color: rgba(27, 175, 122, 0.35);
  background: var(--aqua-50);
  color: var(--aqua);
}

.step.current {
  border-color: var(--violet);
  background: rgba(47, 124, 246, 0.08);
  color: var(--violet);
}

.step.current .step-index { animation: interview-step-arrive 220ms var(--ease-out) both; }

.step.followup {
  border-color: rgba(154, 101, 0, 0.35);
  background: var(--yellow-50);
  color: var(--yellow);
}

.step-index {
  display: inline-grid;
  place-items: center;
  width: 22px;
  height: 22px;
  border-radius: 6px;
  border: 1px solid currentColor;
  font-size: 12px;
  font-weight: 650;
  flex: none;
}

.question-card {
  padding: 28px 32px;
}

.question-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.question-tags {
  display: flex;
  align-items: center;
  gap: 8px;
}

.question-text {
  margin: 0 0 24px;
  font-family: var(--font);
  font-size: 18px;
  line-height: 1.85;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--ink);
}

.submitted-answer {
  margin-bottom: 18px;
  padding: 14px 16px;
  border-left: 3px solid var(--brand-100);
  border-radius: var(--radius-sm);
  background: var(--surface-2);
}

.submitted-answer span {
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-3);
}

.submitted-answer p {
  margin-top: 6px;
  font-size: 14px;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--ink-2);
}

.follow-up-block {
  margin-bottom: 18px;
  padding: 16px 18px;
  border: 1px solid var(--brand-100);
  border-radius: var(--radius-md);
  background: var(--brand-50);
}

.follow-up-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}

.follow-up-head .muted {
  font-size: 12px;
}

.follow-up-text {
  margin: 0;
  font-family: var(--font);
  font-size: 16px;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--ink);
}

.follow-up-pending {
  margin-bottom: 18px;
  animation: interview-feedback-in 200ms ease-out both;
}

.follow-up-block { animation: interview-feedback-in 200ms ease-out both; }

.follow-up-retry {
  margin-top: 10px;
}

.answer-block {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

@keyframes interview-step-arrive {
  from { transform: scale(.88); }
  to { transform: scale(1); }
}

@keyframes interview-feedback-in {
  from { opacity: 0; transform: translateY(5px); }
  to { opacity: 1; transform: translateY(0); }
}

@media (prefers-reduced-motion: reduce) {
  .step, .step.current .step-index, .follow-up-pending, .follow-up-block { animation: none; transition: none; }
}

.answer-label {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
  color: var(--ink-2);
}

.voice-note {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--ink-3);
}

.answer-actions {
  display: flex;
  justify-content: flex-end;
  padding-top: 6px;
}

.completed-question {
  display: flex;
  align-items: center;
  gap: 14px;
  color: var(--ink-3);
  font-size: 13px;
}

.finish-card {
  padding: 48px 32px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  text-align: center;
}

.finish-icon {
  display: inline-grid;
  place-items: center;
  width: 56px;
  height: 56px;
  border-radius: 16px;
  background: rgba(47, 124, 246, 0.1);
  color: var(--violet);
}

.finish-card h2 {
  font-size: 22px;
}

.finish-card p {
  max-width: 520px;
  margin-bottom: 10px;
  font-size: 14px;
  line-height: 1.8;
  color: var(--ink-3);
}

@media (max-width: 900px) {
  .interview-session-page {
    padding: 20px 20px 48px;
  }

  .step-row {
    grid-template-columns: repeat(2, 1fr);
  }

  .progress-head {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
