export async function fetchEnabledModels() {
  const response = await fetch('/api/models/enabled')
  const data = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(data.message || '无法读取模型')
  }
  return data
}

export async function fetchEnabledConfigs(modelId) {
  const response = await fetch(`/api/models/${modelId}/configs`)
  const data = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(data.message || '无法读取模型配置')
  }
  return data
}

export async function sendMessage(modelId, configId, messages) {
  const response = await fetch('/api/chat', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ modelId, configId, messages })
  })
  const data = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(data.message || '请求失败')
  }
  return data
}
