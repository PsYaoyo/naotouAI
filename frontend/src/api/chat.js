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
  return request.get(`/conversations/${id}`)
}

/**
 * Delete a conversation.
 * @param {string|number} id
 * @returns {Promise}
 */
export function deleteConversation(id) {
  return request.delete(`/conversations/${id}`)
}

/**
 * Get messages for a conversation.
 * @param {string|number} conversationId
 * @param {Object} params - Query parameters (pagination, etc.)
 * @returns {Promise}
 */
export function getMessages(conversationId, params) {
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

  const url = `/api/conversations/${conversationId}/messages`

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
        const errorText = await response.text().catch(() => 'Unknown error')
        throw new Error(`HTTP ${response.status}: ${errorText}`)
      }

      const reader = response.body.getReader()
      const decoder = new TextDecoder()
      let buffer = ''

      while (true) {
        const { done, value } = await reader.read()
        if (done) break

        buffer += decoder.decode(value, { stream: true })

        // Parse SSE events from buffer
        const lines = buffer.split('\n')
        // Keep the last partial line in the buffer
        buffer = lines.pop() || ''

        let currentEvent = ''
        let currentData = ''

        for (const line of lines) {
          if (line.startsWith('event:')) {
            currentEvent = line.slice(6).trim()
          } else if (line.startsWith('data:')) {
            currentData = line.slice(5).trim()
          } else if (line === '') {
            // Empty line = end of event
            if (currentEvent === 'DATA' && currentData) {
              if (onToken) onToken(currentData)
            } else if (currentEvent === 'DONE') {
              let metadata = {}
              try {
                metadata = JSON.parse(currentData)
              } catch {
                metadata = { raw: currentData }
              }
              if (onDone) onDone(metadata)
              return
            }
            currentEvent = ''
            currentData = ''
          }
        }
      }

      // Stream ended without a DONE event
      if (onDone) onDone({})
    })
    .catch((error) => {
      if (error.name === 'AbortError') return
      if (onError) onError(error)
    })

  return {
    abort: () => controller.abort()
  }
}