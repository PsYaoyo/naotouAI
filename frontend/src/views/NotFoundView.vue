<template>
  <div class="not-found-container">
    <el-result
      icon="warning"
      title="404"
      sub-title="页面不存在"
    >
      <template #extra>
        <el-button type="primary" @click="$router.push('/chat')">
          返回聊天
        </el-button>
      </template>
    </el-result>
  </div>
</template>

<script setup>
</script>

<style scoped>
.not-found-container {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: #f5f7fa;
}
</style>