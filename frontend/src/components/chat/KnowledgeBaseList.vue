<template>
  <div class="kb-list">
    <LoadingSpinner v-if="loading" text="加载知识库..." />

    <EmptyState
      v-else-if="kbList.length === 0"
      title="暂无知识库"
      description="点击上方「新建」按钮创建您的第一个知识库"
      :icon-size="40"
    />

    <div v-else class="kb-grid">
      <KnowledgeBaseCard
        v-for="kb in kbList"
        :key="kb.id"
        :kb="kb"
        :selected="kb.id === selectedKbId"
        @click="handleSelect(kb)"
        @edit="handleEdit(kb)"
        @delete="handleDelete(kb)"
        @sync="handleSync(kb)"
      />
    </div>
  </div>
</template>

<script setup>
import KnowledgeBaseCard from './KnowledgeBaseCard.vue'
import LoadingSpinner from '../common/LoadingSpinner.vue'
import EmptyState from '../common/EmptyState.vue'
import { useKnowledgeBase } from '../../composables/useKnowledgeBase'

defineProps({
  loading: {
    type: Boolean,
    default: false
  },
  selectedKbId: {
    type: Number,
    default: null
  }
})

const emit = defineEmits(['select', 'edit', 'delete', 'sync'])

const { kbList } = useKnowledgeBase()

function handleSelect(kb) {
  emit('select', kb)
}

function handleEdit(kb) {
  emit('edit', kb)
}

function handleDelete(kb) {
  emit('delete', kb)
}

function handleSync(kb) {
  emit('sync', kb)
}
</script>

<style scoped>
.kb-list {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.kb-grid {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
</style>