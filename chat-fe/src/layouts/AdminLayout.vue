<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Box, Close, Coin, Document, EditPen, Expand, Fold, HomeFilled, Setting } from '@element-plus/icons-vue'
import AppShell from './AppShell.vue'

const PAGES = {
  '/admin/models': '模型信息',
  '/admin/model-configs': '模型配置',
  '/admin/model-prompts': '系统提示词',
  '/admin/redis-cache': 'Redis缓存配置'
}

const route = useRoute()
const router = useRouter()
const tabs = ref(readTabs())
const collapsed = ref(sessionStorage.getItem('admin-collapsed') === '1')

const crumbs = computed(() => {
  if (route.path === '/admin/models') {
    return [
      { label: '模型管理', icon: Box },
      { label: '模型信息', icon: Document }
    ]
  }
  if (route.path === '/admin/model-configs') {
    return [
      { label: '模型管理', icon: Box },
      { label: '模型配置', icon: Setting }
    ]
  }
  if (route.path === '/admin/model-prompts') {
    return [
      { label: '模型管理', icon: Box },
      { label: '系统提示词', icon: EditPen }
    ]
  }
  if (route.path === '/admin/redis-cache') {
    return [{ label: 'Redis缓存配置', icon: Coin }]
  }
  return []
})

watch(collapsed, (value) => {
  sessionStorage.setItem('admin-collapsed', value ? '1' : '0')
})

watch(() => route.path, (path) => {
  for (const tab of tabs.value) {
    if (PAGES[tab.path]) {
      tab.title = PAGES[tab.path]
    }
  }
  if (!PAGES[path] || tabs.value.some((tab) => tab.path === path)) {
    sessionStorage.setItem('admin-tabs', JSON.stringify(tabs.value))
    return
  }
  tabs.value.push({ path, title: PAGES[path] })
  sessionStorage.setItem('admin-tabs', JSON.stringify(tabs.value))
}, { immediate: true })

function readTabs() {
  try {
    const saved = JSON.parse(sessionStorage.getItem('admin-tabs') || '[]')
    return saved
      .filter((tab) => PAGES[tab.path])
      .map((tab) => ({ path: tab.path, title: PAGES[tab.path] }))
  } catch {
    return []
  }
}

function open(path) {
  router.push(path)
}

function closeTab(tab) {
  const index = tabs.value.findIndex((item) => item.path === tab.path)
  if (index < 0) {
    return
  }
  const next = tabs.value[index + 1] || tabs.value[index - 1]
  tabs.value.splice(index, 1)
  sessionStorage.setItem('admin-tabs', JSON.stringify(tabs.value))
  if (route.path === tab.path) {
    router.push(next ? next.path : '/admin/models')
  }
}
</script>

<template>
  <AppShell logo="Chat Admin" :active="route.path" :opened="['model-admin']" :collapsed="collapsed" footer="">
    <template #menu>
      <el-sub-menu index="model-admin">
        <template #title>
          <el-icon><Box /></el-icon>
          <span>模型管理</span>
        </template>
        <el-menu-item index="/admin/models">
          <el-icon><Document /></el-icon>
          <span>模型信息</span>
        </el-menu-item>
        <el-menu-item index="/admin/model-configs">
          <el-icon><Setting /></el-icon>
          <span>模型配置</span>
        </el-menu-item>
        <el-menu-item index="/admin/model-prompts">
          <el-icon><EditPen /></el-icon>
          <span>系统提示词</span>
        </el-menu-item>
      </el-sub-menu>
      <el-menu-item index="/admin/redis-cache">
        <el-icon><Coin /></el-icon>
        <span>Redis缓存配置</span>
      </el-menu-item>
    </template>
    <template #topbar>
      <div class="admin-topbar-side">
        <button type="button" class="fold-btn" @click="collapsed = !collapsed">
          <el-icon><Fold v-if="!collapsed" /><Expand v-else /></el-icon>
        </button>
        <el-breadcrumb separator="/">
          <el-breadcrumb-item :to="{ path: '/admin/models' }">
            <el-icon class="crumb-icon"><HomeFilled /></el-icon>
          </el-breadcrumb-item>
          <el-breadcrumb-item v-for="item in crumbs" :key="item.label">
            <span class="crumb-item">
              <el-icon class="crumb-icon"><component :is="item.icon" /></el-icon>
              {{ item.label }}
            </span>
          </el-breadcrumb-item>
        </el-breadcrumb>
      </div>
      <el-button link @click="router.push('/')">返回对话</el-button>
    </template>
    <template #header>
      <div class="page-tabs">
        <button
          v-for="tab in tabs"
          :key="tab.path"
          type="button"
          class="page-tab"
          :class="{ active: tab.path === route.path }"
          @click="open(tab.path)"
        >
          <span>{{ tab.title }}</span>
          <el-icon @click.stop="closeTab(tab)"><Close /></el-icon>
        </button>
      </div>
    </template>
    <router-view />
  </AppShell>
</template>
