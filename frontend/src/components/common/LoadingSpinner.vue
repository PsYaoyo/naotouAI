<template>
  <div class="loading-spinner" :class="{ 'is-full-page': fullPage }">
    <el-icon class="spinner-icon" :size="size" :color="color">
      <Loading />
    </el-icon>
    <span v-if="text" class="spinner-text" :style="{ fontSize: textSize }">
      {{ text }}
    </span>
  </div>
</template>

<script setup>
import { Loading } from '@element-plus/icons-vue'

defineProps({
  text: {
    type: String,
    default: ''
  },
  size: {
    type: [Number, String],
    default: 32
  },
  color: {
    type: String,
    default: '#409eff'
  },
  fullPage: {
    type: Boolean,
    default: false
  },
  textSize: {
    type: String,
    default: '13px'
  }
})
</script>

<style scoped>
.loading-spinner {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 24px;
}

.loading-spinner.is-full-page {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(255, 255, 255, 0.8);
  z-index: 2000;
}

.spinner-icon {
  animation: rotate 1s linear infinite;
}

.spinner-text {
  color: #909399;
}

@keyframes rotate {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}
</style>