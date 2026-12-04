<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { Terminal } from 'xterm'
import { FitAddon } from '@xterm/addon-fit'
import { useI18n } from 'vue-i18n'
import 'xterm/css/xterm.css'

const props = defineProps<{ containerId: string }>()
const { t } = useI18n()
const container = ref<HTMLElement | null>(null)
let term: Terminal | null = null
let fit: FitAddon | null = null
let socket: WebSocket | null = null

function sendResize() {
  if (socket?.readyState === WebSocket.OPEN && term) {
    socket.send(JSON.stringify({ type: 'resize', cols: term.cols, rows: term.rows }))
  }
}

function onWindowResize() {
  fit?.fit()
}

onMounted(() => {
  if (!container.value) {
    return
  }
  term = new Terminal({
    cursorBlink: true,
    fontSize: 13,
    theme: { background: '#0f172a', foreground: '#e2e8f0' }
  })
  fit = new FitAddon()
  term.loadAddon(fit)
  term.open(container.value)
  fit.fit()

  const token = localStorage.getItem('dockerpilot_token') || ''
  const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws'
  socket = new WebSocket(
    `${protocol}://${window.location.host}/ws/containers/${props.containerId}/terminal?token=${encodeURIComponent(token)}`
  )
  socket.onopen = () => {
    fit?.fit()
    sendResize()
    term?.focus()
  }
  socket.onmessage = (event) => term?.write(event.data)
  socket.onclose = () => term?.write(`\r\n${t('terminal.closed')}\r\n`)
  socket.onerror = () => term?.write(`\r\n${t('terminal.error')}\r\n`)
  term.onData((data) => {
    if (socket?.readyState === WebSocket.OPEN) {
      socket.send(data)
    }
  })
  term.onResize(() => sendResize())
  window.addEventListener('resize', onWindowResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onWindowResize)
  socket?.close()
  term?.dispose()
  socket = null
  term = null
})
</script>

<template>
  <div ref="container" class="terminal"></div>
</template>

<style scoped>
.terminal {
  height: 480px;
  padding: 8px;
  border-radius: 6px;
  background: #0f172a;
}
</style>
