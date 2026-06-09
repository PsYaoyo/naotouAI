<template>
  <div class="chat-header">
    <div class="header-left">
      <el-input
        v-if="isEditingTitle"
        ref="titleInput"
        v-model="editTitle"
        class="title-input"
        size="small"
        @blur="saveTitle"
        @keyup.enter="saveTitle"
      />
      <h2
        v-else
        class="conversation-title"
        @click="startEditTitle"
      >
        {{ displayTitle }}
        <el-icon class="edit-icon" :size="14"><EditPen /></el-icon>
      </h2>
    </div>

    <div class="header-right">
      <div v-if="selectedTags.length > 0" class="header-tags">
        <el-tag
          v-for="kb in selectedTags"
          :key="kb.id"
          size="small"
          type="info"
        >
          {{ kb.name }}
        </el-tag>
      </div>

      <el-select
        :model-value="currentModel"
        class="model-select"
        size="small"
        @update:model-value="handleModelChange"
      >
        <el-option
          v-for="model in modelOptions"
          :key="model.value"
          :label="model.label"
          :value="model.value"
        />
      </el-select>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, nextTick, watch } from 'vue'
import { EditPen } from '@element-plus/icons-vue'
import { useConversation } from '../../composables/useConversation'
import { useKnowledgeBase } from '../../composables/useKnowledgeBase'

const { activeConversation, activeConversationId, update } = useConversation()
const { selectedKbs } = useKnowledgeBase()

const emit = defineEmits(['update:model', 'update:title'])

const isEditingTitle = ref(false)
const editTitle = ref('')
const titleInput = ref(null)

const currentModel = ref('default')

const modelOptions = [
  { label: '默认模型', value: 'default' },
  { label: 'GPT-4o', value: 'gpt-4o' },
  { label: 'Claude 3.5 Sonnet', value: 'claude-3.5-sonnet' },
  { label: 'DeepSeek V3', value: 'deepseek-v3' }
]

const displayTitle = computed(() => {
  return activeConversation.value?.title || '新对话'
})

const selectedTags = computed(() => selectedKbs.value)

watch(activeConversationId, () => {
  editTitle.value = ''
  isEditingTitle.value = false
})

function startEditTitle() {
  editTitle.value = displayTitle.value
  isEditingTitle.value = true
  nextTick(() => {
    titleInput.value?.focus()
  })
}

async function saveTitle() {
  isEditingTitle.value = false
  const trimmed = editTitle.value.trim()
  if (trimmed && trimmed !== displayTitle.value && activeConversation.value) {
    try {
      const { update } = useConversation()
      await update(activeConversation.value.id, { title: trimmed })
    } catch (err) {
      console.error('Failed to update title:', err)
    }
  }
}

function handleModelChange(value) {
  currentModel.value = value
  emit('update:model', value)
}
</script>

<style scoped>
.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 24px;
  background: #fff;
  border-bottom: 1px solid #ebeef5;
  height: 56px;
  flex-shrink: 0;
}

.header-left {
  flex: 1;
  overflow: hidden;
}

.conversation-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.conversation-title:hover {
  color: #409eff;
}

.edit-icon {
  opacity: 0;
  transition: opacity 0.2s;
}

.conversation-title:hover .edit-icon {
  opacity: 1;
}

.title-input {
  max-width: 400px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.header-tags {
  display: flex;
  gap: 4px;
  flex-wrap: nowrap;
}

.model-select {
  width: 180px;
}
</style>