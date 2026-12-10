<script setup>
import { nextTick, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ChatDotRound, ChatLineRound, Cpu, Document, Lightning, User } from '@element-plus/icons-vue'
import AppShell from '../layouts/AppShell.vue'
import { sendTalk } from '../api/chat'

const router = useRouter()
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
  <AppShell logo="Chat" active="/talk" footer="Chat">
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
    <template #crumb>对话 / 普通对话</template>
    <template #actions>
      <el-button link @click="router.push('/admin')">后台管理</el-button>
    </template>

    <div class="talk-page">
      <el-card shadow="never" class="chat-panel">
        <div class="chat-toolbar">
          <span>使用 Redis 中的默认模型和配置</span>
          <el-button class="toolbar-end" link :disabled="sending || messages.length === 0" @click="clear">清空</el-button>
        </div>
        <div ref="scroller" class="transcript">
          <el-empty v-if="messages.length === 0 && !sending" description="先在模型管理里设好默认模型和配置，再在这里对话。" />
          <article v-for="(item, index) in messages" :key="index" class="msg" :class="item.role">
            <el-avatar :size="36" :style="{ background: item.role === 'user' ? '#409eff' : '#5b6b8a' }">
              <el-icon :size="18"><User v-if="item.role === 'user'" /><Cpu v-else /></el-icon>
            </el-avatar>
            <div class="msg-body">
              <span class="msg-time">{{ item.time }}</span>
              <p class="msg-bubble">{{ item.content }}</p>
            </div>
          </article>
          <article v-if="sending" class="msg assistant">
            <el-avatar :size="36" style="background: #5b6b8a">
              <el-icon :size="18"><Cpu /></el-icon>
            </el-avatar>
            <div class="msg-body">
              <p class="msg-bubble pending">正在思考…</p>
            </div>
          </article>
          <p v-if="error" class="error">{{ error }}</p>
        </div>
        <div class="composer">
          <el-input
            ref="box"
            v-model="draft"
            type="textarea"
            :autosize="{ minRows: 3, maxRows: 6 }"
            placeholder="输入消息，Enter 发送，Shift+Enter 换行"
            :disabled="sending"
            @keydown="onKeydown"
          />
          <div class="actions">
            <span>Enter 发送，Shift+Enter 换行</span>
            <el-button type="primary" :disabled="sending || !draft.trim()" @click="submit">发送</el-button>
          </div>
        </div>
      </el-card>
    </div>
  </AppShell>
</template>
