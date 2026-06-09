<template>
  <div class="knowledge-view">
    <!-- Left Panel: Knowledge Base List -->
    <div class="kb-panel">
      <div class="kb-panel-header">
        <h3>知识库</h3>
        <el-button type="primary" size="small" :icon="Plus" @click="showCreateDialog = true">
          新建
        </el-button>
      </div>
      <KnowledgeBaseList
        :loading="loading"
        @select="handleSelectKb"
        @edit="handleEditKb"
        @delete="handleDeleteKb"
        @sync="handleSyncKb"
      />
    </div>

    <!-- Right Panel: Document List -->
    <div class="doc-panel">
      <template v-if="selectedKbId && selectedKb?.type === 'CODE'">
        <EmptyState
          title="代码类型知识库"
          description="代码类型知识库，同步后即可使用"
          :icon-size="56"
        />
      </template>
      <template v-else-if="selectedKbId">
        <DocumentListView
          :kb-id="selectedKbId"
          :loading="docLoading"
          @upload="showUploadDialog = true"
          @delete="handleDeleteDoc"
        />
      </template>
      <template v-else>
        <EmptyState
          title="选择一个知识库"
          description="请从左侧列表中选择一个知识库以查看其文档"
          :icon-size="56"
        />
      </template>
    </div>

    <!-- Create/Edit Knowledge Base Dialog -->
    <KnowledgeBaseFormDialog
      v-model:visible="showCreateDialog"
      :edit-data="editingKb"
      @save="handleSaveKb"
      @close="handleCloseKbDialog"
    />

    <!-- Upload Document Dialog -->
    <DocumentUploadDialog
      v-model:visible="showUploadDialog"
      :kb-id="selectedKbId"
      @uploaded="handleDocUploaded"
      @close="showUploadDialog = false"
    />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import KnowledgeBaseList from '../components/chat/KnowledgeBaseList.vue'
import KnowledgeBaseFormDialog from '../components/chat/KnowledgeBaseFormDialog.vue'
import DocumentListView from '../components/chat/DocumentListView.vue'
import DocumentUploadDialog from '../components/chat/DocumentUploadDialog.vue'
import EmptyState from '../components/common/EmptyState.vue'
import { useKnowledgeBase } from '../composables/useKnowledgeBase'
import { confirmDelete } from '../components/common/ConfirmDialog.vue'

const {
  loading,
  fetchAll,
  create,
  update,
  remove,
  sync,
  fetchDocuments,
  removeDoc,
  kbList
} = useKnowledgeBase()

const selectedKbId = ref(null)
const selectedKb = ref(null)
const loadingDocs = ref(false)
const docLoading = ref(false)

// Dialog visibility
const showCreateDialog = ref(false)
const showUploadDialog = ref(false)
const editingKb = ref(null)

// Document data
const currentDocuments = ref([])

onMounted(async () => {
  await fetchAll()
})

// ── Knowledge Base Handlers ──────────────────────────────────────

async function handleSelectKb(kb) {
  selectedKbId.value = kb.id
  selectedKb.value = kb
  docLoading.value = true
  try {
    await fetchDocuments(kb.id)
  } finally {
    docLoading.value = false
  }
}

function handleEditKb(kb) {
  editingKb.value = { ...kb }
  showCreateDialog.value = true
}

async function handleDeleteKb(kb) {
  const confirmed = await confirmDelete(`知识库 "${kb.name}"`)
  if (confirmed) {
    await remove(kb.id)
    if (selectedKbId.value === kb.id) {
      selectedKbId.value = null
      selectedKb.value = null
    }
  }
}

async function handleSyncKb(kb) {
  try {
    kb.syncing = true
    kb.syncFailed = false
    const oldSyncAt = kb.lastSyncAt
    await sync(kb.id)

    // 轮询等待异步同步完成（每2秒检查一次，最多5分钟）
    for (let i = 0; i < 150; i++) {
      await new Promise(r => setTimeout(r, 2000))
      await fetchAll()
      const updated = kbList.value.find(k => k.id === kb.id)
      if (updated && updated.lastSyncAt && updated.lastSyncAt !== oldSyncAt) {
        // 同步完成：刷新文档列表
        kb.syncing = false
        if (selectedKbId.value === kb.id) {
          docLoading.value = true
          await fetchDocuments(kb.id)
          docLoading.value = false
        }
        return
      }
    }
    // 超时
    kb.syncing = false
    kb.syncFailed = true
  } catch (err) {
    console.error('Failed to sync knowledge base:', err)
    kb.syncing = false
    kb.syncFailed = true
  }
}

async function handleSaveKb(data) {
  try {
    if (editingKb.value) {
      await update(editingKb.value.id, data)
    } else {
      await create(data)
    }
    await fetchAll()
    showCreateDialog.value = false
    editingKb.value = null
  } catch (err) {
    console.error('Failed to save knowledge base:', err)
  }
}

function handleCloseKbDialog() {
  showCreateDialog.value = false
  editingKb.value = null
}

// ── Document Handlers ────────────────────────────────────────────

async function handleDocUploaded() {
  showUploadDialog.value = false
  if (selectedKbId.value) {
    docLoading.value = true
    try {
      await fetchDocuments(selectedKbId.value)
    } finally {
      docLoading.value = false
    }
  }
}

async function handleDeleteDoc(doc) {
  const confirmed = await confirmDelete(`文档 "${doc.title || doc.name}"`)
  if (confirmed && selectedKbId.value) {
    await removeDoc(selectedKbId.value, doc.id)
  }
}
</script>

<style scoped>
.knowledge-view {
  display: flex;
  height: 100%;
  background: #f5f5f5;
}

.kb-panel {
  width: 320px;
  min-width: 320px;
  border-right: 1px solid #ebeef5;
  background: #fff;
  display: flex;
  flex-direction: column;
}

.kb-panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #ebeef5;
}

.kb-panel-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.doc-panel {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}
</style>