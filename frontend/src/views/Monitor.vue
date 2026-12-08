<script setup lang="ts">
import { formatDateTime } from '../utils/dateTime'
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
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
const historyMinutes = 30
const activeTab = ref<'host' | 'container'>('host')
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

function updateChart(tab: 'host' | 'container', configure = false) {
  const isHost = tab === 'host'
  const element = isHost ? hostChartEl.value : containerChartEl.value
  if (!element?.clientWidth || !element.clientHeight || activeTab.value !== tab) return

  let chart = isHost ? hostChart : containerChart
  if (!chart) {
    chart = echarts.init(element, themeStore.theme === 'dark' ? 'dark' : undefined)
    if (isHost) hostChart = chart
    else containerChart = chart
    configure = true
  }

  const history = isHost ? hostHistory.value : containerHistory.value
  const cpuName = t('monitor.cpuLegend')
  const memoryName = t(isHost ? 'monitor.memoryPercentLegend' : 'monitor.memoryMbLegend')
  const series = [
    {
      id: 'cpu',
      name: cpuName,
      type: 'line' as const,
      smooth: true,
      showSymbol: false,
      data: history.map((item) => ({ id: String(item.id), value: item.cpuPercent ?? 0 }))
    },
    {
      id: 'memory',
      name: memoryName,
      type: 'line' as const,
      smooth: true,
      showSymbol: false,
      data: history.map((item) => ({
        id: String(item.id),
        value: 'containerId' in item
          ? Math.round((item.memUsage ?? 0) / 1024 / 1024)
          : percent(item.memUsed, item.memTotal)
      }))
    }
  ]
  chart.setOption({
    ...(configure ? {
      backgroundColor: 'transparent',
      tooltip: { trigger: 'axis' },
      legend: { data: [cpuName, memoryName] },
      grid: { left: 45, right: 20, top: 40, bottom: 30, containLabel: true },
      yAxis: { type: 'value', max: isHost ? 100 : undefined }
    } : {}),
    xAxis: { type: 'category', data: history.map((item) => formatDateTime(item.sampledAt)) },
    series
  })
}

// The history endpoints return the rolling window, ordered oldest first.
function historyChanged(previous: { id: number }[], incoming: { id: number }[]) {
  return previous.length !== incoming.length || incoming.some((sample, index) => sample.id !== previous[index]?.id)
}

let refreshVersion = 0
let refreshing = false
let lastContainer = ''

async function refresh() {
  const version = ++refreshVersion
  refreshing = true
  try {
    if (activeTab.value === 'host') {
      const [view, history] = await Promise.all([getHost(), getHostHistory(historyMinutes)])
      if (version !== refreshVersion) return
      host.value = view
      if (historyChanged(hostHistory.value, history) || !hostChart) {
        hostHistory.value = history
        updateChart('host')
      }
      return
    }

    const list = await getContainers()
    if (version !== refreshVersion) return
    containers.value = list
    const id = list.some((item) => item.containerId === selectedContainer.value)
      ? selectedContainer.value
      : list[0]?.containerId ?? ''
    selectedContainer.value = id
    if (lastContainer !== id) {
      lastContainer = id
      containerHistory.value = []
      updateChart('container')
    }
    const history = id ? await getContainerHistory(id, historyMinutes) : []
    if (version !== refreshVersion) return
    if (historyChanged(containerHistory.value, history) || !containerChart) {
      containerHistory.value = history
      updateChart('container')
    }
  } catch (error) {
    if (version === refreshVersion && !(error instanceof ApiError)) ElMessage.error(t('monitor.loadFailed'))
  } finally {
    if (version === refreshVersion) refreshing = false
  }
}

watch(activeTab, (tab) => {
  updateChart(tab, true)
  void refresh()
}, { flush: 'post' })
watch(() => themeStore.theme, () => {
  hostChart?.dispose()
  containerChart?.dispose()
  hostChart = null
  containerChart = null
  updateChart(activeTab.value)
})
watch(locale, () => updateChart(activeTab.value, true))

const chartResizeObserver = new ResizeObserver(() => {
  const tab = activeTab.value
  const element = tab === 'host' ? hostChartEl.value : containerChartEl.value
  if (!element?.clientWidth || !element.clientHeight) return

  const chart = tab === 'host' ? hostChart : containerChart
  if (chart) {
    chart.resize()
  } else {
    updateChart(tab)
  }
})

watch([hostChartEl, containerChartEl], ([hostElement, containerElement]) => {
  chartResizeObserver.disconnect()
  if (hostElement) chartResizeObserver.observe(hostElement)
  if (containerElement) chartResizeObserver.observe(containerElement)
}, { flush: 'post' })

onMounted(() => {
  void refresh()
  timer = window.setInterval(() => {
    if (!refreshing) void refresh()
  }, 10000)
})
onBeforeUnmount(() => {
  chartResizeObserver.disconnect()
  refreshVersion++
  if (timer !== null) window.clearInterval(timer)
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
          <template #header>{{ t('ui.近 30 分钟主机资源') }}</template>
          <div ref="hostChartEl" class="chart"></div>
        </el-card>
      </el-tab-pane>

      <el-tab-pane :label="t('ui.容器监控')" name="container">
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
          <el-select v-model="selectedContainer" :placeholder="t('ui.选择容器查看历史')" style="width: 260px" @change="refresh">
            <el-option v-for="c in containers" :key="c.containerId" :label="c.containerName" :value="c.containerId" />
          </el-select>
        </div>
        <el-card class="chart-card">
          <template #header>{{ t('ui.近 30 分钟容器资源') }}</template>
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
