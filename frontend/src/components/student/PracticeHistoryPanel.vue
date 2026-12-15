<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchPracticeSessions } from '@/api/studentPractice'
import { fetchStudentDirectionDetail, fetchStudentDirections } from '@/api/studentCatalog'
import type { StudentDirectionDetail, StudentDirectionSummary } from '@/types/api/catalog'
import type { PracticeMode, PracticeSessionSummary } from '@/types/api/practice'
import { describeApiError } from '@/types/api/common'
import { formatClock, formatDateTime, statusLabel } from '@/utils/practice'

const props = withDefaults(
  defineProps<{
    mode?: PracticeMode | 'all'
    pageSize?: number
  }>(),
  {
    pageSize: 6,
  },
)

const router = useRouter()

const history = ref<PracticeSessionSummary[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const status = ref('')
const dateRange = ref<[string, string] | null>(null)
const directionId = ref('')
const stageId = ref('')
const questionCount = ref('')
const sort = ref<'recent' | 'result_desc' | 'result_asc'>('recent')

const directions = ref<StudentDirectionSummary[]>([])
const stages = ref<Array<{ id: string; name: string }>>([])
const detailCache = new Map<string, StudentDirectionDetail>()

const showScopeFilters = computed(() => props.mode !== 'wrong')
const showQuestionCount = computed(() => props.mode !== 'exam')

const title = computed(() => {
  switch (props.mode) {
    case 'stage':
      return '阶段自由练习记录'
    case 'course':
      return '课程专项练习记录'
    case 'exam':
      return '模拟考试记录'
    case 'wrong':
      return '错题重练记录'
    case 'all':
      return '全部练习记录'
    default:
      return '练习记录'
  }
})

const description = computed(() => {
  switch (props.mode) {
    case 'stage':
      return '仅显示阶段自由练习的进行中与已提交记录。'
    case 'course':
      return '仅显示课程专项练习的进行中与已提交记录。'
    case 'exam':
      return '仅显示模拟考试的进行中与已提交记录。'
    case 'wrong':
      return '仅显示错题重练的进行中与已提交记录。'
    case 'all':
      return '汇总阶段自由练习、课程专项练习与模拟考试的进行中、已提交记录。'
    default:
      return ''
  }
})

const hasFilters = computed(
  () =>
    Boolean(
      status.value ||
        dateRange.value ||
        directionId.value ||
        stageId.value ||
        questionCount.value ||
        sort.value !== 'recent',
    ),
)

const emptyText = computed(() => {
  if (hasFilters.value) {
    return '没有符合筛选条件的记录'
  }
  return !props.mode || props.mode === 'all'
    ? '还没有练习记录'
    : `还没有${title.value.replace('记录', '')}记录`
})

async function load(resetPage = false): Promise<void> {
  if (resetPage) {
    page.value = 1
  }
  loading.value = true
  try {
    const [startDate, endDate] = dateRange.value ?? []
    const result = await fetchPracticeSessions({
      mode: props.mode,
      status: status.value || undefined,
      direction_id: showScopeFilters.value && directionId.value ? directionId.value : undefined,
      stage_id: showScopeFilters.value && stageId.value ? stageId.value : undefined,
      question_count:
        showQuestionCount.value && questionCount.value ? Number(questionCount.value) : undefined,
      start_date: startDate || undefined,
      end_date: endDate || undefined,
      sort: sort.value,
      page: page.value,
      page_size: props.pageSize,
    })
    history.value = result.items
    total.value = result.meta.total
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    loading.value = false
  }
}

async function loadDirections(): Promise<void> {
  if (!showScopeFilters.value) {
    directions.value = []
    return
  }
  try {
    directions.value = await fetchStudentDirections()
  } catch {
    directions.value = []
  }
}

async function onDirectionChange(): Promise<void> {
  stageId.value = ''
  stages.value = []
  if (!directionId.value) {
    await load(true)
    return
  }
  try {
    let detail = detailCache.get(directionId.value)
    if (!detail) {
      detail = await fetchStudentDirectionDetail(directionId.value)
      detailCache.set(directionId.value, detail)
    }
    stages.value = detail.stages.map((stage) => ({ id: stage.id, name: stage.name }))
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
  await load(true)
}

function resetFilters(): void {
  status.value = ''
  dateRange.value = null
  directionId.value = ''
  stageId.value = ''
  stages.value = []
  questionCount.value = ''
  sort.value = 'recent'
  void load(true)
}

function resultText(session: PracticeSessionSummary): string {
  if (session.status !== 'submitted' || !session.result_summary) {
    return '—'
  }
  if (session.mode === 'exam') {
    return `${session.result_summary.score ?? 0} 分`
  }
  return `${session.result_summary.accuracy}%`
}

function statusTagType(session: PracticeSessionSummary): 'success' | 'warning' | 'info' {
  if (session.status === 'submitted') return 'success'
  if (session.status === 'in_progress') return 'warning'
  return 'info'
}

function resume(session: PracticeSessionSummary): void {
  void router.push({ path: '/practice/quiz', query: { session_id: session.id } })
}

function openResult(session: PracticeSessionSummary): void {
  void router.push({ path: '/practice/result', query: { session_id: session.id } })
}

watch(
  () => props.mode,
  () => {
    page.value = 1
    void loadDirections()
    void load(true)
  },
)

onMounted(() => {
  void loadDirections()
  void load()
})
</script>

<template>
  <section class="history surface-card">
    <div class="history-head">
      <div>
        <h2>{{ title }}</h2>
        <p>{{ description }}</p>
      </div>
      <el-button size="small" @click="resetFilters">重置筛选</el-button>
    </div>

    <div class="history-filters">
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        unlink-panels
        clearable
        class="filter-date"
        aria-label="按练习时间筛选"
        @change="load(true)"
      />
      <el-select
        v-if="showScopeFilters"
        v-model="directionId"
        clearable
        placeholder="全部方向"
        class="filter-select"
        aria-label="按方向筛选"
        @change="onDirectionChange"
      >
        <el-option
          v-for="direction in directions"
          :key="direction.id"
          :label="direction.name"
          :value="direction.id"
        />
      </el-select>
      <el-select
        v-if="showScopeFilters"
        v-model="stageId"
        clearable
        placeholder="全部阶段"
        class="filter-select"
        :disabled="!directionId"
        aria-label="按阶段筛选"
        @change="load(true)"
      >
        <el-option v-for="stage in stages" :key="stage.id" :label="stage.name" :value="stage.id" />
      </el-select>
      <el-select
        v-if="showQuestionCount"
        v-model="questionCount"
        clearable
        placeholder="全部题量"
        class="filter-select narrow"
        aria-label="按题量筛选"
        @change="load(true)"
      >
        <el-option value="10" label="10 题" />
        <el-option value="20" label="20 题" />
        <el-option value="30" label="30 题" />
      </el-select>
      <el-select
        v-model="status"
        clearable
        placeholder="全部状态"
        class="filter-select narrow"
        aria-label="按状态筛选"
        @change="load(true)"
      >
        <el-option value="in_progress" label="进行中" />
        <el-option value="submitted" label="已提交" />
      </el-select>
      <el-select
        v-model="sort"
        class="filter-select"
        aria-label="结果排序"
        @change="load(true)"
      >
        <el-option value="recent" label="最近练习" />
        <el-option value="result_desc" label="结果从高到低" />
        <el-option value="result_asc" label="结果从低到高" />
      </el-select>
    </div>

    <el-table
      v-loading="loading"
      :data="history"
      class="history-table"
      :empty-text="emptyText"
    >
      <el-table-column label="练习" min-width="260">
        <template #default="{ row }">
          <div class="history-title">
            <strong>{{ row.title }}</strong>
            <div class="history-tags">
              <el-tag size="small" :type="statusTagType(row)">{{ statusLabel(row.status) }}</el-tag>
              <el-tag
                v-if="row.status === 'submitted' && row.grading_status === 'pending'"
                size="small"
                type="warning"
              >
                判分中
              </el-tag>
              <el-tag
                v-else-if="row.status === 'submitted' && row.grading_status === 'failed'"
                size="small"
                type="danger"
              >
                判分失败
              </el-tag>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="题量" width="80">
        <template #default="{ row }">{{ row.question_count }} 题</template>
      </el-table-column>
      <el-table-column label="结果" width="100">
        <template #default="{ row }">{{ resultText(row) }}</template>
      </el-table-column>
      <el-table-column label="用时" width="100">
        <template #default="{ row }">{{ formatClock(row.elapsed_ms) }}</template>
      </el-table-column>
      <el-table-column label="开始时间" width="180">
        <template #default="{ row }">
          {{ formatDateTime(row.created_at) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="110" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.status === 'in_progress'"
            type="primary"
            link
            @click="resume(row)"
          >
            继续作答
          </el-button>
          <el-button
            v-else-if="row.status === 'submitted'"
            type="primary"
            link
            @click="openResult(row)"
          >
            查看结果
          </el-button>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="total > pageSize" class="history-pager">
      <el-pagination
        v-model:current-page="page"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        @current-change="() => load()"
      />
    </div>
  </section>
</template>

<style scoped>
.history {
  padding: 22px 24px 16px;
  scroll-margin-top: 90px;
}

.history-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 14px;
}

.history-head h2 {
  font-size: 17px;
  font-weight: 650;
}

.history-head p {
  margin-top: 5px;
  font-size: 13px;
  color: var(--ink-3);
}

.history-filters {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 14px;
}

.filter-date {
  width: 260px;
}

.filter-select {
  width: 150px;
}

.filter-select.narrow {
  width: 120px;
}

.history-title {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.history-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.history-table {
  width: 100%;
}

.history-pager {
  display: flex;
  justify-content: flex-end;
  padding: 14px 0 4px;
}

@media (max-width: 1080px) {
  .filter-date,
  .filter-select,
  .filter-select.narrow {
    width: 100%;
  }
}
</style>