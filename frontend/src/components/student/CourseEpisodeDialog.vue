<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { VideoPlay } from '@element-plus/icons-vue'
import type { StudentHomeCourse } from '@/types/api/home'

const props = defineProps<{
  modelValue: boolean
  course: StudentHomeCourse | null
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  confirm: [page: number]
}>()

const page = ref(1)
const maxPage = computed(() => Math.max(1, props.course?.video_count ?? 1))

watch(
  () => props.modelValue,
  (visible) => {
    if (!visible) return
    const saved = props.course?.last_page
    page.value = saved && saved >= 1 && saved <= maxPage.value ? saved : 1
  },
  { immediate: true },
)

function close(): void {
  emit('update:modelValue', false)
}

function onVisibleChange(visible: boolean): void {
  emit('update:modelValue', visible)
}

function confirm(): void {
  const value = Math.min(Math.max(1, Math.trunc(page.value || 1)), maxPage.value)
  emit('confirm', value)
}
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    width="460px"
    align-center
    class="episode-dialog"
    @update:model-value="onVisibleChange"
  >
    <template #header>
      <div class="episode-head">
        <span class="episode-head-icon">
          <el-icon :size="20"><VideoPlay /></el-icon>
        </span>
        <div class="episode-head-copy">
          <h3>从哪一集继续？</h3>
          <p>{{ course?.name || '课程' }}</p>
        </div>
      </div>
    </template>

    <div class="episode-body">
      <div class="episode-field">
        <span class="episode-field-label">上次看到</span>
        <el-input-number
          v-model="page"
          :min="1"
          :max="maxPage"
          size="large"
          controls-position="right"
        />
        <span class="episode-field-label">集</span>
      </div>
      <p class="episode-total">共 {{ maxPage }} P</p>
      <p class="episode-tip">
        B 站为外部播放，平台无法读取实际观看进度。记录后下次会直接从该集打开，之后也可以随时调整。
      </p>
    </div>

    <template #footer>
      <div class="episode-footer">
        <el-button @click="close">取消</el-button>
        <el-button type="primary" :icon="VideoPlay" @click="confirm">
          从第 {{ page || 1 }} 集继续
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<style scoped>
.episode-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-right: 24px;
}

.episode-head-icon {
  display: grid;
  width: 42px;
  height: 42px;
  flex: none;
  place-items: center;
  border-radius: 12px;
  background: var(--brand-50);
  color: var(--brand);
}

.episode-head-copy {
  min-width: 0;
}

.episode-head-copy h3 {
  color: var(--ink);
  font-size: 16px;
  font-weight: 750;
}

.episode-head-copy p {
  overflow: hidden;
  margin-top: 3px;
  color: var(--muted);
  font-size: 12px;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.episode-body {
  padding: 4px 0 2px;
}

.episode-field {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 18px 20px;
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  background: var(--surface-2);
}

.episode-field :deep(.el-input-number) {
  width: 138px;
}

.episode-field-label {
  color: var(--ink-2);
  font-size: 14px;
  font-weight: 600;
}

.episode-total {
  margin-top: 8px;
  color: var(--muted);
  font-size: 12px;
  text-align: right;
}

.episode-tip {
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 10px;
  background: var(--brand-50);
  color: var(--ink-3);
  font-size: 12px;
  line-height: 1.7;
}

.episode-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>