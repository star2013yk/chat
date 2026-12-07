async function read(response, fallback) {
  if (response.status === 204) {
    return null
  }
  const data = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(data.message || fallback)
  }
  return data
}

export function listModels(query) {
  const params = new URLSearchParams()
  params.set('current', String(query?.current || 1))
  params.set('size', String(query?.size || 10))
  if (query?.name) {
    params.set('name', query.name)
  }
  if (query?.modelCode) {
    params.set('modelCode', query.modelCode)
  }
  if (query?.enabled === true || query?.enabled === false) {
    params.set('enabled', String(query.enabled))
  }
  return fetch(`/api/admin/models?${params.toString()}`).then((response) => read(response, '无法读取模型列表'))
}

export function createModel(body) {
  return fetch('/api/admin/models', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }).then((response) => read(response, '保存失败'))
}

export function updateModel(id, body) {
  return fetch(`/api/admin/models/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }).then((response) => read(response, '保存失败'))
}

export function updateModelEnabled(id, enabled) {
  return fetch(`/api/admin/models/${id}/enabled`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ enabled })
  }).then((response) => read(response, '状态修改失败'))
}

export function loadDefaultModel() {
  return fetch('/api/admin/default-model').then((response) => read(response, '无法读取 Redis 缓存'))
}

export function useDefaultModel(id) {
  return fetch(`/api/admin/models/${id}/default`, { method: 'PUT' }).then((response) => read(response, '设置默认模型失败'))
}

export function useDefaultConfig(id) {
  return fetch(`/api/admin/model-configs/${id}/default`, { method: 'PUT' }).then((response) => read(response, '设置默认配置失败'))
}

export function deleteModel(id) {
  return fetch(`/api/admin/models/${id}`, { method: 'DELETE' }).then((response) => read(response, '删除失败'))
}

export function listModelConfigs(query) {
  const params = new URLSearchParams()
  params.set('current', String(query?.current || 1))
  params.set('size', String(query?.size || 10))
  if (query?.name) {
    params.set('name', query.name)
  }
  if (query?.modelName) {
    params.set('modelName', query.modelName)
  }
  if (query?.enabled === true || query?.enabled === false) {
    params.set('enabled', String(query.enabled))
  }
  return fetch(`/api/admin/model-configs?${params.toString()}`).then((response) => read(response, '无法读取模型配置'))
}

export function updateModelConfigEnabled(id, enabled) {
  return fetch(`/api/admin/model-configs/${id}/enabled`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ enabled })
  }).then((response) => read(response, '状态修改失败'))
}

export function createModelConfig(body) {
  return fetch('/api/admin/model-configs', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }).then((response) => read(response, '保存失败'))
}

export function updateModelConfig(id, body) {
  return fetch(`/api/admin/model-configs/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }).then((response) => read(response, '保存失败'))
}
