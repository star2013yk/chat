<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Refresh } from '@element-plus/icons-vue'
import { createModelConfig, listModelConfigs, listModels, updateModelConfig, updateModelConfigEnabled, useDefaultConfig } from '../api/model'

const rows = ref([])
const models = ref([])
const loading = ref(false)
const open = ref(false)
const saving = ref(false)
const editingId = ref(null)
const search = reactive({ name: '', modelName: '', enabled: null })
const form = reactive(blank())
const pagination = reactive({ page: 1, pageSize: 10, total: 0 })

onMounted(() => {
  load()
  loadModels()
})

function blank() {
  return {
    modelId: null,
    name: '',
    enabled: true,
    systemPrompt: '',
    temperature: 0.7,
    topP: null,
    maxTokens: null
  }
}

function rowIndex(index) {
  return (pagination.page - 1) * pagination.pageSize + index + 1
}

async function loadModels() {
  try {
    const data = await listModels({ current: 1, size: 100 })
    models.value = data.records || []
  } catch (error) {
    ElMessage.error(error.message || '无法读取模型')
  }
}

async function load() {
  loading.value = true
  try {
    const data = await listModelConfigs({
      current: pagination.page,
      size: pagination.pageSize,
      name: search.name,
      modelName: search.modelName,
      enabled: search.enabled
    })
    rows.value = data.records || []
    pagination.total = data.total || 0
  } catch (error) {
    ElMessage.error(error.message || '无法读取模型配置')
  } finally {
    loading.value = false
  }
}

function searchPage() {
  pagination.page = 1
  load()
}

function reset() {
  search.name = ''
  search.modelName = ''
  search.enabled = null
  searchPage()
}

function onPageSize() {
  pagination.page = 1
  load()
}

function startCreate() {
  Object.assign(form, blank())
  editingId.value = null
  open.value = true
}

function startEdit(row) {
  Object.assign(form, {
    modelId: row.modelId,
    name: row.name || '',
    enabled: row.enabled,
    systemPrompt: row.systemPrompt || '',
    temperature: row.temperature ?? 0.7,
    topP: row.topP,
    maxTokens: row.maxTokens
  })
  editingId.value = row.id
  open.value = true
}

async function setDefault(row) {
  try {
    await useDefaultConfig(row.id)
    ElMessage.success('已设为默认配置，并写入 Redis')
    await load()
  } catch (error) {
    ElMessage.error(error.message || '设置默认配置失败')
  }
}

async function toggleEnabled(row) {
  const enabled = !row.enabled
  try {
    await updateModelConfigEnabled(row.id, enabled)
    ElMessage.success(enabled ? '已启用' : '已禁用')
    await load()
  } catch (error) {
    ElMessage.error(error.message || '状态修改失败')
  }
}

async function save() {
  if (form.modelId == null || !form.name.trim() || !form.systemPrompt.trim() || form.temperature == null) {
    ElMessage.warning('请选择模型，并填写配置名称、系统提示词和温度')
    return
  }
  saving.value = true
  const body = {
    modelId: form.modelId,
    name: form.name.trim(),
    enabled: form.enabled,
    systemPrompt: form.systemPrompt.trim(),
    temperature: Number(form.temperature),
    topP: form.topP,
    maxTokens: form.maxTokens
  }
  try {
    if (editingId.value == null) {
      await createModelConfig(body)
      ElMessage.success('已新增')
    } else {
      await updateModelConfig(editingId.value, body)
      ElMessage.success('已保存')
    }
    open.value = false
    await load()
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="model-page">
    <el-card shadow="never" class="filter-card">
      <el-form class="filter-form" inline @submit.prevent>
        <el-form-item label="配置名称">
          <el-input v-model="search.name" clearable placeholder="配置名称" style="width: 180px" @keyup.enter="searchPage" />
        </el-form-item>
        <el-form-item label="模型">
          <el-input v-model="search.modelName" clearable placeholder="模型名称" style="width: 180px" @keyup.enter="searchPage" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="search.enabled" clearable placeholder="全部" style="width: 140px">
            <el-option label="启用" :value="true" />
            <el-option label="停用" :value="false" />
          </el-select>
        </el-form-item>
        <el-form-item class="filter-actions">
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="searchPage">搜索</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="panel-card">
      <template #header>
        <div class="panel-head">
          <span>模型配置列表</span>
          <div class="panel-tools">
            <el-button type="primary" :icon="Plus" @click="startCreate">创建</el-button>
            <el-button :icon="Refresh" @click="load" />
          </div>
        </div>
      </template>
      <el-table v-loading="loading" :data="rows" row-key="id" border>
        <el-table-column label="序号" width="70" align="center">
          <template #default="{ $index }">{{ rowIndex($index) }}</template>
        </el-table-column>
        <el-table-column prop="name" label="配置名称" min-width="140" />
        <el-table-column prop="modelName" label="模型" width="140" />
        <el-table-column prop="systemPrompt" label="系统提示词" min-width="240" show-overflow-tooltip />
        <el-table-column prop="temperature" label="温度" width="80" align="center" />
        <el-table-column label="核采样" width="90" align="center">
          <template #default="{ row }">{{ row.topP ?? '—' }}</template>
        </el-table-column>
        <el-table-column label="最大 token" width="110" align="center">
          <template #default="{ row }">{{ row.maxTokens ?? '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'info'" size="small">{{ row.enabled ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="默认" width="80" align="center">
          <template #default="{ row }">{{ row.defaulted ? '是' : '否' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="260" align="center">
          <template #default="{ row }">
            <el-button link :type="row.enabled ? 'warning' : 'success'" @click="toggleEnabled(row)">{{ row.enabled ? '禁用' : '启用' }}</el-button>
            <el-button link type="primary" @click="startEdit(row)">编辑</el-button>
            <el-button link type="primary" :disabled="!row.enabled || row.defaulted" @click="setDefault(row)">设为默认配置</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.pageSize"
          :total="pagination.total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="load"
          @size-change="onPageSize"
        />
      </div>
    </el-card>

    <el-drawer v-model="open" :title="editingId == null ? '创建配置' : '编辑配置'" size="520px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="关联模型">
          <el-select v-model="form.modelId" placeholder="选择模型" style="width: 100%">
            <el-option v-for="item in models" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="配置名称">
          <el-input v-model="form.name" maxlength="64" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" />
        </el-form-item>
        <el-form-item label="系统提示词">
          <el-input v-model="form.systemPrompt" type="textarea" :autosize="{ minRows: 4, maxRows: 8 }" />
        </el-form-item>
        <el-form-item label="温度">
          <el-input-number v-model="form.temperature" :min="0" :max="2" :step="0.1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="核采样概率">
          <el-input-number v-model="form.topP" :min="0" :max="1" :step="0.1" style="width: 100%" placeholder="不设置" />
        </el-form-item>
        <el-form-item label="最大 token">
          <el-input-number v-model="form.maxTokens" :min="1" :precision="0" style="width: 100%" placeholder="不限制" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="open = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-drawer>
  </div>
</template>
