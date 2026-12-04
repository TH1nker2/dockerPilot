import type * as Monaco from 'monaco-editor'

let monacoPromise: Promise<typeof Monaco> | null = null

export function loadMonaco() {
  if (!monacoPromise) {
    monacoPromise = (async () => {
      const [workerModule, monacoModule] = await Promise.all([
        import('monaco-editor/esm/vs/editor/editor.worker?worker'),
        import('monaco-editor')
      ])
      const EditorWorker = workerModule.default
      ;(self as any).MonacoEnvironment = {
        getWorker() {
          return new EditorWorker()
        }
      }
      return monacoModule
    })()
  }
  return monacoPromise
}
