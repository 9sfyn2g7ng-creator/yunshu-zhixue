<script setup lang="ts">
import { computed } from 'vue'
import type { Component } from 'vue'
import { ChatDotRound, Compass, Reading, Warning } from '@element-plus/icons-vue'

interface InlineSegment {
  type: 'text' | 'code'
  text: string
}

interface ContentBlock {
  type: 'paragraph' | 'list' | 'code'
  text?: string
  items?: string[]
  ordered?: boolean
  code?: string
}

interface Section {
  title: string | null
  blocks: ContentBlock[]
}

const props = defineProps<{
  content: string
}>()

const sections = computed(() => parse(props.content))

function parse(raw: string): Section[] {
  const lines = (raw || '').replace(/\r\n/g, '\n').split('\n')
  const result: Section[] = [{ title: null, blocks: [] }]
  let current = result[0]
  let index = 0
  while (index < lines.length) {
    const line = lines[index]
    if (line.trim().startsWith('```')) {
      const codeLines: string[] = []
      index += 1
      while (index < lines.length && !lines[index].trim().startsWith('```')) {
        codeLines.push(lines[index])
        index += 1
      }
      index += 1
      current.blocks.push({ type: 'code', code: codeLines.join('\n') })
      continue
    }
    const title = headingTitle(line)
    if (title) {
      current = { title, blocks: [] }
      result.push(current)
      index += 1
      continue
    }
    const listMatch = line.match(/^\s*(?:(\d+)[.、)]|[-*•])\s+(.*)$/)
    if (listMatch) {
      const ordered = Boolean(listMatch[1])
      const item = listMatch[2].trim()
      let last = current.blocks[current.blocks.length - 1]
      if (!last || last.type !== 'list' || last.ordered !== ordered) {
        last = { type: 'list', items: [], ordered }
        current.blocks.push(last)
      }
      last.items?.push(item)
      index += 1
      continue
    }
    if (!line.trim()) {
      index += 1
      continue
    }
    let text = line.trim()
    index += 1
    while (
      index < lines.length &&
      lines[index].trim() &&
      !headingTitle(lines[index]) &&
      !/^\s*(?:(\d+)[.、)]|[-*•])\s+/.test(lines[index]) &&
      !lines[index].trim().startsWith('```')
    ) {
      text += '\n' + lines[index].trim()
      index += 1
    }
    current.blocks.push({ type: 'paragraph', text })
  }
  return result.filter((section) => section.title || section.blocks.length)
}

function headingTitle(line: string): string | null {
  const text = line.trim()
  if (!text) return null
  const known = text.match(/^(错因分析|核心知识点|正确思路|易错点|总结|建议|解析)[：:]?$/)
  if (known) return known[1]
  if (text.length <= 18 && /[：:]$/.test(text)) {
    return text.slice(0, -1)
  }
  return null
}

function inlineSegments(text: string): InlineSegment[] {
  return text
    .split('`')
    .map(
      (value, index): InlineSegment => ({
        type: index % 2 === 1 ? 'code' : 'text',
        text: value,
      }),
    )
    .filter((segment) => segment.text.length > 0)
}

function sectionIcon(title: string | null): Component {
  if (title === '核心知识点') return Reading
  if (title === '正确思路') return Compass
  if (title === '错因分析' || title === '易错点') return Warning
  return ChatDotRound
}
</script>

<template>
  <div class="ai-content">
    <p v-if="!sections.length" class="ai-paragraph">暂无讲解内容。</p>
    <section
      v-for="(section, sectionIndex) in sections"
      :key="sectionIndex"
      class="ai-section"
      :class="{ 'has-title': section.title }"
    >
      <header v-if="section.title" class="ai-section-head">
        <span class="ai-section-icon">
          <el-icon><component :is="sectionIcon(section.title)" /></el-icon>
        </span>
        <strong>{{ section.title }}</strong>
      </header>

      <template v-for="(block, blockIndex) in section.blocks" :key="blockIndex">
        <p v-if="block.type === 'paragraph'" class="ai-paragraph">
          <template
            v-for="(segment, segmentIndex) in inlineSegments(block.text || '')"
            :key="segmentIndex"
          >
            <code v-if="segment.type === 'code'">{{ segment.text }}</code>
            <template v-else>{{ segment.text }}</template>
          </template>
        </p>

        <ol v-else-if="block.type === 'list' && block.ordered" class="ai-list">
          <li v-for="(item, itemIndex) in block.items" :key="itemIndex">
            <template
              v-for="(segment, segmentIndex) in inlineSegments(item)"
              :key="segmentIndex"
            >
              <code v-if="segment.type === 'code'">{{ segment.text }}</code>
              <template v-else>{{ segment.text }}</template>
            </template>
          </li>
        </ol>

        <ul v-else-if="block.type === 'list'" class="ai-list">
          <li v-for="(item, itemIndex) in block.items" :key="itemIndex">
            <template
              v-for="(segment, segmentIndex) in inlineSegments(item)"
              :key="segmentIndex"
            >
              <code v-if="segment.type === 'code'">{{ segment.text }}</code>
              <template v-else>{{ segment.text }}</template>
            </template>
          </li>
        </ul>

        <pre v-else-if="block.type === 'code'" class="ai-code"><code>{{ block.code }}</code></pre>
      </template>
    </section>
  </div>
</template>

<style scoped>
.ai-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ai-section {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ai-section.has-title {
  padding: 0;
  border: none;
  background: transparent;
}

.ai-section.has-title + .ai-section.has-title {
  padding-top: 14px;
  border-top: 1px dashed var(--line-2);
}

.ai-section-head {
  display: flex;
  align-items: center;
  gap: 9px;
  color: var(--ink);
  font-size: 14px;
}

.ai-section-icon {
  display: inline-grid;
  place-items: center;
  width: 26px;
  height: 26px;
  flex: none;
  border-radius: 8px;
  background: var(--brand-50);
  color: var(--brand);
  font-size: 14px;
}

.ai-paragraph {
  margin: 0;
  font-size: 14px;
  line-height: 1.85;
  color: var(--ink-2);
  white-space: pre-wrap;
  word-break: break-word;
}

.ai-list {
  margin: 0;
  padding-left: 22px;
  font-size: 14px;
  line-height: 1.85;
  color: var(--ink-2);
}

.ai-list li + li {
  margin-top: 4px;
}

.ai-content code {
  padding: 1px 5px;
  border: 1px solid var(--line-2);
  border-radius: 4px;
  background: var(--surface-2);
  color: var(--ink);
  font-family: "JetBrains Mono", "Cascadia Code", Consolas, monospace;
  font-size: 13px;
}

.ai-code {
  margin: 0;
  padding: 12px 14px;
  overflow: auto;
  border-radius: 10px;
  background: #0f172a;
  color: #e2e8f0;
  font-size: 13px;
  line-height: 1.7;
}

.ai-code code {
  padding: 0;
  border: none;
  background: transparent;
  color: inherit;
  font-size: inherit;
}
</style>