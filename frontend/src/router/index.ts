import type { RouteRecordRaw } from 'vue-router'
import { createRouter, createWebHistory } from 'vue-router'
import { APP_SCOPE } from '@/config/app'
import { studentRoutes } from './student'
import { adminRoutes } from './admin'

const notFound: RouteRecordRaw = {
  path: '/:pathMatch(.*)*',
  name: 'not-found',
  component: () => import('@/views/NotFoundView.vue'),
  meta: { public: true, title: '页面不存在' },
}

const routes: RouteRecordRaw[] =
  APP_SCOPE === 'admin'
    ? [{ path: '/', redirect: '/admin/dashboard' }, ...adminRoutes, notFound]
    : [...studentRoutes, notFound]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior() {
    return { top: 0 }
  },
})

export default router