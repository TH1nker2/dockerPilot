<script setup lang="ts">
import { formatDateTime } from '../utils/dateTime'
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { listTasks, type SysTask } from '../api/task'
import { downloadExport } from '../api/image'
import { useStatusLabel } from '../composables/useStatusLabel'

const items = ref<SysTask[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(20)
const status = ref('')
const loading = ref(false)
const autoRefresh = ref(true)
const { t } = useI18n()
const statusLabel = useStatusLabel()
let timer: number | null = null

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
    const data = await listTasks({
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

function startTimer() {
  stopTimer()
  if (autoRefresh.value) {
    timer = window.setInterval(load, 3000)
  }
}

function stopTimer() {
  if (timer !== null) {
    window.clearInterval(timer)
    timer = null
  }
}

function onAutoRefreshChange() {
  startTimer()
}

async function onDownload(row: SysTask) {
  try {
    await downloadExport(row.id, row.result)
    ElMessage.success(t('task.downloadStarted'))
  } catch (error: any) {
    ElMessage.error(error?.message || t('task.downloadFailed'))
  }
}

onMounted(() => {
  load()
  startTimer()
})
onBeforeUnmount(stopTimer)
</script>

<template>
  <div>
    <div class="toolbar">
      <el-select v-model="status" :placeholder="t('ui.全部状态')" clearable style="width: 160px" @change="refresh">
        <el-option :label="t('ui.等待中')" value="PENDING" />
        <el-option :label="t('ui.执行中')" value="RUNNING" />
        <el-option :label="t('ui.成功')" value="SUCCESS" />
        <el-option :label="t('ui.失败')" value="FAILED" />
        <el-option :label="t('ui.已取消')" value="CANCELLED" />
      </el-select>
      <el-button type="primary" @click="refresh">{{ t('ui.查询') }}</el-button>
      <el-button @click="load">{{ t('ui.刷新') }}</el-button>
      <el-switch v-model="autoRefresh" :active-text="t('ui.自动刷新')" @change="onAutoRefreshChange" />
    </div>

    <el-table v-loading="loading" :data="items" border stripe>
      <el-table-column prop="id" :label="t('ui.ID')" width="70" />
      <el-table-column prop="taskType" :label="t('ui.类型')" width="150" />
      <el-table-column prop="taskName" :label="t('ui.任务')" min-width="220" show-overflow-tooltip />
      <el-table-column :label="t('ui.状态')" width="100">
        <template #default="{ row }">
          <el-tag :type="statusTag[row.status] || 'info'" size="small">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('ui.进度')" width="160">
        <template #default="{ row }">
          <el-progress
            :percentage="row.progress || 0"
            :status="row.status === 'FAILED' ? 'exception' : undefined"
            :stroke-width="10"
          />
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" :label="t('ui.创建时间')" width="210" show-overflow-tooltip>
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column prop="output" :label="t('ui.输出')" min-width="180" show-overflow-tooltip />
      <el-table-column :label="t('ui.操作')" width="120" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.taskType === 'IMAGE_EXPORT' && row.status === 'SUCCESS'"
            link
            type="primary"
            @click="onDownload(row)"
          >
            {{ t('ui.下载') }}
          </el-button>
          <span v-else class="muted">-</span>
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
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 16px;
}
.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
.muted {
  color: var(--dp-text-muted);
}
</style>
