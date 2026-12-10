<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ChatDotRound, ChatLineRound, Document, Lightning } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import AppShell from '../layouts/AppShell.vue'
import { parseFile } from '../api/file'

const router = useRouter()
const parsing = ref(false)
const filename = ref('')
const content = ref('')

async function onFile(uploadFile) {
  const raw = uploadFile.raw
  if (!raw || parsing.value) {
    return
  }
  parsing.value = true
  filename.value = raw.name
  content.value = ''
  try {
    const data = await parseFile(raw)
    content.value = data.content || '无可提取文本'
  } catch (error) {
    content.value = ''
    ElMessage.error(error.message || '无法解析文件')
  } finally {
    parsing.value = false
  }
}
</script>

<template>
  <AppShell logo="Chat" active="/parse" footer="Chat">
    <template #menu>
      <el-menu-item index="/talk">
        <el-icon><ChatLineRound /></el-icon>
        <span>普通对话</span>
      </el-menu-item>
      <el-menu-item index="/">
        <el-icon><ChatDotRound /></el-icon>
        <span>一次性回答</span>
      </el-menu-item>
      <el-menu-item index="/stream">
        <el-icon><Lightning /></el-icon>
        <span>流式回答</span>
      </el-menu-item>
      <el-menu-item index="/parse">
        <el-icon><Document /></el-icon>
        <span>文件解析</span>
      </el-menu-item>
    </template>
    <template #crumb>对话 / 文件解析</template>
    <template #actions>
      <el-button link @click="router.push('/admin')">后台管理</el-button>
    </template>

    <div class="file-page">
      <el-card v-loading="parsing" shadow="never" class="file-upload">
        <el-upload
          drag
          :auto-upload="false"
          :show-file-list="false"
          :disabled="parsing"
          accept=".md,.markdown,.txt,.pdf,.docx,.xlsx,.pptx,.doc,.xls,.ppt"
          @change="onFile"
        >
          <div class="file-upload-title">把文件拖到这里，或点击上传</div>
          <p class="field-hint">支持 md、txt、pdf、docx、xlsx、pptx，以及旧版 doc、xls、ppt，单个不超过 20MB</p>
        </el-upload>
        <p v-if="filename" class="file-name">当前文件：{{ filename }}</p>
      </el-card>

      <el-card shadow="never" class="file-result">
        <template #header>解析内容</template>
        <el-input
          :model-value="content"
          type="textarea"
          readonly
          resize="none"
          placeholder="上传后在这里显示解析出的文本"
        />
      </el-card>
    </div>
  </AppShell>
</template>
