<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as monaco from 'monaco-editor'
import EditorWorker from 'monaco-editor/esm/vs/editor/editor.worker?worker'
import { useThemeStore } from '../stores/theme'

;(self as any).MonacoEnvironment = {
  getWorker() {
    return new EditorWorker()
  }
}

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
let editor: monaco.editor.IStandaloneDiffEditor | null = null
let originalModel: monaco.editor.ITextModel | null = null
let modifiedModel: monaco.editor.ITextModel | null = null

function buildModels() {
  originalModel?.dispose()
  modifiedModel?.dispose()
  originalModel = monaco.editor.createModel(props.original, 'yaml')
  modifiedModel = monaco.editor.createModel(props.modified, 'yaml')
  editor?.setModel({ original: originalModel, modified: modifiedModel })
}

onMounted(() => {
  if (!container.value) {
    return
  }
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
    monaco.editor.setTheme(value === 'dark' ? 'vs-dark' : 'vs')
  }
)

onBeforeUnmount(() => {
  editor?.dispose()
  originalModel?.dispose()
  modifiedModel?.dispose()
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
