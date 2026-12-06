<script setup>
import { h, nextTick, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ChatboxOutline, ChatbubbleEllipsesOutline, FlashOutline, HardwareChipOutline, Person } from '@vicons/ionicons5'
import { NAvatar, NButton, NCard, NEmpty, NIcon, NInput, NLayout, NLayoutContent, NLayoutFooter, NLayoutHeader, NLayoutSider, NMenu } from 'naive-ui'
import { sendTalk } from '../api/chat'

const router = useRouter()
const menus = [
  {
    label: '普通对话',
    key: 'talk',
    icon: () => h(NIcon, null, { default: () => h(ChatboxOutline) })
  },
  {
    label: '一次性回答',
    key: 'chat',
    icon: () => h(NIcon, null, { default: () => h(ChatbubbleEllipsesOutline) })
  },
  {
    label: '流式回答',
    key: 'stream',
    icon: () => h(NIcon, null, { default: () => h(FlashOutline) })
  }
]

const draft = ref('')
const sending = ref(false)
const error = ref('')
const messages = ref([])
const scroller = ref(null)
const box = ref(null)

function clock() {
  const now = new Date()
  return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
}

watch(
  () => messages.value.map((item) => item.content).join('\n') + sending.value,
  async () => {
    await nextTick()
    const el = scroller.value
    if (el) {
      el.scrollTop = el.scrollHeight
    }
  }
)

async function submit() {
  const text = draft.value.trim()
  if (!text || sending.value) {
    return
  }
  draft.value = ''
  error.value = ''
  messages.value.push({ role: 'user', content: text, time: clock() })
  sending.value = true
  try {
    const data = await sendTalk(messages.value.map((item) => ({ role: item.role, content: item.content })))
    messages.value.push({ role: 'assistant', content: data.reply, time: clock() })
  } catch (caught) {
    error.value = caught.message || '请求失败'
  } finally {
    sending.value = false
    box.value?.focus()
  }
}

function onKeydown(event) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    submit()
  }
}

function clear() {
  if (sending.value) {
    return
  }
  messages.value = []
  error.value = ''
}
</script>

<template>
  <n-layout has-sider class="admin-layout">
    <n-layout-sider bordered :width="220" :native-scrollbar="false">
      <div class="admin-logo">Chat</div>
      <n-menu value="talk" :options="menus" @update:value="(key) => router.push({ name: key })" />
    </n-layout-sider>
    <n-layout class="chat-layout">
      <n-layout-header bordered class="admin-header">
        <span class="admin-crumb">对话 / 普通对话</span>
        <n-button quaternary @click="router.push('/admin')">后台管理</n-button>
      </n-layout-header>
      <n-layout-content
        content-style="padding: 16px; background: rgb(247, 250, 252); display: flex; min-height: 0;"
        :native-scrollbar="false"
      >
        <div class="talk-page">
          <n-card :bordered="false" class="chat-panel" content-style="height: 100%; display: flex; flex-direction: column; min-height: 0;">
            <div class="chat-toolbar">
              <span>使用 Redis 中的默认模型和配置</span>
              <n-button quaternary :disabled="sending || messages.length === 0" @click="clear">清空</n-button>
            </div>
            <div ref="scroller" class="transcript">
              <n-empty v-if="messages.length === 0 && !sending" description="先在模型管理里设好默认模型和配置，再在这里对话。" />
              <article v-for="(item, index) in messages" :key="index" class="msg" :class="item.role">
                <n-avatar round :size="36" :color="item.role === 'user' ? '#646cff' : '#5b6b8a'">
                  <n-icon :size="18" :component="item.role === 'user' ? Person : HardwareChipOutline" />
                </n-avatar>
                <div class="msg-body">
                  <span class="msg-time">{{ item.time }}</span>
                  <p class="msg-bubble">{{ item.content }}</p>
                </div>
              </article>
              <article v-if="sending" class="msg assistant">
                <n-avatar round :size="36" color="#5b6b8a">
                  <n-icon :size="18" :component="HardwareChipOutline" />
                </n-avatar>
                <div class="msg-body">
                  <p class="msg-bubble pending">正在思考…</p>
                </div>
              </article>
              <p v-if="error" class="error">{{ error }}</p>
            </div>
            <div class="composer">
              <n-input
                ref="box"
                v-model:value="draft"
                type="textarea"
                :autosize="{ minRows: 3, maxRows: 6 }"
                placeholder="输入消息，Enter 发送，Shift+Enter 换行"
                :disabled="sending"
                @keydown="onKeydown"
              />
              <div class="actions">
                <span>Enter 发送，Shift+Enter 换行</span>
                <n-button type="primary" :disabled="sending || !draft.trim()" @click="submit">发送</n-button>
              </div>
            </div>
          </n-card>
        </div>
      </n-layout-content>
      <n-layout-footer class="admin-footer">Chat</n-layout-footer>
    </n-layout>
  </n-layout>
</template>
