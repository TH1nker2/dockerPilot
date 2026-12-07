<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useI18n } from 'vue-i18n'
import {
  connectNetwork,
  createNetwork,
  disconnectNetwork,
  getNetwork,
  listNetworks,
  removeNetwork,
  type NetworkDetail,
  type NetworkItem
} from '../api/network'
import { listContainers, type ContainerItem } from '../api/container'

const items = ref<NetworkItem[]>([])
const { t } = useI18n()
const search = ref('')
const loading = ref(false)
const createVisible = ref(false)
const createForm = ref({ name: '', driver: 'bridge' })
const detailVisible = ref(false)
const detail = ref<NetworkDetail | null>(null)
const connectVisible = ref(false)
const connectNetworkId = ref('')
const targetContainer = ref('')
const containers = ref<ContainerItem[]>([])

async function load() {
  loading.value = true
  try {
    items.value = await listNetworks(search.value || undefined)
  } finally {
    loading.value = false
  }
}

async function onCreate() {
  if (!createForm.value.name.trim()) {
    ElMessage.warning(t('network.nameRequired'))
    return
  }
  await createNetwork(createForm.value.name.trim(), createForm.value.driver)
  ElMessage.success(t('network.created'))
  createVisible.value = false
  load()
}

async function onRemove(row: NetworkItem) {
  try {
    await ElMessageBox.confirm(
      t('network.deleteConfirm', { name: row.name }),
      t('network.dangerTitle'),
      { type: 'warning' }
    )
  } catch {
    return
  }
  await removeNetwork(row.id)
  ElMessage.success(t('network.deleted'))
  load()
}

async function onDetail(row: NetworkItem) {
  detail.value = await getNetwork(row.id)
  detailVisible.value = true
}

async function openConnect(row: NetworkItem) {
  connectNetworkId.value = row.id
  const data = await listContainers({ page: 1, pageSize: 200 })
  containers.value = data.items
  targetContainer.value = ''
  connectVisible.value = true
}

async function onConnect() {
  if (!targetContainer.value) {
    ElMessage.warning(t('network.containerRequired'))
    return
  }
  await connectNetwork(connectNetworkId.value, targetContainer.value)
  ElMessage.success(t('network.connected'))
  connectVisible.value = false
  load()
}

async function onDisconnect(networkId: string, containerId: string) {
  try {
    await ElMessageBox.confirm(
      t('network.disconnectConfirm'),
      t('network.operationTitle'),
      { type: 'warning' }
    )
  } catch {
    return
  }
  await disconnectNetwork(networkId, containerId)
  ElMessage.success(t('network.disconnected'))
  if (detail.value) {
    detail.value = await getNetwork(detail.value.id)
  }
  load()
}

onMounted(load)
</script>

<template>
  <div class="resource-list">
    <div class="resource-toolbar">
      <div class="resource-filters">
        <el-input v-model="search" :placeholder="t('ui.按网络名称 / ID 搜索')" clearable style="width: 260px" @keyup.enter="load" />
        <el-button @click="load">{{ t('ui.查询') }}</el-button>
      </div>
      <div class="resource-actions">
        <el-button type="primary" @click="createVisible = true">{{ t('ui.创建网络') }}</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="items">
      <el-table-column prop="name" :label="t('ui.网络名称')" min-width="180" />
      <el-table-column prop="driver" :label="t('ui.驱动')" width="100" />
      <el-table-column prop="scope" label="Scope" width="100" />
      <el-table-column prop="subnet" label="Subnet" min-width="150" />
      <el-table-column prop="gateway" label="Gateway" min-width="140" />
      <el-table-column prop="containerCount" :label="t('ui.容器数')" width="90" />
      <el-table-column :label="t('ui.操作')" width="260" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="onDetail(row)">{{ t('ui.详情') }}</el-button>
          <el-button link type="primary" @click="openConnect(row)">{{ t('ui.连接容器') }}</el-button>
          <el-button link type="danger" @click="onRemove(row)">{{ t('ui.删除') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog append-to-body v-model="createVisible" :title="t('ui.创建网络')" width="440px">
      <el-form label-width="80px">
        <el-form-item :label="t('ui.名称')"><el-input v-model="createForm.name" /></el-form-item>
        <el-form-item :label="t('ui.驱动')">
          <el-select v-model="createForm.driver" style="width: 100%">
            <el-option label="bridge" value="bridge" />
            <el-option label="overlay" value="overlay" />
            <el-option label="macvlan" value="macvlan" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="onCreate">{{ t('common.create') }}</el-button>
      </template>
    </el-dialog>

    <el-drawer append-to-body v-model="detailVisible" :title="t('ui.网络详情')" size="45%">
      <template v-if="detail">
        <el-descriptions :column="1" border>
          <el-descriptions-item :label="t('ui.名称')">{{ detail.name }}</el-descriptions-item>
          <el-descriptions-item label="ID">{{ detail.id }}</el-descriptions-item>
          <el-descriptions-item :label="t('ui.驱动')">{{ detail.driver }}</el-descriptions-item>
          <el-descriptions-item label="Subnet">{{ detail.subnet || '-' }}</el-descriptions-item>
          <el-descriptions-item label="Gateway">{{ detail.gateway || '-' }}</el-descriptions-item>
          <el-descriptions-item label="Internal">{{ detail.internal ? t('common.yes') : t('common.no') }}</el-descriptions-item>
        </el-descriptions>
        <el-divider>{{ t('ui.关联容器') }}</el-divider>
        <el-empty v-if="!detail.containers?.length" :description="t('ui.暂无关联容器')" />
        <div v-for="c in detail.containers" :key="c.id" class="container-row">
          <span>{{ c.name }}</span>
          <el-button link type="danger" @click="onDisconnect(detail!.id, c.id)">{{ t('ui.断开') }}</el-button>
        </div>
      </template>
    </el-drawer>

    <el-dialog append-to-body v-model="connectVisible" :title="t('ui.连接容器到网络')" width="460px">
      <el-select v-model="targetContainer" filterable :placeholder="t('ui.选择容器')" style="width: 100%">
        <el-option v-for="c in containers" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <template #footer>
        <el-button @click="connectVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="onConnect">{{ t('ui.连接') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.container-row {
  display: flex;
  justify-content: space-between;
  padding: 6px 0;
  border-bottom: 1px solid var(--dp-border);
}
</style>
