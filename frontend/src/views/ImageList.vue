<script setup lang="ts">
import { formatDateTime } from '../utils/dateTime'
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox, type TableInstance } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { useStatusLabel } from '../composables/useStatusLabel'
import {
  buildImage,
  downloadExport,
  exportImages,
  getImage,
  imageContainers,
  importImage,
  listImages,
  pullImage,
  pushImage,
  removeImage,
  tagImage,
  type ImageDetail,
  type ImageItem
} from '../api/image'
import { getTask, type SysTask } from '../api/task'

const items = ref<ImageItem[]>([])
const { t } = useI18n()
const statusLabel = useStatusLabel()
const total = ref(0)
const page = ref(1)
const pageSize = ref(20)
const search = ref('')
const loading = ref(false)
const selected = ref<ImageItem[]>([])
const imageTable = ref<TableInstance>()

const pullVisible = ref(false)
const pullForm = ref({ repository: '', tag: 'latest' })
const pullLoading = ref(false)

const tagVisible = ref(false)
const tagForm = ref({ repository: '', tag: 'latest' })
const tagImageId = ref('')

const pushVisible = ref(false)
const pushImageId = ref('')
const pushForm = ref({ repository: '', tag: 'latest' })

const detailVisible = ref(false)
const detail = ref<ImageDetail | null>(null)

const containersVisible = ref(false)
const containerNames = ref<string[]>([])

const taskVisible = ref(false)
const currentTask = ref<SysTask | null>(null)
const importing = ref(false)
const uploadPercent = ref(0)
const buildVisible = ref(false)
const building = ref(false)
const buildFile = ref<File | null>(null)
const buildForm = ref({ tag: '', dockerfile: 'Dockerfile' })
let taskTimer: number | null = null

const statusTag: Record<string, string> = {
  PENDING: 'info',
  RUNNING: 'primary',
  SUCCESS: 'success',
  FAILED: 'danger',
  CANCELLED: 'warning'
}

async function load() {
  loading.value = true
  try {
    const data = await listImages({
      search: search.value || undefined,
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

function onSelectionChange(rows: ImageItem[]) {
  selected.value = rows
}

async function onPull() {
  if (!pullForm.value.repository) {
    ElMessage.warning(t('image.repositoryRequired'))
    return
  }
  pullLoading.value = true
  try {
    await pullImage(pullForm.value.repository, pullForm.value.tag || 'latest')
    ElMessage.success(t('image.pulled'))
    pullVisible.value = false
    load()
  } finally {
    pullLoading.value = false
  }
}

function openTag(row: ImageItem) {
  tagImageId.value = row.id
  tagForm.value = { repository: '', tag: 'latest' }
  tagVisible.value = true
}

function openPush(row: ImageItem) {
  pushImageId.value = row.id
  const first = row.repoTags.find((tag) => tag !== '<none>:<none>') || ''
  const slash = first.lastIndexOf('/')
  const colon = first.lastIndexOf(':')
  pushForm.value = colon > slash
    ? { repository: first.slice(0, colon), tag: first.slice(colon + 1) }
    : { repository: first, tag: 'latest' }
  pushVisible.value = true
}

async function onPush() {
  if (!pushForm.value.repository) {
    ElMessage.warning(t('image.targetRequired'))
    return
  }
  await pushImage(pushForm.value.repository, pushForm.value.tag || 'latest')
  ElMessage.success(t('image.pushed'))
  pushVisible.value = false
}

async function onTag() {
  if (!tagForm.value.repository) {
    ElMessage.warning(t('image.targetRequired'))
    return
  }
  await tagImage(tagImageId.value, tagForm.value.repository, tagForm.value.tag || 'latest')
  ElMessage.success(t('image.tagged'))
  tagVisible.value = false
  load()
}

async function onDetail(row: ImageItem) {
  detail.value = await getImage(row.id)
  detailVisible.value = true
}

async function onContainers(row: ImageItem) {
  const list = (await imageContainers(row.id)) as Array<{ name: string }>
  containerNames.value = list.map((item) => item.name)
  containersVisible.value = true
}

async function onRemove(row: ImageItem) {
  try {
    await ElMessageBox.confirm(
      t('image.deleteConfirm', { name: row.repoTags[0] || row.id.substring(0, 19) }),
      t('image.dangerTitle'),
      { type: 'warning', confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel') }
    )
  } catch {
    return
  }
  await removeImage(row.id, true)
  const selectedRow = selected.value.find((image) => image.id === row.id)
  if (selectedRow) {
    imageTable.value?.toggleRowSelection(selectedRow, false)
  }
  ElMessage.success(t('image.deleted'))
  await load()
}

async function onExport() {
  if (selected.value.length === 0) return
  const refs = selected.value.map((image) =>
    image.repoTags.find((tag) => tag && tag !== '<none>:<none>') ?? image.id
  )
  const task = await exportImages(refs)
  openTask(task)
}

async function handleUpload(options: any) {
  const file = options.file as File
  importing.value = true
  uploadPercent.value = 0
  try {
    const task = await importImage(file, (percent) => {
      uploadPercent.value = percent
    })
    ElMessage.success(t('image.importCreated'))
    openTask(task)
    options.onSuccess?.(task)
  } catch (error) {
    options.onError?.(error)
  } finally {
    importing.value = false
  }
}

function openBuild() {
  buildFile.value = null
  buildForm.value = { tag: '', dockerfile: 'Dockerfile' }
  buildVisible.value = true
}

function handleBuildFile(options: any) {
  buildFile.value = options.file as File
  options.onSuccess?.({})
}

async function onBuild() {
  if (!buildFile.value || !buildForm.value.tag.trim()) {
    ElMessage.warning(t('image.buildRequired'))
    return
  }
  building.value = true
  try {
    const task = await buildImage(buildFile.value, buildForm.value.tag.trim(), buildForm.value.dockerfile)
    buildVisible.value = false
    openTask(task)
  } finally {
    building.value = false
  }
}

async function openTask(task: SysTask) {
  currentTask.value = task
  taskVisible.value = true
  await refreshTask(task.id)
  if (currentTask.value && !isTerminal(currentTask.value.status)) {
    startPolling(task.id)
  }
}

async function refreshTask(id: number) {
  const task = await getTask(id)
  currentTask.value = task
  if (isTerminal(task.status)) {
    clearTaskTimer()
  }
}

function startPolling(id: number) {
  clearTaskTimer()
  taskTimer = window.setInterval(() => {
    refreshTask(id)
  }, 800)
}

function clearTaskTimer() {
  if (taskTimer !== null) {
    window.clearInterval(taskTimer)
    taskTimer = null
  }
}

function onTaskClosed() {
  clearTaskTimer()
}

async function onDownload() {
  if (!currentTask.value) {
    return
  }
  try {
    await downloadExport(currentTask.value.id, currentTask.value.result)
    ElMessage.success(t('image.downloadStarted'))
  } catch (error: any) {
    ElMessage.error(error?.message || t('image.downloadFailed'))
  }
}

function isTerminal(status: string) {
  return ['SUCCESS', 'FAILED', 'CANCELLED'].includes(status)
}

function formatBytes(value: number) {
  if (value === null || value === undefined) {
    return '-'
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

onMounted(load)
onBeforeUnmount(clearTaskTimer)
</script>

<template>
  <div class="resource-list">
    <div class="resource-toolbar">
      <div class="resource-filters">
        <el-input
          v-model="search"
          :placeholder="t('ui.按镜像 ID / 标签搜索')"
          clearable
          style="width: 260px"
          @keyup.enter="refresh"
        />
        <el-button @click="refresh">{{ t('ui.查询') }}</el-button>
        <el-button @click="load">{{ t('ui.刷新') }}</el-button>
      </div>
      <div class="resource-actions">
        <el-button type="primary" @click="pullVisible = true">{{ t('ui.拉取镜像') }}</el-button>
        <el-button @click="openBuild">{{ t('ui.构建镜像') }}</el-button>
        <el-upload :show-file-list="false" :http-request="handleUpload" accept=".tar">
          <el-button>{{ t('ui.导入镜像') }}</el-button>
        </el-upload>
        <el-button :disabled="selected.length === 0" @click="onExport">
          {{ t('ui.导出所选') }} ({{ selected.length }})
        </el-button>
        <div v-if="importing" class="upload-progress">
          <el-progress :percentage="uploadPercent" :stroke-width="8" style="width: 180px" />
        </div>
      </div>
    </div>

    <el-table ref="imageTable" v-loading="loading" :data="items" row-key="id" @selection-change="onSelectionChange">
      <el-table-column type="selection" width="48" reserve-selection />
      <el-table-column :label="t('ui.镜像')" min-width="260" show-overflow-tooltip>
        <template #default="{ row }">
          <span v-if="row.repoTags && row.repoTags.length">{{ row.repoTags.join(' | ') }}</span>
          <span v-else class="muted">&lt;none&gt;</span>
        </template>
      </el-table-column>
      <el-table-column label="ID" width="150">
        <template #default="{ row }">{{ row.id.replace('sha256:', '').substring(0, 12) }}</template>
      </el-table-column>
      <el-table-column :label="t('ui.大小')" width="110">
        <template #default="{ row }">{{ formatBytes(row.size) }}</template>
      </el-table-column>
      <el-table-column :label="t('ui.创建时间')" width="170">
        <template #default="{ row }">{{ formatDateTime(row.created) }}</template>
      </el-table-column>
      <el-table-column prop="containers" :label="t('ui.容器数')" width="90" />
      <el-table-column :label="t('ui.操作')" width="300" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="onDetail(row)">{{ t('ui.详情') }}</el-button>
          <el-button link type="primary" @click="openTag(row)">Tag</el-button>
          <el-button link type="primary" @click="openPush(row)">{{ t('ui.推送') }}</el-button>
          <el-button link type="primary" @click="onContainers(row)">{{ t('ui.关联容器') }}</el-button>
          <el-button link type="danger" @click="onRemove(row)">{{ t('ui.删除') }}</el-button>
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

    <el-dialog append-to-body v-model="pullVisible" :title="t('ui.拉取镜像')" width="460px">
      <el-form label-width="90px">
        <el-form-item :label="t('ui.仓库地址')">
          <el-input v-model="pullForm.repository" :placeholder="t('image.pullRepositoryPlaceholder')" />
        </el-form-item>
        <el-form-item label="Tag">
          <el-input v-model="pullForm.tag" placeholder="latest" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pullVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="pullLoading" @click="onPull">{{ t('ui.拉取') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog append-to-body v-model="tagVisible" :title="t('ui.镜像标签')" width="460px">
      <el-form label-width="90px">
        <el-form-item :label="t('ui.目标仓库')">
          <el-input v-model="tagForm.repository" :placeholder="t('image.tagRepositoryPlaceholder')" />
        </el-form-item>
        <el-form-item label="Tag">
          <el-input v-model="tagForm.tag" placeholder="latest" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="tagVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="onTag">{{ t('ui.确定') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog append-to-body v-model="pushVisible" :title="t('ui.推送镜像')" width="460px">
      <el-form label-width="90px">
        <el-form-item :label="t('ui.目标仓库')">
          <el-input v-model="pushForm.repository" :placeholder="t('image.pushRepositoryPlaceholder')" />
        </el-form-item>
        <el-form-item label="Tag">
          <el-input v-model="pushForm.tag" placeholder="latest" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pushVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="onPush">{{ t('ui.推送') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog append-to-body v-model="buildVisible" :title="t('ui.构建镜像')" width="520px">
      <el-form label-width="110px">
        <el-form-item :label="t('ui.镜像名称')">
          <el-input v-model="buildForm.tag" :placeholder="t('image.buildTagPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('ui.Dockerfile')">
          <el-input v-model="buildForm.dockerfile" placeholder="Dockerfile" />
        </el-form-item>
        <el-form-item :label="t('ui.构建上下文')">
          <el-upload :show-file-list="false" :http-request="handleBuildFile" accept=".tar">
            <el-button>{{ t('ui.选择上下文 tar') }}</el-button>
          </el-upload>
          <span v-if="buildFile" class="file-name">{{ buildFile.name }}</span>
        </el-form-item>
        <el-alert
          type="info"
          :closable="false"
          :title="t('image.offlineBuildWarning')"
        />
      </el-form>
      <template #footer>
        <el-button @click="buildVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="building" @click="onBuild">{{ t('ui.开始构建') }}</el-button>
      </template>
    </el-dialog>

    <el-drawer append-to-body v-model="detailVisible" :title="t('ui.镜像详情')" size="45%">
      <template v-if="detail">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="ID">{{ detail.id }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.标签')">{{ detail.repoTags?.join(' | ') || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.摘要')">{{ detail.repoDigests?.join(' | ') || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.大小')">{{ formatBytes(detail.size) }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.创建时间')">{{ formatDateTime(detail.created) }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.操作系统')">{{ detail.os || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.作者')">{{ detail.author || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.启动命令')">{{ detail.cmd?.join(' ') || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.环境变量')">
            <div v-for="e in detail.env" :key="e" class="env-line">{{ e }}</div>
            <span v-if="!detail.env || detail.env.length === 0">-</span>
          </el-descriptions-item>
        </el-descriptions>
      </template>
    </el-drawer>

    <el-dialog append-to-body v-model="containersVisible" :title="t('ui.关联容器')" width="500px">
      <el-empty v-if="containerNames.length === 0" :description="t('ui.暂无容器使用该镜像')" />
      <el-tag v-for="name in containerNames" :key="name" class="container-tag">{{ name }}</el-tag>
    </el-dialog>

    <el-dialog append-to-body v-model="taskVisible" :title="t('ui.任务进度')" width="560px" @closed="onTaskClosed">
      <template v-if="currentTask">
        <div class="task-line">
          <el-tag :type="statusTag[currentTask.status] || 'info'">{{ statusLabel(currentTask.status) }}</el-tag>
          <span class="task-name">{{ currentTask.taskName }}</span>
        </div>
        <el-progress
          :percentage="currentTask.progress || 0"
          :status="currentTask.status === 'FAILED' ? 'exception' : undefined"
        />
        <div v-if="currentTask.output" class="task-output">{{ currentTask.output }}</div>
        <div v-if="currentTask.errorMsg" class="task-error">{{ currentTask.errorMsg }}</div>
      </template>
      <template #footer>
        <el-button
          v-if="currentTask && currentTask.taskType === 'IMAGE_EXPORT' && currentTask.status === 'SUCCESS'"
          type="primary"
          @click="onDownload"
        >
          {{ t('ui.下载导出文件') }}
        </el-button>
        <el-button @click="taskVisible = false">{{ t('ui.关闭') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
.muted {
  color: var(--dp-text-muted);
}
.file-name {
  margin-left: 10px;
  color: var(--dp-text-secondary);
  font-size: 12px;
}
.upload-progress {
  display: flex;
  align-items: center;
}
.env-line {
  font-size: 12px;
  line-height: 1.6;
}
.container-tag {
  margin: 0 8px 8px 0;
}
.task-line {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 14px;
}
.task-name {
  color: var(--dp-text-secondary);
}
.task-output {
  margin-top: 14px;
  color: var(--dp-text-secondary);
  font-size: 13px;
  white-space: pre-wrap;
}
.task-error {
  margin-top: 14px;
  color: #f56c6c;
  font-size: 13px;
  white-space: pre-wrap;
}
</style>
