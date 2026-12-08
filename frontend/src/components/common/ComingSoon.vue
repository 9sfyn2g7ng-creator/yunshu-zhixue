<script setup lang="ts">
import { Tools } from '@element-plus/icons-vue'

defineProps<{
  title: string
  description?: string
  hint?: string
}>()
</script>

<template>
  <section class="coming-soon surface-card">
    <div class="coming-icon">
      <el-icon :size="34"><Tools /></el-icon>
    </div>
    <h2>{{ title }}</h2>
    <p v-if="description" class="description">{{ description }}</p>
    <p class="hint">{{ hint || '基础工程已就绪，业务功能将在后续迭代按模块接入。' }}</p>
    <slot />
  </section>
</template>

<style scoped>
.coming-soon {
  display: flex;
  min-height: 380px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  padding: 56px 32px;
  text-align: center;
}

.coming-icon {
  display: grid;
  place-items: center;
  width: 72px;
  height: 72px;
  border-radius: 20px;
  color: var(--brand);
  background: var(--brand-50);
  border: 1px solid var(--brand-100);
}

h2 {
  font-size: 20px;
  font-weight: 650;
}

.description {
  max-width: 520px;
  color: var(--ink-2);
  font-size: 14px;
  line-height: 1.8;
}

.hint {
  max-width: 520px;
  color: var(--muted);
  font-size: 13px;
}
</style>