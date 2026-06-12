import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import * as chatApi from '../api/chat'

export const useConversationStore = defineStore('conversation', () => {
  // ─── State ────────────────────────────────────────────────────────
  const conversations = ref([])
  const activeConversationId = ref(null)
  const loading = ref(false)

  // ─── Getters ──────────────────────────────────────────────────────
  const activeConversation = computed(() => {
    return conversations.value.find((c) => c.id === activeConversationId.value) || null
  })

  // ─── Actions ──────────────────────────────────────────────────────

  /**
   * Fetch the list of conversations from the server.
   */
  async function fetchConversations() {
    loading.value = true
    try {
      const response = await chatApi.getConversations()
      const raw = response.data.data || response.data || {}
      // Backend returns Page object {records: [...], total: N}
      if (Array.isArray(raw)) {
        conversations.value = raw
      } else if (raw.records && Array.isArray(raw.records)) {
        conversations.value = raw.records
      } else {
        conversations.value = []
      }
    } catch (error) {
      console.error('Failed to fetch conversations:', error)
      conversations.value = []
    } finally {
      loading.value = false
    }
  }

  /**
   * Create a new conversation.
   * @param {string} title
   * @returns {Object} The created conversation.
   */
  async function createConversation(title) {
    const response = await chatApi.createConversation({ title })
    const newConversation = response.data.data || response.data
    conversations.value.unshift(newConversation)
    activeConversationId.value = newConversation.id
    return newConversation
  }

  /**
   * Delete a conversation.
   * @param {string|number} id
   */
  async function deleteConversation(id) {
    await chatApi.deleteConversation(id)
    const wasActive = activeConversationId.value === id
    conversations.value = conversations.value.filter((c) => c.id !== id)

    if (wasActive) {
      activeConversationId.value = null
    } else if (activeConversationId.value !== id && conversations.value.length > 0) {
      // 保持当前活动不变
    }
  }

  /**
   * Set the active conversation.
   * @param {string|number} id
   */
  function setActive(id) {
    activeConversationId.value = id != null ? Number(id) : null
  }

  async function updateConversation(id, data) {
    await chatApi.updateConversation(id, data)
    const conv = conversations.value.find(c => c.id === id)
    if (conv) {
      conv.title = data.title || conv.title
    }
  }

  return {
    conversations,
    activeConversationId,
    loading,
    activeConversation,
    fetchConversations,
    createConversation,
    deleteConversation,
    setActive,
    updateConversation
  }
})