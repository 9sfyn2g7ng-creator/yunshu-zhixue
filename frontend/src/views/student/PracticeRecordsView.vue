<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import SectionTabs from '@/components/common/SectionTabs.vue'
import PracticeHistoryPanel from '@/components/student/PracticeHistoryPanel.vue'
import type { PracticeMode } from '@/types/api/practice'

const router = useRouter()
const activeMode = ref<'all' | PracticeMode>('all')

const panelMode = computed<PracticeMode | 'all'>(() => activeMode.value)
</script>

<template>
  <div class="page records-page">
    <PageHeader title="刷题记录">
      <template #title>
        <SectionTabs section="practice" />
      </template>
      <template #actions>
        <el-button @click="router.push('/practice')">去刷题</el-button>
      </template>
    </PageHeader>

    <div class="mode-switch">
      <el-radio-group v-model="activeMode">
        <el-radio-button value="all">全部</el-radio-button>
        <el-radio-button value="stage">阶段自由练习</el-radio-button>
        <el-radio-button value="course">课程专项练习</el-radio-button>
        <el-radio-button value="exam">模拟考试</el-radio-button>
      </el-radio-group>
    </div>

    <PracticeHistoryPanel :mode="panelMode" :page-size="10" />
  </div>
</template>

<style scoped>
.records-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.mode-switch {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>