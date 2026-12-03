<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { listAuditLogs, type AuditLog } from '../api/audit'

const items = ref<AuditLog[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(20)
const module = ref('')
const result = ref('')
const loading = ref(false)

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

onMounted(load)
</script>

<template>
  <div>
    <div class="toolbar">
      <el-input
        v-model="module"
        placeholder="按模块筛选（container/image/compose）"
        clearable
        style="width: 300px"
        @keyup.enter="refresh"
      />
      <el-select v-model="result" placeholder="全部结果" clearable style="width: 160px" @change="refresh">
        <el-option label="成功" value="SUCCESS" />
        <el-option label="失败" value="FAILED" />
        <el-option label="已接收" value="ACCEPTED" />
      </el-select>
      <el-button type="primary" @click="refresh">查询</el-button>
      <el-button @click="load">刷新</el-button>
    </div>

    <el-table v-loading="loading" :data="items" border stripe>
      <el-table-column prop="createdAt" label="时间" width="210" show-overflow-tooltip />
      <el-table-column prop="module" label="模块" width="110" />
      <el-table-column prop="operation" label="操作" width="130" />
      <el-table-column prop="target" label="对象" min-width="220" show-overflow-tooltip />
      <el-table-column prop="paramsSummary" label="参数摘要" min-width="200" show-overflow-tooltip />
      <el-table-column label="结果" width="100">
        <template #default="{ row }">
          <el-tag size="small" :type="resultTag[row.result] || 'info'">{{ row.result }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="耗时" width="100">
        <template #default="{ row }">{{ row.durationMs === null || row.durationMs === undefined ? '-' : row.durationMs + ' ms' }}</template>
      </el-table-column>
      <el-table-column prop="errorMsg" label="失败原因" min-width="200" show-overflow-tooltip />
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
</style>
