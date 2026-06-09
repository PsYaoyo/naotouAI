import { ref } from 'vue'

/**
 * A generic composable for consuming SSE (Server-Sent Events) streams
 * using fetch with ReadableStream and AbortController.
 *
 * Expected SSE event format:
 *   event:DATA
 *   data:<token>
 *
 *   event:DONE
 *   data:<json metadata>
 *
 * @param {string} url - The endpoint URL.
 * @param {Object} body - The JSON body to POST.
 * @param {Object} callbacks
 * @param {Function} callbacks.onToken - Called with each token string from DATA events.
 * @param {Function} callbacks.onDone - Called when DONE event is received, with parsed metadata.
 * @param {Function} callbacks.onError - Called on fetch/stream errors.
 * @returns {{ start: Function, abort: Function }}
 */
export function useSSE(url, body, { onToken, onDone, onError }) {
  const controller = ref(null)
  const isStreaming = ref(false)

  /**
   * Start the SSE stream.
   */
  function start() {
    // Abort any existing stream
    if (controller.value) {
      controller.value.abort()
    }

    controller.value = new AbortController()
    isStreaming.value = true

    fetch(url, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify(body),
      signal: controller.value.signal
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

          const lines = buffer.split('\n')
          buffer = lines.pop() || ''

          let currentEvent = ''
          let currentData = ''

          for (const line of lines) {
            if (line.startsWith('event:')) {
              currentEvent = line.slice(6).trim()
            } else if (line.startsWith('data:')) {
              currentData = line.slice(5).trim()
            } else if (line === '') {
              // End of event
              if (currentEvent === 'DATA' && currentData) {
                if (onToken) onToken(currentData)
              } else if (currentEvent === 'DONE') {
                let metadata = {}
                try {
                  metadata = JSON.parse(currentData)
                } catch {
                  metadata = { raw: currentData }
                }
                isStreaming.value = false
                if (onDone) onDone(metadata)
                return
              } else if (currentEvent === 'ERROR') {
                isStreaming.value = false
                if (onError) onError(new Error(currentData || 'Stream error'))
                return
              }
              currentEvent = ''
              currentData = ''
            }
          }
        }

        // Stream closed without DONE event
        isStreaming.value = false
        if (onDone) onDone({})
      })
      .catch((error) => {
        if (error.name === 'AbortError') return
        isStreaming.value = false
        if (onError) onError(error)
      })
  }

  /**
   * Abort the current SSE stream.
   */
  function abort() {
    if (controller.value) {
      controller.value.abort()
      controller.value = null
    }
    isStreaming.value = false
  }

  return {
    start,
    abort,
    isStreaming,
    controller
  }
}