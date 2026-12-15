<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts/core'
import { BarChart, LineChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { Download, Refresh, InfoFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import AdminStatCard from '@/components/admin/AdminStatCard.vue'
import { fetchDashboardSummary, fetchDashboardTrend, exportDashboard } from '@/api/dashboard'
import { fetchContentOptions } from '@/api/adminContent'
import { describeApiError } from '@/types/api/common'
import type { ContentOptions } from '@/types/api/content'
import type { DashboardSummary, DashboardTrend } from '@/types/api/dashboard'

echarts.use([BarChart, LineChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])
type EChartsInstance = ReturnType<typeof echarts.init>

function formatDate(date: Date): string {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

const router = useRouter()
const today = new Date()
const startDate = new Date()
startDate.setDate(today.getDate() - 29)

const dateRange = ref<[string, string]>([formatDate(startDate), formatDate(today)])
const directionId = ref('')
const stageId = ref('')
const options = ref<ContentOptions>({ directions: [], stages: [], courses: [] })
const loading = ref(false)
const exporting = ref(false)
const summary = ref<DashboardSummary | null>(null)
const activeTrend = ref<DashboardTrend | null>(null)
const practiceTrend = ref<DashboardTrend | null>(null)
const interviewTrend = ref<DashboardTrend | null>(null)

const stageOptions = computed(() =>
  options.value.stages.filter(
    (stage) => !directionId.value || stage.direction_id === directionId.value,
  ),
)
const queryParams = computed(() => ({
  date_from: dateRange.value?.[0],
  date_to: dateRange.value?.[1],
  direction_id: directionId.value || undefined,
  stage_id: stageId.value || undefined,
}))

const kpis = computed(() => {
  const data = summary.value
  return [
    {
      label: '有效学员',
      value: loading.value || !data ? '—' : String(data.students.active_students),
      hint: data ? `总注册 ${data.students.total_registered} · 已注销 ${data.students.cancelled_students}` : '加载中',
      tone: 'brand' as const,
    },
    {
      label: '日活学员',
      value: loading.value || !data ? '—' : String(data.activity.dau),
      hint: data ? `周活 ${data.activity.wau} · 新增 ${data.students.new_students}` : '加载中',
      tone: 'aqua' as const,
    },
    {
      label: '模考及格率',
      value: loading.value || !data ? '—' : `${data.practice.exam_pass_rate}%`,
      hint: data
        ? `平均分 ${data.practice.exam_avg_score ?? '—'} · 模考 ${data.practice.exam_count} 次`
        : '加载中',
      tone: 'violet' as const,
    },
    {
      label: '面试平均分',
      value: loading.value || !data ? '—' : String(data.interview.avg_total_score ?? '—'),
      hint: data ? `面试 ${data.interview.interview_count} 次 · 下载 ${data.interview.report_download_count} 次` : '加载中',
      tone: 'accent' as const,
    },
  ]
})

const metrics = computed(() => {
  const data = summary.value
  if (!data) return []
  return [
    { label: '已学完课程', value: data.learning.completed_courses },
    { label: '阶段完成率', value: `${data.learning.stage_completion_rate}%` },
    { label: '方向完成率', value: `${data.learning.direction_completion_rate}%` },
    { label: '练习次数', value: data.practice.practice_count },
    { label: '模考次数', value: data.practice.exam_count },
    { label: '错题总数', value: data.practice.wrong_total },
    { label: '新增学员', value: data.students.new_students },
    { label: '报告下载', value: data.interview.report_download_count },
  ]
})

const activeChartEl = ref<HTMLDivElement>()
const activityChartEl = ref<HTMLDivElement>()
const directionChartEl = ref<HTMLDivElement>()
const abilityChartEl = ref<HTMLDivElement>()
let activeChart: EChartsInstance | null = null
let activityChart: EChartsInstance | null = null
let directionChart: EChartsInstance | null = null
let abilityChart: EChartsInstance | null = null

const chartColors = {
  brand: '#2f7cf6',
  violet: '#0891b2',
  aqua: '#0d9488',
  line: '#dbe8f5',
  label: '#607892',
  split: '#eaf1f9',
}

const axisStyle = {
  axisLine: { lineStyle: { color: chartColors.line } },
  axisLabel: { color: chartColors.label, fontSize: 12 },
  axisTick: { show: false },
}

const chartAria = { enabled: true }

function ensureCharts(): void {
  if (activeChartEl.value && !activeChart) activeChart = echarts.init(activeChartEl.value)
  if (activityChartEl.value && !activityChart) activityChart = echarts.init(activityChartEl.value)
  if (directionChartEl.value && !directionChart) directionChart = echarts.init(directionChartEl.value)
  if (abilityChartEl.value && !abilityChart) abilityChart = echarts.init(abilityChartEl.value)
}

function renderCharts(): void {
  ensureCharts()
  const dates = activeTrend.value?.points.map((point) => point.date.slice(5)) ?? []
  const activeValues = activeTrend.value?.points.map((point) => point.value) ?? []
  const practiceValues = practiceTrend.value?.points.map((point) => point.value) ?? []
  const interviewValues = interviewTrend.value?.points.map((point) => point.value) ?? []
  const directions = summary.value?.learning.directions ?? []
  const interview = summary.value?.interview

  activeChart?.setOption({
    color: [chartColors.brand],
    aria: chartAria,
    tooltip: { trigger: 'axis', confine: true },
    grid: { left: 8, right: 18, top: 26, bottom: 8, containLabel: true },
    xAxis: { type: 'category', boundaryGap: false, data: dates, ...axisStyle },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: chartColors.split } },
      axisLabel: axisStyle.axisLabel,
    },
    series: [
      {
        name: '日活学员',
        type: 'line',
        smooth: true,
        showSymbol: false,
        areaStyle: { opacity: 0.12 },
        data: activeValues,
      },
    ],
  }, true)

  activityChart?.setOption({
    color: [chartColors.brand, chartColors.violet],
    aria: chartAria,
    tooltip: { trigger: 'axis', confine: true },
    legend: { right: 8, top: 0, textStyle: { color: chartColors.label, fontSize: 12 } },
    grid: { left: 8, right: 18, top: 34, bottom: 8, containLabel: true },
    xAxis: { type: 'category', boundaryGap: false, data: dates, ...axisStyle },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: chartColors.split } },
      axisLabel: axisStyle.axisLabel,
    },
    series: [
      { name: '练习', type: 'line', smooth: true, showSymbol: false, data: practiceValues },
      { name: '面试', type: 'line', smooth: true, showSymbol: false, data: interviewValues },
    ],
  }, true)

  directionChart?.setOption({
    color: [chartColors.aqua],
    aria: chartAria,
    tooltip: { trigger: 'axis', confine: true },
    grid: { left: 8, right: 18, top: 22, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category',
      data: directions.map((item) => item.name),
      ...axisStyle,
    },
    yAxis: {
      type: 'value',
      max: 100,
      splitLine: { lineStyle: { color: chartColors.split } },
      axisLabel: { ...axisStyle.axisLabel, formatter: '{value}%' },
    },
    series: [
      {
        name: '完成率',
        type: 'bar',
        barMaxWidth: 34,
        data: directions.map((item) => item.completion_rate),
        label: {
          show: true,
          position: 'top',
          formatter: '{c}%',
          color: chartColors.label,
          fontSize: 12,
        },
      },
    ],
  }, true)

  abilityChart?.setOption({
    color: [chartColors.aqua],
    aria: chartAria,
    tooltip: { trigger: 'axis', confine: true },
    grid: { left: 8, right: 18, top: 22, bottom: 8, containLabel: true },
    xAxis: { type: 'category', data: ['基础知识', '项目经验', '表达逻辑'], ...axisStyle },
    yAxis: {
      type: 'value',
      max: 100,
      splitLine: { lineStyle: { color: chartColors.split } },
      axisLabel: axisStyle.axisLabel,
    },
    series: [
      {
        name: '平均分',
        type: 'bar',
        barMaxWidth: 34,
        data: [
          interview?.avg_basic_score ?? 0,
          interview?.avg_project_score ?? 0,
          interview?.avg_expression_score ?? 0,
        ],
        label: { show: true, position: 'top', color: chartColors.label, fontSize: 12 },
      },
    ],
  }, true)
}

async function loadOptions(): Promise<void> {
  try {
    options.value = await fetchContentOptions()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

async function loadData(): Promise<void> {
  loading.value = true
  try {
    const params = queryParams.value
    const [summaryResult, active, practice, interview] = await Promise.all([
      fetchDashboardSummary(params),
      fetchDashboardTrend(params, 'active_users'),
      fetchDashboardTrend(params, 'practice_count'),
      fetchDashboardTrend(params, 'interview_count'),
    ])
    summary.value = summaryResult
    activeTrend.value = active
    practiceTrend.value = practice
    interviewTrend.value = interview
    await nextTick()
    renderCharts()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    loading.value = false
  }
}

function onDirectionChange(): void {
  if (stageId.value && !stageOptions.value.some((stage) => stage.id === stageId.value)) {
    stageId.value = ''
  }
  void loadData()
}

function onFilterChange(): void {
  void loadData()
}

async function exportCsv(): Promise<void> {
  exporting.value = true
  try {
    const file = await exportDashboard(queryParams.value)
    const link = document.createElement('a')
    link.href = file.signed_url
    link.target = '_blank'
    link.rel = 'noopener'
    link.click()
    ElMessage.success('导出文件已生成，正在打开下载链接')
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    exporting.value = false
  }
}

function onResize(): void {
  activeChart?.resize()
  activityChart?.resize()
  directionChart?.resize()
  abilityChart?.resize()
}

onMounted(async () => {
  await nextTick()
  ensureCharts()
  window.addEventListener('resize', onResize)
  void loadOptions()
  void loadData()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  activeChart?.dispose()
  activityChart?.dispose()
  directionChart?.dispose()
  abilityChart?.dispose()
})
</script>

<template>
  <div class="admin-page">
    <AdminPageHeader title="数据看板">
      <template #actions>
        <el-button :icon="Download" :loading="exporting" @click="exportCsv">导出</el-button>
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
      </template>
    </AdminPageHeader>

    <div class="admin-toolbar">
      <div class="admin-toolbar-left">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          :clearable="false"
          style="width: 260px"
          @change="onFilterChange"
        />
        <el-select
          v-model="directionId"
          clearable
          placeholder="全部方向"
          style="width: 160px"
          @change="onDirectionChange"
        >
          <el-option
            v-for="direction in options.directions"
            :key="direction.id"
            :label="direction.name"
            :value="direction.id"
          />
        </el-select>
        <el-select
          v-model="stageId"
          clearable
          placeholder="全部阶段"
          style="width: 190px"
          @change="onFilterChange"
        >
          <el-option
            v-for="stage in stageOptions"
            :key="stage.id"
            :label="`${stage.direction_name} · ${stage.name}`"
            :value="stage.id"
          />
        </el-select>
      </div>
    </div>

    <section class="admin-kpi-grid">
      <AdminStatCard
        v-for="item in kpis"
        :key="item.label"
        :label="item.label"
        :value="item.value"
        :hint="item.hint"
        :tone="item.tone"
      />
    </section>

    <section class="dashboard-metrics" v-loading="loading">
      <div v-for="item in metrics" :key="item.label" class="dashboard-metric">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
      </div>
    </section>

    <section class="admin-chart-grid">
      <div class="surface-card admin-chart-card" v-loading="loading">
        <div class="admin-card-head">
          <div>
            <h3>日活跃学员趋势</h3>
            <p>{{ dateRange[0] }} 至 {{ dateRange[1] }}</p>
          </div>
        </div>
        <div ref="activeChartEl" class="dashboard-chart" />
      </div>

      <div class="surface-card admin-chart-card" v-loading="loading">
        <div class="admin-card-head">
          <div>
            <h3>练习 / 面试趋势</h3>
            <p>按提交时间统计</p>
          </div>
        </div>
        <div ref="activityChartEl" class="dashboard-chart" />
      </div>
    </section>

    <section class="admin-chart-grid">
      <div class="surface-card admin-chart-card" v-loading="loading">
        <div class="admin-card-head">
          <div>
            <h3>方向学习完成率</h3>
            <p>已学完必修课 / 已上架必修课</p>
          </div>
        </div>
        <div ref="directionChartEl" class="dashboard-chart" />
      </div>

      <div class="surface-card admin-chart-card" v-loading="loading">
        <div class="admin-card-head">
          <div>
            <h3>面试能力分</h3>
            <p>基础知识 / 项目经验 / 表达逻辑 · 满分 100</p>
          </div>
        </div>
        <div ref="abilityChartEl" class="dashboard-chart" />
      </div>
    </section>

    <section class="surface-card admin-chart-card course-rank-card" v-loading="loading">
      <div class="admin-card-head">
        <div>
          <h3>课程观看排行</h3>
          <p>按累计观看人数（进入过课程的去重学员）降序 · Top 10</p>
        </div>
        <el-button link @click="router.push('/admin/content?tab=recommended')">
          去配置推荐
        </el-button>
      </div>
      <el-table
        :data="summary?.course_views ?? []"
        size="small"
        empty-text="暂无课程观看数据"
      >
        <el-table-column label="#" width="56">
          <template #default="{ $index }">{{ $index + 1 }}</template>
        </el-table-column>
        <el-table-column label="课程" min-width="220">
          <template #default="{ row }">
            <strong>{{ row.name }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="方向 / 阶段" min-width="190">
          <template #default="{ row }">
            <span class="muted">{{ row.direction_name }} · {{ row.stage_name }}</span>
          </template>
        </el-table-column>
        <el-table-column label="观看人数" width="110" align="right">
          <template #default="{ row }">{{ row.viewer_count }}</template>
        </el-table-column>
        <el-table-column label="完成人数" width="110" align="right">
          <template #default="{ row }">{{ row.completed_count }}</template>
        </el-table-column>
      </el-table>
      <p class="rank-hint">用于内容运营挑选首页推荐视频；观看人数按进入课程的去重学员统计，不代表真实播放时长。</p>
    </section>

    <div class="admin-footer-note">
      <el-icon><InfoFilled /></el-icon>
      <span>日活 / 周活按成功登录去重；完成率分母为有该阶段学习记录或练习会话的学员，分子为阶段内已上架必修课全部完成。</span>
    </div>
  </div>
</template>

<style scoped>
.dashboard-metrics {
  display: grid;
  grid-template-columns: repeat(8, minmax(0, 1fr));
  gap: 10px;
  padding: 14px 16px;
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  background: var(--surface);
  box-shadow: var(--shadow-xs);
}

.dashboard-metric {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.dashboard-metric span {
  overflow: hidden;
  color: var(--muted);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dashboard-metric strong {
  color: var(--ink);
  font-size: 18px;
  font-weight: 750;
}

.dashboard-chart {
  height: 260px;
  margin-top: 14px;
}

.course-rank-card {
  padding-bottom: 18px;
}

.course-rank-card :deep(.el-table) {
  margin-top: 16px;
}

.rank-hint {
  margin-top: 10px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.7;
}

@media (max-width: 1200px) {
  .dashboard-metrics {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .dashboard-metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>