<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as monaco from 'monaco-editor'
import EditorWorker from 'monaco-editor/esm/vs/editor/editor.worker?worker'
import { useThemeStore } from '../stores/theme'
import { useI18n } from 'vue-i18n'

;(self as any).MonacoEnvironment = {
  getWorker() {
    return new EditorWorker()
  }
}

const props = withDefaults(
  defineProps<{
    modelValue: string
    readOnly?: boolean
    height?: string
  }>(),
  {
    readOnly: false,
    height: '560px'
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
}>()

const themeStore = useThemeStore()
const { t } = useI18n()
const container = ref<HTMLElement | null>(null)
const fullscreen = ref(false)
let editor: monaco.editor.IStandaloneCodeEditor | null = null
let syncing = false

onMounted(() => {
  if (!container.value) {
    return
  }
  editor = monaco.editor.create(container.value, {
    value: props.modelValue,
    language: 'yaml',
    theme: themeStore.theme === 'dark' ? 'vs-dark' : 'vs',
    automaticLayout: true,
    minimap: { enabled: false },
    fontSize: 13,
    tabSize: 2,
    insertSpaces: true,
    scrollBeyondLastLine: false,
    readOnly: props.readOnly
  })
  editor.onDidChangeModelContent(() => {
    if (!syncing && editor) {
      emit('update:modelValue', editor.getValue())
    }
  })
})

watch(
  () => props.modelValue,
  (value) => {
    if (editor && editor.getValue() !== value) {
      syncing = true
      editor.setValue(value)
      syncing = false
    }
  }
)

watch(
  () => props.readOnly,
  (value) => {
    editor?.updateOptions({ readOnly: value })
  }
)

watch(
  () => themeStore.theme,
  (value) => {
    monaco.editor.setTheme(value === 'dark' ? 'vs-dark' : 'vs')
  }
)

onBeforeUnmount(() => {
  editor?.dispose()
  editor = null
})
</script>

<template>
  <div class="yaml-editor" :class="{ fullscreen }" :style="fullscreen ? undefined : { height }">
    <div class="editor-toolbar">
      <span>Compose YAML</span>
      <el-button link type="primary" size="small" @click="fullscreen = !fullscreen">
        {{ fullscreen ? t('ui.退出全屏') : t('ui.全屏编辑') }}
      </el-button>
    </div>
    <div ref="container" class="editor-body"></div>
  </div>
</template>

<style scoped>
.yaml-editor {
  display: flex;
  flex-direction: column;
  border: 1px solid #2d3748;
  border-radius: 6px;
  overflow: hidden;
}
.yaml-editor.fullscreen {
  position: fixed;
  inset: 16px;
  z-index: 3000;
  background: #1e1e1e;
  height: calc(100vh - 32px);
}
.editor-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 4px 10px;
  background: #252526;
  color: #cccccc;
  font-size: 12px;
}
.editor-body {
  flex: 1;
  min-height: 0;
}
</style>
