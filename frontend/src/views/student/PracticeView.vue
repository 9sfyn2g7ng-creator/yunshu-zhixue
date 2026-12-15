<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Collection, EditPen, List, Timer } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import SectionTabs from '@/components/common/SectionTabs.vue'
import { createPracticeSession, fetchPracticeSessions } from '@/api/studentPractice'
import { fetchStudentDirectionDetail, fetchStudentDirections } from '@/api/studentCatalog'
import { describeApiError } from '@/types/api/common'
import type { StudentDirectionDetail, StudentDirectionSummary } from '@/types/api/catalog'
import type {
  CreatePracticeSessionPayload,
  PracticeMode,
  PracticeOrder,
  PracticeSessionSummary,
} from '@/types/api/practice'
import type { StudentHomeCourse } from '@/types/api/home'
import { formatClock, formatDateTime } from '@/utils/practice'

const route = useRoute()
const router = useRouter()

const modes = [
  {
    value: 'stage' as PracticeMode,
    title: '阶段自由练习',
    desc: '从所选阶段下全部已上架课程抽题，整卷提交后统一判分。',
    icon: List,
    accent: 'blue',
  },
  {
    value: 'course' as PracticeMode,
    title: '课程专项练习',
    desc: '只抽取所选课程题目，适合学完一门课后立即巩固。',
    icon: Collection,
    accent: 'green',
  },
  {
    value: 'exam' as PracticeMode,
    title: '模拟考试',
    desc: '按阶段组卷，20 题 / 30 分钟 / 60 分及格，优先未做过的题。',
    icon: Timer,
    accent: 'orange',
  },
]

const directions = ref<StudentDirectionSummary[]>([])
const detail = ref<StudentDirectionDetail | null>(null)
const mode = ref<PracticeMode>('stage')
const directionId = ref('')
const stageId = ref('')
const courseId = ref('')
const count = ref(20)
const order = ref<PracticeOrder>('random')
const loading = ref(false)
const starting = ref(false)
const inProgress = ref<PracticeSessionSummary | null>(null)

const stages = computed(() => detail.value?.stages ?? [])
const currentStage = computed(() => stages.value.find((stage) => stage.id === stageId.value) ?? null)
const courses = computed<StudentHomeCourse[]>(() => currentStage.value?.courses ?? [])
const activeMode = computed(() => modes.find((item) => item.value === mode.value) ?? modes[0])
const canStart = computed(() => {
  if (!directionId.value || !stageId.value) {
    return false
  }
  return mode.value !== 'course' || Boolean(courseId.value)
})

async function loadDirections(): Promise<void> {
  loading.value = true
  try {
    directions.value = await fetchStudentDirections()
    const queryDirection = String(route.query.direction_id || '')
    const preferred = directions.value.find((item) => item.id === queryDirection) ?? directions.value[0]
    directionId.value = preferred?.id ?? ''
    if (directionId.value) {
      await loadDetail(true)
    }
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    loading.value = false
  }
}

async function loadDetail(resetSelection: boolean): Promise<void> {
  if (!directionId.value) {
    detail.value = null
    return
  }
  try {
    detail.value = await fetchStudentDirectionDetail(directionId.value)
    if (resetSelection || !stages.value.some((stage) => stage.id === stageId.value)) {
      stageId.value = stages.value[0]?.id ?? ''
    }
    syncCourse()
  } catch (error) {
    detail.value = null
    ElMessage.error(describeApiError(error))
  }
}

function syncCourse(): void {
  if (!courses.value.some((course) => course.id === courseId.value)) {
    courseId.value = courses.value[0]?.id ?? ''
  }
}

function selectMode(value: PracticeMode): void {
  mode.value = value
  if (value === 'course') {
    syncCourse()
  }
  void loadInProgress()
}

function onDirectionChange(): void {
  stageId.value = ''
  courseId.value = ''
  void loadDetail(true)
}

function onStageChange(): void {
  syncCourse()
}

function startPractice(): void {
  if (!canStart.value || starting.value) {
    return
  }
  const payload: CreatePracticeSessionPayload = {
    mode: mode.value,
    scope_id: mode.value === 'course' ? courseId.value : stageId.value,
  }
  if (mode.value !== 'exam') {
    payload.count = count.value
    payload.order = order.value
  }
  starting.value = true
  createPracticeSession(payload)
    .then((result) => {
      if (result.warnings?.length) {
        ElMessage.warning({
          message: result.warnings.join('；'),
          duration: 6000,
          showClose: true,
        })
      }
      void router.push({ path: '/practice/quiz', query: { session_id: result.session.id } })
    })
    .catch((error) => ElMessage.error(describeApiError(error)))
    .finally(() => {
      starting.value = false
    })
}

async function loadInProgress(): Promise<void> {
  inProgress.value = null
  try {
    const result = await fetchPracticeSessions({
      mode: mode.value,
      status: 'in_progress',
      page_size: 5,
    })
    inProgress.value = result.items[0] ?? null
  } catch {
    inProgress.value = null
  }
}

function resume(session: PracticeSessionSummary | null): void {
  if (!session) {
    return
  }
  void router.push({ path: '/practice/quiz', query: { session_id: session.id } })
}

onMounted(() => {
  void loadDirections()
  void loadInProgress()
  if (route.query.focus === 'history') {
    void router.replace('/practice/records')
  }
})
</script>

<template>
  <div class="page practice-page" v-loading="loading">
    <PageHeader title="刷题频道">
      <template #title>
        <SectionTabs section="practice" />
      </template>
      <template #actions>
        <el-button :icon="EditPen" @click="router.push('/wrong-book')">错题本</el-button>
      </template>
    </PageHeader>

    <section v-if="inProgress" class="resume-banner surface-card">
      <div class="resume-copy">
        <span class="resume-eyebrow">未完成的一轮</span>
        <strong>{{ inProgress.title }}</strong>
        <span class="muted">
          {{ inProgress.question_count }} 题 · 已用时 {{ formatClock(inProgress.elapsed_ms) }} ·
          {{ formatDateTime(inProgress.last_activity_at) }}
        </span>
      </div>
      <el-button type="primary" @click="resume(inProgress)">继续作答</el-button>
    </section>

    <section class="mode-grid">
      <button
        v-for="item in modes"
        :key="item.value"
        type="button"
        class="mode-card surface-card"
        :class="[`accent-${item.accent}`, { active: mode === item.value }]"
        @click="selectMode(item.value)"
      >
        <span class="mode-icon">
          <el-icon><component :is="item.icon" /></el-icon>
        </span>
        <span class="mode-title">{{ item.title }}</span>
        <span class="mode-desc">{{ item.desc }}</span>
        <span class="mode-check">{{ mode === item.value ? '已选择' : '选择模式' }}</span>
      </button>
    </section>

    <section class="config surface-card">
      <div class="config-heading">
        <div>
          <h2>{{ activeMode.title }}配置</h2>
          <p>{{ activeMode.desc }}</p>
        </div>
        <el-tag effect="plain">题型配比 判断 20% · 单选 40% · 多选 20% · 简答 20%</el-tag>
      </div>

      <div class="config-form">
        <label class="field">
          <span>方向</span>
          <el-select v-model="directionId" placeholder="选择方向" @change="onDirectionChange">
            <el-option
              v-for="item in directions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </label>

        <label class="field">
          <span>阶段</span>
          <el-select
            v-model="stageId"
            placeholder="选择阶段"
            :disabled="!directionId"
            @change="onStageChange"
          >
            <el-option
              v-for="stage in stages"
              :key="stage.id"
              :label="stage.name"
              :value="stage.id"
            />
          </el-select>
        </label>

        <label v-if="mode === 'course'" class="field">
          <span>课程</span>
          <el-select v-model="courseId" placeholder="选择课程" :disabled="!stageId">
            <el-option
              v-for="course in courses"
              :key="course.id"
              :label="course.name"
              :value="course.id"
            />
          </el-select>
        </label>

        <div v-if="mode !== 'exam'" class="field">
          <span>题量</span>
          <el-radio-group v-model="count">
            <el-radio-button :value="10">10 题</el-radio-button>
            <el-radio-button :value="20">20 题</el-radio-button>
            <el-radio-button :value="30">30 题</el-radio-button>
          </el-radio-group>
        </div>

        <div v-if="mode !== 'exam'" class="field">
          <span>刷题顺序</span>
          <el-radio-group v-model="order">
            <el-radio-button value="sequence">顺序</el-radio-button>
            <el-radio-button value="random">随机</el-radio-button>
          </el-radio-group>
        </div>
      </div>

      <div v-if="mode === 'exam'" class="exam-rules">
        <div><strong>20</strong><span>题</span></div>
        <div><strong>30</strong><span>分钟</span></div>
        <div><strong>60</strong><span>分及格</span></div>
        <p>判断 5 + 单选 10 + 多选 3 + 简答 2；基础 70% + 进阶 30%；到点自动交卷。</p>
      </div>

      <div class="config-footer">
        <span class="muted">
          <template v-if="mode === 'course' && !courses.length">该阶段暂无可选课程</template>
          <template v-else-if="mode !== 'exam'">顺序练习会从上次未提交的同一范围继续；随机练习每轮重新抽题。</template>
          <template v-else>提交后统一判分，结果页展示分题型正确率，不显示排名。</template>
        </span>
        <el-button
          type="primary"
          size="large"
          :disabled="!canStart"
          :loading="starting"
          @click="startPractice"
        >
          开始{{ activeMode.title }}
        </el-button>
      </div>
    </section>

    </div>
</template>

<style scoped>
:global(html.student-aurora) .mode-card,
:global(html.student-aurora) .config,
:global(html.student-aurora) .resume-banner {
  border-color: var(--line);
  box-shadow: var(--shadow-xs);
}

:global(html.student-aurora) .mode-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-sm);
}

.practice-page {
  display: flex;
  flex-direction: column;
  gap: 26px;
}

.resume-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 20px 24px;
  border-color: var(--brand-100);
  border-radius: 16px;
  background:
    linear-gradient(120deg, rgba(42, 120, 214, 0.08), rgba(42, 120, 214, 0) 55%),
    var(--surface);
}

.resume-copy {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.resume-eyebrow {
  font-size: 12px;
  letter-spacing: 0.08em;
  color: var(--brand);
  text-transform: uppercase;
}

.resume-copy strong {
  font-size: 17px;
}

.mode-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.mode-card {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 12px;
  min-height: 208px;
  padding: 24px;
  border-radius: 18px;
  text-align: left;
  cursor: pointer;
  transition: border-color var(--motion-base) var(--ease-out),
    box-shadow var(--motion-base) var(--ease-out), transform var(--motion-base) var(--ease-out);
  background: var(--aurora-card);
}

.mode-card:hover {
  transform: translateY(-3px);
  border-color: var(--brand-100);
  box-shadow: var(--shadow-md);
}

.mode-card.active {
  border-color: var(--brand);
  box-shadow: 0 0 0 3px rgba(42, 120, 214, 0.1), var(--shadow-sm);
}

.mode-icon {
  display: inline-grid;
  place-items: center;
  width: 46px;
  height: 46px;
  border-radius: 12px;
  font-size: 20px;
  color: #fff;
  background: linear-gradient(135deg, var(--brand), #4e9bf0);
}

.accent-green .mode-icon {
  background: linear-gradient(135deg, #2f9e74, #52c39a);
}

.accent-orange .mode-icon {
  background: linear-gradient(135deg, #e07b39, #f0a35e);
}

.mode-title {
  font-size: 16px;
  font-weight: 650;
  color: var(--ink);
}

.mode-desc {
  font-size: 13px;
  line-height: 1.65;
  color: var(--ink-3);
}

.mode-check {
  margin-top: 2px;
  font-size: 12px;
  color: var(--brand);
}

.mode-card:not(.active) .mode-check {
  color: var(--ink-3);
}

.config {
  padding: 28px;
  border-radius: 18px;
}

.config-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 20px;
}

.config-heading h2 {
  font-size: 17px;
  font-weight: 650;
}

.config-heading p {
  margin-top: 5px;
  font-size: 13px;
  color: var(--ink-3);
}

.config-form {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px 18px;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 13px;
  color: var(--ink-2);
}

.field :deep(.el-select) {
  width: 100%;
}

.exam-rules {
  display: flex;
  align-items: center;
  gap: 28px;
  margin-top: 18px;
  padding: 16px 20px;
  border-radius: var(--radius-md);
  background: var(--surface-2);
  border: 1px dashed var(--line);
}

.exam-rules div {
  display: flex;
  align-items: baseline;
  gap: 4px;
}

.exam-rules strong {
  font-size: 22px;
  color: var(--ink);
}

.exam-rules span {
  font-size: 13px;
  color: var(--ink-3);
}

.exam-rules p {
  flex: 1;
  font-size: 13px;
  line-height: 1.6;
  color: var(--ink-3);
}

.config-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-top: 22px;
  padding-top: 18px;
  border-top: 1px solid var(--line-2);
  font-size: 13px;
}

@media (max-width: 1080px) {
  .mode-grid,
  .config-form {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .config-heading {
    flex-direction: column;
  }
}

@media (max-width: 680px) {
  .mode-grid,
  .config-form {
    grid-template-columns: 1fr;
  }

  .mode-card {
    min-height: 0;
    padding: 20px;
  }

  .config {
    padding: 22px 18px;
  }

  .exam-rules,
  .config-footer,
  .resume-banner {
    align-items: stretch;
    flex-direction: column;
  }

  .exam-rules {
    gap: 14px;
  }
}
</style>
