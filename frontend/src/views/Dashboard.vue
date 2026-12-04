<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { getDashboardSummary, type DashboardSummary } from '../api/dashboard'

const router = useRouter()
const { t } = useI18n()
const summary = ref<DashboardSummary | null>(null)
const loading = ref(false)
const lastUpdated = ref('')
const syncError = ref('')
const narrowViewport = ref(false)
let timer: number | null = null

const descriptionColumns = computed(() => (narrowViewport.value ? 1 : 2))
const statCards = computed(() => {
  const data = summary.value
  return [
    { label: t('ui.容器总数'), value: data?.containerTotal ?? 0, tone: 'neutral' },
    { label: t('ui.运行中'), value: data?.containersRunning ?? 0, tone: 'live' },
    { label: t('ui.已停止'), value: data?.containersStopped ?? 0, tone: 'muted' },
    { label: t('ui.镜像'), value: data?.imageCount ?? 0, tone: 'accent' },
    { label: t('ui.网络'), value: data?.networkCount ?? 0, tone: 'accent' },
    { label: t('ui.数据卷'), value: data?.volumeCount ?? 0, tone: 'accent' }
  ]
})

const cpuPercent = computed(() => toPercent(summary.value?.cpuPercent))
const memPercent = computed(() => {
  const data = summary.value
  if (!data?.memTotal || data.memUsed === undefined || data.memUsed === null) {
    return null
  }
  return Math.min(100, Math.round((data.memUsed * 100) / data.memTotal))
})
const diskPercent = computed(() => {
  const data = summary.value
  if (!data?.diskTotal || data.diskUsed === undefined || data.diskUsed === null) {
    return 0
  }
  return Math.min(100, Math.round((data.diskUsed * 100) / data.diskTotal))
})

async function load() {
  if (!summary.value) {
    loading.value = true
  }
  try {
    summary.value = await getDashboardSummary()
    lastUpdated.value = new Date().toLocaleTimeString()
    syncError.value = ''
  } catch (error: any) {
    syncError.value = error?.response?.data?.message || error?.message || t('ui.连接异常')
  } finally {
    loading.value = false
  }
}

function toPercent(value?: number) {
  if (value === undefined || value === null) {
    return null
  }
  return Math.min(100, Math.max(0, Math.round(value)))
}

function formatBytes(value?: number) {
  if (value === undefined || value === null) {
    return '—'
  }
  const units = ['B', 'KB', 'MB', 'GB', 'TB']
  let size = value
  let index = 0
  while (size >= 1024 && index < units.length - 1) {
    size /= 1024
    index++
  }
  return `${size.toFixed(index === 0 ? 0 : 1)} ${units[index]}`
}

function syncViewport() {
  narrowViewport.value = window.innerWidth <= 600
}

onMounted(() => {
  syncViewport()
  window.addEventListener('resize', syncViewport)
  load()
  timer = window.setInterval(load, 10000)
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', syncViewport)
  if (timer !== null) {
    window.clearInterval(timer)
  }
})
</script>

<template>
  <div v-loading="loading">
    <section class="deck-intro">
      <div class="deck-copy">
        <h1>{{ t('dashboard.title') }}</h1>
      </div>
      <div
        class="engine-summary"
        :class="{ connected: summary?.connected }"
        role="status"
        aria-live="polite"
      >
        <span class="engine-beacon" aria-hidden="true"></span>
        <span>
          <small>{{ t('dashboard.hostStatus') }}</small>
          <strong>{{ summary?.connected ? t('ui.已连接') : t('ui.连接异常') }}</strong>
        </span>
        <span class="engine-time">{{ lastUpdated || '—' }}</span>
      </div>
    </section>

    <div class="stat-grid">
      <el-card
        v-for="card in statCards"
        :key="card.label"
        class="stat-card"
        :data-tone="card.tone"
      >
        <div class="stat-head">
          <span class="stat-label">{{ card.label }}</span>
        </div>
        <div class="stat-value">{{ card.value }}</div>
      </el-card>
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :md="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>{{ t('ui.宿主机信息') }}</span>
              <el-tag :type="summary?.connected ? 'success' : 'danger'">
                {{ summary?.connected ? t('ui.已连接') : t('ui.连接异常') }}
              </el-tag>
            </div>
          </template>
          <el-descriptions :column="descriptionColumns" border size="small">
            <el-descriptions-item :label="t('ui.Docker 版本')">{{ summary?.engineVersion || '—' }}</el-descriptions-item>
            <el-descriptions-item :label="t('ui.操作系统')">{{ summary?.osType || '—' }}</el-descriptions-item>
            <el-descriptions-item :label="t('ui.系统版本')">{{ summary?.osVersion || '—' }}</el-descriptions-item>
            <el-descriptions-item :label="t('ui.架构')">{{ summary?.architecture || '—' }}</el-descriptions-item>
            <el-descriptions-item :label="t('ui.CPU 核数')">{{ summary?.cpuCount ?? '—' }}</el-descriptions-item>
            <el-descriptions-item :label="t('ui.刷新时间')">{{ lastUpdated || '—' }}</el-descriptions-item>
          </el-descriptions>
          <div v-if="summary?.error || syncError" class="error-text">{{ summary?.error || syncError }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card>
          <template #header>{{ t('ui.资源使用') }}</template>
          <div class="metric">
            <div class="metric-label">
              <span>{{ t('ui.CPU') }}</span>
              <span>{{ summary?.cpuPercent === null || summary?.cpuPercent === undefined ? '—' : summary.cpuPercent + '%' }}</span>
            </div>
            <el-progress v-if="cpuPercent !== null" :percentage="cpuPercent ?? 0" :stroke-width="12" />
            <div v-else class="metric-awaiting">{{ t('dashboard.awaitingSample') }}</div>
          </div>
          <div class="metric">
            <div class="metric-label">
              <span>{{ t('ui.内存') }}</span>
              <span>{{ formatBytes(summary?.memUsed) }} / {{ formatBytes(summary?.memTotal) }}</span>
            </div>
            <el-progress v-if="memPercent !== null" :percentage="memPercent ?? 0" :stroke-width="12" />
            <div v-else class="metric-awaiting">{{ t('dashboard.awaitingSample') }}</div>
          </div>
          <div class="metric">
            <div class="metric-label">
              <span>{{ t('ui.磁盘') }}</span>
              <span>{{ formatBytes(summary?.diskUsed) }} / {{ formatBytes(summary?.diskTotal) }}</span>
            </div>
            <el-progress :percentage="diskPercent" :stroke-width="12" />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="section-card">
      <template #header>{{ t('ui.近期异常退出') }}</template>
      <el-table :data="summary?.recentExited || []" size="small" border>
        <el-table-column prop="name" :label="t('ui.容器')" min-width="200" show-overflow-tooltip />
        <el-table-column prop="status" :label="t('ui.状态')" min-width="240" show-overflow-tooltip />
        <el-table-column :label="t('ui.操作')" width="100">
          <template #default>
            <el-button link type="primary" @click="router.push('/containers')">{{ t('ui.查看') }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!summary?.recentExited?.length" :description="t('ui.暂无异常退出容器')" />
    </el-card>

    <el-card class="section-card">
      <template #header>{{ t('ui.快捷入口') }}</template>
      <div class="quick-links">
        <el-button type="primary" plain @click="router.push('/containers')">{{ t('ui.容器管理') }}</el-button>
        <el-button type="primary" plain @click="router.push('/images')">{{ t('ui.镜像管理') }}</el-button>
        <el-button type="primary" plain @click="router.push('/compose')">{{ t('ui.Compose 管理') }}</el-button>
        <el-button type="primary" plain @click="router.push('/tasks')">{{ t('ui.任务中心') }}</el-button>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 18px;
}
@media (max-width: 1180px) {
  .stat-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 900px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 600px) {
  .stat-grid {
    gap: 8px;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .stat-card :deep(.el-card__body) {
    padding: 14px 12px;
  }
}
.stat-card {
  position: relative;
  overflow: hidden;
}

.stat-card::before {
  position: absolute;
  inset: 0 auto 0 0;
  width: 3px;
  background: var(--dp-accent);
  content: '';
}

.stat-card[data-tone='live']::before {
  background: var(--dp-signal-live);
}

.stat-card[data-tone='muted']::before {
  background: var(--dp-text-muted);
}

.stat-card :deep(.el-card__body) {
  padding: 17px 18px 15px;
}

.stat-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.stat-label {
  color: var(--dp-text-secondary);
  font-size: 12px;
  font-weight: 600;
}

.stat-value {
  margin-top: 12px;
  color: var(--dp-text-primary);
  font-family: var(--dp-font-data);
  font-size: 27px;
  font-weight: 700;
  letter-spacing: -0.04em;
  line-height: 1;
}

.stat-card[data-tone='live'] .stat-value {
  color: var(--dp-signal-live);
}

.stat-card[data-tone='accent'] .stat-value {
  color: var(--dp-accent);
}

.stat-card[data-tone='muted'] .stat-value {
  color: var(--dp-text-muted);
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.metric {
  margin-bottom: 18px;
}

.metric-awaiting {
  display: flex;
  min-height: 12px;
  align-items: center;
  color: var(--dp-text-muted);
  font-family: var(--dp-font-data);
  font-size: 10px;
  letter-spacing: 0.04em;
}

.metric-label {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
  color: var(--dp-text-secondary);
  font-size: 13px;
}
.section-card {
  margin-top: 16px;
}
.quick-links {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}
.error-text {
  margin-top: 12px;
  color: var(--dp-signal-danger);
  font-size: 12px;
  word-break: break-all;
}

.deck-intro {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 28px;
  margin-bottom: 22px;
}

.deck-copy {
  min-width: 0;
}

.deck-copy h1 {
  margin: 0;
  color: var(--dp-text-primary);
  font-size: clamp(26px, 2.4vw, 36px);
  font-weight: 690;
  letter-spacing: -0.04em;
  line-height: 1.1;
}

.engine-summary {
  display: grid;
  min-width: 254px;
  grid-template-columns: 10px minmax(110px, 1fr) auto;
  gap: 10px;
  align-items: center;
  padding: 12px 14px;
  border: 1px solid var(--dp-border);
  border-radius: 13px;
  background: var(--dp-bg-surface);
}

.engine-beacon {
  width: 8px;
  height: 8px;
  border: 2px solid var(--dp-signal-danger);
  border-radius: 50%;
  background: transparent;
}

.engine-summary.connected .engine-beacon {
  border-color: var(--dp-signal-live);
  background: var(--dp-signal-live);
  box-shadow: 0 0 0 4px color-mix(in srgb, var(--dp-signal-live) 14%, transparent);
}

.engine-summary > span:nth-child(2) {
  display: flex;
  flex-direction: column;
}

.engine-summary small {
  color: var(--dp-text-muted);
  font-family: var(--dp-font-data);
  font-size: 10px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.engine-summary strong {
  margin-top: 1px;
  color: var(--dp-text-primary);
  font-size: 12px;
}

.engine-time {
  color: var(--dp-text-muted);
  font-family: var(--dp-font-data);
  font-size: 10px;
}

@media (max-width: 900px) {
  .deck-intro {
    align-items: flex-start;
    flex-direction: column;
    gap: 16px;
  }

  .engine-summary {
    width: 100%;
  }
}
</style>
