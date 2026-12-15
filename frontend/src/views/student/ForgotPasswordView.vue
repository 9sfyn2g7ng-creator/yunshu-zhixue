<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Cloudy } from '@element-plus/icons-vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { resetPassword } from '@/api/auth'
import { useSystemStore } from '@/stores/system'
import { useVerificationCode } from '@/composables/useVerificationCode'
import { describeApiError } from '@/types/api/common'
import type { AccountType } from '@/types/api/auth'
import LightRibbon from '@/components/brand/LightRibbon.vue'
import '@/styles/login.css'

const router = useRouter()
const system = useSystemStore()
const { countdown, send } = useVerificationCode()

const loginFlowPath = 'M -30 760 C 125 680 185 470 330 500 S 505 690 610 500 S 760 300 890 330 S 970 230 1030 35'
const loading = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({
  accountType: 'phone' as AccountType,
  account: '',
  code: '',
  newPassword: '',
  confirmPassword: '',
})

const rules: FormRules = {
  account: [{ required: true, message: '请输入手机号或邮箱', trigger: 'blur' }],
  code: [{ required: true, message: '请输入验证码', trigger: 'blur' }],
  newPassword: [{ required: true, min: 6, max: 64, message: '密码长度必须为 6-64 字符', trigger: 'blur' }],
  confirmPassword: [
    {
      validator: (_rule, value: string, callback) => {
        if (value !== form.newPassword) {
          callback(new Error('两次输入的密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

async function submit(): Promise<void> {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  loading.value = true
  try {
    await resetPassword({
      account_type: form.accountType,
      account: form.account.trim(),
      verification_code: form.code,
      new_password: form.newPassword,
    })
    ElMessage.success('密码已重置，请使用新密码登录')
    await router.replace('/login')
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
      <section class="login-brand" :aria-label="system.platformName">
        <LightRibbon class="login-light-ribbon" :path="loginFlowPath" id-prefix="forgot-ribbon" />
        <div class="login-logo">
          <span class="login-logo-mark" aria-hidden="true"><el-icon :size="42"><Cloudy /></el-icon></span>
          <span class="login-logo-text">{{ system.platformName }}</span>
        </div>

        <div class="login-brand-copy">
          <h1>重置密码，<br />重新回到学习进度。</h1>
          <p>验证码一次性 · 重置后需重新登录</p>
        </div>

        <div class="login-brand-footer">
          <span>验证码一次性</span>
          <span>重置后需重新登录</span>
        </div>
      </section>

      <section class="login-panel">
        <div class="login-mobile-brand">
          <div class="login-logo">
            <span class="login-logo-mark" aria-hidden="true"><el-icon :size="42"><Cloudy /></el-icon></span>
            <span class="login-logo-text">{{ system.platformName }}</span>
          </div>
          <p>重置密码，重新回到学习进度</p>
        </div>

        <div class="login-card">
          <h2 class="login-title">找回密码</h2>
          <p class="login-subtitle">通过手机号或邮箱验证码重置</p>

          <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="login-form" @submit.prevent="submit">
            <el-form-item label="账号" prop="account">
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

            <el-form-item label="验证码" prop="code">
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
                  @click="send(form.accountType, form.account, 'reset_password')"
                >
                  {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
                </el-button>
              </div>
            </el-form-item>

            <el-form-item label="新密码" prop="newPassword">
              <el-input
                v-model="form.newPassword"
                size="large"
                type="password"
                show-password
                name="new-password"
                autocomplete="new-password"
                placeholder="6-64 位字符"
              />
            </el-form-item>

            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input
                v-model="form.confirmPassword"
                size="large"
                type="password"
                show-password
                name="confirm-password"
                autocomplete="new-password"
                placeholder="请再次输入新密码"
                @keyup.enter="submit"
              />
            </el-form-item>

            <el-button class="login-submit" type="primary" :loading="loading" @click="submit">
              重置密码
            </el-button>
          </el-form>

          <div class="login-aux">
            <RouterLink to="/login">返回登录</RouterLink>
            <RouterLink to="/register">注册新账号</RouterLink>
          </div>
          <div class="login-trust">验证码一次性 · 重置后需重新登录</div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.brand-points {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.brand-points span {
  padding: 7px 12px;
  border: 1px solid var(--line);
  border-radius: 999px;
  color: var(--ink-3);
  font-size: 12px;
}
</style>