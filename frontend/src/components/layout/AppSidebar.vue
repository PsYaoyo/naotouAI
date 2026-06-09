<template>
  <div class="app-sidebar">
    <!-- Top: User avatar + info -->
    <UserAvatar />

    <div class="sidebar-actions">
      <NewChatButton />
      <KnowledgeBaseSelector
        :loading="kbLoading"
        @update:model-value="handleKbChange"
      />
      <el-button class="kb-manage-btn" text @click="goToKnowledge">
        <el-icon><Setting /></el-icon>
        <span>知识库管理</span>
      </el-button>
    </div>

    <!-- Middle divider -->
    <div class="sidebar-divider" />

    <!-- Bottom: Conversation list (scrollable) -->
    <ConversationList />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Setting } from '@element-plus/icons-vue'
import UserAvatar from './UserAvatar.vue'
import NewChatButton from '../chat/NewChatButton.vue'
import KnowledgeBaseSelector from '../chat/KnowledgeBaseSelector.vue'
import ConversationList from '../chat/ConversationList.vue'
import { useConversation } from '../../composables/useConversation'
import { useKnowledgeBase } from '../../composables/useKnowledgeBase'

const { fetchAll: fetchConversations } = useConversation()
const { fetchAll: fetchKbList, kbList } = useKnowledgeBase()
const router = useRouter()

const kbLoading = ref(false)

function goToKnowledge() {
  router.push('/knowledge')
}

async function handleKbChange(ids) {
  // Selection is handled by KnowledgeBaseSelector via knowledgeStore
  // This callback is for any additional side effects if needed
}

onMounted(async () => {
  kbLoading.value = true
  try {
    await Promise.all([
      fetchConversations(),
      fetchKbList()
    ])
  } finally {
    kbLoading.value = false
  }
})
</script>

<style scoped>
.app-sidebar {
  display: flex;
  flex-direction: column;
  height: 100%;
  color: #e0e0e0;
}

.sidebar-actions {
  padding: 12px 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.sidebar-divider {
  height: 1px;
  background: #404040;
  margin: 0 16px;
}

.kb-manage-btn {
  width: 100%;
  justify-content: flex-start;
  color: #c0c4cc;
  padding: 8px 12px;
  border-radius: 6px;
  margin-top: 4px;
}

.kb-manage-btn:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.1);
}

.kb-manage-btn span {
  margin-left: 6px;
  font-size: 13px;
}
</style>