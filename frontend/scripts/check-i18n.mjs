import { readFile, readdir } from 'node:fs/promises'
import { extname, join, relative } from 'node:path'
import { createServer } from 'vite'

const root = process.cwd()
const sourceRoot = join(root, 'src')
const server = await createServer({
  root,
  appType: 'custom',
  logLevel: 'silent',
  server: { middlewareMode: true }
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

function hasKey(messages, key) {
  return key.split('.').every((part) => {
    if (!messages || !Object.prototype.hasOwnProperty.call(messages, part)) {
      return false
    }
    messages = messages[part]
    return true
  })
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

function isLocalizedLine(line) {
  const trimmed = line.trim()
  return (
    trimmed.startsWith('//') ||
    trimmed.startsWith('*') ||
    trimmed.startsWith('/*') ||
    line.includes("t('") ||
    line.includes('t("') ||
    line.includes('t(`') ||
    line.includes("'health.") ||
    line.includes('"health.')
  )
}

try {
  const zh = (await server.ssrLoadModule('/src/locales/zh-CN.ts')).default
  const en = (await server.ssrLoadModule('/src/locales/en-US.ts')).default
  const errors = []

  const zhKeys = flattenKeys(zh)
  const enKeys = flattenKeys(en)
  const zhOnly = [...zhKeys].filter((key) => !enKeys.has(key))
  const enOnly = [...enKeys].filter((key) => !zhKeys.has(key))

  if (zhOnly.length > 0) {
    errors.push(`Chinese-only keys: ${zhOnly.join(', ')}`)
  }
  if (enOnly.length > 0) {
    errors.push(`English-only keys: ${enOnly.join(', ')}`)
  }

  const files = await collectFiles(sourceRoot)
  const usedKeys = new Set()
  for (const file of files) {
    if (file.includes(`${join(sourceRoot, 'locales')}`)) {
      continue
    }
    const content = await readFile(file, 'utf8')
    if (content.includes('i18n-check-ignore-file')) {
      continue
    }
    for (const match of content.matchAll(/\bt\(\s*['"]([^'"]+)['"]/g)) {
      usedKeys.add(match[1])
    }
    const unscopedChinese = content
      .split('\n')
      .map((line, index) => ({ line, lineNumber: index + 1 }))
      .filter(({ line }) => /[\p{Script=Han}]/u.test(line) && !isLocalizedLine(line))
    for (const item of unscopedChinese) {
      errors.push(
        `${relative(root, file)}:${item.lineNumber}: user-facing Chinese must use t(): ${item.line.trim()}`
      )
    }
  }

  for (const key of [...usedKeys].sort()) {
    if (!hasKey(zh, key) || !hasKey(en, key)) {
      errors.push(`Missing translation key: ${key}`)
    }
  }

  for (const policy of ['no', 'always', 'unless-stopped', 'on-failure']) {
    if (!hasKey(en, `restartPolicy.${policy}`) || !hasKey(zh, `restartPolicy.${policy}`)) {
      errors.push(`Missing restart policy translation: ${policy}`)
    }
  }

  if (errors.length > 0) {
    console.error('i18n check failed:')
    for (const error of errors) {
      console.error(`- ${error}`)
    }
    process.exitCode = 1
  } else {
    console.log(`i18n check passed (${usedKeys.size} keys).`)
  }
} finally {
  await server.close()
}
