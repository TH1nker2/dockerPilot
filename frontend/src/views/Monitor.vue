<script setup lang="ts">
import { formatDateTime } from '../utils/dateTime'
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts/core'
import { LineChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { ApiError } from '../api/request'
import { ElMessage } from 'element-plus'
import { useI18n } from 'vue-i18n'
import {
  getContainerHistory,
  getContainers,
  getHost,
  getHostHistory,
  type ContainerMetric,
  type ContainerView,
  type HostMetric,
  type HostView
} from '../api/monitor'
import { useThemeStore } from '../stores/theme'

echarts.use([LineChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])

const themeStore = useThemeStore()
const { t, locale } = useI18n()
const activeTab = ref('host')
const host = ref<HostView | null>(null)
const hostHistory = ref<HostMetric[]>([])
const containers = ref<ContainerView[]>([])
const selectedContainer = ref('')
const containerHistory = ref<ContainerMetric[]>([])
const hostChartEl = ref<HTMLElement | null>(null)
const containerChartEl = ref<HTMLElement | null>(null)
let hostChart: echarts.ECharts | null = null
let containerChart: echarts.ECharts | null = null
let timer: number | null = null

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

function percent(used?: number, total?: number) {
  return used && total ? Math.min(100, Math.round((used * 100) / total)) : 0
}

function chartTheme() {
  return themeStore.theme === 'dark' ? 'dark' : undefined
}

function initHostChart() {
  if (!hostChartEl.value) {
    return
  }
  hostChart?.dispose()
  hostChart = echarts.init(hostChartEl.value, chartTheme())
  hostChart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'axis' },
    legend: { data: [t('monitor.cpuLegend'), t('monitor.memoryPercentLegend')] },
    grid: { left: 45, right: 20, top: 40, bottom: 30, containLabel: true },
    xAxis: { type: 'category', data: hostHistory.value.map((item) => formatDateTime(item.sampledAt)) },
    yAxis: { type: 'value', max: 100 },
    series: [
      {
        name: t('monitor.cpuLegend'),
        type: 'line',
        smooth: true,
        showSymbol: false,
        data: hostHistory.value.map((item) => item.cpuPercent ?? 0)
      },
      {
        name: t('monitor.memoryPercentLegend'),
        type: 'line',
        smooth: true,
        showSymbol: false,
        data: hostHistory.value.map((item) => percent(item.memUsed, item.memTotal))
      }
    ]
  })
}

function initContainerChart() {
  if (!containerChartEl.value) {
    return
  }
  containerChart?.dispose()
  containerChart = echarts.init(containerChartEl.value, chartTheme())
  containerChart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'axis' },
    legend: { data: [t('monitor.cpuLegend'), t('monitor.memoryMbLegend')] },
    grid: { left: 45, right: 20, top: 40, bottom: 30, containLabel: true },
    xAxis: { type: 'category', data: containerHistory.value.map((item) => formatDateTime(item.sampledAt)) },
    yAxis: { type: 'value' },
    series: [
      {
        name: t('monitor.cpuLegend'),
        type: 'line',
        smooth: true,
        showSymbol: false,
        data: containerHistory.value.map((item) => item.cpuPercent ?? 0)
      },
      {
        name: t('monitor.memoryMbLegend'),
        type: 'line',
        smooth: true,
        showSymbol: false,
        data: containerHistory.value.map((item) => Math.round((item.memUsage ?? 0) / 1024 / 1024))
      }
    ]
  })
}

async function loadHost() {
  host.value = await getHost()
  hostHistory.value = await getHostHistory(24)
  await nextTick()
  initHostChart()
}

async function loadContainers() {
  containers.value = await getContainers()
  if (!selectedContainer.value && containers.value.length > 0) {
    selectedContainer.value = containers.value[0].containerId
  }
  if (selectedContainer.value) {
    containerHistory.value = await getContainerHistory(selectedContainer.value, 24)
  }
  await nextTick()
  initContainerChart()
}

async function refresh() {
  try {
    if (activeTab.value === 'host') {
      await loadHost()
    } else {
      await loadContainers()
    }
  } catch (error: any) {
    if (!(error instanceof ApiError)) ElMessage.error(t('monitor.loadFailed'))
  }
}

async function onContainerChange() {
  await loadContainers()
}

watch(activeTab, () => refresh())
watch(() => themeStore.theme, () => {
  if (activeTab.value === 'host') {
    initHostChart()
  } else {
    initContainerChart()
  }
})
watch(locale, () => {
  if (activeTab.value === 'host') {
    initHostChart()
  } else {
    initContainerChart()
  }
})

onMounted(async () => {
  await refresh()
  timer = window.setInterval(refresh, 10000)
})
onBeforeUnmount(() => {
  if (timer !== null) {
    window.clearInterval(timer)
  }
  hostChart?.dispose()
  containerChart?.dispose()
})
</script>

<template>
  <div>
    <el-tabs v-model="activeTab">
      <el-tab-pane :label="t('ui.主机监控')" name="host">
        <div class="cards">
          <el-card><div class="card-label">{{ t('ui.CPU') }}</div><div class="card-value">{{ host?.cpuPercent ?? 'N/A' }}{{ host?.cpuPercent !== undefined ? '%' : '' }}</div></el-card>
          <el-card>
            <div class="card-label">{{ t('ui.内存') }}</div>
            <div class="card-value">
              <span>{{ formatBytes(host?.memUsed) }}</span> / <span>{{ formatBytes(host?.memTotal) }}</span>
            </div>
          </el-card>
          <el-card>
            <div class="card-label">{{ t('ui.磁盘') }}</div>
            <div class="card-value">
              <span>{{ formatBytes(host?.diskUsed) }}</span> / <span>{{ formatBytes(host?.diskTotal) }}</span>
            </div>
          </el-card>
        </div>
        <el-card class="chart-card">
          <template #header>{{ t('ui.近 24 小时主机资源') }}</template>
          <div ref="hostChartEl" class="chart"></div>
        </el-card>
      </el-tab-pane>

      <el-tab-pane :label="t('ui.容器监控')" name="containers">
        <el-table :data="containers" border size="small">
          <el-table-column prop="containerName" :label="t('ui.容器')" min-width="180" show-overflow-tooltip />
          <el-table-column :label="t('ui.CPU')" width="90">
            <template #default="{ row }">{{ row.cpuPercent }}%</template>
          </el-table-column>
          <el-table-column :label="t('ui.内存')" min-width="180">
            <template #default="{ row }">{{ formatBytes(row.memUsage) }} / {{ formatBytes(row.memLimit) }}</template>
          </el-table-column>
          <el-table-column :label="t('ui.网络 RX/TX')" min-width="170">
            <template #default="{ row }">{{ formatBytes(row.netRx) }} / {{ formatBytes(row.netTx) }}</template>
          </el-table-column>
          <el-table-column label="Block IO" min-width="170">
            <template #default="{ row }">{{ formatBytes(row.blockRead) }} / {{ formatBytes(row.blockWrite) }}</template>
          </el-table-column>
          <el-table-column prop="pids" :label="t('ui.进程数')" width="90" />
        </el-table>
        <div class="container-toolbar">
          <el-select v-model="selectedContainer" :placeholder="t('ui.选择容器查看历史')" style="width: 260px" @change="onContainerChange">
            <el-option v-for="c in containers" :key="c.containerId" :label="c.containerName" :value="c.containerId" />
          </el-select>
        </div>
        <el-card class="chart-card">
          <template #header>{{ t('ui.近 24 小时容器资源') }}</template>
          <div ref="containerChartEl" class="chart"></div>
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<style scoped>
.cards {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}
.card-label {
  color: var(--dp-text-secondary);
  font-size: 13px;
}
.card-value {
  margin-top: 8px;
  font-size: 22px;
  font-weight: 600;
}
.card-value span {
  white-space: nowrap;
}
.chart-card {
  margin-top: 16px;
}
.chart {
  height: 360px;
}
.container-toolbar {
  margin-top: 16px;
}

@media (max-width: 600px) {
  .cards {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
