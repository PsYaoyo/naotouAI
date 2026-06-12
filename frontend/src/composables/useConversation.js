import { computed } from 'vue'
import { useConversationStore } from '../stores/conversationStore'

/**
 * Composable that wraps conversationStore for conversation CRUD operations.
 */
export function useConversation() {
  const conversationStore = useConversationStore()

  const conversations = computed(() => conversationStore.conversations)
  const activeConversationId = computed(() => conversationStore.activeConversationId)
  const activeConversation = computed(() => conversationStore.activeConversation)
  const loading = computed(() => conversationStore.loading)

  /**
   * Fetch all conversations.
   */
  async function fetchAll() {
    return conversationStore.fetchConversations()
  }

  /**
   * Create a new conversation.
   * @param {string} title
   */
  async function create(title) {
    return conversationStore.createConversation(title)
  }

  /**
   * Delete a conversation.
   * @param {string|number} id
   */
  async function remove(id) {
    return conversationStore.deleteConversation(id)
  }

  /**
   * Set the active conversation by ID.
   * @param {string|number} id
   */
  function select(id) {
    conversationStore.setActive(id)
  }

  async function update(id, data) {
    return conversationStore.updateConversation(id, data)
  }

  return {
    conversations,
    activeConversationId,
    activeConversation,
    loading,
    fetchAll,
    create,
    remove,
    select,
    update
  }
}