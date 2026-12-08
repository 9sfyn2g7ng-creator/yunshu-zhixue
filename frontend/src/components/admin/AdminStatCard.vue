<script setup lang="ts">
withDefaults(
  defineProps<{
    label: string
    value?: string
    hint?: string
    tone?: 'brand' | 'aqua' | 'red' | 'violet' | 'accent'
  }>(),
  {
    value: '—',
    hint: '待业务接入',
    tone: 'brand',
  },
)
</script>

<template>
  <div class="admin-stat-card surface-card" :class="`tone-${tone}`">
    <div class="admin-stat-label">{{ label }}</div>
    <div v-if="value === '—'" class="admin-stat-skeleton" aria-hidden="true" />
    <div v-else class="admin-stat-value">{{ value }}</div>
    <div class="admin-stat-hint">{{ hint }}</div>
  </div>
</template>

<style scoped>
.admin-stat-card {
  padding: 18px 20px 16px;
  border-top: 3px solid var(--brand);
}

.tone-aqua {
  border-top-color: var(--aqua);
}

.tone-red {
  border-top-color: var(--red);
}

.tone-violet {
  border-top-color: var(--violet);
}

.tone-accent {
  border-top-color: var(--accent);
}

.admin-stat-label {
  color: var(--ink-3);
  font-size: 13px;
}

.admin-stat-value {
  margin-top: 10px;
  color: var(--ink);
  font-size: 28px;
  font-weight: 750;
  letter-spacing: -0.02em;
}

.admin-stat-skeleton {
  width: 64%;
  height: 24px;
  margin-top: 12px;
  border-radius: 6px;
  background: linear-gradient(90deg, var(--line-2), var(--surface-2), var(--line-2));
}

.admin-stat-hint {
  margin-top: 6px;
  color: var(--muted);
  font-size: 12px;
}
</style>