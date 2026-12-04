import assert from 'node:assert/strict'
import { readFile, readdir } from 'node:fs/promises'
import { extname, join } from 'node:path'
import test from 'node:test'
import { createServer } from 'vite'

const root = process.cwd()
const sourceRoot = join(root, 'src')
const server = await createServer({
  root,
  appType: 'custom',
  logLevel: 'silent',
  server: { middlewareMode: true }
})

test.after(async () => {
  await server.close()
})

function flattenKeys(value, prefix = '', output = new Set()) {
  for (const [key, child] of Object.entries(value)) {
    const path = prefix ? `${prefix}.${key}` : key
    if (child && typeof child === 'object' && !Array.isArray(child)) {
      flattenKeys(child, path, output)
    } else {
      output.add(path)
    }
  }
  return output
}

async function collectFiles(directory) {
  const entries = await readdir(directory, { withFileTypes: true })
  const files = []
  for (const entry of entries) {
    const path = join(directory, entry.name)
    if (entry.isDirectory()) {
      files.push(...(await collectFiles(path)))
    } else if (['.vue', '.ts'].includes(extname(entry.name))) {
      files.push(path)
    }
  }
  return files
}

test('Chinese and English message structures match', async () => {
  const zh = (await server.ssrLoadModule('/src/locales/zh-CN.ts')).default
  const en = (await server.ssrLoadModule('/src/locales/en-US.ts')).default
  assert.deepEqual([...flattenKeys(zh)].sort(), [...flattenKeys(en)].sort())
})

test('English messages contain no untranslated Chinese copy', async () => {
  const en = (await server.ssrLoadModule('/src/locales/en-US.ts')).default
  const violations = []
  const walk = (value, prefix = '') => {
    for (const [key, child] of Object.entries(value)) {
      const path = prefix ? `${prefix}.${key}` : key
      if (typeof child === 'string') {
        if (/[\p{Script=Han}]/u.test(child) && !['language.zh', 'language.zhShort'].includes(path)) {
          violations.push(`${path}=${child}`)
        }
      } else if (child && typeof child === 'object') {
        walk(child, path)
      }
    }
  }
  walk(en)
  assert.deepEqual(violations, [])
})

test('all literal translation calls resolve in both locales', async () => {
  const zh = (await server.ssrLoadModule('/src/locales/zh-CN.ts')).default
  const en = (await server.ssrLoadModule('/src/locales/en-US.ts')).default
  const hasKey = (messages, key) =>
    key.split('.').every((part) => {
      if (!messages || !Object.prototype.hasOwnProperty.call(messages, part)) {
        return false
      }
      messages = messages[part]
      return true
    })

  const missing = []
  for (const file of await collectFiles(sourceRoot)) {
    if (file.includes(join(sourceRoot, 'locales'))) {
      continue
    }
    const content = await readFile(file, 'utf8')
    if (content.includes('i18n-check-ignore-file')) {
      continue
    }
    for (const match of content.matchAll(/\bt\(\s*['"]([^'"]+)['"]/g)) {
      if (!hasKey(zh, match[1]) || !hasKey(en, match[1])) {
        missing.push(match[1])
      }
    }
  }
  assert.deepEqual(missing, [])
})

test('known runtime status values are translated', async () => {
  const zh = (await server.ssrLoadModule('/src/locales/zh-CN.ts')).default
  const en = (await server.ssrLoadModule('/src/locales/en-US.ts')).default
  const values = [
    'running',
    'exited',
    'created',
    'paused',
    'restarting',
    'up',
    'down',
    'warn',
    'pending',
    'success',
    'failed',
    'cancelled',
    'accepted',
    'imported',
    'external'
  ]
  for (const value of values) {
    assert.equal(typeof zh.status[value], 'string', `missing zh status: ${value}`)
    assert.equal(typeof en.status[value], 'string', `missing en status: ${value}`)
  }
})

test('health responses are localized without exposing raw Chinese in English mode', async () => {
  const { localizeHealthName, localizeHealthMessage } = await server.ssrLoadModule(
    '/src/i18n/health.ts'
  )
  const messages = {
    'health.disk': 'Disk space',
    'health.version': 'Version {version}',
    'health.timeout': 'Command timed out',
    'health.taskBacklog': 'Pending or running tasks: {count}'
  }
  const t = (key, params = {}) =>
    (messages[key] || key).replace(/\{(\w+)\}/g, (_, name) => String(params[name]))

  assert.equal(localizeHealthName('磁盘空间', t), 'Disk space')
  assert.equal(
    localizeHealthMessage({ name: 'Docker Engine', status: 'UP', message: '版本 29.1.0' }, 'en-US', t),
    'Version 29.1.0'
  )
  assert.equal(
    localizeHealthMessage({ name: 'Docker Compose', status: 'DOWN', message: '命令执行超时' }, 'en-US', t),
    'Command timed out'
  )
  assert.equal(
    localizeHealthMessage({ name: '任务队列', status: 'WARN', message: '待处理/执行中任务：21' }, 'en-US', t),
    'Pending or running tasks: 21'
  )
})

test('Vue views do not contain unlocalized Chinese copy', async () => {
  const violations = []
  for (const file of await collectFiles(sourceRoot)) {
    if (file.includes(join(sourceRoot, 'locales')) || !file.endsWith('.vue')) {
      continue
    }
    const content = await readFile(file, 'utf8')
    if (content.includes('i18n-check-ignore-file')) {
      continue
    }
    const lines = content.split('\n')
    lines.forEach((line, index) => {
      const trimmed = line.trim()
      const isComment =
        trimmed.startsWith('//') || trimmed.startsWith('*') || trimmed.startsWith('/*')
      const isTranslated =
        line.includes("t('") ||
        line.includes('t("') ||
        line.includes('t(`') ||
        line.includes("'health.") ||
        line.includes('"health.')
      if (/[\p{Script=Han}]/u.test(line) && !isComment && !isTranslated) {
        violations.push(`${file}:${index + 1}: ${trimmed}`)
      }
    })
  }
  assert.deepEqual(violations, [])
})
