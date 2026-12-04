<script setup lang="ts">
import { ref } from 'vue'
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
  <div class="login-page">
    <div class="login-shell">
      <section class="login-story">
        <div class="story-grid" aria-hidden="true"></div>
        <header class="story-brand">
          <span class="story-mark"><PilotMark :size="38" /></span>
          <strong>DockerPilot</strong>
        </header>

        <div class="story-content">
          <h1>{{ t('login.storyTitle') }}</h1>
          <p>{{ t('login.storyBody') }}</p>
        </div>
      </section>

      <section class="login-panel">
        <div class="panel-head">
          <h2>{{ t('login.title') }}</h2>
          <p>{{ t('login.subtitle') }}</p>
        </div>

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
              @keyup.enter="onSubmit"
            />
          </el-form-item>
          <el-button type="primary" class="login-button" :loading="loading" @click="onSubmit">
            {{ t('login.submit') }}
          </el-button>
        </el-form>
      </section>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  height: 100vh;
  padding: 32px;
  overflow: auto;
}

.login-shell {
  display: grid;
  width: min(1120px, 100%);
  min-height: min(720px, calc(100vh - 64px));
  margin: 0 auto;
  grid-template-columns: minmax(0, 1.12fr) minmax(380px, 0.88fr);
  overflow: hidden;
  border: 1px solid var(--dp-border);
  border-radius: 24px;
  background: var(--dp-bg-surface);
  box-shadow: var(--dp-shadow-float);
  animation: login-enter 360ms cubic-bezier(0.22, 0.75, 0.25, 1) both;
}

.login-story {
  position: relative;
  display: flex;
  min-height: 620px;
  flex-direction: column;
  justify-content: space-between;
  overflow: hidden;
  padding: 38px 42px;
  background:
    radial-gradient(600px 500px at 78% 18%, rgba(89, 200, 216, 0.2), transparent 65%),
    linear-gradient(145deg, #0b2028 0%, #08141a 72%);
  color: #eef7f8;
}

.story-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(238, 247, 248, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(238, 247, 248, 0.045) 1px, transparent 1px);
  background-size: 44px 44px;
  mask-image: linear-gradient(to bottom right, black, transparent 78%);
  pointer-events: none;
}

.story-brand {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
}

.story-mark {
  display: grid;
  width: 48px;
  height: 48px;
  place-items: center;
  border: 1px solid rgba(238, 247, 248, 0.2);
  border-radius: 14px;
  background: rgba(238, 247, 248, 0.06);
  color: #73d5e3;
}

.story-brand strong {
  font-size: 17px;
  font-weight: 720;
  letter-spacing: -0.02em;
}

.story-content {
  position: relative;
  max-width: 520px;
  padding: 48px 0;
}

.story-content h1 {
  max-width: 500px;
  margin: 0 0 16px;
  font-size: clamp(30px, 4vw, 49px);
  font-weight: 680;
  letter-spacing: -0.045em;
  line-height: 1.08;
}

.story-content p {
  max-width: 480px;
  margin: 0;
  color: #b6c9cd;
  font-size: 15px;
  line-height: 1.75;
}

.login-panel {
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 52px clamp(32px, 5vw, 64px);
  background: var(--dp-bg-surface);
}

.panel-head {
  margin-bottom: 28px;
}

.panel-head h2 {
  margin: 0 0 8px;
  color: var(--dp-text-primary);
  font-size: 30px;
  font-weight: 690;
  letter-spacing: -0.035em;
}

.panel-head p {
  margin: 0;
  color: var(--dp-text-secondary);
  font-size: 13px;
  line-height: 1.7;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 20px;
}

.login-form :deep(.el-form-item__label) {
  color: var(--dp-text-secondary);
  font-size: 12px;
  font-weight: 650;
}

.login-form :deep(.el-input__wrapper) {
  min-height: 46px;
  background: var(--dp-bg-page);
}

.login-button {
  width: 100%;
  min-height: 46px;
  margin-top: 6px;
  border-radius: 10px;
  font-size: 14px;
}

@keyframes login-enter {
  from {
    opacity: 0;
    transform: translateY(8px) scale(0.995);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

@media (max-width: 860px) {
  .login-page {
    padding: 16px;
  }

  .login-shell {
    min-height: calc(100vh - 32px);
    grid-template-columns: 1fr;
  }

  .login-story {
    min-height: 310px;
    padding: 28px;
  }

  .story-content {
    padding: 30px 0 20px;
  }

  .story-content h1 {
    font-size: 32px;
  }

  .login-panel {
    padding: 36px 28px 40px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .login-shell {
    animation: none;
  }
}
</style>
