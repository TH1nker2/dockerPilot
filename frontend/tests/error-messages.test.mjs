import assert from 'node:assert/strict'
import test from 'node:test'
import { createServer } from 'vite'

test('localizes known server details, hides engine output, and preserves download errors', async (t) => {
  t.mock.method(globalThis, 'fetch', async () => Response.json(
    { code: 404, message: '导出文件不存在或已被清理' }, { status: 404 }
  ))
  const server = await createServer({ appType: 'custom', server: { middlewareMode: true } })
  const previous = Object.getOwnPropertyDescriptor(globalThis, 'localStorage')
  Object.defineProperty(globalThis, 'localStorage', { configurable: true, value: { getItem: () => 'zh-CN' } })
  try {
    const { responseMessage, fetchResource } = await server.ssrLoadModule('/src/api/errorMessages.ts')
    const { default: i18n } = await server.ssrLoadModule('/src/i18n/index.ts')
    for (const locale of ['zh-CN', 'en-US']) {
      i18n.global.locale.value = locale
      assert.equal(responseMessage(1001, '原密码错误'), i18n.global.t('error.currentPassword'))
      assert.equal(responseMessage(1002, null), i18n.global.t('error.1002'))
      assert.equal(responseMessage(400, '无法解析端口映射: private'), i18n.global.t('error.portMapping'))
      assert.equal(responseMessage(2001, 'private engine details'), i18n.global.t('error.2001'))
      await assert.rejects(fetchResource('/test', {}, 'image.downloadFailed'), { message: i18n.global.t('error.exportMissing') })
    }
  } finally {
    if (previous) Object.defineProperty(globalThis, 'localStorage', previous)
    else delete globalThis.localStorage
    await server.close()
  }
})
