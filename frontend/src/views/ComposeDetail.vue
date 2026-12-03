<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import YamlEditor from '../components/YamlEditor.vue'
import YamlDiff from '../components/YamlDiff.vue'
import {
  deleteProject,
  downProject,
  getProject,
  getVersion,
  projectContainers,
  projectLogs,
  restartProject,
  restoreVersion,
  stopProject,
  upProject,
  updateProject,
  validateProject,
  type ComposeProject,
  type ComposeProjectDetail,
  type ComposeValidateResult,
  type ComposeVersionSummary
} from '../api/compose'
import { getTask, type SysTask } from '../api/task'
import type { ContainerItem } from '../api/container'

const route = useRoute()
const router = useRouter()
const projectId = Number(route.params.id)

const project = ref<ComposeProject | null>(null)
const yamlText = ref('')
const envText = ref('')
const versions = ref<ComposeVersionSummary[]>([])
const containers = ref<ContainerItem[]>([])
const loading = ref(false)

const validationVisible = ref(false)
const validation = ref<ComposeValidateResult | null>(null)

const taskVisible = ref(false)
const currentTask = ref<SysTask | null>(null)
let taskTimer: number | null = null

const logsVisible = ref(false)
const logsText = ref('')

const diffVisible = ref(false)
const diffOriginal = ref('')
const diffModified = ref('')
const diffVersion = ref(0)

const downVisible = ref(false)
const downRemoveVolumes = ref(false)

const deleteVisible = ref(false)
const deleteOptions = ref({ removeVolumes: false, deleteFiles: true })
const deleting = ref(false)

const statusTag: Record<string, string> = {
  PENDING: 'info',
  RUNNING: 'primary',
  SUCCESS: 'success',
  FAILED: 'danger',
  CANCELLED: 'warning'
}

function applyDetail(detail: ComposeProjectDetail) {
  project.value = detail.project
  yamlText.value = detail.yaml || ''
  envText.value = detail.env || ''
  versions.value = detail.versions || []
}

async function load() {
  loading.value = true
  try {
    const detail = await getProject(projectId)
    applyDetail(detail)
    await loadContainers()
  } finally {
    loading.value = false
  }
}

async function loadContainers() {
  try {
    containers.value = await projectContainers(projectId)
  } catch {
    containers.value = []
  }
}

async function onSave() {
  if (!project.value) {
    return
  }
  await updateProject(projectId, {
    name: project.value.projectName,
    description: project.value.description,
    yaml: yamlText.value,
    env: envText.value
  })
  ElMessage.success('已保存并生成新版本')
  await load()
}

async function onValidate() {
  validation.value = await validateProject(projectId)
  validationVisible.value = true
}

async function onUp() {
  const task = await upProject(projectId)
  openTask(task)
}

async function onStop() {
  await stopProject(projectId)
  ElMessage.success('项目已停止')
  await loadContainers()
}

async function onRestart() {
  await restartProject(projectId)
  ElMessage.success('项目已重启')
  await loadContainers()
}

function openDown() {
  downRemoveVolumes.value = false
  downVisible.value = true
}

async function confirmDown() {
  const task = await downProject(projectId, downRemoveVolumes.value)
  downVisible.value = false
  openTask(task)
}

async function onLogs() {
  logsText.value = await projectLogs(projectId, 300)
  logsVisible.value = true
}

async function openDiff(versionNo: number) {
  const version = await getVersion(projectId, versionNo)
  diffOriginal.value = version.yamlContent
  diffModified.value = yamlText.value
  diffVersion.value = versionNo
  diffVisible.value = true
}

async function onRestore(versionNo: number) {
  try {
    await ElMessageBox.confirm(
      `将把当前 Compose YAML 恢复为版本 v${versionNo}，并生成一个新版本，是否继续？`,
      '恢复版本',
      { type: 'warning', confirmButtonText: '恢复', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  const detail = await restoreVersion(projectId, versionNo)
  applyDetail(detail)
  diffVisible.value = false
  ElMessage.success('版本已恢复')
}

function openDelete() {
  deleteOptions.value = { removeVolumes: false, deleteFiles: true }
  deleteVisible.value = true
}

async function confirmDelete() {
  try {
    await ElMessageBox.confirm(
      '将执行 compose down 并删除该项目，该操作不可恢复，是否继续？',
      '危险操作确认',
      { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  deleting.value = true
  try {
    await deleteProject(projectId, deleteOptions.value.removeVolumes, deleteOptions.value.deleteFiles)
    ElMessage.success('项目已删除')
    router.push('/compose')
  } finally {
    deleting.value = false
  }
}

async function openTask(task: SysTask) {
  currentTask.value = task
  taskVisible.value = true
  await refreshTask(task.id)
  if (currentTask.value && !isTerminal(currentTask.value.status)) {
    taskTimer = window.setInterval(() => refreshTask(task.id), 800)
  }
}

async function refreshTask(id: number) {
  const task = await getTask(id)
  currentTask.value = task
  if (isTerminal(task.status)) {
    clearTaskTimer()
    await loadContainers()
  }
}

function clearTaskTimer() {
  if (taskTimer !== null) {
    window.clearInterval(taskTimer)
    taskTimer = null
  }
}

function isTerminal(status: string) {
  return ['SUCCESS', 'FAILED', 'CANCELLED'].includes(status)
}

function onTaskClosed() {
  clearTaskTimer()
}

onMounted(load)
onBeforeUnmount(clearTaskTimer)
</script>

<template>
  <div v-loading="loading">
    <el-card v-if="project" class="header-card">
      <div class="project-header">
        <div>
          <div class="project-title">
            {{ project.projectName }}
            <el-tag size="small" :type="project.source === 'CREATED' ? 'success' : 'info'">
              {{ project.source }}
            </el-tag>
          </div>
          <div class="project-meta">
            <span>服务数：{{ project.serviceCount }}</span>
            <span>最后部署：{{ project.lastDeployedAt || '-' }}</span>
            <span class="dir">{{ project.projectDir }}</span>
          </div>
        </div>
        <div class="actions">
          <el-button type="primary" @click="onSave">保存</el-button>
          <el-button @click="onValidate">校验</el-button>
          <el-button type="success" plain @click="onUp">部署</el-button>
          <el-button @click="onStop">停止</el-button>
          <el-button @click="onRestart">重启</el-button>
          <el-button type="warning" plain @click="openDown">Down</el-button>
          <el-button @click="onLogs">日志</el-button>
          <el-button type="danger" plain @click="openDelete">删除</el-button>
        </div>
      </div>
    </el-card>

    <el-row :gutter="16">
      <el-col :span="17">
        <YamlEditor v-model="yamlText" height="600px" />
        <el-card class="env-card">
          <template #header>.env 文件（可选）</template>
          <el-input v-model="envText" type="textarea" :rows="4" placeholder="每行 KEY=VALUE" />
        </el-card>
        <el-card class="containers-card">
          <template #header>项目容器</template>
          <el-table :data="containers" border size="small">
            <el-table-column prop="name" label="容器" min-width="200" show-overflow-tooltip />
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag size="small" :type="row.state === 'running' ? 'success' : 'info'">{{ row.state }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态详情" min-width="180" show-overflow-tooltip />
            <el-table-column prop="ports" label="端口" min-width="160" show-overflow-tooltip />
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="7">
        <el-card>
          <template #header>版本历史</template>
          <div v-if="versions.length === 0" class="muted">暂无版本</div>
          <div v-for="version in versions" :key="version.id" class="version-item">
            <div class="version-head">
              <span class="version-no">v{{ version.versionNo }}</span>
              <span class="version-note">{{ version.changeNote || '-' }}</span>
            </div>
            <div class="version-time">{{ version.createdAt }}</div>
            <div class="version-actions">
              <el-button link type="primary" size="small" @click="openDiff(version.versionNo)">查看 Diff</el-button>
              <el-button link type="warning" size="small" @click="onRestore(version.versionNo)">恢复</el-button>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="validationVisible" title="Compose 配置校验" width="640px">
      <template v-if="validation">
        <el-alert
          :type="validation.valid ? 'success' : 'error'"
          :closable="false"
          :title="validation.valid ? '校验通过' : `校验失败（退出码 ${validation.exitCode}）`"
        />
        <pre class="output-box">{{ validation.output || '无输出' }}</pre>
      </template>
      <template #footer>
        <el-button @click="validationVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="taskVisible" title="任务进度" width="560px" @closed="onTaskClosed">
      <template v-if="currentTask">
        <div class="task-line">
          <el-tag :type="statusTag[currentTask.status] || 'info'">{{ currentTask.status }}</el-tag>
          <span>{{ currentTask.taskName }}</span>
        </div>
        <el-progress
          :percentage="currentTask.progress || 0"
          :status="currentTask.status === 'FAILED' ? 'exception' : undefined"
        />
        <pre v-if="currentTask.output" class="output-box">{{ currentTask.output }}</pre>
        <div v-if="currentTask.errorMsg" class="task-error">{{ currentTask.errorMsg }}</div>
      </template>
      <template #footer>
        <el-button @click="taskVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="logsVisible" title="项目日志" width="72%">
      <pre class="output-box logs-box">{{ logsText || '暂无日志' }}</pre>
    </el-dialog>

    <el-dialog v-model="diffVisible" title="版本 Diff（左侧：历史版本 / 右侧：当前内容）" width="86%">
      <YamlDiff :original="diffOriginal" :modified="diffModified" height="540px" />
      <template #footer>
        <el-button @click="diffVisible = false">关闭</el-button>
        <el-button type="warning" @click="onRestore(diffVersion)">恢复版本 v{{ diffVersion }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="downVisible" title="Down 项目" width="460px">
      <el-alert
        type="warning"
        :closable="false"
        title="将停止并删除项目容器和网络，持久化数据卷默认保留。"
      />
      <el-checkbox v-model="downRemoveVolumes" class="delete-option">同时删除匿名卷（-v）</el-checkbox>
      <template #footer>
        <el-button @click="downVisible = false">取消</el-button>
        <el-button type="warning" @click="confirmDown">确认执行</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="deleteVisible" title="删除 Compose 项目" width="480px">
      <el-alert
        type="warning"
        :closable="false"
        title="将执行 compose down 并删除项目记录，该操作不可恢复。"
      />
      <el-checkbox v-model="deleteOptions.removeVolumes" class="delete-option">同时删除匿名卷（-v）</el-checkbox>
      <el-checkbox v-model="deleteOptions.deleteFiles" class="delete-option">删除项目文件目录</el-checkbox>
      <template #footer>
        <el-button @click="deleteVisible = false">取消</el-button>
        <el-button type="danger" :loading="deleting" @click="confirmDelete">确认删除</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.header-card {
  margin-bottom: 16px;
}
.project-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}
.project-title {
  font-size: 18px;
  font-weight: 600;
  display: flex;
  gap: 8px;
  align-items: center;
}
.project-meta {
  margin-top: 8px;
  display: flex;
  gap: 18px;
  color: var(--dp-text-secondary);
  font-size: 13px;
  flex-wrap: wrap;
}
.dir {
  font-family: Consolas, Monaco, monospace;
}
.actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  justify-content: flex-end;
}
.env-card,
.containers-card {
  margin-top: 16px;
}
.version-item {
  padding: 10px 0;
  border-bottom: 1px solid #ebeef5;
}
.version-head {
  display: flex;
  justify-content: space-between;
  gap: 8px;
}
.version-no {
  font-weight: 600;
}
.version-note {
  color: var(--dp-text-secondary);
  font-size: 13px;
}
.version-time {
  color: var(--dp-text-muted);
  font-size: 12px;
  margin-top: 4px;
}
.version-actions {
  margin-top: 4px;
}
.muted {
  color: var(--dp-text-muted);
}
.output-box {
  margin-top: 14px;
  max-height: 360px;
  overflow: auto;
  background: #0f172a;
  color: #e2e8f0;
  border-radius: 6px;
  padding: 12px;
  font-size: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
}
.logs-box {
  margin-top: 0;
}
.task-line {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 14px;
}
.task-error {
  margin-top: 14px;
  color: #f56c6c;
  white-space: pre-wrap;
}
.delete-option {
  display: block;
  margin-top: 14px;
}
</style>
