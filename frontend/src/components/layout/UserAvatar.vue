<template>
  <div class="user-avatar">
    <el-dropdown trigger="click" @command="handleCommand">
      <div class="user-info">
        <el-avatar :size="36" :src="avatarUrl" icon="UserFilled">
          {{ userInitial }}
        </el-avatar>
        <span class="user-name">{{ displayName }}</span>
      </div>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item command="profile">
            <el-icon><User /></el-icon>
            个人信息
          </el-dropdown-item>
          <el-dropdown-item command="logout" divided>
            <el-icon><SwitchButton /></el-icon>
            退出登录
          </el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { User, SwitchButton } from '@element-plus/icons-vue'
import { useAuth } from '../../composables/useAuth'

const { user, userName, logout } = useAuth()

const displayName = computed(() => {
  return userName.value || '未登录'
})

const avatarUrl = computed(() => {
  return user.value?.avatar || ''
})

const userInitial = computed(() => {
  if (!displayName.value) return 'U'
  return displayName.value.charAt(0).toUpperCase()
})

function handleCommand(command) {
  if (command === 'logout') {
    logout()
  } else if (command === 'profile') {
    // Profile action — currently no-op or could navigate to a profile page
  }
}
</script>

<style scoped>
.user-avatar {
  padding: 20px 16px 12px;
  border-bottom: 1px solid #404040;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 4px;
  border-radius: 8px;
  transition: background 0.2s;
}

.user-info:hover {
  background: #3a3a3a;
}

.user-name {
  font-size: 14px;
  font-weight: 500;
  color: #e0e0e0;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>