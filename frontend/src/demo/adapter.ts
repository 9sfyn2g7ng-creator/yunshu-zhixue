import type { AxiosAdapter, AxiosResponse, InternalAxiosRequestConfig } from 'axios'
import type { ApiEnvelope } from '@/types/api/common'
import type { FileAsset } from '@/types/api/auth'
import type {
  PracticeAnswerDraft,
  PracticeMode,
  PracticeSession,
  PracticeSessionSummary,
  PracticeSubmitResult,
  PracticeTimerState,
} from '@/types/api/practice'
import type {
  InterviewAnswerSubmitResult,
  InterviewNextResult,
  InterviewQuestion,
  InterviewSession,
  InterviewSessionSummary,
} from '@/types/api/interview'
import { PRACTICE_MODE_LABELS } from '@/utils/practice'
import {
  buildComposition,
  buildDirectionDetail,
  buildDirectionSummaries,
  buildHome,
  buildInterviewReport,
  buildPracticeQuestions,
  buildPracticeResult,
  buildStudyPlan,
  buildWrongDetail,
  buildWrongGroups,
  demoCourses,
  demoFavorites,
  demoInterviewQuestions,
  demoNotes,
  demoProfile,
  findCourse,
  findPracticeQuestion,
  seededInterviewSessions,
  seededPracticeSessions,
} from './data'

const clone = <T>(value: T): T => JSON.parse(JSON.stringify(value)) as T

const state = {
  profile: { ...demoProfile },
  practiceSessions: Object.fromEntries(
    seededPracticeSessions.map((session) => [session.id, clone(session)]),
  ) as Record<string, PracticeSession>,
  interviewSessions: Object.fromEntries(
    seededInterviewSessions.map((session) => [session.id, clone(session)]),
  ) as Record<string, InterviewSession>,
  studyPlan: buildStudyPlan(),
  notes: clone(demoNotes),
  practiceCounter: 0,
  interviewCounter: 0,
}

/** 演示数据同样按方向 / 课程完成状态实时计算，修改完成状态后页面会同步变化。 */
function currentCourse(id: string) {
  return findCourse(id)
}

function favoriteCourses() {
  return demoCourses.filter((course) => course.is_favorited)
}

function ensureFavoriteState() {
  for (const favorite of demoFavorites) {
    const course = currentCourse(favorite.id)
    if (course) {
      course.is_favorited = true
      course.favorited_at = favorite.favorited_at
    }
  }
}
ensureFavoriteState()

function envelope<T>(data: T, meta: Record<string, unknown> = {}): ApiEnvelope<T> {
  return { data, meta, request_id: 'demo' }
}

function ok(): ApiEnvelope<null> {
  return envelope(null)
}

function param(params: unknown, key: string): string {
  if (!params || typeof params !== 'object') return ''
  const value = (params as Record<string, unknown>)[key]
  return value === undefined || value === null ? '' : String(value)
}

function bodyText(body: Record<string, unknown>, key: string): string {
  const value = body[key]
  return typeof value === 'string' ? value : ''
}

function parseBody(data: unknown): Record<string, unknown> {
  if (!data) return {}
  if (typeof data === 'string') {
    try {
      return JSON.parse(data) as Record<string, unknown>
    } catch {
      return {}
    }
  }
  if (typeof data === 'object') return data as Record<string, unknown>
  return {}
}

function paginate<T>(items: T[], params: unknown, sizeKey = 'page_size'): ApiEnvelope<T[]> {
  const page = Math.max(1, Number(param(params, 'page') || 1))
  const size = Math.max(1, Number(param(params, sizeKey) || 20))
  return envelope(items.slice((page - 1) * size, page * size), {
    page,
    page_size: size,
    total: items.length,
  })
}

function practiceSummary(session: PracticeSession): PracticeSessionSummary {
  const result = session.status === 'submitted' ? buildPracticeResult(session) : null
  return {
    id: session.id,
    mode: session.mode,
    title: session.title,
    question_count: session.question_count,
    status: session.status,
    grading_status: session.grading_status,
    elapsed_ms: session.elapsed_ms,
    submitted_at: session.submitted_at,
    created_at: session.last_activity_at,
    last_activity_at: session.last_activity_at,
    result_summary: result
      ? {
          correct_count: result.correct_count,
          accuracy: result.accuracy,
          score: result.score,
          total: result.total,
        }
      : null,
  }
}

function interviewSummary(session: InterviewSession): InterviewSessionSummary {
  const report = session.status === 'completed' ? buildInterviewReport(session) : null
  return {
    id: session.id,
    direction_id: session.direction_id,
    direction_name: session.direction_id === 'dir-frontend' ? '前端开发' : 'Java 后端开发',
    difficulty: session.difficulty,
    position: session.position,
    round: session.round,
    status: session.status,
    total_score: report?.total_score ?? null,
    started_at: session.started_at,
    submitted_at: session.submitted_at,
    created_at: session.started_at,
  }
}

function requirePracticeSession(id: string): PracticeSession {
  const session = state.practiceSessions[id]
  if (!session) throw new Error(`演示练习会话不存在：${id}`)
  return session
}

function requireInterviewSession(id: string): InterviewSession {
  const session = state.interviewSessions[id]
  if (!session) throw new Error(`演示面试会话不存在：${id}`)
  return session
}

function createPracticeSession(body: Record<string, unknown>) {
  const mode = (body.mode as PracticeMode) ?? 'stage'
  const count = Number(body.count ?? 5)
  const ids = Array.isArray(body.question_ids) ? body.question_ids.map(String) : undefined
  const questions = buildPracticeQuestions(mode, count, ids)
  state.practiceCounter += 1
  const id = `p-demo-new-${state.practiceCounter}`
  const session: PracticeSession = {
    id,
    mode,
    stage_id: mode === 'course' ? null : String(body.scope_id ?? 'stage-java-1'),
    course_id: mode === 'course' ? String(body.scope_id ?? 'c-java-3') : null,
    title: `${PRACTICE_MODE_LABELS[mode] ?? '练习'} · 演示`,
    order_type: body.order === 'sequence' ? 'sequence' : 'random',
    question_count: questions.length,
    current_index: 0,
    elapsed_ms: 0,
    timer_state: 'running',
    status: 'in_progress',
    grading_status: 'none',
    submitted_at: null,
    deadline_at: mode === 'exam' ? new Date(Date.now() + 30 * 60_000).toISOString() : null,
    expires_at: new Date(Date.now() + 24 * 3600_000).toISOString(),
    last_activity_at: new Date().toISOString(),
    questions,
    answers: [],
  }
  state.practiceSessions[id] = session
  return { session, warnings: [], composition: buildComposition(questions) }
}

function savePracticeAnswer(session: PracticeSession, body: Record<string, unknown>) {
  const questionId = String(body.question_id ?? '')
  const savedAt = new Date().toISOString()
  const draft: PracticeAnswerDraft = {
    question_id: questionId,
    answer_value: body.answer_value ?? null,
    saved_at: savedAt,
    feedback: null,
  }
  const index = session.answers.findIndex((item) => item.question_id === questionId)
  if (index >= 0) {
    session.answers[index] = draft
  } else {
    session.answers.push(draft)
  }
  if (typeof body.current_index === 'number') {
    session.current_index = body.current_index
  }
  session.last_activity_at = savedAt
  return draft
}

function timerState(session: PracticeSession): PracticeTimerState {
  return {
    timer_state: session.timer_state,
    elapsed_ms: session.elapsed_ms,
    last_resumed_at: session.timer_state === 'running' ? new Date().toISOString() : null,
    expires_at: session.expires_at,
    server_time: new Date().toISOString(),
  }
}

function refreshInterviewProgress(session: InterviewSession) {
  const mains = session.questions.filter((question) => question.type === 'main')
  session.total_questions = mains.length
  session.completed_questions = mains.filter((question) =>
    session.answers.some((answer) => answer.question_id === question.id),
  ).length
  const followUpPending = session.answers.some(
    (answer) => answer.follow_up_status === 'ready' || answer.follow_up_status === 'pending',
  )
  session.can_submit = session.completed_questions === mains.length && !followUpPending
  session.last_activity_at = new Date().toISOString()
}

function nextUnansweredMain(session: InterviewSession): InterviewQuestion | undefined {
  return session.questions.find(
    (question) =>
      question.type === 'main' &&
      !session.answers.some((answer) => answer.question_id === question.id),
  )
}

function answerInterview(session: InterviewSession, body: Record<string, unknown>): InterviewAnswerSubmitResult {
  const questionId = String(body.question_id ?? '')
  const answerText = bodyText(body, 'answer_text')
  const question = session.questions.find((item) => item.id === questionId)
  if (!question) throw new Error('演示面试题目不存在')
  const now = new Date().toISOString()

  if (question.type === 'follow_up' && question.parent_id) {
    const parentAnswer = session.answers.find((item) => item.question_id === question.parent_id)
    if (parentAnswer) {
      parentAnswer.follow_up_answer = answerText
      parentAnswer.follow_up_status = 'answered'
      parentAnswer.follow_up_answered_at = now
    }
    const next = nextUnansweredMain(session)
    if (next) {
      session.current_index = session.questions.indexOf(next)
    }
  } else {
    let draft = session.answers.find((item) => item.question_id === questionId)
    if (!draft) {
      draft = {
        question_id: questionId,
        answer_text: '',
        follow_up_question: null,
        follow_up_answer: null,
        follow_up_status: null,
        answered_at: null,
        follow_up_answered_at: null,
      }
      session.answers.push(draft)
    }
    draft.answer_text = answerText
    draft.answered_at = now

    const mainQuestions = session.questions.filter((item) => item.type === 'main')
    const mainIndex = mainQuestions.findIndex((item) => item.id === question.id)
    const followUpQuestion = mainIndex >= 0 && mainIndex < 2
      ? '请结合你刚才的回答，补充一个具体的技术取舍或排错过程。'
      : null
    if (followUpQuestion) {
      draft.follow_up_question = followUpQuestion
      draft.follow_up_status = 'ready'
      const followUpId = `${question.id}-fu`
      if (!session.questions.some((item) => item.id === followUpId)) {
        const index = session.questions.indexOf(question)
        session.questions.splice(index + 1, 0, {
          id: followUpId,
          question_text: followUpQuestion,
          difficulty: question.difficulty,
          position: question.position,
          round: question.round,
          type: 'follow_up',
          parent_id: question.id,
        })
      }
      session.current_index = session.questions.findIndex((item) => item.id === followUpId)
    } else {
      draft.follow_up_status = 'none'
      const next = nextUnansweredMain(session)
      if (next) {
        session.current_index = session.questions.indexOf(next)
      }
    }
  }

  refreshInterviewProgress(session)
  const draft = session.answers.find((item) => item.question_id === questionId)
  return {
    question_id: questionId,
    follow_up_question: draft?.follow_up_question ?? null,
    follow_up_status: draft?.follow_up_status ?? 'none',
    next_question: session.questions[session.current_index] ?? null,
    current_index: session.current_index,
    can_submit: session.can_submit,
  }
}

function submitInterviewFollowUp(session: InterviewSession, questionId: string, answerText: string): InterviewNextResult {
  const parentAnswer = session.answers.find((item) => item.question_id === questionId)
  if (parentAnswer) {
    parentAnswer.follow_up_answer = answerText
    parentAnswer.follow_up_status = 'answered'
    parentAnswer.follow_up_answered_at = new Date().toISOString()
  }
  refreshInterviewProgress(session)
  const next = nextUnansweredMain(session)
  if (next) {
    session.current_index = session.questions.indexOf(next)
  }
  return {
    next_question: session.questions[session.current_index] ?? null,
    current_index: session.current_index,
    can_submit: session.can_submit,
  }
}

function fileAsset(): FileAsset {
  const svg = encodeURIComponent(
    '<svg xmlns="http://www.w3.org/2000/svg" width="96" height="96"><rect width="96" height="96" rx="48" fill="#2a78d6"/><text x="48" y="60" font-size="36" text-anchor="middle" fill="#fff" font-family="Arial">学</text></svg>',
  )
  return {
    id: 'file-demo-avatar',
    category: 'avatar',
    original_name: 'avatar.svg',
    mime_type: 'image/svg+xml',
    size_bytes: 512,
    access_scope: 'public',
    signed_url: `data:image/svg+xml;charset=utf-8,${svg}`,
    expires_at: new Date(Date.now() + 3600_000).toISOString(),
  }
}

export function respond(
  method: string,
  rawPath: string,
  params: unknown,
  body: Record<string, unknown>,
): unknown {
  const path = rawPath.startsWith('/api/v1') ? rawPath.slice('/api/v1'.length) : rawPath

  if (path === '/healthz' || path === '/readyz') {
    return { status: 'ok' }
  }
  if (path === '/system-settings/public') {
    return envelope({ platform_name: '云枢智学' })
  }

  /* ---------------- 认证与个人资料 ---------------- */
  if (path === '/auth/refresh' && method === 'POST') {
    return envelope({ access_token: 'demo-token' })
  }
  if ((path === '/auth/login' || path === '/auth/register') && method === 'POST') {
    return envelope({
      access_token: 'demo-token',
      token_type: 'bearer',
      expires_in: 7200,
      student: state.profile,
    })
  }
  if ((path === '/auth/logout' || path === '/auth/password-reset') && method === 'POST') {
    return ok()
  }
  if (path === '/auth/verification-codes' && method === 'POST') {
    return envelope({ expires_in: 300, retry_after: 60 })
  }
  if (path === '/me' && method === 'GET') {
    return envelope(state.profile)
  }
  if (path === '/me' && (method === 'PATCH' || method === 'PUT')) {
    const nickname = bodyText(body, 'nickname').trim()
    if (nickname) state.profile.nickname = nickname
    const avatarFileId = bodyText(body, 'avatar_file_id')
    if (avatarFileId) state.profile.avatar_file_id = avatarFileId
    return envelope(state.profile)
  }
  if (path === '/me/cancel' && method === 'POST') {
    return ok()
  }
  if (path === '/files' && method === 'POST') {
    return envelope(fileAsset())
  }

  /* ---------------- 首页与学习 ---------------- */
  if (path === '/home' && method === 'GET') {
    return envelope(buildHome())
  }
  if (path === '/me/study-plan') {
    if (method === 'PUT') {
      const days = Number(body.weekly_days)
      const courses = Number(body.weekly_courses)
      if (Number.isFinite(days) && days > 0) state.studyPlan.weekly_days = days
      if (Number.isFinite(courses) && courses > 0) state.studyPlan.weekly_courses = courses
      state.studyPlan.week.days_percent = Math.min(
        100,
        Math.round((state.studyPlan.week.study_days / state.studyPlan.weekly_days) * 100),
      )
      state.studyPlan.week.courses_percent = Math.min(
        100,
        Math.round((state.studyPlan.week.completed_courses / state.studyPlan.weekly_courses) * 100),
      )
    }
    return envelope(state.studyPlan)
  }
  if (path === '/me/learning-records' && method === 'GET') {
    const status = param(params, 'status')
    const keyword = param(params, 'keyword').trim()
    const directionId = param(params, 'direction_id')
    const stageId = param(params, 'stage_id')
    const items = demoCourses.filter((course) => {
      if (status === 'completed' && !course.is_completed) return false
      if (status === 'learning' && course.is_completed) return false
      if (directionId && course.direction_id !== directionId) return false
      if (stageId && course.stage_id !== stageId) return false
      if (keyword && !course.name.includes(keyword)) return false
      return Boolean(course.last_viewed_at || course.is_completed)
    })
    return paginate(items, params)
  }
  if (path.startsWith('/me/learning-records/') && method === 'PUT') {
    const courseId = decodeURIComponent(path.slice('/me/learning-records/'.length))
    const course = currentCourse(courseId)
    if (!course) throw new Error('演示课程不存在')
    course.is_completed = Boolean(body.completed)
    course.completed_at = course.is_completed ? new Date().toISOString() : null
    course.last_viewed_at = new Date().toISOString()
    return envelope({
      course_id: course.id,
      completed_at: course.completed_at,
      last_viewed_at: course.last_viewed_at,
      progress: {
        stage_id: course.stage_id,
        stage_name: course.stage_name,
        direction_id: course.direction_id,
        direction_name: course.direction_name,
        total_required: demoCourses.filter((item) => item.stage_id === course.stage_id && item.is_required).length,
        completed_required: demoCourses.filter(
          (item) => item.stage_id === course.stage_id && item.is_required && item.is_completed,
        ).length,
        progress_pct: 50,
      },
    })
  }
  if (path === '/me/course-views' && method === 'POST') {
    const course = currentCourse(String(body.course_id ?? ''))
    if (course) {
      course.last_viewed_at = new Date().toISOString()
      if (typeof body.page === 'number') course.last_page = body.page
    }
    return ok()
  }
  if (path === '/me/course-favorites' && method === 'GET') {
    return paginate(favoriteCourses(), params)
  }
  if (path.startsWith('/me/course-favorites/')) {
    const courseId = decodeURIComponent(path.slice('/me/course-favorites/'.length))
    const course = currentCourse(courseId)
    if (course) {
      const adding = method === 'POST'
      course.is_favorited = adding
      course.favorited_at = adding ? new Date().toISOString() : null
    }
    return ok()
  }
  if (path === '/me/course-notes' && method === 'GET') {
    return paginate(state.notes, params)
  }
  if (path.startsWith('/me/course-notes/')) {
    const courseId = decodeURIComponent(path.slice('/me/course-notes/'.length))
    const index = state.notes.findIndex((note) => note.course.id === courseId)
    if (method === 'GET') {
      return envelope(index >= 0 ? { content: state.notes[index].content, page: state.notes[index].page, updated_at: state.notes[index].updated_at } : null)
    }
    if (method === 'PUT') {
      const course = currentCourse(courseId)
      if (!course) throw new Error('演示课程不存在')
      const note = {
        course,
        content: bodyText(body, 'content'),
        page: typeof body.page === 'number' ? body.page : null,
        updated_at: new Date().toISOString(),
      }
      if (index >= 0) state.notes[index] = note
      else state.notes.push(note)
      return envelope({ content: note.content, page: note.page, updated_at: note.updated_at })
    }
    if (method === 'DELETE') {
      if (index >= 0) state.notes.splice(index, 1)
      return ok()
    }
  }

  /* ---------------- 学习目录 ---------------- */
  if (path === '/learning-directions' && method === 'GET') {
    return envelope(buildDirectionSummaries())
  }
  const directionMatch = /^\/learning-directions\/([^/]+)$/.exec(path)
  if (directionMatch && method === 'GET') {
    const detail = buildDirectionDetail(decodeURIComponent(directionMatch[1]))
    if (!detail) throw new Error('演示方向不存在')
    return envelope(detail)
  }

  /* ---------------- 刷题 ---------------- */
  if (path === '/practice-sessions' && method === 'POST') {
    return envelope(createPracticeSession(body))
  }
  if (path === '/practice-sessions' && method === 'GET') {
    const status = param(params, 'status')
    const mode = param(params, 'mode')
    const items = Object.values(state.practiceSessions)
      .filter((session) => (!status || session.status === status) && (!mode || session.mode === mode))
      .sort((a, b) => b.last_activity_at.localeCompare(a.last_activity_at))
      .map(practiceSummary)
    return paginate(items, params)
  }
  const practiceSessionMatch = /^\/practice-sessions\/([^/]+)$/.exec(path)
  if (practiceSessionMatch && method === 'GET') {
    return envelope(requirePracticeSession(decodeURIComponent(practiceSessionMatch[1])))
  }
  const practiceAnswersMatch = /^\/practice-sessions\/([^/]+)\/answers\/([^/]+)$/.exec(path)
  if (practiceAnswersMatch && method === 'PATCH') {
    const session = requirePracticeSession(decodeURIComponent(practiceAnswersMatch[1]))
    const questionId = decodeURIComponent(practiceAnswersMatch[2])
    return envelope(savePracticeAnswer(session, { ...body, question_id: questionId }))
  }
  const practiceAnswersAllMatch = /^\/practice-sessions\/([^/]+)\/answers$/.exec(path)
  if (practiceAnswersAllMatch && method === 'PATCH') {
    const session = requirePracticeSession(decodeURIComponent(practiceAnswersAllMatch[1]))
    const answers = Array.isArray(body.answers) ? body.answers : []
    for (const item of answers) {
      if (item && typeof item === 'object') {
        savePracticeAnswer(session, item as Record<string, unknown>)
      }
    }
    if (typeof body.current_index === 'number') session.current_index = body.current_index
    return envelope({ saved_count: answers.length, saved_at: new Date().toISOString() })
  }
  const practiceTimerMatch = /^\/practice-sessions\/([^/]+)\/timer\/(resume|pause)$/.exec(path)
  if (practiceTimerMatch && method === 'POST') {
    const session = requirePracticeSession(decodeURIComponent(practiceTimerMatch[1]))
    session.timer_state = practiceTimerMatch[2] === 'resume' ? 'running' : 'paused'
    return envelope(timerState(session))
  }
  const practiceDiscardMatch = /^\/practice-sessions\/([^/]+)\/discard-if-empty$/.exec(path)
  if (practiceDiscardMatch && method === 'POST') {
    const id = decodeURIComponent(practiceDiscardMatch[1])
    const session = state.practiceSessions[id]
    if (session && session.answers.length === 0) delete state.practiceSessions[id]
    return ok()
  }
  const practiceSubmitMatch = /^\/practice-sessions\/([^/]+)\/submit$/.exec(path)
  if (practiceSubmitMatch && method === 'POST') {
    const session = requirePracticeSession(decodeURIComponent(practiceSubmitMatch[1]))
    const submittedAt = new Date().toISOString()
    session.status = 'submitted'
    session.grading_status = 'completed'
    session.submitted_at = submittedAt
    session.timer_state = 'paused'
    session.last_activity_at = submittedAt
    const result: PracticeSubmitResult = {
      result_id: `${session.id}-result`,
      status: 'submitted',
      grading_status: 'completed',
      submitted_at: submittedAt,
    }
    return envelope(result)
  }
  const practiceResultMatch = /^\/practice-sessions\/([^/]+)\/result$/.exec(path)
  if (practiceResultMatch && method === 'GET') {
    return envelope(buildPracticeResult(requirePracticeSession(decodeURIComponent(practiceResultMatch[1]))))
  }
  const practiceRetryMatch = /^\/practice-sessions\/([^/]+)\/grading\/retry$/.exec(path)
  if (practiceRetryMatch && method === 'POST') {
    const session = requirePracticeSession(decodeURIComponent(practiceRetryMatch[1]))
    session.grading_status = 'completed'
    return envelope({
      result_id: `${session.id}-result`,
      status: session.status,
      grading_status: 'completed',
      submitted_at: session.submitted_at,
    })
  }

  /* ---------------- 错题本 ---------------- */
  if (path === '/wrong-questions' && method === 'GET') {
    const groups = buildWrongGroups()
    return envelope({ groups }, { page: 1, page_size: 20, total: groups.reduce((sum, group) => sum + group.count, 0) })
  }
  if (path === '/wrong-questions/ai-diagnosis' && method === 'POST') {
    return envelope({
      question_count: 5,
      courses: [
        { course_id: 'c-java-3', course_name: 'Spring Boot 快速上手', stage_name: 'Spring Boot 实战', count: 2 },
        { course_id: 'c-java-4', course_name: 'REST API 与数据访问', stage_name: 'Spring Boot 实战', count: 2 },
        { course_id: 'c-java-6', course_name: 'Redis 缓存实战', stage_name: '微服务与中间件', count: 1 },
      ],
      summary: '错题主要集中在 Spring Boot 基础注解、JVM 内存划分与 MySQL 索引优化，建议先补齐概念再做专项练习。',
      weak_points: ['Spring 核心注解', 'JVM 运行时数据区', '索引失效场景'],
      error_patterns: ['概念混淆', '多选题漏选', '简答题缺少关键得分点'],
      suggestions: ['复习 Spring 注解与自动配置', '整理索引失效场景清单', '完成一轮专项练习'],
      model_name: 'qwen3-max（演示数据）',
      prompt_version: 'demo-v1',
    })
  }
  const wrongDetailMatch = /^\/wrong-questions\/([^/]+)$/.exec(path)
  if (wrongDetailMatch && method === 'GET') {
    const detail = buildWrongDetail(decodeURIComponent(wrongDetailMatch[1]))
    if (!detail) throw new Error('演示错题不存在')
    return envelope(detail)
  }
  const wrongExplainMatch = /^\/wrong-questions\/([^/]+)\/ai-explain$/.exec(path)
  if (wrongExplainMatch && method === 'POST') {
    const question = findPracticeQuestion(decodeURIComponent(wrongExplainMatch[1]))
    return envelope({
      content: question
        ? `这道题考查「${question.stem}」。\n\n${question.explanation}\n\n建议结合课程中的示例再复盘一次，并尝试用自己的话总结关键结论。`
        : '演示讲解数据。',
      model_name: 'qwen3-max（演示数据）',
      prompt_version: 'demo-v1',
    })
  }

  /* ---------------- AI 面试 ---------------- */
  if (path === '/interview-sessions' && method === 'POST') {
    state.interviewCounter += 1
    const id = `i-demo-new-${state.interviewCounter}`
    const difficulty = body.difficulty === 'advanced' ? 'advanced' : 'basic'
    const directionId = String(body.direction_id ?? 'dir-java')
    const session: InterviewSession = {
      id,
      direction_id: directionId,
      difficulty,
      position: directionId === 'dir-frontend' ? '前端开发' : 'Java 后端开发',
      round: '技术一面',
      status: 'in_progress',
      current_index: 0,
      started_at: new Date().toISOString(),
      expires_at: new Date(Date.now() + 60 * 60_000).toISOString(),
      submitted_at: null,
      last_activity_at: new Date().toISOString(),
      questions: demoInterviewQuestions.map((question) => ({
        ...question,
        difficulty: difficulty === 'advanced' ? 'advanced' : question.difficulty,
      })),
      answers: [],
      completed_questions: 0,
      total_questions: 5,
      can_submit: false,
    }
    state.interviewSessions[id] = session
    return envelope({ session, first_question: session.questions[0] ?? null, warnings: [] })
  }
  if (path === '/interview-sessions' && method === 'GET') {
    const status = param(params, 'status')
    const items = Object.values(state.interviewSessions)
      .filter((session) => !status || session.status === status)
      .sort((a, b) => b.last_activity_at.localeCompare(a.last_activity_at))
      .map(interviewSummary)
    return paginate(items, params)
  }
  const interviewSessionMatch = /^\/interview-sessions\/([^/]+)$/.exec(path)
  if (interviewSessionMatch && method === 'GET') {
    return envelope(requireInterviewSession(decodeURIComponent(interviewSessionMatch[1])))
  }
  const interviewAnswerMatch = /^\/interview-sessions\/([^/]+)\/answers$/.exec(path)
  if (interviewAnswerMatch && method === 'POST') {
    const session = requireInterviewSession(decodeURIComponent(interviewAnswerMatch[1]))
    return envelope(answerInterview(session, body))
  }
  const interviewFollowUpMatch = /^\/interview-sessions\/([^/]+)\/answers\/([^/]+)\/follow-up$/.exec(path)
  if (interviewFollowUpMatch && method === 'POST') {
    const session = requireInterviewSession(decodeURIComponent(interviewFollowUpMatch[1]))
    return envelope(submitInterviewFollowUp(session, decodeURIComponent(interviewFollowUpMatch[2]), bodyText(body, 'answer_text')))
  }
  const interviewSubmitMatch = /^\/interview-sessions\/([^/]+)\/submit$/.exec(path)
  if (interviewSubmitMatch && method === 'POST') {
    const session = requireInterviewSession(decodeURIComponent(interviewSubmitMatch[1]))
    session.status = 'completed'
    session.submitted_at = new Date().toISOString()
    session.last_activity_at = session.submitted_at
    return envelope({ status: 'completed', report_status: 'completed' })
  }
  const interviewReportMatch = /^\/interview-sessions\/([^/]+)\/report$/.exec(path)
  if (interviewReportMatch && method === 'GET') {
    const session = requireInterviewSession(decodeURIComponent(interviewReportMatch[1]))
    return envelope({
      status: session.status === 'completed' ? 'completed' : session.status,
      error_code: null,
      report: session.status === 'completed' ? buildInterviewReport(session) : null,
    })
  }
  const interviewRetryMatch = /^\/interview-sessions\/([^/]+)\/report\/retry$/.exec(path)
  if (interviewRetryMatch && method === 'POST') {
    const session = requireInterviewSession(decodeURIComponent(interviewRetryMatch[1]))
    session.status = 'completed'
    return envelope({ status: 'completed', report_status: 'completed' })
  }
  const interviewPdfMatch = /^\/interview-sessions\/([^/]+)\/report\/pdf$/.exec(path)
  if (interviewPdfMatch && method === 'GET') {
    return envelope({
      file_id: 'file-demo-report',
      download_url: '#demo-report',
      expires_at: new Date(Date.now() + 3600_000).toISOString(),
    })
  }
  const interviewAbandonMatch = /^\/interview-sessions\/([^/]+)\/abandon$/.exec(path)
  if (interviewAbandonMatch && method === 'POST') {
    delete state.interviewSessions[decodeURIComponent(interviewAbandonMatch[1])]
    return ok()
  }

  throw new Error(`演示模式未实现的接口：${method} ${path}`)
}

export const demoAdapter: AxiosAdapter = async (config) => {
  const method = (config.method ?? 'get').toUpperCase()
  const rawUrl = `${config.baseURL ?? ''}${config.url ?? ''}`
  const path = rawUrl.replace(/^https?:\/\/[^/]+/, '').split('?')[0]
  const data = respond(method, path, config.params, parseBody(config.data))
  return {
    data,
    status: 200,
    statusText: 'OK',
    headers: {},
    config: config as InternalAxiosRequestConfig,
  } as AxiosResponse
}