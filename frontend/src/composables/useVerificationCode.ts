import { onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { sendVerificationCode } from '@/api/auth'
import { describeApiError } from '@/types/api/common'
import type { AccountType, VerificationPurpose } from '@/types/api/auth'

export function useVerificationCode() {
  const countdown = ref(0)
  let timer: number | undefined

  function stop(): void {
    if (timer !== undefined) {
      window.clearInterval(timer)
      timer = undefined
    }
  }

  function start(seconds: number): void {
    stop()
    countdown.value = seconds
    timer = window.setInterval(() => {
      countdown.value -= 1
      if (countdown.value <= 0) {
        stop()
      }
    }, 1000)
  }

  async function send(accountType: AccountType, account: string, purpose: VerificationPurpose): Promise<void> {
    if (countdown.value > 0) {
      return
    }
    if (!account.trim()) {
      ElMessage.warning('请先输入手机号或邮箱')
      return
    }
    try {
      const result = await sendVerificationCode({
        account_type: accountType,
        account: account.trim(),
        purpose,
      })
      start(result.retry_after)
      ElMessage.success(`验证码已发送，${Math.round(result.expires_in / 60)} 分钟内有效`)
    } catch (error) {
      ElMessage.error(describeApiError(error))
    }
  }

  onUnmounted(stop)

  return { countdown, send }
}