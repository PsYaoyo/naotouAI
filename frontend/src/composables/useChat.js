import { computed } from 'vue'
import { useChatStore } from '../stores/chatStore'
import { useConversationStore } from '../stores/conversationStore'
import { useKnowledgeStore } from '../stores/knowledgeStore'

/**
 * Composable that wraps chatStore for sending messages, managing streaming,
 * and coordinating with conversations and knowledge bases.
 */
export function useChat() {
  const chatStore = useChatStore()
  const conversationStore = useConversationStore()
  const knowledgeStore = useKnowledgeStore()

  const messages = computed(() => chatStore.messages)
  const streaming = computed(() => chatStore.streaming)
  const lastAssistantMessage = computed(() => chatStore.lastAssistantMessage)

  /**
   * Send a message in the current conversation context.
   * If no conversation is active, creates one first.
   * @param {string} content - The message text.
   */
  async function send(content) {
    // Create a new conversation if none is active
    if (!conversationStore.activeConversationId) {
      const newConv = await conversationStore.createConversation(
        content.slice(0, 50) || '新对话'
      )
      // Attach conversation ID to the message context
      chatStore.messages = []
    }

    const kbIds = knowledgeStore.selectedKbIds
    await chatStore.sendMessage(content, kbIds)
  }

  /**
   * Abort the current streaming response.
   */
  function stop() {
    chatStore.abortStreaming()
  }

  /**
   * Load messages for a specific conversation.
   * @param {string|number} conversationId
   */
  async function loadMessages(conversationId) {
    await chatStore.loadMessages(conversationId)
  }

  /**
   * Clear all current messages.
   */
  function clear() {
    chatStore.clearMessages()
  }

  return {
    messages,
    streaming,
    lastAssistantMessage,
    send,
    stop,
    loadMessages,
    clear
  }
}