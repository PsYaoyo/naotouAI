<template>
  <el-dialog
    :model-value="visible"
    title="上传文档"
    width="500px"
    :close-on-click-modal="false"
    @update:model-value="$emit('update:visible', $event)"
    @close="handleClose"
  >
    <el-tabs v-model="activeTab" type="border-card">
      <!-- Tab 1: File Upload -->
      <el-tab-pane label="上传文件" name="file">
        <div class="upload-section">
          <el-upload
            ref="fileUploadRef"
            class="upload-dragger"
            drag
            :auto-upload="false"
            :limit="10"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
            :file-list="fileList"
            accept=".pdf,.doc,.docx,.txt,.md,.csv,.xlsx,.pptx"
          >
            <el-icon class="upload-icon" :size="48"><UploadFilled /></el-icon>
            <div class="upload-text">
              <p>将文件拖到这里，或<em>点击上传</em></p>
              <p class="upload-hint">支持 PDF, Word, TXT, Markdown, CSV, Excel, PPT；单个文件最大 5MB</p>
            </div>
          </el-upload>
        </div>
      </el-tab-pane>

      <!-- Tab 2: Online Doc URL -->
      <el-tab-pane label="在线文档链接" name="url">
        <div class="url-section">
          <el-form label-position="top">
            <el-form-item label="文档标题">
              <el-input
                v-model="docTitle"
                placeholder="请输入文档标题"
              />
            </el-form-item>
            <el-form-item label="文档链接">
              <el-input
                v-model="docUrl"
                type="textarea"
                :rows="3"
                placeholder="粘贴语雀或腾讯文档链接..."
              />
            </el-form-item>
            <el-form-item label="文档类型">
              <el-select v-model="urlType" style="width: 100%">
                <el-option label="语雀" value="YUQUE" />
                <el-option label="腾讯文档" value="TENCENT_DOC" />
                <el-option label="其他" value="OTHER" />
              </el-select>
            </el-form-item>
          </el-form>
        </div>
      </el-tab-pane>
    </el-tabs>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button
        type="primary"
        :loading="uploading"
        :disabled="!canUpload"
        @click="handleUpload"
      >
        上传
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { UploadFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useKnowledgeBase } from '../../composables/useKnowledgeBase'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  kbId: {
    type: [String, Number],
    default: null
  }
})

const emit = defineEmits(['update:visible', 'uploaded', 'close'])

const activeTab = ref('file')
const uploading = ref(false)

// File upload state
const fileUploadRef = ref(null)
const fileList = ref([])

// URL upload state
const docTitle = ref('')
const docUrl = ref('')
const urlType = ref('YUQUE')

const canUpload = computed(() => {
  if (activeTab.value === 'file') {
    return fileList.value.length > 0
  }
  return docTitle.value.trim().length > 0 && docUrl.value.trim().length > 0
})

const MAX_FILE_SIZE = 5 * 1024 * 1024 // 5MB
const ALLOWED_TYPES = ['.pdf', '.doc', '.docx', '.txt', '.md', '.csv', '.xlsx', '.pptx']

function handleFileChange(file, fileListFiles) {
  // Element Plus 的 on-change 回调第二个参数是完整的文件列表
  // 同步到我们的 fileList
  fileList.value = fileListFiles.filter(f => {
    // 校验文件大小
    if (f.size > MAX_FILE_SIZE) {
      ElMessage.error(`文件 "${f.name}" 超过 5MB 限制`)
      return false
    }
    // 校验文件格式
    const ext = '.' + f.name.split('.').pop().toLowerCase()
    if (!ALLOWED_TYPES.includes(ext)) {
      ElMessage.error(`不支持的文件格式 "${ext}"`)
      return false
    }
    return true
  })
}

function handleFileRemove(file) {
  const index = fileList.value.indexOf(file)
  if (index !== -1) {
    fileList.value.splice(index, 1)
  }
}

async function handleUpload() {
  if (!props.kbId) {
    ElMessage.warning('请先选择知识库')
    return
  }

  uploading.value = true
  try {
    if (activeTab.value === 'file') {
      // Upload files
      const { uploadDoc } = useKnowledgeBase()
      const rawFiles = fileList.value.map((f) => f.raw).filter(Boolean)

      for (const file of rawFiles) {
        const formData = new FormData()
        formData.append('file', file)
        await uploadDoc(props.kbId, formData)
      }

      ElMessage.success(`成功上传 ${rawFiles.length} 个文件`)
    } else {
      // Upload URL as JSON
      const { addDocUrl } = useKnowledgeBase()
      await addDocUrl(props.kbId, {
        title: docTitle.value.trim(),
        sourceType: urlType.value,
        sourceUrl: docUrl.value.trim()
      })

      ElMessage.success('文档链接已添加')
    }

    emit('uploaded')
    handleClose()
  } catch (err) {
    console.error('Upload failed:', err)
    ElMessage.error('上传失败，请重试')
  } finally {
    uploading.value = false
  }
}

function handleClose() {
  emit('update:visible', false)
  emit('close')
  fileList.value = []
  docTitle.value = ''
  docUrl.value = ''
  urlType.value = 'YUQUE'
  activeTab.value = 'file'
}
</script>

<style scoped>
.upload-section {
  padding: 8px 0;
}

.upload-dragger {
  width: 100%;
}

.upload-icon {
  color: #c0c4cc;
  margin-bottom: 8px;
}

.upload-text p {
  font-size: 14px;
  color: #606266;
  margin: 4px 0;
}

.upload-text em {
  color: #409eff;
  font-style: normal;
}

.upload-hint {
  font-size: 12px !important;
  color: #c0c4cc !important;
}

.url-section {
  padding: 8px 0;
}
</style>