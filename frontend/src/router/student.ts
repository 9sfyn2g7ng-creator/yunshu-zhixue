import type { RouteRecordRaw } from 'vue-router'

export const studentRoutes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'student-login',
    component: () => import('@/views/student/LoginView.vue'),
    meta: { public: true, title: '登录' },
  },
  {
    path: '/register',
    name: 'student-register',
    component: () => import('@/views/student/RegisterView.vue'),
    meta: { public: true, title: '注册' },
  },
  {
    path: '/forgot-password',
    name: 'student-forgot-password',
    component: () => import('@/views/student/ForgotPasswordView.vue'),
    meta: { public: true, title: '找回密码' },
  },
  {
    path: '/',
    component: () => import('@/layouts/StudentLayout.vue'),
    meta: { scope: 'student' },
    children: [
      {
        path: '',
        name: 'student-home',
        component: () => import('@/views/student/HomeView.vue'),
        meta: { title: '首页' },
      },
      {
        path: 'paths',
        name: 'student-paths',
        component: () => import('@/views/student/PathsView.vue'),
        meta: { title: '学习路线' },
      },
      {
        path: 'paths/:direction',
        name: 'student-direction',
        component: () => import('@/views/student/DirectionView.vue'),
        meta: { title: '方向详情' },
      },
      {
        path: 'my-learning',
        name: 'student-my-learning',
        component: () => import('@/views/student/MyLearningView.vue'),
        meta: { title: '我的学习' },
      },
      {
        path: 'practice',
        name: 'student-practice',
        component: () => import('@/views/student/PracticeView.vue'),
        meta: { title: '刷题' },
      },
      {
        path: 'practice/records',
        name: 'student-practice-records',
        component: () => import('@/views/student/PracticeRecordsView.vue'),
        meta: { title: '刷题记录' },
      },
      {
        path: 'practice/quiz',
        name: 'student-quiz',
        component: () => import('@/views/student/QuizView.vue'),
        meta: { title: '答题' },
      },
      {
        path: 'practice/result',
        name: 'student-result',
        component: () => import('@/views/student/ResultView.vue'),
        meta: { title: '练习结果' },
      },
      {
        path: 'wrong-book',
        name: 'student-wrong-book',
        component: () => import('@/views/student/WrongBookView.vue'),
        meta: { title: '错题本' },
      },
      {
        path: 'wrong-book/records',
        name: 'student-wrong-book-records',
        component: () => import('@/views/student/WrongBookRecordsView.vue'),
        meta: { title: '重练记录' },
      },
      {
        path: 'interview',
        name: 'student-interview',
        component: () => import('@/views/student/InterviewConfigView.vue'),
        meta: { title: 'AI 面试' },
      },
      {
        path: 'interview/records',
        name: 'student-interview-records',
        component: () => import('@/views/student/InterviewRecordsView.vue'),
        meta: { title: '面试记录' },
      },
      {
        path: 'interview/session',
        name: 'student-interview-session',
        component: () => import('@/views/student/InterviewSessionView.vue'),
        meta: { title: '面试进行中' },
      },
      {
        path: 'interview/report',
        name: 'student-interview-report',
        component: () => import('@/views/student/InterviewReportView.vue'),
        meta: { title: '面试报告' },
      },
      {
        path: 'profile',
        name: 'student-profile',
        component: () => import('@/views/student/ProfileView.vue'),
        meta: { title: '个人中心' },
      },
      {
        path: 'about',
        name: 'student-about',
        component: () => import('@/views/student/AboutView.vue'),
        meta: { title: '关于我们' },
      },
    ],
  },
]