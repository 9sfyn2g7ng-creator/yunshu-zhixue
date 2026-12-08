<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { Download, Upload } from '@element-plus/icons-vue'
import { ElMessage, type UploadFile } from 'element-plus'
import { downloadCourseTemplate, importCourses } from '@/api/adminContent'
import { uploadFile } from '@/api/files'
import { describeApiError } from '@/types/api/common'
import type { ImportErrorRow, ImportResult } from '@/types/api/import'

const props = defineProps<{ modelValue: boolean }>()
const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'imported'): void
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value),
})

const file = ref<File | null>(null)
const fileList = ref<UploadFile[]>([])
const uploading = ref(false)
const templateLoading = ref(false)
const result = ref<ImportResult | null>(null)

function reset(): void {
  file.value = null
  fileList.value = []
  result.value = null
}

watch(
  () => props.modelValue,
  (open) => {
    if (open) reset()
  },
)

function onFileChange(uploadFileItem: UploadFile): void {
  const raw = uploadFileItem.raw
  if (!raw) return
  if (!raw.name.toLowerCase().endsWith('.xlsx')) {
    ElMessage.warning('只支持 .xlsx 文件')
    fileList.value = []
    file.value = null
    return
  }
  if (raw.size > 5 * 1024 * 1024) {
    ElMessage.warning('导入文件不能超过 5MB')
    fileList.value = []
    file.value = null
    return
  }
  file.value = raw
  fileList.value = [uploadFileItem]
  result.value = null
}

function onRemove(): void {
  file.value = null
  fileList.value = []
}

async function downloadTemplate(): Promise<void> {
  templateLoading.value = true
  try {
    const blob = await downloadCourseTemplate()
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = '课程导入模板.xlsx'
    link.click()
    setTimeout(() => URL.revokeObjectURL(url), 1000)
    ElMessage.success('模板已开始下载')
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    templateLoading.value = false
  }
}

async function startImport(): Promise<void> {
  if (!file.value) {
    ElMessage.warning('请先选择 .xlsx 文件')
    return
  }
  uploading.value = true
  try {
    const asset = await uploadFile('import_file', file.value)
    const imported = await importCourses(asset.id)
    result.value = imported
    if (imported.batch.status === 'failed') {
      ElMessage.error(imported.batch.message)
    } else if (imported.batch.status === 'partial') {
      ElMessage.warning(imported.batch.message)
    } else {
      ElMessage.success(imported.batch.message)
    }
    if (imported.batch.success_rows > 0) {
      emit('imported')
    }
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    uploading.value = false
  }
}

function statusLabel(status: string): string {
  if (status === 'succeeded') return '导入完成'
  if (status === 'partial') return '部分成功'
  if (status === 'failed') return '导入失败'
  return status || '—'
}

function statusTag(status: string): 'success' | 'warning' | 'danger' | 'info' {
  if (status === 'succeeded') return 'success'
  if (status === 'partial') return 'warning'
  if (status === 'failed') return 'danger'
  return 'info'
}

function errorText(row: ImportErrorRow): string {
  return row.errors.map((item) => `${item.field}：${item.message}`).join('；')
}
</script>

<template>
  <el-dialog
    v-model="visible"
    title="Excel 导入 · 课程"
    width="720px"
    :close-on-click-modal="false"
    @closed="reset"
  >
    <div class="import-toolbar">
      <el-button :icon="Download" :loading="templateLoading" @click="downloadTemplate">
        下载课程模板
      </el-button>
      <span class="muted">单次最多 500 行，文件 ≤5MB；导入只产生草稿。</span>
    </div>

    <el-upload
      drag
      :auto-upload="false"
      :limit="1"
      accept=".xlsx"
      :file-list="fileList"
      :on-change="onFileChange"
      :on-remove="onRemove"
    >
      <div class="import-drop">
        <el-icon :size="28"><Upload /></el-icon>
        <p>将 .xlsx 文件拖到此处，或点击选择文件</p>
      </div>
    </el-upload>

    <div class="import-actions">
      <el-button type="primary" :loading="uploading" @click="startImport">开始导入</el-button>
    </div>

    <template v-if="result">
      <div class="import-result">
        <div class="import-result-head">
          <el-tag :type="statusTag(result.batch.status)" effect="light">
            {{ statusLabel(result.batch.status) }}
          </el-tag>
          <strong>{{ result.batch.message }}</strong>
        </div>
        <div class="import-counts">
          <span>总行数 <b>{{ result.batch.total_rows }}</b></span>
          <span>成功 <b>{{ result.batch.success_rows }}</b></span>
          <span>失败 <b>{{ result.batch.error_rows }}</b></span>
        </div>
        <el-button
          v-if="result.batch.error_report_url"
          link
          type="primary"
          tag="a"
          :href="result.batch.error_report_url"
          target="_blank"
          rel="noopener"
        >
          下载错误报告
        </el-button>
      </div>

      <el-table
        v-if="result.errors.length"
        :data="result.errors.slice(0, 20)"
        size="small"
        class="import-error-table"
      >
        <el-table-column label="行号" width="70">
          <template #default="{ row }">{{ row.row_no }}</template>
        </el-table-column>
        <el-table-column label="错误" min-width="420">
          <template #default="{ row }">{{ errorText(row) }}</template>
        </el-table-column>
      </el-table>
      <p v-if="result.errors.length > 20" class="muted import-more">
        仅展示前 20 条错误，完整明细请下载错误报告。
      </p>
    </template>

    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.import-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
  font-size: 12px;
}

.import-drop {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  color: var(--muted);
  font-size: 12px;
}

.import-drop p {
  margin: 0;
}

.import-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.import-result {
  margin-top: 16px;
  padding: 14px 16px;
  border: 1px solid var(--line-2);
  border-radius: var(--radius-sm);
  background: var(--surface-2);
}

.import-result-head {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
}

.import-counts {
  display: flex;
  gap: 18px;
  margin-top: 10px;
  color: var(--ink-3);
  font-size: 12px;
}

.import-counts b {
  color: var(--ink);
}

.import-error-table {
  margin-top: 12px;
}

.import-more {
  margin-top: 8px;
  font-size: 12px;
}
</style>