<script setup lang="ts">
import { Notebook } from '@element-plus/icons-vue'

defineEmits<{
  open: []
}>()
</script>

<template>
  <button
    type="button"
    class="course-note-btn"
    aria-label="课程笔记"
    title="课程笔记"
    @click.stop.prevent="$emit('open')"
    @keydown.enter.stop.prevent="$emit('open')"
  >
    <el-icon :size="17"><Notebook /></el-icon>
  </button>
</template>

<style scoped>
.course-note-btn {
  position: absolute;
  top: 10px;
  right: 48px;
  z-index: 3;
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  padding: 0;
  border: 1px solid rgb(255 255 255 / 75%);
  border-radius: 10px;
  background: rgb(255 255 255 / 88%);
  color: var(--muted);
  cursor: pointer;
  box-shadow: 0 4px 12px rgb(15 43 70 / 12%);
  transition: color var(--motion-fast) var(--ease-out),
    background var(--motion-fast) var(--ease-out),
    transform var(--motion-fast) var(--ease-out);
}

.course-note-btn:hover {
  color: var(--brand);
  transform: translateY(-1px);
}
</style>