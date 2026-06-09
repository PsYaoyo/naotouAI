<template>
  <div class="kb-card" :class="{ selected: isSelected }" @click="$emit('click')">
    <div class="kb-card-header">
      <div class="kb-card-title">
        <el-icon :size="18"><Folder /></el-icon>
        <span class="kb-name">{{ kb.name }}</span>
      </div>
      <div class="kb-tags">
        <el-tag size="small" :type="typeTagColor">
          {{ kb.type || 'DOCUMENT' }}
        </el-tag>
        <el-tag v-if="kb.syncing" size="small" type="warning">同步中</el-tag>
        <el-tag v-else-if="kb.syncFailed" size="small" type="danger">同步失败</el-tag>
        <el-tag v-else-if="kb.lastSyncAt" size="small" type="success">已同步</el-tag>
        <el-tag v-else size="small" type="info">未同步</el-tag>
      </div>
    </div>

    <p v-if="kb.description" class="kb-description">{{ kb.description }}</p>

    <div class="kb-card-meta">
      <span class="meta-item">
        <el-icon :size="14"><Document /></el-icon>
        {{ kb.type === 'CODE' ? kb.chunkCount + ' 个分块' : kb.documentCount + ' 个文档' }}
      </span>
    </div>

    <div class="kb-card-actions">
      <el-button text size="small" :icon="Refresh" :loading="kb.syncing" @click.stop="$emit('sync')">
        同步
      </el-button>
      <el-button text size="small" :icon="Edit" @click.stop="$emit('edit')">
        编辑
      </el-button>
      <el-button text size="small" :icon="Delete" type="danger" @click.stop="$emit('delete')">
        删除
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Folder, Document, Timer, Refresh, Edit, Delete } from '@element-plus/icons-vue'

const props = defineProps({
  kb: {
    type: Object,
    required: true
  },
  selected: {
    type: Boolean,
    default: false
  }
})

defineEmits(['click', 'edit', 'delete', 'sync'])

const isSelected = computed(() => props.selected)

const typeTagColor = computed(() => {
  const type = props.kb.type
  if (type === 'CODE') return 'success'
  if (type === 'DOCUMENT') return 'warning'
  return 'info'
})
</script>

<style scoped>
.kb-card {
  border: 1px solid #ebeef5;
  border-radius: 10px;
  padding: 14px 16px;
  cursor: pointer;
  transition: all 0.2s;
  background: #fff;
}
.kb-card:hover {
  border-color: #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.12);
}
.kb-card.selected {
  border-color: #409eff;
  background: #ecf5ff;
}
.kb-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}
.kb-card-title {
  display: flex;
  align-items: center;
  gap: 6px;
  flex: 1;
  overflow: hidden;
  color: #409eff;
}
.kb-name {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.kb-tags {
  display: flex;
  gap: 4px;
  flex-shrink: 0;
}
.kb-description {
  font-size: 12px;
  color: #909399;
  margin: 0 0 10px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.kb-card-meta {
  display: flex;
  gap: 16px;
  margin-bottom: 10px;
}
.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #909399;
}
.kb-card-actions {
  display: flex;
  gap: 4px;
  padding-top: 8px;
  border-top: 1px solid #f0f0f0;
}
</style>