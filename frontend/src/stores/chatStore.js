import { defineStore } from 'pinia'
import { ref, reactive, computed } from 'vue'
import * as chatApi from '../api/chat'
import { useConversationStore } from './conversationStore'
import { useKnowledgeStore } from './knowledgeStore'

export const useChatStore = defineStore('chat', () => {
  const messages = ref([])
  const streaming = ref(false)
  const abortController = ref(null)

  const lastAssistantMessage = computed(() => {
    const reversed = [...messages.value].reverse()
    return reversed.find((m) => m.role === 'assistant') || null
  })

  async function sendMessage(content, kbIds = []) {
    const conversationStore = useConversationStore()
    const knowledgeStore = useKnowledgeStore()

    // 如果没有活跃会话，先创建一个
    let conversationId = conversationStore.activeConversationId
    if (!conversationId) {
      const newConv = await conversationStore.createConversation(
        content.slice(0, 50) || '新对话'
      )
      conversationId = newConv.id
    }

    // 添加用户消息
    messages.value.push({
      id: `user-${Date.now()}`,
      role: 'user',
      content,
      created_at: new Date().toISOString()
    })

    // 占位助手消息 — 使用 reactive 确保深度响应
    const assistantMsg = reactive({
      id: `assistant-${Date.now()}`,
      role: 'assistant',
      content: '',
      created_at: new Date().toISOString()
    })
    messages.value.push(assistantMsg)

    streaming.value = true

    const renderQueue = []
      let rendering = false

      async function flushQueue() {
        if (rendering) return
        rendering = true
        while (renderQueue.length > 0) {
          const token = renderQueue.shift()
          assistantMsg.content += token
          await new Promise(r => setTimeout(r, 16)) // ~60fps 逐字渲染
        }
        rendering = false
      }

      const { abort } = chatApi.sendMessageStream(
      conversationId,
      {
        content,
        kbIds: knowledgeStore.selectedKbIds.length > 0 ? knowledgeStore.selectedKbIds : kbIds,
        conversationId
      },
      {
        onToken: (token) => {
          renderQueue.push(token)
          flushQueue()
        },
        onDone: (metadata) => {
          assistantMsg.id = metadata.message_id || assistantMsg.id
          streaming.value = false
          abortController.value = null
        },
        onError: (error) => {
          console.error('Stream error:', error)
          if (!assistantMsg.content) {
            assistantMsg.content = '抱歉，回复生成失败，请重试。'
          }
          assistantMsg.error = true
          streaming.value = false
          abortController.value = null
        }
      }
    )

    abortController.value = abort
  }

  function abortStreaming() {
    if (abortController.value) {
      abortController.value.abort()
      abortController.value = null
    }
    streaming.value = false
  }

  async function loadMessages(conversationId) {
    try {
      const response = await chatApi.getMessages(conversationId)
      const data = response.data.data || response.data
      messages.value = Array.isArray(data) ? data : data.messages || []
    } catch (error) {
      console.error('Failed to load messages:', error)
      messages.value = []
    }
  }

  function clearMessages() {
    messages.value = []
    streaming.value = false
    if (abortController.value) {
      abortController.value.abort()
      abortController.value = null
    }
  }

  return {
    messages, streaming, abortController,
    lastAssistantMessage,
    sendMessage, abortStreaming, loadMessages, clearMessages
  }
})