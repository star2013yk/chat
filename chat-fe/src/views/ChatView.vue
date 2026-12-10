<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ChatDotRound, ChatLineRound, Cpu, Document, Lightning, User } from '@element-plus/icons-vue'
import AppShell from '../layouts/AppShell.vue'
import { useChatStore, useStreamChatStore } from '../stores/chat'

const route = useRoute()
const router = useRouter()
const batchStore = useChatStore()
const streamStore = useStreamChatStore()
const store = computed(() => (route.name === 'stream' ? streamStore : batchStore))
const draft = ref('')
const scroller = ref(null)
const box = ref(null)

const crumb = computed(() => (route.name === 'stream' ? '流式回答' : '一次性回答'))

const modelOptions = computed(() => store.value.models.map((item) => ({
  label: `${item.name} · ${item.modelCode}`,
  value: item.id
})))

const configOptions = computed(() => store.value.configs.map((item) => ({
  label: item.name,
  value: item.id
})))

const promptOptions = computed(() => store.value.prompts.map((item) => ({
  label: item.name,
  value: item.id
})))

onMounted(() => {
  store.value.loadModels()
  box.value?.focus()
})

watch(
  () => route.name,
  () => {
    store.value.loadModels()
    box.value?.focus()
  }
)

watch(
  () => {
    const current = store.value
    const last = current.messages[current.messages.length - 1]
    return [current.messages.length, last?.content, current.sending, current.error]
  },
  async () => {
    await nextTick()
    const el = scroller.value
    if (el) {
      el.scrollTop = el.scrollHeight
    }
  }
)

async function submit() {
  const text = draft.value
  if (!text.trim() || store.value.sending) {
    return
  }
  draft.value = ''
  await store.value.ask(text)
  box.value?.focus()
}

function onKeydown(event) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    submit()
  }
}

function formatTokens(value) {
  if (value == null) {
    return '—'
  }
  return `${value} token`
}

function formatElapsed(value) {
  if (value == null) {
    return '—'
  }
  if (value < 1000) {
    return `${value} ms`
  }
  return `${(value / 1000).toFixed(1)} 秒`
}
</script>

<template>
  <AppShell logo="Chat" :active="route.path" footer="Chat">
    <template #menu>
      <el-menu-item index="/talk">
        <el-icon><ChatLineRound /></el-icon>
        <span>普通对话</span>
      </el-menu-item>
      <el-menu-item index="/">
        <el-icon><ChatDotRound /></el-icon>
        <span>一次性回答</span>
      </el-menu-item>
      <el-menu-item index="/stream">
        <el-icon><Lightning /></el-icon>
        <span>流式回答</span>
      </el-menu-item>
      <el-menu-item index="/parse">
        <el-icon><Document /></el-icon>
        <span>文件解析</span>
      </el-menu-item>
    </template>
    <template #crumb>对话 / {{ crumb }}</template>
    <template #actions>
      <el-button link @click="router.push('/admin')">后台管理</el-button>
    </template>

    <div class="chat-page">
      <el-card shadow="never" class="chat-panel">
        <div class="chat-toolbar">
          <label class="chat-field">
            <span>模型</span>
            <el-select
              :model-value="store.modelId"
              :disabled="store.sending || store.models.length === 0"
              placeholder="选择模型"
              style="width: 220px"
              @update:model-value="store.selectModel"
            >
              <el-option v-for="item in modelOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </label>
          <label class="chat-field">
            <span>配置</span>
            <el-select
              :model-value="store.configId"
              :disabled="store.sending || store.configs.length === 0"
              clearable
              placeholder="可选"
              style="width: 180px"
              @update:model-value="store.selectConfig"
            >
              <el-option v-for="item in configOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </label>
          <label class="chat-field">
            <span>系统提示词</span>
            <el-select
              :model-value="store.promptId"
              :disabled="store.sending || store.prompts.length === 0"
              clearable
              placeholder="可选"
              style="width: 180px"
              @update:model-value="store.selectPrompt"
            >
              <el-option v-for="item in promptOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </label>
          <el-button class="toolbar-end" link :disabled="store.sending || store.messages.length === 0" @click="store.clear()">清空</el-button>
        </div>

        <div ref="scroller" class="transcript">
          <el-empty v-if="store.messages.length === 0 && !store.sending" description="选好模型后在下面输入。配置可选，下拉只列出已启用的配置。" />
          <article v-for="(item, index) in store.messages" :key="index" class="msg" :class="item.role">
            <el-avatar :size="36" :style="{ background: item.role === 'user' ? '#409eff' : '#5b6b8a' }">
              <el-icon :size="18"><User v-if="item.role === 'user'" /><Cpu v-else /></el-icon>
            </el-avatar>
            <div class="msg-body">
              <span class="msg-time">{{ item.time }}</span>
              <p class="msg-bubble" :class="{ pending: item.pending && !item.content }">{{ item.pending && !item.content ? '正在思考…' : item.content }}</p>
            </div>
          </article>
          <article v-if="store.sending && store.messages.at(-1)?.role === 'user'" class="msg assistant">
            <el-avatar :size="36" style="background: #5b6b8a">
              <el-icon :size="18"><Cpu /></el-icon>
            </el-avatar>
            <div class="msg-body">
              <p class="msg-bubble pending">正在思考…</p>
            </div>
          </article>
          <p v-if="store.error" class="error">{{ store.error }}</p>
        </div>

        <div class="composer">
          <el-input
            ref="box"
            v-model="draft"
            type="textarea"
            :autosize="{ minRows: 3, maxRows: 6 }"
            placeholder="输入消息，Enter 发送，Shift+Enter 换行"
            :disabled="store.sending"
            @keydown="onKeydown"
          />
          <div class="actions">
            <span>Enter 发送，Shift+Enter 换行</span>
            <el-button type="primary" :disabled="store.sending || store.modelId == null || !draft.trim()" @click="submit">发送</el-button>
          </div>
        </div>
      </el-card>

      <el-card shadow="never" class="stats-panel">
        <template #header>本次调用</template>
        <p v-if="store.exchanges.length === 0" class="stats-empty">发送后在这里显示提问 token、回复 token 和响应耗时。</p>
        <article v-for="(item, index) in store.exchanges" :key="index" class="stat">
          <p class="stat-index">第 {{ index + 1 }} 次</p>
          <p class="stat-text">{{ item.user }}</p>
          <dl>
            <div>
              <dt>提问</dt>
              <dd>{{ item.pending ? '…' : formatTokens(item.promptTokens) }}</dd>
            </div>
            <div>
              <dt>回复</dt>
              <dd>{{ item.pending ? '…' : formatTokens(item.completionTokens) }}</dd>
            </div>
            <div>
              <dt>耗时</dt>
              <dd>{{ item.pending ? '…' : formatElapsed(item.elapsedMs) }}</dd>
            </div>
          </dl>
        </article>
      </el-card>
    </div>
  </AppShell>
</template>
