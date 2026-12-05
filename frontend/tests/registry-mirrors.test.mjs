import assert from 'node:assert/strict'
import test from 'node:test'
import { normalizeMirror, sameMirrors, validateMirrors, mirrorDiff } from '../src/utils/registryMirrors.ts'

test('validates internal HTTPS endpoints and normalizes equivalent spellings', () => {
  assert.equal(normalizeMirror(' https://Mirror.Internal:443/ '), 'https://mirror.internal')
  assert.equal(normalizeMirror('https://[fd00::1]:5443'), 'https://[fd00::1]:5443')
  for (const input of ['http://mirror.internal', 'https://me:secret@mirror.internal',
    'https://mirror.internal/cache', 'https://mirror.internal/a/..',
    'https://mirror.internal/?', 'https://mirror.internal/#', 'https://mirror.internal:99999']) {
    assert.equal(normalizeMirror(input), null)
  }
  assert.deepEqual(validateMirrors(['https://mirror.internal', 'https://MIRROR.internal/']).map(row => row.error),
    [null, 'duplicate'])
})

test('compares ordered lists and reports additions, removals, and relative order', () => {
  const a = 'https://a.internal'
  const b = 'https://b.internal'
  const c = 'https://c.internal'
  assert.equal(sameMirrors([a + '/', b], [a, b]), true)
  assert.equal(sameMirrors([a, b], [b, a]), false)
  assert.deepEqual(mirrorDiff([a + '/', b, c], [b, a, 'https://d.internal']), {
    added: ['https://d.internal'], removed: [c], reordered: true
  })
})
