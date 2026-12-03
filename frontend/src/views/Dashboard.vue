<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getDockerConnection, type DockerConnectionStatus } from '../api/docker'

const connection = ref<DockerConnectionStatus | null>(null)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    connection.value = await getDockerConnection()
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div v-loading="loading">
    <el-card>
      <template #header>Docker Engine 状态</template>
      <div v-if="connection">
        <el-tag :type="connection.connected ? 'success' : 'danger'">
          {{ connection.connected ? '已连接' : '连接异常' }}
        </el-tag>
        <div v-if="connection.connected" class="meta">
          Engine: {{ connection.engineVersion }} · API: {{ connection.apiVersion }}
        </div>
        <div v-else class="meta">{{ connection.error }}</div>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.meta {
  margin-top: 12px;
  color: #606266;
}
</style>
