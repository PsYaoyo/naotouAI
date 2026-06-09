<template>
  <div class="conversation-list">
    <div v-if="loading" class="list-loading">
      <el-icon class="is-loading" :size="20"><Loading /></el-icon>
      <span>加载中...</span>
    </div>

    <div v-else-if="conversations.length === 0" class="list-empty">
      <el-icon :size="28"><ChatLineSquare /></el-icon>
      <p>暂无对话</p>
      <p class="empty-tip">点击上方按钮开始新对话</p>
    </div>

    <div v-else class="list-scroll" ref="scrollContainer">
      <ConversationItem
        v-for="conv in conversations"
        :key="conv.id"
        :conversation="conv"
        :active="conv.id === activeConversationId"
        @delete="handleDelete(conv.id)"
      />
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Loading, ChatLineSquare } from '@element-plus/icons-vue'
import ConversationItem from './ConversationItem.vue'
import { useConversation } from '../../composables/useConversation'

const router = useRouter()
const { conversations, activeConversationId, loading, remove } = useConversation()

const scrollContainer = ref(null)

async function handleDelete(id) {
  await remove(id)

  // Navigate to default chat if the active conversation was deleted
  if (activeConversationId.value === null || activeConversationId.value === id) {
    router.push('/chat')
  }
}
</script>

<style scoped>
.conversation-list {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.list-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 24px;
  color: #909399;
  font-size: 13px;
}

.list-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 32px 16px;
  color: #909399;
  text-align: center;
  gap: 8px;
}

.list-empty p {
  margin: 0;
  font-size: 13px;
}

.empty-tip {
  font-size: 12px !important;
  color: #6b6b6b;
}

.list-scroll {
  flex: 1;
  overflow-y: auto;
  padding: 8px 12px;
}
</style>