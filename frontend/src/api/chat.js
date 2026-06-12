import request from '../utils/request'
import { getToken } from '../utils/token'

/**
 * Get paginated list of conversations.
 * @param {Object} params - Query parameters.
 * @returns {Promise}
 */
export function getConversations(params) {
  return request.get('/conversations', { params })
}

/**
 * Create a new conversation.
 * @param {Object} data - { title }
 * @returns {Promise}
 */
export function createConversation(data) {
  return request.post('/conversations', data)
}

/**
 * Get a single conversation by ID.
 * @param {string|number} id
 * @returns {Promise}
 */
export function getConversation(id) {
  if (id == null || id === 'undefined') return Promise.reject(new Error('Invalid id'))
  return request.get(`/conversations/${id}`)
}

/**
 * Delete a conversation.
 * @param {string|number} id
 * @returns {Promise}
 */
export function deleteConversation(id) {
  if (id == null || id === 'undefined') return Promise.reject(new Error('Invalid id'))
  return request.delete(`/conversations/${id}`)
}

/**
 * Update a conversation.
 * @param {string|number} id
 * @param {Object} data - { title }
 * @returns {Promise}
 */
export function updateConversation(id, data) {
  return request.put(`/conversations/${id}`, data)
}

/**
 * Get messages for a conversation.
 * @param {string|number} conversationId
 * @param {Object} params - Query parameters (pagination, etc.)
 * @returns {Promise}
 */
export function getMessages(conversationId, params) {
  if (conversationId == null || conversationId === 'undefined') {
    return Promise.resolve({ data: { data: [] } })
  }
  return request.get(`/conversations/${conversationId}/messages`, { params })
}

/**
 * Send a message and receive streaming response via SSE.
 *
 * @param {string|number} conversationId
 * @param {Object} data - { content, knowledge_base_ids }
 * @param {Object} callbacks
 * @param {Function} callbacks.onToken - Called with each token string.
 * @param {Function} callbacks.onDone - Called when streaming finishes with metadata object.
 * @param {Function} callbacks.onError - Called on error with the error object.
 * @returns {{ abort: Function }} An object with an abort() method.
 */
export function sendMessageStream(conversationId, data, callbacks) {
  const { onToken, onDone, onError } = callbacks
  const controller = new AbortController()
  const token = getToken()

  // 防止传 undefined/null
  const safeId = (conversationId != null && conversationId !== 'undefined') ? conversationId : 'new'
  const url = `/api/conversations/${safeId}/messages`

  fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: token ? `Bearer ${token}` : ''
    },
    body: JSON.stringify(data),
    signal: controller.signal
  })
    .then(async (response) => {
      if (!response.ok) {
        const text = await response.text().catch(() => 'Unknown error')
        throw new Error(`HTTP ${response.status}: ${text}`)
      }

      const reader = response.body.getReader()
      const decoder = new TextDecoder()
      let buffer = ''

      while (true) {
        const { done, value } = await reader.read()

        // 先处理可能含数据的 chunk，再处理 done
        if (value) {
          buffer += decoder.decode(value, { stream: true })
          const lines = buffer.split('\n')
          buffer = lines.pop() || ''
          for (const line of lines) {
            if (line.trim()) parseNdjsonLine(line, onToken)
          }
        }

        if (done) {
          // 最后的 buffer 也要处理
          if (buffer.trim()) parseNdjsonLine(buffer, onToken)
          if (onDone) onDone({})
          return
        }
      }

      function parseNdjsonLine(line, fn) {
        try {
          const obj = JSON.parse(line)
          if (obj.t && fn) fn(obj.t)
        } catch {}
      }
    })
    .catch((error) => {
      if (error.name === 'AbortError') return
      if (onError) onError(error)
    })

  return {
    abort: () => controller.abort()
  }
}