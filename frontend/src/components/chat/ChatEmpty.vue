<template>
  <div class="chat-empty">
    <div class="empty-icon">
      <el-icon :size="64" color="#c0c4cc"><ChatDotRound /></el-icon>
    </div>
    <h2 class="empty-title">开始提问吧</h2>
    <p class="empty-desc">向 AI 助手提问，获取智能回答</p>

    <div v-if="suggestions.length > 0" class="suggestions">
      <p class="suggestions-title">你可以试试：</p>
      <div class="suggestions-list">
        <el-button
          v-for="(q, idx) in suggestions"
          :key="idx"
          class="suggestion-btn"
          plain
          size="large"
          @click="$emit('select-suggestion', q)"
        >
          {{ q }}
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ChatDotRound } from '@element-plus/icons-vue'

defineProps({
  suggestions: {
    type: Array,
    default: () => []
  }
})

defineEmits(['select-suggestion'])
</script>

<style scoped>
.chat-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  padding: 40px;
  text-align: center;
}

.empty-icon {
  margin-bottom: 20px;
}

.empty-title {
  font-size: 22px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}

.empty-desc {
  font-size: 14px;
  color: #909399;
  margin-bottom: 32px;
}

.suggestions {
  max-width: 500px;
  width: 100%;
}

.suggestions-title {
  font-size: 13px;
  color: #909399;
  margin-bottom: 12px;
}

.suggestions-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.suggestion-btn {
  width: 100%;
  justify-content: flex-start;
  border-radius: 10px;
  font-size: 14px;
  height: 48px;
  transition: all 0.2s;
}

.suggestion-btn:hover {
  border-color: #409eff;
  color: #409eff;
  background: #ecf5ff;
}
</style>