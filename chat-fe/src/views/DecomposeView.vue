<script setup>
import { computed, h, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ChatbubbleEllipsesOutline, FlashOutline, GitNetworkOutline } from '@vicons/ionicons5'
import {
  NButton,
  NCard,
  NEmpty,
  NIcon,
  NInput,
  NLayout,
  NLayoutContent,
  NLayoutFooter,
  NLayoutHeader,
  NLayoutSider,
  NMenu,
  NSelect,
  NTag,
  NTimeline,
  NTimelineItem
} from 'naive-ui'
import { decomposeQuestion, fetchEnabledConfigs, fetchEnabledModels } from '../api/chat'

const router = useRouter()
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

const models = ref([])
const question = ref('')
const sending = ref(false)
const error = ref('')
const result = ref(null)

const plannerModelId = ref(null)
const plannerConfigId = ref(null)
const plannerConfigs = ref([])
const executorModelId = ref(null)
const executorConfigId = ref(null)
const executorConfigs = ref([])

const modelOptions = computed(() => models.value.map((item) => ({
  label: `${item.name} · ${item.modelCode}`,
  value: item.id
})))

const plannerConfigOptions = computed(() => plannerConfigs.value.map((item) => ({
  label: item.name,
  value: item.id
})))

const executorConfigOptions = computed(() => executorConfigs.value.map((item) => ({
  label: item.name,
  value: item.id
})))

const ready = computed(() => question.value.trim()
  && plannerModelId.value != null
  && plannerConfigId.value != null
  && executorModelId.value != null
  && executorConfigId.value != null)

onMounted(loadModels)

async function loadModels() {
  try {
    models.value = await fetchEnabledModels()
    plannerModelId.value = models.value[0]?.id ?? null
    executorModelId.value = models.value[1]?.id ?? models.value[0]?.id ?? null
    if (models.value.length === 0) {
      error.value = '还没有启用的模型，先到大模型管理里启用一个'
      return
    }
    await Promise.all([loadConfigs('planner'), loadConfigs('executor')])
  } catch (caught) {
    error.value = caught.message || '无法读取模型'
  }
}

async function loadConfigs(side) {
  const modelId = side === 'planner' ? plannerModelId.value : executorModelId.value
  const configs = side === 'planner' ? plannerConfigs : executorConfigs
  const configId = side === 'planner' ? plannerConfigId : executorConfigId
  if (modelId == null) {
    configs.value = []
    configId.value = null
    return
  }
  try {
    configs.value = await fetchEnabledConfigs(modelId)
    configId.value = configs.value[0]?.id ?? null
    if (configs.value.length === 0) {
      error.value = '这个模型还没有启用的配置'
    }
  } catch (caught) {
    configs.value = []
    configId.value = null
    error.value = caught.message || '无法读取模型配置'
  }
}

async function selectModel(side, id) {
  if (sending.value) {
    return
  }
  if (side === 'planner') {
    plannerModelId.value = id
  } else {
    executorModelId.value = id
  }
  error.value = ''
  await loadConfigs(side)
}

async function submit() {
  if (!ready.value || sending.value) {
    return
  }
  sending.value = true
  error.value = ''
  result.value = null
  try {
    result.value = await decomposeQuestion(
      question.value.trim(),
      plannerModelId.value,
      plannerConfigId.value,
      executorModelId.value,
      executorConfigId.value
    )
  } catch (caught) {
    error.value = caught.message || '请求失败'
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <n-layout has-sider class="admin-layout">
    <n-layout-sider bordered :width="220" :native-scrollbar="false">
      <div class="admin-logo">Chat</div>
      <n-menu value="decompose" :options="menus" @update:value="(key) => router.push({ name: key })" />
    </n-layout-sider>
    <n-layout class="chat-layout">
      <n-layout-header bordered class="admin-header">
        <span class="admin-crumb">对话 / 问题拆解</span>
        <n-button quaternary @click="router.push('/admin')">后台管理</n-button>
      </n-layout-header>
      <n-layout-content
        content-style="padding: 16px; background: rgb(247, 250, 252); display: flex; min-height: 0;"
        :native-scrollbar="false"
      >
        <div class="decompose-page">
          <n-card :bordered="false" title="问题拆解" content-style="display: flex; flex-direction: column; gap: 16px;">
            <div class="decompose-models">
              <n-select
                :value="plannerModelId"
                :options="modelOptions"
                :disabled="sending || models.length === 0"
                placeholder="规划模型"
                @update:value="(id) => selectModel('planner', id)"
              />
              <n-select
                :value="plannerConfigId"
                :options="plannerConfigOptions"
                :disabled="sending || plannerConfigs.length === 0"
                placeholder="规划配置"
                @update:value="(id) => { plannerConfigId = id }"
              />
              <n-select
                :value="executorModelId"
                :options="modelOptions"
                :disabled="sending || models.length === 0"
                placeholder="执行模型"
                @update:value="(id) => selectModel('executor', id)"
              />
              <n-select
                :value="executorConfigId"
                :options="executorConfigOptions"
                :disabled="sending || executorConfigs.length === 0"
                placeholder="执行配置"
                @update:value="(id) => { executorConfigId = id }"
              />
            </div>
            <n-input
              v-model:value="question"
              type="textarea"
              :autosize="{ minRows: 4, maxRows: 8 }"
              placeholder="输入一道需要分步计算的问题"
              :disabled="sending"
            />
            <div class="actions">
              <span>规划用大模型，执行用本地小模型。最多五步，过不了闸门会退回逐步解题。</span>
              <n-button type="primary" :loading="sending" :disabled="!ready" @click="submit">拆解</n-button>
            </div>
            <p v-if="error" class="error">{{ error }}</p>
            <div v-if="result">
              <n-tag :type="result.mode === 'decompose' ? 'success' : 'warning'">
                {{ result.mode === 'decompose' ? '完整拆解' : '退回逐步解题' }}
              </n-tag>
              <p v-if="result.reason" class="decompose-reason">{{ result.reason }}</p>
              <p class="decompose-final">{{ result.finalAnswer }}</p>
            </div>
          </n-card>

          <n-card :bordered="false" title="步骤">
            <n-empty v-if="!result" description="提交后在这里显示计划和每一步的答案。" />
            <n-empty v-else-if="result.steps.length === 0" description="这次没有拆开，直接给了最终答案。" />
            <n-timeline v-else>
              <n-timeline-item
                v-for="(item, index) in result.steps"
                :key="index"
                :title="`步骤 ${index + 1}`"
                :content="item.step"
              >
                <p class="step-raw">{{ item.raw }}</p>
                <p class="step-answer">答案：{{ item.answer }}</p>
              </n-timeline-item>
            </n-timeline>
          </n-card>
        </div>
      </n-layout-content>
      <n-layout-footer class="admin-footer">Chat</n-layout-footer>
    </n-layout>
  </n-layout>
</template>
