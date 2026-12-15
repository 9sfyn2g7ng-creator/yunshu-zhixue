<script setup lang="ts">
import { ref } from 'vue'
import { Star, StarFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { addCourseFavorite, removeCourseFavorite } from '@/api/studentHome'
import { describeApiError } from '@/types/api/common'

const props = defineProps<{
  courseId: string
  modelValue: boolean
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
}>()

const saving = ref(false)

async function toggle(): Promise<void> {
  if (saving.value) return
  saving.value = true
  try {
    if (props.modelValue) {
      await removeCourseFavorite(props.courseId)
      emit('update:modelValue', false)
      ElMessage.success('已取消收藏')
    } else {
      await addCourseFavorite(props.courseId)
      emit('update:modelValue', true)
      ElMessage.success('已收藏')
    }
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <button
    type="button"
    class="course-favorite"
    :class="{ active: modelValue }"
    :aria-label="modelValue ? '取消收藏' : '收藏课程'"
    :disabled="saving"
    @click.stop.prevent="toggle"
    @keydown.enter.stop.prevent="toggle"
  >
    <el-icon :size="17">
      <StarFilled v-if="modelValue" />
      <Star v-else />
    </el-icon>
  </button>
</template>

<style scoped>
.course-favorite {
  position: absolute;
  top: 10px;
  right: 10px;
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

.course-favorite:hover {
  color: var(--brand);
  transform: translateY(-1px);
}

.course-favorite.active {
  color: var(--brand);
}

.course-favorite:disabled {
  opacity: 0.65;
  cursor: default;
}
</style>