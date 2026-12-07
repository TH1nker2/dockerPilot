<script setup lang="ts">
import { formatDateTime } from '../utils/dateTime'
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { useStatusLabel } from '../composables/useStatusLabel'
import { localizeHealthMessage, localizeHealthName } from '../i18n/health'
import RegistryMirrors from '../components/RegistryMirrors.vue'
import {
  createBackup,
  downloadBackup,
  getSystemConfig,
  getSystemHealth,
  getSystemInfo,
  listBackups,
  restoreBackup,
  updateSystemConfig,
  type BackupInfo,
  type HealthCheck,
  type SystemInfo
} from '../api/system'

const activeTab = ref('basic')
const { t, locale } = useI18n()
const statusLabel = useStatusLabel()
const info = ref<SystemInfo | null>(null)
const compactInfo = window.matchMedia('(max-width: 600px)')
const infoColumns = ref(compactInfo.matches ? 1 : 2)
const backups = ref<BackupInfo[]>([])
const health = ref<HealthCheck[]>([])
const saving = ref(false)
const form = ref({
  sampleSeconds: 10,
  retentionDays: 7,
  logLevel: 'INFO'
})
const localizedHealth = computed(() =>
  health.value.map((item) => ({
    ...item,
    name: localizeHealthName(item.name, t),
    message: localizeHealthMessage(item, locale.value, t)
  }))
)

async function load() {
  info.value = await getSystemInfo()
  const config = await getSystemConfig()
  form.value = {
    sampleSeconds: Math.round(Number(config['monitor.sample-interval-ms'] || 10000) / 1000),
    retentionDays: Number(config['monitor.retention-days'] || 7),
    logLevel: config['logging.level'] || 'INFO'
  }
  backups.value = await listBackups()
  health.value = await getSystemHealth()
}

async function loadHealth() {
  health.value = await getSystemHealth()
}

function healthTag(status: string) {
  return status === 'UP' ? 'success' : status === 'WARN' ? 'warning' : 'danger'
}

async function onSave() {
  saving.value = true
  try {
    await updateSystemConfig({
      'monitor.sample-interval-ms': String(form.value.sampleSeconds * 1000),
      'monitor.retention-days': String(form.value.retentionDays),
      'logging.level': form.value.logLevel
    })
    ElMessage.success(t('settings.configSaved'))
  } finally {
    saving.value = false
  }
}

async function onCreateBackup() {
  const backup = await createBackup()
  ElMessage.success(t('settings.backupCreated', { name: backup.name }))
  backups.value = await listBackups()
}

async function onDownload(backup: BackupInfo) {
  try {
    await downloadBackup(backup.name)
    ElMessage.success(t('settings.downloadStarted'))
  } catch (error: any) {
    ElMessage.error(error?.message || t('settings.downloadFailed'))
  }
}

async function handleRestore(options: any) {
  try {
    await ElMessageBox.confirm(
      t('settings.restorePrompt'),
      t('settings.dangerTitle'),
      { type: 'warning', confirmButtonText: t('settings.restoreAction'), cancelButtonText: t('common.cancel') }
    )
  } catch {
    options.onError?.(new Error('cancelled'))
    return
  }
  await restoreBackup(options.file)
  const message = t('settings.restoreSuccess')
  ElMessage.success(message)
  options.onSuccess?.(message)
}

function formatBytes(value: number) {
  const units = ['B', 'KB', 'MB', 'GB']
  let size = value
  let index = 0
  while (size >= 1024 && index < units.length - 1) {
    size /= 1024
    index++
  }
  return `${size.toFixed(1)} ${units[index]}`
}

function syncInfoColumns(event: MediaQueryListEvent) {
  infoColumns.value = event.matches ? 1 : 2
}

onMounted(() => {
  compactInfo.addEventListener('change', syncInfoColumns)
  load()
})
onBeforeUnmount(() => compactInfo.removeEventListener('change', syncInfoColumns))
</script>

<template>
  <el-tabs v-model="activeTab">
    <el-tab-pane :label="t('ui.基本设置')" name="basic">
      <el-card>
        <el-form label-width="160px" style="max-width: 640px">
          <el-form-item :label="t('ui.监控采样间隔（秒）')">
            <el-input-number v-model="form.sampleSeconds" :min="3" :max="300" />
          </el-form-item>
          <el-form-item :label="t('ui.监控历史保留（天）')">
            <el-input-number v-model="form.retentionDays" :min="1" :max="365" />
          </el-form-item>
          <el-form-item :label="t('ui.系统日志级别')">
            <el-select v-model="form.logLevel" style="width: 200px">
              <el-option label="DEBUG" value="DEBUG" />
              <el-option label="INFO" value="INFO" />
              <el-option label="WARN" value="WARN" />
              <el-option label="ERROR" value="ERROR" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="onSave">{{ t('ui.保存配置') }}</el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </el-tab-pane>

    <el-tab-pane :label="t('ui.系统信息')" name="info">
      <el-card>
        <el-descriptions v-if="info" class="system-info" :column="infoColumns" :label-width="100" border>
          <el-descriptions-item :label="t('ui.版本')">{{ info.version }}</el-descriptions-item>
          <el-descriptions-item label="Java">{{ info.javaVersion }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.操作系统')">{{ info.os }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.架构')">{{ info.arch }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.数据目录')">{{ info.dataDir }}</el-descriptions-item>
          <el-descriptions-item label="Docker Host">{{ info.dockerHost }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.服务器时间')">{{ formatDateTime(info.serverTime) }}</el-descriptions-item>
        </el-descriptions>
      </el-card>
    </el-tab-pane>

    <el-tab-pane :label="t('ui.健康检查')" name="health">
      <el-card>
        <div class="toolbar">
          <el-button type="primary" @click="loadHealth">{{ t('ui.刷新') }}</el-button>
        </div>
        <el-table :data="localizedHealth" border size="small">
          <el-table-column prop="name" :label="t('ui.检查项')" width="180" />
          <el-table-column :label="t('ui.状态')" width="100">
            <template #default="{ row }">
              <el-tag :type="healthTag(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="message" :label="t('ui.说明')" min-width="320" show-overflow-tooltip />
        </el-table>
      </el-card>
    </el-tab-pane>

    <el-tab-pane :label="t('mirrors.title')" name="mirrors" lazy>
      <RegistryMirrors />
    </el-tab-pane>

    <el-tab-pane :label="t('ui.备份恢复')" name="backup">
      <el-card>
        <div class="toolbar">
          <el-button type="primary" @click="onCreateBackup">{{ t('ui.创建备份') }}</el-button>
          <el-upload :show-file-list="false" :http-request="handleRestore" accept=".zip">
            <el-button type="warning" plain>{{ t('ui.上传备份并恢复') }}</el-button>
          </el-upload>
          <span class="hint">{{ t('settings.restartHint') }}</span>
        </div>
        <el-table :data="backups" border size="small" :empty-text="t('ui.暂无备份')">
          <el-table-column prop="name" :label="t('ui.备份文件')" min-width="260" />
          <el-table-column :label="t('ui.大小')" width="120">
            <template #default="{ row }">{{ formatBytes(row.size) }}</template>
          </el-table-column>
          <el-table-column prop="createdAt" :label="t('ui.创建时间')" min-width="220">
            <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column :label="t('ui.操作')" width="100">
            <template #default="{ row }">
              <el-button link type="primary" @click="onDownload(row)">{{ t('ui.下载') }}</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </el-tab-pane>
  </el-tabs>
</template>

<style scoped>
.toolbar {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 16px;
}
.hint {
  color: var(--dp-text-secondary);
  font-size: 12px;
}
.system-info :deep(.el-descriptions__content) {
  overflow-wrap: anywhere;
}
</style>
