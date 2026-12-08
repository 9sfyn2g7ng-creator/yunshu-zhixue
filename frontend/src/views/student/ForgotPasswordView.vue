<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { resetPassword } from '@/api/auth'
import { useSystemStore } from '@/stores/system'
import { useVerificationCode } from '@/composables/useVerificationCode'
import { describeApiError } from '@/types/api/common'
import type { AccountType } from '@/types/api/auth'

const router = useRouter()
const system = useSystemStore()
const { countdown, send } = useVerificationCode()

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
  <div class="auth-page">
    <section class="auth-brand-panel">
      <div class="auth-brand-badge">
        <span class="auth-brand-mark">{{ system.platformName.slice(0, 1) }}</span>
        <span>{{ system.platformName }}</span>
      </div>
      <div>
        <h1>重置密码，重新回到学习进度。</h1>
        <p>验证码 5 分钟内有效，只能使用一次。重置后所有已签发的刷新会话会立即失效。</p>
      </div>
      <div class="brand-points">
        <span>验证码一次性</span>
        <span>重置后需重新登录</span>
      </div>
    </section>

    <section class="auth-form-panel">
      <div class="auth-card">
        <h2>找回密码</h2>
        <p class="auth-hint">通过手机号或邮箱验证码重置</p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
          <el-form-item label="账号" prop="account">
            <el-input
              v-model="form.account"
              size="large"
              name="account"
              :inputmode="form.accountType === 'phone' ? 'tel' : 'email'"
              :autocomplete="form.accountType === 'phone' ? 'tel' : 'email'"
              placeholder="请输入手机号或邮箱"
              clearable
            >
              <template #prepend>
                <el-select v-model="form.accountType" style="width: 96px" aria-label="账号类型">
                  <el-option label="手机号" value="phone" />
                  <el-option label="邮箱" value="email" />
                </el-select>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item label="验证码" prop="code">
            <div class="code-row">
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

          <el-button class="auth-submit" type="primary" :loading="loading" @click="submit">
            重置密码
          </el-button>
        </el-form>

        <div class="auth-links">
          <RouterLink to="/login">返回登录</RouterLink>
          <RouterLink to="/register">注册新账号</RouterLink>
        </div>
      </div>
    </section>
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
  border: 1px solid rgba(255, 255, 255, 0.16);
  border-radius: 999px;
  color: rgba(255, 255, 255, 0.72);
  font-size: 12px;
}
</style>