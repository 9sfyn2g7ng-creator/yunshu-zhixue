<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import {
  ChatDotRound,
  Check,
  Close,
  CopyDocument,
  Promotion,
  RefreshRight,
  User,
} from '@element-plus/icons-vue'
import AiMessageContent from './AiMessageContent.vue'

export interface AiChatMessage {
  role: 'ai' | 'user'
  content: string
}

const props = withDefaults(
  defineProps<{
    modelValue: boolean
    messages: AiChatMessage[]
    title?: string
    subtitle?: string
    loading?: boolean
    error?: string
    modelName?: string
    suggestions?: string[]
  }>(),
  {
    title: 'AI 老师',
    subtitle: '',
    loading: false,
    error: '',
    modelName: '',
    suggestions: () => [],
  },
)

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  send: [text: string]
  retry: []
}>()

const draft = ref('')
const listRef = ref<HTMLElement | null>(null)
const inputRef = ref<{ focus: () => void } | null>(null)
const copiedIndex = ref(-1)

const visible = computed({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value),
})

const canSend = computed(() => Boolean(draft.value.trim()) && !props.loading)

function scrollToBottom(): void {
  void nextTick(() => {
    if (listRef.value) {
      listRef.value.scrollTop = listRef.value.scrollHeight
    }
  })
}

function focusInput(): void {
  void nextTick(() => {
    inputRef.value?.focus()
    scrollToBottom()
  })
}

function submit(): void {
  if (!canSend.value) return
  const text = draft.value.trim()
  draft.value = ''
  emit('send', text)
  focusInput()
}

function onKeydown(event: KeyboardEvent): void {
  if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
    event.preventDefault()
    submit()
  }
}

async function copyMessage(message: AiChatMessage, index: number): Promise<void> {
  try {
    await navigator.clipboard.writeText(message.content)
    copiedIndex.value = index
    window.setTimeout(() => {
      if (copiedIndex.value === index) {
        copiedIndex.value = -1
      }
    }, 1600)
  } catch {
    ElMessage.warning('复制失败，请手动选择文本')
  }
}

function useSuggestion(text: string): void {
  if (props.loading) return
  emit('send', text)
  focusInput()
}

watch(
  () => props.messages,
  () => scrollToBottom(),
  { deep: true },
)

watch(
  () => props.loading,
  () => scrollToBottom(),
)

watch(
  () => props.modelValue,
  (opened) => {
    if (opened) {
      focusInput()
    } else {
      draft.value = ''
      copiedIndex.value = -1
    }
  },
)
</script>

<template>
  <el-dialog
    v-model="visible"
    width="min(760px, 94vw)"
    append-to-body
    :show-close="false"
    :close-on-click-modal="false"
    class="ai-chat-dialog"
  >
    <template #header>
      <div class="ai-dialog-head">
        <span class="ai-dialog-avatar">
          <el-icon><ChatDotRound /></el-icon>
        </span>
        <div class="ai-dialog-copy">
          <strong>{{ title }}</strong>
          <span v-if="subtitle">{{ subtitle }}</span>
        </div>
        <el-tag v-if="modelName" size="small" effect="plain" class="ai-model-tag">
          {{ modelName }}
        </el-tag>
        <div class="ai-dialog-actions">
          <el-button
            text
            circle
            :icon="RefreshRight"
            aria-label="重新讲解"
            title="重新讲解"
            :disabled="loading"
            @click="emit('retry')"
          />
          <el-button
            text
            circle
            :icon="Close"
            aria-label="关闭"
            title="关闭"
            @click="visible = false"
          />
        </div>
      </div>
    </template>

    <div class="ai-chat-shell">
      <div ref="listRef" class="ai-message-list" role="log" aria-live="polite">
        <div v-if="!messages.length && loading" class="ai-loading-card">
          <span class="ai-avatar"><el-icon><ChatDotRound /></el-icon></span>
          <div class="ai-typing"><span /><span /><span /></div>
        </div>

        <el-empty
          v-else-if="!messages.length && !loading && !error"
          description="点击下方提问，开始和 AI 老师一起分析这道错题"
          :image-size="56"
        />

        <div
          v-for="(message, index) in messages"
          :key="index"
          class="ai-message-row"
          :class="message.role"
        >
          <span v-if="message.role === 'ai'" class="ai-avatar">
            <el-icon><ChatDotRound /></el-icon>
          </span>

          <div class="ai-bubble" :class="message.role">
            <AiMessageContent v-if="message.role === 'ai'" :content="message.content" />
            <p v-else class="ai-user-text">{{ message.content }}</p>

            <div v-if="message.role === 'ai'" class="ai-message-actions">
              <el-button
                text
                circle
                size="small"
                :icon="copiedIndex === index ? Check : CopyDocument"
                :aria-label="copiedIndex === index ? '已复制' : '复制讲解'"
                :title="copiedIndex === index ? '已复制' : '复制讲解'"
                @click="copyMessage(message, index)"
              />
            </div>
          </div>

          <span v-if="message.role === 'user'" class="ai-avatar user">
            <el-icon><User /></el-icon>
          </span>
        </div>

        <div v-if="loading && messages.length" class="ai-message-row ai">
          <span class="ai-avatar"><el-icon><ChatDotRound /></el-icon></span>
          <div class="ai-bubble ai">
            <div class="ai-typing"><span /><span /><span /></div>
          </div>
        </div>

        <el-alert
          v-if="error"
          type="error"
          :closable="false"
          show-icon
          :title="error"
          class="ai-error"
        >
          <el-button size="small" @click="emit('retry')">重试</el-button>
        </el-alert>
      </div>

      <div v-if="suggestions.length && !loading && !error" class="ai-suggestions">
        <button
          v-for="suggestion in suggestions"
          :key="suggestion"
          type="button"
          class="ai-suggestion"
          @click="useSuggestion(suggestion)"
        >
          {{ suggestion }}
        </button>
      </div>

      <div class="ai-composer">
        <el-input
          ref="inputRef"
          v-model="draft"
          type="textarea"
          :autosize="{ minRows: 2, maxRows: 4 }"
          maxlength="500"
          show-word-limit
          resize="none"
          placeholder="继续追问，例如：为什么这里要用索引？这个知识点常见坑是什么？"
          @keydown="onKeydown"
        />
        <el-button
          type="primary"
          :icon="Promotion"
          :loading="loading"
          :disabled="!canSend"
          @click="submit"
        >
          发送
        </el-button>
      </div>
      <p class="ai-disclaimer">AI 可能出错，请结合题目解析核对；讲解仅用于学习参考。</p>
    </div>
  </el-dialog>
</template>

<style scoped>
.ai-dialog-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-right: 4px;
}

.ai-dialog-avatar {
  display: inline-grid;
  place-items: center;
  width: 38px;
  height: 38px;
  flex: none;
  border-radius: 12px;
  background: linear-gradient(135deg, var(--brand), #4e9bf0);
  color: #fff;
  box-shadow: 0 6px 16px rgba(38, 112, 204, 0.24);
}

.ai-dialog-copy {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.ai-dialog-copy strong {
  color: var(--ink);
  font-size: 16px;
  font-weight: 650;
}

.ai-dialog-copy span {
  overflow: hidden;
  color: var(--ink-3);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ai-model-tag {
  margin-left: auto;
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.ai-dialog-actions {
  display: flex;
  align-items: center;
  gap: 2px;
  margin-left: 4px;
}

.ai-chat-shell {
  display: flex;
  flex-direction: column;
  height: min(66vh, 620px);
  min-height: 420px;
}

.ai-message-list {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 14px;
  overflow-y: auto;
  padding: 4px 2px 10px;
}

.ai-message-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.ai-message-row.user {
  justify-content: flex-end;
}

.ai-avatar {
  display: inline-grid;
  place-items: center;
  width: 30px;
  height: 30px;
  flex: none;
  border-radius: 10px;
  background: linear-gradient(135deg, var(--brand), #4e9bf0);
  color: #fff;
  font-size: 15px;
}

.ai-avatar.user {
  background: linear-gradient(135deg, var(--violet), #0ea5e9);
}

.ai-bubble {
  max-width: min(86%, 600px);
  padding: 12px 14px;
  border: 1px solid var(--line-2);
  border-radius: 4px 14px 14px 14px;
  background: var(--surface);
  box-shadow: var(--shadow-xs);
}

.ai-bubble.user {
  border-color: var(--brand-100);
  border-radius: 14px 4px 14px 14px;
  background: var(--brand-50);
}

.ai-user-text {
  margin: 0;
  font-size: 14px;
  line-height: 1.8;
  color: var(--ink-2);
  white-space: pre-wrap;
  word-break: break-word;
}

.ai-message-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 2px;
}

.ai-loading-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 0;
}

.ai-typing {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 2px;
}

.ai-typing span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--ink-3);
  animation: ai-bounce 1.2s infinite ease-in-out;
}

.ai-typing span:nth-child(2) {
  animation-delay: 0.15s;
}

.ai-typing span:nth-child(3) {
  animation-delay: 0.3s;
}

.ai-suggestions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 8px 0 10px;
  border-top: 1px solid var(--line-2);
}

.ai-suggestion {
  padding: 6px 11px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: var(--surface);
  color: var(--ink-2);
  font-size: 12px;
  line-height: 1.4;
  cursor: pointer;
  transition: border-color var(--motion-fast) var(--ease-out),
    background var(--motion-fast) var(--ease-out),
    color var(--motion-fast) var(--ease-out);
}

.ai-suggestion:hover {
  border-color: var(--brand-100);
  background: var(--brand-50);
  color: var(--brand-700);
}

.ai-composer {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  padding-top: 10px;
  border-top: 1px solid var(--line-2);
}

.ai-composer :deep(.el-textarea) {
  flex: 1;
}

.ai-disclaimer {
  margin: 8px 0 0;
  color: var(--muted);
  font-size: 11px;
  line-height: 1.5;
}

.ai-error {
  margin-top: 2px;
}

@keyframes ai-bounce {
  0%,
  80%,
  100% {
    transform: translateY(0);
    opacity: 0.45;
  }

  40% {
    transform: translateY(-3px);
    opacity: 1;
  }
}

@media (prefers-reduced-motion: reduce) {
  .ai-typing span {
    animation: none;
    opacity: 1;
  }
}
</style>