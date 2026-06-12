<template>
  <div class="kb-selector">
    <el-select
      :model-value="selectedKb"
      filterable
      placeholder="选择知识库（可选）"
      :loading="loading"
      clearable
      class="kb-select"
      @update:model-value="handleSelect"
      @visible-change="onVisible"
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
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useKnowledgeStore } from '../../stores/knowledgeStore'

const store = useKnowledgeStore()

defineProps({
  loading: { type: Boolean, default: false }
})

const kbList = computed(() => store.kbList)

// 单选：取 selectedKbIds 的第一个
const selectedKb = computed(() =>
  store.selectedKbIds.length > 0 ? store.selectedKbIds[0] : null
)

function handleSelect(kbId) {
  // 单选：替换 selectedKbIds 为单元素数组
  store.selectedKbIds = kbId ? [kbId] : []
}

async function onVisible(visible) {
  if (visible) {
    await store.fetchKnowledgeBases()
  }
}
</script>

<style scoped>
.kb-selector {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.kb-select { width: 100%; }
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