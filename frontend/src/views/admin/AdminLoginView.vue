<script setup lang="ts">
import { reactive, ref } from 'vue'
import { Cloudy } from '@element-plus/icons-vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance } from 'element-plus'
import { studentAppUrl } from '@/config/app'
import { useAuthStore } from '@/stores/auth'
import { useSystemStore } from '@/stores/system'
import { describeApiError } from '@/types/api/common'
import '@/styles/login.css'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const system = useSystemStore()

const loading = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({ account: '', password: '' })

function defaultAdminPath(): string {
  return auth.admin?.role === 'customer_service' ? '/admin/students' : '/admin/dashboard'
}

function safeRedirect(value: unknown): string {
  return typeof value === 'string' && value.startsWith('/') && !value.startsWith('//')
    ? value
    : defaultAdminPath()
}

async function submit(): Promise<void> {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  loading.value = true
  try {
    await auth.loginAdmin({ account: form.account.trim(), password: form.password })
    ElMessage.success('后台登录成功')
    await router.replace(safeRedirect(route.query.redirect))
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-shell">
      <section class="login-brand" :aria-label="`${system.platformName} 管理后台`">
        <div class="login-logo">
          <span class="login-logo-mark" aria-hidden="true"><el-icon :size="42"><Cloudy /></el-icon></span>
          <span class="login-logo-text">{{ system.platformName }} · 管理后台</span>
        </div>

        <div class="login-brand-copy">
          <h1>让内容、题库与学员管理<br />更有秩序</h1>
          <p>内容、题库与学员，一处有序管理。</p>
        </div>

        <div class="login-brand-footer">
          <span>内容</span>
          <span>题库</span>
          <span>学员</span>
        </div>
      </section>

      <section class="login-panel">
        <div class="login-mobile-brand">
          <div class="login-logo">
            <span class="login-logo-mark" aria-hidden="true"><el-icon :size="42"><Cloudy /></el-icon></span>
            <span class="login-logo-text">{{ system.platformName }} · 管理后台</span>
          </div>
          <p>让管理更有秩序</p>
        </div>

        <div class="login-card">
          <h2 class="login-title">管理员登录</h2>
          <p class="login-subtitle">使用后台账号进入管理后台</p>

          <el-form ref="formRef" :model="form" label-position="top" class="login-form" @submit.prevent="submit">
            <el-form-item
              label="账号"
              prop="account"
              :rules="[{ required: true, message: '请输入后台账号', trigger: 'blur' }]"
            >
              <el-input
                v-model="form.account"
                size="large"
                name="username"
                autocomplete="username"
                placeholder="请输入后台账号"
                clearable
              />
            </el-form-item>

            <el-form-item
              label="密码"
              prop="password"
              :rules="[{ required: true, message: '请输入密码', trigger: 'blur' }]"
            >
              <el-input
                v-model="form.password"
                size="large"
                type="password"
                show-password
                name="password"
                autocomplete="current-password"
                placeholder="请输入密码"
                @keyup.enter="submit"
              />
            </el-form-item>

            <el-button class="login-submit" type="primary" :loading="loading" @click="submit">
              登录后台
            </el-button>
          </el-form>

          <div class="login-footer-link">
            <a :href="`${studentAppUrl}/login`">返回学员端登录</a>
          </div>

          <div class="login-trust">仅限授权人员访问 · 操作留痕</div>
        </div>
      </section>
    </div>
  </div>
</template>