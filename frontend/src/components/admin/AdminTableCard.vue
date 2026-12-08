<script setup lang="ts">
import type { AdminTableColumn } from '@/types/admin'

withDefaults(
  defineProps<{
    columns: AdminTableColumn[]
    emptyTitle?: string
    emptyDescription?: string
    footerText?: string
    rowCount?: number
  }>(),
  {
    emptyTitle: '暂无数据',
    emptyDescription: '接口接入后，这里展示业务列表。',
    footerText: '',
    rowCount: 0,
  },
)
</script>

<template>
  <section class="admin-table-card surface-card">
    <el-table :data="[]" class="admin-table" table-layout="fixed">
      <el-table-column
        v-for="column in columns"
        :key="column.prop"
        :prop="column.prop"
        :label="column.label"
        :min-width="column.minWidth"
        :width="column.width"
      />
      <template #empty>
        <el-empty :description="emptyTitle" :image-size="64">
          <p class="admin-empty-desc">{{ emptyDescription }}</p>
        </el-empty>
      </template>
    </el-table>

    <div class="admin-table-foot">
      <span>共 {{ rowCount }} 条{{ footerText ? ` · ${footerText}` : '' }}</span>
      <el-pagination small layout="prev, pager, next" :total="0" :disabled="true" />
    </div>
  </section>
</template>

<style scoped>
.admin-table-card {
  overflow: hidden;
}

.admin-table {
  --el-table-border-color: var(--line-2);
  --el-table-header-bg-color: var(--surface-2);
  --el-table-row-hover-bg-color: var(--surface-2);
}

.admin-empty-desc {
  max-width: 460px;
  margin-top: 2px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.7;
}

.admin-table-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 18px;
  border-top: 1px solid var(--line-2);
  background: var(--surface-2);
  color: var(--ink-3);
  font-size: 12px;
}
</style>