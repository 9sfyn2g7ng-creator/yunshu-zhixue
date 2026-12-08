<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ChatDotRound, Microphone, VideoPlay } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import { createInterviewSession, fetchInterviewSessions } from '@/api/studentInterview'
import { fetchStudentDirections } from '@/api/studentCatalog'
import { describeApiError } from '@/types/api/common'
import type { StudentDirectionSummary } from '@/types/api/catalog'
import type {
  InterviewDifficulty,
  InterviewSessionSummary,
} from '@/types/api/interview'
import {
  difficultyLabel,
  formatScore,
  interviewStatusLabel,
  statusTagType,
} from '@/utils/interview'
import { formatDateTime } from '@/utils/practice'

const router = useRouter()

const directions = ref<StudentDirectionSummary[]>([])
const directionId = ref('')
const difficulty = ref<InterviewDifficulty>('basic')
const loading = ref(false)
const starting = ref(false)
const history = ref<InterviewSessionSummary[]>([])
const historyTotal = ref(0)
const historyPage = ref(1)
const historyLoading = ref(false)

const selectedDirection = computed(
  () => directions.value.find((item) => item.id === directionId.value) ?? null,
)
const completedCount = computed(
  () => history.value.filter((item) => item.status === 'completed').length,
)
const bestScore = computed(() => {
  const scores = history.value
    .filter((item) => item.status === 'completed' && item.total_score !== null)
    .map((item) => item.total_score as number)
  return scores.length ? Math.max(...scores) : null
})
const latest = computed(() => history.value[0] ?? null)

async function loadDirections(): Promise<void> {
  try {
    directions.value = await fetchStudentDirections()
    directionId.value = directions.value[0]?.id ?? ''
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

async function loadHistory(): Promise<void> {
  historyLoading.value = true
  try {
    const result = await fetchInterviewSessions({
      page: historyPage.value,
      page_size: 8,
    })
    history.value = result.items
    historyTotal.value = result.meta.total
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    historyLoading.value = false
  }
}

async function startInterview(): Promise<void> {
  if (!directionId.value || starting.value) {
    return
  }
  try {
    await ElMessageBox.confirm(
      '面试支持浏览器语音转文字：录音只用于实时转写，不保存音频，也不会上传入库；你也可以全程使用文字作答。是否同意并开始？',
      '录音与隐私说明',
      {
        confirmButtonText: '同意并开始',
        cancelButtonText: '取消',
        type: 'info',
        closeOnClickModal: false,
      },
    )
  } catch {
    return
  }

  starting.value = true
  try {
    const result = await createInterviewSession({
      direction_id: directionId.value,
      difficulty: difficulty.value,
    })
    if (result.warnings?.length) {
      ElMessage.warning({
        message: result.warnings.join('；'),
        duration: 6000,
        showClose: true,
      })
    }
    await router.push({ path: '/interview/session', query: { session_id: result.session.id } })
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    starting.value = false
  }
}

function openSession(row: InterviewSessionSummary): void {
  if (row.status === 'in_progress') {
    void router.push({ path: '/interview/session', query: { session_id: row.id } })
    return
  }
  void router.push({ path: '/interview/report', query: { session_id: row.id } })
}

onMounted(() => {
  loading.value = true
  Promise.all([loadDirections(), loadHistory()]).finally(() => {
    loading.value = false
  })
})
</script>

<template>
  <div class="page interview-page" v-loading="loading">
    <PageHeader title="AI 面试">
      <template #actions>
        <el-button :icon="Microphone" @click="ElMessage.info('面试开始前会再次说明录音用途')">
          录音说明
        </el-button>
      </template>
    </PageHeader>

    <section class="interview-hero surface-card">
      <div class="hero-copy">
        <span class="eyebrow">模拟真实技术面试</span>
        <h1>5 道题，一次深度复盘</h1>
        <p>
          选择方向和难度开始。每题提交后不可修改，最多一次追问；中途退出保留 24 小时。
        </p>
        <div class="hero-stats">
          <div><strong>5</strong><span>道主问题</span></div>
          <div><strong>1</strong><span>次追问 / 题</span></div>
          <div><strong>24h</strong><span>进度保留</span></div>
          <div><strong>{{ bestScore === null ? '—' : formatScore(bestScore) }}</strong><span>历史最高分</span></div>
        </div>
      </div>
      <div class="hero-badge">
        <el-icon :size="26"><ChatDotRound /></el-icon>
        <span>基础知识 40</span>
        <span>项目经验 35</span>
        <span>表达逻辑 25</span>
      </div>
    </section>

    <section class="config-card surface-card">
      <div class="config-head">
        <div>
          <h2>面试配置</h2>
          <p>岗位按方向默认，轮次默认初试。</p>
        </div>
        <el-tag effect="plain">一期面试次数不限</el-tag>
      </div>

      <div class="config-grid">
        <label class="field">
          <span>方向</span>
          <el-select v-model="directionId" placeholder="选择方向">
            <el-option
              v-for="item in directions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </label>

        <div class="field">
          <span>难度</span>
          <el-radio-group v-model="difficulty">
            <el-radio-button value="basic">基础</el-radio-button>
            <el-radio-button value="advanced">进阶</el-radio-button>
          </el-radio-group>
        </div>

        <div class="field">
          <span>面试规则</span>
          <div class="rule-inline">
            <el-tag size="small" effect="plain">文字作答</el-tag>
            <el-tag size="small" effect="plain">语音转写</el-tag>
            <el-tag size="small" effect="plain">生成报告</el-tag>
          </div>
        </div>
      </div>

      <div class="config-footer">
        <p class="privacy-note">
          <el-icon><Microphone /></el-icon>
          语音仅用于实时转写，音频不保存、不入库；开始前会再次弹窗确认。
        </p>
        <el-button
          type="primary"
          size="large"
          :icon="VideoPlay"
          :disabled="!directionId"
          :loading="starting"
          @click="startInterview"
        >
          开始面试
        </el-button>
      </div>
    </section>

    <section class="history-card surface-card">
      <div class="history-head">
        <div>
          <h2>面试记录</h2>
          <p>进行中的面试可继续；已完成的面试可查看报告。</p>
        </div>
        <div class="history-stats">
          <span>已完成 {{ completedCount }}</span>
          <span v-if="latest">最近 {{ formatDateTime(latest.created_at) }}</span>
        </div>
      </div>

      <el-table v-loading="historyLoading" :data="history" empty-text="还没有面试记录">
        <el-table-column label="方向 / 难度" min-width="200">
          <template #default="{ row }">
            <div class="history-title">
              <strong>{{ row.direction_name }}</strong>
              <span class="muted">{{ difficultyLabel(row.difficulty) }} · {{ row.position }} · {{ row.round }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTagType(row.status)">
              {{ interviewStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="总分" width="100">
          <template #default="{ row }">
            {{ row.status === 'completed' ? formatScore(row.total_score) : '—' }}
          </template>
        </el-table-column>
        <el-table-column label="时间" width="180">
          <template #default="{ row }">
            {{ formatDateTime(row.submitted_at || row.created_at) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'in_progress'"
              type="primary"
              link
              @click="openSession(row)"
            >
              继续面试
            </el-button>
            <el-button
              v-else-if="row.status !== 'expired'"
              type="primary"
              link
              @click="openSession(row)"
            >
              查看报告
            </el-button>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="historyTotal > 8" class="history-pager">
        <el-pagination
          v-model:current-page="historyPage"
          :page-size="8"
          :total="historyTotal"
          layout="prev, pager, next"
          @current-change="loadHistory"
        />
      </div>
    </section>
  </div>
</template>

<style scoped>
.interview-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.interview-hero {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 260px;
  gap: 28px;
  padding: 32px 36px;
  background:
    radial-gradient(720px 320px at 6% 0%, rgba(98, 80, 214, 0.12), transparent 60%),
    radial-gradient(520px 300px at 92% 100%, rgba(42, 120, 214, 0.1), transparent 60%),
    var(--surface);
}

.eyebrow {
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--violet);
}

.hero-copy h1 {
  margin-top: 10px;
  font-size: 32px;
  letter-spacing: -0.02em;
}

.hero-copy > p {
  max-width: 620px;
  margin-top: 12px;
  font-size: 14px;
  line-height: 1.8;
  color: var(--ink-3);
}

.hero-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-top: 26px;
}

.hero-stats div {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 12px 14px;
  border-radius: var(--radius-md);
  background: var(--surface-2);
  border: 1px solid var(--line-2);
}

.hero-stats strong {
  font-size: 20px;
  font-variant-numeric: tabular-nums;
}

.hero-stats span {
  font-size: 12px;
  color: var(--ink-3);
}

.hero-badge {
  align-self: center;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 22px;
  border-radius: var(--radius-lg);
  background: linear-gradient(145deg, rgba(98, 80, 214, 0.1), rgba(42, 120, 214, 0.06));
  border: 1px solid rgba(98, 80, 214, 0.16);
  color: var(--violet);
  font-size: 13px;
}

.hero-badge .el-icon {
  color: var(--violet);
}

.config-card,
.history-card {
  padding: 24px 28px;
}

.config-head,
.history-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 18px;
}

.config-head h2,
.history-head h2 {
  font-size: 17px;
  font-weight: 650;
}

.config-head p,
.history-head p {
  margin-top: 5px;
  font-size: 13px;
  color: var(--ink-3);
}

.config-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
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

.rule-inline {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.config-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-top: 22px;
  padding-top: 18px;
  border-top: 1px solid var(--line-2);
}

.privacy-note {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--ink-3);
}

.history-stats {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: var(--ink-3);
}

.history-title {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.history-title span {
  font-size: 12px;
}

.history-pager {
  display: flex;
  justify-content: flex-end;
  padding-top: 14px;
}

@media (max-width: 1080px) {
  .interview-hero,
  .config-grid {
    grid-template-columns: 1fr;
  }

  .hero-stats {
    grid-template-columns: repeat(2, 1fr);
  }

  .config-footer {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>