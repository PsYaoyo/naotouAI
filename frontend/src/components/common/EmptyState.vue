<template>
  <div class="empty-state" :class="{ 'is-full-page': fullPage }">
    <el-icon :size="iconSize" :color="iconColor">
      <component :is="icon" />
    </el-icon>
    <h3 v-if="title" class="empty-title">{{ title }}</h3>
    <p v-if="description" class="empty-description">{{ description }}</p>
    <div v-if="$slots.default" class="empty-actions">
      <slot />
    </div>
  </div>
</template>

<script setup>
import { FolderOpened } from '@element-plus/icons-vue'

defineProps({
  icon: {
    type: [Object, String],
    default: () => FolderOpened
  },
  iconSize: {
    type: [Number, String],
    default: 48
  },
  iconColor: {
    type: String,
    default: '#c0c4cc'
  },
  title: {
    type: String,
    default: ''
  },
  description: {
    type: String,
    default: ''
  },
  fullPage: {
    type: Boolean,
    default: false
  }
})
</script>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 24px;
  text-align: center;
}

.empty-state.is-full-page {
  min-height: 400px;
}

.empty-title {
  font-size: 16px;
  font-weight: 600;
  color: #606266;
  margin: 16px 0 8px;
}

.empty-description {
  font-size: 13px;
  color: #909399;
  margin: 0 0 16px;
  max-width: 360px;
}

.empty-actions {
  margin-top: 8px;
}
</style>