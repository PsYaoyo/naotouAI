import MarkdownIt from 'markdown-it'
import hljs from 'highlight.js'

const md = new MarkdownIt({
  html: true,
  linkify: true,
  typographer: true,
  breaks: true,
  highlight: function (str, lang) {
    if (lang && hljs.getLanguage(lang)) {
      try {
        return (
          '<pre class="hljs"><code>' +
          hljs.highlight(str, { language: lang, ignoreIllegals: true }).value +
          '</code></pre>'
        )
      } catch {
        // fall through to auto-detection
      }
    }

    try {
      return (
        '<pre class="hljs"><code>' +
        hljs.highlightAuto(str).value +
        '</code></pre>'
      )
    } catch {
      return '<pre class="hljs"><code>' + md.utils.escapeHtml(str) + '</code></pre>'
    }
  }
})

/**
 * Render Markdown text to HTML with syntax highlighting.
 * @param {string} text - The raw markdown text.
 * @returns {string} The rendered HTML string.
 */
export function renderMarkdown(text) {
  if (!text) return ''
  return md.render(text)
}

export default md