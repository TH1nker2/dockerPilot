import { readFile, readdir } from 'node:fs/promises'
import { extname, join, relative } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = fileURLToPath(new URL('../src', import.meta.url))
const rules = [
  [/短期\s*JWT/iu, 'Do not expose session token implementation details.'],
  [/可信内网.*控制台/iu, 'Do not narrate deployment or security architecture in UI copy.'],
  [/管理员凭据进入/iu, 'Describe the user action instead of the administrator role.'],
  [/先看信号/iu, 'Remove system narration from the dashboard.'],
  [/每\s*\d+\s*秒同步/iu, 'Do not expose polling intervals in user-facing copy.'],
  [/运营指挥台/iu, 'Avoid decorative command-deck language.'],
  [/RUNTIME\s+OVERVIEW/iu, 'Remove internal dashboard framing.'],
  [/ENGINE\s+LINK/iu, 'Use a user-facing status label instead.'],
  [/LOCAL\s+RUNTIME/iu, 'Remove runtime decoration.'],
  [/SIGNAL\s+READY/iu, 'Remove decorative system-status copy.'],
  [/DOCKER\s+SOCKET/iu, 'Do not expose host integration details.'],
  [/CONTROL\s+PLANE/iu, 'Remove infrastructure terminology from the interface.'],
  [/DOCKER\s+OPS\s*\/\s*\d+/iu, 'Remove decorative system numbering.']
]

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

const violations = []
for (const file of await collectFiles(root)) {
  const content = await readFile(file, 'utf8')
  for (const [pattern, message] of rules) {
    if (pattern.test(content)) {
      violations.push(`${relative(process.cwd(), file)}: ${message}`)
    }
  }
}

if (violations.length > 0) {
  console.error('User-facing copy check failed:')
  for (const violation of violations) {
    console.error(`- ${violation}`)
  }
  process.exitCode = 1
} else {
  console.log('User-facing copy check passed.')
}
