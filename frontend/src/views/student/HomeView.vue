<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  ArrowRight,
  ChatDotRound,
  Collection,
  EditPen,
  VideoPlay,
  Monitor,
  Cpu,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import {
  fetchStudentHome,
  fetchStudyPlan,
  markCourseCompleted,
  recordCourseView,
} from '@/api/studentHome'
import CourseCover from '@/components/common/CourseCover.vue'
import CourseEpisodeDialog from '@/components/student/CourseEpisodeDialog.vue'
import CourseFavoriteButton from '@/components/student/CourseFavoriteButton.vue'
import CourseNoteButton from '@/components/student/CourseNoteButton.vue'
import CourseNoteDialog from '@/components/student/CourseNoteDialog.vue'
import { useAuthStore } from '@/stores/auth'
import { describeApiError } from '@/types/api/common'
import { episodeLabel, withBilibiliPage } from '@/utils/course'
import type { StudentHome, StudentHomeCourse, StudyPlan } from '@/types/api/home'

const router = useRouter()
const auth = useAuthStore()

const home = ref<StudentHome | null>(null)
const studyPlan = ref<StudyPlan | null>(null)
const loading = ref(false)
const marking = ref(false)
const episodeDialogVisible = ref(false)
const episodeCourse = ref<StudentHomeCourse | null>(null)
const noteDialogVisible = ref(false)
const noteCourse = ref<StudentHomeCourse | null>(null)

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 12) return '早上好'
  if (hour < 18) return '下午好'
  return '晚上好'
})
const nickname = computed(() => auth.student?.nickname || '同学')
const continueLearning = computed(() => home.value?.continue_learning ?? null)
const directions = computed(() => home.value?.directions ?? [])
const recommended = computed(() => (home.value?.recommended_courses ?? []).slice(0, 6))
const summary = computed(() => home.value?.summary ?? {
  completed_courses: 0,
  practice_count: 0,
  wrong_count: 0,
  interview_count: 0,
})
const heroStats = computed(() => [
  {
    key: 'completed',
    value: summary.value.completed_courses,
    label: '已学完必修课',
    to: '/paths',
  },
  {
    key: 'practice',
    value: summary.value.practice_count,
    label: '刷题记录',
    to: '/practice/records',
  },
  {
    key: 'wrong',
    value: summary.value.wrong_count,
    label: '待复习错题',
    to: '/wrong-book',
  },
  {
    key: 'interview',
    value: summary.value.interview_count,
    label: 'AI 面试',
    to: '/interview',
  },
])
const stagePct = computed(() => continueLearning.value?.stage_progress_pct ?? 0)
const continueLabel = computed(() => {
  const page = continueLearning.value?.course.last_page
  return page ? `继续学习 · 第 ${page} 集` : '继续学习'
})
const ringStyle = computed(() => ({
  background: `conic-gradient(from 0deg, #38bdf8 0deg, #5eead4 ${(stagePct.value / 100) * 360}deg, #dbeaf7 ${(stagePct.value / 100) * 360}deg 360deg)`,
}))

async function loadHome(): Promise<void> {
  loading.value = true
  try {
    const [data, plan] = await Promise.all([
      fetchStudentHome(),
      fetchStudyPlan().catch(() => null),
    ])
    home.value = data
    studyPlan.value = plan
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    loading.value = false
  }
}

function openCourse(course: StudentHomeCourse): void {
  if (!course.last_page && course.video_count > 1) {
    openEpisodeDialog(course)
    return
  }
  launchCourse(course, course.last_page ?? undefined)
}

function openEpisodeDialog(course: StudentHomeCourse): void {
  episodeCourse.value = course
  episodeDialogVisible.value = true
}

function openNoteDialog(course: StudentHomeCourse): void {
  noteCourse.value = course
  noteDialogVisible.value = true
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
      return loadHome()
    })
    .catch((error) => ElMessage.error(describeApiError(error)))
}

function confirmEpisode(page: number): void {
  const course = episodeCourse.value
  episodeDialogVisible.value = false
  if (!course) return
  launchCourse(course, page)
}

async function markComplete(): Promise<void> {
  const course = continueLearning.value?.course
  if (!course) return
  marking.value = true
  try {
    await markCourseCompleted(course.id, true)
    ElMessage.success('已标记学完')
    await loadHome()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    marking.value = false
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

onMounted(loadHome)
</script>

<template>
  <div class="page home-page" v-loading="loading">
    <main class="home-main-column">
    <section class="home-hero surface-card">
      <div class="hero-copy">
        <div class="eyebrow">{{ continueLearning ? '继续学习' : '开始学习' }}</div>
        <h1>{{ greeting }}，{{ nickname }}</h1>

        <template v-if="continueLearning">
          <div class="hero-course">
            <div class="hero-course-cover"><CourseCover :src="continueLearning.course.cover_url" :alt="continueLearning.course.name" /></div>
            <div class="hero-course-info">
              <h2>{{ continueLearning.course.name }}</h2>
              <p class="hero-sub">
            {{ continueLearning.stage.name }} ·
            已学完 {{ continueLearning.stage_completed }} / {{ continueLearning.stage_total }} 门必修课
            <template v-if="continueLearning.course.last_page">
              · {{ episodeLabel(continueLearning.course.last_page, continueLearning.course.video_count) }}
            </template>
              </p>
            </div>
          </div>
          <div class="hero-actions">
            <el-button type="primary" size="large" :icon="VideoPlay" @click="openCourse(continueLearning.course)">
              {{ continueLabel }}
            </el-button>
            <el-button
              v-if="!continueLearning.course.is_completed"
              size="large"
              :loading="marking"
              @click="markComplete"
            >
              标记学完
            </el-button>
            <el-tag v-else type="success" effect="light">已学完</el-tag>
            <el-button
              v-if="continueLearning.course.video_count > 1"
              link
              @click="openEpisodeDialog(continueLearning.course)"
            >
              {{ continueLearning.course.last_page ? '改集数' : '选择集数' }}
            </el-button>
            <el-button link @click="router.push(`/paths/${continueLearning.direction.id}`)">
              查看方向
              <el-icon class="el-icon--right"><ArrowRight /></el-icon>
            </el-button>
          </div>

        </template>

        <template v-else>
          <p class="hero-sub">
            还没有学习记录。先选择一个方向，从第一门课开始；进入课程或标记学完后，首页会记住你的进度。
          </p>
          <div class="hero-actions">
            <el-button type="primary" size="large" @click="router.push('/paths')">
              去学习路线
              <el-icon class="el-icon--right"><ArrowRight /></el-icon>
            </el-button>
            <el-button size="large" @click="router.push('/practice')">去刷题</el-button>
          </div>

        </template>
      </div>

      <div v-if="continueLearning" class="hero-ring-wrap">
        <div
          class="hero-ring"
          :style="ringStyle"
          role="progressbar"
          :aria-valuenow="stagePct"
          aria-valuemin="0"
          aria-valuemax="100"
          aria-label="阶段学习进度"
        >
          <div class="hero-ring-inner">
            <strong>{{ stagePct }}%</strong>
            <span>阶段进度</span>
          </div>
        </div>
        <p class="hero-ring-caption">
          {{ continueLearning.stage.name }} · {{ continueLearning.stage_completed }} / {{ continueLearning.stage_total }} 门必修
        </p>
        <p class="hero-ring-reason">{{ continueLearning.reason }}</p>
      </div>

      <div v-else class="hero-guide">
        <span class="hero-guide-mark">YS</span>
        <h3>从第一门课开始</h3>
        <p>三条学习方向，按阶段推进；进度由你自己标记。</p>
      </div>

      <div class="hero-meta">
        <button
          v-for="stat in heroStats"
          :key="stat.key"
          type="button"
          class="hero-stat"
          :aria-label="`${stat.label}：${stat.value}`"
          @click="router.push(stat.to)"
        >
          <strong>{{ stat.value }}</strong>
          <span>{{ stat.label }}</span>
        </button>
      </div>
    </section>

    <section class="home-section">
      <div class="section-head">
        <div>
          <h2>推荐课程</h2>
        </div>
      </div>

      <div v-if="recommended.length" class="course-grid">
        <article
          v-for="course in recommended"
          :key="course.id"
          class="course-card surface-card"
          role="button"
          tabindex="0"
          @click="openCourse(course)"
          @keydown.enter="openCourse(course)"
        >
          <div class="course-cover">
            <CourseCover
              :src="course.cover_url"
              :alt="course.name"
              :fallback-text="initials(course.name)"
            />
            <span class="course-play" aria-hidden="true"><el-icon :size="28"><VideoPlay /></el-icon></span>
            <span class="course-difficulty">{{ difficultyLabel(course.difficulty) }}</span>
            <span v-if="course.is_completed" class="course-done">已学完</span>
            <CourseFavoriteButton v-model="course.is_favorited" :course-id="course.id" />
            <CourseNoteButton @open="openNoteDialog(course)" />
          </div>
          <div class="course-body">
            <h3>{{ course.name }}</h3>
            <p class="course-path">{{ course.direction_name }} · {{ course.stage_name }}</p>
            <p v-if="course.last_page" class="course-resume">
              {{ episodeLabel(course.last_page, course.video_count) }}
            </p>
            <div class="course-meta">
              <span>{{ formatDuration(course.duration_seconds) }}</span>
              <span>{{ course.video_count }} P</span>
              <span>{{ course.up_name || '—' }}</span>
            </div>
            <div v-if="course.tags?.length" class="course-tags">
              <el-tag v-for="tag in course.tags.slice(0, 3)" :key="tag" size="small" effect="plain">
                {{ tag }}
              </el-tag>
            </div>
          </div>
        </article>
      </div>
      <el-empty v-else-if="!loading" description="暂无推荐课程" :image-size="60" />
    </section>
    </main>

    <aside class="home-side-column" aria-label="学习计划与快捷入口">
    <section v-if="studyPlan" class="study-plan-card surface-card">
      <div class="study-plan-head">
        <div>
          <span class="eyebrow">本周学习计划</span>
          <h2>
            已学习 {{ studyPlan.week.study_days }} 天
            <span>·</span>
            连续 {{ studyPlan.streak.current_days }} 天
          </h2>
        </div>
        <el-button link @click="router.push('/my-learning?tab=plan')">
          调整目标
          <el-icon class="el-icon--right"><ArrowRight /></el-icon>
        </el-button>
      </div>

      <div class="study-plan-grid">
        <div class="study-plan-item">
          <div class="study-plan-label">
            <span>学习天数</span>
            <strong>{{ studyPlan.week.study_days }} / {{ studyPlan.weekly_days }} 天</strong>
          </div>
          <el-progress :percentage="studyPlan.week.days_percent" :show-text="false" :stroke-width="7" color="#2f7cf6" />
        </div>
        <div class="study-plan-item">
          <div class="study-plan-label">
            <span>完成课程</span>
            <strong>{{ studyPlan.week.completed_courses }} / {{ studyPlan.weekly_courses }} 门</strong>
          </div>
          <el-progress :percentage="studyPlan.week.courses_percent" :show-text="false" :stroke-width="7" color="#5eead4" />
        </div>
        <div class="study-plan-item">
          <div class="study-plan-label">
            <span>历史最长连续</span>
            <strong>{{ studyPlan.streak.longest_days }} 天</strong>
          </div>
          <div class="study-plan-note">每周目标 {{ studyPlan.weekly_days }} 天 · {{ studyPlan.weekly_courses }} 门课</div>
        </div>
      </div>
    </section>

    <section class="home-section home-directions-section">
      <div class="section-head">
        <div>
          <h2>学习方向</h2>
          <p>按阶段推进，自主选择路线</p>
        </div>
        <el-button link @click="router.push('/paths')" aria-label="查看全部学习方向">
          全部
          <el-icon class="el-icon--right"><ArrowRight /></el-icon>
        </el-button>
      </div>

      <div v-if="directions.length" class="direction-grid">
        <button
          v-for="(direction, index) in directions"
          :key="direction.id"
          type="button"
          class="direction-card surface-card"
          @click="router.push(`/paths/${direction.id}`)"
        >
          <div class="direction-head">
            <span class="direction-icon" :class="`tone-${index % 3}`" aria-hidden="true"><el-icon :size="26"><component :is="[Collection, Monitor, Cpu][index % 3]" /></el-icon></span>
            <div class="direction-copy">
              <h3>{{ direction.name }}</h3>
              <p>{{ direction.description || '按阶段系统学习该方向的核心内容。' }}</p>
            </div>
          </div>
          <div class="direction-meta">
            <span><strong>{{ direction.stage_count }}</strong> 阶段</span>
            <span><strong>{{ direction.course_count }}</strong> 门必修</span>
            <span><strong>{{ direction.completed_courses }}</strong> 已学完</span>
          </div>
          <div class="progress-row">
            <div
              class="progress-track"
              role="progressbar"
              :aria-valuenow="direction.progress_pct"
              aria-valuemin="0"
              aria-valuemax="100"
              :aria-label="`${direction.name}学习进度`"
            >
              <span :style="{ width: `${direction.progress_pct}%` }" />
            </div>
            <span class="progress-value">{{ direction.progress_pct }}%</span>
          </div>
        </button>
      </div>
      <el-empty v-else-if="!loading" description="暂无已上架的学习方向" :image-size="60" />
    </section>

    <section class="quick-grid">
      <button type="button" class="quick-card surface-card" @click="router.push('/practice')">
        <span class="quick-icon brand"><el-icon :size="22"><EditPen /></el-icon></span>
        <div>
          <h3>刷题与模考</h3>
          <p>阶段练习、课程专项、错题重练与模拟考试。</p>
        </div>
        <el-icon class="quick-arrow"><ArrowRight /></el-icon>
      </button>
      <button type="button" class="quick-card surface-card" @click="router.push('/wrong-book')">
        <span class="quick-icon violet"><el-icon :size="22"><Collection /></el-icon></span>
        <div>
          <h3>错题本</h3>
          <p>答错自动收录，按课程聚合，支持重练。</p>
        </div>
        <el-icon class="quick-arrow"><ArrowRight /></el-icon>
      </button>
      <button type="button" class="quick-card surface-card" @click="router.push('/interview')">
        <span class="quick-icon aqua"><el-icon :size="22"><ChatDotRound /></el-icon></span>
        <div>
          <h3>AI 面试</h3>
          <p>5 题 + 追问，结束后生成能力报告。</p>
        </div>
        <el-icon class="quick-arrow"><ArrowRight /></el-icon>
      </button>
    </section>
    </aside>

    <CourseEpisodeDialog
      v-model="episodeDialogVisible"
      :course="episodeCourse"
      @confirm="confirmEpisode"
    />
    <CourseNoteDialog v-model="noteDialogVisible" :course="noteCourse" />
  </div>
</template>

<style scoped src="@/styles/student-home.css"></style>
