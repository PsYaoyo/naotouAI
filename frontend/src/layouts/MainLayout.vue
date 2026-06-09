<template>
  <div class="main-layout">
    <aside class="main-sidebar">
      <AppSidebar />
    </aside>
    <main class="main-content">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import AppSidebar from '../components/layout/AppSidebar.vue'
</script>

<style scoped>
.main-layout {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

.main-sidebar {
  width: 260px;
  min-width: 260px;
  height: 100%;
  background: #2c2c2c;
  display: flex;
  flex-direction: column;
}

.main-content {
  flex: 1;
  height: 100%;
  overflow: hidden;
  background: #f5f5f5;
}
</style>