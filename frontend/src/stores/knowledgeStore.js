import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import * as knowledgeApi from '../api/knowledge'

export const useKnowledgeStore = defineStore('knowledge', () => {
  // ─── State ────────────────────────────────────────────────────────
  const kbList = ref([])
  const selectedKbIds = ref([])
  const documents = ref([])
  const loading = ref(false)

  // ─── Getters ──────────────────────────────────────────────────────
  const selectedKbs = computed(() => {
    return kbList.value.filter((kb) => selectedKbIds.value.includes(kb.id))
  })

  // ─── Actions ──────────────────────────────────────────────────────

  /**
   * Fetch all knowledge bases.
   */
  async function fetchKnowledgeBases() {
    loading.value = true
    try {
      const response = await knowledgeApi.getKnowledgeBases({ page: 1, size: 999 })
      const raw = response.data.data || response.data || {}
      // Backend returns Page object {records: [...], total: N}, handle both formats
      if (Array.isArray(raw)) {
        kbList.value = raw
      } else if (raw.records && Array.isArray(raw.records)) {
        kbList.value = raw.records
      } else {
        kbList.value = []
      }
    } catch (error) {
      console.error('Failed to fetch knowledge bases:', error)
      kbList.value = []
    } finally {
      loading.value = false
    }
  }

  /**
   * Create a new knowledge base.
   * @param {Object} data - { name, description }
   * @returns {Object} The created knowledge base.
   */
  async function createKB(data) {
    const response = await knowledgeApi.createKnowledgeBase(data)
    const newKB = response.data.data || response.data
    kbList.value.push(newKB)
    return newKB
  }

  /**
   * Update a knowledge base.
   * @param {string|number} id
   * @param {Object} data
   * @returns {Object} The updated knowledge base.
   */
  async function updateKB(id, data) {
    const response = await knowledgeApi.updateKnowledgeBase(id, data)
    const updated = response.data.data || response.data
    const index = kbList.value.findIndex((kb) => kb.id === id)
    if (index !== -1) {
      kbList.value[index] = { ...kbList.value[index], ...updated }
    }
    return updated
  }

  /**
   * Delete a knowledge base.
   * @param {string|number} id
   */
  async function deleteKB(id) {
    await knowledgeApi.deleteKnowledgeBase(id)
    kbList.value = kbList.value.filter((kb) => kb.id !== id)
    selectedKbIds.value = selectedKbIds.value.filter((kbId) => kbId !== id)
  }

  /**
   * Trigger sync for a knowledge base.
   * @param {string|number} id
   */
  async function syncKB(id) {
    await knowledgeApi.syncKnowledgeBase(id)
  }

  /**
   * Fetch documents for a knowledge base.
   * @param {string|number} kbId
   */
  async function fetchDocuments(kbId) {
    loading.value = true
    try {
      const response = await knowledgeApi.getDocuments(kbId)
      documents.value = response.data.data || response.data || []
      // 更新 KB 卡片的文档数
      const kb = kbList.value.find(k => k.id === kbId)
      if (kb) {
        kb.documentCount = Array.isArray(documents.value) ? documents.value.length : 0
      }
    } catch (error) {
      console.error('Failed to fetch documents:', error)
      documents.value = []
    } finally {
      loading.value = false
    }
  }

  /**
   * Upload a document to a knowledge base.
   * @param {string|number} kbId
   * @param {FormData} formData
   * @returns {Object} The uploaded document.
   */
  async function uploadDocument(kbId, formData) {
    const response = await knowledgeApi.uploadDocument(kbId, formData)
    const newDoc = response.data.data || response.data
    documents.value.push(newDoc)
    return newDoc
  }

  /**
   * Add a document by URL (online doc).
   * @param {string|number} kbId
   * @param {Object} data
   * @returns {Object} The added document.
   */
  async function addDocumentUrl(kbId, data) {
    const response = await knowledgeApi.addDocumentUrl(kbId, data)
    const newDoc = response.data.data || response.data
    documents.value.push(newDoc)
    return newDoc
  }

  /**
   * Delete a document from a knowledge base.
   * @param {string|number} kbId
   * @param {string|number} docId
   */
  async function deleteDocument(kbId, docId) {
    await knowledgeApi.deleteDocument(kbId, docId)
    documents.value = documents.value.filter((doc) => doc.id !== docId)
  }

  return {
    // State
    kbList,
    selectedKbIds,
    documents,
    loading,
    // Getters
    selectedKbs,
    // Actions
    fetchKnowledgeBases,
    createKB,
    updateKB,
    deleteKB,
    syncKB,
    fetchDocuments,
    uploadDocument,
    addDocumentUrl,
    deleteDocument
  }
})