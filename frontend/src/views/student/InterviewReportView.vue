<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Download, Loading, RefreshRight, TrendCharts } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import {
  fetchInterviewReport,
  fetchInterviewReportPdf,
  fetchInterviewSessions,
  retryInterviewReport,
} from '@/api/studentInterview'
import { describeApiError } from '@/types/api/common'
import type {
  InterviewReport,
  InterviewReportStatus,
} from '@/types/api/interview'
import { difficultyLabel, formatScore } from '@/utils/interview'
import { formatDateTime } from '@/utils/practice'

const route = useRoute()
const router = useRouter()

const sessionId = computed(() => String(route.query.session_id || ''))
const state = ref<InterviewReportStatus | null>(null)
const report = ref<InterviewReport | null>(null)
const previousReport = ref<InterviewReport | null>(null)
const loading = ref(true)
const retrying = ref(false)
const pdfLoading = ref(false)
let pollHandle: number | undefined

const generating = computed(() => state.value?.status === 'generating')
const failed = computed(() => state.value?.status === 'failed')
const comparison = computed(() => {
  if (!report.value || !previousReport.value) return null
  return {
    previous: previousReport.value,
    total: report.value.total_score - previousReport.value.total_score,
    basic: report.value.basic_score - previousReport.value.basic_score,
    project: report.value.project_score - previousReport.value.project_score,
    expression: report.value.expression_score - previousReport.value.expression_score,
  }
})

async function load(silent = false): Promise<void> {
  if (!sessionId.value) {
    await router.replace('/interview')
    return
  }
  if (!silent) loading.value = true
  try {
    const data = await fetchInterviewReport(sessionId.value)
    state.value = data
    if (data.status === 'generating') {
      schedulePoll()
    } else if (data.status === 'completed' && data.report) {
      report.value = data.report
      void loadComparison(data.report)
    }
  } catch (error) {
    ElMessage.error(describeApiError(error))
    if (!silent) {
      await router.replace('/interview')
    }
  } finally {
    if (!silent) loading.value = false
  }
}

function schedulePoll(): void {
  if (pollHandle) return
  pollHandle = window.setTimeout(async () => {
    pollHandle = undefined
    await load(true)
  }, 2000)
}

async function retryReport(): Promise<void> {
  if (!state.value || retrying.value) return
  retrying.value = true
  try {
    await retryInterviewReport(sessionId.value)
    ElMessage.success('已重新提交生成任务')
    state.value = { ...state.value, status: 'generating', error_code: null }
    schedulePoll()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    retrying.value = false
  }
}

async function loadComparison(current: InterviewReport): Promise<void> {
  try {
    const list = await fetchInterviewSessions({ status: 'completed', page: 1, page_size: 20 })
    const currentRow = list.items.find((item) => item.id === current.session_id)
    const cutoff = currentRow?.created_at ?? current.generated_at
    const previous = list.items.find(
      (item) =>
        item.id !== current.session_id &&
        item.direction_id === current.direction_id &&
        item.created_at < cutoff,
    )
    if (!previous) return
    const previousData = await fetchInterviewReport(previous.id)
    if (previousData.report) {
      previousReport.value = previousData.report
    }
  } catch {
    previousReport.value = null
  }
}

function deltaText(value: number): string {
  if (value > 0) return `+${value.toFixed(1).replace(/\.0$/, '')}`
  if (value < 0) return value.toFixed(1).replace(/\.0$/, '')
  return '0'
}

function deltaClass(value: number): 'up' | 'down' | 'flat' {
  if (value > 0) return 'up'
  if (value < 0) return 'down'
  return 'flat'
}

async function downloadPdf(): Promise<void> {
  if (!report.value || pdfLoading.value) return
  pdfLoading.value = true
  try {
    const result = await fetchInterviewReportPdf(report.value.session_id)
    const opened = window.open(result.download_url, '_blank', 'noopener,noreferrer')
    if (!opened) {
      ElMessage.warning('浏览器拦截了新窗口，请允许弹窗后重试')
    }
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    pdfLoading.value = false
  }
}

onMounted(() => {
  void load()
})

onBeforeUnmount(() => {
  if (pollHandle) {
    window.clearTimeout(pollHandle)
    pollHandle = undefined
  }
})
</script>

<template>
  <div class="page report-page" v-loading="loading">
    <PageHeader
      :title="report ? '面试报告' : '报告生成'"
    >
      <template #actions>
        <el-button
          v-if="report"
          type="primary"
          plain
          :icon="Download"
          :loading="pdfLoading"
          @click="downloadPdf"
        >
          下载 PDF
        </el-button>
        <el-button :icon="ArrowLeft" @click="router.push('/interview')">返回面试入口</el-button>
      </template>
    </PageHeader>

    <section v-if="generating" class="generating-card surface-card">
      <el-icon class="spin" :size="34"><Loading /></el-icon>
      <h2>报告生成中</h2>
      <p>正在逐题分析你的回答，稍后自动刷新；失败时可以重试。</p>
      <el-button :icon="RefreshRight" @click="load(true)">立即刷新</el-button>
    </section>

    <section v-else-if="failed" class="generating-card surface-card">
      <el-alert
        type="error"
        :closable="false"
        show-icon
        :title="state?.error_code || '报告生成失败'"
      >
        本次面试的作答已保存，重新生成不会重复记录。
      </el-alert>
      <el-button type="primary" :icon="RefreshRight" :loading="retrying" @click="retryReport">
        重新生成报告
      </el-button>
    </section>

    <template v-else-if="report">
      <section class="report-hero surface-card">
        <div class="hero-main">
          <span class="eyebrow">{{ report.report_no }}</span>
          <h1>
            {{ formatScore(report.total_score) }}<small>分</small>
          </h1>
          <p>
            {{ report.direction_name }} · {{ difficultyLabel(report.difficulty) }} ·
            {{ report.position }} · {{ report.round }}
          </p>
          <p class="muted">
            交卷 {{ formatDateTime(report.submitted_at) }} · 生成 {{ formatDateTime(report.generated_at) }}
          </p>
        </div>
        <div class="dimension-row">
          <div class="dimension">
            <div class="dimension-head"><span>基础知识</span><strong>{{ formatScore(report.basic_score) }}</strong></div>
            <el-progress :percentage="Number(report.basic_score)" :stroke-width="8" color="#2670cc" />
            <span class="weight">权重 40%</span>
          </div>
          <div class="dimension">
            <div class="dimension-head"><span>项目经验</span><strong>{{ formatScore(report.project_score) }}</strong></div>
            <el-progress :percentage="Number(report.project_score)" :stroke-width="8" color="#0f7a55" />
            <span class="weight">权重 35%</span>
          </div>
          <div class="dimension">
            <div class="dimension-head"><span>表达逻辑</span><strong>{{ formatScore(report.expression_score) }}</strong></div>
            <el-progress :percentage="Number(report.expression_score)" :stroke-width="8" color="#0ea5e9" />
            <span class="weight">权重 25%</span>
          </div>
        </div>
      </section>

      <section v-if="comparison" class="compare-card surface-card">
        <div class="compare-head">
          <div>
            <h2>与上次同方向面试对比</h2>
            <p>上次：{{ formatDateTime(comparison.previous.generated_at) }} · 总分 {{ formatScore(comparison.previous.total_score) }}</p>
          </div>
          <el-icon><TrendCharts /></el-icon>
        </div>
        <div class="compare-grid">
          <div><span>总分</span><strong :class="deltaClass(comparison.total)">{{ deltaText(comparison.total) }}</strong></div>
          <div><span>基础知识</span><strong :class="deltaClass(comparison.basic)">{{ deltaText(comparison.basic) }}</strong></div>
          <div><span>项目经验</span><strong :class="deltaClass(comparison.project)">{{ deltaText(comparison.project) }}</strong></div>
          <div><span>表达逻辑</span><strong :class="deltaClass(comparison.expression)">{{ deltaText(comparison.expression) }}</strong></div>
        </div>
      </section>

      <section class="conclusion-grid">
        <article class="conclusion-card surface-card">
          <h3>优势</h3>
          <p>{{ report.strengths || '暂无' }}</p>
        </article>
        <article class="conclusion-card surface-card">
          <h3>不足</h3>
          <p>{{ report.weaknesses || '暂无' }}</p>
        </article>
        <article class="conclusion-card surface-card">
          <h3>建议</h3>
          <p>{{ report.suggestions || '暂无' }}</p>
        </article>
      </section>

      <section class="review-section">
        <div class="section-head">
          <h2>逐题点评</h2>
          <span class="muted">{{ report.question_reviews.length }} 道题 · 满分 100 / 题</span>
        </div>

        <article
          v-for="(item, index) in report.question_reviews"
          :key="index"
          class="review-card surface-card"
        >
          <header class="review-head">
            <span class="review-index">{{ index + 1 }}</span>
            <p class="review-question">{{ item.question_text }}</p>
            <span class="review-score">{{ formatScore(item.score) }} 分</span>
          </header>

          <div class="review-block">
            <span class="block-title">你的回答</span>
            <p class="review-text">{{ item.answer_text }}</p>
          </div>

          <div v-if="item.follow_up_question" class="review-block follow-up">
            <span class="block-title">AI 追问</span>
            <p class="review-text strong">{{ item.follow_up_question }}</p>
            <p v-if="item.follow_up_answer" class="review-text">
              <strong>追问回答：</strong>{{ item.follow_up_answer }}
            </p>
          </div>

          <div v-if="item.comment" class="review-block">
            <span class="block-title">点评</span>
            <p class="review-text comment">{{ item.comment }}</p>
          </div>

          <el-collapse class="reference-collapse">
            <el-collapse-item title="查看参考答案" name="reference">
              <p class="review-text">{{ item.reference_answer }}</p>
            </el-collapse-item>
          </el-collapse>
        </article>
      </section>

      <p class="report-note muted">
        报告由 {{ report.model_name || '规则引擎' }} 生成 · 提示词版本 {{ report.prompt_version || '—' }}
      </p>
    </template>

    <el-empty v-else-if="!loading" description="报告不存在或尚未生成">
      <el-button type="primary" @click="router.push('/interview')">返回面试入口</el-button>
    </el-empty>
  </div>
</template>

<style scoped>
.report-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.generating-card {
  min-height: 320px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  padding: 40px;
  text-align: center;
}

.generating-card h2 {
  font-size: 20px;
}

.generating-card p {
  max-width: 460px;
  font-size: 14px;
  line-height: 1.8;
  color: var(--ink-3);
}

.spin {
  animation: spin 1.1s linear infinite;
  color: var(--violet);
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.report-hero {
  display: grid;
  grid-template-columns: minmax(0, 0.85fr) minmax(0, 1.15fr);
  gap: 32px;
  padding: 32px 36px;
  background:
    radial-gradient(640px 280px at 4% 0%, rgba(47, 124, 246, 0.1), transparent 60%),
    var(--surface);
}

.eyebrow {
  font-size: 12px;
  letter-spacing: 0.08em;
  color: var(--ink-3);
}

.hero-main h1 {
  margin: 12px 0 10px;
  font-size: 54px;
  line-height: 1;
  letter-spacing: -0.03em;
}

.hero-main h1 small {
  margin-left: 6px;
  font-size: 20px;
  font-weight: 600;
  color: var(--ink-3);
}

.hero-main p {
  margin-top: 6px;
  font-size: 13px;
  color: var(--ink-2);
}

.hero-main p.muted {
  color: var(--ink-3);
}

.dimension-row {
  display: flex;
  flex-direction: column;
  gap: 18px;
  justify-content: center;
}

.dimension {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.dimension-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  font-size: 13px;
  color: var(--ink-2);
}

.dimension-head strong {
  font-size: 18px;
  color: var(--ink);
}

.weight {
  font-size: 12px;
  color: var(--ink-3);
}

.compare-card {
  padding: 22px 26px;
}

.compare-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.compare-head h2 {
  font-size: 16px;
  font-weight: 650;
}

.compare-head p {
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink-3);
}

.compare-head .el-icon {
  font-size: 24px;
  color: var(--violet);
}

.compare-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}

.compare-grid div {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  border-radius: var(--radius-md);
  background: var(--surface-2);
  border: 1px solid var(--line-2);
  font-size: 12px;
  color: var(--ink-3);
}

.compare-grid strong {
  font-size: 18px;
}

.up {
  color: var(--aqua);
}

.down {
  color: var(--red);
}

.flat {
  color: var(--ink-3);
}

.conclusion-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.conclusion-card {
  padding: 22px 24px;
}

.conclusion-card h3 {
  margin-bottom: 10px;
  font-size: 14px;
  font-weight: 650;
  color: var(--violet);
}

.conclusion-card p {
  font-size: 13px;
  line-height: 1.8;
  color: var(--ink-2);
}

.review-section {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
}

.section-head h2 {
  font-size: 17px;
  font-weight: 650;
}

.section-head .muted {
  font-size: 12px;
}

.review-card {
  padding: 22px 26px;
}

.review-head {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 14px;
}

.review-index {
  display: inline-grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: rgba(47, 124, 246, 0.1);
  color: var(--violet);
  font-size: 12px;
  font-weight: 650;
  flex: none;
}

.review-question {
  flex: 1;
  font-size: 15px;
  font-weight: 600;
  line-height: 1.6;
}

.review-score {
  font-size: 14px;
  font-weight: 650;
  color: var(--violet);
  font-variant-numeric: tabular-nums;
}

.review-block {
  margin-top: 12px;
  padding: 12px 16px;
  border-radius: var(--radius-md);
  background: var(--surface-2);
  border: 1px solid var(--line-2);
}

.review-block.follow-up {
  background: rgba(47, 124, 246, 0.05);
  border-color: rgba(47, 124, 246, 0.18);
}

.block-title {
  display: block;
  margin-bottom: 5px;
  font-size: 12px;
  color: var(--ink-3);
}

.review-text {
  font-size: 13px;
  line-height: 1.8;
  color: var(--ink-2);
  white-space: pre-wrap;
  word-break: break-word;
}

.review-text.strong {
  color: var(--ink);
  font-weight: 600;
}

.review-text.comment {
  color: var(--ink);
}

.reference-collapse {
  margin-top: 12px;
  border-top: none;
}

.report-note {
  text-align: center;
  font-size: 12px;
}

@media (max-width: 1080px) {
  .report-hero,
  .conclusion-grid {
    grid-template-columns: 1fr;
  }

  .compare-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>