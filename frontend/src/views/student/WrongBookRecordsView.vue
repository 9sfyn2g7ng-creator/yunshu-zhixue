<script setup lang="ts">
import { useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import SectionTabs from '@/components/common/SectionTabs.vue'
import PracticeHistoryPanel from '@/components/student/PracticeHistoryPanel.vue'

const router = useRouter()
</script>

<template>
  <div class="page records-page">
    <PageHeader title="重练记录">
      <template #title>
        <SectionTabs section="wrong-book" />
      </template>
      <template #actions>
        <el-button @click="router.push('/wrong-book')">返回错题本</el-button>
      </template>
    </PageHeader>

    <PracticeHistoryPanel mode="wrong" :page-size="10" />
  </div>
</template>

<style scoped>
.records-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
</style>