<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh } from '@element-plus/icons-vue'
import { createModelPrompt, deleteModelPrompt, listModelPrompts, updateModelPrompt } from '../api/model'

const rows = ref([])
const loading = ref(false)
const open = ref(false)
const saving = ref(false)
const editingId = ref(null)
const search = reactive({ name: '' })
const form = reactive(blank())
const pagination = reactive({ page: 1, pageSize: 10, total: 0 })

onMounted(load)

function blank() {
  return { name: '', promptContext: '' }
}

function rowIndex(index) {
  return (pagination.page - 1) * pagination.pageSize + index + 1
}

async function load() {
  loading.value = true
  try {
    const data = await listModelPrompts({
      current: pagination.page,
      size: pagination.pageSize,
      name: search.name
    })
    rows.value = data.records || []
    pagination.total = data.total || 0
  } catch (error) {
    ElMessage.error(error.message || '无法读取系统提示词')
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
    name: row.name || '',
    promptContext: row.promptContext || ''
  })
  editingId.value = row.id
  open.value = true
}

function promptBody() {
  if (!form.name.trim() || !form.promptContext.trim()) {
    ElMessage.warning('请填写提示词名称和内容')
    return null
  }
  return {
    name: form.name.trim(),
    promptContext: form.promptContext.trim()
  }
}

async function save() {
  const body = promptBody()
  if (!body) {
    return
  }
  saving.value = true
  try {
    if (editingId.value == null) {
      await createModelPrompt(body)
      ElMessage.success('已新增')
    } else {
      await updateModelPrompt(editingId.value, body)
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

async function remove(row) {
  try {
    await ElMessageBox.confirm(`删除「${row.name}」？`, '删除系统提示词', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await deleteModelPrompt(row.id)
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
        <el-form-item label="提示词名称">
          <el-input v-model="search.name" clearable placeholder="提示词名称" style="width: 180px" @keyup.enter="searchPage" />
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
          <span>系统提示词列表</span>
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
        <el-table-column prop="name" label="提示词名称" min-width="160" />
        <el-table-column prop="promptContext" label="提示词内容" min-width="280" show-overflow-tooltip />
        <el-table-column label="操作" width="140" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="startEdit(row)">编辑</el-button>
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
      :title="editingId == null ? '创建系统提示词' : '编辑系统提示词'"
      width="640px"
      align-center
      append-to-body
    >
      <el-form :model="form" label-width="110px">
        <el-form-item label="提示词名称" required>
          <el-input v-model="form.name" maxlength="64" />
        </el-form-item>
        <el-form-item label="提示词内容" required>
          <el-input
            v-model="form.promptContext"
            type="textarea"
            maxlength="8000"
            show-word-limit
            :autosize="{ minRows: 8, maxRows: 16 }"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="open = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
