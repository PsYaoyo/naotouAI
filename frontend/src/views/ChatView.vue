<template>
  <div class="chat-view">
    <ChatHeader
      @update:model="handleModelChange"
      @update:title="handleTitleChange"
    />

    <div class="chat-body">
      <ChatEmpty
        v-if="messages.length === 0 && !loading"
        :suggestions="suggestedQuestions"
        @select-suggestion="handleSuggestion"
      />

      <ChatMessageList
        v-else
        :messages="messages"
        :streaming="streaming"
        :loading="loading"
      />
    </div>

    <ChatInput
      :disabled="streaming"
      :sending="streaming"
      @send="handleSend"
    />
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ChatHeader from '../components/chat/ChatHeader.vue'
import ChatMessageList from '../components/chat/ChatMessageList.vue'
import ChatInput from '../components/chat/ChatInput.vue'
import ChatEmpty from '../components/chat/ChatEmpty.vue'
import { useChat } from '../composables/useChat'
import { useConversation } from '../composables/useConversation'

const route = useRoute()
const router = useRouter()
const { messages, streaming, send, stop, loadMessages, clear } = useChat()
const { select, fetchAll: fetchConversations, activeConversationId } = useConversation()

const loading = ref(false)
const currentModel = ref('default')

const suggestedQuestions = [
  '请帮我总结一下这篇文档的主要内容',
  '如何优化数据库查询性能？',
  '用 Python 写一个简单的 Web 爬虫',
  '解释一下 RESTful API 的设计原则'
]

// Watch for route param changes to load conversation
watch(
  () => route.params.conversationId,
  async (newId, oldId) => {
    if (newId) {
      if (!oldId) { select(newId); return }
      loading.value = true
      select(newId)
      try {
        await loadMessages(newId)
      } catch (err) {
        console.error('Failed to load conversation:', err)
      } finally {
        loading.value = false
      }
    } else {
      select(null)
      clear()
    }
  },
  { immediate: true }
)

onMounted(async () => {
  await fetchConversations()
})

async function handleSend(content) {
  try {
    await send(content)
    // 如果刚创建了新会话，跳转到该会话路由
    if (activeConversationId.value && !route.params.conversationId) {
      router.push(`/chat/${activeConversationId.value}`)
    }
  } catch (err) {
    console.error('Failed to send message:', err)
  }
}

function handleSuggestion(question) {
  handleSend(question)
}

function handleModelChange(model) {
  currentModel.value = model
}

function handleTitleChange() {
  // Title change handled by ChatHeader internally
}
</script>

<style scoped>
.chat-view {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #f5f5f5;
}

.chat-body {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}
</style>