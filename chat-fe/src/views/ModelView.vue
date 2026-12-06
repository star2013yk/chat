<script setup>
import { h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NDrawer,
  NDrawerContent,
  NForm,
  NFormItem,
  NInput,
  NInputNumber,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
  useDialog,
  useMessage
} from 'naive-ui'
import { createModel, deleteModel, listModels, updateModel, updateModelEnabled, useDefaultModel } from '../api/model'

const dialog = useDialog()
const message = useMessage()
const rows = ref([])
const loading = ref(false)
const open = ref(false)
const saving = ref(false)
const editingId = ref(null)
const search = reactive({ name: '', modelCode: '', enabled: null })
const form = reactive(blank())
const pagination = reactive({
  page: 1,
  pageSize: 10,
  itemCount: 0,
  showSizePicker: true,
  pageSizes: [10, 20, 50],
  prefix: ({ itemCount }) => `共 ${itemCount} 条`
})

const statusOptions = [
  { label: '启用', value: true },
  { label: '停用', value: false }
]

const columns = [
  {
    title: '序号',
    key: 'index',
    width: 64,
    align: 'center',
    render: (_, index) => (pagination.page - 1) * pagination.pageSize + index + 1
  },
  { title: '名称', key: 'name', minWidth: 120 },
  { title: '模型名', key: 'modelCode', minWidth: 140 },
  { title: '接口地址', key: 'baseUrl', minWidth: 200, ellipsis: { tooltip: true } },
  { title: '上下文窗口', key: 'contextWindow', width: 110, align: 'center' },
  { title: '超时(秒)', key: 'timeoutSeconds', width: 90, align: 'center' },
  {
    title: '状态',
    key: 'enabled',
    width: 90,
    align: 'center',
    render: (row) => h(NTag, { type: row.enabled ? 'success' : 'default', size: 'small' }, { default: () => (row.enabled ? '启用' : '停用') })
  },
  {
    title: '默认',
    key: 'defaulted',
    width: 80,
    align: 'center',
    render: (row) => (row.defaulted ? '是' : '否')
  },
  {
    title: '操作',
    key: 'actions',
    width: 280,
    align: 'center',
    render: (row) => h(NSpace, { justify: 'center' }, {
      default: () => [
        h(NButton, {
          text: true,
          type: row.enabled ? 'warning' : 'success',
          onClick: () => toggleEnabled(row)
        }, { default: () => (row.enabled ? '禁用' : '启用') }),
        h(NButton, { text: true, type: 'primary', onClick: () => startEdit(row) }, { default: () => '编辑' }),
        h(NButton, {
          text: true,
          type: row.enabled && !row.defaulted ? 'primary' : undefined,
          disabled: !row.enabled || row.defaulted,
          onClick: () => setDefault(row)
        }, { default: () => '设为默认' }),
        h(NButton, { text: true, type: 'error', onClick: () => remove(row) }, { default: () => '删除' })
      ]
    })
  }
]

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
    pagination.itemCount = data.total || 0
  } catch (error) {
    message.error(error.message || '无法读取模型列表')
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

function onPage(page) {
  pagination.page = page
  load()
}

function onPageSize(size) {
  pagination.pageSize = size
  pagination.page = 1
  load()
}

async function setDefault(row) {
  try {
    await useDefaultModel(row.id)
    message.success('已设为默认，并写入 Redis')
    await load()
  } catch (error) {
    const text = error.message || '设置默认模型失败'
    if (text.includes('没有默认配置') || text.includes('已停用')) {
      dialog.warning({
        title: '无法设为默认',
        content: text,
        positiveText: '知道了'
      })
      return
    }
    message.error(text)
  }
}

function startCreate() {
  Object.assign(form, blank())
  editingId.value = null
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
  open.value = true
}

async function save() {
  if (!form.name.trim() || !form.modelCode.trim() || !form.baseUrl.trim() || !form.apiKey.trim()) {
    message.warning('请把名称、模型名、接口地址和密钥填完整')
    return
  }
  saving.value = true
  const body = {
    ...form,
    contextWindow: Number(form.contextWindow),
    timeoutSeconds: Number(form.timeoutSeconds),
    remark: form.remark
  }
  try {
    if (editingId.value == null) {
      await createModel(body)
      message.success('已新增')
    } else {
      await updateModel(editingId.value, body)
      message.success('已保存')
    }
    open.value = false
    await load()
  } catch (error) {
    message.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function toggleEnabled(row) {
  const enabled = !row.enabled
  try {
    await updateModelEnabled(row.id, enabled)
    message.success(enabled ? '已启用' : '已禁用')
    await load()
  } catch (error) {
    message.error(error.message || '状态修改失败')
  }
}

function remove(row) {
  dialog.warning({
    title: '删除模型',
    content: `删除「${row.name}」？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteModel(row.id)
        message.success('已删除')
        if (rows.value.length === 1 && pagination.page > 1) {
          pagination.page -= 1
        }
        await load()
      } catch (error) {
        message.error(error.message || '删除失败')
      }
    }
  })
}
</script>

<template>
  <div class="model-page">
    <n-card :bordered="false" size="small">
      <n-form inline label-placement="left" :show-feedback="false">
        <n-form-item label="名称">
          <n-input v-model:value="search.name" clearable placeholder="名称" @keyup.enter="searchPage" />
        </n-form-item>
        <n-form-item label="模型名">
          <n-input v-model:value="search.modelCode" clearable placeholder="模型名" @keyup.enter="searchPage" />
        </n-form-item>
        <n-form-item label="状态">
          <n-select v-model:value="search.enabled" clearable placeholder="全部" :options="statusOptions" style="width: 140px" />
        </n-form-item>
        <n-form-item>
          <n-space>
            <n-button type="primary" @click="searchPage">搜索</n-button>
            <n-button @click="reset">重置</n-button>
          </n-space>
        </n-form-item>
      </n-form>
    </n-card>

    <n-card :bordered="false" title="模型列表" size="small">
      <template #header-extra>
        <n-button type="primary" @click="startCreate">新增</n-button>
      </template>
      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :row-key="(row) => row.id"
        :scroll-x="1360"
        @update:page="onPage"
        @update:page-size="onPageSize"
      />
    </n-card>

    <n-drawer v-model:show="open" :width="440">
      <n-drawer-content :title="editingId == null ? '新增模型' : '编辑模型'" closable>
        <n-form :model="form" label-placement="left" label-width="100">
          <n-form-item label="名称">
            <n-input v-model:value="form.name" maxlength="64" />
          </n-form-item>
          <n-form-item label="模型名">
            <n-input v-model:value="form.modelCode" maxlength="128" placeholder="qwen3-8b" />
          </n-form-item>
          <n-form-item label="接口地址" feedback="填到 /v1 为止即可，带 /chat/completions 也能自动识别">
            <n-input v-model:value="form.baseUrl" maxlength="255" placeholder="http://127.0.0.1:1234/v1" />
          </n-form-item>
          <n-form-item label="密钥">
            <n-input v-model:value="form.apiKey" maxlength="255" />
          </n-form-item>
          <n-form-item label="上下文窗口">
            <n-input-number v-model:value="form.contextWindow" :min="1" :precision="0" style="width: 100%" />
          </n-form-item>
          <n-form-item label="超时(秒)">
            <n-input-number v-model:value="form.timeoutSeconds" :min="1" :precision="0" style="width: 100%" />
          </n-form-item>
          <n-form-item label="启用">
            <n-switch v-model:value="form.enabled" />
          </n-form-item>
          <n-form-item label="备注">
            <n-input v-model:value="form.remark" maxlength="255" type="textarea" :autosize="{ minRows: 2, maxRows: 4 }" />
          </n-form-item>
        </n-form>
        <template #footer>
          <n-space>
            <n-button @click="open = false">取消</n-button>
            <n-button type="primary" :loading="saving" @click="save">保存</n-button>
          </n-space>
        </template>
      </n-drawer-content>
    </n-drawer>
  </div>
</template>
