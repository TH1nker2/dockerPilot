<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import type * as Monaco from 'monaco-editor'
import { useThemeStore } from '../stores/theme'
import { loadMonaco } from '../utils/monaco'

const props = withDefaults(
  defineProps<{
    original: string
    modified: string
    height?: string
  }>(),
  {
    height: '560px'
  }
)

const themeStore = useThemeStore()
const container = ref<HTMLElement | null>(null)
let monaco: typeof Monaco | null = null
let editor: Monaco.editor.IStandaloneDiffEditor | null = null
let originalModel: Monaco.editor.ITextModel | null = null
let modifiedModel: Monaco.editor.ITextModel | null = null
let disposed = false

function buildModels() {
  if (!monaco) {
    return
  }
  originalModel?.dispose()
  modifiedModel?.dispose()
  originalModel = monaco.editor.createModel(props.original, 'yaml')
  modifiedModel = monaco.editor.createModel(props.modified, 'yaml')
  editor?.setModel({ original: originalModel, modified: modifiedModel })
}

onMounted(async () => {
  const monacoModule = await loadMonaco()
  if (disposed || !container.value) {
    return
  }
  monaco = monacoModule as typeof Monaco
  editor = monaco.editor.createDiffEditor(container.value, {
    theme: themeStore.theme === 'dark' ? 'vs-dark' : 'vs',
    readOnly: true,
    automaticLayout: true,
    renderSideBySide: true,
    minimap: { enabled: false },
    fontSize: 13
  })
  buildModels()
})

watch(
  () => [props.original, props.modified],
  () => buildModels()
)

watch(
  () => themeStore.theme,
  (value) => {
    monaco?.editor.setTheme(value === 'dark' ? 'vs-dark' : 'vs')
  }
)

onBeforeUnmount(() => {
  disposed = true
  editor?.dispose()
  originalModel?.dispose()
  modifiedModel?.dispose()
  editor = null
  monaco = null
})
</script>

<template>
  <div ref="container" class="yaml-diff" :style="{ height }"></div>
</template>

<style scoped>
.yaml-diff {
  border: 1px solid #2d3748;
  border-radius: 6px;
  overflow: hidden;
}
</style>
