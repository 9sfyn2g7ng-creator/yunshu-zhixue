<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, HomeFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import SectionTabs from '@/components/common/SectionTabs.vue'
import { fetchStudentDirections } from '@/api/studentCatalog'
import { describeApiError } from '@/types/api/common'
import type { StudentDirectionSummary } from '@/types/api/catalog'

const router = useRouter()
const directions = ref<StudentDirectionSummary[]>([])
const loading = ref(false)

async function load(): Promise<void> {
  loading.value = true
  try {
    directions.value = await fetchStudentDirections()
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page paths-page">
    <PageHeader
      title="学习路线"
    >
      <template #title>
        <SectionTabs section="learning" />
      </template>
      <template #actions>
        <el-button :icon="HomeFilled" @click="router.push('/')">返回首页</el-button>
      </template>
    </PageHeader>

    <div v-loading="loading" class="paths-grid">
      <button
        v-for="(direction, index) in directions"
        :key="direction.id"
        type="button"
        class="path-card surface-card"
        @click="router.push(`/paths/${direction.id}`)"
      >
        <div class="path-head">
          <span class="path-icon" :class="`tone-${index % 3}`">{{ index + 1 }}</span>
          <div class="path-copy">
            <h2>{{ direction.name }}</h2>
            <p>{{ direction.description || '按阶段系统学习该方向的核心内容。' }}</p>
          </div>
        </div>

        <div class="path-stats">
          <span><strong>{{ direction.stage_count }}</strong> 阶段</span>
          <span><strong>{{ direction.course_count }}</strong> 门必修</span>
          <span><strong>{{ direction.completed_courses }}</strong> 已学完</span>
        </div>

        <div class="path-progress">
          <div class="path-progress-head">
            <span>学习进度</span>
            <strong>{{ direction.progress_pct }}%</strong>
          </div>
          <div
            class="path-progress-track"
            role="progressbar"
            :aria-valuenow="direction.progress_pct"
            aria-valuemin="0"
            aria-valuemax="100"
            :aria-label="`${direction.name}学习进度`"
          >
            <span :style="{ width: `${direction.progress_pct}%` }" />
          </div>
        </div>

        <span class="path-link">
          进入方向
          <el-icon><ArrowRight /></el-icon>
        </span>
      </button>
    </div>

    <el-empty
      v-if="!loading && directions.length === 0"
      description="暂无已上架的学习方向"
      :image-size="64"
    />
  </div>
</template>

<style scoped>
.paths-page {
  display: flex;
  flex-direction: column;
  gap: 26px;
}

.paths-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
}

.path-card {
  display: flex;
  flex-direction: column;
  gap: 18px;
  min-height: 270px;
  padding: 28px 26px 24px;
  border-radius: 18px;
  text-align: left;
  cursor: pointer;
  transition: transform var(--motion-base) var(--ease-out),
    box-shadow var(--motion-base) var(--ease-out), border-color var(--motion-base) var(--ease-out);
}

.path-card:hover {
  transform: translateY(-2px);
  border-color: var(--brand-100);
  box-shadow: var(--shadow-sm);
}

.path-head {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}

.path-icon {
  display: grid;
  width: 50px;
  height: 50px;
  flex: none;
  place-items: center;
  border-radius: 13px;
  color: var(--brand);
  background: var(--brand-50);
  font-size: 15px;
  font-weight: 750;
}

.path-icon.tone-1 {
  color: var(--aqua);
  background: var(--aqua-50);
}

.path-icon.tone-2 {
  color: var(--violet);
  background: var(--violet-50);
}

.path-copy h2 {
  font-size: 22px;
  line-height: 1.35;
  font-weight: 750;
}

.path-copy p {
  display: -webkit-box;
  overflow: hidden;
  margin-top: 6px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.7;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
}

.path-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  color: var(--muted);
  font-size: 12px;
}

.path-stats strong {
  color: var(--ink);
  font-size: 17px;
}

.path-progress {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.path-progress-head {
  display: flex;
  justify-content: space-between;
  color: var(--muted);
  font-size: 12px;
}

.path-progress-head strong {
  color: var(--ink-2);
  font-size: 12px;
}

.path-progress-track {
  height: 8px;
  overflow: hidden;
  border-radius: 999px;
  background: var(--line-2);
}

.path-progress-track span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--brand), var(--aqua));
  transition: width 500ms var(--ease-out);
}

.path-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-top: auto;
  color: var(--brand);
  font-size: 12px;
  font-weight: 650;
}

@media (max-width: 1100px) {
  .paths-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .paths-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 520px) {
  .path-card {
    min-height: 0;
    padding: 22px 20px;
  }

  .path-stats {
    justify-content: space-between;
    gap: 8px;
  }
}
</style>
