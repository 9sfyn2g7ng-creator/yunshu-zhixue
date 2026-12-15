<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { Cloudy, HomeFilled } from '@element-plus/icons-vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { useSystemStore } from '@/stores/system'

const router = useRouter()
const system = useSystemStore()
const platformName = computed(() => system.platformName || '云枢智学')
const year = new Date().getFullYear()
</script>

<template>
  <div class="page about-page">
    <PageHeader title="关于我们">
      <template #actions>
        <el-button :icon="HomeFilled" @click="router.push('/')">返回首页</el-button>
      </template>
    </PageHeader>

    <section class="about-hero surface-card">
      <span class="about-logo" aria-hidden="true">
        <el-icon :size="34"><Cloudy /></el-icon>
      </span>
      <div class="about-copy">
        <h1>{{ platformName }}</h1>
        <p>方向式学习、刷题与 AI 面试的一体化学习平台。</p>
        <span class="about-version">版本 v1.0.0</span>
      </div>
    </section>

    <div class="about-grid">
      <section class="about-card surface-card">
        <h2>平台简介</h2>
        <p>
          {{ platformName }}面向技术方向学习，提供学习路线、B 站课程、阶段练习、模拟考试、
          错题本与 AI 面试，帮助学习者把“看课、练习、复盘”串成完整闭环。
        </p>
      </section>

      <section class="about-card surface-card">
        <h2>联系我们</h2>
        <p>
          如需反馈问题或获取技术支持，请联系平台管理员。
          后续会补充统一的反馈邮箱与在线反馈入口。
        </p>
      </section>

      <section class="about-card surface-card">
        <h2>服务与隐私</h2>
        <p>
          平台仅在提供学习服务所必需的范围内处理账号与学习数据；
          面试录音只用于实时转写，音频不保存、不入库。
        </p>
        <p>完整用户协议与隐私政策将在正式上线前补充。</p>
      </section>
    </div>

    <footer class="about-footer">© {{ year }} {{ platformName }}</footer>
  </div>
</template>

<style scoped>
.about-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.about-hero {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 30px 32px;
  background:
    radial-gradient(120% 140% at 10% 0%, rgb(125 211 252 / 30%), transparent 55%),
    radial-gradient(90% 120% at 88% 14%, rgb(94 234 212 / 18%), transparent 60%),
    var(--aurora-panel);
  border-color: #cfe7f7;
}

.about-logo {
  display: grid;
  width: 64px;
  height: 64px;
  flex: none;
  place-items: center;
  border-radius: 18px;
  color: #fff;
  background: linear-gradient(135deg, var(--brand), var(--aqua));
  box-shadow: 0 12px 28px rgb(47 124 246 / 22%);
}

.about-copy h1 {
  font-size: 30px;
  font-weight: 750;
  letter-spacing: -0.02em;
}

.about-copy p {
  margin-top: 6px;
  color: var(--ink-3);
  font-size: 14px;
}

.about-version {
  display: inline-block;
  margin-top: 12px;
  padding: 3px 10px;
  border-radius: 999px;
  color: var(--brand-700);
  background: rgb(255 255 255 / 65%);
  font-size: 12px;
}

.about-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.about-card {
  padding: 24px;
}

.about-card h2 {
  font-size: 17px;
  font-weight: 700;
}

.about-card p {
  margin-top: 10px;
  color: var(--ink-3);
  font-size: 13px;
  line-height: 1.8;
}

.about-footer {
  padding: 10px 0 4px;
  color: var(--muted);
  font-size: 12px;
  text-align: center;
}

@media (max-width: 1000px) {
  .about-grid {
    grid-template-columns: 1fr;
  }
}
</style>