import type { StudentProfile } from '@/types/api/auth'
import type {
  CourseNote,
  StudentHome,
  StudentHomeCourse,
  StudentHomeDirection,
  StudyPlan,
} from '@/types/api/home'
import type {
  StudentDirectionDetail,
  StudentDirectionSummary,
  StudentStageDetail,
} from '@/types/api/catalog'
import type {
  PracticeComposition,
  PracticeQuestion,
  PracticeResult,
  PracticeReviewItem,
  PracticeSession,
  WrongQuestionDetail,
  WrongQuestionGroup,
} from '@/types/api/practice'
import type {
  InterviewAnswerDraft,
  InterviewQuestion,
  InterviewReport,
  InterviewSession,
} from '@/types/api/interview'

export const demoProfile: StudentProfile = {
  id: 'stu-demo-1',
  nickname: '演示学员',
  avatar_file_id: null,
  avatar_url: null,
  account_type: 'phone',
  account_masked: '138****0000',
  status: 'active',
  created_at: '2026-09-01T08:00:00+08:00',
  last_login_at: new Date().toISOString(),
}

interface StageSeed {
  id: string
  name: string
  description: string
  directionId: string
  directionName: string
}

export const demoStages: StageSeed[] = [
  { id: 'stage-java-1', name: 'Java 基础', description: '语法、集合、并发与 JVM 入门。', directionId: 'dir-java', directionName: 'Java 后端开发' },
  { id: 'stage-java-2', name: 'Spring Boot 实战', description: '从零搭建可上线的 REST 服务。', directionId: 'dir-java', directionName: 'Java 后端开发' },
  { id: 'stage-java-3', name: '微服务与中间件', description: '缓存、消息队列与服务治理。', directionId: 'dir-java', directionName: 'Java 后端开发' },
  { id: 'stage-fe-1', name: 'Vue 3 基础', description: '组合式 API、路由与状态管理。', directionId: 'dir-frontend', directionName: '前端开发' },
  { id: 'stage-fe-2', name: '工程化实战', description: '构建、性能与团队协作规范。', directionId: 'dir-frontend', directionName: '前端开发' },
  { id: 'stage-ai-1', name: '大模型基础', description: 'Prompt 设计与模型能力边界。', directionId: 'dir-ai', directionName: 'AI 应用开发' },
  { id: 'stage-ai-2', name: 'RAG 应用', description: '检索增强生成与知识库落地。', directionId: 'dir-ai', directionName: 'AI 应用开发' },
]

type CourseSeed = Pick<
  StudentHomeCourse,
  'id' | 'name' | 'stage_id' | 'stage_name' | 'direction_id' | 'direction_name'
> & Partial<StudentHomeCourse>

function makeCourse(seed: CourseSeed): StudentHomeCourse {
  return {
    description: '配套演示课程，包含视频、笔记与练习题。',
    cover_url: null,
    bilibili_url: 'https://www.bilibili.com/video/BV1GJ411x7h7',
    bvid: 'BV1GJ411x7h7',
    duration_seconds: 1800,
    video_count: 6,
    last_page: null,
    up_name: '云枢课堂',
    difficulty: 'basic',
    tags: ['演示课程'],
    is_required: true,
    is_completed: false,
    is_favorited: false,
    favorited_at: null,
    last_viewed_at: null,
    completed_at: null,
    ...seed,
  }
}

export const demoCourses: StudentHomeCourse[] = [
  makeCourse({
    id: 'c-java-1', name: 'Java 语法与面向对象', stage_id: 'stage-java-1', stage_name: 'Java 基础',
    direction_id: 'dir-java', direction_name: 'Java 后端开发', video_count: 10, last_page: 10,
    is_completed: true, completed_at: '2026-10-12T20:30:00+08:00', last_viewed_at: '2026-10-12T20:30:00+08:00',
    tags: ['Java', '基础'],
  }),
  makeCourse({
    id: 'c-java-2', name: '集合与并发编程', stage_id: 'stage-java-1', stage_name: 'Java 基础',
    direction_id: 'dir-java', direction_name: 'Java 后端开发', video_count: 8, last_page: 8,
    is_completed: true, completed_at: '2026-10-25T21:10:00+08:00', last_viewed_at: '2026-10-25T21:10:00+08:00',
    difficulty: 'advanced', tags: ['并发', '集合'],
  }),
  makeCourse({
    id: 'c-java-3', name: 'Spring Boot 快速上手', stage_id: 'stage-java-2', stage_name: 'Spring Boot 实战',
    direction_id: 'dir-java', direction_name: 'Java 后端开发', video_count: 8, last_page: 3,
    last_viewed_at: new Date(Date.now() - 2 * 3600_000).toISOString(), tags: ['Spring Boot'],
  }),
  makeCourse({
    id: 'c-java-4', name: 'REST API 与数据访问', stage_id: 'stage-java-2', stage_name: 'Spring Boot 实战',
    direction_id: 'dir-java', direction_name: 'Java 后端开发', video_count: 7, last_page: 7,
    is_completed: true, completed_at: '2026-11-18T19:40:00+08:00', last_viewed_at: '2026-11-18T19:40:00+08:00',
    tags: ['REST', 'MyBatis-Plus'],
  }),
  makeCourse({
    id: 'c-java-5', name: 'Spring Security 认证授权', stage_id: 'stage-java-2', stage_name: 'Spring Boot 实战',
    direction_id: 'dir-java', direction_name: 'Java 后端开发', video_count: 6, tags: ['Security', 'JWT'],
  }),
  makeCourse({
    id: 'c-java-6', name: 'Redis 缓存实战', stage_id: 'stage-java-3', stage_name: '微服务与中间件',
    direction_id: 'dir-java', direction_name: 'Java 后端开发', video_count: 6, tags: ['Redis'],
  }),
  makeCourse({
    id: 'c-java-7', name: '消息队列与异步任务', stage_id: 'stage-java-3', stage_name: '微服务与中间件',
    direction_id: 'dir-java', direction_name: 'Java 后端开发', video_count: 5, difficulty: 'advanced', tags: ['MQ'],
  }),
  makeCourse({
    id: 'c-fe-1', name: 'Vue 3 组合式 API', stage_id: 'stage-fe-1', stage_name: 'Vue 3 基础',
    direction_id: 'dir-frontend', direction_name: '前端开发', video_count: 9, last_page: 2,
    last_viewed_at: new Date(Date.now() - 26 * 3600_000).toISOString(), tags: ['Vue 3'],
  }),
  makeCourse({
    id: 'c-fe-2', name: 'Vue Router 与状态管理', stage_id: 'stage-fe-1', stage_name: 'Vue 3 基础',
    direction_id: 'dir-frontend', direction_name: '前端开发', video_count: 6, tags: ['Router', 'Pinia'],
  }),
  makeCourse({
    id: 'c-fe-3', name: 'Vite 工程化与性能优化', stage_id: 'stage-fe-2', stage_name: '工程化实战',
    direction_id: 'dir-frontend', direction_name: '前端开发', video_count: 5, difficulty: 'advanced', tags: ['Vite'],
  }),
  makeCourse({
    id: 'c-ai-1', name: 'Prompt 工程入门', stage_id: 'stage-ai-1', stage_name: '大模型基础',
    direction_id: 'dir-ai', direction_name: 'AI 应用开发', video_count: 4, tags: ['LLM', 'Prompt'],
  }),
  makeCourse({
    id: 'c-ai-2', name: 'RAG 检索增强实战', stage_id: 'stage-ai-2', stage_name: 'RAG 应用',
    direction_id: 'dir-ai', direction_name: 'AI 应用开发', video_count: 6, difficulty: 'advanced', tags: ['RAG'],
  }),
]

export function findCourse(id: string): StudentHomeCourse | undefined {
  return demoCourses.find((course) => course.id === id)
}

export function buildDirectionSummary(directionId: string): StudentDirectionSummary | null {
  const courses = demoCourses.filter((course) => course.direction_id === directionId)
  if (courses.length === 0) return null
  const stages = demoStages.filter((stage) => stage.directionId === directionId)
  const completed = courses.filter((course) => course.is_completed).length
  return {
    id: directionId,
    name: courses[0].direction_name,
    description: stages.map((stage) => stage.name).join(' · '),
    stage_count: stages.length,
    course_count: courses.length,
    completed_courses: completed,
    progress_pct: Math.round((completed / courses.length) * 100),
  }
}

export function buildDirectionSummaries(): StudentDirectionSummary[] {
  return ['dir-java', 'dir-frontend', 'dir-ai']
    .map((id) => buildDirectionSummary(id))
    .filter((item): item is StudentDirectionSummary => Boolean(item))
}

export function buildStageDetail(stage: StageSeed): StudentStageDetail {
  const courses = demoCourses.filter((course) => course.stage_id === stage.id)
  const required = courses.filter((course) => course.is_required)
  const completedRequired = required.filter((course) => course.is_completed).length
  return {
    id: stage.id,
    name: stage.name,
    description: stage.description,
    course_count: courses.length,
    required_course_count: required.length,
    completed_required: completedRequired,
    progress_pct: required.length ? Math.round((completedRequired / required.length) * 100) : 0,
    courses,
  }
}

export function buildDirectionDetail(directionId: string): StudentDirectionDetail | null {
  const summary = buildDirectionSummary(directionId)
  if (!summary) return null
  return {
    direction: {
      id: summary.id,
      name: summary.name,
      description: summary.description,
      stage_count: summary.stage_count,
      course_count: summary.course_count,
      completed_courses: summary.completed_courses,
      progress_pct: summary.progress_pct,
    },
    stages: demoStages
      .filter((stage) => stage.directionId === directionId)
      .map((stage) => buildStageDetail(stage)),
  }
}

export function buildHome(): StudentHome {
  const directionSummaries = buildDirectionSummaries()
  const directions: StudentHomeDirection[] = directionSummaries.map((item) => ({
    id: item.id,
    name: item.name,
    description: item.description,
    stage_count: item.stage_count,
    course_count: item.course_count,
    completed_courses: item.completed_courses,
    progress_pct: item.progress_pct,
  }))
  const continueCourse = findCourse('c-java-3')
  const recommended = ['c-java-5', 'c-fe-1', 'c-ai-1', 'c-java-6']
    .map((id) => findCourse(id))
    .filter((course): course is StudentHomeCourse => Boolean(course))
  return {
    continue_learning: continueCourse
      ? {
          course: continueCourse,
          stage: { id: 'stage-java-2', name: 'Spring Boot 实战' },
          direction: { id: 'dir-java', name: 'Java 后端开发' },
          reason: '上次看到第 3 集，继续完成本节',
          stage_completed: 1,
          stage_total: 3,
          stage_progress_pct: 33,
        }
      : null,
    directions,
    recommended_courses: recommended,
    summary: {
      completed_courses: demoCourses.filter((course) => course.is_completed).length,
      practice_count: 12,
      wrong_count: 4,
      interview_count: 2,
    },
  }
}

export function buildStudyPlan(): StudyPlan {
  const now = new Date()
  const day = now.getDay() || 7
  const monday = new Date(now)
  monday.setDate(now.getDate() - day + 1)
  const sunday = new Date(monday)
  sunday.setDate(monday.getDate() + 6)
  const format = (value: Date) => value.toISOString().slice(0, 10)
  return {
    weekly_days: 5,
    weekly_courses: 3,
    week: {
      start_date: format(monday),
      end_date: format(sunday),
      study_days: 4,
      completed_courses: 3,
      days_percent: 80,
      courses_percent: 100,
    },
    streak: { current_days: 6, longest_days: 14 },
  }
}

export const demoNotes: CourseNote[] = [
  {
    course: findCourse('c-java-3')!,
    content: 'Bean 生命周期：实例化 → 属性注入 → 初始化 → 使用 → 销毁。@PostConstruct 在初始化阶段执行。',
    page: 3,
    updated_at: '2026-12-10T21:20:00+08:00',
  },
  {
    course: findCourse('c-fe-1')!,
    content: 'ref 适合基础类型，reactive 适合对象；解构 reactive 会丢失响应式，需要 toRefs。',
    page: 2,
    updated_at: '2026-12-12T09:15:00+08:00',
  },
]

export const demoFavorites: StudentHomeCourse[] = [findCourse('c-java-6')!, findCourse('c-ai-1')!]
  .filter(Boolean)
  .map((course) => ({ ...course, is_favorited: true, favorited_at: '2026-12-01T10:00:00+08:00' }))

export interface DemoPracticeQuestion extends PracticeQuestion {
  correct: unknown
  explanation: string
  score_points: string[] | null
}

export const demoPracticeBank: DemoPracticeQuestion[] = [
  {
    id: 'pq-1', course_id: 'c-java-3', type: 'single',
    stem: 'Spring Boot 中用于声明 REST 控制器的注解是？',
    options: ['@RestController', '@Service', '@Repository', '@Component'],
    difficulty: 'basic', correct: 0,
    explanation: '@RestController 等价于 @Controller + @ResponseBody，用于声明 REST 控制器。',
    score_points: null,
  },
  {
    id: 'pq-2', course_id: 'c-java-3', type: 'multiple',
    stem: '以下哪些属于 JVM 运行时数据区？',
    options: ['方法区', '寄存器', '堆', '磁盘缓冲区'],
    difficulty: 'basic', correct: [0, 2],
    explanation: 'JVM 运行时数据区包括方法区、堆、虚拟机栈、本地方法栈和程序计数器。寄存器与磁盘缓冲区不属于 JVM 运行时数据区。',
    score_points: null,
  },
  {
    id: 'pq-3', course_id: 'c-java-4', type: 'judgment',
    stem: 'MySQL 的 InnoDB 存储引擎默认使用行级锁。',
    options: ['正确', '错误'],
    difficulty: 'basic', correct: 0,
    explanation: 'InnoDB 默认使用行级锁，支持事务与 MVCC。',
    score_points: null,
  },
  {
    id: 'pq-4', course_id: 'c-java-4', type: 'short',
    stem: '简述索引失效的常见场景。',
    options: null,
    difficulty: 'advanced', correct: null,
    explanation: '常见场景包括：对索引列使用函数或运算、隐式类型转换、前导模糊查询、联合索引不满足最左前缀、OR 条件两侧未全部命中索引等。',
    score_points: ['函数或运算', '隐式类型转换', '最左前缀', '模糊查询'],
  },
  {
    id: 'pq-5', course_id: 'c-java-6', type: 'single',
    stem: 'Redis 中用于设置键过期时间的命令是？',
    options: ['EXPIRE', 'DEL', 'TTL', 'PERSIST'],
    difficulty: 'basic', correct: 0,
    explanation: 'EXPIRE 用于设置键的过期时间；TTL 用于查看剩余时间；PERSIST 用于移除过期时间。',
    score_points: null,
  },
  {
    id: 'pq-6', course_id: 'c-fe-1', type: 'multiple',
    stem: 'Vue 3 Composition API 中常用的响应式 API 有？',
    options: ['ref', 'reactive', 'computed', 'watch'],
    difficulty: 'basic', correct: [0, 1, 2],
    explanation: 'ref、reactive、computed 都用于构建响应式数据；watch 用于监听变化。',
    score_points: null,
  },
]

export function findPracticeQuestion(id: string): DemoPracticeQuestion | undefined {
  return demoPracticeBank.find((question) => question.id === id)
}

export function buildWrongGroups(): WrongQuestionGroup[] {
  const group = (courseId: string, ids: string[]): WrongQuestionGroup => {
    const course = findCourse(courseId)
    return {
      course_id: courseId,
      course_name: course?.name ?? '演示课程',
      count: ids.length,
      questions: ids.map((id) => {
        const question = findPracticeQuestion(id)!
        return {
          question: { id: question.id, type: question.type, stem: question.stem },
          last_wrong_at: '2026-12-13T20:10:00+08:00',
        }
      }),
    }
  }
  return [group('c-java-3', ['pq-1', 'pq-2']), group('c-java-4', ['pq-3', 'pq-4']), group('c-java-6', ['pq-5'])]
}

export function buildWrongDetail(questionId: string): WrongQuestionDetail | null {
  const question = findPracticeQuestion(questionId)
  if (!question) return null
  const course = findCourse(question.course_id)
  return {
    question: {
      id: question.id,
      course_id: question.course_id,
      course_name: course?.name ?? '演示课程',
      type: question.type,
      stem: question.stem,
      options: question.options,
      difficulty: question.difficulty,
      answer: question.correct,
      explanation: question.explanation,
      score_points: question.score_points,
    },
    last_wrong_at: '2026-12-13T20:10:00+08:00',
  }
}

export function buildPracticeQuestions(mode: string, count: number, ids?: string[]): PracticeQuestion[] {
  if (ids && ids.length > 0) {
    return ids
      .map((id) => findPracticeQuestion(id))
      .filter((question): question is DemoPracticeQuestion => Boolean(question))
      .map(({ correct: _correct, explanation: _explanation, score_points: _scorePoints, ...question }) => question)
  }
  const limit = Math.max(1, Math.min(count, demoPracticeBank.length))
  return demoPracticeBank.slice(0, limit).map(
    ({ correct: _correct, explanation: _explanation, score_points: _scorePoints, ...question }) => question,
  )
}

export function buildComposition(questions: PracticeQuestion[]): PracticeComposition {
  return {
    judgment: questions.filter((question) => question.type === 'judgment').length,
    single: questions.filter((question) => question.type === 'single').length,
    multiple: questions.filter((question) => question.type === 'multiple').length,
    short: questions.filter((question) => question.type === 'short').length,
  }
}

function sameAnswer(question: DemoPracticeQuestion, value: unknown): boolean {
  if (question.type === 'short') {
    return typeof value === 'string' && question.score_points?.some((point) => value.includes(point)) === true
  }
  if (question.type === 'multiple') {
    if (!Array.isArray(value)) return false
    const actual = [...value].map(Number).sort((a, b) => a - b).join(',')
    const expected = (question.correct as number[]).slice().sort((a, b) => a - b).join(',')
    return actual === expected
  }
  return Number(value) === Number(question.correct)
}

export function buildPracticeResult(session: PracticeSession): PracticeResult {
  const review: PracticeReviewItem[] = session.questions.map((question) => {
    const detail = findPracticeQuestion(question.id)
    const draft = session.answers.find((answer) => answer.question_id === question.id)
    const answered = draft ? draft.answer_value : null
    const correct = detail ? sameAnswer(detail, answered) : false
    const maxScore = 10
    const score = detail?.type === 'short' ? (correct ? 8 : 0) : correct ? maxScore : 0
    return {
      question: {
        ...question,
        answer: detail?.correct ?? null,
        explanation: detail?.explanation ?? null,
        score_points: detail?.score_points ?? null,
      },
      answer_value: answered,
      score,
      max_score: maxScore,
      is_correct: correct,
      score_point_hits: detail?.score_points?.map((point) => ({
        point,
        hit: typeof answered === 'string' ? answered.includes(point) : false,
      })) ?? null,
      ai_comment: detail?.type === 'short'
        ? correct
          ? '回答覆盖了主要得分点，可以再补充具体排查过程。'
          : '回答未覆盖关键得分点，建议复习索引失效场景。'
        : null,
      judged_at: session.submitted_at,
    }
  })
  const total = session.questions.length
  const correctCount = review.filter((item) => item.is_correct).length
  const byType = ['judgment', 'single', 'multiple', 'short']
    .map((type) => {
      const items = review.filter((item) => item.question.type === type)
      const correct = items.filter((item) => item.is_correct).length
      return {
        type,
        total: items.length,
        correct,
        accuracy: items.length ? Math.round((correct / items.length) * 100) : 0,
      }
    })
    .filter((item) => item.total > 0)
  return {
    session_id: session.id,
    mode: session.mode,
    status: session.status,
    grading_status: session.grading_status,
    question_count: total,
    correct_count: correctCount,
    accuracy: total ? Math.round((correctCount / total) * 100) : 0,
    score: session.mode === 'exam' ? Math.round((correctCount / Math.max(1, total)) * 100) : null,
    total,
    by_type: byType,
    review,
    submitted_at: session.submitted_at,
    grading_error: null,
    elapsed_ms: session.elapsed_ms,
  }
}

function makePracticeSession(
  id: string,
  mode: PracticeSession['mode'],
  title: string,
  questionIds: string[],
  overrides: Partial<PracticeSession> = {},
): PracticeSession {
  const questions = buildPracticeQuestions(mode, questionIds.length, questionIds)
  return {
    id,
    mode,
    stage_id: mode === 'stage' || mode === 'exam' ? 'stage-java-1' : null,
    course_id: mode === 'course' ? 'c-java-3' : null,
    title,
    order_type: 'sequence',
    question_count: questions.length,
    current_index: 0,
    elapsed_ms: 0,
    timer_state: 'paused',
    status: 'in_progress',
    grading_status: 'none',
    submitted_at: null,
    deadline_at: null,
    expires_at: new Date(Date.now() + 24 * 3600_000).toISOString(),
    last_activity_at: new Date().toISOString(),
    questions,
    answers: [],
    ...overrides,
  }
}

export const seededPracticeSessions: PracticeSession[] = [
  makePracticeSession('p-demo-1', 'stage', '阶段自由练习 · Java 基础', ['pq-1', 'pq-2', 'pq-3', 'pq-4', 'pq-5'], {
    status: 'submitted',
    grading_status: 'completed',
    submitted_at: '2026-12-12T20:30:00+08:00',
    last_activity_at: '2026-12-12T20:30:00+08:00',
    elapsed_ms: 1_260_000,
    answers: [
      { question_id: 'pq-1', answer_value: 0, saved_at: '2026-12-12T20:10:00+08:00', feedback: null },
      { question_id: 'pq-2', answer_value: [0, 2], saved_at: '2026-12-12T20:15:00+08:00', feedback: null },
      { question_id: 'pq-3', answer_value: 1, saved_at: '2026-12-12T20:18:00+08:00', feedback: null },
      { question_id: 'pq-4', answer_value: '常见于函数运算、隐式类型转换和模糊查询。', saved_at: '2026-12-12T20:25:00+08:00', feedback: null },
    ],
  }),
  makePracticeSession('p-demo-2', 'stage', '阶段自由练习 · 继续作答', ['pq-1', 'pq-2', 'pq-3', 'pq-4', 'pq-5'], {
    current_index: 2,
    elapsed_ms: 420_000,
    answers: [
      { question_id: 'pq-1', answer_value: 0, saved_at: '2026-12-14T19:00:00+08:00', feedback: null },
      { question_id: 'pq-2', answer_value: [0, 2], saved_at: '2026-12-14T19:05:00+08:00', feedback: null },
    ],
  }),
  makePracticeSession('p-demo-3', 'exam', '模拟考试 · Java 基础阶段', ['pq-1', 'pq-2', 'pq-3', 'pq-5'], {
    status: 'submitted',
    grading_status: 'completed',
    submitted_at: '2026-12-08T21:00:00+08:00',
    last_activity_at: '2026-12-08T21:00:00+08:00',
    elapsed_ms: 1_500_000,
    answers: [
      { question_id: 'pq-1', answer_value: 0, saved_at: '2026-12-08T20:40:00+08:00', feedback: null },
      { question_id: 'pq-2', answer_value: [0], saved_at: '2026-12-08T20:45:00+08:00', feedback: null },
      { question_id: 'pq-3', answer_value: 0, saved_at: '2026-12-08T20:50:00+08:00', feedback: null },
      { question_id: 'pq-5', answer_value: 0, saved_at: '2026-12-08T20:55:00+08:00', feedback: null },
    ],
  }),
]

export const demoInterviewQuestions: InterviewQuestion[] = [
  { id: 'iq-1', question_text: '请介绍一下你在 Spring Boot 项目中如何设计分层结构？', difficulty: 'basic', position: 'Java 后端开发', round: '技术一面', type: 'main', parent_id: null },
  { id: 'iq-2', question_text: '谈谈你对 JVM 内存模型和垃圾回收的理解。', difficulty: 'advanced', position: 'Java 后端开发', round: '技术一面', type: 'main', parent_id: null },
  { id: 'iq-3', question_text: 'MySQL 索引优化你通常怎么做？', difficulty: 'basic', position: 'Java 后端开发', round: '技术二面', type: 'main', parent_id: null },
  { id: 'iq-4', question_text: '你如何处理分布式事务？', difficulty: 'advanced', position: 'Java 后端开发', round: '技术二面', type: 'main', parent_id: null },
  { id: 'iq-5', question_text: '讲一个你负责的高并发场景及优化结果。', difficulty: 'advanced', position: 'Java 后端开发', round: '技术三面', type: 'main', parent_id: null },
]

function interviewAnswer(questionId: string, text: string, followUp: boolean): InterviewAnswerDraft {
  return {
    question_id: questionId,
    answer_text: text,
    follow_up_question: followUp ? '请结合刚才的回答，补充一个具体的技术取舍或排错过程。' : null,
    follow_up_answer: null,
    follow_up_status: followUp ? 'ready' : 'none',
    answered_at: '2026-12-11T20:00:00+08:00',
    follow_up_answered_at: null,
  }
}

export const seededInterviewSessions: InterviewSession[] = [
  {
    id: 'i-demo-1',
    direction_id: 'dir-java',
    difficulty: 'advanced',
    position: 'Java 后端开发',
    round: '技术一面',
    status: 'completed',
    current_index: 4,
    started_at: '2026-12-11T19:30:00+08:00',
    expires_at: '2026-12-11T20:30:00+08:00',
    submitted_at: '2026-12-11T20:20:00+08:00',
    last_activity_at: '2026-12-11T20:20:00+08:00',
    questions: demoInterviewQuestions.map((question) => ({ ...question })),
    answers: [
      interviewAnswer('iq-1', '我通常按 controller、service、repository 分层，DTO 与实体隔离，并通过统一异常处理返回标准错误码。', true),
      interviewAnswer('iq-2', 'JVM 内存分为堆、方法区、虚拟机栈等；GC 通过可达性分析回收不可达对象，常见收集器有 G1。', false),
      interviewAnswer('iq-3', '先看执行计划，优先联合索引与最左前缀，避免函数运算导致索引失效，并控制回表次数。', true),
      interviewAnswer('iq-4', '根据一致性要求选择本地消息表、TCC 或 Saga，核心是幂等、补偿和最终一致性。', false),
      interviewAnswer('iq-5', '通过 Redis 缓存热点数据、异步削峰和分库分表，将接口 P99 从 800ms 降到 120ms。', false),
    ],
    completed_questions: 5,
    total_questions: 5,
    can_submit: true,
  },
  {
    id: 'i-demo-2',
    direction_id: 'dir-frontend',
    difficulty: 'basic',
    position: '前端开发',
    round: '技术一面',
    status: 'in_progress',
    current_index: 1,
    started_at: new Date(Date.now() - 10 * 60_000).toISOString(),
    expires_at: new Date(Date.now() + 50 * 60_000).toISOString(),
    submitted_at: null,
    last_activity_at: new Date().toISOString(),
    questions: [
      { id: 'ifq-1', question_text: 'Vue 3 中 ref 和 reactive 有什么区别？', difficulty: 'basic', position: '前端开发', round: '技术一面', type: 'main', parent_id: null },
      { id: 'ifq-2', question_text: '你如何设计一个可复用的表单组件？', difficulty: 'basic', position: '前端开发', round: '技术一面', type: 'main', parent_id: null },
      { id: 'ifq-3', question_text: '谈谈你对前端性能优化的实践。', difficulty: 'advanced', position: '前端开发', round: '技术一面', type: 'main', parent_id: null },
    ],
    answers: [
      { question_id: 'ifq-1', answer_text: 'ref 适合基础类型，reactive 适合对象，解构 reactive 需要用 toRefs 保持响应式。', follow_up_question: null, follow_up_answer: null, follow_up_status: 'none', answered_at: new Date(Date.now() - 5 * 60_000).toISOString(), follow_up_answered_at: null },
    ],
    completed_questions: 1,
    total_questions: 3,
    can_submit: false,
  },
]

export function buildInterviewReport(session: InterviewSession): InterviewReport {
  const reviews = session.questions
    .filter((question) => question.type === 'main')
    .map((question) => {
      const answer = session.answers.find((item) => item.question_id === question.id)
      return {
        question_text: question.question_text,
        answer_text: answer?.answer_text ?? '未作答',
        follow_up_question: answer?.follow_up_question ?? null,
        follow_up_answer: answer?.follow_up_answer ?? null,
        score: 82,
        comment: '回答结构清晰，能结合项目说明取舍。',
        reference_answer: '建议按背景、方案、结果组织，并补充可量化的指标。',
      }
    })
  return {
    id: `report-${session.id}`,
    session_id: session.id,
    report_no: `R${session.id.toUpperCase()}`,
    direction_id: session.direction_id,
    direction_name: session.direction_id === 'dir-frontend' ? '前端开发' : 'Java 后端开发',
    difficulty: session.difficulty,
    position: session.position,
    round: session.round,
    total_score: 82,
    basic_score: 84,
    project_score: 80,
    expression_score: 82,
    strengths: '技术基础扎实，回答能结合项目实践，表达有条理。',
    weaknesses: '部分问题的量化结果不够具体，分布式事务的边界条件可以再深入。',
    suggestions: '补充项目指标与排错过程；针对高并发与一致性场景做专项复盘。',
    question_reviews: reviews,
    submitted_at: session.submitted_at,
    generated_at: '2026-12-11T20:25:00+08:00',
    prompt_version: 'demo-v1',
    model_name: 'qwen3-max（演示数据）',
  }
}