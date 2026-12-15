<script setup lang="ts">
defineProps<{
  title: string
}>()
</script>

<template>
  <header class="page-header">
    <div>
      <slot name="title">
        <h1 class="page-title">{{ title }}</h1>
      </slot>
    </div>
    <div v-if="$slots.actions" class="page-actions">
      <slot name="actions" />
    </div>
  </header>
</template>

<style scoped>
.page-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
</style>