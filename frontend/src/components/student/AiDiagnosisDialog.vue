<script setup lang="ts">
import { computed } from 'vue'
import type { Component } from 'vue'
import {
  Close,
  Collection,
  Compass,
  DataAnalysis,
  Loading,
  Reading,
  RefreshRight,
  Warning,
} from '@element-plus/icons-vue'
import type { WrongQuestionAiDiagnosisResult } from '@/types/api/practice'

const props = withDefaults(
  defineProps<{
    modelValue: boolean
    diagnosis: WrongQuestionAiDiagnosisResult | null
    loading?: boolean
    error?: string
  }>(),
  {
    loading: false,
    error: '',
  },
)

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  retry: []
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value),
})

const courses = computed(() => props.diagnosis?.courses ?? [])
const maxCourseCount = computed(() =>
  Math.max(1, ...courses.value.map((course) => course.count)),
)
const modelName = computed(() => {
  const name = props.diagnosis?.model_name
  return name && name !== 'none' ? name : ''
})
const stats = computed(() => [
  { label: '错题数', value: props.diagnosis?.question_count ?? 0, icon: Collection },
  { label: '涉及课程', value: courses.value.length, icon: Reading },
  { label: '薄弱点', value: props.diagnosis?.weak_points.length ?? 0, icon: Warning },
  { label: '复习建议', value: props.diagnosis?.suggestions.length ?? 0, icon: Compass },
])

function coursePercent(count: number): number {
  return Math.max(4, Math.round((count / maxCourseCount.value) * 100))
}

function sectionIcon(title: string): Component {
  if (title === '薄弱知识点') return Reading
  if (title === '错误模式') return Warning
  return Compass
}
</script>

<template>
  <el-dialog
    v-model="visible"
    width="min(880px, 94vw)"
    append-to-body
    :show-close="false"
    :close-on-click-modal="false"
    class="ai-diagnosis-dialog"
  >
    <template #header>
      <div class="diag-head">
        <span class="diag-head-icon">
          <el-icon><DataAnalysis /></el-icon>
        </span>
        <div class="diag-head-copy">
          <strong>AI 薄弱点诊断</strong>
          <span>基于当前错题范围的薄弱知识点与复习建议</span>
        </div>
        <el-tag v-if="modelName" size="small" effect="plain" class="diag-model">
          {{ modelName }}
        </el-tag>
        <el-button
          text
          circle
          :icon="Close"
          aria-label="关闭"
          title="关闭"
          @click="visible = false"
        />
      </div>
    </template>

    <div class="diag-body">
      <div v-if="loading" class="diag-loading">
        <el-icon class="is-loading" :size="30"><Loading /></el-icon>
        <strong>正在分析你的错题…</strong>
        <span>AI 会结合错题分布、题型和知识点生成诊断。</span>
      </div>

      <el-alert
        v-else-if="error"
        type="error"
        :closable="false"
        show-icon
        :title="error"
        class="diag-error"
      >
        <el-button size="small" @click="emit('retry')">重试</el-button>
      </el-alert>

      <template v-else-if="diagnosis">
        <section class="diag-hero">
          <div class="diag-hero-main">
            <span class="diag-hero-eyebrow">诊断结论</span>
            <p>{{ diagnosis.summary }}</p>
          </div>
          <div class="diag-stats">
            <div v-for="stat in stats" :key="stat.label" class="diag-stat">
              <span class="diag-stat-icon">
                <el-icon><component :is="stat.icon" /></el-icon>
              </span>
              <strong>{{ stat.value }}</strong>
              <span>{{ stat.label }}</span>
            </div>
          </div>
        </section>

        <section v-if="courses.length" class="diag-section">
          <div class="diag-section-head">
            <span class="diag-section-icon course">
              <el-icon><Collection /></el-icon>
            </span>
            <div>
              <h3>错题分布</h3>
              <p>按课程 / 阶段汇总当前错题</p>
            </div>
          </div>
          <div class="course-grid">
            <article
              v-for="course in courses"
              :key="course.course_id"
              class="course-card"
            >
              <div class="course-card-head">
                <div class="course-card-title">
                  <strong>{{ course.course_name }}</strong>
                  <span>{{ course.stage_name || '未分阶段' }}</span>
                </div>
                <span class="course-count">{{ course.count }} 题</span>
              </div>
              <div class="course-bar">
                <span :style="{ width: `${coursePercent(course.count)}%` }" />
              </div>
            </article>
          </div>
        </section>

        <section
          v-for="group in [
            { key: 'weak', title: '薄弱知识点', desc: '优先补强这些概念和规则', items: diagnosis.weak_points, tone: 'blue' },
            { key: 'errors', title: '错误模式', desc: '这些失分方式最值得警惕', items: diagnosis.error_patterns, tone: 'amber' },
            { key: 'plan', title: '复习建议', desc: '按下面的顺序安排练习', items: diagnosis.suggestions, tone: 'green' },
          ]"
          v-show="group.items.length"
          :key="group.key"
          class="diag-insight"
          :class="group.tone"
        >
          <div class="diag-section-head">
            <span class="diag-section-icon">
              <el-icon><component :is="sectionIcon(group.title)" /></el-icon>
            </span>
            <div>
              <h3>{{ group.title }}</h3>
              <p>{{ group.desc }}</p>
            </div>
            <span class="diag-section-count">{{ group.items.length }}</span>
          </div>
          <ol class="insight-list">
            <li v-for="(item, index) in group.items" :key="`${group.key}-${index}`">
              <span class="insight-index">{{ index + 1 }}</span>
              <p>{{ item }}</p>
            </li>
          </ol>
        </section>

        <p class="diag-meta">
          基于 {{ diagnosis.question_count }} 道错题
          <template v-if="modelName"> · {{ modelName }}</template>
        </p>
      </template>

      <el-empty
        v-else
        description="暂无诊断结果"
        :image-size="64"
      />
    </div>

    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
      <el-button
        type="primary"
        :icon="RefreshRight"
        :loading="loading"
        @click="emit('retry')"
      >
        重新诊断
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.diag-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-right: 4px;
}

.diag-head-icon {
  display: inline-grid;
  place-items: center;
  width: 40px;
  height: 40px;
  flex: none;
  border-radius: 12px;
  background: linear-gradient(135deg, var(--brand), #4e9bf0);
  color: #fff;
  box-shadow: 0 6px 16px rgba(38, 112, 204, 0.24);
}

.diag-head-copy {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.diag-head-copy strong {
  color: var(--ink);
  font-size: 17px;
  font-weight: 650;
}

.diag-head-copy span {
  overflow: hidden;
  color: var(--ink-3);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.diag-model {
  margin-left: auto;
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.diag-body {
  display: flex;
  flex-direction: column;
  gap: 18px;
  max-height: min(68vh, 660px);
  overflow-y: auto;
  padding-right: 4px;
}

.diag-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  min-height: 240px;
  color: var(--ink-3);
  font-size: 13px;
  text-align: center;
}

.diag-loading .el-icon {
  color: var(--brand);
}

.diag-loading strong {
  color: var(--ink);
  font-size: 15px;
}

.diag-error {
  margin-top: 4px;
}

.diag-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) minmax(300px, 1fr);
  gap: 20px;
  padding: 20px 22px;
  border: 1px solid var(--brand-100);
  border-radius: var(--radius-lg);
  background:
    radial-gradient(520px 180px at 0% 0%, rgba(38, 112, 204, 0.1), transparent 70%),
    linear-gradient(135deg, var(--brand-50), var(--surface));
}

.diag-hero-eyebrow {
  color: var(--brand-700);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.diag-hero-main p {
  margin-top: 8px;
  color: var(--ink);
  font-size: 15px;
  line-height: 1.85;
}

.diag-stats {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
  align-content: center;
}

.diag-stat {
  display: grid;
  grid-template-columns: 28px minmax(0, 1fr);
  grid-template-rows: auto auto;
  column-gap: 8px;
  align-items: center;
  padding: 10px 12px;
  border: 1px solid var(--line-2);
  border-radius: var(--radius-sm);
  background: var(--aurora-card);
}

.diag-stat-icon {
  display: grid;
  grid-row: span 2;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: var(--brand-50);
  color: var(--brand);
  font-size: 14px;
}

.diag-stat strong {
  color: var(--ink);
  font-size: 18px;
  font-weight: 750;
  line-height: 1.1;
}

.diag-stat > span:last-child {
  color: var(--ink-3);
  font-size: 11px;
}

.diag-section {
  padding: 18px 20px;
  border: 1px solid var(--line-2);
  border-radius: var(--radius-lg);
  background: var(--aurora-card);
  box-shadow: var(--shadow-xs);
}

.diag-section-head {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.diag-section-head h3 {
  color: var(--ink);
  font-size: 15px;
  font-weight: 650;
}

.diag-section-head p {
  margin-top: 3px;
  color: var(--ink-3);
  font-size: 12px;
}

.diag-section-icon {
  display: inline-grid;
  place-items: center;
  width: 30px;
  height: 30px;
  flex: none;
  border-radius: 9px;
  font-size: 15px;
}

.diag-section-icon.course {
  background: var(--violet-50);
  color: var(--violet);
}

.diag-section-count {
  margin-left: auto;
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--surface-2);
  color: var(--ink-3);
  font-size: 11px;
}

.course-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  margin-top: 14px;
}

.course-card {
  padding: 12px 14px;
  border: 1px solid var(--line-2);
  border-radius: var(--radius-md);
  background: var(--surface-2);
}

.course-card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.course-card-title {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.course-card-title strong {
  overflow: hidden;
  color: var(--ink);
  font-size: 13px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.course-card-title span {
  overflow: hidden;
  color: var(--ink-3);
  font-size: 11px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.course-count {
  flex: none;
  color: var(--brand-700);
  font-size: 12px;
  font-weight: 600;
}

.course-bar {
  height: 6px;
  margin-top: 10px;
  overflow: hidden;
  border-radius: 999px;
  background: var(--line-2);
}

.course-bar span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--brand), #8bb6ec);
}

.diag-insight {
  padding: 18px 20px;
  border: 1px solid var(--line-2);
  border-left-width: 4px;
  border-radius: var(--radius-lg);
  background: var(--aurora-card);
  box-shadow: var(--shadow-xs);
}

.diag-insight.blue {
  border-left-color: var(--brand);
}

.diag-insight.amber {
  border-left-color: var(--yellow);
}

.diag-insight.green {
  border-left-color: var(--aqua);
}

.diag-insight.blue .diag-section-icon {
  background: var(--brand-50);
  color: var(--brand);
}

.diag-insight.amber .diag-section-icon {
  background: var(--yellow-50);
  color: var(--yellow);
}

.diag-insight.green .diag-section-icon {
  background: var(--aqua-50);
  color: var(--aqua);
}

.insight-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin: 14px 0 0;
  padding: 0;
  list-style: none;
}

.insight-list li {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 12px;
  border-radius: var(--radius-sm);
  background: var(--surface-2);
}

.insight-list p {
  margin: 0;
  color: var(--ink-2);
  font-size: 13px;
  line-height: 1.75;
  word-break: break-word;
}

.insight-index {
  display: inline-grid;
  place-items: center;
  width: 22px;
  height: 22px;
  flex: none;
  border-radius: 7px;
  background: var(--brand-50);
  color: var(--brand-700);
  font-size: 11px;
  font-weight: 700;
}

.diag-insight.amber .insight-index {
  background: var(--yellow-50);
  color: var(--yellow);
}

.diag-insight.green .insight-index {
  background: var(--aqua-50);
  color: var(--aqua);
}

.diag-meta {
  margin: 0;
  padding-bottom: 2px;
  color: var(--muted);
  font-size: 11px;
  text-align: right;
}

@media (max-width: 760px) {
  .diag-hero,
  .course-grid {
    grid-template-columns: 1fr;
  }

  .diag-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
