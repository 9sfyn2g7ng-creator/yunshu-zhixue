<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Search, VideoPlay } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import SectionTabs from '@/components/common/SectionTabs.vue'
import CourseCover from '@/components/common/CourseCover.vue'
import CourseFavoriteButton from '@/components/student/CourseFavoriteButton.vue'
import CourseNoteButton from '@/components/student/CourseNoteButton.vue'
import CourseNoteDialog from '@/components/student/CourseNoteDialog.vue'
import {
  fetchCourseFavorites,
  fetchCourseNotes,
  fetchLearningHistory,
  fetchStudyPlan,
  recordCourseView,
  updateStudyPlan,
} from '@/api/studentHome'
import { fetchStudentDirectionDetail, fetchStudentDirections } from '@/api/studentCatalog'
import { describeApiError } from '@/types/api/common'
import type { StudentDirectionSummary } from '@/types/api/catalog'
import type { CourseNote, StudentHomeCourse, StudyPlan } from '@/types/api/home'
import { episodeLabel, withBilibiliPage } from '@/utils/course'
import { formatDateTime } from '@/utils/practice'

type TabKey = 'history' | 'favorites' | 'notes' | 'plan'

const route = useRoute()
const router = useRouter()
const initialTab = route.query.tab
const activeTab = ref<TabKey>(
  initialTab === 'favorites' || initialTab === 'notes' || initialTab === 'plan'
    ? initialTab
    : 'history',
)

const history = ref<StudentHomeCourse[]>([])
const historyTotal = ref(0)
const historyPage = ref(1)
const historyLoading = ref(false)

const favorites = ref<StudentHomeCourse[]>([])
const favoritesTotal = ref(0)
const favoritesPage = ref(1)
const favoritesLoading = ref(false)

const notes = ref<CourseNote[]>([])
const notesTotal = ref(0)
const notesPage = ref(1)
const notesLoading = ref(false)
const noteDialogVisible = ref(false)
const noteCourse = ref<StudentHomeCourse | null>(null)

const directions = ref<StudentDirectionSummary[]>([])
const stages = ref<Array<{ id: string; name: string }>>([])
const directionId = ref('')
const stageId = ref('')
const status = ref<'' | 'completed' | 'learning'>('')
const keyword = ref('')

const studyPlan = ref<StudyPlan | null>(null)
const planLoading = ref(false)
const planSaving = ref(false)
const weeklyDays = ref(5)
const weeklyCourses = ref(1)

const hasFilters = computed(
  () =>
    Boolean(
      directionId.value ||
        stageId.value ||
        keyword.value.trim() ||
        (activeTab.value === 'history' && status.value),
    ),
)

async function loadHistory(): Promise<void> {
  historyLoading.value = true
  try {
    const result = await fetchLearningHistory({
      direction_id: directionId.value || undefined,
      stage_id: stageId.value || undefined,
      status: status.value || undefined,
      keyword: keyword.value.trim() || undefined,
      page: historyPage.value,
      page_size: 12,
    })
    history.value = result.items
    historyTotal.value = result.meta.total
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    historyLoading.value = false
  }
}

async function loadFavorites(): Promise<void> {
  favoritesLoading.value = true
  try {
    const result = await fetchCourseFavorites({
      direction_id: directionId.value || undefined,
      stage_id: stageId.value || undefined,
      keyword: keyword.value.trim() || undefined,
      page: favoritesPage.value,
      page_size: 12,
    })
    favorites.value = result.items
    favoritesTotal.value = result.meta.total
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    favoritesLoading.value = false
  }
}

async function loadNotes(): Promise<void> {
  notesLoading.value = true
  try {
    const result = await fetchCourseNotes({
      direction_id: directionId.value || undefined,
      stage_id: stageId.value || undefined,
      keyword: keyword.value.trim() || undefined,
      page: notesPage.value,
      page_size: 12,
    })
    notes.value = result.items
    notesTotal.value = result.meta.total
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    notesLoading.value = false
  }
}

async function loadDirections(): Promise<void> {
  try {
    directions.value = await fetchStudentDirections()
  } catch {
    directions.value = []
  }
}

async function onDirectionChange(): Promise<void> {
  stageId.value = ''
  stages.value = []
  if (directionId.value) {
    try {
      const detail = await fetchStudentDirectionDetail(directionId.value)
      stages.value = detail.stages.map((stage) => ({ id: stage.id, name: stage.name }))
    } catch (error) {
      ElMessage.error(describeApiError(error))
    }
  }
  applyFilters()
}

function applyFilters(): void {
  historyPage.value = 1
  favoritesPage.value = 1
  notesPage.value = 1
  if (activeTab.value === 'history') {
    void loadHistory()
  } else if (activeTab.value === 'favorites') {
    void loadFavorites()
  } else if (activeTab.value === 'notes') {
    void loadNotes()
  }
}

function resetFilters(): void {
  directionId.value = ''
  stageId.value = ''
  stages.value = []
  status.value = ''
  keyword.value = ''
  applyFilters()
}

async function loadPlan(): Promise<void> {
  planLoading.value = true
  try {
    const result = await fetchStudyPlan()
    studyPlan.value = result
    weeklyDays.value = result.weekly_days
    weeklyCourses.value = result.weekly_courses
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    planLoading.value = false
  }
}

async function savePlan(): Promise<void> {
  planSaving.value = true
  try {
    const result = await updateStudyPlan({
      weekly_days: weeklyDays.value,
      weekly_courses: weeklyCourses.value,
    })
    studyPlan.value = result
    ElMessage.success('学习目标已更新')
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    planSaving.value = false
  }
}

async function switchTab(tab: TabKey): Promise<void> {
  if (activeTab.value === tab) return
  activeTab.value = tab
  if (tab === 'history') {
    await loadHistory()
  } else if (tab === 'favorites') {
    await loadFavorites()
  } else if (tab === 'notes') {
    await loadNotes()
  } else {
    await loadPlan()
  }
}

function openNoteDialog(course: StudentHomeCourse): void {
  noteCourse.value = course
  noteDialogVisible.value = true
}

function monthDay(value: string | undefined): string {
  if (!value) return ''
  return value.slice(5).replace('-', '/')
}

function openCourse(course: StudentHomeCourse): void {
  const target = withBilibiliPage(course.bilibili_url, course.last_page)
  if (target) {
    window.open(target, '_blank', 'noopener,noreferrer')
  }
  void recordCourseView(course.id, course.last_page ?? undefined).catch((error) =>
    ElMessage.error(describeApiError(error)),
  )
}

function onFavoriteChange(course: StudentHomeCourse, favorited: boolean): void {
  course.is_favorited = favorited
  if (!favorited) {
    favorites.value = favorites.value.filter((item) => item.id !== course.id)
    favoritesTotal.value = Math.max(0, favoritesTotal.value - 1)
  }
}

function initials(name: string): string {
  return (name || '课').trim().slice(0, 1)
}

onMounted(() => {
  void loadDirections()
  if (activeTab.value === 'history') {
    void loadHistory()
  } else if (activeTab.value === 'favorites') {
    void loadFavorites()
  } else if (activeTab.value === 'notes') {
    void loadNotes()
  } else {
    void loadPlan()
  }
})
</script>

<template>
  <div class="page my-learning-page">
    <PageHeader title="我的学习">
      <template #title>
        <SectionTabs section="learning" />
      </template>
      <template #actions>
        <el-button @click="router.push('/paths')">去学习路线</el-button>
      </template>
    </PageHeader>

    <nav class="sub-tabs" aria-label="我的学习分类">
      <button
        type="button"
        class="sub-tab"
        :class="{ active: activeTab === 'history' }"
        @click="switchTab('history')"
      >
        学习历史
        <span v-if="historyTotal">{{ historyTotal }}</span>
      </button>
      <button
        type="button"
        class="sub-tab"
        :class="{ active: activeTab === 'favorites' }"
        @click="switchTab('favorites')"
      >
        我的收藏
        <span v-if="favoritesTotal">{{ favoritesTotal }}</span>
      </button>
      <button
        type="button"
        class="sub-tab"
        :class="{ active: activeTab === 'notes' }"
        @click="switchTab('notes')"
      >
        课程笔记
        <span v-if="notesTotal">{{ notesTotal }}</span>
      </button>
      <button
        type="button"
        class="sub-tab"
        :class="{ active: activeTab === 'plan' }"
        @click="switchTab('plan')"
      >
        学习计划
      </button>
    </nav>

    <div v-if="activeTab !== 'plan'" class="learning-filters">
      <el-input
        v-model="keyword"
        class="filter-search"
        placeholder="搜索课程名称"
        clearable
        :prefix-icon="Search"
        @keyup.enter="applyFilters"
        @clear="applyFilters"
      />
      <el-select
        v-model="directionId"
        class="filter-select"
        clearable
        placeholder="全部方向"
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
        v-model="stageId"
        class="filter-select"
        clearable
        placeholder="全部阶段"
        :disabled="!directionId"
        @change="applyFilters"
      >
        <el-option v-for="stage in stages" :key="stage.id" :label="stage.name" :value="stage.id" />
      </el-select>
      <el-select
        v-if="activeTab === 'history'"
        v-model="status"
        class="filter-select"
        clearable
        placeholder="全部状态"
        @change="applyFilters"
      >
        <el-option value="learning" label="学习中" />
        <el-option value="completed" label="已学完" />
      </el-select>
      <el-button :icon="Search" @click="applyFilters">搜索</el-button>
      <el-button @click="resetFilters">重置筛选</el-button>
    </div>

    <section v-if="activeTab === 'history'" v-loading="historyLoading" class="learning-body">
      <div v-if="history.length" class="learning-grid">
        <article v-for="course in history" :key="course.id" class="learning-card surface-card">
          <div class="card-cover">
            <CourseCover
              :src="course.cover_url"
              :alt="course.name"
              :fallback-text="initials(course.name)"
            />
            <CourseFavoriteButton
              :model-value="course.is_favorited"
              :course-id="course.id"
              @update:model-value="course.is_favorited = $event"
            />
            <CourseNoteButton @open="openNoteDialog(course)" />
            <span class="course-state" :class="{ done: course.is_completed }">
              {{ course.is_completed ? '已学完' : '学习中' }}
            </span>
          </div>
          <div class="card-body">
            <h3>{{ course.name }}</h3>
            <p class="card-path">{{ course.direction_name }} · {{ course.stage_name }}</p>
            <p v-if="course.last_page" class="card-resume">
              {{ episodeLabel(course.last_page, course.video_count) }}
            </p>
            <p v-if="course.last_viewed_at" class="card-time">
              最近学习 {{ formatDateTime(course.last_viewed_at) }}
            </p>
            <el-button type="primary" :icon="VideoPlay" @click="openCourse(course)">
              继续学习
            </el-button>
          </div>
        </article>
      </div>
      <el-empty
        v-else-if="!historyLoading"
        :description="hasFilters ? '没有符合筛选条件的课程' : '还没有课程学习记录'"
      >
        <el-button type="primary" @click="router.push('/paths')">去学习路线</el-button>
      </el-empty>

      <div v-if="historyTotal > 12" class="learning-pager">
        <el-pagination
          v-model:current-page="historyPage"
          :page-size="12"
          :total="historyTotal"
          layout="prev, pager, next"
          @current-change="loadHistory"
        />
      </div>
    </section>

    <section v-else-if="activeTab === 'favorites'" v-loading="favoritesLoading" class="learning-body">
      <div v-if="favorites.length" class="learning-grid">
        <article v-for="course in favorites" :key="course.id" class="learning-card surface-card">
          <div class="card-cover">
            <CourseCover
              :src="course.cover_url"
              :alt="course.name"
              :fallback-text="initials(course.name)"
            />
            <CourseFavoriteButton
              :model-value="course.is_favorited"
              :course-id="course.id"
              @update:model-value="onFavoriteChange(course, $event)"
            />
            <CourseNoteButton @open="openNoteDialog(course)" />
          </div>
          <div class="card-body">
            <h3>{{ course.name }}</h3>
            <p class="card-path">{{ course.direction_name }} · {{ course.stage_name }}</p>
            <p v-if="course.last_page" class="card-resume">
              {{ episodeLabel(course.last_page, course.video_count) }}
            </p>
            <p v-if="course.favorited_at" class="card-time">
              收藏于 {{ formatDateTime(course.favorited_at) }}
            </p>
            <el-button type="primary" :icon="VideoPlay" @click="openCourse(course)">
              继续学习
            </el-button>
          </div>
        </article>
      </div>
      <el-empty
        v-else-if="!favoritesLoading"
        :description="hasFilters ? '没有符合筛选条件的收藏' : '还没有收藏课程'"
      >
        <el-button type="primary" @click="router.push('/paths')">去发现课程</el-button>
      </el-empty>

      <div v-if="favoritesTotal > 12" class="learning-pager">
        <el-pagination
          v-model:current-page="favoritesPage"
          :page-size="12"
          :total="favoritesTotal"
          layout="prev, pager, next"
          @current-change="loadFavorites"
        />
      </div>
    </section>

    <section v-else-if="activeTab === 'notes'" v-loading="notesLoading" class="learning-body">
      <div v-if="notes.length" class="note-grid">
        <article v-for="note in notes" :key="note.course.id" class="note-card surface-card">
          <div class="note-cover">
            <CourseCover
              :src="note.course.cover_url"
              :alt="note.course.name"
              :fallback-text="initials(note.course.name)"
            />
            <CourseNoteButton @open="openNoteDialog(note.course)" />
          </div>
          <div class="note-body">
            <h3>{{ note.course.name }}</h3>
            <p class="card-path">{{ note.course.direction_name }} · {{ note.course.stage_name }}</p>
            <p class="note-preview">{{ note.content }}</p>
            <p class="card-time">
              <template v-if="note.page">第 {{ note.page }} 集 · </template>
              <template v-if="note.updated_at">
                更新于 {{ formatDateTime(note.updated_at) }}
              </template>
            </p>
            <el-button plain type="primary" @click="openNoteDialog(note.course)">
              编辑笔记
            </el-button>
          </div>
        </article>
      </div>
      <el-empty
        v-else-if="!notesLoading"
        :description="hasFilters ? '没有符合筛选条件的笔记' : '还没有课程笔记'"
      >
        <el-button type="primary" @click="router.push('/paths')">去写第一篇笔记</el-button>
      </el-empty>

      <div v-if="notesTotal > 12" class="learning-pager">
        <el-pagination
          v-model:current-page="notesPage"
          :page-size="12"
          :total="notesTotal"
          layout="prev, pager, next"
          @current-change="loadNotes"
        />
      </div>
    </section>

    <section v-else v-loading="planLoading" class="plan-body">
      <template v-if="studyPlan">
        <div class="plan-summary surface-card">
          <div class="plan-summary-head">
            <div>
              <span class="eyebrow">本周学习计划</span>
              <h2>
                {{ monthDay(studyPlan.week.start_date) }} -
                {{ monthDay(studyPlan.week.end_date) }}
              </h2>
            </div>
            <span class="plan-streak">
              连续学习 <strong>{{ studyPlan.streak.current_days }}</strong> 天
            </span>
          </div>

          <div class="plan-metrics">
            <div class="plan-metric">
              <div class="plan-metric-label">
                <span>学习天数</span>
                <strong>{{ studyPlan.week.study_days }} / {{ studyPlan.weekly_days }} 天</strong>
              </div>
              <el-progress
                :percentage="studyPlan.week.days_percent"
                :show-text="false"
                :stroke-width="8"
                color="#2f7cf6"
              />
            </div>
            <div class="plan-metric">
              <div class="plan-metric-label">
                <span>完成课程</span>
                <strong>{{ studyPlan.week.completed_courses }} / {{ studyPlan.weekly_courses }} 门</strong>
              </div>
              <el-progress
                :percentage="studyPlan.week.courses_percent"
                :show-text="false"
                :stroke-width="8"
                color="#5eead4"
              />
            </div>
            <div class="plan-metric streak-card">
              <span>历史最长连续</span>
              <strong>{{ studyPlan.streak.longest_days }} 天</strong>
            </div>
          </div>
        </div>

        <div class="plan-editor surface-card">
          <h2>设置每周目标</h2>
          <p>学习天数按进入课程、标记学完、提交练习或面试计算；目标从本周开始生效。</p>
          <div class="plan-form">
            <label>
              <span>每周学习天数</span>
              <el-input-number v-model="weeklyDays" :min="1" :max="7" />
            </label>
            <label>
              <span>每周完成课程</span>
              <el-input-number v-model="weeklyCourses" :min="1" :max="20" />
            </label>
            <el-button type="primary" :loading="planSaving" @click="savePlan">
              保存目标
            </el-button>
          </div>
        </div>
      </template>
    </section>

    <CourseNoteDialog
      v-model="noteDialogVisible"
      :course="noteCourse"
      @saved="loadNotes"
      @deleted="loadNotes"
    />
  </div>
</template>

<style scoped>
.my-learning-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.sub-tabs {
  display: flex;
  gap: 28px;
  border-bottom: 1px solid var(--line);
}

.sub-tab {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 10px 2px 12px;
  border: 0;
  background: transparent;
  color: var(--ink-3);
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
}

.sub-tab span {
  padding: 1px 7px;
  border-radius: 999px;
  background: var(--surface-2);
  color: var(--muted);
  font-size: 11px;
  font-weight: 500;
}

.sub-tab:hover {
  color: var(--ink);
}

.sub-tab.active {
  color: var(--brand-700);
}

.sub-tab.active::after {
  content: '';
  position: absolute;
  right: 0;
  bottom: -1px;
  left: 0;
  height: 2px;
  border-radius: 2px;
  background: var(--brand);
}

.learning-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.filter-search {
  width: 240px;
}

.filter-select {
  width: 150px;
}

.learning-body {
  min-height: 260px;
}

.learning-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.learning-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border-radius: 14px;
}

.card-cover {
  position: relative;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  background: var(--surface-2);
}

.course-state {
  position: absolute;
  bottom: 9px;
  left: 9px;
  padding: 3px 8px;
  border-radius: 6px;
  background: rgb(15 43 70 / 65%);
  color: #fff;
  font-size: 11px;
}

.course-state.done {
  background: var(--aqua);
}

.card-body {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 7px;
  padding: 14px;
}

.card-body h3 {
  display: -webkit-box;
  overflow: hidden;
  font-size: 15px;
  font-weight: 700;
  line-height: 1.45;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.card-path {
  color: var(--ink-3);
  font-size: 12px;
}

.card-resume {
  color: var(--brand-700);
  font-size: 12px;
  font-weight: 600;
}

.card-time {
  color: var(--muted);
  font-size: 11px;
}

.card-body :deep(.el-button) {
  width: 100%;
  margin-top: auto;
}

.learning-pager {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

.note-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.note-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border-radius: 14px;
}

.note-cover {
  position: relative;
  aspect-ratio: 16 / 7;
  overflow: hidden;
  background: var(--surface-2);
}

.note-cover :deep(.course-note-btn) {
  right: 10px;
}

.note-body {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 7px;
  padding: 14px;
}

.note-body h3 {
  display: -webkit-box;
  overflow: hidden;
  font-size: 15px;
  font-weight: 700;
  line-height: 1.45;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.note-preview {
  display: -webkit-box;
  overflow: hidden;
  margin: 4px 0;
  color: var(--ink-2);
  font-size: 13px;
  line-height: 1.75;
  white-space: pre-wrap;
  word-break: break-word;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 4;
}

.note-body :deep(.el-button) {
  width: 100%;
  margin-top: auto;
}

.plan-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 260px;
}

.plan-summary,
.plan-editor {
  padding: 24px 28px;
}

.plan-summary-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
}

.eyebrow {
  color: var(--brand-700);
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.1em;
}

.plan-summary-head h2 {
  margin-top: 6px;
  font-size: 22px;
  font-weight: 750;
}

.plan-streak {
  padding: 7px 13px;
  border-radius: 999px;
  background: var(--brand-50);
  color: var(--ink-3);
  font-size: 12px;
}

.plan-streak strong {
  color: var(--brand-700);
  font-size: 16px;
}

.plan-metrics {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr)) minmax(160px, 0.6fr);
  gap: 24px;
  margin-top: 24px;
}

.plan-metric {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
}

.plan-metric-label {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  color: var(--ink-3);
  font-size: 12px;
}

.plan-metric-label strong {
  color: var(--ink);
  font-size: 14px;
}

.streak-card {
  justify-content: center;
  gap: 4px;
  padding-left: 24px;
  border-left: 1px solid var(--line-2);
  color: var(--ink-3);
  font-size: 12px;
}

.streak-card strong {
  color: var(--ink);
  font-size: 26px;
  font-weight: 750;
}

.plan-editor h2 {
  font-size: 17px;
  font-weight: 700;
}

.plan-editor p {
  margin-top: 7px;
  color: var(--ink-3);
  font-size: 13px;
  line-height: 1.7;
}

.plan-form {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 18px;
  margin-top: 20px;
}

.plan-form label {
  display: flex;
  flex-direction: column;
  gap: 7px;
  color: var(--ink-3);
  font-size: 12px;
}

.plan-form :deep(.el-input-number) {
  width: 140px;
}

@media (max-width: 900px) {
  .plan-metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .streak-card {
    grid-column: 1 / -1;
    padding: 14px 0 0;
    border-top: 1px solid var(--line-2);
    border-left: 0;
  }
}

@media (max-width: 600px) {
  .plan-metrics {
    grid-template-columns: 1fr;
  }

  .plan-summary-head {
    flex-direction: column;
  }
}

@media (max-width: 1200px) {
  .learning-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .learning-grid,
  .note-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 600px) {
  .learning-grid,
  .note-grid {
    grid-template-columns: 1fr;
  }
}
</style>