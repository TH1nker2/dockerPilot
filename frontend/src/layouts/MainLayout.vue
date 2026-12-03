<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'
import { useThemeStore } from '../stores/theme'
import { changePassword } from '../api/auth'

const router = useRouter()
const auth = useAuthStore()
const theme = useThemeStore()

const passwordVisible = ref(false)
const passwordSaving = ref(false)
const passwordForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })

function onLogout() {
  auth.logout()
  router.push('/login')
}

function openPassword() {
  passwordForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' }
  passwordVisible.value = true
}

async function onPasswordSubmit() {
  if (!passwordForm.value.oldPassword || !passwordForm.value.newPassword) {
    ElMessage.warning('请填写原密码和新密码')
    return
  }
  if (passwordForm.value.newPassword !== passwordForm.value.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  passwordSaving.value = true
  try {
    await changePassword(passwordForm.value.oldPassword, passwordForm.value.newPassword)
    ElMessage.success('密码已修改，请重新登录')
    passwordVisible.value = false
    auth.logout()
    router.push('/login')
  } finally {
    passwordSaving.value = false
  }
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
        <el-tooltip :content="theme.theme === 'dark' ? '切换为浅色主题' : '切换为深色主题'">
          <el-button
            text
            circle
            class="theme-button"
            :aria-label="theme.theme === 'dark' ? '切换为浅色主题' : '切换为深色主题'"
            :title="theme.theme === 'dark' ? '切换为浅色主题' : '切换为深色主题'"
            @click="theme.toggle()"
          >
            <svg v-if="theme.theme === 'dark'" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="12" r="4" />
              <path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" />
            </svg>
            <svg v-else viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z" />
            </svg>
          </el-button>
        </el-tooltip>
        <span>{{ auth.username }}</span>
        <el-button link type="primary" @click="openPassword">修改密码</el-button>
        <el-button link type="primary" @click="onLogout">退出登录</el-button>
      </el-header>
      <el-main><router-view /></el-main>
    </el-container>
  </el-container>

  <el-dialog v-model="passwordVisible" title="修改密码" width="440px">
    <el-form label-width="90px">
      <el-form-item label="原密码">
        <el-input v-model="passwordForm.oldPassword" type="password" show-password />
      </el-form-item>
      <el-form-item label="新密码">
        <el-input v-model="passwordForm.newPassword" type="password" show-password />
      </el-form-item>
      <el-form-item label="确认新密码">
        <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="passwordVisible = false">取消</el-button>
      <el-button type="primary" :loading="passwordSaving" @click="onPasswordSubmit">保存</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.layout {
  height: 100vh;
}
.aside {
  border-right: 1px solid var(--dp-border);
  background: var(--dp-bg-surface);
}
.logo {
  height: 56px;
  line-height: 56px;
  text-align: center;
  font-weight: 600;
  border-bottom: 1px solid var(--dp-border);
  color: var(--dp-text-primary);
}
.header {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  border-bottom: 1px solid var(--dp-border);
}
.theme-button {
  color: var(--dp-text-secondary);
}
</style>
