export function normalizeMirror(input: string): string | null {
  // Match the original string so URL parsing cannot silently discard a path or credentials.
  const candidate = input.trim()
  if (!/^https:\/\/[^/\\?#@\s]+\/?$/i.test(candidate)) return null
  try {
    return new URL(candidate).origin
  } catch {
    return null
  }
}

export function mirrorKey(input: string): string {
  return normalizeMirror(input) ?? input
}

export function sameMirrors(left: string[], right: string[]): boolean {
  return left.length === right.length && left.every((value, index) => mirrorKey(value) === mirrorKey(right[index]))
}

export function validateMirrors(addresses: string[]) {
  const seen = new Set<string>()
  return addresses.map(address => {
    const value = normalizeMirror(address)
    if (!value) return { value, error: 'invalid' as const }
    if (seen.has(value)) return { value, error: 'duplicate' as const }
    seen.add(value)
    return { value, error: null }
  })
}

export function mirrorDiff(baseline: string[], next: string[]) {
  const original = baseline.map(mirrorKey)
  const updated = next.map(mirrorKey)
  return {
    added: next.filter(value => !original.includes(mirrorKey(value))),
    removed: baseline.filter(value => !updated.includes(mirrorKey(value))),
    reordered: !sameMirrors(
      original.filter(value => updated.includes(value)),
      updated.filter(value => original.includes(value))
    )
  }
}
