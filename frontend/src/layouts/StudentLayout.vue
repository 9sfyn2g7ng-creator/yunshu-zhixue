<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowDown, SwitchButton, User, Cloudy } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useLogoutConfirm } from '@/composables/useLogoutConfirm'
import { useAuthStore } from '@/stores/auth'
import { useSystemStore } from '@/stores/system'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const system = useSystemStore()
const { confirmLogout } = useLogoutConfirm()

const navItems = [
  { label: '首页', to: '/' },
  { label: '学习路线', to: '/paths' },
  { label: '刷题', to: '/practice' },
  { label: '错题本', to: '/wrong-book' },
  { label: 'AI 面试', to: '/interview' },
]

const initial = computed(() => auth.student?.nickname?.slice(0, 1) || '学')

function isActive(path: string): boolean {
  if (path === '/') {
    return route.path === '/'
  }
  return route.path.startsWith(path)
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
    <header class="student-header">
      <div class="header-inner">
        <RouterLink to="/" class="brand">
          <span class="brand-mark" aria-hidden="true"><el-icon :size="36"><Cloudy /></el-icon></span>
          <span class="brand-name">{{ system.platformName }}</span>
        </RouterLink>

        <nav class="main-nav" aria-label="主导航">
          <RouterLink
            v-for="item in navItems"
            :key="item.to"
            :to="item.to"
            class="nav-link"
            :class="{ active: isActive(item.to) }"
          >
            {{ item.label }}
          </RouterLink>
        </nav>

        <div class="header-actions">
          <el-dropdown v-if="auth.isStudentAuthenticated" trigger="click" @command="onCommand">
            <span class="user-chip">
              <el-avatar
                :size="30"
                :src="auth.student?.avatar_url || undefined"
                :alt="auth.student?.nickname || '学员头像'"
              >
                {{ initial }}
              </el-avatar>
              <span class="user-name">{{ auth.student?.nickname || '学员' }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile" :icon="User">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout" :icon="SwitchButton" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>

          <el-button v-else type="primary" @click="router.push('/login')">登录 / 注册</el-button>
        </div>
      </div>
    </header>

    <main id="student-main" class="student-main" tabindex="-1">
      <RouterView />
    </main>

    <footer class="student-footer">
      <span>{{ system.platformName }} · 方向式学习、刷题与 AI 面试</span>
      <span class="footer-dot">·</span>
      <span>仅支持 PC Web</span>
    </footer>
  </div>
</template>

<style scoped>
.student-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--bg);
}

.student-header {
  position: sticky;
  top: 0;
  z-index: 20;
  background: var(--student-header-bg, #10182e);
  border-bottom: 1px solid var(--student-header-border, #3d4265);
  backdrop-filter: blur(18px) saturate(150%);
}

.header-inner {
  max-width: 1440px;
  height: 76px;
  margin: 0 auto;
  padding: 0 40px;
  display: flex;
  align-items: center;
  gap: 40px;
}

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
  filter: drop-shadow(0 0 8px rgb(177 146 255 / 35%));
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
  background: var(--student-nav-hover, #2b3450);
  color: #fff;
}

.nav-link.active {
  color: #fff;
  background: var(--student-nav-active, #6350a7);
  box-shadow: inset 0 0 0 1px #ab8aef, 0 0 24px rgb(152 113 255 / 18%);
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

.user-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.student-main {
  flex: 1;
}

.student-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  height: 64px;
  color: var(--muted);
  font-size: 12px;
  border-top: 1px solid var(--line-2);
  background: var(--student-footer-bg, #10182e);
  backdrop-filter: blur(12px);
}

.footer-dot {
  opacity: 0.6;
}

@media (max-width: 1080px) {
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

  .main-nav {
    order: 3;
    width: 100%;
    flex: none;
    overflow-x: auto;
    padding-bottom: 2px;
    scrollbar-width: none;
  }

  .main-nav::-webkit-scrollbar {
    display: none;
  }

  .nav-link {
    flex: none;
    padding: 8px 11px;
    font-size: 13px;
  }

  .header-actions {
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
