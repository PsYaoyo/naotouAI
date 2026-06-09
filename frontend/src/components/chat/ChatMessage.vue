<template>
  <div class="chat-message" :class="[`message-${message.role}`, { streaming: isStreaming }]">
    <div v-if="message.role === 'assistant'" class="message-avatar">
      <el-avatar :size="32" icon="Cpu">
        AI
      </el-avatar>
    </div>

    <div class="message-body">
      <div class="message-content">
        <div
          v-if="renderedContent"
          class="markdown-body"
          v-html="renderedContent"
        ></div>
        <div v-else-if="isStreaming" class="streaming-placeholder">
          思考中...
        </div>
        <div v-else class="empty-content">
          暂无内容
        </div>

        <div v-if="hasSources" class="message-sources">
          <el-collapse>
            <el-collapse-item title="引用来源">
              <ul class="sources-list">
                <li v-for="(source, idx) in sources" :key="idx" class="source-item">
                  <a
                    v-if="source.url"
                    :href="source.url"
                    target="_blank"
                    rel="noopener"
                  >
                    {{ source.title || source.url }}
                  </a>
                  <span v-else>{{ source.title || `来源 ${idx + 1}` }}</span>
                </li>
              </ul>
            </el-collapse-item>
          </el-collapse>
        </div>
      </div>

      <div class="message-actions">
        <el-button
          text
          size="small"
          :icon="CopyDocument"
          @click="copyContent"
        >
          复制
        </el-button>
        <span class="message-time">{{ formattedTime }}</span>
      </div>
    </div>

    <div v-if="message.role === 'user'" class="message-avatar">
      <el-avatar :size="32" icon="UserFilled" />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { CopyDocument } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { renderMarkdown } from '../../utils/markdown'

const props = defineProps({
  message: {
    type: Object,
    required: true
  }
})

const isStreaming = computed(() => {
  return props.message.role === 'assistant' && !props.message.content && !props.message.error
})

const renderedContent = computed(() => {
  if (!props.message.content) return ''
  try {
    return renderMarkdown(props.message.content)
  } catch {
    return props.message.content
  }
})

const hasSources = computed(() => {
  if (!props.message.metadata_json) return false
  try {
    const meta = typeof props.message.metadata_json === 'string'
      ? JSON.parse(props.message.metadata_json)
      : props.message.metadata_json
    return meta.sources && meta.sources.length > 0
  } catch {
    return false
  }
})

const sources = computed(() => {
  try {
    const meta = typeof props.message.metadata_json === 'string'
      ? JSON.parse(props.message.metadata_json)
      : props.message.metadata_json
    return meta.sources || []
  } catch {
    return []
  }
})

const formattedTime = computed(() => {
  if (!props.message.created_at) return ''
  const d = new Date(props.message.created_at)
  return d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
})

async function copyContent() {
  try {
    await navigator.clipboard.writeText(props.message.content || '')
    ElMessage.success('已复制到剪贴板')
  } catch {
    // Fallback for older browsers
    const textarea = document.createElement('textarea')
    textarea.value = props.message.content || ''
    document.body.appendChild(textarea)
    textarea.select()
    document.execCommand('copy')
    document.body.removeChild(textarea)
    ElMessage.success('已复制到剪贴板')
  }
}
</script>

<style scoped>
.chat-message {
  display: flex;
  gap: 12px;
  padding: 8px 0;
  max-width: 100%;
}

.message-user {
  flex-direction: row-reverse;
}

.message-body {
  max-width: 75%;
  min-width: 80px;
}

.message-content {
  padding: 12px 16px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.6;
}

.message-user .message-content {
  background: #409eff;
  color: #fff;
}

.message-user .message-content :deep(a) {
  color: #fff;
  text-decoration: underline;
}

.message-user .message-content :deep(code) {
  background: rgba(255, 255, 255, 0.15);
  color: #fff;
}

.message-user .message-content :deep(pre) {
  background: rgba(0, 0, 0, 0.2);
}

.message-assistant .message-content {
  background: #fff;
  color: #303133;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
}

.message-avatar {
  flex-shrink: 0;
  padding-top: 4px;
}

.streaming-placeholder {
  color: #909399;
  font-style: italic;
}

.empty-content {
  color: #c0c4cc;
}

.message-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 4px;
  padding: 0 4px;
  opacity: 0;
  transition: opacity 0.2s;
}

.chat-message:hover .message-actions {
  opacity: 1;
}

.message-time {
  font-size: 11px;
  color: #c0c4cc;
}

.message-sources {
  margin-top: 12px;
  border-top: 1px solid #ebeef5;
  padding-top: 8px;
}

.message-sources :deep(.el-collapse) {
  border: none;
  --el-collapse-header-bg-color: transparent;
  --el-collapse-content-bg-color: transparent;
}

.message-sources :deep(.el-collapse-item__header) {
  font-size: 12px;
  color: #909399;
  border: none;
  height: 32px;
  line-height: 32px;
}

.message-sources :deep(.el-collapse-item__wrap) {
  border: none;
}

.sources-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.source-item {
  font-size: 12px;
  padding: 2px 0;
}

.source-item a {
  color: #409eff;
  text-decoration: none;
}

.source-item a:hover {
  text-decoration: underline;
}
</style>