import { defineStore } from 'pinia'
import { fetchEnabledConfigs, fetchEnabledModels, fetchModelPrompts, sendMessage, sendMessageStream } from '../api/chat'

function clock() {
  const now = new Date()
  return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
}

function conversationState() {
  return {
    models: [],
    modelId: null,
    configs: [],
    configId: null,
    prompts: [],
    promptId: null,
    messages: [],
    exchanges: [],
    sending: false,
    error: ''
  }
}

function conversationActions() {
  return {
    async loadModels() {
      try {
        this.models = await fetchEnabledModels()
        if (!this.models.some((item) => item.id === this.modelId)) {
          this.modelId = this.models[0]?.id ?? null
        }
        await Promise.all([this.loadConfigs(), this.loadPrompts()])
        if (this.models.length === 0) {
          this.error = '还没有启用的模型，先到大模型管理里启用一个'
        }
      } catch (error) {
        this.error = error.message || '无法读取模型'
      }
    },
    async loadConfigs() {
      try {
        this.configs = await fetchEnabledConfigs()
        if (!this.configs.some((item) => item.id === this.configId)) {
          this.configId = this.configs[0]?.id ?? null
        }
      } catch (error) {
        this.configs = []
        this.configId = null
        this.error = error.message || '无法读取模型配置'
      }
    },
    async loadPrompts() {
      try {
        this.prompts = await fetchModelPrompts()
        if (!this.prompts.some((item) => item.id === this.promptId)) {
          this.promptId = null
        }
      } catch (error) {
        this.prompts = []
        this.promptId = null
        this.error = error.message || '无法读取系统提示词'
      }
    },
    async selectModel(id) {
      if (this.sending || id === this.modelId) {
        return
      }
      this.modelId = id
      this.messages = []
      this.exchanges = []
      this.error = ''
    },
    selectConfig(id) {
      if (this.sending || id === this.configId) {
        return
      }
      this.configId = id
      this.messages = []
      this.exchanges = []
      this.error = ''
    },
    selectPrompt(id) {
      if (this.sending || id === this.promptId) {
        return
      }
      this.promptId = id
      this.messages = []
      this.exchanges = []
      this.error = ''
    },
    clear() {
      if (this.sending) {
        return
      }
      this.messages = []
      this.exchanges = []
      this.error = ''
    }
  }
}

function beginTurn(store, text) {
  const content = text.trim()
  if (!content || store.sending || store.modelId == null) {
    return null
  }
  store.error = ''
  store.messages.push({ role: 'user', content, time: clock() })
  store.exchanges.push({
    user: content,
    promptTokens: null,
    completionTokens: null,
    elapsedMs: null,
    pending: true
  })
  store.sending = true
  return {
    content,
    index: store.exchanges.length - 1,
    history: store.messages.map((item) => ({ role: item.role, content: item.content }))
  }
}

function finishExchange(store, index, content, data) {
  store.exchanges[index] = {
    user: content,
    promptTokens: data?.promptTokens ?? null,
    completionTokens: data?.completionTokens ?? null,
    elapsedMs: data?.elapsedMs ?? null,
    pending: false
  }
}

export const useChatStore = defineStore('chat', {
  state: conversationState,
  actions: {
    ...conversationActions(),
    async ask(text) {
      const turn = beginTurn(this, text)
      if (!turn) {
        return
      }
      try {
        const data = await sendMessage(this.modelId, this.configId, this.promptId, turn.history)
        finishExchange(this, turn.index, turn.content, data)
        this.messages.push({ role: 'assistant', content: data.reply || '模型没有返回内容', time: clock() })
      } catch (error) {
        finishExchange(this, turn.index, turn.content, null)
        this.error = error.message || '请求失败'
      } finally {
        this.sending = false
      }
    }
  }
})

export const useStreamChatStore = defineStore('stream-chat', {
  state: conversationState,
  actions: {
    ...conversationActions(),
    async ask(text) {
      const turn = beginTurn(this, text)
      if (!turn) {
        return
      }
      const assistantIndex = this.messages.length
      this.messages.push({ role: 'assistant', content: '', time: clock(), pending: true })
      let queued = ''
      let streamFinished = false
      let waiting = null
      const notify = () => {
        if (waiting) {
          const resolve = waiting
          waiting = null
          resolve()
        }
      }
      // 按帧把已到达的文字写进响应式消息，才能逐字出现
      const pump = (async () => {
        while (!streamFinished || queued.length > 0) {
          if (queued.length === 0) {
            await new Promise((resolve) => {
              if (queued.length > 0 || streamFinished) {
                resolve()
                return
              }
              waiting = resolve
            })
            continue
          }
          const count = queued.length > 200 ? 8 : queued.length > 60 ? 3 : 1
          this.messages[assistantIndex].content += queued.slice(0, count)
          queued = queued.slice(count)
          await new Promise((resolve) => requestAnimationFrame(resolve))
        }
      })()
      try {
        await sendMessageStream(this.modelId, this.configId, this.promptId, turn.history, {
          onDelta: (chunk) => {
            queued += chunk
            notify()
          },
          onDone: (data) => {
            finishExchange(this, turn.index, turn.content, data)
          }
        })
        streamFinished = true
        notify()
        await pump
        this.messages[assistantIndex].pending = false
        if (!this.messages[assistantIndex].content.trim()) {
          this.messages[assistantIndex].content = '模型没有返回内容'
        }
      } catch (error) {
        streamFinished = true
        notify()
        await pump
        const assistant = this.messages[assistantIndex]
        if (assistant) {
          assistant.pending = false
        }
        finishExchange(this, turn.index, turn.content, null)
        this.error = error.message || '请求失败'
        if (assistant && !assistant.content.trim()) {
          this.messages.pop()
        }
      } finally {
        this.sending = false
      }
    }
  }
})
