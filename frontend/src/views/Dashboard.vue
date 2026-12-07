<script setup lang="ts">
import { formatDateTime } from '../utils/dateTime'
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
let timer: number | null = null

const statCards = computed(() => {
  const data = summary.value
  return [
    { label: t('ui.容器总数'), value: data?.containerTotal ?? 0 },
    { label: t('ui.运行中'), value: data?.containersRunning ?? 0 },
    { label: t('ui.已停止'), value: data?.containersStopped ?? 0 },
    { label: t('ui.镜像'), value: data?.imageCount ?? 0 },
    { label: t('ui.网络'), value: data?.networkCount ?? 0 },
    { label: t('ui.数据卷'), value: data?.volumeCount ?? 0 }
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
    lastUpdated.value = formatDateTime(new Date())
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

onMounted(() => {
  load()
  timer = window.setInterval(load, 10000)
})
onBeforeUnmount(() => {
  if (timer !== null) {
    window.clearInterval(timer)
  }
})
</script>

<template>
  <div v-loading="loading">
    <section class="overview" aria-labelledby="resource-overview">
      <div class="overview-heading">
        <h2 id="resource-overview">{{ t('dashboard.title') }}</h2>
        <div class="engine-status" :class="{ connected: summary?.connected }" role="status">
          <span class="beacon" aria-hidden="true"></span>
          {{ t('dashboard.hostStatus') }} · {{ summary?.connected ? t('ui.已连接') : t('ui.连接异常') }}
        </div>
      </div>
      <dl class="stat-grid">
        <div v-for="card in statCards" :key="card.label">
          <dt>{{ card.label }}</dt>
          <dd>{{ card.value }}</dd>
        </div>
      </dl>
    </section>

    <div class="diagnostics">
      <el-card>
        <template #header><h2>{{ t('ui.宿主机信息') }}</h2></template>
        <dl class="host-info">
          <div><dt>{{ t('ui.Docker 版本') }}</dt><dd>{{ summary?.engineVersion || '—' }}</dd></div>
          <div><dt>{{ t('ui.操作系统') }}</dt><dd>{{ summary?.osType || '—' }}</dd></div>
          <div><dt>{{ t('ui.系统版本') }}</dt><dd>{{ summary?.osVersion || '—' }}</dd></div>
          <div><dt>{{ t('ui.架构') }}</dt><dd>{{ summary?.architecture || '—' }}</dd></div>
          <div><dt>{{ t('ui.CPU 核数') }}</dt><dd>{{ summary?.cpuCount ?? '—' }}</dd></div>
          <div><dt>{{ t('ui.刷新时间') }}</dt><dd>{{ lastUpdated || '—' }}</dd></div>
        </dl>
        <div v-if="summary?.error || syncError" class="error-text">{{ summary?.error || syncError }}</div>
      </el-card>
      <el-card>
        <template #header><h2>{{ t('ui.资源使用') }}</h2></template>
        <div class="metric">
          <div class="metric-label">
            <span>{{ t('ui.CPU') }}</span>
            <span>{{ summary?.cpuPercent === null || summary?.cpuPercent === undefined ? '—' : summary.cpuPercent + '%' }}</span>
          </div>
          <el-progress v-if="cpuPercent !== null" :percentage="cpuPercent" :show-text="false" :stroke-width="6" />
          <div v-else class="metric-awaiting">{{ t('dashboard.awaitingSample') }}</div>
        </div>
        <div class="metric">
          <div class="metric-label">
            <span>{{ t('ui.内存') }}</span>
            <span>{{ formatBytes(summary?.memUsed) }} / {{ formatBytes(summary?.memTotal) }}</span>
          </div>
          <el-progress v-if="memPercent !== null" :percentage="memPercent" :stroke-width="6" />
          <div v-else class="metric-awaiting">{{ t('dashboard.awaitingSample') }}</div>
        </div>
        <div class="metric">
          <div class="metric-label">
            <span>{{ t('ui.磁盘') }}</span>
            <span>{{ formatBytes(summary?.diskUsed) }} / {{ formatBytes(summary?.diskTotal) }}</span>
          </div>
          <el-progress :percentage="diskPercent" :stroke-width="6" />
        </div>
      </el-card>
    </div>

    <el-card class="section-card">
      <template #header><h2>{{ t('ui.近期异常退出') }}</h2></template>
      <el-table :data="summary?.recentExited || []" size="small" :empty-text="t('ui.暂无异常退出容器')">
        <el-table-column prop="name" :label="t('ui.容器')" min-width="200" show-overflow-tooltip />
        <el-table-column prop="status" :label="t('ui.状态')" min-width="240" show-overflow-tooltip />
        <el-table-column :label="t('ui.操作')" width="100">
          <template #default>
            <el-button link type="primary" @click="router.push('/containers')">{{ t('ui.查看') }}</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card class="section-card">
      <template #header><h2>{{ t('ui.快捷入口') }}</h2></template>
      <div class="quick-links">
        <router-link to="/containers">{{ t('ui.容器管理') }}<span aria-hidden="true"> →</span></router-link>
        <router-link to="/images">{{ t('ui.镜像管理') }}<span aria-hidden="true"> →</span></router-link>
        <router-link to="/compose">{{ t('ui.Compose 管理') }}<span aria-hidden="true"> →</span></router-link>
        <router-link to="/tasks">{{ t('ui.任务中心') }}<span aria-hidden="true"> →</span></router-link>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
h2 { margin: 0; font-size: 16px; line-height: 1.45; }
dl, dd { margin: 0; }

.overview {
  margin-bottom: 16px;
  padding: 22px 24px;
  border: 1px solid var(--dp-border);
  border-radius: 12px;
  background: var(--dp-bg-surface);
  color: var(--dp-text-primary);
}
.overview-heading, .metric-label, .engine-status {
  display: flex;
  align-items: center;
}
.overview-heading, .metric-label { justify-content: space-between; gap: 10px; }
.overview-heading { flex-wrap: wrap; }
.overview-heading h2 { font-size: 19px; }
.engine-status { gap: 8px; font-size: 13px; }
.beacon { width: 9px; height: 9px; border: 2px solid var(--dp-signal-danger); border-radius: 50%; }
.connected .beacon { border-color: var(--dp-signal-live); background: var(--dp-signal-live); }

.stat-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 18px;
  margin-top: 22px;
  padding-top: 18px;
  border-top: 1px solid var(--dp-border);
}
.stat-grid dt { color: var(--dp-text-secondary); font-size: 13px; }
.stat-grid dd {
  margin-top: 4px;
  font-size: clamp(26px, 2.4vw, 36px);
  font-weight: 650;
  font-variant-numeric: tabular-nums;
  line-height: 1.15;
}
.diagnostics { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; }
.host-info { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px 20px; }
.host-info dt, .metric-awaiting { color: var(--dp-text-muted); font-size: 12px; }
.host-info dd { font-weight: 600; overflow-wrap: anywhere; }
.metric + .metric { margin-top: 12px; }
.metric-label { margin-bottom: 4px; font-weight: 600; }
.metric-label span:last-child { color: var(--dp-text-secondary); font-size: 13px; font-variant-numeric: tabular-nums; }
.error-text { margin-top: 12px; color: var(--dp-signal-danger); overflow-wrap: anywhere; }
.section-card { margin-top: 16px; }
.quick-links { display: flex; flex-wrap: wrap; gap: 8px 24px; }
.quick-links a {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 32px;
  color: var(--dp-accent);
  font-weight: 600;
  text-decoration: none;
}
.quick-links a:hover { text-decoration: underline; }

@media (max-width: 1000px) {
  .stat-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}
@media (max-width: 700px) {
  .diagnostics { grid-template-columns: 1fr; }
  .overview { padding: 18px; }
  .quick-links a { min-height: 44px; }
}
</style>
