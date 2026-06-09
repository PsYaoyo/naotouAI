<template>
  <div class="document-list">
    <div class="doc-list-header">
      <h4>文档列表</h4>
      <div class="doc-list-actions">
        <el-button
          v-if="selectedIds.length > 0"
          type="danger"
          size="small"
          :icon="Delete"
          @click="handleBatchDelete"
        >
          批量删除 ({{ selectedIds.length }})
        </el-button>
        <el-button type="primary" size="small" :icon="Upload" @click="$emit('upload')">
          上传文档
        </el-button>
      </div>
    </div>

    <LoadingSpinner v-if="loading" text="加载文档..." />

    <EmptyState
      v-else-if="documents.length === 0"
      title="暂无文档"
      description="点击「上传文档」按钮添加第一个文档"
      :icon-size="40"
    />

    <div v-else class="doc-table-wrapper">
      <el-table
        :data="documents"
        style="width: 100%"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="40" />
        <el-table-column prop="title" label="文档标题" min-width="180">
          <template #default="{ row }">
            <div class="doc-title-cell">
              <el-icon :size="16"><Document /></el-icon>
              <span>{{ row.title || row.name || '未命名文档' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag size="small">{{ row.sourceType || row.type || row.fileType || '未知' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="大小" width="100">
          <template #default="{ row }">
            {{ formatFileSize(row.fileSize || row.size) }}
          </template>
        </el-table-column>
        <el-table-column label="分块数" width="80">
          <template #default="{ row }">
            {{ row.chunkCount || row.chunks_count || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="上传时间" width="160">
          <template #default="{ row }">
            {{ formatDate(row.createdAt || row.created_at) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button
              text
              size="small"
              type="danger"
              :icon="Delete"
              @click="handleDelete(row)"
            />
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { Document, Delete, Upload } from '@element-plus/icons-vue'
import LoadingSpinner from '../common/LoadingSpinner.vue'
import EmptyState from '../common/EmptyState.vue'
import { useKnowledgeBase } from '../../composables/useKnowledgeBase'

defineProps({
  kbId: {
    type: [String, Number],
    default: null
  },
  loading: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['upload', 'delete', 'batch-delete'])

const { documents } = useKnowledgeBase()
const selectedIds = ref([])

function handleSelectionChange(rows) {
  selectedIds.value = rows.map((r) => r.id)
}

function handleDelete(row) {
  emit('delete', row)
}

function handleBatchDelete() {
  emit('batch-delete', [...selectedIds.value])
  selectedIds.value = []
}

function formatFileSize(bytes) {
  if (!bytes && bytes !== 0) return '-'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

function formatDate(dateStr) {
  if (!dateStr) return '-'
  const d = new Date(dateStr)
  return d.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}
</script>

<style scoped>
.document-list {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #fff;
}

.doc-list-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #ebeef5;
  flex-shrink: 0;
}

.doc-list-header h4 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.doc-list-actions {
  display: flex;
  gap: 8px;
}

.doc-table-wrapper {
  flex: 1;
  overflow: auto;
  padding: 0;
}

.doc-title-cell {
  display: flex;
  align-items: center;
  gap: 6px;
}

.doc-title-cell span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>