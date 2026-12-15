<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

type Section = 'learning' | 'practice' | 'wrong-book' | 'interview'

interface TabConfig {
  label: string
  to: string
  isActive: (path: string) => boolean
}

const props = defineProps<{ section: Section }>()
const route = useRoute()

const configs: Record<Section, TabConfig[]> = {
  learning: [
    {
      label: '学习路线',
      to: '/paths',
      isActive: (path) => path === '/paths' || path.startsWith('/paths/'),
    },
    {
      label: '我的学习',
      to: '/my-learning',
      isActive: (path) => path === '/my-learning',
    },
  ],
  practice: [
    {
      label: '刷题频道',
      to: '/practice',
      isActive: (path) =>
        path === '/practice' || path === '/practice/quiz' || path === '/practice/result',
    },
    {
      label: '刷题记录',
      to: '/practice/records',
      isActive: (path) => path === '/practice/records',
    },
  ],
  'wrong-book': [
    {
      label: '错题本',
      to: '/wrong-book',
      isActive: (path) => path === '/wrong-book',
    },
    {
      label: '重练记录',
      to: '/wrong-book/records',
      isActive: (path) => path === '/wrong-book/records',
    },
  ],
  interview: [
    {
      label: 'AI 面试',
      to: '/interview',
      isActive: (path) =>
        path === '/interview' ||
        path.startsWith('/interview/session') ||
        path.startsWith('/interview/report'),
    },
    {
      label: '面试记录',
      to: '/interview/records',
      isActive: (path) => path === '/interview/records',
    },
  ],
}

const tabs = computed(() =>
  configs[props.section].map((tab) => ({
    label: tab.label,
    to: tab.to,
    active: tab.isActive(route.path),
  })),
)
</script>

<template>
  <nav class="section-tabs" aria-label="模块切换">
    <RouterLink
      v-for="tab in tabs"
      :key="tab.to"
      :to="tab.to"
      class="section-tab"
      :class="{ active: tab.active }"
    >
      {{ tab.label }}
    </RouterLink>
  </nav>
</template>

<style scoped>
.section-tabs {
  display: flex;
  align-items: baseline;
  gap: 30px;
  flex-wrap: wrap;
}

.section-tab {
  padding: 2px 0;
  color: var(--ink-2);
  font-size: 27px;
  font-weight: 700;
  letter-spacing: -0.02em;
  line-height: 1.25;
  border: 0;
  background: transparent;
  transition: color var(--motion-fast) var(--ease-out);
}

.section-tab:hover {
  color: var(--ink);
}

.section-tab.active {
  color: var(--brand);
}

@media (max-width: 760px) {
  .section-tabs {
    gap: 18px;
  }

  .section-tab {
    font-size: 21px;
  }
}
</style>