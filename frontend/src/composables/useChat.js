import { computed } from 'vue'
import { useChatStore } from '../stores/chatStore'
import { useConversationStore } from '../stores/conversationStore'

export function useChat() {
  const chatStore = useChatStore()
  const conversationStore = useConversationStore()

  const messages = computed(() => chatStore.messages)
  const streaming = computed(() => chatStore.streaming)

  async function send(content) {
    await chatStore.sendMessage(content)
  }

  function stop() {
    chatStore.abortStreaming()
  }

  async function loadMessages(conversationId) {
    await chatStore.loadMessages(conversationId)
  }

  function clear() {
    chatStore.clearMessages()
  }

  return { messages, streaming, send, stop, loadMessages, clear }
}