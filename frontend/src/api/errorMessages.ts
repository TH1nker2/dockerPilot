import i18n from '../i18n'

import { exactMessages, messagePrefixes } from '../locales/serverErrors'

export function responseMessage(code: number | undefined, detail: unknown, fallbackKey = 'error.generic') {
  if (typeof detail === 'string') {
    const key = exactMessages.get(detail) ?? messagePrefixes.find(([prefix]) => detail.startsWith(prefix))?.[1]
    if (key) return i18n.global.t(key)
  }
  const key = `error.${code}`
  return i18n.global.t(i18n.global.te(key) ? key : fallbackKey)
}

export async function fetchResource(url: string, options: RequestInit, fallbackKey: string) {
  let response: Response
  try {
    response = await fetch(url, options)
  } catch (error) {
    if (options.signal?.aborted) throw error
    throw new Error(i18n.global.t('error.network'))
  }
  if (!response.ok) {
    const body = await response.json().catch(() => null)
    throw new Error(responseMessage(body?.code ?? response.status, body?.message, fallbackKey))
  }
  return response
}
