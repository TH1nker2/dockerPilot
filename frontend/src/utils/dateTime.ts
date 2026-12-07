const shanghaiDateTime = new Intl.DateTimeFormat('en-GB', {
  timeZone: 'Asia/Shanghai',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hourCycle: 'h23'
})

export function formatDateTime(value: Date | string | number | null | undefined): string {
  if (value == null || value === '' || value === 0) return '—'

  // Backend local timestamps already represent Shanghai wall time.
  const local = typeof value === 'string'
    ? /^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2})(?::(\d{2})(?:\.\d+)?)?$/.exec(value)
    : null
  if (local) {
    const [, day, minute, second = '00'] = local
    const timestamp = `${day}T${minute}:${second}`
    const date = new Date(`${timestamp}Z`)
    return Number.isFinite(date.getTime()) && date.toISOString().slice(0, 19) === timestamp
      ? `${day} ${minute}:${second}`
      : '—'
  }

  // Docker lists return Unix seconds, while details can use ISO instants with nanoseconds.
  const date = typeof value === 'number'
    ? new Date(value * 1000)
    : typeof value === 'string'
      ? new Date(value.replace(' ', 'T').replace(/(\.\d{3})\d+/, '$1'))
      : value
  if (!Number.isFinite(date.getTime())) return '—'

  const { year, month, day, hour, minute, second } = Object.fromEntries(
    shanghaiDateTime.formatToParts(date).map(({ type, value }) => [type, value])
  )
  return `${year.padStart(4, '0')}-${month}-${day} ${hour}:${minute}:${second}`
}
