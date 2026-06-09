<template>
  <el-dialog
    :model-value="visible"
    :title="isEditing ? '编辑知识库' : '新建知识库'"
    width="560px"
    :close-on-click-modal="false"
    @update:model-value="$emit('update:visible', $event)"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
      @submit.prevent
    >
      <el-form-item label="名称" prop="name">
        <el-input
          v-model="form.name"
          placeholder="请输入知识库名称"
          maxlength="50"
          show-word-limit
        />
      </el-form-item>

      <el-form-item label="类型" prop="type">
        <el-select v-model="form.type" style="width: 100%">
          <el-option label="文档" value="DOCUMENT" />
          <el-option label="代码" value="CODE" />
        </el-select>
      </el-form-item>

      <el-form-item label="描述" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="3"
          placeholder="请输入知识库描述（可选）"
          maxlength="200"
          show-word-limit
        />
      </el-form-item>

      <!-- CODE type specific fields -->
      <template v-if="form.type === 'CODE'">
        <el-form-item label="Git 仓库地址（必填）" prop="git_url">
          <el-input
            v-model="form.git_url"
            placeholder="https://github.com/user/repo.git"
          />
        </el-form-item>

        <el-form-item label="分支（必填）" prop="branch">
          <el-input
            v-model="form.branch"
            placeholder="master"
          />
        </el-form-item>

        <el-form-item label="访问令牌（必填）" prop="access_token">
          <el-input
            v-model="form.access_token"
            type="password"
            show-password
            placeholder="Git 访问令牌"
          />
        </el-form-item>
      </template>

      <!-- DOCUMENT type: no additional fields needed -->
      <template v-if="form.type === 'DOCUMENT'">
        <p class="form-hint">文档类型知识库创建后，可在知识库管理页面中上传文档。</p>
      </template>

      <el-form-item label="同步间隔（分钟）" prop="sync_interval">
        <el-input-number
          v-model="form.sync_interval"
          :min="5"
          :max="1440"
          :step="5"
          style="width: 100%"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" :loading="saving" @click="handleSave">
        {{ isEditing ? '保存' : '创建' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, computed } from 'vue'
import { ElMessage } from 'element-plus'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  editData: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['update:visible', 'save', 'close'])

const formRef = ref(null)
const saving = ref(false)

const isEditing = computed(() => !!props.editData)

const defaultForm = {
  name: '',
  type: 'DOCUMENT',
  description: '',
  git_url: '',
  access_token: '',
  branch: '',
  sync_interval: 60
}

const form = reactive({ ...defaultForm })

const rules = {
  name: [
    { required: true, message: '请输入知识库名称', trigger: 'blur' },
    { min: 1, max: 50, message: '名称长度在 1 到 50 个字符', trigger: 'blur' }
  ],
  type: [
    { required: true, message: '请选择类型', trigger: 'change' }
  ],
  git_url: [
    { required: true, message: '请输入 Git 仓库地址', trigger: 'blur' }
  ],
  access_token: [
    { required: true, message: '请输入访问令牌', trigger: 'blur' }
  ],
  branch: [
    { required: true, message: '请指定分支名称', trigger: 'blur' }
  ]
}

// Reset form when dialog opens or editData changes
watch(
  () => props.visible,
  (newVal) => {
    if (newVal) {
      if (props.editData) {
        // Parse configJson for editing
        let config = {}
        try {
          config = JSON.parse(props.editData.configJson || '{}')
        } catch (e) {}

        Object.assign(form, {
          name: props.editData.name || '',
          type: props.editData.type || 'DOCUMENT',
          description: props.editData.description || '',
          git_url: config.git_url || '',
          access_token: '',
          branch: config.branch || 'master',
          sync_interval: props.editData.syncInterval || 60
        })
      } else {
        Object.assign(form, { ...defaultForm })
      }
    }
  }
)

async function handleSave() {
  if (!formRef.value) return

  try {
    await formRef.value.validate()
    saving.value = true

    // Build configJson from type-specific fields
    const config = {}
    if (form.type === 'CODE') {
      config.git_url = form.git_url || ''
      config.access_token = form.access_token || ''
      config.branch = form.branch || 'master'
    }
    // DOCUMENT type: empty config, documents are added after creation

    const data = {
      name: form.name,
      type: form.type,
      description: form.description,
      configJson: JSON.stringify(config),
      syncInterval: form.sync_interval
    }

    emit('save', data)
  } catch (err) {
    if (err !== false) {
      ElMessage.error('请检查表单填写')
    }
  } finally {
    saving.value = false
  }
}

function handleClose() {
  emit('update:visible', false)
  emit('close')
  formRef.value?.resetFields()
  Object.assign(form, { ...defaultForm })
}
</script>

<style scoped>
.form-hint {
  font-size: 13px;
  color: #909399;
  margin: 0 0 8px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 6px;
}
</style>