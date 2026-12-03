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
let timer: number | null = null

const statCards = computed(() => {
  const data = summary.value
  return [
    { label: t('ui.容器总数'), value: data?.containerTotal ?? 0, color: '#409eff' },
    { label: t('ui.运行中'), value: data?.containersRunning ?? 0, color: '#67c23a' },
    { label: t('ui.已停止'), value: data?.containersStopped ?? 0, color: '#909399' },
    { label: t('ui.镜像'), value: data?.imageCount ?? 0, color: '#409eff' },
    { label: t('ui.网络'), value: data?.networkCount ?? 0, color: '#e6a23c' },
    { label: t('ui.数据卷'), value: data?.volumeCount ?? 0, color: '#e6a23c' }
  ]
})

const cpuPercent = computed(() => toPercent(summary.value?.cpuPercent))
const memPercent = computed(() => {
  const data = summary.value
  if (!data?.memTotal || data.memUsed === undefined || data.memUsed === null) {
    return 0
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
  loading.value = true
  try {
    summary.value = await getDashboardSummary()
    lastUpdated.value = new Date().toLocaleTimeString()
  } finally {
    loading.value = false
  }
}

function toPercent(value?: number) {
  if (value === undefined || value === null) {
    return 0
  }
  return Math.min(100, Math.max(0, Math.round(value)))
}

function formatBytes(value?: number) {
  if (value === undefined || value === null) {
    return 'N/A'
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
    <div class="stat-grid">
      <el-card v-for="card in statCards" :key="card.label" class="stat-card">
        <div class="stat-label">{{ card.label }}</div>
        <div class="stat-value" :style="{ color: card.color }">{{ card.value }}</div>
      </el-card>
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :md="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>{{ t('ui.Docker Engine') }}</span>
              <el-tag :type="summary?.connected ? 'success' : 'danger'">
                {{ summary?.connected ? t('ui.已连接') : t('ui.连接异常') }}
              </el-tag>
            </div>
          </template>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item :label="t('ui.Engine')">{{ summary?.engineVersion || 'N/A' }}</el-descriptions-item>
            <el-descriptions-item :label="t('ui.API')">{{ summary?.apiVersion || 'N/A' }}</el-descriptions-item>
            <el-descriptions-item :label="t('ui.操作系统')">{{ summary?.osType || 'N/A' }}</el-descriptions-item>
            <el-descriptions-item :label="t('ui.系统版本')">{{ summary?.osVersion || 'N/A' }}</el-descriptions-item>
            <el-descriptions-item :label="t('ui.架构')">{{ summary?.architecture || 'N/A' }}</el-descriptions-item>
            <el-descriptions-item :label="t('ui.内核')">{{ summary?.kernelVersion || 'N/A' }}</el-descriptions-item>
            <el-descriptions-item :label="t('ui.CPU 核数')">{{ summary?.cpuCount ?? 'N/A' }}</el-descriptions-item>
            <el-descriptions-item :label="t('ui.刷新时间')">{{ lastUpdated || 'N/A' }}</el-descriptions-item>
          </el-descriptions>
          <div v-if="summary?.error" class="error-text">{{ summary.error }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card>
          <template #header>{{ t('ui.资源使用') }}</template>
          <div class="metric">
            <div class="metric-label">
              <span>{{ t('ui.CPU') }}</span>
              <span>{{ summary?.cpuPercent === null || summary?.cpuPercent === undefined ? 'N/A' : summary.cpuPercent + '%' }}</span>
            </div>
            <el-progress :percentage="cpuPercent" :stroke-width="12" />
          </div>
          <div class="metric">
            <div class="metric-label">
              <span>{{ t('ui.内存') }}</span>
              <span>{{ formatBytes(summary?.memUsed) }} / {{ formatBytes(summary?.memTotal) }}</span>
            </div>
            <el-progress :percentage="memPercent" :stroke-width="12" />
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
  gap: 16px;
  margin-bottom: 16px;
}
@media (max-width: 1400px) {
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
    grid-template-columns: 1fr;
  }
}
.stat-card {
  text-align: center;
}
.stat-label {
  color: var(--dp-text-secondary);
  font-size: 13px;
}
.stat-value {
  margin-top: 8px;
  font-size: 26px;
  font-weight: 600;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.metric {
  margin-bottom: 18px;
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
  color: #f56c6c;
  font-size: 12px;
  word-break: break-all;
}
</style>
