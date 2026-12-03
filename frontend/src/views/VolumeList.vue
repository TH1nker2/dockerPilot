<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useI18n } from 'vue-i18n'
import {
  createVolume,
  getVolume,
  listVolumes,
  removeVolume,
  type VolumeDetail,
  type VolumeItem
} from '../api/volume'

const items = ref<VolumeItem[]>([])
const { t } = useI18n()
const search = ref('')
const loading = ref(false)
const createVisible = ref(false)
const createForm = ref({ name: '', driver: 'local' })
const detailVisible = ref(false)
const detail = ref<VolumeDetail | null>(null)

async function load() {
  loading.value = true
  try {
    items.value = await listVolumes(search.value || undefined)
  } finally {
    loading.value = false
  }
}

async function onCreate() {
  if (!createForm.value.name.trim()) {
    ElMessage.warning('请输入数据卷名称')
    return
  }
  await createVolume(createForm.value.name.trim(), createForm.value.driver)
  ElMessage.success('数据卷创建成功')
  createVisible.value = false
  load()
}

async function onRemove(row: VolumeItem) {
  try {
    await ElMessageBox.confirm(
      `确定删除数据卷 ${row.name} 吗？删除后数据不可恢复。`,
      '危险操作确认',
      { type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await removeVolume(row.name, false)
    ElMessage.success('数据卷已删除')
    load()
  } catch (error: any) {
    if (error?.message?.includes('正在被容器使用')) {
      try {
        await ElMessageBox.confirm(`${error.message}，是否强制删除？`, '强制删除', { type: 'error' })
        await removeVolume(row.name, true)
        ElMessage.success('数据卷已强制删除')
        load()
      } catch {
        // 用户取消
      }
    } else {
      ElMessage.error(error?.message || '删除失败')
    }
  }
}

async function onDetail(row: VolumeItem) {
  detail.value = await getVolume(row.name)
  detailVisible.value = true
}

onMounted(load)
</script>

<template>
  <div>
    <div class="toolbar">
      <el-input v-model="search" :placeholder="t('ui.按数据卷名称搜索')" clearable style="width: 260px" @keyup.enter="load" />
      <el-button type="primary" @click="load">{{ t('ui.查询') }}</el-button>
      <el-button type="primary" plain @click="createVisible = true">{{ t('ui.创建数据卷') }}</el-button>
    </div>

    <el-table v-loading="loading" :data="items" border stripe>
      <el-table-column prop="name" :label="t('ui.名称')" min-width="220" />
      <el-table-column prop="driver" :label="t('ui.驱动')" width="120" />
      <el-table-column prop="mountpoint" :label="t('ui.挂载点')" min-width="320" show-overflow-tooltip />
      <el-table-column :label="t('ui.操作')" width="160" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="onDetail(row)">{{ t('ui.详情') }}</el-button>
          <el-button link type="danger" @click="onRemove(row)">{{ t('ui.删除') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="createVisible" :title="t('ui.创建数据卷')" width="440px">
      <el-form label-width="80px">
        <el-form-item :label="t('ui.名称')"><el-input v-model="createForm.name" /></el-form-item>
        <el-form-item :label="t('ui.驱动')"><el-input v-model="createForm.driver" placeholder="local" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="onCreate">{{ t('common.create') }}</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" :title="t('ui.数据卷详情')" size="45%">
      <template v-if="detail">
        <el-descriptions :column="1" border>
          <el-descriptions-item :label="t('ui.名称')">{{ detail.name }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.驱动')">{{ detail.driver }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.挂载点')">{{ detail.mountpoint }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.关联容器')">
            <div v-for="c in detail.containers" :key="c.id">{{ c.name }}</div>
            <span v-if="!detail.containers?.length">-</span>
          </el-descriptions-item>
        </el-descriptions>
      </template>
    </el-drawer>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}
</style>
