<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useI18n } from 'vue-i18n'
import PilotMark from '../components/PilotMark.vue'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const { t } = useI18n()
const form = ref({ username: '', password: '' })
const loading = ref(false)

onMounted(() => {
  if (sessionStorage.getItem('dockerpilot_login_expired')) {
    sessionStorage.removeItem('dockerpilot_login_expired')
    ElMessage.warning(t('error.401'))
  }
})

async function onSubmit() {
  if (!form.value.username || !form.value.password) {
    ElMessage.warning(t('login.required'))
    return
  }
  loading.value = true
  try {
    await auth.login(form.value.username, form.value.password)
    ElMessage.success(t('login.success'))
    router.push('/dashboard')
  } catch (error) {
    // 错误提示已在请求封装中统一处理
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="login-page">
    <section class="login-panel">
      <span class="login-mark"><PilotMark :size="34" /></span>
      <h1>{{ t('login.title') }}</h1>
      <p>{{ t('login.subtitle') }}</p>
      <el-form label-position="top" class="login-form" @submit.prevent="onSubmit">
        <el-form-item :label="t('login.username')">
          <el-input
            v-model="form.username"
            :placeholder="t('login.usernamePlaceholder')"
            autocomplete="username"
          />
        </el-form-item>
        <el-form-item :label="t('login.password')">
          <el-input
            v-model="form.password"
            type="password"
            :placeholder="t('login.passwordPlaceholder')"
            show-password
            autocomplete="current-password"
          />
        </el-form-item>
        <el-button type="primary" class="login-button" native-type="submit" :loading="loading">
          {{ t('login.submit') }}
        </el-button>
      </el-form>
    </section>
  </main>
</template>

<style scoped>
.login-page {
  display: flex;
  height: 100dvh;
  padding: 24px;
  overflow: auto;
}
.login-panel {
  width: min(100%, 420px);
  margin: auto;
  padding: clamp(24px, 5vw, 40px);
  border: 1px solid var(--dp-border);
  border-radius: 14px;
  background: var(--dp-bg-surface);
}
.login-mark {
  display: grid;
  width: 48px;
  height: 48px;
  place-items: center;
  border-radius: 12px;
  background: var(--dp-accent);
  color: var(--dp-on-accent);
}
.login-panel h1 { margin: 20px 0 4px; font-size: 30px; letter-spacing: -0.03em; }
.login-panel p { margin: 0 0 24px; color: var(--dp-text-secondary); }
.login-form :deep(.el-form-item) { margin-bottom: 16px; }
.login-form :deep(.el-form-item__label) { color: var(--dp-text-primary); font-weight: 600; }
.login-form :deep(.el-input__wrapper), .login-button { min-height: 44px; }
.login-button { width: 100%; margin-top: 8px; }
</style>
