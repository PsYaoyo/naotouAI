import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import * as chatApi from '../api/chat'

export const useChatStore = defineStore('chat', () => {
  // ─── State ────────────────────────────────────────────────────────
  const messages = ref([])
  const streaming = ref(false)
  const abortController = ref(null)

  // ─── Getters ──────────────────────────────────────────────────────
  const lastAssistantMessage = computed(() => {
    const reversed = [...messages.value].reverse()
    return reversed.find((m) => m.role === 'assistant') || null
  })

  // ─── Actions ──────────────────────────────────────────────────────

  /**
   * Send a message and start streaming the response.
   * @param {string} content - The user's message content.
   * @param {string[]} kbIds - Optional knowledge base IDs to reference.
   */
  async function sendMessage(content, kbIds = []) {
    // Add user message to the local list
    const userMessage = {
      id: `user-${Date.now()}`,
      role: 'user',
      content,
      created_at: new Date().toISOString()
    }
    messages.value.push(userMessage)

    // Create a placeholder for the assistant response
    const assistantMessage = {
      id: `assistant-${Date.now()}`,
      role: 'assistant',
      content: '',
      created_at: new Date().toISOString()
    }
    messages.value.push(assistantMessage)

    streaming.value = true

    const { abort } = chatApi.sendMessageStream(
      userMessage.conversationId || null,
      {
        content,
        knowledge_base_ids: kbIds
      },
      {
        onToken: (token) => {
          appendToken(token)
        },
        onDone: (metadata) => {
          finishStreaming(metadata.message_id || assistantMessage.id)
        },
        onError: (error) => {
          console.error('Stream error:', error)
          // Mark the assistant message with the error
          const lastMsg = messages.value[messages.value.length - 1]
          if (lastMsg && lastMsg.role === 'assistant') {
            lastMsg.content = lastMsg.content || '抱歉，回复生成失败，请重试。'
            lastMsg.error = true
          }
          streaming.value = false
          abortController.value = null
        }
      }
    )

    abortController.value = abort
  }

  /**
   * Abort the current streaming response.
   */
  function abortStreaming() {
    if (abortController.value) {
      abortController.value.abort()
      abortController.value = null
    }
    streaming.value = false
  }

  /**
   * Append a token to the last assistant message.
   * @param {string} token
   */
  function appendToken(token) {
    const lastMsg = messages.value[messages.value.length - 1]
    if (lastMsg && lastMsg.role === 'assistant') {
      lastMsg.content += token
    }
  }

  /**
   * Finalize the streaming response.
   * @param {string} messageId - The server-assigned message ID.
   */
  function finishStreaming(messageId) {
    const lastMsg = messages.value[messages.value.length - 1]
    if (lastMsg && lastMsg.role === 'assistant') {
      lastMsg.id = messageId
    }
    streaming.value = false
    abortController.value = null
  }

  /**
   * Load messages for a conversation from the server.
   * @param {string|number} conversationId
   */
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

  /**
   * Clear all messages from the local state.
   */
  function clearMessages() {
    messages.value = []
    streaming.value = false
    if (abortController.value) {
      abortController.value.abort()
      abortController.value = null
    }
  }

  return {
    // State
    messages,
    streaming,
    abortController,
    // Getters
    lastAssistantMessage,
    // Actions
    sendMessage,
    abortStreaming,
    appendToken,
    finishStreaming,
    loadMessages,
    clearMessages
  }
})