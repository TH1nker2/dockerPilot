<script setup lang="ts">
import { formatDateTime } from '../utils/dateTime'
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { useStatusLabel } from '../composables/useStatusLabel'
import {
  createProject,
  deleteProject,
  importDirectory,
  listExternalProjects,
  listProjects,
  type ComposeProject,
  type ExternalProject
} from '../api/compose'

const router = useRouter()
const { t } = useI18n()
const statusLabel = useStatusLabel()
const items = ref<ComposeProject[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(20)
const search = ref('')
const loading = ref(false)

const createVisible = ref(false)
const creating = ref(false)
const createForm = ref({
  name: '',
  description: '',
  yaml: '',
  env: ''
})

const importVisible = ref(false)
const importing = ref(false)
const importForm = ref({ name: '', description: '', yaml: '', dir: '' })
const externalVisible = ref(false)
const externalProjects = ref<ExternalProject[]>([])

const deleteVisible = ref(false)
const deleteTarget = ref<ComposeProject | null>(null)
const deleteOptions = ref({ removeVolumes: false, deleteFiles: true })
const deleting = ref(false)

const defaultYaml = `services:
  app:
    image: alpine:3.20
    command: ["sh", "-c", "echo hello; sleep 300"]
    restart: "no"
`

async function load() {
  loading.value = true
  try {
    const data = await listProjects({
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

function openCreate() {
  createForm.value = { name: '', description: '', yaml: defaultYaml, env: '' }
  createVisible.value = true
}

function openImport() {
  importForm.value = { name: '', description: '', yaml: '', dir: '' }
  importVisible.value = true
}

async function openExternal() {
  externalProjects.value = await listExternalProjects()
  externalVisible.value = true
}

async function onImportDir() {
  if (!importForm.value.name.trim() || !importForm.value.dir?.trim()) {
    ElMessage.warning(t('compose.dirRequired'))
    return
  }
  importing.value = true
  try {
    const project = await importDirectory(importForm.value.name.trim(), importForm.value.dir.trim())
    ElMessage.success(t('compose.dirImported'))
    importVisible.value = false
    router.push(`/compose/${project.id}`)
  } finally {
    importing.value = false
  }
}

async function handleImportFile(options: any) {
  const file = options.file as File
  importForm.value.yaml = await file.text()
  if (!importForm.value.name) {
    importForm.value.name = file.name
      .replace(/\.(ya?ml)$/i, '')
      .toLowerCase()
      .replace(/[^a-z0-9_-]/g, '-')
  }
  options.onSuccess?.({})
}

async function onImport() {
  if (!importForm.value.name.trim() || !importForm.value.yaml.trim()) {
    ElMessage.warning(t('compose.fileRequired'))
    return
  }
  importing.value = true
  try {
    const project = await createProject({
      name: importForm.value.name.trim(),
      description: importForm.value.description,
      yaml: importForm.value.yaml,
      source: 'IMPORTED'
    })
    ElMessage.success(t('compose.imported'))
    importVisible.value = false
    router.push(`/compose/${project.id}`)
  } finally {
    importing.value = false
  }
}

async function onCreate() {
  if (!createForm.value.name.trim()) {
    ElMessage.warning(t('compose.nameRequired'))
    return
  }
  if (!createForm.value.yaml.trim()) {
    ElMessage.warning(t('compose.yamlRequired'))
    return
  }
  creating.value = true
  try {
    const project = await createProject({
      name: createForm.value.name.trim(),
      description: createForm.value.description,
      yaml: createForm.value.yaml,
      env: createForm.value.env
    })
    ElMessage.success(t('compose.created'))
    createVisible.value = false
    router.push(`/compose/${project.id}`)
  } finally {
    creating.value = false
  }
}

function goDetail(project: ComposeProject) {
  router.push(`/compose/${project.id}`)
}

function openDelete(project: ComposeProject) {
  deleteTarget.value = project
  deleteOptions.value = { removeVolumes: false, deleteFiles: true }
  deleteVisible.value = true
}

async function confirmDelete() {
  if (!deleteTarget.value) {
    return
  }
  try {
    await ElMessageBox.confirm(
      t('compose.deleteConfirm', { name: deleteTarget.value.projectName }),
      t('compose.dangerTitle'),
      { type: 'warning', confirmButtonText: t('common.delete'), cancelButtonText: t('common.cancel') }
    )
  } catch {
    return
  }
  deleting.value = true
  try {
    await deleteProject(
      deleteTarget.value.id,
      deleteOptions.value.removeVolumes,
      deleteOptions.value.deleteFiles
    )
    ElMessage.success(t('compose.deleted'))
    deleteVisible.value = false
    load()
  } finally {
    deleting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="resource-list">
    <div class="resource-toolbar">
      <div class="resource-filters">
        <el-input
          v-model="search"
          :placeholder="t('ui.按项目名 / 描述搜索')"
          clearable
          style="width: 260px"
          @keyup.enter="refresh"
        />
        <el-button @click="refresh">{{ t('ui.查询') }}</el-button>
        <el-button @click="load">{{ t('ui.刷新') }}</el-button>
      </div>
      <div class="resource-actions">
        <el-button type="primary" @click="openCreate">{{ t('ui.创建项目') }}</el-button>
        <el-button @click="openImport">{{ t('ui.导入项目') }}</el-button>
        <el-button @click="openExternal">{{ t('ui.外部项目') }}</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="items">
      <el-table-column :label="t('ui.项目名称')" min-width="180">
        <template #default="{ row }">
          <el-link type="primary" @click="goDetail(row)">{{ row.projectName }}</el-link>
        </template>
      </el-table-column>
      <el-table-column prop="description" :label="t('ui.描述')" min-width="200" show-overflow-tooltip />
      <el-table-column prop="serviceCount" :label="t('ui.服务数')" width="90" />
      <el-table-column :label="t('ui.来源')" width="110">
        <template #default="{ row }">
          <el-tag size="small" :type="row.source === 'CREATED' ? 'success' : 'info'">{{ statusLabel(row.source) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="lastDeployedAt" :label="t('ui.最后部署')" width="210" show-overflow-tooltip />
      <el-table-column prop="updatedAt" :label="t('ui.更新时间')" width="210" show-overflow-tooltip>
        <template #default="{ row }">{{ formatDateTime(row.updatedAt) }}</template>
      </el-table-column>
      <el-table-column :label="t('ui.操作')" width="160" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="goDetail(row)">{{ t('ui.打开') }}</el-button>
          <el-button link type="danger" @click="openDelete(row)">{{ t('ui.删除') }}</el-button>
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

    <el-dialog append-to-body v-model="createVisible" :title="t('ui.创建 Compose 项目')" width="720px">
      <el-form label-width="100px">
        <el-form-item :label="t('ui.项目名称')" required>
          <el-input v-model="createForm.name" :placeholder="t('compose.namePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('ui.项目描述')">
          <el-input v-model="createForm.description" />
        </el-form-item>
        <el-form-item :label="t('ui.Compose YAML')" required>
          <el-input v-model="createForm.yaml" type="textarea" :rows="12" class="yaml-textarea" />
        </el-form-item>
        <el-form-item :label="t('ui.env文件')">
          <el-input v-model="createForm.env" type="textarea" :rows="4" :placeholder="t('compose.envPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="creating" @click="onCreate">{{ t('common.create') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog append-to-body v-model="importVisible" :title="t('ui.导入 Compose 项目')" width="720px">
      <el-form label-width="100px">
        <el-form-item :label="t('ui.项目名称')" required>
          <el-input v-model="importForm.name" :placeholder="t('compose.namePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('ui.项目描述')">
          <el-input v-model="importForm.description" />
        </el-form-item>
        <el-form-item :label="t('ui.Compose 文件')">
          <el-upload :show-file-list="false" :http-request="handleImportFile" accept=".yml,.yaml">
            <el-button>{{ t('compose.selectComposeFile') }}</el-button>
          </el-upload>
        </el-form-item>
        <el-form-item :label="t('ui.YAML 内容')">
          <el-input v-model="importForm.yaml" type="textarea" :rows="12" class="yaml-textarea" />
        </el-form-item>
        <el-form-item :label="t('ui.从目录导入')">
          <el-input v-model="importForm.dir" :placeholder="t('compose.dirPlaceholder')" />
          <el-button class="dir-button" @click="onImportDir">{{ t('ui.从目录导入') }}</el-button>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="importVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="importing" @click="onImport">{{ t('ui.导入项目') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog append-to-body v-model="externalVisible" :title="t('ui.外部 Compose 项目')" width="720px">
      <el-alert
        type="info"
        :closable="false"
        :title="t('compose.externalReadonlyWarning')"
      />
      <el-table :data="externalProjects" border size="small" style="margin-top: 12px">
        <el-table-column prop="name" :label="t('ui.项目名称')" min-width="180" />
        <el-table-column prop="workingDir" :label="t('ui.工作目录')" min-width="300" show-overflow-tooltip />
        <el-table-column prop="containerCount" :label="t('ui.容器数')" width="90" />
      </el-table>
      <el-empty v-if="externalProjects.length === 0" :description="t('ui.暂无外部项目')" />
    </el-dialog>

    <el-dialog append-to-body v-model="deleteVisible" :title="t('ui.删除 Compose 项目')" width="480px">
      <el-alert
        type="warning"
        :closable="false"
        :title="t('compose.deleteWarning')"
      />
      <el-checkbox v-model="deleteOptions.removeVolumes" class="delete-option">{{ t('compose.removeAnonymousVolumes') }}</el-checkbox>
      <el-checkbox v-model="deleteOptions.deleteFiles" class="delete-option">{{ t('compose.deleteFiles') }}</el-checkbox>
      <template #footer>
        <el-button @click="deleteVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="danger" :loading="deleting" @click="confirmDelete">{{ t('common.delete') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
.yaml-textarea :deep(textarea) {
  font-family: Consolas, Monaco, monospace;
}
.delete-option {
  display: block;
  margin-top: 14px;
}
.dir-button {
  margin-left: 10px;
}
</style>
