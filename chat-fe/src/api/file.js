export async function parseFile(file) {
  const body = new FormData()
  body.append('file', file)
  const response = await fetch('/api/files/parse', { method: 'POST', body })
  const data = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(data.message || '无法解析文件')
  }
  return data
}
