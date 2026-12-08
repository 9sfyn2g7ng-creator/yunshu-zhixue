<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { useSystemStore } from '@/stores/system'
import { useVerificationCode } from '@/composables/useVerificationCode'
import { describeApiError } from '@/types/api/common'
import type { AccountType } from '@/types/api/auth'

const router = useRouter()
const auth = useAuthStore()
const system = useSystemStore()
const { countdown, send } = useVerificationCode()

const loading = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({
  accountType: 'phone' as AccountType,
  account: '',
  code: '',
  nickname: '',
  password: '',
  confirmPassword: '',
  agreement: true,
})

const rules: FormRules = {
  account: [{ required: true, message: '请输入手机号或邮箱', trigger: 'blur' }],
  code: [{ required: true, message: '请输入验证码', trigger: 'blur' }],
  password: [{ required: true, min: 6, max: 64, message: '密码长度必须为 6-64 字符', trigger: 'blur' }],
  confirmPassword: [
    {
      validator: (_rule, value: string, callback) => {
        if (value !== form.password) {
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
  if (!form.agreement) {
    ElMessage.warning('请先阅读并同意用户协议')
    return
  }
  loading.value = true
  try {
    await auth.registerStudent({
      account_type: form.accountType,
      account: form.account.trim(),
      verification_code: form.code,
      password: form.password,
      nickname: form.nickname.trim() || undefined,
      agreement: form.agreement,
    })
    ElMessage.success('注册成功，已自动登录')
    await router.replace('/')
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
        <h1>从第一门课开始，建立可追踪的学习进度。</h1>
        <p>注册后可以保存学习记录、练习会话、错题本和 AI 面试报告。所有数据以服务端为准。</p>
      </div>
      <div class="brand-points">
        <span>免费注册</span>
        <span>学习进度可追踪</span>
        <span>错题自动收录</span>
      </div>
    </section>

    <section class="auth-form-panel">
      <div class="auth-card">
        <h2>创建账号</h2>
        <p class="auth-hint">使用手机号或邮箱注册</p>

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
              <el-button size="large" :disabled="countdown > 0" @click="send(form.accountType, form.account, 'register')">
                {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
              </el-button>
            </div>
          </el-form-item>

          <el-form-item label="昵称（可选）" prop="nickname">
            <el-input
              v-model="form.nickname"
              size="large"
              maxlength="50"
              name="nickname"
              autocomplete="nickname"
              placeholder="不填将自动生成"
            />
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              show-password
              name="password"
              autocomplete="new-password"
              placeholder="6-64 位字符"
            />
          </el-form-item>

          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              size="large"
              type="password"
              show-password
              name="confirm-password"
              autocomplete="new-password"
              placeholder="请再次输入密码"
              @keyup.enter="submit"
            />
          </el-form-item>

          <el-checkbox v-model="form.agreement" class="agreement">
            我已阅读并同意《用户协议》和《隐私政策》
          </el-checkbox>

          <el-button class="auth-submit" type="primary" :loading="loading" @click="submit">
            注册并登录
          </el-button>
        </el-form>

        <div class="auth-links">
          <span>已有账号？</span>
          <RouterLink to="/login">直接登录</RouterLink>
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

.agreement {
  margin: 2px 0 20px;
  color: var(--ink-3);
}
</style>