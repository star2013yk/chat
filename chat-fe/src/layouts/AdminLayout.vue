<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Box, Close, Coin, Document, EditPen, Expand, Fold, HomeFilled, Setting } from '@element-plus/icons-vue'
import {
  Back,
  Box,
  Close,
  Coin,
  Document,
  Expand,
  Fold,
  FullScreen,
  HomeFilled,
  Paperclip,
  Refresh,
  Right,
  Setting,
  Switch,
  TopRight
} from '@element-plus/icons-vue'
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
const maximized = ref(sessionStorage.getItem('admin-maximized') === '1')
const pageKey = ref(0)
const menu = ref({ visible: false, x: 0, y: 0, tab: null })
const menuRef = ref(null)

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

const menuIndex = computed(() => tabs.value.findIndex((tab) => tab.path === menu.value.tab?.path))
const canCloseMenuTab = computed(() => Boolean(menu.value.tab) && !menu.value.tab.pinned)
const canCloseLeft = computed(() => menuIndex.value > 0 && tabs.value.slice(0, menuIndex.value).some((tab) => !tab.pinned))
const canCloseRight = computed(() =>
  menuIndex.value >= 0 && tabs.value.slice(menuIndex.value + 1).some((tab) => !tab.pinned)
)
const canCloseOthers = computed(() => tabs.value.some((tab) => tab.path !== menu.value.tab?.path && !tab.pinned))
const canCloseAll = computed(() => tabs.value.some((tab) => !tab.pinned))

watch(collapsed, (value) => {
  sessionStorage.setItem('admin-collapsed', value ? '1' : '0')
})

watch(maximized, (value) => {
  sessionStorage.setItem('admin-maximized', value ? '1' : '0')
})

watch(() => route.path, (path) => {
  for (const tab of tabs.value) {
    if (PAGES[tab.path]) {
      tab.title = PAGES[tab.path]
    }
  }
  if (!PAGES[path] || tabs.value.some((tab) => tab.path === path)) {
    persistTabs()
    return
  }
  tabs.value.push({ path, title: PAGES[path], pinned: false })
  persistTabs()
}, { immediate: true })

onMounted(() => {
  window.addEventListener('click', hideMenu)
  window.addEventListener('resize', hideMenu)
  window.addEventListener('scroll', hideMenu, true)
})

onBeforeUnmount(() => {
  window.removeEventListener('click', hideMenu)
  window.removeEventListener('resize', hideMenu)
  window.removeEventListener('scroll', hideMenu, true)
})

function readTabs() {
  try {
    const saved = JSON.parse(sessionStorage.getItem('admin-tabs') || '[]')
    return saved
      .filter((tab) => PAGES[tab.path])
      .map((tab) => ({ path: tab.path, title: PAGES[tab.path], pinned: Boolean(tab.pinned) }))
  } catch {
    return []
  }
}

function persistTabs() {
  sessionStorage.setItem('admin-tabs', JSON.stringify(tabs.value))
}

function open(path) {
  router.push(path)
}

function hideMenu() {
  menu.value.visible = false
}

async function showMenu(event, tab) {
  event.preventDefault()
  event.stopPropagation()
  menu.value = { visible: true, x: event.clientX, y: event.clientY, tab }
  await nextTick()
  const box = menuRef.value?.getBoundingClientRect()
  if (!box) {
    return
  }
  const pad = 8
  menu.value.x = Math.min(event.clientX, window.innerWidth - box.width - pad)
  menu.value.y = Math.min(event.clientY, window.innerHeight - box.height - pad)
}

function closeTab(tab) {
  if (tab.pinned) {
    return
  }
  const index = tabs.value.findIndex((item) => item.path === tab.path)
  if (index < 0) {
    return
  }
  const next = tabs.value[index + 1] || tabs.value[index - 1]
  tabs.value.splice(index, 1)
  persistTabs()
  if (route.path === tab.path) {
    router.push(next ? next.path : '/admin/models')
  }
}

function togglePin(tab) {
  tab.pinned = !tab.pinned
  persistTabs()
  hideMenu()
}

function toggleMaximize() {
  maximized.value = !maximized.value
  hideMenu()
}

function reloadTab(tab) {
  if (route.path !== tab.path) {
    router.push(tab.path).then(() => {
      pageKey.value += 1
    })
  } else {
    pageKey.value += 1
  }
  hideMenu()
}

function openInNewWindow(tab) {
  window.open(router.resolve(tab.path).href, '_blank')
  hideMenu()
}

function closeTabs(predicate) {
  const current = menu.value.tab
  const remaining = tabs.value.filter((tab) => tab.pinned || !predicate(tab, current))
  const closedCurrent = current && remaining.every((tab) => tab.path !== current.path)
  tabs.value = remaining
  persistTabs()
  hideMenu()
  if (closedCurrent || !tabs.value.some((tab) => tab.path === route.path)) {
    router.push(tabs.value[0]?.path || '/admin/models')
  }
}

function closeLeft() {
  const index = menuIndex.value
  const targets = new Set(tabs.value.slice(0, index).map((tab) => tab.path))
  closeTabs((tab) => targets.has(tab.path))
}

function closeRight() {
  const index = menuIndex.value
  const targets = new Set(tabs.value.slice(index + 1).map((tab) => tab.path))
  closeTabs((tab) => targets.has(tab.path))
}

function closeOthers() {
  closeTabs((tab, current) => tab.path !== current.path)
}

function closeAll() {
  closeTabs(() => true)
}
</script>

<template>
  <AppShell
    logo="Chat Admin"
    :active="route.path"
    :opened="['model-admin']"
    :collapsed="collapsed"
    :maximized="maximized"
    footer=""
  >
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
          :class="{ active: tab.path === route.path, pinned: tab.pinned }"
          @click="open(tab.path)"
          @contextmenu="showMenu($event, tab)"
        >
          <span>{{ tab.title }}</span>
          <el-icon v-if="tab.pinned" class="tab-pin"><Paperclip /></el-icon>
          <el-icon v-else @click.stop="closeTab(tab)"><Close /></el-icon>
        </button>
      </div>
    </template>
    <router-view :key="pageKey" />
  </AppShell>
  <Teleport to="body">
    <div v-if="menu.visible" class="tab-ctx-mask" @contextmenu.prevent="hideMenu">
      <div
        ref="menuRef"
        class="tab-ctx"
        :style="{ left: `${menu.x}px`, top: `${menu.y}px` }"
        @click.stop
      >
        <button type="button" :disabled="!canCloseMenuTab" @click="closeTab(menu.tab); hideMenu()">
          <el-icon><Close /></el-icon>
          关闭
        </button>
        <button type="button" @click="togglePin(menu.tab)">
          <el-icon><Paperclip /></el-icon>
          {{ menu.tab?.pinned ? '取消固定' : '固定' }}
        </button>
        <button type="button" @click="toggleMaximize">
          <el-icon><FullScreen /></el-icon>
          {{ maximized ? '还原' : '最大化' }}
        </button>
        <button type="button" @click="reloadTab(menu.tab)">
          <el-icon><Refresh /></el-icon>
          重新加载
        </button>
        <button type="button" @click="openInNewWindow(menu.tab)">
          <el-icon><TopRight /></el-icon>
          在新窗口打开
        </button>
        <div class="tab-ctx-line" />
        <button type="button" :disabled="!canCloseLeft" @click="closeLeft">
          <el-icon><Back /></el-icon>
          关闭左侧标签页
        </button>
        <button type="button" :disabled="!canCloseRight" @click="closeRight">
          <el-icon><Right /></el-icon>
          关闭右侧标签页
        </button>
        <div class="tab-ctx-line" />
        <button type="button" :disabled="!canCloseOthers" @click="closeOthers">
          <el-icon><Close /></el-icon>
          关闭其它标签页
        </button>
        <button type="button" :disabled="!canCloseAll" @click="closeAll">
          <el-icon><Switch /></el-icon>
          关闭全部标签页
        </button>
      </div>
    </div>
  </Teleport>
</template>
