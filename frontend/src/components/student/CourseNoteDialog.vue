<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Notebook } from '@element-plus/icons-vue'
import {
  deleteCourseNote,
  fetchCourseNote,
  saveCourseNote,
} from '@/api/studentHome'
import { describeApiError } from '@/types/api/common'
import type { StudentHomeCourse } from '@/types/api/home'

const props = defineProps<{
  modelValue: boolean
  course: StudentHomeCourse | null
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  saved: []
  deleted: []
}>()

const loading = ref(false)
const saving = ref(false)
const content = ref('')
const page = ref<number | undefined>(undefined)

watch(
  () => props.modelValue,
  async (visible) => {
    if (!visible || !props.course) return
    content.value = ''
    page.value = props.course.last_page ?? undefined
    loading.value = true
    try {
      const note = await fetchCourseNote(props.course.id)
      if (note) {
        content.value = note.content
        page.value = note.page ?? undefined
      }
    } catch (error) {
      ElMessage.error(describeApiError(error))
    } finally {
      loading.value = false
    }
  },
)

function close(): void {
  emit('update:modelValue', false)
}

async function save(): Promise<void> {
  if (!props.course) return
  if (!content.value.trim()) {
    ElMessage.warning('请先写点内容')
    return
  }
  saving.value = true
  try {
    await saveCourseNote(props.course.id, {
      content: content.value.trim(),
      ...(page.value ? { page: page.value } : {}),
    })
    ElMessage.success('笔记已保存')
    emit('saved')
    close()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    saving.value = false
  }
}

async function remove(): Promise<void> {
  if (!props.course) return
  try {
    await ElMessageBox.confirm('删除后不可恢复，确认删除这门课的笔记吗？', '删除笔记', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  saving.value = true
  try {
    await deleteCourseNote(props.course.id)
    ElMessage.success('笔记已删除')
    emit('deleted')
    close()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    width="560px"
    align-center
    class="course-note-dialog"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <template #header>
      <div class="note-head">
        <span class="note-icon"><el-icon :size="19"><Notebook /></el-icon></span>
        <div>
          <h3>课程笔记</h3>
          <p>{{ course?.name || '课程' }}</p>
        </div>
      </div>
    </template>

    <div v-loading="loading" class="note-body">
      <el-input
        v-model="content"
        type="textarea"
        :rows="9"
        maxlength="5000"
        show-word-limit
        placeholder="记录这门课的重点、疑问或自己的理解……"
      />
      <div class="note-meta">
        <span>关联观看集数</span>
        <el-input-number
          v-model="page"
          :min="1"
          :max="Math.max(1, course?.video_count || 1)"
          controls-position="right"
        />
        <span class="muted">可选，默认使用最近观看集数</span>
      </div>
    </div>

    <template #footer>
      <div class="note-footer">
        <el-button
          v-if="content"
          type="danger"
          plain
          :loading="saving"
          @click="remove"
        >
          删除笔记
        </el-button>
        <span class="note-spacer" />
        <el-button @click="close">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存笔记</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<style scoped>
.note-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-right: 24px;
}

.note-icon {
  display: grid;
  width: 40px;
  height: 40px;
  flex: none;
  place-items: center;
  border-radius: 11px;
  background: var(--brand-50);
  color: var(--brand);
}

.note-head h3 {
  color: var(--ink);
  font-size: 16px;
  font-weight: 700;
}

.note-head p {
  overflow: hidden;
  margin-top: 3px;
  color: var(--muted);
  font-size: 12px;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.note-body {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.note-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--ink-3);
  font-size: 12px;
}

.note-meta :deep(.el-input-number) {
  width: 112px;
}

.note-footer {
  display: flex;
  align-items: center;
  gap: 8px;
}

.note-spacer {
  flex: 1;
}
</style>