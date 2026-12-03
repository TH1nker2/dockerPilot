<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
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
    ElMessage.warning('请输入网络名称')
    return
  }
  await createNetwork(createForm.value.name.trim(), createForm.value.driver)
  ElMessage.success('网络创建成功')
  createVisible.value = false
  load()
}

async function onRemove(row: NetworkItem) {
  try {
    await ElMessageBox.confirm(`确定删除网络 ${row.name} 吗？`, '危险操作确认', { type: 'warning' })
  } catch {
    return
  }
  await removeNetwork(row.id)
  ElMessage.success('网络已删除')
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
    ElMessage.warning('请选择容器')
    return
  }
  await connectNetwork(connectNetworkId.value, targetContainer.value)
  ElMessage.success('容器已连接网络')
  connectVisible.value = false
  load()
}

async function onDisconnect(networkId: string, containerId: string) {
  try {
    await ElMessageBox.confirm('确定断开该容器与网络的连接吗？', '操作确认', { type: 'warning' })
  } catch {
    return
  }
  await disconnectNetwork(networkId, containerId)
  ElMessage.success('已断开连接')
  if (detail.value) {
    detail.value = await getNetwork(detail.value.id)
  }
  load()
}

onMounted(load)
</script>

<template>
  <div>
    <div class="toolbar">
      <el-input v-model="search" placeholder="按网络名称 / ID 搜索" clearable style="width: 260px" @keyup.enter="load" />
      <el-button type="primary" @click="load">查询</el-button>
      <el-button type="primary" plain @click="createVisible = true">创建网络</el-button>
    </div>

    <el-table v-loading="loading" :data="items" border stripe>
      <el-table-column prop="name" label="网络名称" min-width="180" />
      <el-table-column prop="driver" label="驱动" width="100" />
      <el-table-column prop="scope" label="Scope" width="100" />
      <el-table-column prop="subnet" label="Subnet" min-width="150" />
      <el-table-column prop="gateway" label="Gateway" min-width="140" />
      <el-table-column prop="containerCount" label="容器数" width="90" />
      <el-table-column label="操作" width="260" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="onDetail(row)">详情</el-button>
          <el-button link type="primary" @click="openConnect(row)">连接容器</el-button>
          <el-button link type="danger" @click="onRemove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="createVisible" title="创建网络" width="440px">
      <el-form label-width="80px">
        <el-form-item label="名称"><el-input v-model="createForm.name" /></el-form-item>
        <el-form-item label="驱动">
          <el-select v-model="createForm.driver" style="width: 100%">
            <el-option label="bridge" value="bridge" />
            <el-option label="overlay" value="overlay" />
            <el-option label="macvlan" value="macvlan" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" @click="onCreate">创建</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="网络详情" size="45%">
      <template v-if="detail">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="名称">{{ detail.name }}</el-descriptions-item>
          <el-descriptions-item label="ID">{{ detail.id }}</el-descriptions-item>
          <el-descriptions-item label="驱动">{{ detail.driver }}</el-descriptions-item>
          <el-descriptions-item label="Subnet">{{ detail.subnet || '-' }}</el-descriptions-item>
          <el-descriptions-item label="Gateway">{{ detail.gateway || '-' }}</el-descriptions-item>
          <el-descriptions-item label="Internal">{{ detail.internal ? '是' : '否' }}</el-descriptions-item>
        </el-descriptions>
        <el-divider>关联容器</el-divider>
        <el-empty v-if="!detail.containers?.length" description="暂无关联容器" />
        <div v-for="c in detail.containers" :key="c.id" class="container-row">
          <span>{{ c.name }}</span>
          <el-button link type="danger" @click="onDisconnect(detail!.id, c.id)">断开</el-button>
        </div>
      </template>
    </el-drawer>

    <el-dialog v-model="connectVisible" title="连接容器到网络" width="460px">
      <el-select v-model="targetContainer" filterable placeholder="选择容器" style="width: 100%">
        <el-option v-for="c in containers" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <template #footer>
        <el-button @click="connectVisible = false">取消</el-button>
        <el-button type="primary" @click="onConnect">连接</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}
.container-row {
  display: flex;
  justify-content: space-between;
  padding: 6px 0;
  border-bottom: 1px solid var(--dp-border);
}
</style>
