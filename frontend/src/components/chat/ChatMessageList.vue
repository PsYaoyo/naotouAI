<template>
  <div class="message-list" ref="listContainer" @scroll="handleScroll">
    <div v-if="loading" class="list-loading">
      <LoadingSpinner text="加载消息中..." />
    </div>

    <template v-else>
      <ChatMessage
        v-for="message in messages"
        :key="message.id"
        :message="message"
      />

      <div v-if="streaming && lastMessageIsAssistant" class="typing-indicator">
        <span class="typing-dot"></span>
        <span class="typing-dot"></span>
        <span class="typing-dot"></span>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted } from 'vue'
import ChatMessage from './ChatMessage.vue'
import LoadingSpinner from '../common/LoadingSpinner.vue'

const props = defineProps({
  messages: {
    type: Array,
    default: () => []
  },
  streaming: {
    type: Boolean,
    default: false
  },
  loading: {
    type: Boolean,
    default: false
  }
})

const listContainer = ref(null)
const shouldAutoScroll = ref(true)

const lastMessageIsAssistant = computed(() => {
  if (props.messages.length === 0) return false
  const last = props.messages[props.messages.length - 1]
  return last.role === 'assistant' && !last.content
})

// Auto-scroll to bottom when messages change or during streaming
watch(
  () => props.messages.length,
  () => {
    if (shouldAutoScroll.value) {
      scrollToBottom()
    }
  }
)

watch(
  () => {
    const last = props.messages[props.messages.length - 1]
    return last?.content
  },
  () => {
    if (shouldAutoScroll.value && props.streaming) {
      scrollToBottom()
    }
  }
)

function scrollToBottom() {
  nextTick(() => {
    if (listContainer.value) {
      listContainer.value.scrollTop = listContainer.value.scrollHeight
    }
  })
}

function handleScroll() {
  if (!listContainer.value) return
  const { scrollTop, scrollHeight, clientHeight } = listContainer.value
  // If user is within 100px of bottom, enable auto-scroll
  shouldAutoScroll.value = scrollHeight - scrollTop - clientHeight < 100
}

onMounted(() => {
  scrollToBottom()
})
</script>

<style scoped>
.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.list-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
}

.typing-indicator {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 12px 16px;
}

.typing-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #909399;
  animation: typing 1.4s infinite ease-in-out;
}

.typing-dot:nth-child(1) { animation-delay: 0s; }
.typing-dot:nth-child(2) { animation-delay: 0.2s; }
.typing-dot:nth-child(3) { animation-delay: 0.4s; }

@keyframes typing {
  0%, 80%, 100% {
    transform: scale(0.6);
    opacity: 0.4;
  }
  40% {
    transform: scale(1);
    opacity: 1;
  }
}
</style>