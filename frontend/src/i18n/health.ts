// i18n-check-ignore-file: these strings match backend health responses.
import type { HealthCheck } from '../api/system'

type Translate = (key: string, params?: Record<string, unknown>) => string

const healthNames: Record<string, string> = {
  'Docker Engine': 'health.docker',
  'Docker Compose': 'health.compose',
  SQLite: 'health.database',
  '磁盘空间': 'health.disk',
  '数据目录': 'health.dataDir',
  '任务队列': 'health.tasks',
  'JWT 密钥': 'health.jwt'
}

export function localizeHealthName(name: string, t: Translate) {
  return healthNames[name] ? t(healthNames[name]) : name
}

export function localizeHealthMessage(
  item: HealthCheck,
  locale: string,
  t: Translate
) {
  if (locale === 'zh-CN') {
    return item.message
  }
  const version = item.message.match(/^版本\s+(.+)$/)
  if (version) {
    return t('health.version', { version: version[1] })
  }
  const disk = item.message.match(/^可用\s+([\d.]+)\s+GB\s+\/\s+总计\s+([\d.]+)\s+GB$/)
  if (disk) {
    return t('health.available', { free: disk[1], total: disk[2] })
  }
  const tasks = item.message.match(/^待处理\/执行中任务：(\d+)$/)
  if (tasks) {
    return t('health.taskBacklog', { count: tasks[1] })
  }
  if (item.message === '命令执行超时') {
    return t('health.timeout')
  }
  if (item.message === '检查超时') {
    return t('health.checkTimeout')
  }
  if (item.message === '检查暂不可用') {
    return t('health.checkUnavailable')
  }
  if (item.message === '任务状态暂不可用') {
    return t('health.tasksUnavailable')
  }
  if (item.message === '长度符合要求') {
    return t('health.jwtValid')
  }
  if (item.message === '密钥长度不足 32 字符') {
    return t('health.jwtTooShort')
  }
  return item.message
}
