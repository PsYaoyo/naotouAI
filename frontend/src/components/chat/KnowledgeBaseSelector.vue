<template>
  <div class="kb-selector">
    <el-select
      :model-value="selectedKbIds"
      multiple
      filterable
      placeholder="选择知识库"
      :loading="loading"
      :clearable="true"
      class="kb-select"
      popper-class="kb-select-popper"
      @update:model-value="handleChange"
      @visible-change="handleVisibleChange"
    >
      <el-option
        v-for="kb in kbList"
        :key="kb.id"
        :label="kb.name"
        :value="kb.id"
      >
        <div class="kb-option">
          <span class="kb-option-name">{{ kb.name }}</span>
          <el-tag size="small" :type="kb.type === 'CODE' ? 'success' : 'warning'">
            {{ kb.type || 'DOCUMENT' }}
          </el-tag>
        </div>
      </el-option>
    </el-select>

    <div v-if="selectedTags.length > 0" class="selected-tags">
      <el-tag
        v-for="kb in selectedTags"
        :key="kb.id"
        closable
        size="small"
        @close="removeKb(kb.id)"
      >
        {{ kb.name }}
      </el-tag>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useKnowledgeBase } from '../../composables/useKnowledgeBase'

defineProps({
  loading: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue'])

const { kbList, selectedKbIds, selectedKbs, toggleSelection } = useKnowledgeBase()

const selectedTags = computed(() => selectedKbs.value)

function handleChange(ids) {
  // Sync store with selected IDs
  const store = useKnowledgeBase()
  // Replace selection
  store.selectedKbIds.splice(0, store.selectedKbIds.length, ...ids)
  emit('update:modelValue', ids)
}

function removeKb(id) {
  const store = useKnowledgeBase()
  const index = store.selectedKbIds.indexOf(id)
  if (index !== -1) {
    store.selectedKbIds.splice(index, 1)
  }
  emit('update:modelValue', [...store.selectedKbIds])
}

function handleVisibleChange(visible) {
  if (visible) {
    const { fetchAll } = useKnowledgeBase()
    fetchAll()
  }
}
</script>

<style scoped>
.kb-selector {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.kb-select {
  width: 100%;
}

:deep(.kb-select .el-input__wrapper) {
  background: #3a3a3a;
  border-color: #4a4a4a;
  box-shadow: none;
}

:deep(.kb-select .el-input__inner) {
  color: #e0e0e0;
}

:deep(.kb-select .el-input__inner::placeholder) {
  color: #909399;
}

.kb-select-popper {
  border: 1px solid #4a4a4a !important;
  background: #333 !important;
}

.selected-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.kb-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
}

.kb-option-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>