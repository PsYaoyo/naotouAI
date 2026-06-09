<template>
  <!-- Programmatic utility component - no UI rendering needed -->
  <div />
</template>

<script>
import { ElMessageBox } from 'element-plus'

export async function showConfirm(message, options = {}) {
  const {
    title = '提示',
    confirmText = '确定',
    cancelText = '取消',
    type = 'warning'
  } = options

  try {
    await ElMessageBox.confirm(message, title, {
      confirmButtonText: confirmText,
      cancelButtonText: cancelText,
      type
    })
    return true
  } catch {
    return false
  }
}

export async function confirmDelete(itemName = '该项目') {
  return showConfirm(`确定要删除${itemName}吗？此操作不可撤销。`, {
    title: '确认删除',
    confirmText: '删除',
    cancelText: '取消',
    type: 'warning'
  })
}

export default {
  name: 'ConfirmDialog',
  show: showConfirm,
  delete: confirmDelete
}
</script>