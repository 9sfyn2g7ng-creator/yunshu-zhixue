<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ChatDotRound, Microphone, VideoPlay } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import SectionTabs from '@/components/common/SectionTabs.vue'
import { createInterviewSession } from '@/api/studentInterview'
import { fetchStudentDirections } from '@/api/studentCatalog'
import { describeApiError } from '@/types/api/common'
import type { StudentDirectionSummary } from '@/types/api/catalog'
import type { InterviewDifficulty } from '@/types/api/interview'

const router = useRouter()

const directions = ref<StudentDirectionSummary[]>([])
const directionId = ref('')
const difficulty = ref<InterviewDifficulty>('basic')
const loading = ref(false)
const starting = ref(false)

async function loadDirections(): Promise<void> {
  try {
    directions.value = await fetchStudentDirections()
    directionId.value = directions.value[0]?.id ?? ''
  } catch (error) {
    ElMessage.error(describeApiError(error))
  }
}

async function startInterview(): Promise<void> {
  if (!directionId.value || starting.value) {
    return
  }
  try {
    await ElMessageBox.confirm(
      '面试支持浏览器语音转文字：录音只用于实时转写，不保存音频，也不会上传入库；你也可以全程使用文字作答。是否同意并开始？',
      '录音与隐私说明',
      {
        confirmButtonText: '同意并开始',
        cancelButtonText: '取消',
        type: 'info',
        closeOnClickModal: false,
      },
    )
  } catch {
    return
  }

  starting.value = true
  try {
    const result = await createInterviewSession({
      direction_id: directionId.value,
      difficulty: difficulty.value,
    })
    if (result.warnings?.length) {
      ElMessage.warning({
        message: result.warnings.join('；'),
        duration: 6000,
        showClose: true,
      })
    }
    await router.push({ path: '/interview/session', query: { session_id: result.session.id } })
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    starting.value = false
  }
}

onMounted(() => {
  loading.value = true
  loadDirections().finally(() => {
    loading.value = false
  })
})
</script>

<template>
  <div class="page interview-page" v-loading="loading">
    <PageHeader title="AI 面试">
      <template #title>
        <SectionTabs section="interview" />
      </template>
      <template #actions>
        <el-button :icon="Microphone" @click="ElMessage.info('面试开始前会再次说明录音用途')">
          录音说明
        </el-button>
      </template>
    </PageHeader>

    <section class="interview-hero surface-card">
      <div class="hero-copy">
        <span class="eyebrow">模拟真实技术面试</span>
        <h1>5 道题，一次深度复盘</h1>
        <p>
          选择方向和难度开始。每题提交后不可修改；只有开放性问题会追问一次，追问后回到题库题；中途退出保留 24 小时。
        </p>
        <div class="hero-stats">
          <div><strong>5</strong><span>道主问题</span></div>
          <div><strong>1</strong><span>次追问 / 题</span></div>
          <div><strong>24h</strong><span>进度保留</span></div>
          <div><strong>不限</strong><span>本期次数</span></div>
        </div>
      </div>
      <div class="hero-badge">
        <el-icon :size="26"><ChatDotRound /></el-icon>
        <span>基础知识 40</span>
        <span>项目经验 35</span>
        <span>表达逻辑 25</span>
      </div>
    </section>

    <section class="config-card surface-card">
      <div class="config-head">
        <div>
          <h2>面试配置</h2>
          <p>岗位按方向默认，轮次默认初试。</p>
        </div>
        <el-tag effect="plain">一期面试次数不限</el-tag>
      </div>

      <div class="config-grid">
        <label class="field">
          <span>方向</span>
          <el-select v-model="directionId" placeholder="选择方向">
            <el-option
              v-for="item in directions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </label>

        <div class="field">
          <span>难度</span>
          <el-radio-group v-model="difficulty">
            <el-radio-button value="basic">基础</el-radio-button>
            <el-radio-button value="advanced">进阶</el-radio-button>
          </el-radio-group>
        </div>

        <div class="field">
          <span>面试规则</span>
          <div class="rule-inline">
            <el-tag size="small" effect="plain">文字作答</el-tag>
            <el-tag size="small" effect="plain">语音转写</el-tag>
            <el-tag size="small" effect="plain">生成报告</el-tag>
          </div>
        </div>
      </div>

      <div class="config-footer">
        <p class="privacy-note">
          <el-icon><Microphone /></el-icon>
          语音仅用于实时转写，音频不保存、不入库；开始前会再次弹窗确认。
        </p>
        <el-button
          type="primary"
          size="large"
          :icon="VideoPlay"
          :disabled="!directionId"
          :loading="starting"
          @click="startInterview"
        >
          开始面试
        </el-button>
      </div>
    </section>

    </div>
</template>

<style scoped>
:global(html.student-aurora) .interview-hero {
  border-color: #cfe7f7;
  background:
    radial-gradient(120% 140% at 10% 0%, rgb(125 211 252 / 30%), transparent 55%),
    radial-gradient(90% 120% at 88% 14%, rgb(94 234 212 / 18%), transparent 60%),
    var(--aurora-panel);
  box-shadow: var(--shadow-sm);
}

.interview-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.interview-hero {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 260px;
  gap: 28px;
  padding: 32px 36px;
  background:
    radial-gradient(720px 320px at 6% 0%, rgb(56 189 248 / 12%), transparent 60%),
    radial-gradient(520px 300px at 92% 100%, rgb(94 234 212 / 10%), transparent 60%),
    var(--surface);
}

.eyebrow {
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--violet);
}

.hero-copy h1 {
  margin-top: 10px;
  font-size: 32px;
  letter-spacing: -0.02em;
}

.hero-copy > p {
  max-width: 620px;
  margin-top: 12px;
  font-size: 14px;
  line-height: 1.8;
  color: var(--ink-3);
}

.hero-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-top: 26px;
}

.hero-stats div {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 12px 14px;
  border-radius: var(--radius-md);
  background: var(--surface-2);
  border: 1px solid var(--line-2);
}

.hero-stats strong {
  font-size: 20px;
  font-variant-numeric: tabular-nums;
}

.hero-stats span {
  font-size: 12px;
  color: var(--ink-3);
}

.hero-badge {
  align-self: center;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 22px;
  border-radius: var(--radius-lg);
  background: linear-gradient(145deg, rgba(47, 124, 246, 0.1), rgba(42, 120, 214, 0.06));
  border: 1px solid rgba(47, 124, 246, 0.16);
  color: var(--violet);
  font-size: 13px;
}

.hero-badge .el-icon {
  color: var(--violet);
}

.config-card {
  padding: 24px 28px;
}

.config-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 18px;
}

.config-head h2 {
  font-size: 17px;
  font-weight: 650;
}

.config-head p {
  margin-top: 5px;
  font-size: 13px;
  color: var(--ink-3);
}

.config-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 13px;
  color: var(--ink-2);
}

.field :deep(.el-select) {
  width: 100%;
}

.rule-inline {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.config-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-top: 22px;
  padding-top: 18px;
  border-top: 1px solid var(--line-2);
}

.privacy-note {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--ink-3);
}

@media (max-width: 1080px) {
  .interview-hero,
  .config-grid {
    grid-template-columns: 1fr;
  }

  .hero-stats {
    grid-template-columns: repeat(2, 1fr);
  }

  .config-footer {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
