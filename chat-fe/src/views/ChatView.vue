<script setup>
import { computed, h, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ChatbubbleEllipsesOutline, FlashOutline, GitNetworkOutline, HardwareChipOutline, Person } from '@vicons/ionicons5'
import { NAvatar, NButton, NCard, NEmpty, NIcon, NInput, NLayout, NLayoutContent, NLayoutFooter, NLayoutHeader, NLayoutSider, NMenu, NSelect } from 'naive-ui'
import { useChatStore, useStreamChatStore } from '../stores/chat'

const route = useRoute()
const router = useRouter()
const batchStore = useChatStore()
const streamStore = useStreamChatStore()
const store = computed(() => (route.name === 'stream' ? streamStore : batchStore))
const draft = ref('')
const scroller = ref(null)
const box = ref(null)

const menus = [
  {
    label: '一次性回答',
    key: 'chat',
    icon: () => h(NIcon, null, { default: () => h(ChatbubbleEllipsesOutline) })
  },
  {
    label: '流式回答',
    key: 'stream',
    icon: () => h(NIcon, null, { default: () => h(FlashOutline) })
  },
  {
    label: '问题拆解',
    key: 'decompose',
    icon: () => h(NIcon, null, { default: () => h(GitNetworkOutline) })
  }
]

const active = computed(() => route.name)
const crumb = computed(() => (route.name === 'stream' ? '流式回答' : '一次性回答'))

function go(key) {
  router.push({ name: key })
}

const modelOptions = computed(() => store.value.models.map((item) => ({
  label: `${item.name} · ${item.modelCode}`,
  value: item.id
})))

const configOptions = computed(() => store.value.configs.map((item) => ({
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
  <n-layout has-sider class="admin-layout">
    <n-layout-sider bordered :width="220" :native-scrollbar="false">
      <div class="admin-logo">Chat</div>
      <n-menu :value="active" :options="menus" @update:value="go" />
    </n-layout-sider>
    <n-layout class="chat-layout">
    <n-layout-header bordered class="admin-header">
      <span class="admin-crumb">对话 / {{ crumb }}</span>
      <n-button quaternary @click="router.push('/admin')">后台管理</n-button>
    </n-layout-header>
    <n-layout-content
      content-style="padding: 16px; background: rgb(247, 250, 252); display: flex; min-height: 0;"
      :native-scrollbar="false"
    >
      <div class="chat-page">
        <n-card :bordered="false" class="chat-panel" content-style="height: 100%; display: flex; flex-direction: column; min-height: 0;">
          <div class="chat-toolbar">
            <n-select
              :value="store.modelId"
              :options="modelOptions"
              :disabled="store.sending || store.models.length === 0"
              placeholder="选择模型"
              style="width: 260px"
              @update:value="store.selectModel"
            />
            <n-select
              :value="store.configId"
              :options="configOptions"
              :disabled="store.sending || store.configs.length === 0"
              placeholder="选择配置"
              style="width: 220px"
              @update:value="store.selectConfig"
            />
            <n-button quaternary :disabled="store.sending || store.messages.length === 0" @click="store.clear()">清空</n-button>
          </div>

          <div ref="scroller" class="transcript">
            <n-empty v-if="store.messages.length === 0 && !store.sending" description="选好模型和配置后，在下面输入。只会列出已启用的模型和配置。" />
            <article v-for="(item, index) in store.messages" :key="index" class="msg" :class="item.role">
              <n-avatar round :size="36" :color="item.role === 'user' ? '#646cff' : '#5b6b8a'">
                <n-icon :size="18" :component="item.role === 'user' ? Person : HardwareChipOutline" />
              </n-avatar>
              <div class="msg-body">
                <span class="msg-time">{{ item.time }}</span>
                <p class="msg-bubble" :class="{ pending: item.pending && !item.content }">{{ item.pending && !item.content ? '正在思考…' : item.content }}</p>
              </div>
            </article>
            <article v-if="store.sending && store.messages.at(-1)?.role === 'user'" class="msg assistant">
              <n-avatar round :size="36" color="#5b6b8a">
                <n-icon :size="18" :component="HardwareChipOutline" />
              </n-avatar>
              <div class="msg-body">
                <p class="msg-bubble pending">正在思考…</p>
              </div>
            </article>
            <p v-if="store.error" class="error">{{ store.error }}</p>
          </div>

          <div class="composer">
            <n-input
              ref="box"
              v-model:value="draft"
              type="textarea"
              :autosize="{ minRows: 3, maxRows: 6 }"
              placeholder="输入消息，Enter 发送，Shift+Enter 换行"
              :disabled="store.sending"
              @keydown="onKeydown"
            />
            <div class="actions">
              <span>Enter 发送，Shift+Enter 换行</span>
              <n-button type="primary" :disabled="store.sending || store.configId == null || !draft.trim()" @click="submit">发送</n-button>
            </div>
          </div>
        </n-card>

        <n-card :bordered="false" title="本次调用" class="stats-panel" content-style="height: calc(100% - 58px); overflow: auto;">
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
        </n-card>
      </div>
    </n-layout-content>
    <n-layout-footer class="admin-footer">Chat</n-layout-footer>
    </n-layout>
  </n-layout>
</template>
