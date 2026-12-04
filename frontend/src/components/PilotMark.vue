<script setup lang="ts">
withDefaults(
  defineProps<{
    size?: number
  }>(),
  {
    size: 30
  }
)
</script>

<template>
  <svg
    :width="size"
    :height="size"
    viewBox="0 0 40 40"
    fill="none"
    aria-hidden="true"
    class="pilot-mark"
  >
    <circle cx="20" cy="20" r="15" stroke="currentColor" opacity=".32" />
    <circle cx="20" cy="20" r="8.5" stroke="currentColor" />
    <path d="M20 3.5v7M20 29.5v7M3.5 20h7M29.5 20h7" stroke="currentColor" />
    <path d="M20 11.5 23.4 20 20 28.5 16.6 20 20 11.5Z" fill="currentColor" />
    <circle cx="20" cy="20" r="1.6" fill="var(--dp-bg-surface)" />
  </svg>
</template>

<style scoped>
.pilot-mark {
  display: block;
  flex: none;
  overflow: visible;
}

path,
circle {
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.4;
}
</style>
