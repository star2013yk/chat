export async function fetchEnabledModels() {
  const response = await fetch('/api/models?summary=true')
  const data = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(data.message || '无法读取模型')
  }
  return data
}

export async function fetchModelPrompts() {
  const response = await fetch('/api/model-prompts?summary=true')
  const data = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(data.message || '无法读取系统提示词')
  }
  return data
}

export async function fetchEnabledConfigs() {
  const response = await fetch('/api/model-configs?summary=true')
  const data = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(data.message || '无法读取模型配置')
  }
  return data
}

export async function sendTalk(messages) {
  const response = await fetch('/api/talks', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ messages })
  })
  const data = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(data.message || '请求失败')
  }
  return data
}

export async function sendMessage(modelId, configId, promptId, messages) {
  const response = await fetch('/api/chats', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ modelId, configId, promptId, messages })
  })
  const data = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(data.message || '请求失败')
  }
  return data
}

export async function sendMessageStream(modelId, configId, promptId, messages, handlers) {
  const response = await fetch('/api/chats/streams', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream'
    },
    body: JSON.stringify({ modelId, configId, promptId, messages })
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
