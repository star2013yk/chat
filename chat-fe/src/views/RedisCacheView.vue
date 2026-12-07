<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { loadDefaultModel } from '../api/model'

const loading = ref(false)
const failed = ref(false)
const snapshot = ref(null)

onMounted(load)

async function load() {
  loading.value = true
  try {
    snapshot.value = await loadDefaultModel()
    failed.value = false
  } catch (error) {
    snapshot.value = null
    failed.value = true
    ElMessage.error(error.message || '无法读取 Redis 缓存')
  } finally {
    loading.value = false
  }
}

function text(value) {
  if (value === null || value === undefined || value === '') {
    return '未设置'
  }
  return String(value)
}
</script>

<template>
  <div class="model-page">
    <el-card v-loading="loading" shadow="never" class="panel-card detail-card">
      <template #header>
        <div class="panel-head">
          <span>当前缓存</span>
          <el-button type="primary" @click="load">刷新</el-button>
        </div>
      </template>
      <el-empty v-if="!loading && failed" description="无法读取 Redis 缓存" />
      <el-empty v-else-if="!loading && !snapshot" description="Redis 里还没有默认配置" />
      <el-descriptions v-else-if="snapshot" :column="2" border>
        <el-descriptions-item label="模型主键">{{ snapshot.modelId }}</el-descriptions-item>
        <el-descriptions-item label="配置主键">{{ snapshot.configId }}</el-descriptions-item>
        <el-descriptions-item label="名称">{{ snapshot.name }}</el-descriptions-item>
        <el-descriptions-item label="模型名">{{ snapshot.modelCode }}</el-descriptions-item>
        <el-descriptions-item label="接口地址" :span="2">{{ snapshot.baseUrl }}</el-descriptions-item>
        <el-descriptions-item label="密钥" :span="2">{{ snapshot.apiKey }}</el-descriptions-item>
        <el-descriptions-item label="超时(秒)">{{ text(snapshot.timeoutSeconds) }}</el-descriptions-item>
        <el-descriptions-item label="温度">{{ snapshot.temperature }}</el-descriptions-item>
        <el-descriptions-item label="topP">{{ text(snapshot.topP) }}</el-descriptions-item>
        <el-descriptions-item label="最大 token">{{ text(snapshot.maxTokens) }}</el-descriptions-item>
        <el-descriptions-item label="系统提示词" :span="2">{{ text(snapshot.systemPrompt) }}</el-descriptions-item>
        <el-descriptions-item label="写入时间" :span="2">{{ snapshot.savedAt }}</el-descriptions-item>
      </el-descriptions>
      <p class="field-hint">普通对话使用的是这份缓存。在模型或配置里重新设为默认后，这里才会更新。</p>
    </el-card>
  </div>
</template>
