<template>
  <div class="chat-input">
    <div class="input-wrapper">
      <el-input
        v-model="inputText"
        type="textarea"
        :rows="1"
        :autosize="{ minRows: 1, maxRows: 6 }"
        placeholder="输入您的问题... (Enter 发送, Shift+Enter 换行)"
        :disabled="disabled"
        resize="none"
        @keydown="handleKeydown"
      />
      <el-button
        type="primary"
        :icon="Promotion"
        :disabled="!canSend"
        :loading="sending"
        class="send-btn"
        @click="handleSend"
      >
        发送
      </el-button>
    </div>

    <div class="input-footer">
      <span class="input-hint">Enter 发送 / Shift+Enter 换行</span>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { Promotion } from '@element-plus/icons-vue'

const props = defineProps({
  disabled: {
    type: Boolean,
    default: false
  },
  sending: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['send'])

const inputText = ref('')

const canSend = computed(() => {
  return inputText.value.trim().length > 0 && !props.disabled && !props.sending
})

function handleSend() {
  if (!canSend.value) return
  const text = inputText.value.trim()
  emit('send', text)
  inputText.value = ''
}

function handleKeydown(event) {
  // Enter without Shift: send
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    handleSend()
  }
}
</script>

<style scoped>
.chat-input {
  padding: 16px 24px;
  background: #fff;
  border-top: 1px solid #ebeef5;
  flex-shrink: 0;
}

.input-wrapper {
  display: flex;
  align-items: flex-end;
  gap: 12px;
}

.input-wrapper :deep(.el-textarea__inner) {
  border-radius: 12px;
  padding: 10px 16px;
  font-size: 14px;
  line-height: 1.6;
  resize: none;
}

.send-btn {
  border-radius: 10px;
  height: 40px;
  flex-shrink: 0;
}

.input-footer {
  margin-top: 6px;
  padding: 0 4px;
}

.input-hint {
  font-size: 11px;
  color: #c0c4cc;
}
</style>