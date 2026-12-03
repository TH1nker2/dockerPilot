<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '../stores/auth'
import { useThemeStore } from '../stores/theme'
import { useLocaleStore, type LocaleName } from '../stores/locale'
import { changePassword } from '../api/auth'

const router = useRouter()
const auth = useAuthStore()
const theme = useThemeStore()
const localeStore = useLocaleStore()
const { t } = useI18n()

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

function onLocaleChange(value: LocaleName) {
  localeStore.setLocale(value)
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
        <el-menu-item index="/dashboard">{{ t('menu.dashboard') }}</el-menu-item>
        <el-sub-menu index="containers">
          <template #title>{{ t('menu.containers') }}</template>
          <el-menu-item index="/containers">{{ t('menu.containerList') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="images">
          <template #title>{{ t('menu.images') }}</template>
          <el-menu-item index="/images">{{ t('menu.imageList') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="compose">
          <template #title>{{ t('menu.compose') }}</template>
          <el-menu-item index="/compose">{{ t('menu.composeList') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="network">
          <template #title>{{ t('menu.networks') }}</template>
          <el-menu-item index="/networks">{{ t('menu.networkList') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="volume">
          <template #title>{{ t('menu.volumes') }}</template>
          <el-menu-item index="/volumes">{{ t('menu.volumeList') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="monitor">
          <template #title>{{ t('menu.monitor') }}</template>
          <el-menu-item index="/monitor">{{ t('menu.monitorHost') }}</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/tasks">{{ t('menu.tasks') }}</el-menu-item>
        <el-menu-item index="/logs">{{ t('menu.logs') }}</el-menu-item>
        <el-menu-item index="/settings">{{ t('menu.settings') }}</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <el-tooltip :content="theme.theme === 'dark' ? t('header.themeLight') : t('header.themeDark')">
          <el-button
            text
            circle
            class="theme-button"
            :aria-label="theme.theme === 'dark' ? t('header.themeLight') : t('header.themeDark')"
            :title="theme.theme === 'dark' ? t('header.themeLight') : t('header.themeDark')"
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
        <el-select :model-value="localeStore.locale" style="width: 120px" @change="onLocaleChange">
          <el-option :label="t('language.zh')" value="zh-CN" />
          <el-option :label="t('language.en')" value="en-US" />
        </el-select>
        <span>{{ auth.username }}</span>
        <el-button link type="primary" @click="openPassword">{{ t('header.changePassword') }}</el-button>
        <el-button link type="primary" @click="onLogout">{{ t('header.logout') }}</el-button>
      </el-header>
      <el-main><router-view /></el-main>
    </el-container>
  </el-container>

  <el-dialog v-model="passwordVisible" :title="t('header.changePassword')" width="440px">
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
      <el-button @click="passwordVisible = false">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="passwordSaving" @click="onPasswordSubmit">{{ t('common.save') }}</el-button>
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
