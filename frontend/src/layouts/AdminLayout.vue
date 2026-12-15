<script setup lang="ts">
import { computed } from 'vue'
import type { Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Collection,
  Cloudy,
  DataAnalysis,
  Document,
  HomeFilled,
  Setting,
  SwitchButton,
  User,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { studentAppUrl } from '@/config/app'
import { useLogoutConfirm } from '@/composables/useLogoutConfirm'
import { useAuthStore } from '@/stores/auth'
import { useSystemStore } from '@/stores/system'

interface MenuItem {
  path: string
  label: string
  icon: Component
  roles?: string[]
}

interface MenuGroup {
  label: string
  items: MenuItem[]
}

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const system = useSystemStore()
const { confirmLogout } = useLogoutConfirm()

const navGroups: MenuGroup[] = [
  {
    label: '运营',
    items: [
      {
        path: '/admin/dashboard',
        label: '数据看板',
        icon: DataAnalysis,
        roles: ['super_admin', 'content_operator'],
      },
      {
        path: '/admin/content',
        label: '内容管理',
        icon: Collection,
        roles: ['super_admin', 'content_operator'],
      },
      {
        path: '/admin/questions',
        label: '题库管理',
        icon: Document,
        roles: ['super_admin', 'content_operator'],
      },
      {
        path: '/admin/students',
        label: '学员管理',
        icon: User,
        roles: ['super_admin', 'customer_service'],
      },
    ],
  },
  {
    label: '系统',
    items: [{ path: '/admin/system', label: '系统管理', icon: Setting }],
  },
]

const activePath = computed(() => route.path)
const homePath = computed(() =>
  auth.admin?.role === 'customer_service' ? '/admin/students' : '/admin/dashboard',
)
const visibleNavGroups = computed(() =>
  navGroups
    .filter((group) => group.label !== '系统' || auth.admin?.role === 'super_admin')
    .map((group) => ({
      ...group,
      items: group.items.filter(
        (item) => !item.roles || (auth.admin?.role ? item.roles.includes(auth.admin.role) : false),
      ),
    }))
    .filter((group) => group.items.length > 0),
)
const pageTitle = computed(() => String(route.meta.title || '管理后台'))
const adminName = computed(() => auth.admin?.name || '管理员')
const userSubLabel = computed(() =>
  roleLabel.value === adminName.value ? auth.admin?.account || '后台账号' : roleLabel.value,
)
const roleLabel = computed(() => {
  const role = auth.admin?.role
  if (role === 'super_admin') return '超级管理员'
  if (role === 'content_operator') return '内容运营'
  if (role === 'customer_service') return '客服'
  return '管理后台'
})

function goStudent(): void {
  window.location.href = studentAppUrl
}

async function logout(): Promise<void> {
  if (!(await confirmLogout('admin'))) {
    return
  }
  await auth.logoutAdmin()
  ElMessage.success('已退出后台')
  await router.push('/admin/login')
}
</script>

<template>
  <el-container class="admin-layout">
    <a class="skip-link" href="#admin-main">跳到主要内容</a>
    <el-aside width="232px" class="admin-aside">
      <RouterLink :to="homePath" class="admin-brand">
        <span class="brand-mark" aria-hidden="true"><el-icon :size="34"><Cloudy /></el-icon></span>
        <span class="brand-copy">
          <strong>{{ system.platformName }}</strong>
          <small>管理后台</small>
        </span>
      </RouterLink>

      <el-menu :default-active="activePath" router class="admin-menu" aria-label="后台导航">
        <template v-for="group in visibleNavGroups" :key="group.label">
          <div class="admin-menu-group">{{ group.label }}</div>
          <el-menu-item
            v-for="item in group.items"
            :key="item.path"
            :index="item.path"
            :aria-current="activePath === item.path ? 'page' : undefined"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </el-menu-item>
        </template>
      </el-menu>

      <div class="admin-user-card">
        <el-avatar :size="34">{{ adminName.slice(0, 1) }}</el-avatar>
        <div class="admin-user-copy">
          <strong>{{ adminName }}</strong>
          <span>{{ userSubLabel }}</span>
        </div>
      </div>
    </el-aside>

    <el-container>
      <el-header class="admin-header">
        <div class="admin-breadcrumb">
          <span class="muted">管理后台</span>
          <span class="breadcrumb-sep">/</span>
          <strong>{{ pageTitle }}</strong>
        </div>

        <div class="admin-header-actions">
          <el-button text :icon="HomeFilled" @click="goStudent">返回学员端</el-button>
          <el-button text :icon="SwitchButton" @click="logout">退出登录</el-button>
          <el-tag effect="light" type="primary">{{ roleLabel }}</el-tag>
          <el-avatar :size="30">{{ adminName.slice(0, 1) }}</el-avatar>
        </div>
      </el-header>

      <el-main id="admin-main" class="admin-main" tabindex="-1">
        <RouterView v-slot="{ Component, route: viewRoute }">
          <Transition name="route-motion" mode="out-in">
            <component :is="Component" :key="viewRoute.path" />
          </Transition>
        </RouterView>
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.admin-layout {
  min-height: 100vh;
  background:
    radial-gradient(900px 360px at 18% -10%, rgba(38, 112, 204, 0.05), transparent 60%),
    var(--bg);
}

.admin-aside {
  display: flex;
  flex-direction: column;
  background: var(--navy);
  color: #fff;
}

.admin-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 72px;
  padding: 0 22px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.brand-mark {
  display: inline-grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--brand);
  box-shadow: 0 8px 20px rgba(42, 120, 214, 0.35);
  color: #fff;
  font-weight: 700;
}

.brand-copy {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.brand-copy strong {
  color: #fff;
  font-size: 14px;
  font-weight: 650;
  letter-spacing: 0.02em;
}

.brand-copy small {
  margin-top: 2px;
  color: rgba(255, 255, 255, 0.56);
  font-size: 10px;
  letter-spacing: 0.14em;
}

.admin-menu {
  flex: 1;
  padding: 10px;
  border-right: none;
  background: transparent;
  overflow-y: auto;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: rgba(255, 255, 255, 0.68);
  --el-menu-hover-bg-color: rgba(255, 255, 255, 0.06);
  --el-menu-hover-text-color: #fff;
  --el-menu-active-color: #fff;
}

.admin-menu-group {
  padding: 14px 12px 7px;
  color: rgba(255, 255, 255, 0.52);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 1.2px;
  text-transform: uppercase;
}

.admin-menu :deep(.el-menu-item) {
  position: relative;
  height: 44px;
  margin-bottom: 4px;
  border-radius: 9px;
  transition: color 220ms var(--ease-out), background-color 220ms var(--ease-out),
    transform 220ms var(--ease-out), box-shadow 220ms ease;
}

.admin-menu :deep(.el-menu-item:hover) {
  transform: translateX(2px);
}

.admin-menu :deep(.el-menu-item:not(.is-disabled):hover) {
  color: var(--el-menu-hover-text-color);
}

.admin-menu :deep(.el-menu-item::before) {
  content: '';
  position: absolute;
  left: 0;
  top: 9px;
  bottom: 9px;
  width: 3px;
  border-radius: 0 4px 4px 0;
  background: currentColor;
  transform: scaleY(0.35);
  opacity: 0;
  transition: transform 180ms var(--ease-out), opacity 180ms ease,
    background-color 220ms var(--ease-out);
}

.admin-menu :deep(.el-menu-item.is-active::before) {
  transform: scaleY(1);
  opacity: 1;
}

.admin-menu :deep(.el-menu-item .el-icon) {
  font-size: 17px;
  transition: color 220ms var(--ease-out), transform 240ms var(--ease-out);
}

.admin-menu :deep(.el-menu-item.is-active .el-icon) {
  transform: scale(1.08);
}

.admin-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, rgba(42, 120, 214, 0.95), rgba(42, 120, 214, 0.62));
  box-shadow: inset 0 0 0 1px rgba(120, 184, 255, 0.18);
  font-weight: 600;
}

.admin-menu :deep(.el-menu-item:focus-visible) {
  outline: 3px solid rgb(47 124 246 / 26%);
  outline-offset: 2px;
}

.admin-user-card {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 10px;
  padding: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.admin-user-copy {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.admin-user-copy strong {
  color: #fff;
  font-size: 12px;
  font-weight: 600;
}

.admin-user-copy span {
  margin-top: 2px;
  color: rgba(255, 255, 255, 0.56);
  font-size: 11px;
}

.admin-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  height: 72px;
  padding: 0 32px;
  background: var(--surface);
  border-bottom: 1px solid var(--line);
}

.admin-breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
}

.admin-breadcrumb strong {
  color: var(--ink);
  font-weight: 650;
}

.breadcrumb-sep {
  color: var(--line);
}

.admin-header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.admin-main {
  padding: 28px 32px 56px;
}

.admin-main :deep(.route-motion-enter-active),
.admin-main :deep(.route-motion-leave-active) {
  transition: opacity 240ms ease, transform 280ms cubic-bezier(0.2, 0.75, 0.25, 1),
    filter 240ms ease;
  transform-origin: top center;
}

.admin-main :deep(.route-motion-enter-from) {
  opacity: 0;
  transform: translateY(12px) scale(0.992);
  filter: blur(3px);
}

.admin-main :deep(.route-motion-leave-to) {
  opacity: 0;
  transform: translateY(-5px) scale(0.997);
  filter: blur(1px);
}

@media (prefers-reduced-motion: reduce) {
  .admin-menu :deep(.el-menu-item),
  .admin-menu :deep(.el-menu-item .el-icon),
  .admin-menu :deep(.el-menu-item::before),
  .admin-main :deep(.route-motion-enter-active),
  .admin-main :deep(.route-motion-leave-active) {
    transition: none;
  }

  .admin-menu :deep(.el-menu-item:hover) {
    transform: none;
  }
}
</style>
