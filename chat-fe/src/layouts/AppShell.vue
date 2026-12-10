<script setup>
defineProps({
  logo: { type: String, required: true },
  active: { type: String, required: true },
  footer: { type: String, required: true },
  opened: { type: Array, default: () => [] },
  collapsed: { type: Boolean, default: false },
  maximized: { type: Boolean, default: false }
})
</script>

<template>
  <el-container class="app-shell">
    <el-aside v-if="!maximized" :width="collapsed ? '64px' : '220px'" class="app-aside">
      <div class="admin-logo" :class="{ 'is-collapsed': collapsed }">{{ collapsed ? 'C' : logo }}</div>
      <el-menu :key="active" :collapse="collapsed" :default-active="active" :default-openeds="opened" router>
        <slot name="menu" />
      </el-menu>
    </el-aside>
    <el-container class="app-main">
      <el-header v-if="$slots.topbar && !maximized" class="admin-topbar" height="48px">
        <slot name="topbar" />
      </el-header>
      <el-header class="admin-header" :class="{ 'is-tabs': $slots.header }" :height="$slots.header ? '40px' : '56px'">
        <slot name="header">
          <span class="admin-crumb"><slot name="crumb" /></span>
          <slot name="actions" />
        </slot>
      </el-header>
      <el-main class="app-body">
        <slot />
      </el-main>
      <el-footer class="admin-footer">{{ footer }}</el-footer>
    </el-container>
  </el-container>
</template>
