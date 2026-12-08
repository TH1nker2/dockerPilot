<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { formatDateTime } from '../utils/dateTime'
import { onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { listAuditLogs, type AuditLog } from '../api/audit'
import { downloadSystemLog, getSystemLogs } from '../api/log'
import { useStatusLabel } from '../composables/useStatusLabel'

const activeTab = ref('audit')
const { t } = useI18n()
const statusLabel = useStatusLabel()
const items = ref<AuditLog[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(20)
const module = ref('')
const result = ref('')
const keyword = ref('')
const loading = ref(false)
const systemLog = ref('')
const systemLines = ref(200)
const systemKeyword = ref('')
const systemLoading = ref(false)

const resultTag: Record<string, string> = {
  SUCCESS: 'success',
  FAILED: 'danger',
  ACCEPTED: 'primary'
}

async function load() {
  loading.value = true
  try {
    const data = await listAuditLogs({
      module: module.value || undefined,
      result: result.value || undefined,
      keyword: keyword.value || undefined,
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

async function loadSystemLog() {
  systemLoading.value = true
  try {
    systemLog.value = await getSystemLogs(systemLines.value, systemKeyword.value || undefined)
  } finally {
    systemLoading.value = false
  }
}

async function onDownloadSystemLog() {
  try {
    await downloadSystemLog()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : t('error.downloadFailed'))
  }
}

onMounted(load)
</script>

<template>
  <el-tabs v-model="activeTab">
    <el-tab-pane :label="t('ui.审计日志')" name="audit">
      <div>
    <div class="toolbar">
      <el-input
        v-model="module"
        :placeholder="t('ui.按模块筛选（container/image/compose）')"
        clearable
        style="width: 300px"
        @keyup.enter="refresh"
      />
        <el-select v-model="result" :placeholder="t('ui.全部结果')" clearable style="width: 160px" @change="refresh">
          <el-option :label="t('ui.成功')" value="SUCCESS" />
          <el-option :label="t('ui.失败')" value="FAILED" />
          <el-option :label="t('ui.已接收')" value="ACCEPTED" />
      </el-select>
        <el-input v-model="keyword" :placeholder="t('ui.按操作 / 对象 / 错误搜索')" clearable style="width: 240px" @keyup.enter="refresh" />
      <el-button type="primary" @click="refresh">{{ t('ui.查询') }}</el-button>
      <el-button @click="load">{{ t('ui.刷新') }}</el-button>
    </div>

    <el-table v-loading="loading" :data="items" border stripe>
        <el-table-column prop="createdAt" :label="t('ui.时间')" width="210" show-overflow-tooltip>
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="module" :label="t('ui.模块')" width="110" />
        <el-table-column prop="operation" :label="t('ui.操作')" width="130" />
        <el-table-column prop="target" :label="t('ui.对象')" min-width="220" show-overflow-tooltip />
        <el-table-column prop="paramsSummary" :label="t('ui.参数摘要')" min-width="200" show-overflow-tooltip />
        <el-table-column :label="t('ui.结果')" width="100">
        <template #default="{ row }">
          <el-tag size="small" :type="resultTag[row.result] || 'info'">{{ statusLabel(row.result) }}</el-tag>
        </template>
      </el-table-column>
        <el-table-column :label="t('ui.耗时')" width="100">
        <template #default="{ row }">{{ row.durationMs === null || row.durationMs === undefined ? '-' : row.durationMs + ' ms' }}</template>
      </el-table-column>
        <el-table-column prop="errorMsg" :label="t('ui.失败原因')" min-width="200" show-overflow-tooltip />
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
    </el-tab-pane>
    <el-tab-pane :label="t('ui.系统日志')" name="system">
      <div class="toolbar">
        <el-input-number v-model="systemLines" :min="10" :max="5000" :step="100" />
        <el-input v-model="systemKeyword" :placeholder="t('ui.关键词筛选')" clearable style="width: 240px" />
        <el-button type="primary" @click="loadSystemLog">{{ t('ui.查询') }}</el-button>
        <el-button @click="loadSystemLog">{{ t('ui.刷新') }}</el-button>
        <el-button @click="onDownloadSystemLog">{{ t('ui.下载日志') }}</el-button>
      </div>
      <div v-loading="systemLoading" class="log-box">
        <pre>{{ systemLog || t('ui.暂无系统日志') }}</pre>
      </div>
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
.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
.log-box {
  height: 520px;
  overflow: auto;
  background: #0f172a;
  color: #e2e8f0;
  border-radius: 6px;
  padding: 12px;
}
.log-box pre {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-all;
  font-size: 12px;
  line-height: 1.6;
}
</style>
