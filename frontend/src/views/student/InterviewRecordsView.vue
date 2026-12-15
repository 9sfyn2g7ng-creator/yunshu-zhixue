<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import SectionTabs from '@/components/common/SectionTabs.vue'
import { fetchInterviewSessions } from '@/api/studentInterview'
import { describeApiError } from '@/types/api/common'
import type { InterviewSessionSummary } from '@/types/api/interview'
import {
  difficultyLabel,
  formatScore,
  interviewStatusLabel,
  statusTagType,
} from '@/utils/interview'
import { formatDateTime } from '@/utils/practice'

const router = useRouter()

const history = ref<InterviewSessionSummary[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)

async function loadHistory(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchInterviewSessions({
      page: page.value,
      page_size: 10,
    })
    history.value = result.items
    total.value = result.meta.total
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    loading.value = false
  }
}

function openSession(row: InterviewSessionSummary): void {
  if (row.status === 'in_progress') {
    void router.push({ path: '/interview/session', query: { session_id: row.id } })
    return
  }
  void router.push({ path: '/interview/report', query: { session_id: row.id } })
}

onMounted(loadHistory)
</script>

<template>
  <div class="page records-page">
    <PageHeader title="面试记录">
      <template #title>
        <SectionTabs section="interview" />
      </template>
      <template #actions>
        <el-button type="primary" @click="router.push('/interview')">开始面试</el-button>
      </template>
    </PageHeader>

    <section class="history-card surface-card">
      <div class="history-head">
        <div>
          <h2>全部面试</h2>
          <p>进行中的面试可继续；已完成的面试可查看报告。</p>
        </div>
        <span class="muted">共 {{ total }} 场</span>
      </div>

      <el-table v-loading="loading" :data="history" empty-text="还没有面试记录">
        <el-table-column label="方向 / 难度" min-width="200">
          <template #default="{ row }">
            <div class="history-title">
              <strong>{{ row.direction_name }}</strong>
              <span class="muted">{{ difficultyLabel(row.difficulty) }} · {{ row.position }} · {{ row.round }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTagType(row.status)">
              {{ interviewStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="总分" width="100">
          <template #default="{ row }">
            {{ row.status === 'completed' ? formatScore(row.total_score) : '—' }}
          </template>
        </el-table-column>
        <el-table-column label="时间" width="180">
          <template #default="{ row }">
            {{ formatDateTime(row.submitted_at || row.created_at) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'in_progress'"
              type="primary"
              link
              @click="openSession(row)"
            >
              继续面试
            </el-button>
            <el-button
              v-else-if="row.status !== 'expired'"
              type="primary"
              link
              @click="openSession(row)"
            >
              查看报告
            </el-button>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="total > 10" class="history-pager">
        <el-pagination
          v-model:current-page="page"
          :page-size="10"
          :total="total"
          layout="prev, pager, next"
          @current-change="loadHistory"
        />
      </div>
    </section>
  </div>
</template>

<style scoped>
.records-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.history-card {
  padding: 24px 28px;
}

.history-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 18px;
}

.history-head h2 {
  font-size: 17px;
  font-weight: 650;
}

.history-head p {
  margin-top: 5px;
  font-size: 13px;
  color: var(--ink-3);
}

.history-title {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.history-title span {
  font-size: 12px;
}

.history-pager {
  display: flex;
  justify-content: flex-end;
  padding-top: 14px;
}
</style>