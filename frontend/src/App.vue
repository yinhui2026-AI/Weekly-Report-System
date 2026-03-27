<script setup lang="ts">
import { useUserStore } from './stores/userStore'
import { useRouter } from 'vue-router'
import { computed } from 'vue'

const userStore = useUserStore()
const router = useRouter()

const isPageVisible = (roles: string[]) => {
  if (!roles) return true
  return roles.includes(userStore.roleType)
}

const handleLogout = () => {
  userStore.logout()
  router.push('/login')
}

// 简单的计算属性判断是否处于登录页/注册页，隐藏导航栏
const showHeader = computed(() => {
  const noHeaderPaths = ['/login', '/register']
  return !noHeaderPaths.includes(router.currentRoute.value.path)
})
</script>

<template>
  <el-config-provider>
    <div class="app-layout">
      <!-- 极简头部导航 -->
      <header v-if="showHeader" class="app-header">
        <div class="logo">Weekly Reporter</div>
        <nav>
          <router-link v-if="isPageVisible(['EMPLOYEE', 'ADMIN'])" to="/report">填报</router-link>
          <router-link v-if="isPageVisible(['LEADER', 'ADMIN'])" to="/approval">审批</router-link>
          <router-link v-if="isPageVisible(['LEADER', 'ADMIN'])" to="/dashboard">看板</router-link>
          <router-link v-if="isPageVisible(['ADMIN'])" to="/admin">管理后台</router-link>
        </nav>
        <div class="user-info">
          <span v-if="userStore.username" style="margin-right: 15px">欢迎, {{ userStore.username }}</span>
          <el-button v-if="userStore.token" size="small" type="danger" @click="handleLogout">退出</el-button>
        </div>
      </header>
      
      <!-- 主视图路由出口 -->
      <main class="app-main">
        <router-view></router-view>
      </main>
    </div>
  </el-config-provider>
</template>

<style>
body { margin: 0; font-family: "Inter", sans-serif; background-color: #f5f7fa; }
.app-layout { min-height: 100vh; display: flex; flex-direction: column; }
.app-header {
  height: 60px; background: #fff; box-shadow: 0 1px 4px rgba(0,21,41,.08);
  display: flex; align-items: center; justify-content: space-between; padding: 0 40px;
}
.app-header .logo { font-size: 20px; font-weight: bold; color: #409eff; }
.app-header nav { flex: 1; display: flex; justify-content: center; }
.app-header nav a {
  margin: 0 15px; text-decoration: none; color: #606266; font-weight: 500;
}
.app-header nav a.router-link-active { color: #409eff; }
.app-main { flex: 1; padding: 20px; }
.user-info { display: flex; align-items: center; }
</style>
