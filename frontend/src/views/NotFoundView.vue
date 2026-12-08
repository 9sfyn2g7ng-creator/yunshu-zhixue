<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <div class="not-found">
    <div class="not-found-card surface-card">
      <div class="code">404</div>
      <h1>页面不存在</h1>
      <p class="muted">地址可能已变更，或者该功能尚未接入。</p>
      <div class="actions">
        <el-button type="primary" @click="router.push('/')">返回首页</el-button>
        <el-button @click="router.back()">返回上一页</el-button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.not-found {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 32px;
  background: var(--bg);
}

.not-found-card {
  width: min(460px, 100%);
  padding: 48px 40px;
  text-align: center;
}

.code {
  font-size: 64px;
  font-weight: 750;
  letter-spacing: -0.04em;
  color: var(--brand);
}

h1 {
  margin-top: 8px;
  font-size: 22px;
  font-weight: 650;
}

p {
  margin-top: 8px;
  font-size: 14px;
}

.actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 24px;
}
</style>