<script setup lang="ts">
import { formatDateTime } from '../utils/dateTime'
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useI18n } from 'vue-i18n'
import TerminalPanel from '../components/TerminalPanel.vue'
import { useStatusLabel } from '../composables/useStatusLabel'
import {
  createContainer,
  downloadContainerLogs,
  getContainer,
  listContainers,
  pauseContainer,
  removeContainer,
  renameContainer,
  restartContainer,
  resumeContainer,
  startContainer,
  stopContainer,
  streamContainerLogs,
  type ContainerDetail,
  type ContainerItem
} from '../api/container'

const items = ref<ContainerItem[]>([])
const { t } = useI18n()
const statusLabel = useStatusLabel()
const total = ref(0)
const page = ref(1)
const pageSize = ref(20)
const search = ref('')
const status = ref('')
const loading = ref(false)

const detail = ref<ContainerDetail | null>(null)
const detailVisible = ref(false)

const renameVisible = ref(false)
const renameTarget = ref<ContainerItem | null>(null)
const renameName = ref('')

const terminalVisible = ref(false)
const terminalContainerId = ref('')

const createVisible = ref(false)
const creating = ref(false)
const createForm = ref({
  image: '',
  name: '',
  command: '',
  entrypoint: '',
  envText: '',
  portsText: '',
  bindsText: '',
  network: '',
  restartPolicy: 'no',
  privileged: false,
  dnsText: '',
  cpuLimit: null as number | null,
  memoryLimitMb: null as number | null
})

const logsVisible = ref(false)
const logsLoading = ref(false)
const logsText = ref('')
const logsKeyword = ref('')
const logsContainerId = ref('')
const logsContainer = ref<HTMLElement | null>(null)
let logsRequest: AbortController | null = null

const stateTag: Record<string, string> = {
  running: 'success',
  exited: 'info',
  created: 'info',
  paused: 'warning',
  restarting: 'warning',
  dead: 'danger'
}

async function load() {
  loading.value = true
  try {
    const data = await listContainers({
      search: search.value || undefined,
      status: status.value || undefined,
      page: page.value,
      pageSize: pageSize.value
    })
    items.value = data.items
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function refresh() {
  page.value = 1
  load()
}

function openCreate() {
  createForm.value = {
    image: '',
    name: '',
    command: '',
    entrypoint: '',
    envText: '',
    portsText: '',
    bindsText: '',
    network: '',
    restartPolicy: 'no',
    privileged: false,
    dnsText: '',
    cpuLimit: null,
    memoryLimitMb: null
  }
  createVisible.value = true
}

function splitLines(text: string) {
  return text
    .split('\n')
    .map((line) => line.trim())
    .filter(Boolean)
}

async function onCreate() {
  if (!createForm.value.image.trim()) {
    ElMessage.warning(t('container.imageRequired'))
    return
  }
  creating.value = true
  try {
    await createContainer({
      image: createForm.value.image.trim(),
      name: createForm.value.name || undefined,
      command: createForm.value.command || undefined,
      entrypoint: createForm.value.entrypoint || undefined,
      env: splitLines(createForm.value.envText),
      ports: splitLines(createForm.value.portsText),
      binds: splitLines(createForm.value.bindsText),
      network: createForm.value.network || undefined,
      restartPolicy: createForm.value.restartPolicy,
      privileged: createForm.value.privileged,
      dns: splitLines(createForm.value.dnsText),
      cpuLimit: createForm.value.cpuLimit || undefined,
      memoryLimit: createForm.value.memoryLimitMb ? createForm.value.memoryLimitMb * 1024 * 1024 : undefined
    })
    ElMessage.success(t('container.created'))
    createVisible.value = false
    load()
  } finally {
    creating.value = false
  }
}

function onRecreate() {
  if (!detail.value) {
    return
  }
  const d = detail.value
  createForm.value = {
    image: d.image,
    name: `${d.name}-copy`,
    command: (d.cmd || []).join(' '),
    entrypoint: (d.entrypoint || []).join(' '),
    envText: (d.env || []).join('\n'),
    portsText: (d.ports || [])
      .map((port) => {
        const match = port.match(/:(\d+)->(\d+)\/(\w+)/)
        return match ? `${match[1]}:${match[2]}/${match[3]}` : ''
      })
      .filter(Boolean)
      .join('\n'),
    bindsText: (d.binds || []).join('\n'),
    network: d.networks && d.networks.length > 0 ? d.networks[0] : '',
    restartPolicy: d.restartPolicy || 'no',
    privileged: Boolean(d.privileged),
    dnsText: '',
    cpuLimit: null,
    memoryLimitMb: null
  }
  detailVisible.value = false
  createVisible.value = true
}

async function act(fn: () => Promise<unknown>, label: string, confirm?: string) {
  if (confirm) {
    try {
      await ElMessageBox.confirm(confirm, t('image.dangerTitle'), {
        type: 'warning',
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel')
      })
    } catch {
      return
    }
  }
  await fn()
  ElMessage.success(t('container.actionSuccess', { action: label }))
  load()
}

function onStart(row: ContainerItem) {
  act(() => startContainer(row.id), t('ui.启动'))
}
function onStop(row: ContainerItem) {
  act(() => stopContainer(row.id), t('ui.停止'), t('container.stopConfirm', { name: row.name }))
}
function onRestart(row: ContainerItem) {
  act(() => restartContainer(row.id), t('ui.重启'))
}
function onPause(row: ContainerItem) {
  act(() => pauseContainer(row.id), t('ui.暂停'))
}
function onResume(row: ContainerItem) {
  act(() => resumeContainer(row.id), t('ui.恢复'))
}
function onRemove(row: ContainerItem) {
  act(
    () => removeContainer(row.id, true),
    t('ui.删除'),
    t('container.deleteConfirm', { name: row.name })
  )
}

function openRename(row: ContainerItem) {
  renameTarget.value = row
  renameName.value = row.name
  renameVisible.value = true
}

function openTerminal(row: ContainerItem) {
  terminalContainerId.value = row.id
  terminalVisible.value = true
}

async function onRename() {
  if (!renameTarget.value || !renameName.value.trim()) {
    ElMessage.warning(t('container.nameRequired'))
    return
  }
  await renameContainer(renameTarget.value.id, renameName.value.trim())
  ElMessage.success(t('container.renamed'))
  renameVisible.value = false
  load()
}

async function onDetail(row: ContainerItem) {
  detail.value = await getContainer(row.id)
  detailVisible.value = true
}

async function onLogs(row: ContainerItem) {
  logsRequest?.abort()
  const request = new AbortController()
  logsRequest = request
  logsVisible.value = true
  logsLoading.value = true
  logsText.value = ''
  logsKeyword.value = ''
  logsContainerId.value = row.id
  try {
    await streamContainerLogs(row.id, request.signal, () => {
      logsLoading.value = false
    }, (text) => {
      logsText.value += text + '\n'
    })
  } catch (error) {
    if (!request.signal.aborted) {
      ElMessage.error(error instanceof Error && !(error instanceof TypeError) ? error.message : t('error.logRequestFailed'))
    }
  } finally {
    if (logsRequest === request) {
      logsRequest = null
      logsLoading.value = false
    }
  }
}

const filteredLogs = computed(() => {
  if (!logsKeyword.value) {
    return logsText.value
  }
  return logsText.value
    .split('\n')
    .filter((line) => line.includes(logsKeyword.value))
    .join('\n')
})

async function onDownloadLogs() {
  if (!logsContainerId.value) {
    return
  }
  try {
    await downloadContainerLogs(logsContainerId.value)
    ElMessage.success(t('container.logsStarted'))
  } catch (error: any) {
    ElMessage.error(error?.message || t('container.logsFailed'))
  }
}

function closeLogs() {
  logsRequest?.abort()
  logsRequest = null
  logsLoading.value = false
  logsVisible.value = false
}

onMounted(load)
onBeforeUnmount(closeLogs)
</script>

<template>
  <div class="resource-list">
    <div class="resource-toolbar">
      <div class="resource-filters">
        <el-input v-model="search" :placeholder="t('ui.按名称 / ID / 镜像搜索')" clearable style="width: 260px" @keyup.enter="refresh" />
        <el-select v-model="status" :placeholder="t('ui.全部状态')" clearable style="width: 160px" @change="refresh">
          <el-option :label="t('ui.运行中')" value="running" />
          <el-option :label="t('ui.已退出')" value="exited" />
          <el-option :label="t('ui.已创建')" value="created" />
          <el-option :label="t('ui.已暂停')" value="paused" />
          <el-option :label="t('ui.重启中')" value="restarting" />
        </el-select>
        <el-button @click="refresh">{{ t('ui.查询') }}</el-button>
        <el-button @click="load">{{ t('ui.刷新') }}</el-button>
      </div>
      <div class="resource-actions">
        <el-button type="primary" @click="openCreate">{{ t('ui.创建容器') }}</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="items">
      <el-table-column prop="name" :label="t('ui.名称')" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.name }}
          <el-tag v-if="row.self" type="info" size="small" :title="t('error.selfContainer')">
            {{ t('container.selfLabel') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('ui.状态')" width="110">
        <template #default="{ row }">
          <el-tag :type="stateTag[row.state] || 'info'" size="small">{{ statusLabel(row.state) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="image" :label="t('ui.镜像')" min-width="220" show-overflow-tooltip />
      <el-table-column prop="ports" :label="t('ui.端口')" min-width="160" show-overflow-tooltip />
      <el-table-column prop="composeProject" :label="t('ui.Compose 项目')" width="140" show-overflow-tooltip />
      <el-table-column :label="t('ui.创建时间')" width="170">
        <template #default="{ row }">{{ formatDateTime(row.created) }}</template>
      </el-table-column>
      <el-table-column :label="t('ui.操作')" width="320" fixed="right">
        <template #default="{ row }">
          <div class="container-actions">
            <el-button link type="primary" @click="onDetail(row)">{{ t('ui.详情') }}</el-button>
            <el-button link type="primary" @click="onLogs(row)">{{ t('ui.日志') }}</el-button>
            <el-button link type="primary" :disabled="row.self" @click="openTerminal(row)">{{ t('ui.终端') }}</el-button>
            <el-button v-if="row.state !== 'running'" link type="success" :disabled="row.self" @click="onStart(row)">{{ t('ui.启动') }}</el-button>
            <el-button v-else link type="warning" :disabled="row.self" @click="onStop(row)">{{ t('ui.停止') }}</el-button>
            <el-button link type="primary" :disabled="row.self" @click="onRestart(row)">{{ t('ui.重启') }}</el-button>
            <el-button link type="primary" :disabled="row.self" @click="openRename(row)">{{ t('ui.重命名') }}</el-button>
            <el-button v-if="row.state === 'running'" link type="primary" :disabled="row.self" @click="onPause(row)">{{ t('ui.暂停') }}</el-button>
            <el-button v-if="row.state === 'paused'" link type="primary" :disabled="row.self" @click="onResume(row)">{{ t('ui.恢复') }}</el-button>
            <el-button class="container-remove" link type="danger" :disabled="row.self" @click="onRemove(row)">{{ t('ui.删除') }}</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="page"
      v-model:page-size="pageSize"
      class="pagination"
      layout="total, sizes, prev, pager, next"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      @current-change="load"
      @size-change="refresh"
    />

    <el-dialog append-to-body v-model="createVisible" :title="t('ui.创建容器')" width="640px">
      <el-form class="container-create-form" label-width="100px">
        <el-form-item :label="t('ui.镜像')" required>
          <el-input v-model="createForm.image" :placeholder="t('container.imagePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('ui.容器名称')">
          <el-input v-model="createForm.name" />
        </el-form-item>
        <el-form-item :label="t('ui.Entrypoint')">
          <el-input v-model="createForm.entrypoint" />
        </el-form-item>
        <el-form-item :label="t('ui.启动命令')">
          <el-input v-model="createForm.command" />
        </el-form-item>
        <el-form-item :label="t('ui.环境变量')">
          <el-input v-model="createForm.envText" type="textarea" :rows="3" :placeholder="t('container.envPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('ui.端口映射')">
          <el-input v-model="createForm.portsText" type="textarea" :rows="2" :placeholder="t('container.portsPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('ui.挂载')">
          <el-input v-model="createForm.bindsText" type="textarea" :rows="2" :placeholder="t('container.bindsPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('ui.网络')">
          <el-input v-model="createForm.network" :placeholder="t('container.networkPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('ui.重启策略')">
          <el-select v-model="createForm.restartPolicy" style="width: 200px">
            <el-option :label="t('ui.不自动重启')" value="no" />
            <el-option :label="t('ui.总是重启')" value="always" />
            <el-option :label="t('ui.除非手动停止')" value="unless-stopped" />
            <el-option :label="t('ui.失败时重启')" value="on-failure" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('ui.特权模式')">
          <el-switch v-model="createForm.privileged" />
        </el-form-item>
        <el-form-item :label="t('ui.DNS')">
          <el-input v-model="createForm.dnsText" type="textarea" :rows="2" :placeholder="t('container.dnsPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('ui.CPU 限制')">
          <el-input-number v-model="createForm.cpuLimit" :min="0" :step="0.1" :placeholder="t('container.cpuPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('ui.内存限制（MB）')">
          <el-input-number v-model="createForm.memoryLimitMb" :min="0" :step="64" :placeholder="t('container.memoryPlaceholder')" />
        </el-form-item>
        <el-alert
          type="warning"
          :closable="false"
          :title="t('container.privilegedWarning')"
        />
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="creating" @click="onCreate">{{ t('common.create') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog append-to-body v-model="renameVisible" :title="t('ui.重命名容器')" width="440px">
      <el-form label-width="80px">
        <el-form-item :label="t('ui.新名称')">
          <el-input v-model="renameName" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="renameVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="onRename">{{ t('common.save') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog
      append-to-body
      v-model="terminalVisible"
      :title="`${t('ui.容器终端')} - ${terminalContainerId.slice(0, 12)}`"
      width="72%"
      destroy-on-close
    >
      <TerminalPanel v-if="terminalVisible" :container-id="terminalContainerId" />
    </el-dialog>

    <el-drawer append-to-body v-model="detailVisible" :title="t('ui.容器详情')" size="45%">
      <div class="drawer-actions">
        <el-button type="primary" plain @click="onRecreate">{{ t('ui.克隆 / 重建') }}</el-button>
      </div>
      <template v-if="detail">
        <el-descriptions :column="1" border>
          <el-descriptions-item :label="t('ui.名称')">{{ detail.name }}</el-descriptions-item>
          <el-descriptions-item label="ID">{{ detail.id }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.镜像')">{{ detail.image }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.状态')">{{ statusLabel(detail.state) }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.重启策略')">{{ t(`restartPolicy.${detail.restartPolicy}`) }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.特权模式')">{{ detail.privileged ? t('common.yes') : t('common.no') }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.端口')">{{ detail.ports.join(', ') || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.挂载')">{{ detail.binds.join(', ') || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.网络')">{{ detail.networks.join(', ') || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.命令')">{{ detail.cmd.join(' ') || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.环境变量')">
            <div v-for="e in detail.env" :key="e" class="env-line">{{ e }}</div>
            <span v-if="!detail.env || detail.env.length === 0">-</span>
          </el-descriptions-item>
        </el-descriptions>
      </template>
    </el-drawer>

    <el-dialog append-to-body v-model="logsVisible" :title="t('ui.容器日志')" width="70%" @close="closeLogs">
      <div class="log-toolbar">
        <el-input v-model="logsKeyword" :placeholder="t('ui.关键词过滤')" clearable style="width: 260px" />
        <el-button @click="onDownloadLogs">{{ t('ui.下载日志') }}</el-button>
      </div>
      <div v-loading="logsLoading" ref="logsContainer" class="logs-box">
        <pre>{{ filteredLogs || t('ui.暂无日志输出') }}</pre>
      </div>
      <template #footer>
        <el-button @click="logsVisible = false">{{ t('ui.关闭') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.container-actions {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  align-items: center;
  justify-items: start;
  gap: 2px 8px;
}

.container-actions .el-button {
  margin: 0;
}

.container-remove {
  grid-column: 4;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
.container-create-form :deep(.el-form-item__label) {
  align-self: flex-start;
  align-items: center;
  min-height: var(--el-component-size);
  height: auto;
  line-height: 1.35;
  text-align: right;
}
.logs-box {
  height: 420px;
  overflow: auto;
  background: #0f172a;
  color: #e2e8f0;
  border-radius: 6px;
  padding: 12px;
}
.log-toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
}
.logs-box pre {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-all;
  font-size: 12px;
  line-height: 1.6;
}
.env-line {
  font-size: 12px;
  line-height: 1.6;
}
.drawer-actions {
  margin-bottom: 12px;
}
</style>
