import request from '../utils/request'

// ─── Knowledge Bases ───────────────────────────────────────────────

/**
 * Get paginated list of knowledge bases.
 * @param {Object} params - Query parameters.
 * @returns {Promise}
 */
export function getKnowledgeBases(params) {
  return request.get('/knowledge-bases', { params })
}

/**
 * Create a new knowledge base.
 * @param {Object} data - { name, description }
 * @returns {Promise}
 */
export function createKnowledgeBase(data) {
  return request.post('/knowledge-bases', data)
}

/**
 * Get a single knowledge base by ID.
 * @param {string|number} id
 * @returns {Promise}
 */
export function getKnowledgeBase(id) {
  return request.get(`/knowledge-bases/${id}`)
}

/**
 * Update a knowledge base.
 * @param {string|number} id
 * @param {Object} data
 * @returns {Promise}
 */
export function updateKnowledgeBase(id, data) {
  return request.put(`/knowledge-bases/${id}`, data)
}

/**
 * Delete a knowledge base.
 * @param {string|number} id
 * @returns {Promise}
 */
export function deleteKnowledgeBase(id) {
  return request.delete(`/knowledge-bases/${id}`)
}

/**
 * Trigger sync for a knowledge base.
 * @param {string|number} id
 * @returns {Promise}
 */
export function syncKnowledgeBase(id) {
  return request.post(`/knowledge-bases/${id}/sync`)
}

// ─── Documents ──────────────────────────────────────────────────────

/**
 * Get documents for a knowledge base.
 * @param {string|number} kbId
 * @returns {Promise}
 */
export function getDocuments(kbId) {
  return request.get(`/knowledge-bases/${kbId}/documents`)
}

/**
 * Upload a file to a knowledge base.
 * @param {string|number} kbId
 * @param {FormData} formData
 * @returns {Promise}
 */
export function uploadDocument(kbId, formData) {
  return request.post(`/knowledge-bases/${kbId}/documents`, formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

/**
 * Add a document by URL (online doc).
 * @param {string|number} kbId
 * @param {Object} data - { title, sourceType, sourceUrl }
 * @returns {Promise}
 */
export function addDocumentUrl(kbId, data) {
  return request.post(`/knowledge-bases/${kbId}/documents`, data, {
    headers: {
      'Content-Type': 'application/json'
    }
  })
}

/**
 * Delete a document from a knowledge base.
 * @param {string|number} kbId
 * @param {string|number} docId
 * @returns {Promise}
 */
export function deleteDocument(kbId, docId) {
  return request.delete(`/knowledge-bases/${kbId}/documents/${docId}`)
}