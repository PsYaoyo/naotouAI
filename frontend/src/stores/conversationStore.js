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
      conversations.value = response.data.data || response.data || []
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
    conversations.value = conversations.value.filter((c) => c.id !== id)

    if (activeConversationId.value === id) {
      activeConversationId.value = conversations.value.length > 0 ? conversations.value[0].id : null
    }
  }

  /**
   * Set the active conversation.
   * @param {string|number} id
   */
  function setActive(id) {
    activeConversationId.value = id
  }

  return {
    // State
    conversations,
    activeConversationId,
    loading,
    // Getters
    activeConversation,
    // Actions
    fetchConversations,
    createConversation,
    deleteConversation,
    setActive
  }
})