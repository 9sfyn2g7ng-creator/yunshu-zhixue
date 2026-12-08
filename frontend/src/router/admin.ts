import type { RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

function adminHome(role?: string): string {
  return role === 'customer_service' ? '/admin/students' : '/admin/dashboard'
}

export const adminRoutes: RouteRecordRaw[] = [
  {
    path: '/admin/login',
    name: 'admin-login',
    component: () => import('@/views/admin/AdminLoginView.vue'),
    meta: { public: true, title: '后台登录' },
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { scope: 'admin' },
    redirect: () => adminHome(useAuthStore().admin?.role),
    children: [
      {
        path: 'dashboard',
        name: 'admin-dashboard',
        component: () => import('@/views/admin/DashboardView.vue'),
        meta: { title: '数据看板', roles: ['super_admin', 'content_operator'] },
      },
      {
        path: 'content',
        name: 'admin-content',
        component: () => import('@/views/admin/ContentView.vue'),
        meta: { title: '内容管理', roles: ['super_admin', 'content_operator'] },
      },
      {
        path: 'questions',
        name: 'admin-questions',
        component: () => import('@/views/admin/QuestionsView.vue'),
        meta: { title: '题库管理', roles: ['super_admin', 'content_operator'] },
      },
      {
        path: 'students',
        name: 'admin-students',
        component: () => import('@/views/admin/StudentsView.vue'),
        meta: { title: '学员管理', roles: ['super_admin', 'customer_service'] },
      },
      {
        path: 'system',
        name: 'admin-system',
        component: () => import('@/views/admin/SystemView.vue'),
        meta: { title: '系统管理', superAdminOnly: true },
      },
    ],
  },
]