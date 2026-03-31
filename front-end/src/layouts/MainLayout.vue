<template>
  <el-container class="main-layout">
    <el-header class="header">
      <div class="logo" @click="router.push('/')" title="首页">
        <el-icon :size="28"><Reading /></el-icon>
      </div>
      <el-menu
        mode="horizontal"
        :default-active="activeMenu"
        class="nav-menu"
        router
      >
        <el-sub-menu index="content">
          <template #title>内容管理</template>
          <el-menu-item index="/">首页（文章搜索）</el-menu-item>
          <el-menu-item index="/article/edit">写文章</el-menu-item>
          <el-menu-item index="/sensitive-word/check">敏感词检测</el-menu-item>
          <el-menu-item index="/sensitive-word/maintain">敏感词维护</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="ecommerce">
          <template #title>电商管理</template>
          <el-menu-item index="/order/management">订单管理</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="micro-service">
          <template #title>微服务管理</template>
          <el-menu-item index="/micro-service/user">用户服务</el-menu-item>
          <el-menu-item index="/micro-service/order">订单服务</el-menu-item>
          <el-menu-item index="/micro-service/health">服务健康</el-menu-item>
          <el-menu-item index="/micro-service/tcc-purchase">TCC 购买测试</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-header>
    <el-main class="main">
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </el-main>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Reading } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const activeMenu = computed(() => {
  const p = route.path
  if (p.startsWith('/article/detail')) return '/'
  if (p.startsWith('/article/edit')) return '/article/edit'
  if (p.startsWith('/sensitive-word/check')) return '/sensitive-word/check'
  if (p.startsWith('/sensitive-word/maintain')) return '/sensitive-word/maintain'
  if (p.startsWith('/micro-service/')) return p
  return p || '/'
})
</script>

<style scoped>
.main-layout {
  min-height: 100vh;
  background: #f5f6f8;
}

.header {
  display: flex;
  align-items: center;
  padding: 0 24px;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.logo {
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 24px;
  padding: 4px;
  cursor: pointer;
  user-select: none;
  color: #e94f6a;
  border-radius: 8px;
  transition: color 0.2s, background 0.2s;
}
.logo:hover {
  color: #c73e54;
  background: #fef0f2;
}

.nav-menu {
  flex: 1;
  border: none;
  background: transparent;
}

.nav-menu :deep(.el-menu-item),
.nav-menu :deep(.el-sub-menu__title) {
  border: none;
}

.main {
  padding: 24px;
  max-width: 1200px;
  margin: 0 auto;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
