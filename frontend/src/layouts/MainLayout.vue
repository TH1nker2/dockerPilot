<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()

function onLogout() {
  auth.logout()
  router.push('/login')
}
</script>

<template>
  <el-container class="layout">
    <el-aside width="200px" class="aside">
      <div class="logo">DockerPilot</div>
      <el-menu :default-active="$route.path" router>
        <el-menu-item index="/dashboard">工作台</el-menu-item>
        <el-sub-menu index="containers">
          <template #title>容器管理</template>
          <el-menu-item index="/containers">容器列表</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="images">
          <template #title>镜像管理</template>
          <el-menu-item index="/images">镜像列表</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="compose">
          <template #title>Compose 管理</template>
          <el-menu-item index="/compose">项目列表</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="network">
          <template #title>网络管理</template>
          <el-menu-item index="/networks">网络列表</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="volume">
          <template #title>数据卷管理</template>
          <el-menu-item index="/volumes">Volume 列表</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="monitor">
          <template #title>监控中心</template>
          <el-menu-item index="/monitor">主机监控</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/tasks">任务中心</el-menu-item>
        <el-menu-item index="/logs">操作日志</el-menu-item>
        <el-menu-item index="/settings">系统设置</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <span>{{ auth.username }}</span>
        <el-button link type="primary" @click="onLogout">退出登录</el-button>
      </el-header>
      <el-main><router-view /></el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout {
  height: 100vh;
}
.aside {
  border-right: 1px solid #e4e7ed;
}
.logo {
  height: 56px;
  line-height: 56px;
  text-align: center;
  font-weight: 600;
  border-bottom: 1px solid #e4e7ed;
}
.header {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  border-bottom: 1px solid #e4e7ed;
}
</style>
