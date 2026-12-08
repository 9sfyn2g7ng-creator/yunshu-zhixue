<script setup lang="ts">
import { computed, onBeforeMount, onBeforeUnmount, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, RefreshRight, Warning } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import {
  createPracticeSession,
  fetchPracticeResult,
  retryPracticeGrading,
} from '@/api/studentPractice'
import { describeApiError } from '@/types/api/common'
import type { PracticeResult, PracticeReviewItem } from '@/types/api/practice'
import {
  PRACTICE_MODE_LABELS,
  difficultyLabel,
  formatAnswerValue,
  formatDateTime,
  formatDurationText,
  gradingStatusLabel,
  optionLetter,
  questionTypeLabel,
} from '@/utils/practice'

const route = useRoute()
const router = useRouter()

const sessionId = computed(() => String(route.query.session_id || ''))
const result = ref<PracticeResult | null>(null)
const loading = ref(true)
const onlyWrong = ref(false)
const retrying = ref(false)
const startingWrong = ref(false)
let pollHandle: number | undefined

const isExam = computed(() => result.value?.mode === 'exam')
const passed = computed(() => (result.value?.score ?? 0) >= 60)
const wrongCount = computed(
  () => result.value?.review.filter((item) => item.is_correct === false).length ?? 0,
)
const visibleReview = computed(() => {
  const items = result.value?.review ?? []
  return onlyWrong.value ? items.filter((item) => item.is_correct === false) : items
})
const pending = computed(() => result.value?.grading_status === 'pending')
const failed = computed(() => result.value?.grading_status === 'failed')

async function load(silent = false): Promise<void> {
  if (!sessionId.value) {
    await router.replace('/practice')
    return
  }
  if (!silent) {
    loading.value = true
  }
  try {
    const data = await fetchPracticeResult(sessionId.value)
    result.value = data
    if (data.grading_status === 'pending') {
      schedulePoll()
    }
  } catch (error) {
    ElMessage.error(describeApiError(error))
    if (!silent) {
      await router.replace('/practice')
    }
  } finally {
    if (!silent) {
      loading.value = false
    }
  }
}

function schedulePoll(): void {
  if (pollHandle) {
    return
  }
  pollHandle = window.setTimeout(async () => {
    pollHandle = undefined
    await load(true)
  }, 2200)
}

async function retryGrading(): Promise<void> {
  if (!result.value || retrying.value) {
    return
  }
  retrying.value = true
  try {
    await retryPracticeGrading(result.value.session_id)
    ElMessage.success('已提交重新判分')
    await load(true)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    retrying.value = false
  }
}

async function practiceWrong(): Promise<void> {
  if (!result.value || startingWrong.value) {
    return
  }
  startingWrong.value = true
  try {
    const created = await createPracticeSession({
      mode: 'wrong',
      source_session_id: result.value.session_id,
      order: 'random',
    })
    await router.push({ path: '/practice/quiz', query: { session_id: created.session.id } })
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    startingWrong.value = false
  }
}

function optionSelected(item: PracticeReviewItem, optionIndex: number): boolean {
  const value = item.answer_value
  if (value === null || value === undefined) {
    return false
  }
  if (item.question.type === 'multiple') {
    return Array.isArray(value) && value.map(Number).includes(optionIndex)
  }
  return Number(value) === optionIndex
}

function optionCorrect(item: PracticeReviewItem, optionIndex: number): boolean {
  const answer = item.question.answer
  if (item.question.type === 'multiple') {
    return Array.isArray(answer) && answer.map(Number).includes(optionIndex)
  }
  return Number(answer) === optionIndex
}

function pointHit(item: PracticeReviewItem, point: string): boolean {
  return Boolean(item.score_point_hits?.find((entry) => entry.point === point)?.hit)
}

onBeforeMount(() => {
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
  <div class="page result-page" v-loading="loading">
    <PageHeader
      :title="result ? `${PRACTICE_MODE_LABELS[result.mode]}结果` : '练习结果'"
    >
      <template #actions>
        <el-button :icon="ArrowLeft" @click="router.push('/practice')">返回刷题</el-button>
        <el-button
          v-if="wrongCount > 0"
          type="primary"
          :icon="RefreshRight"
          :loading="startingWrong"
          @click="practiceWrong"
        >
          重练错题（{{ wrongCount }}）
        </el-button>
      </template>
    </PageHeader>

    <template v-if="result">
      <el-alert
        v-if="pending"
        class="grading-alert"
        type="info"
        :closable="false"
        show-icon
        role="status"
        aria-live="polite"
        title="简答题判分中"
      >
        客观题成绩已生成，简答题判分完成后会自动刷新。
      </el-alert>
      <el-alert
        v-else-if="failed"
        class="grading-alert"
        type="error"
        :closable="false"
        show-icon
        role="alert"
        :title="result.grading_error || '简答题判分失败'"
      >
        <el-button size="small" :icon="Warning" :loading="retrying" @click="retryGrading">
          重新判分
        </el-button>
      </el-alert>

      <section class="result-hero surface-card">
        <div class="hero-main">
          <span class="hero-eyebrow">
            {{ PRACTICE_MODE_LABELS[result.mode] }} · {{ formatDateTime(result.submitted_at) }}
          </span>
          <h1 v-if="isExam">
            {{ result.score ?? 0 }}<small>分</small>
            <el-tag :type="passed ? 'success' : 'danger'" effect="dark" size="large">
              {{ passed ? '及格' : '未及格' }}
            </el-tag>
          </h1>
          <h1 v-else>
            {{ result.accuracy }}<small>%</small>
            <el-tag type="info" effect="plain" size="large">正确率</el-tag>
          </h1>
          <p>
            答对 {{ result.correct_count }} / {{ result.question_count }} 题 ·
            用时 {{ formatDurationText(result.elapsed_ms) }} ·
            {{ gradingStatusLabel(result.grading_status) }}
          </p>
        </div>
        <div class="hero-stats">
          <div>
            <strong>{{ result.question_count }}</strong>
            <span>题量</span>
          </div>
          <div>
            <strong>{{ result.correct_count }}</strong>
            <span>答对</span>
          </div>
          <div>
            <strong>{{ result.accuracy }}%</strong>
            <span>正确率</span>
          </div>
          <div>
            <strong>{{ formatDurationText(result.elapsed_ms) }}</strong>
            <span>本轮用时</span>
          </div>
        </div>
      </section>

      <section class="type-panel surface-card">
        <div class="panel-heading">
          <h2>分题型表现</h2>
          <span class="muted">未作答按 0 分计；多选少选得部分分，错选不得分。</span>
        </div>
        <div class="type-list">
          <div v-for="stat in result.by_type" :key="stat.type" class="type-row">
            <span class="type-name">{{ questionTypeLabel(stat.type) }}</span>
            <el-progress
              class="type-progress"
              :percentage="stat.accuracy"
              :stroke-width="8"
              :color="stat.accuracy >= 80 ? '#0f7a55' : stat.accuracy >= 60 ? '#9a6500' : '#d03b3b'"
            />
            <span class="type-count">{{ stat.correct }} / {{ stat.total }}</span>
          </div>
        </div>
      </section>

      <section class="review-panel">
        <div class="panel-heading review-heading">
          <div>
            <h2>逐题回顾</h2>
            <span class="muted">简答题展示得分点命中与点评。</span>
          </div>
          <el-switch v-model="onlyWrong" active-text="只看错题" />
        </div>

        <el-empty v-if="!visibleReview.length" description="没有符合条件的题目" />

        <article
          v-for="(item, reviewIndex) in visibleReview"
          :key="item.question.id"
          class="review-card surface-card"
          :class="{ correct: item.is_correct, wrong: item.is_correct === false }"
        >
          <header class="review-head">
            <div class="review-tags">
              <span class="review-index">{{ reviewIndex + 1 }}</span>
              <el-tag effect="plain">{{ questionTypeLabel(item.question.type) }}</el-tag>
              <el-tag effect="plain" type="info">{{ difficultyLabel(item.question.difficulty) }}</el-tag>
              <el-tag :type="item.is_correct ? 'success' : 'danger'" effect="plain">
                {{ item.is_correct ? '答对' : '答错' }}
              </el-tag>
            </div>
            <span class="review-score">
              {{ item.score ?? 0 }} / {{ item.max_score }} 分
            </span>
          </header>

          <pre class="review-stem">{{ item.question.stem }}</pre>

          <div v-if="item.question.options?.length" class="option-list">
            <div
              v-for="(option, optionIndex) in item.question.options || []"
              :key="optionIndex"
              class="option-row"
              :class="{
                correct: optionCorrect(item, optionIndex),
                selected: optionSelected(item, optionIndex),
              }"
            >
              <span class="option-letter">{{ optionLetter(optionIndex) }}</span>
              <span class="option-text">{{ option }}</span>
              <span v-if="optionCorrect(item, optionIndex)" class="option-flag">正确答案</span>
              <span v-else-if="optionSelected(item, optionIndex)" class="option-flag mine">你的选择</span>
            </div>
          </div>

          <div class="answer-compare">
            <p>
              <strong>你的答案</strong>
              <span class="answer-value" :class="{ empty: item.answer_value === null }">
                {{ formatAnswerValue(item.question.type, item.answer_value, item.question.options) }}
              </span>
            </p>
            <p>
              <strong>正确答案</strong>
              <span class="answer-value correct-value">
                {{ formatAnswerValue(item.question.type, item.question.answer, item.question.options) }}
              </span>
            </p>
          </div>

          <div v-if="item.question.type === 'short' && item.question.score_points?.length" class="score-points">
            <strong>得分点</strong>
            <div class="point-list">
              <span
                v-for="point in item.question.score_points"
                :key="point"
                class="point"
                :class="{ hit: pointHit(item, point) }"
              >
                {{ pointHit(item, point) ? '✓' : '×' }} {{ point }}
              </span>
            </div>
          </div>

          <p v-if="item.question.explanation" class="explanation">
            <strong>解析</strong>
            {{ item.question.explanation }}
          </p>
          <p v-if="item.ai_comment" class="ai-comment">
            <strong>点评</strong>
            {{ item.ai_comment }}
          </p>
        </article>
      </section>
    </template>

    <el-empty v-else-if="!loading" description="结果不存在或已过期">
      <el-button type="primary" @click="router.push('/practice')">返回刷题</el-button>
    </el-empty>
  </div>
</template>

<style scoped>
.result-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.grading-alert {
  border-radius: var(--radius-md);
}

.result-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(320px, 1fr);
  gap: 28px;
  padding: 30px 34px;
  background:
    radial-gradient(640px 260px at 4% 0%, rgba(42, 120, 214, 0.09), transparent 60%),
    var(--surface);
}

.hero-eyebrow {
  font-size: 13px;
  color: var(--ink-3);
}

.hero-main h1 {
  display: flex;
  align-items: baseline;
  gap: 14px;
  margin-top: 12px;
  font-size: 52px;
  line-height: 1;
  letter-spacing: -0.03em;
  color: var(--ink);
}

.hero-main h1 small {
  font-size: 22px;
  font-weight: 600;
  color: var(--ink-3);
}

.hero-main p {
  margin-top: 14px;
  font-size: 14px;
  color: var(--ink-3);
}

.hero-stats {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  align-content: center;
}

.hero-stats div {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px 16px;
  border-radius: var(--radius-md);
  background: var(--surface-2);
  border: 1px solid var(--line-2);
}

.hero-stats strong {
  font-size: 22px;
  letter-spacing: -0.02em;
}

.hero-stats span {
  font-size: 12px;
  color: var(--ink-3);
}

.type-panel {
  padding: 24px 28px;
}

.panel-heading {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.panel-heading h2 {
  font-size: 17px;
  font-weight: 650;
}

.panel-heading .muted {
  font-size: 13px;
}

.type-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px 36px;
}

.type-row {
  display: grid;
  grid-template-columns: 70px minmax(0, 1fr) 70px;
  align-items: center;
  gap: 12px;
}

.type-name {
  font-size: 13px;
  color: var(--ink-2);
}

.type-count {
  font-size: 12px;
  color: var(--ink-3);
  text-align: right;
}

.review-panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.review-heading {
  margin-bottom: 0;
}

.review-card {
  padding: 22px 26px;
  border-left: 3px solid var(--line);
}

.review-card.correct {
  border-left-color: var(--aqua);
}

.review-card.wrong {
  border-left-color: var(--red);
}

.review-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 14px;
}

.review-tags {
  display: flex;
  align-items: center;
  gap: 8px;
}

.review-index {
  display: inline-grid;
  place-items: center;
  width: 26px;
  height: 26px;
  border-radius: 8px;
  background: var(--surface-2);
  border: 1px solid var(--line);
  font-size: 12px;
  font-weight: 650;
  color: var(--ink-2);
}

.review-score {
  font-size: 13px;
  color: var(--ink-3);
  font-variant-numeric: tabular-nums;
}

.review-stem {
  margin: 0 0 16px;
  font-family: var(--font);
  font-size: 15px;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--ink);
}

.option-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 16px;
}

.option-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--line-2);
  background: var(--surface-2);
  font-size: 13px;
  color: var(--ink-2);
}

.option-row.correct {
  border-color: rgba(27, 175, 122, 0.4);
  background: var(--aqua-50);
  color: var(--ink);
}

.option-row.selected:not(.correct) {
  border-color: rgba(208, 59, 59, 0.35);
  background: var(--red-50);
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

.option-flag.mine {
  background: var(--red-50);
  color: var(--red);
}

.answer-compare {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  padding: 14px 16px;
  border-radius: var(--radius-md);
  background: var(--surface-2);
  border: 1px solid var(--line-2);
  font-size: 13px;
}

.answer-compare p {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.answer-compare strong {
  color: var(--ink-3);
  font-weight: 500;
  font-size: 12px;
}

.answer-value {
  line-height: 1.6;
  color: var(--ink);
  word-break: break-word;
}

.answer-value.empty {
  color: var(--muted);
}

.correct-value {
  color: var(--aqua);
}

.score-points {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 13px;
}

.score-points > strong,
.explanation strong,
.ai-comment strong {
  display: inline-block;
  margin-right: 8px;
  color: var(--ink-3);
  font-weight: 500;
}

.point-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.point {
  padding: 3px 10px;
  border-radius: 999px;
  background: var(--red-50);
  color: var(--red);
  font-size: 12px;
}

.point.hit {
  background: var(--aqua-50);
  color: var(--aqua);
}

.explanation,
.ai-comment {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px dashed var(--line);
  font-size: 13px;
  line-height: 1.75;
  color: var(--ink-2);
}

.ai-comment {
  color: var(--brand-700);
}

@media (max-width: 1080px) {
  .result-hero {
    grid-template-columns: 1fr;
  }

  .type-list,
  .answer-compare {
    grid-template-columns: 1fr;
  }
}
</style>