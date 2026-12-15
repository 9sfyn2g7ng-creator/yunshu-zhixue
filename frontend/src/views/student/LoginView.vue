<script setup lang="ts">
import { reactive, ref } from 'vue'
import { Cloudy } from '@element-plus/icons-vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { useSystemStore } from '@/stores/system'
import { useVerificationCode } from '@/composables/useVerificationCode'
import { describeApiError } from '@/types/api/common'
import type { AccountType } from '@/types/api/auth'
import LightRibbon from '@/components/brand/LightRibbon.vue'
import LoginSuccessBrandIntro from '@/components/brand/LoginSuccessBrandIntro.vue'
import '@/styles/login.css'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const system = useSystemStore()
const { countdown, send } = useVerificationCode()

const mode = ref<'password' | 'code'>('password')
const loading = ref(false)
const successIntroVisible = ref(false)
let resolveSuccessIntro: (() => void) | undefined
const formRef = ref<FormInstance>()
const loginFlowPath = 'M -30 760 C 125 680 185 470 330 500 S 505 690 610 500 S 760 300 890 330 S 970 230 1030 35'
const form = reactive({
  accountType: 'phone' as AccountType,
  account: '',
  password: '',
  code: '',
})


function safeRedirect(value: unknown): string {
  return typeof value === 'string' && value.startsWith('/') && !value.startsWith('//') ? value : '/'
}

function finishSuccessIntro(): void {
  successIntroVisible.value = false
  resolveSuccessIntro?.()
  resolveSuccessIntro = undefined
}

async function submit(): Promise<void> {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  loading.value = true
  try {
    await auth.loginStudent({
      login_type: mode.value,
      account_type: form.accountType,
      account: form.account.trim(),
      password: mode.value === 'password' ? form.password : undefined,
      verification_code: mode.value === 'code' ? form.code : undefined,
    })
    ElMessage.success('登录成功')
    successIntroVisible.value = true
    await new Promise<void>(resolve => { resolveSuccessIntro = resolve })
    await router.replace(safeRedirect(route.query.redirect))
  } catch (error) {
    ElMessage.error(describeApiError(error))
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page" :class="{ 'is-success-transition': successIntroVisible }">
    <div class="login-shell">
      <section class="login-brand" :aria-label="system.platformName">
        <LightRibbon class="login-light-ribbon" :path="loginFlowPath" id-prefix="login-ribbon" />
        <div class="login-logo">
          <span class="login-logo-mark" aria-hidden="true"><el-icon :size="42"><Cloudy /></el-icon></span>
          <span class="login-logo-text">{{ system.platformName }}</span>
        </div>

        <div class="login-brand-copy">
          <h1>让每一次学习<br />都有迹可循</h1>
          <p>课程 · 练习 · 面试</p>
        </div>

        <div class="login-brand-footer">
          <span>课程</span>
          <span>练习</span>
          <span>面试</span>
        </div>
      </section>

      <section class="login-panel">
        <div class="login-mobile-brand">
          <div class="login-logo">
            <span class="login-logo-mark" aria-hidden="true"><el-icon :size="42"><Cloudy /></el-icon></span>
            <span class="login-logo-text">{{ system.platformName }}</span>
          </div>
          <p>让每一次学习都有迹可循</p>
        </div>

        <div class="login-card">
          <h2 class="login-title">欢迎回来</h2>
          <p class="login-subtitle">登录后继续你的学习路径</p>

          <el-radio-group v-model="mode" class="login-mode">
            <el-radio-button value="password">密码登录</el-radio-button>
            <el-radio-button value="code">验证码登录</el-radio-button>
          </el-radio-group>

          <el-form ref="formRef" :model="form" label-position="top" class="login-form" @submit.prevent="submit">
            <el-form-item
              label="账号"
              prop="account"
              :rules="[{ required: true, message: '请输入手机号或邮箱', trigger: 'blur' }]"
            >
              <div class="login-account-field">
                <el-select v-model="form.accountType" class="login-account-type" aria-label="账号类型">
                  <el-option label="手机号" value="phone" />
                  <el-option label="邮箱" value="email" />
                </el-select>
                <span class="login-account-divider" aria-hidden="true" />
                <el-input
                  v-model="form.account"
                  size="large"
                  class="login-account-input"
                  name="account"
                  :inputmode="form.accountType === 'phone' ? 'tel' : 'email'"
                  :autocomplete="form.accountType === 'phone' ? 'tel' : 'email'"
                  placeholder="请输入手机号或邮箱"
                  clearable
                />
              </div>
            </el-form-item>

            <el-form-item
              v-if="mode === 'password'"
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

            <el-form-item
              v-else
              label="验证码"
              prop="code"
              :rules="[{ required: true, message: '请输入验证码', trigger: 'blur' }]"
            >
              <div class="login-code-row">
                <el-input
                  v-model="form.code"
                  size="large"
                  maxlength="6"
                  name="code"
                  inputmode="numeric"
                  autocomplete="one-time-code"
                  placeholder="6 位验证码"
                />
                <el-button
                  size="large"
                  :disabled="countdown > 0"
                  @click="send(form.accountType, form.account, 'login')"
                >
                  {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
                </el-button>
              </div>
            </el-form-item>

            <div class="login-aux">
              <RouterLink to="/register">注册新账号</RouterLink>
              <RouterLink to="/forgot-password">忘记密码</RouterLink>
            </div>

            <el-button class="login-submit" type="primary" :loading="loading" @click="submit">
              登录
            </el-button>
          </el-form>

          <div class="login-trust">课程 · 练习 · 面试 一站式学习</div>
        </div>
      </section>
    </div>

    <LoginSuccessBrandIntro v-if="successIntroVisible" @complete="finishSuccessIntro" />
  </div>
</template>
