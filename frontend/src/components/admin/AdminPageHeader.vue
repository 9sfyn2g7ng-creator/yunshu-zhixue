<script setup lang="ts">
defineProps<{
  title: string
}>()
</script>

<template>
  <header class="admin-page-head">
    <div class="admin-page-heading">
      <h1 class="admin-page-title">{{ title }}</h1>
    </div>
    <div v-if="$slots.actions" class="admin-page-actions">
      <slot name="actions" />
    </div>
  </header>
</template>

<style scoped>
.admin-page-head {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 20px;
}

.admin-page-heading {
  min-width: 0;
}

.admin-page-title {
  font-size: 24px;
  font-weight: 750;
  letter-spacing: -0.02em;
  color: var(--ink);
}

.admin-page-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

@media (max-width: 900px) {
  .admin-page-head {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>