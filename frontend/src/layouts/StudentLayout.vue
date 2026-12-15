<script setup lang="ts">
import { computed, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowDown,
  ChatDotRound,
  Cloudy,
  Collection,
  Compass,
  EditPen,
  HomeFilled,
  InfoFilled,
  SwitchButton,
  User,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useLogoutConfirm } from '@/composables/useLogoutConfirm'
import { useAuthStore } from '@/stores/auth'
import { useSystemStore } from '@/stores/system'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const system = useSystemStore()
const { confirmLogout } = useLogoutConfirm()

interface NavItem {
  label: string
  to: string
  icon: Component
  match?: (path: string) => boolean
}

const navItems: NavItem[] = [
  { label: '首页', to: '/', icon: HomeFilled },
  {
    label: '学习',
    to: '/paths',
    icon: Compass,
    match: (path) => path.startsWith('/paths') || path.startsWith('/my-learning'),
  },
  { label: '刷题', to: '/practice', icon: EditPen },
  { label: '错题本', to: '/wrong-book', icon: Collection },
  { label: 'AI 面试', to: '/interview', icon: ChatDotRound },
]

const initial = computed(() => auth.student?.nickname?.slice(0, 1) || '学')

function isActive(item: NavItem): boolean {
  if (item.match) {
    return item.match(route.path)
  }
  if (item.to === '/') {
    return route.path === '/'
  }
  return route.path.startsWith(item.to)
}

async function onCommand(command: string): Promise<void> {
  if (command === 'profile') {
    await router.push('/profile')
    return
  }
  if (command === 'logout') {
    if (!(await confirmLogout('student'))) {
      return
    }
    await auth.logoutStudent()
    ElMessage.success('已退出登录')
    await router.push('/login')
  }
}
</script>

<template>
  <div class="student-shell">
    <a class="skip-link" href="#student-main">跳到主要内容</a>
    <div class="student-workspace">
    <aside class="student-sidebar">
        <RouterLink to="/" class="brand">
          <span class="brand-mark" aria-hidden="true"><el-icon :size="25"><Cloudy /></el-icon></span>
          <span class="brand-name">{{ system.platformName }}</span>
        </RouterLink>

        <nav class="main-nav" aria-label="主导航">
          <RouterLink
            v-for="item in navItems"
            :key="item.to"
            :to="item.to"
            class="nav-link"
            :class="{ active: isActive(item) }"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </RouterLink>
        </nav>

        <div class="sidebar-footer">
          <RouterLink to="/about" class="sidebar-about">
            <el-icon><InfoFilled /></el-icon>
            <span>关于我们</span>
          </RouterLink>
          <span class="sidebar-version">v1.0.0</span>
        </div>
        </aside>
    <div class="student-content">
    <header class="student-header">
      <div class="header-inner">
        <span class="header-context">
          学习空间 <span> / </span>
          {{ route.name === 'student-home' ? '总览' : String(route.meta.title || '学习') }}
        </span>
        <div class="header-actions">
          <el-dropdown v-if="auth.isStudentAuthenticated" trigger="click" @command="onCommand">
            <span class="user-chip">
              <el-avatar :size="30" :src="auth.student?.avatar_url || undefined" :alt="auth.student?.nickname || '学员头像'">{{ initial }}</el-avatar>
              <span class="user-name">{{ auth.student?.nickname || '学员' }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown><el-dropdown-menu><el-dropdown-item command="profile" :icon="User">个人中心</el-dropdown-item><el-dropdown-item command="logout" :icon="SwitchButton" divided>退出登录</el-dropdown-item></el-dropdown-menu></template>
          </el-dropdown>
          <el-button v-else type="primary" @click="router.push('/login')">登录 / 注册</el-button>
        </div>
      </div>
    </header>
    <main id="student-main" class="student-main" tabindex="-1">
      <RouterView v-slot="{ Component, route: viewRoute }">
        <Transition name="route-motion" mode="out-in">
          <component :is="Component" :key="viewRoute.path" />
        </Transition>
      </RouterView>
    </main>

    <footer class="student-footer">
      <span>{{ system.platformName }} · 方向式学习、刷题与 AI 面试</span>
      <span class="footer-dot">·</span>
      <span>仅支持 PC Web</span>
    </footer>
    </div>
    </div>
  </div>
</template>

<style scoped>
.student-shell {
  min-height: 100vh;
  background: var(--bg);
}

.student-workspace { min-height: 100vh; display: grid; grid-template-columns: 236px minmax(0, 1fr); }
.student-sidebar { position: sticky; top: 0; display: flex; flex-direction: column; gap: 32px; height: 100vh; padding: 26px 16px; background: linear-gradient(180deg, #ffffff 0%, #fbf9ff 100%); border-right: 1px solid var(--line); }
.student-sidebar .brand { padding: 0 10px; font-size: 18px; }
.student-sidebar .brand-mark { width: 34px; height: 34px; color: #fff; border-radius: 11px; background: var(--brand); }
.student-sidebar .main-nav { flex: initial; flex-direction: column; align-items: stretch; gap: 5px; }
.student-sidebar .nav-link { position: relative; display: flex; align-items: center; gap: 11px; min-height: 44px; padding: 10px 12px; color: var(--ink-2); font-size: 15px; font-weight: 500; letter-spacing: 0.01em; line-height: 1.4; transition: color 220ms var(--ease-out), background-color 220ms var(--ease-out), transform 220ms var(--ease-out), box-shadow 220ms ease; }
.student-sidebar .nav-link:hover { transform: translateX(2px); }
.student-sidebar .nav-link::before { content: ''; position: absolute; left: 0; top: 9px; bottom: 9px; width: 3px; border-radius: 0 4px 4px 0; background: var(--brand); transform: scaleY(.35); opacity: 0; transition: transform 180ms var(--ease-out), opacity 180ms ease; }
.student-sidebar .nav-link :deep(.el-icon) { color: var(--muted); font-size: 17px; transition: color 220ms var(--ease-out), transform 240ms var(--ease-out); }
.student-sidebar .nav-link:hover :deep(.el-icon) { color: var(--brand-700); }
.student-sidebar .nav-link.active { color: var(--brand-700); background: var(--brand-50); box-shadow: inset 0 0 0 1px rgb(47 124 246 / 5%); font-weight: 600; }
.student-sidebar .nav-link.active::before { transform: scaleY(1); opacity: 1; }
.student-sidebar .nav-link.active :deep(.el-icon) { color: var(--brand-700); transform: scale(1.08); }
.student-sidebar .nav-link:focus-visible { outline: 3px solid rgb(47 124 246 / 26%); outline-offset: 2px; }
.sidebar-footer { display: flex; flex-direction: column; gap: 6px; margin-top: auto; padding: 14px 12px 2px; border-top: 1px solid var(--line-2); }
.sidebar-about { display: inline-flex; align-items: center; gap: 8px; color: var(--ink-3); font-size: 13px; }
.sidebar-about:hover { color: var(--brand-700); }
.sidebar-about { transition: color 160ms ease; }
.sidebar-version { padding-left: 22px; color: var(--muted); font-size: 11px; }
.student-content { min-width: 0; display: flex; flex-direction: column; }
.student-content > .student-header .header-actions { margin-left: auto; }

.student-header {
  position: sticky; top: 0; z-index: 20; background: rgb(255 255 255 / 94%); border-bottom: 1px solid var(--line); backdrop-filter: blur(14px);
}

.header-inner {
  max-width: 1600px;
  height: 68px;
  margin: 0 auto;
  padding: 0 40px;
  display: flex;
  align-items: center;
  gap: 24px;
}
.header-context { color: var(--ink-2); font-size: 13px; }
.header-context span { margin: 0 8px; color: var(--muted); }

.brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: var(--ink);
  font-weight: 700;
  font-size: 22px;
  letter-spacing: -0.01em;
}

.brand-mark {
  display: inline-grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border-radius: 9px;
  color: var(--brand);
  background: transparent;
  transition: transform var(--motion-base) var(--ease-out), box-shadow var(--motion-base) var(--ease-out);
}

.brand:hover .brand-mark {
  transform: rotate(-6deg) scale(1.06);
  filter: drop-shadow(0 0 8px rgb(47 124 246 / 28%));
}

.main-nav {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
}

.nav-link {
  padding: 10px 20px;
  border-radius: 9px;
  color: var(--student-nav-text, #dbe3fb);
  font-size: 15px;
  font-weight: 500;
  transition: background var(--motion-fast) var(--ease-out),
    color var(--motion-fast) var(--ease-out);
}

.nav-link:hover {
  background: var(--student-nav-hover, #eaf4ff);
  color: var(--brand-700);
}

.nav-link.active {
  color: #fff;
  background: var(--student-nav-active, #2f7cf6);
  box-shadow: 0 8px 20px rgb(47 124 246 / 22%);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 14px;
}

.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 5px 10px 5px 6px;
  border-radius: 999px;
  border: 1px solid var(--line);
  background: var(--surface);
  cursor: pointer;
  color: var(--ink-2);
  font-size: 14px;
  transition: border-color var(--motion-fast) var(--ease-out),
    background var(--motion-fast) var(--ease-out);
}

.user-chip:hover {
  border-color: var(--brand-100);
  background: var(--brand-50);
}

@media (prefers-reduced-motion: reduce) {
  .student-sidebar .nav-link,
  .student-sidebar .nav-link::before,
  .student-sidebar .nav-link :deep(.el-icon),
  .student-main :deep(.route-motion-enter-active),
  .student-main :deep(.route-motion-leave-active),
  .sidebar-about { transition: none; }
  .student-sidebar .nav-link:hover { transform: none; }
}

.user-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.student-main {
  flex: 1;
}

.student-main :deep(.route-motion-enter-active),
.student-main :deep(.route-motion-leave-active) {
  transition: opacity 240ms ease, transform 280ms cubic-bezier(.2, .75, .25, 1), filter 240ms ease;
  transform-origin: top center;
}
.student-main :deep(.route-motion-enter-from) { opacity: 0; transform: translateY(12px) scale(.992); filter: blur(3px); }
.student-main :deep(.route-motion-leave-to) { opacity: 0; transform: translateY(-5px) scale(.997); filter: blur(1px); }

.student-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  height: 54px;
  color: var(--muted);
  font-size: 12px;
  border-top: 1px solid var(--line-2);
  background: transparent;
}

.footer-dot {
  opacity: 0.6;
}

@media (max-width: 1080px) {
  .student-workspace { grid-template-columns: 200px minmax(0, 1fr); }
  .header-inner {
    padding: 0 20px;
    gap: 20px;
  }

  .brand-name {
    display: none;
  }

  .nav-link {
    padding: 8px 10px;
  }
}

@media (max-width: 680px) {
  .student-workspace { display: flex; flex-direction: column; }
  .student-sidebar { position: static; width: 100%; height: auto; gap: 10px; padding: 10px 14px 6px; border-right: 0; border-bottom: 1px solid var(--line); }
  .student-sidebar .brand { display: none; }
  .student-sidebar .main-nav { flex-direction: row; width: 100%; overflow-x: auto; }
  .sidebar-footer { display: none; }
  .header-inner {
    height: auto;
    min-height: 64px;
    flex-wrap: wrap;
    gap: 8px 14px;
    padding: 10px 16px;
  }

  .brand-name {
    display: inline;
    font-size: 15px;
  }

  .student-content > .student-header .header-inner {
    height: 56px;
    min-height: 56px;
    flex-wrap: nowrap;
    padding: 0 14px;
  }
  .student-content .main-nav {
    order: initial;
    width: auto;
    flex: 1;
    overflow-x: auto;
    padding-bottom: 2px;
    scrollbar-width: none;
  }

  .student-sidebar .main-nav::-webkit-scrollbar {
    display: none;
  }

  .student-sidebar .nav-link {
    flex: none;
    padding: 8px 11px;
    font-size: 13px;
  }

  .student-content .header-actions {
    margin-left: auto;
  }

  .student-footer {
    min-height: 56px;
    height: auto;
    flex-wrap: wrap;
    padding: 12px 16px;
    text-align: center;
  }
}
</style>
