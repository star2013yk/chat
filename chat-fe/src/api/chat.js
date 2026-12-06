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

export async function decomposeQuestion(question, plannerModelId, plannerConfigId, executorModelId, executorConfigId) {
  const response = await fetch('/api/demo/decompose', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ question, plannerModelId, plannerConfigId, executorModelId, executorConfigId })
  })
  const data = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(data.message || '请求失败')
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

export async function sendMessageStream(modelId, configId, messages, handlers) {
  const response = await fetch('/api/chat/stream', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream'
    },
    body: JSON.stringify({ modelId, configId, messages })
  })
  if (!response.ok || !response.body) {
    const data = await response.json().catch(() => ({}))
    throw new Error(data.message || '请求失败')
  }
  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  while (true) {
    const { value, done } = await reader.read()
    if (done) {
      break
    }
    buffer = consumeSse(buffer + decoder.decode(value, { stream: true }), handlers)
  }
  consumeSse(`${buffer + decoder.decode()}\n\n`, handlers)
}

function consumeSse(buffer, handlers) {
  const parts = buffer.split('\n\n')
  const rest = parts.pop() ?? ''
  for (const part of parts) {
    const data = part
      .split('\n')
      .filter((line) => line.startsWith('data:'))
      .map((line) => line.slice(5).replace(/^ /, ''))
      .join('\n')
    if (!data) {
      continue
    }
    const payload = JSON.parse(data)
    if (payload.type === 'delta' && payload.text) {
      handlers.onDelta(payload.text)
    } else if (payload.type === 'done') {
      handlers.onDone(payload)
    } else if (payload.type === 'error') {
      throw new Error(payload.message || '模型调用失败')
    }
  }
  return rest
}
