import { computed } from 'vue'
import { useKnowledgeStore } from '../stores/knowledgeStore'

/**
 * Composable that wraps knowledgeStore for knowledge base and document operations.
 */
export function useKnowledgeBase() {
  const knowledgeStore = useKnowledgeStore()

  const kbList = computed(() => knowledgeStore.kbList)
  const selectedKbIds = computed(() => knowledgeStore.selectedKbIds)
  const selectedKbs = computed(() => knowledgeStore.selectedKbs)
  const documents = computed(() => knowledgeStore.documents)
  const loading = computed(() => knowledgeStore.loading)

  /**
   * Fetch all knowledge bases.
   */
  async function fetchAll() {
    return knowledgeStore.fetchKnowledgeBases()
  }

  /**
   * Create a new knowledge base.
   * @param {Object} data - { name, description }
   */
  async function create(data) {
    return knowledgeStore.createKB(data)
  }

  /**
   * Update a knowledge base.
   * @param {string|number} id
   * @param {Object} data
   */
  async function update(id, data) {
    return knowledgeStore.updateKB(id, data)
  }

  /**
   * Delete a knowledge base by ID.
   * @param {string|number} id
   */
  async function remove(id) {
    return knowledgeStore.deleteKB(id)
  }

  /**
   * Sync a knowledge base.
   * @param {string|number} id
   */
  async function sync(id) {
    return knowledgeStore.syncKB(id)
  }

  /**
   * Fetch documents for a knowledge base.
   * @param {string|number} kbId
   */
  async function fetchDocuments(kbId) {
    return knowledgeStore.fetchDocuments(kbId)
  }

  /**
   * Upload a document to a knowledge base.
   * @param {string|number} kbId
   * @param {FormData} formData
   */
  async function uploadDoc(kbId, formData) {
    return knowledgeStore.uploadDocument(kbId, formData)
  }

  /**
   * Add a document by URL (online doc).
   * @param {string|number} kbId
   * @param {Object} data - { title, sourceType, sourceUrl }
   */
  async function addDocUrl(kbId, data) {
    return knowledgeStore.addDocumentUrl(kbId, data)
  }

  /**
   * Delete a document from a knowledge base.
   * @param {string|number} kbId
   * @param {string|number} docId
   */
  async function removeDoc(kbId, docId) {
    return knowledgeStore.deleteDocument(kbId, docId)
  }

  /**
   * Toggle a knowledge base selection (for chat context).
   * @param {string|number} kbId
   */
  function toggleSelection(kbId) {
    const index = knowledgeStore.selectedKbIds.indexOf(kbId)
    if (index === -1) {
      knowledgeStore.selectedKbIds.push(kbId)
    } else {
      knowledgeStore.selectedKbIds.splice(index, 1)
    }
  }

  return {
    kbList,
    selectedKbIds,
    selectedKbs,
    documents,
    loading,
    fetchAll,
    create,
    update,
    remove,
    sync,
    fetchDocuments,
    uploadDoc,
    addDocUrl,
    removeDoc,
    toggleSelection
  }
}