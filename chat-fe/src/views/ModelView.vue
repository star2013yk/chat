<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh } from '@element-plus/icons-vue'
import { createModel, deleteModel, listModels, testModel, updateModel, updateModelEnabled, useDefaultModel } from '../api/model'

const rows = ref([])
const loading = ref(false)
const open = ref(false)
const saving = ref(false)
const testing = ref(false)
const editingId = ref(null)
const testInput = ref('')
const testOutput = ref('')
const search = reactive({ name: '', modelCode: '', enabled: null })
const form = reactive(blank())
const pagination = reactive({ page: 1, pageSize: 10, total: 0 })

onMounted(load)

function blank() {
  return {
    name: '',
    modelCode: '',
    baseUrl: 'http://127.0.0.1:1234/v1',
    apiKey: 'lm-studio',
    contextWindow: 32768,
    timeoutSeconds: 120,
    enabled: true,
    remark: ''
  }
}

function rowIndex(index) {
  return (pagination.page - 1) * pagination.pageSize + index + 1
}

async function load() {
  loading.value = true
  try {
    const data = await listModels({
      current: pagination.page,
      size: pagination.pageSize,
      name: search.name,
      modelCode: search.modelCode,
      enabled: search.enabled
    })
    rows.value = data.records || []
    pagination.total = data.total || 0
  } catch (error) {
    ElMessage.error(error.message || '无法读取模型列表')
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
  search.modelCode = ''
  search.enabled = null
  searchPage()
}

function onPageSize() {
  pagination.page = 1
  load()
}

async function setDefault(row) {
  try {
    await useDefaultModel(row.id)
    ElMessage.success('已设为默认，并写入 Redis')
    await load()
  } catch (error) {
    const text = error.message || '设置默认模型失败'
    if (text.includes('已停用')) {
      ElMessageBox.alert(text, '无法设为默认', { type: 'warning', confirmButtonText: '知道了' })
      return
    }
    ElMessage.error(text)
  }
}

function startCreate() {
  Object.assign(form, blank())
  editingId.value = null
  testInput.value = ''
  testOutput.value = ''
  open.value = true
}

function startEdit(row) {
  Object.assign(form, {
    name: row.name,
    modelCode: row.modelCode,
    baseUrl: row.baseUrl,
    apiKey: row.apiKey,
    contextWindow: row.contextWindow ?? 32768,
    timeoutSeconds: row.timeoutSeconds ?? 120,
    enabled: row.enabled,
    remark: row.remark || ''
  })
  editingId.value = row.id
  testInput.value = ''
  testOutput.value = ''
  open.value = true
}

function requiredModel() {
  if (!form.name.trim() || !form.modelCode.trim() || !form.baseUrl.trim() || !form.apiKey.trim()) {
    ElMessage.warning('请把名称、模型名、接口地址和密钥填完整')
    return null
  }
  return {
    ...form,
    contextWindow: Number(form.contextWindow),
    timeoutSeconds: Number(form.timeoutSeconds),
    remark: form.remark
  }
}

async function runTest() {
  const model = requiredModel()
  if (!model) {
    return
  }
  if (!testInput.value.trim()) {
    ElMessage.warning('请输入测试信息')
    return
  }
  testing.value = true
  testOutput.value = ''
  try {
    const data = await testModel(model, testInput.value.trim())
    testOutput.value = data.reply || '模型没有返回内容'
  } catch (error) {
    testOutput.value = ''
    ElMessage.error(error.message || '测试失败')
  } finally {
    testing.value = false
  }
}

async function save() {
  const body = requiredModel()
  if (!body) {
    return
  }
  saving.value = true
  try {
    if (editingId.value == null) {
      await createModel(body)
      ElMessage.success('已新增')
    } else {
      await updateModel(editingId.value, body)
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

async function toggleEnabled(row) {
  const enabled = !row.enabled
  try {
    await updateModelEnabled(row.id, enabled)
    ElMessage.success(enabled ? '已启用' : '已禁用')
    await load()
  } catch (error) {
    ElMessage.error(error.message || '状态修改失败')
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`删除「${row.name}」？`, '删除模型', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await deleteModel(row.id)
    ElMessage.success('已删除')
    if (rows.value.length === 1 && pagination.page > 1) {
      pagination.page -= 1
    }
    await load()
  } catch (error) {
    ElMessage.error(error.message || '删除失败')
  }
}
</script>

<template>
  <div class="model-page">
    <el-card shadow="never" class="filter-card">
      <el-form class="filter-form" inline @submit.prevent>
        <el-form-item label="名称">
          <el-input v-model="search.name" clearable placeholder="名称" style="width: 180px" @keyup.enter="searchPage" />
        </el-form-item>
        <el-form-item label="模型名">
          <el-input v-model="search.modelCode" clearable placeholder="模型名" style="width: 180px" @keyup.enter="searchPage" />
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
          <span>模型列表</span>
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
        <el-table-column prop="name" label="名称" min-width="120" />
        <el-table-column prop="modelCode" label="模型名" min-width="140" />
        <el-table-column prop="baseUrl" label="接口地址" min-width="220" show-overflow-tooltip />
        <el-table-column prop="contextWindow" label="上下文窗口" width="120" align="center" />
        <el-table-column prop="timeoutSeconds" label="超时(秒)" width="100" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'info'" size="small">{{ row.enabled ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="默认" width="80" align="center">
          <template #default="{ row }">{{ row.defaulted ? '是' : '否' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="280" align="center">
          <template #default="{ row }">
            <el-button link :type="row.enabled ? 'warning' : 'success'" @click="toggleEnabled(row)">{{ row.enabled ? '禁用' : '启用' }}</el-button>
            <el-button link type="primary" @click="startEdit(row)">编辑</el-button>
            <el-button link type="primary" :disabled="!row.enabled || row.defaulted" @click="setDefault(row)">设为默认</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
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

    <el-dialog
      v-model="open"
      :title="editingId == null ? '创建模型' : '编辑模型'"
      width="960px"
      align-center
      append-to-body
    >
      <div class="model-dialog">
        <el-form :model="form" label-width="100px">
          <el-form-item label="名称" required>
            <el-input v-model="form.name" maxlength="64" />
          </el-form-item>
          <el-form-item label="模型名" required>
            <el-input v-model="form.modelCode" maxlength="128" placeholder="qwen3-8b" />
          </el-form-item>
          <el-form-item label="接口地址" required>
            <el-input v-model="form.baseUrl" maxlength="255" placeholder="http://127.0.0.1:1234/v1" />
            <p class="field-hint">填到 /v1 为止即可，带 /chat/completions 也能自动识别</p>
          </el-form-item>
          <el-form-item label="密钥" required>
            <el-input v-model="form.apiKey" maxlength="255" />
          </el-form-item>
          <el-form-item label="上下文窗口">
            <el-input-number v-model="form.contextWindow" :min="1" :precision="0" style="width: 100%" />
          </el-form-item>
          <el-form-item label="超时(秒)">
            <el-input-number v-model="form.timeoutSeconds" :min="1" :precision="0" style="width: 100%" />
          </el-form-item>
          <el-form-item label="启用">
            <el-switch v-model="form.enabled" />
          </el-form-item>
          <el-form-item label="备注">
            <el-input v-model="form.remark" maxlength="255" type="textarea" :autosize="{ minRows: 2, maxRows: 4 }" />
          </el-form-item>
        </el-form>
        <section class="model-test">
          <div class="model-test-head">
            <span>测试模型</span>
            <el-button type="primary" :loading="testing" @click="runTest">测试模型</el-button>
          </div>
          <el-input
            v-model="testInput"
            type="textarea"
            :autosize="{ minRows: 5, maxRows: 8 }"
            placeholder="输入要发给模型的内容"
          />
          <span class="model-test-label">模型返回</span>
          <el-input
            :model-value="testOutput"
            type="textarea"
            readonly
            :autosize="{ minRows: 6, maxRows: 10 }"
            placeholder="模型返回内容"
          />
        </section>
      </div>
      <template #footer>
        <el-button @click="open = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
