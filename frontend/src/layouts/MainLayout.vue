<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useI18n } from 'vue-i18n'
import PilotMark from '../components/PilotMark.vue'
import { useAuthStore } from '../stores/auth'
import { useThemeStore } from '../stores/theme'
import { useLocaleStore, type LocaleName } from '../stores/locale'
import { changePassword } from '../api/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const theme = useThemeStore()
const localeStore = useLocaleStore()
const { t } = useI18n()

const passwordVisible = ref(false)
const passwordSaving = ref(false)
const navOpen = ref(false)
const passwordForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })
const avatarInitial = computed(() => auth.username.slice(0, 1).toUpperCase())
const navigation = [
  { label: 'shell.groupOperate', pages: ['dashboard'] },
  { label: 'shell.groupBuild', pages: ['containers', 'images', 'compose', 'networks', 'volumes'] },
  { label: 'shell.groupObserve', pages: ['monitor', 'tasks'] },
  { label: 'shell.groupGovern', pages: ['logs', 'settings'] }
]
const currentSection = computed(() => route.path.split('/')[1] || 'dashboard')
function pageLabel(page: string) {
  return t(`menu.${page}`)
}
const navigationPanel = ref<HTMLElement>()
const menuButton = ref<HTMLButtonElement>()
const pageHeading = ref<HTMLHeadingElement>()
const compactWidth = window.matchMedia('(max-width: 820px)')

async function openNavigation() {
  navOpen.value = true
  await nextTick()
  navigationPanel.value?.querySelector<HTMLElement>('[aria-current="page"]')?.focus()
}

async function closeNavigation(focusPage = false) {
  navOpen.value = false
  await nextTick()
  if (focusPage) pageHeading.value?.focus()
  else menuButton.value?.focus()
}

function onNavigationKey(event: KeyboardEvent) {
  if (!navOpen.value) return
  if (event.key === 'Escape') {
    event.preventDefault()
    closeNavigation()
  } else if (event.key === 'Tab') {
    const links = navigationPanel.value?.querySelectorAll<HTMLElement>('button, a[href]')
    if (!links?.length) return
    const first = links[0]
    const last = links[links.length - 1]
    if (event.shiftKey && document.activeElement === first) {
      event.preventDefault()
      last.focus()
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault()
      first.focus()
    }
  }
}

function onViewportChange() {
  if (!compactWidth.matches) navOpen.value = false
}
onMounted(() => compactWidth.addEventListener('change', onViewportChange))
onBeforeUnmount(() => compactWidth.removeEventListener('change', onViewportChange))

function onLogout() {
  auth.logout()
  router.push('/login')
}

function openPassword() {
  passwordForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' }
  passwordVisible.value = true
}

function onAccountCommand(command: 'password' | 'logout') {
  if (command === 'password') {
    openPassword()
  } else {
    onLogout()
  }
}

function onLocaleChange(value: LocaleName) {
  localeStore.setLocale(value)
}

watch(
  () => route.path,
  () => {
    if (navOpen.value) closeNavigation(true)
  }
)

async function onPasswordSubmit() {
  if (!passwordForm.value.oldPassword || !passwordForm.value.newPassword) {
    ElMessage.warning(t('password.required'))
    return
  }
  if (passwordForm.value.newPassword !== passwordForm.value.confirmPassword) {
    ElMessage.warning(t('password.mismatch'))
    return
  }
  passwordSaving.value = true
  try {
    await changePassword(passwordForm.value.oldPassword, passwordForm.value.newPassword)
    ElMessage.success(t('password.changed'))
    passwordVisible.value = false
    auth.logout()
    router.push('/login')
  } finally {
    passwordSaving.value = false
  }
}
</script>

<template>
  <el-container class="layout" :class="{ 'nav-open': navOpen }">
    <aside id="primary-sidebar" ref="navigationPanel" class="aside"
      :role="navOpen ? 'dialog' : undefined" :aria-modal="navOpen || undefined"
      :aria-label="t('shell.primaryNavigation')" @keydown="onNavigationKey">
      <div class="brand">
        <span class="brand-mark"><PilotMark :size="30" /></span>
        <span class="brand-copy">
          <strong>DockerPilot</strong>
        </span>
        <button v-if="navOpen" type="button" class="nav-close" :aria-label="t('shell.closeNavigation')"
          @click="closeNavigation()">×</button>
      </div>

      <nav class="side-menu" :aria-label="t('shell.primaryNavigation')">
        <div v-for="group in navigation" :key="group.label" class="nav-group">
          <div class="nav-label">{{ t(group.label) }}</div>
          <router-link v-for="page in group.pages" :key="page" :to="'/' + page"
            :aria-current="currentSection === page ? 'page' : undefined"
            @click="navOpen && closeNavigation(true)">
            {{ pageLabel(page) }}
          </router-link>
        </div>
      </nav>
    </aside>
    <button
      v-if="navOpen"
      type="button"
      class="nav-scrim"
      :aria-label="t('shell.closeNavigation')"
      tabindex="-1"
      @click="closeNavigation()"
    ></button>

    <el-container class="workspace" :inert="navOpen || undefined">
      <el-header class="header">
        <button
          type="button"
          class="nav-toggle"
          ref="menuButton"
          aria-controls="primary-sidebar"
          :aria-expanded="navOpen"
          :aria-label="t('shell.openNavigation')"
          @click="openNavigation"
        >
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M4 7h16M4 12h16M4 17h16" />
          </svg>
        </button>
        <div class="header-context">
          <h1 ref="pageHeading" tabindex="-1">{{ pageLabel(currentSection) }}</h1>
        </div>

        <div class="header-actions">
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
          <el-dropdown trigger="click" @command="onLocaleChange">
            <el-button class="locale-button" :aria-label="t('header.language')">
              <span class="locale-full">
                {{ localeStore.locale === 'zh-CN' ? t('language.zh') : t('language.en') }}
              </span>
              <span class="locale-compact">
                {{ localeStore.locale === 'zh-CN' ? t('language.zhShort') : t('language.enShort') }}
              </span>
              <svg viewBox="0 0 16 16" width="12" height="12" fill="none" stroke="currentColor" stroke-width="1.6">
                <path d="m4 6 4 4 4-4" />
              </svg>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="zh-CN">{{ t('language.zh') }}</el-dropdown-item>
                <el-dropdown-item command="en-US">{{ t('language.en') }}</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <span class="account-chip">
            <span class="account-avatar">{{ avatarInitial }}</span>
            <span>{{ auth.username }}</span>
          </span>
          <span class="header-divider" aria-hidden="true"></span>
          <el-button link class="password-action" @click="openPassword">{{ t('header.changePassword') }}</el-button>
          <el-button link class="logout-action" @click="onLogout">{{ t('header.logout') }}</el-button>
          <el-dropdown class="account-menu" trigger="click" @command="onAccountCommand">
            <el-button
              circle
              class="account-menu-button"
              :aria-label="t('header.account')"
              :title="t('header.account')"
            >
              <span class="account-avatar" aria-hidden="true">{{ avatarInitial }}</span>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="password">{{ t('header.changePassword') }}</el-dropdown-item>
                <el-dropdown-item command="logout">{{ t('header.logout') }}</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <el-main><router-view /></el-main>
    </el-container>
  </el-container>

  <el-dialog append-to-body v-model="passwordVisible" :title="t('header.changePassword')" width="440px">
    <el-form label-width="90px">
      <el-form-item :label="t('password.oldPassword')">
        <el-input v-model="passwordForm.oldPassword" type="password" show-password />
      </el-form-item>
      <el-form-item :label="t('password.newPassword')">
        <el-input v-model="passwordForm.newPassword" type="password" show-password />
      </el-form-item>
      <el-form-item :label="t('password.confirmPassword')">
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
  background: transparent;
}

.aside {
  position: relative;
  display: flex;
  width: 228px;
  flex: none;
  flex-direction: column;
  border-right: 1px solid var(--dp-border);
  background: var(--dp-bg-elevated);
}

.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  height: 64px;
  flex: none;
  padding: 0 18px;
  border-bottom: 1px solid var(--dp-border);
}

.brand-mark {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: var(--dp-accent);
  color: var(--dp-on-accent);
}

.brand-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  line-height: 1.15;
}

.brand-copy strong {
  font-size: 17px;
  font-weight: 720;
  letter-spacing: -0.02em;
}

.side-menu {
  flex: 1;
  padding: 20px 12px;
  overflow-y: auto;
}

.nav-group + .nav-group { margin-top: 22px; }

.nav-label {
  padding: 0 12px 5px;
  color: var(--dp-text-muted);
  font-size: 12px;
  font-weight: 600;
}

.side-menu a {
  display: flex;
  min-height: 36px;
  align-items: center;
  padding: 5px 12px;
  border-radius: 7px;
  color: var(--dp-text-primary);
  font-size: 14px;
  text-decoration: none;
}

.side-menu a:hover { background: var(--dp-bg-subtle); }

.side-menu a[aria-current='page'] {
  background: var(--dp-accent-soft);
  color: var(--dp-accent);
  font-weight: 700;
  box-shadow: inset 3px 0 var(--dp-accent);
}

.workspace {
  min-width: 0;
}

.header {
  position: relative;
  z-index: 10;
  display: flex;
  min-height: 64px;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 0 24px;
  border-bottom: 1px solid var(--dp-border);
  background: var(--dp-header-bg);
  backdrop-filter: blur(18px) saturate(1.16);
}

.nav-toggle {
  display: none;
  width: 36px;
  height: 36px;
  flex: none;
  place-items: center;
  padding: 0;
  border: 1px solid var(--dp-border);
  border-radius: 9px;
  background: var(--dp-bg-elevated);
  color: var(--dp-text-secondary);
  cursor: pointer;
}

.header-context {
  display: flex;
  min-width: 0;
  flex-direction: column;
}

.header-context h1 {
  margin: 0;
  overflow: hidden;
  color: var(--dp-text-primary);
  font-size: 22px;
  font-weight: 680;
  letter-spacing: -0.015em;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 9px;
}

.nav-close {
  width: 44px;
  height: 44px;
  margin-left: auto;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: var(--dp-text-secondary);
  font-size: 24px;
  cursor: pointer;
}

.nav-scrim {
  position: fixed;
  z-index: 30;
  inset: 0;
  display: none;
  width: 100%;
  height: 100%;
  padding: 0;
  border: 0;
  background: rgba(2, 12, 16, 0.52);
  backdrop-filter: blur(2px);
  cursor: default;
}

.theme-button {
  color: var(--dp-text-secondary);
  background: var(--dp-bg-elevated);
  border: 1px solid var(--dp-border);
}

.locale-button {
  min-width: 116px;
  justify-content: space-between;
  gap: 8px;
  color: var(--dp-text-secondary);
  background: var(--dp-bg-elevated);
  border: 1px solid var(--dp-border);
}

.locale-compact {
  display: none;
}

.account-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 10px 4px 4px;
  border: 1px solid var(--dp-border);
  border-radius: 999px;
  background: var(--dp-bg-elevated);
  color: var(--dp-text-secondary);
  font-size: 12px;
  font-weight: 600;
}

.account-avatar {
  display: grid;
  width: 26px;
  height: 26px;
  place-items: center;
  border-radius: 50%;
  background: var(--dp-accent);
  color: var(--dp-on-accent);
  font-size: 11px;
  font-weight: 750;
}

.account-menu {
  display: none;
}

.account-menu-button {
  width: 36px;
  padding: 0;
  background: var(--dp-bg-elevated);
  border: 1px solid var(--dp-border);
}

.header-divider {
  width: 1px;
  height: 24px;
  margin: 0 2px;
  background: var(--dp-border);
}

@media (max-width: 1080px) {
  .aside {
    width: 202px !important;
  }

  .header {
    padding: 0 18px;
  }

  .account-chip,
  .header-divider,
  .password-action,
  .logout-action {
    display: none;
  }

  .account-menu {
    display: inline-flex;
  }
}

@media (max-width: 820px) {
  .aside {
    position: fixed;
    z-index: 40;
    inset: 0 auto 0 0;
    width: min(264px, 86vw) !important;
    display: none;
    box-shadow: var(--dp-shadow-float);
  }

  .nav-open .aside {
    display: flex;
  }

  .nav-scrim {
    display: block;
  }

  .side-menu a, .nav-toggle, .header-actions .el-button { min-height: 44px; }
  .nav-toggle, .header-actions .is-circle { width: 44px; }

  .nav-toggle {
    display: grid;
  }

  .workspace {
    width: 100%;
  }

  .header {
    height: auto;
    gap: 12px;
    padding: 8px 12px;
  }

  .header-context {
    flex: 1;
  }

  .header-context h1 {
    line-height: 1.25;
    overflow-wrap: anywhere;
    white-space: normal;
  }

  .header-actions {
    gap: 6px;
    flex: none;
  }

  .locale-button {
    min-width: 86px;
  }
}

@media (max-width: 640px) {
  .locale-button {
    min-width: 62px;
    padding-inline: 8px;
  }

  .locale-full {
    display: none;
  }

  .locale-compact {
    display: inline;
  }
}

@media (max-width: 360px) {
  .header {
    gap: 6px;
    padding-inline: 10px;
  }

  .header-actions {
    gap: 4px;
  }

  .header-context h1 {
    font-size: 16px;
  }
}
</style>
