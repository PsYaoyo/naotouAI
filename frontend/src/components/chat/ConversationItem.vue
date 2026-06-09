<template>
  <div
    class="conversation-item"
    :class="{ active: active }"
    @click="handleClick"
  >
    <div class="conv-icon">
      <el-icon :size="16"><ChatDotRound /></el-icon>
    </div>
    <div class="conv-content">
      <span class="conv-title">{{ displayTitle }}</span>
      <span class="conv-date">{{ formattedDate }}</span>
    </div>
    <el-popconfirm
      title="确定删除该对话？"
      confirm-button-text="删除"
      cancel-button-text="取消"
      @confirm="handleDelete"
      @click.stop
    >
      <template #reference>
        <el-button
          class="conv-delete-btn"
          :icon="Delete"
          text
          size="small"
          @click.stop
        />
      </template>
    </el-popconfirm>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ChatDotRound, Delete } from '@element-plus/icons-vue'

const props = defineProps({
  conversation: {
    type: Object,
    required: true
  },
  active: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['delete'])
const router = useRouter()

const displayTitle = computed(() => {
  return props.conversation.title || '未命名对话'
})

const formattedDate = computed(() => {
  const date = props.conversation.updated_at || props.conversation.created_at
  if (!date) return ''
  const d = new Date(date)
  const now = new Date()
  const diff = now - d
  const oneDay = 24 * 60 * 60 * 1000

  if (diff < oneDay) {
    return d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  } else if (diff < 7 * oneDay) {
    const days = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
    return days[d.getDay()]
  } else {
    return d.toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
  }
})

function handleClick() {
  router.push(`/chat/${props.conversation.id}`)
}

function handleDelete() {
  emit('delete', props.conversation.id)
}
</script>

<style scoped>
.conversation-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.15s;
  margin-bottom: 2px;
}

.conversation-item:hover {
  background: #3a3a3a;
}

.conversation-item.active {
  background: #409eff22;
  border: 1px solid #409eff44;
}

.conv-icon {
  color: #909399;
  flex-shrink: 0;
}

.conversation-item.active .conv-icon {
  color: #409eff;
}

.conv-content {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.conv-title {
  font-size: 13px;
  color: #e0e0e0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.conversation-item.active .conv-title {
  color: #409eff;
  font-weight: 500;
}

.conv-date {
  font-size: 11px;
  color: #6b6b6b;
  margin-top: 2px;
}

.conv-delete-btn {
  opacity: 0;
  transition: opacity 0.15s;
  color: #909399;
  flex-shrink: 0;
}

.conversation-item:hover .conv-delete-btn {
  opacity: 1;
}

.conv-delete-btn:hover {
  color: #f56c6c;
}
</style>