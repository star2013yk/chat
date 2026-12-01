import { defineStore } from 'pinia'
import { fetchEnabledConfigs, fetchEnabledModels, sendMessage } from '../api/chat'

function clock() {
  const now = new Date()
  return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
}

export const useChatStore = defineStore('chat', {
  state: () => ({
    models: [],
    modelId: null,
    configs: [],
    configId: null,
    messages: [],
    exchanges: [],
    sending: false,
    error: ''
  }),
  getters: {
    currentModel(state) {
      return state.models.find((item) => item.id === state.modelId) || null
    }
  },
  actions: {
    async loadModels() {
      try {
        this.models = await fetchEnabledModels()
        if (!this.models.some((item) => item.id === this.modelId)) {
          this.modelId = this.models[0]?.id ?? null
        }
        if (this.models.length === 0) {
          this.configs = []
          this.configId = null
          this.error = '还没有启用的模型，先到大模型管理里启用一个'
          return
        }
        await this.loadConfigs()
      } catch (error) {
        this.error = error.message || '无法读取模型'
      }
    },
    async loadConfigs() {
      if (this.modelId == null) {
        this.configs = []
        this.configId = null
        return
      }
      try {
        this.configs = await fetchEnabledConfigs(this.modelId)
        if (!this.configs.some((item) => item.id === this.configId)) {
          this.configId = this.configs[0]?.id ?? null
        }
        if (this.configs.length === 0) {
          this.error = '这个模型还没有启用的配置'
        }
      } catch (error) {
        this.configs = []
        this.configId = null
        this.error = error.message || '无法读取模型配置'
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
      await this.loadConfigs()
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
    clear() {
      if (this.sending) {
        return
      }
      this.messages = []
      this.exchanges = []
      this.error = ''
    },
    async ask(text) {
      const content = text.trim()
      if (!content || this.sending || this.modelId == null || this.configId == null) {
        return
      }
      this.error = ''
      this.messages.push({ role: 'user', content, time: clock() })
      this.exchanges.push({
        user: content,
        promptTokens: null,
        completionTokens: null,
        elapsedMs: null,
        pending: true
      })
      const index = this.exchanges.length - 1
      this.sending = true
      try {
        const data = await sendMessage(this.modelId, this.configId, this.messages.map((item) => ({
          role: item.role,
          content: item.content
        })))
        this.exchanges[index] = {
          user: content,
          promptTokens: data.promptTokens ?? null,
          completionTokens: data.completionTokens ?? null,
          elapsedMs: data.elapsedMs ?? null,
          pending: false
        }
        this.messages.push({ role: 'assistant', content: data.reply || '模型没有返回内容', time: clock() })
      } catch (error) {
        this.exchanges[index] = {
          user: content,
          promptTokens: null,
          completionTokens: null,
          elapsedMs: null,
          pending: false
        }
        this.error = error.message || '请求失败'
      } finally {
        this.sending = false
      }
    }
  }
})
