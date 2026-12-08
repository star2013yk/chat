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
  return fetch(`/api/models?${params.toString()}`).then((response) => read(response, '无法读取模型列表'))
}

export function listEnabledModels() {
  return fetch('/api/models?summary=true').then((response) => read(response, '无法读取模型'))
}

export function testModelConfig(modelId, config, message) {
  return fetch('/api/model-trials/configs', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ modelId, config, message })
  }).then((response) => read(response, '测试失败'))
}

export function testModel(model, message) {
  return fetch('/api/model-trials', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ model, message })
  }).then((response) => read(response, '测试失败'))
}

export function createModel(body) {
  return fetch('/api/models', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }).then((response) => read(response, '保存失败'))
}

export function updateModel(id, body) {
  return fetch(`/api/models/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }).then((response) => read(response, '保存失败'))
}

export function updateModelEnabled(id, enabled) {
  return fetch(`/api/models/${id}`, {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ enabled })
  }).then((response) => read(response, '状态修改失败'))
}

export function loadDefaultModel() {
  return fetch('/api/default').then((response) => read(response, '无法读取 Redis 缓存'))
}

export function useDefaultModel(id) {
  return fetch(`/api/default/${id}`, { method: 'PUT' }).then((response) => read(response, '设置默认模型失败'))
}

export function deleteModel(id) {
  return fetch(`/api/models/${id}`, { method: 'DELETE' }).then((response) => read(response, '删除失败'))
}

export function listModelConfigs(query) {
  const params = new URLSearchParams()
  params.set('current', String(query?.current || 1))
  params.set('size', String(query?.size || 10))
  if (query?.name) {
    params.set('name', query.name)
  }
  if (query?.enabled === true || query?.enabled === false) {
    params.set('enabled', String(query.enabled))
  }
  return fetch(`/api/model-configs?${params.toString()}`).then((response) => read(response, '无法读取模型配置'))
}

export function updateModelConfigEnabled(id, enabled) {
  return fetch(`/api/model-configs/${id}`, {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ enabled })
  }).then((response) => read(response, '状态修改失败'))
}

export function createModelConfig(body) {
  return fetch('/api/model-configs', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }).then((response) => read(response, '保存失败'))
}

export function listModelPrompts(query) {
  const params = new URLSearchParams()
  params.set('current', String(query?.current || 1))
  params.set('size', String(query?.size || 10))
  if (query?.name) {
    params.set('name', query.name)
  }
  return fetch(`/api/model-prompts?${params.toString()}`).then((response) => read(response, '无法读取系统提示词'))
}

export function createModelPrompt(body) {
  return fetch('/api/model-prompts', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }).then((response) => read(response, '保存失败'))
}

export function updateModelPrompt(id, body) {
  return fetch(`/api/model-prompts/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }).then((response) => read(response, '保存失败'))
}

export function deleteModelPrompt(id) {
  return fetch(`/api/model-prompts/${id}`, { method: 'DELETE' }).then((response) => read(response, '删除失败'))
}

export function updateModelConfig(id, body) {
  return fetch(`/api/model-configs/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }).then((response) => read(response, '保存失败'))
}
