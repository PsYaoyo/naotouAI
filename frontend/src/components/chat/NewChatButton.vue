<template>
  <el-button
    type="primary"
    :icon="Plus"
    class="new-chat-btn"
    @click="handleCreate"
  >
    新建对话
  </el-button>
</template>

<script setup>
import { Plus } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { useConversation } from '../../composables/useConversation'
import { useChat } from '../../composables/useChat'

const router = useRouter()
const { create } = useConversation()
const { clear } = useChat()

async function handleCreate() {
  try {
    clear()
    const newConv = await create('新对话')
    router.push(`/chat/${newConv.id}`)
  } catch (err) {
    console.error('Failed to create conversation:', err)
  }
}
</script>

<style scoped>
.new-chat-btn {
  width: 100%;
  border-radius: 8px;
}
</style>