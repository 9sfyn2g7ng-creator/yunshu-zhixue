<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, VideoPlay } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import CourseCover from '@/components/common/CourseCover.vue'
import CourseEpisodeDialog from '@/components/student/CourseEpisodeDialog.vue'
import CourseFavoriteButton from '@/components/student/CourseFavoriteButton.vue'
import CourseNoteButton from '@/components/student/CourseNoteButton.vue'
import CourseNoteDialog from '@/components/student/CourseNoteDialog.vue'
import { fetchStudentDirectionDetail } from '@/api/studentCatalog'
import { markCourseCompleted, recordCourseView } from '@/api/studentHome'
import { describeApiError } from '@/types/api/common'
import { withBilibiliPage } from '@/utils/course'
import type { StudentDirectionDetail } from '@/types/api/catalog'
import type { StudentHomeCourse } from '@/types/api/home'

const route = useRoute()
const router = useRouter()
const detail = ref<StudentDirectionDetail | null>(null)
const loading = ref(false)
const markingId = ref<string | null>(null)
const recordingId = ref<string | null>(null)
const episodeDialogVisible = ref(false)
const episodeCourse = ref<StudentHomeCourse | null>(null)
const noteDialogVisible = ref(false)
const noteCourse = ref<StudentHomeCourse | null>(null)
const openStages = ref<string[]>([])

const directionId = computed(() => String(route.params.direction || ''))
const direction = computed(() => detail.value?.direction ?? null)

async function load(preserveOpen = false): Promise<void> {
  if (!directionId.value) return
  loading.value = true
  try {
    const data = await fetchStudentDirectionDetail(directionId.value)
    detail.value = data
    if (!preserveOpen) {
      const firstIncomplete = data.stages.find((stage) => stage.progress_pct < 100)
      openStages.value = firstIncomplete
        ? [firstIncomplete.id]
        : data.stages.slice(0, 1).map((stage) => stage.id)
    }
  } catch (error) {
    detail.value = null
    ElMessage.error(describeApiError(error))
  } finally {
    loading.value = false
  }
}

function openCourse(course: StudentHomeCourse): void {
  if (!course.last_page && course.video_count > 1) {
    episodeCourse.value = course
    episodeDialogVisible.value = true
    return
  }
  launchCourse(course, course.last_page ?? undefined)
}

function launchCourse(course: StudentHomeCourse, page?: number): void {
  const target = withBilibiliPage(course.bilibili_url, page)
  if (target) {
    window.open(target, '_blank', 'noopener,noreferrer')
  }
  // 不带 page 时后端保留上一次记录的集数
  void recordCourseView(course.id, page)
    .then(() => {
      if (page) course.last_page = page
    })
    .catch((error) => ElMessage.error(describeApiError(error)))
}

function confirmEpisode(page: number): void {
  const course = episodeCourse.value
  episodeDialogVisible.value = false
  if (!course) return
  launchCourse(course, page)
}

function openNoteDialog(course: StudentHomeCourse): void {
  noteCourse.value = course
  noteDialogVisible.value = true
}

function onEpisodeChange(course: StudentHomeCourse, value: unknown): void {
  const page = Number(value)
  if (Number.isFinite(page)) {
    void changeEpisode(course, page)
  }
}

async function changeEpisode(course: StudentHomeCourse, page: number): Promise<void> {
  if (!page || page === course.last_page) return
  recordingId.value = course.id
  try {
    await recordCourseView(course.id, page)
    course.last_page = page
    ElMessage.success(`已记录看到第 ${page} 集`)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    recordingId.value = null
  }
}

async function toggleComplete(course: StudentHomeCourse): Promise<void> {
  markingId.value = course.id
  try {
    await markCourseCompleted(course.id, !course.is_completed)
    ElMessage.success(course.is_completed ? '已撤销学完' : '已标记学完')
    await load(true)
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    markingId.value = null
  }
}

function difficultyLabel(difficulty: string): string {
  if (difficulty === 'basic') return '基础'
  if (difficulty === 'advanced') return '进阶'
  return difficulty || '—'
}

function formatDuration(seconds: number | null): string {
  if (seconds === null || seconds <= 0) return '—'
  if (seconds >= 3600) {
    return `${(seconds / 3600).toFixed(1).replace(/\.0$/, '')} 小时`
  }
  return `${Math.max(1, Math.round(seconds / 60))} 分钟`
}

function initials(name: string): string {
  return (name || '课').trim().slice(0, 1)
}

watch(directionId, () => load())

onMounted(() => load())
</script>

<template>
  <div class="page direction-page" v-loading="loading">
    <PageHeader
      :title="direction?.name ? `方向详情 · ${direction.name}` : '方向详情'"
    >
      <template #actions>
        <el-button :icon="ArrowLeft" @click="router.push('/paths')">返回学习路线</el-button>
      </template>
    </PageHeader>

    <section v-if="direction" class="direction-hero surface-card">
      <div class="hero-copy">
        <span class="hero-eyebrow">{{ direction.stage_count }} 个阶段 · {{ direction.course_count }} 门必修</span>
        <h1>{{ direction.name }}</h1>
        <p>{{ direction.description || '按阶段系统学习该方向的核心内容。' }}</p>
        <div class="hero-stats">
          <div><strong>{{ direction.completed_courses }}</strong><span>已学完必修</span></div>
          <div><strong>{{ direction.course_count }}</strong><span>必修课程</span></div>
          <div><strong>{{ direction.progress_pct }}%</strong><span>方向进度</span></div>
        </div>
      </div>
      <div class="hero-progress">
        <div class="hero-progress-label">
          <span>学习进度</span>
          <strong>{{ direction.progress_pct }}%</strong>
        </div>
        <div
          class="hero-progress-track"
          role="progressbar"
          :aria-valuenow="direction.progress_pct"
          aria-valuemin="0"
          aria-valuemax="100"
          :aria-label="`${direction.name}学习进度`"
        >
          <span :style="{ width: `${direction.progress_pct}%` }" />
        </div>
        <p>进度由学员自行标记完成</p>
      </div>
    </section>

    <section v-if="detail?.stages?.length" class="stage-list">
      <el-collapse v-model="openStages" class="stage-collapse">
        <el-collapse-item
          v-for="(stage, stageIndex) in detail.stages"
          :key="stage.id"
          :name="stage.id"
        >
          <template #title>
            <div class="stage-title">
              <div class="stage-title-main">
                <span class="stage-index">{{ String(stageIndex + 1).padStart(2, '0') }}</span>
                <div>
                  <strong>{{ stage.name }}</strong>
                  <p>{{ stage.description || `${stage.course_count} 门课程` }}</p>
                </div>
              </div>
              <div class="stage-progress">
                <div
                  class="stage-progress-track"
                  role="progressbar"
                  :aria-valuenow="stage.progress_pct"
                  aria-valuemin="0"
                  aria-valuemax="100"
                  :aria-label="`${stage.name}学习进度`"
                >
                  <span :style="{ width: `${stage.progress_pct}%` }" />
                </div>
                <span>{{ stage.completed_required }} / {{ stage.required_course_count }} · {{ stage.progress_pct }}%</span>
              </div>
            </div>
          </template>

          <div v-if="stage.courses.length" class="course-grid">
            <article
              v-for="course in stage.courses"
              :key="course.id"
              class="course-card surface-card"
            >
              <div class="course-cover">
                <CourseCover
                  :src="course.cover_url"
                  :alt="course.name"
                  :fallback-text="initials(course.name)"
                />
                <span class="course-difficulty">{{ difficultyLabel(course.difficulty) }}</span>
                <span v-if="course.is_completed" class="course-done">已学完</span>
                <CourseFavoriteButton v-model="course.is_favorited" :course-id="course.id" />
                <CourseNoteButton @open="openNoteDialog(course)" />
              </div>
              <div class="course-body">
                <div class="course-heading">
                  <h3>{{ course.name }}</h3>
                  <el-tag size="small" effect="plain">
                    {{ course.is_required ? '必修' : '选修' }}
                  </el-tag>
                </div>
                <p class="course-desc">{{ course.description || '暂无课程简介' }}</p>
                <div class="course-meta">
                  <span>{{ formatDuration(course.duration_seconds) }}</span>
                  <span>{{ course.video_count }} P</span>
                  <span>{{ course.up_name || '—' }}</span>
                </div>
                <div v-if="course.tags?.length" class="course-tags">
                  <el-tag v-for="tag in course.tags.slice(0, 4)" :key="tag" size="small" effect="plain">
                    {{ tag }}
                  </el-tag>
                </div>
                <div v-if="course.video_count > 0" class="episode-row">
                  <span class="episode-label">看到</span>
                  <el-select
                    :model-value="course.last_page || 1"
                    size="small"
                    class="episode-select"
                    :loading="recordingId === course.id"
                    @change="onEpisodeChange(course, $event)"
                  >
                    <el-option
                      v-for="n in course.video_count"
                      :key="n"
                      :label="`第 ${n} 集`"
                      :value="n"
                    />
                  </el-select>
                  <span class="episode-total">共 {{ course.video_count }} P</span>
                  <el-tag v-if="course.last_page" size="small" type="success" effect="light">
                    已记录
                  </el-tag>
                </div>
                <div class="course-actions">
                  <el-button
                    type="primary"
                    plain
                    :icon="VideoPlay"
                    @click="openCourse(course)"
                  >
                    {{ course.last_page ? `继续第 ${course.last_page} 集` : '去 B 站' }}
                  </el-button>
                  <el-button
                    :type="course.is_completed ? 'success' : 'default'"
                    :loading="markingId === course.id"
                    @click="toggleComplete(course)"
                  >
                    {{ course.is_completed ? '撤销学完' : '标记学完' }}
                  </el-button>
                </div>
              </div>
            </article>
          </div>
          <el-empty v-else description="该阶段暂无已上架课程" :image-size="56" />
        </el-collapse-item>
      </el-collapse>
    </section>

    <el-empty
      v-else-if="!loading"
      description="方向不存在或已下架"
      :image-size="64"
    >
      <el-button type="primary" @click="router.push('/paths')">返回学习路线</el-button>
    </el-empty>

    <CourseEpisodeDialog
      v-model="episodeDialogVisible"
      :course="episodeCourse"
      @confirm="confirmEpisode"
    />
    <CourseNoteDialog v-model="noteDialogVisible" :course="noteCourse" />
  </div>
</template>

<style scoped>
:global(html.student-aurora) .direction-hero {
  border-color: #cfe7f7;
  background:
    radial-gradient(120% 140% at 10% 0%, rgb(125 211 252 / 30%), transparent 55%),
    radial-gradient(90% 120% at 88% 14%, rgb(94 234 212 / 18%), transparent 60%),
    var(--aurora-panel);
  box-shadow: var(--shadow-sm);
}

.direction-page {
  display: flex;
  flex-direction: column;
  gap: 26px;
}

.direction-hero {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 36px;
  padding: clamp(26px, 3.5vw, 40px);
  border: 1px solid #bfe0f7;
  border-radius: 22px;
  box-shadow: 0 10px 34px rgb(24 64 120 / 8%);
  background:
    radial-gradient(ellipse at 88% 12%, rgb(56 189 248 / 20%), transparent 40%),
    radial-gradient(ellipse at 10% 90%, rgb(94 234 212 / 16%), transparent 40%),
    linear-gradient(125deg, #f0faff, #e2f3ff 65%, #eefdf9);
  color: var(--ink);
}

.hero-eyebrow {
  color: var(--brand-700);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.1em;
}

.hero-copy h1 {
  margin-top: 8px;
  font-size: clamp(26px, 3vw, 34px);
  font-weight: 750;
}

.hero-copy p {
  max-width: 720px;
  margin-top: 8px;
  color: var(--ink-3);
  font-size: 13px;
  line-height: 1.8;
}

.hero-stats {
  display: flex;
  gap: 30px;
  margin-top: 24px;
}

.hero-stats div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.hero-stats strong {
  font-size: 22px;
  font-weight: 750;
}

.hero-stats span {
  color: var(--ink-3);
  font-size: 12px;
}

.hero-progress {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 10px;
  padding: 22px;
  border: 1px solid #cfe6ff;
  border-radius: 16px;
  background: rgb(255 255 255 / 65%);
}

.hero-progress-label {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  color: var(--ink-3);
  font-size: 12px;
}

.hero-progress-label strong {
  color: var(--ink);
  font-size: 26px;
}

.hero-progress-track {
  height: 8px;
  overflow: hidden;
  border-radius: 999px;
  background: var(--line-2);
}

.hero-progress-track span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #6aa9ff, #43d5a5);
}

.hero-progress p {
  color: var(--muted);
  font-size: 12px;
}

.stage-collapse {
  border: none;
  background: transparent;
}

.stage-collapse :deep(.el-collapse-item) {
  margin-bottom: 16px;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  background: var(--aurora-card);
  box-shadow: var(--shadow-sm);
  transition: border-color var(--motion-base) var(--ease-out), box-shadow var(--motion-base) var(--ease-out);
}

.stage-collapse :deep(.el-collapse-item:hover) {
  border-color: var(--brand-100);
  box-shadow: var(--shadow-sm);
}

.stage-collapse :deep(.el-collapse-item__header) {
  height: auto;
  min-height: 78px;
  padding: 18px 24px;
  border-bottom: none;
  background: transparent;
}

.stage-collapse :deep(.el-collapse-item__wrap) {
  border-bottom: none;
  background: transparent;
}

.stage-collapse :deep(.el-collapse-item__content) {
  padding: 0 22px 22px;
}

.stage-title {
  display: flex;
  width: 100%;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding-right: 12px;
}

.stage-title-main {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.stage-index {
  display: grid;
  width: 34px;
  height: 34px;
  flex: none;
  place-items: center;
  border-radius: 10px;
  background: var(--brand-50);
  color: var(--brand);
  font-size: 12px;
  font-weight: 750;
}

.stage-title-main strong {
  color: var(--ink);
  font-size: 14px;
  font-weight: 700;
}

.stage-title-main p {
  margin-top: 3px;
  color: var(--muted);
  font-size: 12px;
}

.stage-progress {
  display: flex;
  width: 240px;
  flex: none;
  align-items: center;
  gap: 10px;
  color: var(--muted);
  font-size: 12px;
}

.stage-progress-track {
  height: 6px;
  flex: 1;
  overflow: hidden;
  border-radius: 999px;
  background: var(--line-2);
}

.stage-progress-track span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--brand), var(--aqua));
}

.course-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.course-card {
  display: flex;
  gap: 0;
  overflow: hidden;
  border-radius: 14px;
  transition: transform var(--motion-base) var(--ease-out),
    border-color var(--motion-base) var(--ease-out), box-shadow var(--motion-base) var(--ease-out);
}

.course-card:hover {
  transform: translateY(-2px);
  border-color: var(--brand-100);
  box-shadow: var(--shadow-sm);
}

.course-cover {
  position: relative;
  width: 170px;
  height: 170px;
  flex: none;
  overflow: hidden;
  background: var(--surface-2);
}

.course-cover-fallback {
  display: grid;
  width: 100%;
  height: 100%;
  min-height: 150px;
  place-items: center;
  background: linear-gradient(135deg, var(--brand-50), var(--aqua-50));
  color: var(--brand);
  font-size: 30px;
  font-weight: 750;
}

.course-difficulty,
.course-done {
  position: absolute;
  top: 8px;
  padding: 2px 7px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
}

.course-difficulty {
  left: 8px;
  background: rgba(12, 26, 51, 0.72);
  color: #fff;
}

.course-done {
  top: auto;
  bottom: 8px;
  right: 8px;
  background: var(--aqua);
  color: #fff;
}

.course-body {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 6px;
  padding: 14px 16px;
}

.course-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.course-heading h3 {
  font-size: 14px;
  font-weight: 700;
  line-height: 1.45;
}

.course-desc {
  display: -webkit-box;
  overflow: hidden;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.6;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.course-meta {
  display: flex;
  gap: 10px;
  color: var(--ink-3);
  font-size: 12px;
}

.course-tags {
  display: flex;
  gap: 5px;
  flex-wrap: wrap;
}

.episode-row {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: auto;
  padding-top: 8px;
  color: var(--muted);
  font-size: 12px;
}

.episode-select {
  width: 96px;
}

.episode-total {
  white-space: nowrap;
}

.course-actions {
  display: flex;
  gap: 8px;
  padding-top: 4px;
}


@media (max-width: 1100px) {
  .direction-hero {
    grid-template-columns: 1fr;
  }

  .course-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .direction-hero {
    padding: 26px 22px;
  }

  .hero-stats {
    flex-wrap: wrap;
    gap: 18px 24px;
  }

  .stage-title {
    align-items: flex-start;
    flex-direction: column;
    gap: 10px;
  }

  .stage-progress {
    width: 100%;
  }

  .course-card {
    flex-direction: column;
  }

  .course-cover {
    width: 100%;
    height: 150px;
  }
}
</style>
