<script setup lang="ts">
import { formatDateTime } from '../utils/dateTime'
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { getRegistryMirrors, type RegistryMirrorState } from '../api/system'
import { mirrorDiff, sameMirrors, validateMirrors } from '../utils/registryMirrors'

interface MirrorDraft {
  baseline: string[] | null
  rows: { id: number; address: string }[]
  edited: boolean
}

const { t } = useI18n()
const reading = ref(false)
const readFailed = ref(false)
const current = ref<RegistryMirrorState | null>(null)
const lastKnown = ref<RegistryMirrorState | null>(null)
const targetChanged = ref(false)
const savedDrafts = new Map<string, MirrorDraft>()
const draft = ref<MirrorDraft>({ baseline: null, rows: [], edited: false })
let key = ''
let nextId = 0

const addresses = computed(() => draft.value.rows.map(row => row.address))
const validation = computed(() => validateMirrors(addresses.value))
const invalid = computed(() => validation.value.some(item => item.error !== null))
const desired = computed(() => validation.value.flatMap(item => item.value === null ? [] : [item.value]))
const diff = computed(() => mirrorDiff(draft.value.baseline ?? [], desired.value))
const config = computed(() => invalid.value ? '' : renderConfig(desired.value))
const rollback = computed(() => draft.value.baseline === null ? '' : renderConfig(draft.value.baseline))
const live = computed(() => current.value?.status === 'AVAILABLE' && !readFailed.value ? current.value : null)
const comparison = computed(() => {
  if (!live.value?.mirrors || invalid.value) return t('mirrors.unverified')
  return sameMirrors(live.value.mirrors, desired.value) ? t('mirrors.applied') : t('mirrors.different')
})
const target = computed(() => current.value?.engineName || lastKnown.value?.engineName)
const checkedAt = computed(() => readFailed.value ? lastKnown.value?.checkedAt : current.value?.checkedAt)
const platform = computed(() => (current.value?.operatingSystem || lastKnown.value?.operatingSystem || '').toLowerCase())
const desktop = computed(() => platform.value.includes('docker desktop') ||
  current.value?.endpoint.toLowerCase().includes('/pipe/dockerdesktop'))

function renderConfig(values: string[]) {
  return JSON.stringify({ 'registry-mirrors': values }, null, 2)
}

function makeDraft(baseline: string[] | null, rows = baseline ?? [], edited = false): MirrorDraft {
  return { baseline, rows: rows.map(address => ({ id: nextId++, address })), edited }
}

async function refresh() {
  if (reading.value) return
  reading.value = true
  try {
    const state = await getRegistryMirrors()
    if (state.status !== 'UNREACHABLE') {
      const newKey = JSON.stringify([state.endpoint, state.engineId || state.engineName])
      if (newKey !== key) {
        const previous = key
        if (previous) savedDrafts.set(previous, draft.value)
        targetChanged.value = Boolean(previous)
        const baseline = state.mirrors
        draft.value = savedDrafts.get(newKey) ??
          (!previous && draft.value.edited ? makeDraft(baseline, addresses.value, true) : makeDraft(baseline))
        if (previous) lastKnown.value = null
        key = newKey
      }
      if (state.status === 'AVAILABLE') {
        if (!draft.value.edited) draft.value = makeDraft(state.mirrors)
        else if (draft.value.baseline === null) draft.value.baseline = state.mirrors
        lastKnown.value = state
      }
    }
    current.value = state
    readFailed.value = false
  } catch {
    readFailed.value = true
  } finally {
    reading.value = false
  }
}

function add() {
  draft.value.edited = true
  draft.value.rows.push({ id: nextId++, address: '' })
}

function remove(index: number) {
  draft.value.edited = true
  draft.value.rows.splice(index, 1)
}

function move(index: number, offset: number) {
  const rows = draft.value.rows
  const other = index + offset
  if (other < 0 || other >= rows.length) return
  draft.value.edited = true
  const [row] = rows.splice(index, 1)
  rows.splice(other, 0, row)
}

async function copy(text: string) {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success(t('mirrors.copied'))
  } catch {
    ElMessage.info(t('mirrors.copyManually'))
  }
}

onMounted(refresh)
</script>

<template>
  <div class="mirror-settings">
    <el-card>
      <template #header>
        <div class="mirror-heading">
          <strong>{{ t('mirrors.running') }}</strong>
          <el-button :loading="reading" @click="refresh">{{ t('mirrors.refresh') }}</el-button>
        </div>
      </template>
      <p v-if="current?.endpoint" class="target"><strong v-if="target">{{ target }}</strong> <code>{{ current.endpoint }}</code></p>
      <p v-if="checkedAt" class="hint">
        {{ t('mirrors.checkedAt', { time: formatDateTime(checkedAt) }) }}
      </p>
      <p v-if="readFailed || current?.status === 'UNREACHABLE'" role="status">{{ t('mirrors.unreachable') }}</p>
      <p v-else-if="current?.status === 'UNSUPPORTED'" role="status">{{ t('mirrors.unsupported') }}</p>
      <p v-else-if="!current && reading" role="status">{{ t('mirrors.reading') }}</p>
      <p v-if="targetChanged" role="status">{{ t('mirrors.targetChanged') }}</p>
      <template v-if="lastKnown?.mirrors">
        <p v-if="!live" class="hint">{{ t('mirrors.stale') }}</p>
        <ol v-if="lastKnown.mirrors.length" class="address-list">
          <li v-for="(address, index) in lastKnown.mirrors" :key="index">{{ address }}</li>
        </ol>
        <p v-else>{{ t('mirrors.empty') }}</p>
      </template>
      <el-tag v-if="current || readFailed" :type="live && !invalid && sameMirrors(live.mirrors ?? [], desired) ? 'success' : 'info'">
        {{ comparison }}
      </el-tag>
    </el-card>

    <el-card>
      <template #header>
        <div class="mirror-heading">
          <strong>{{ t('mirrors.draft') }}</strong>
          <el-button type="primary" plain @click="add">{{ t('mirrors.add') }}</el-button>
        </div>
      </template>
      <p v-if="!draft.rows.length">{{ t('mirrors.emptyDraft') }}</p>
      <ol v-else class="mirror-rows">
        <li v-for="(row, index) in draft.rows" :key="row.id">
          <div class="mirror-row">
            <el-input
              v-model="row.address"
              :aria-label="t('mirrors.address', { index: index + 1 })"
              :aria-describedby="validation[index]?.error ? 'mirror-error-' + row.id : undefined"
              :aria-invalid="Boolean(validation[index]?.error)"
              placeholder="https://mirror.example.com"
              @input="draft.edited = true"
            />
            <div class="mirror-actions">
              <el-button :disabled="index === 0" @click="move(index, -1)">{{ t('mirrors.moveUp') }}</el-button>
              <el-button :disabled="index === draft.rows.length - 1" @click="move(index, 1)">{{ t('mirrors.moveDown') }}</el-button>
              <el-button type="danger" plain @click="remove(index)">{{ t('common.delete') }}</el-button>
            </div>
          </div>
          <p v-if="validation[index]?.error" :id="'mirror-error-' + row.id" class="mirror-error">
            {{ validation[index].error === 'duplicate' ? t('mirrors.duplicate') : t('mirrors.invalid') }}
          </p>
        </li>
      </ol>
      <div v-if="!invalid" class="mirror-preview">
        <h3>{{ t('mirrors.preview') }}</h3>
        <ul v-if="draft.baseline !== null" class="address-list">
          <li v-for="address in diff.added" :key="'+' + address">{{ t('mirrors.added', { address }) }}</li>
          <li v-for="address in diff.removed" :key="'-' + address">{{ t('mirrors.removed', { address }) }}</li>
          <li v-if="diff.reordered">{{ t('mirrors.reordered') }}</li>
          <li v-if="!diff.added.length && !diff.removed.length && !diff.reordered">{{ t('mirrors.noChanges') }}</li>
        </ul>
        <p v-else class="hint">{{ t('mirrors.noBaseline') }}</p>
        <pre tabindex="0">{{ config }}</pre>
        <p>{{ t('mirrors.impact') }}</p>
        <div class="mirror-actions">
          <el-button type="primary" @click="copy(config)">{{ t('mirrors.copyConfig') }}</el-button>
        </div>
      </div>
      <details v-if="rollback" class="rollback">
        <summary>{{ t('mirrors.previous') }}</summary>
        <pre tabindex="0">{{ rollback }}</pre>
        <el-button @click="copy(rollback)">{{ t('mirrors.copyPrevious') }}</el-button>
      </details>
    </el-card>

    <el-card>
      <template #header><strong>{{ t('mirrors.apply') }}</strong></template>
      <ol class="steps">
        <li>{{ desktop ? t('mirrors.desktopStep') : t('mirrors.engineStep') }}</li>
        <li>{{ desktop ? t('mirrors.desktopApply') : t('mirrors.engineApply') }}</li>
        <li>{{ t('mirrors.verifyStep') }}</li>
      </ol>
      <p>{{ t('mirrors.pullCheck') }}</p>
    </el-card>
  </div>
</template>

<style scoped>
.mirror-settings {
  display: grid;
  gap: 16px;
}
.mirror-heading,
.mirror-row,
.mirror-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
.mirror-heading {
  flex-wrap: wrap;
  justify-content: space-between;
}
.mirror-row {
  flex-wrap: wrap;
}
.mirror-row .el-input {
  flex: 1 1 260px;
  min-width: 0;
}
.mirror-actions {
  flex-wrap: wrap;
}
.mirror-actions .el-button {
  margin-left: 0;
}
.mirror-rows,
.address-list,
.steps {
  padding-inline-start: 24px;
}
.mirror-rows li + li {
  margin-top: 12px;
}
.target,
.address-list {
  overflow-wrap: anywhere;
}
.hint {
  color: var(--dp-text-secondary);
}
.mirror-error {
  margin: 4px 0 0;
  color: var(--dp-signal-danger);
}
.mirror-preview,
.rollback {
  margin-top: 20px;
}
.rollback summary {
  cursor: pointer;
}
pre {
  padding: 12px;
  border-radius: 8px;
  background: var(--dp-bg-page);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
</style>
