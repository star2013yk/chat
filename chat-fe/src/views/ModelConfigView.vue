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
  useMessage
} from 'naive-ui'
import { createModelConfig, listModelConfigs, listModels, updateModelConfig, updateModelConfigEnabled, useDefaultConfig } from '../api/model'

const message = useMessage()
const rows = ref([])
const models = ref([])
const loading = ref(false)
const open = ref(false)
const saving = ref(false)
const editingId = ref(null)
const search = reactive({ name: '', modelName: '', enabled: null })
const statusOptions = [
  { label: '启用', value: true },
  { label: '停用', value: false }
]
const form = reactive(blank())
const pagination = reactive({
  page: 1,
  pageSize: 10,
  itemCount: 0,
  showSizePicker: true,
  pageSizes: [10, 20, 50],
  prefix: ({ itemCount }) => `共 ${itemCount} 条`
})

const columns = [
  {
    title: '序号',
    key: 'index',
    width: 64,
    align: 'center',
    render: (_, index) => (pagination.page - 1) * pagination.pageSize + index + 1
  },
  { title: '配置名称', key: 'name', minWidth: 140 },
  { title: '模型', key: 'modelName', width: 140 },
  { title: '系统提示词', key: 'systemPrompt', minWidth: 240, ellipsis: { tooltip: true } },
  { title: '温度', key: 'temperature', width: 80, align: 'center' },
  { title: '核采样', key: 'topP', width: 90, align: 'center', render: (row) => row.topP ?? '—' },
  { title: '最大 token', key: 'maxTokens', width: 110, align: 'center', render: (row) => row.maxTokens ?? '—' },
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
    width: 240,
    align: 'center',
    render: (row) => h(NSpace, { justify: 'center', wrap: false }, {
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
        }, { default: () => '设为默认配置' })
      ]
    })
  }
]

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

async function loadModels() {
  try {
    const data = await listModels({ current: 1, size: 100 })
    models.value = (data.records || []).map((item) => ({ label: item.name, value: item.id }))
  } catch (error) {
    message.error(error.message || '无法读取模型')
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
    pagination.itemCount = data.total || 0
  } catch (error) {
    message.error(error.message || '无法读取模型配置')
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

function onPage(page) {
  pagination.page = page
  load()
}

function onPageSize(size) {
  pagination.pageSize = size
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
    message.success('已设为默认配置，并写入 Redis')
    await load()
  } catch (error) {
    message.error(error.message || '设置默认配置失败')
  }
}

async function toggleEnabled(row) {
  const enabled = !row.enabled
  try {
    await updateModelConfigEnabled(row.id, enabled)
    message.success(enabled ? '已启用' : '已禁用')
    await load()
  } catch (error) {
    message.error(error.message || '状态修改失败')
  }
}

async function save() {
  if (form.modelId == null || !form.name.trim() || !form.systemPrompt.trim() || form.temperature == null) {
    message.warning('请选择模型，并填写配置名称、系统提示词和温度')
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
      message.success('已新增')
    } else {
      await updateModelConfig(editingId.value, body)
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
</script>

<template>
  <div class="model-page">
    <n-card :bordered="false" size="small">
      <n-form inline label-placement="left" :show-feedback="false">
        <n-form-item label="配置名称">
          <n-input v-model:value="search.name" clearable placeholder="配置名称" @keyup.enter="searchPage" />
        </n-form-item>
        <n-form-item label="模型">
          <n-input v-model:value="search.modelName" clearable placeholder="模型名称" @keyup.enter="searchPage" />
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

    <n-card :bordered="false" title="模型配置" size="small">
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
        :scroll-x="1240"
        @update:page="onPage"
        @update:page-size="onPageSize"
      />
    </n-card>

    <n-drawer v-model:show="open" :width="520">
      <n-drawer-content :title="editingId == null ? '新增配置' : '编辑配置'" closable>
        <n-form :model="form" label-placement="left" label-width="110">
          <n-form-item label="关联模型">
            <n-select v-model:value="form.modelId" :options="models" placeholder="选择模型" />
          </n-form-item>
          <n-form-item label="配置名称">
            <n-input v-model:value="form.name" maxlength="64" />
          </n-form-item>
          <n-form-item label="启用">
            <n-switch v-model:value="form.enabled" />
          </n-form-item>
          <n-form-item label="系统提示词">
            <n-input v-model:value="form.systemPrompt" type="textarea" :autosize="{ minRows: 4, maxRows: 8 }" />
          </n-form-item>
          <n-form-item label="温度">
            <n-input-number v-model:value="form.temperature" :min="0" :max="2" :step="0.1" style="width: 100%" />
          </n-form-item>
          <n-form-item label="核采样概率">
            <n-input-number v-model:value="form.topP" clearable :min="0" :max="1" :step="0.1" style="width: 100%" placeholder="不设置" />
          </n-form-item>
          <n-form-item label="最大 token">
            <n-input-number v-model:value="form.maxTokens" clearable :min="1" :precision="0" style="width: 100%" placeholder="不限制" />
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
