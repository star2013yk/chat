<script setup>
import { computed, h } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { CubeOutline, OptionsOutline } from '@vicons/ionicons5'
import { NButton, NIcon, NLayout, NLayoutContent, NLayoutFooter, NLayoutHeader, NLayoutSider, NMenu } from 'naive-ui'

const route = useRoute()
const router = useRouter()

const menus = [
  {
    label: '模型管理',
    key: 'models',
    icon: () => h(NIcon, null, { default: () => h(CubeOutline) })
  },
  {
    label: '模型配置',
    key: 'model-configs',
    icon: () => h(NIcon, null, { default: () => h(OptionsOutline) })
  }
]

const active = computed(() => route.name)
const crumb = computed(() => route.meta.title || '后台')

function go(key) {
  router.push({ name: key })
}
</script>

<template>
  <n-layout has-sider class="admin-layout">
    <n-layout-sider bordered :width="220" :native-scrollbar="false">
      <div class="admin-logo">Chat Admin</div>
      <n-menu :value="active" :options="menus" @update:value="go" />
    </n-layout-sider>
    <n-layout>
      <n-layout-header bordered class="admin-header">
        <span class="admin-crumb">后台 / {{ crumb }}</span>
        <n-button quaternary @click="router.push('/')">返回对话</n-button>
      </n-layout-header>
      <n-layout-content content-style="padding: 16px; background: rgb(247, 250, 252);" :native-scrollbar="false">
        <router-view />
      </n-layout-content>
      <n-layout-footer class="admin-footer">Chat Admin</n-layout-footer>
    </n-layout>
  </n-layout>
</template>
