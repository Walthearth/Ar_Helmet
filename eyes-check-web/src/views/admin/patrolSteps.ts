export interface Step {
  stepId: string
  g: string
  title: string
  q: string
  guide: string[]
}
export interface Book {
  id: string
  name: string
  version: number
  q: Step[]
}
export interface Draft {
  base: Book
  steps: Step[]
}
export const labels = ['检查内容', 'AR 引导', '识别判据', '取证要求']
export const version = (n: number) => 'V1.' + (n - 1)

export function newStep(g: string, source?: Step): Step {
  // getRandomValues also works on a LAN page served over HTTP.
  const bytes = crypto.getRandomValues(new Uint8Array(16))
  bytes[6] = (bytes[6] & 15) | 64
  bytes[8] = (bytes[8] & 63) | 128
  const stepId = Array.from(
    bytes,
    (n, i) => ([4, 6, 8, 10].includes(i) ? '-' : '') + n.toString(16).padStart(2, '0'),
  ).join('')
  return {
    stepId,
    g,
    title: source?.title ?? '',
    q: source?.q ?? '',
    guide: source ? [...source.guide] : labels.map(() => ''),
  }
}

export function clean(x: Step): Step {
  return {
    stepId: x.stepId,
    g: x.g,
    title: x.title.trim(),
    q: x.q.trim(),
    guide: x.guide.map((t) => t.trim()),
  }
}
export function invalid(x: Step) {
  return (
    !x.title ||
    x.title.length > 40 ||
    !x.q ||
    x.q.length > 200 ||
    x.guide.length !== 4 ||
    x.guide.some((t) => !t || t.length > 400)
  )
}
export function validDraft(d: Draft, id: string) {
  if (
    d?.base?.id !== id ||
    !Number.isInteger(d.base.version) ||
    !Array.isArray(d.base.q) ||
    !Array.isArray(d.steps) ||
    !d.steps.length
  )
    return false
  return [d.base.q, d.steps].every(
    (rows) =>
      new Set(rows.map((x) => x.stepId)).size === rows.length &&
      rows.every(
        (x) =>
          x.stepId &&
          [x.g, x.title, x.q].every((t) => typeof t === 'string') &&
          Array.isArray(x.guide) &&
          x.guide.length === 4 &&
          x.guide.every((t) => typeof t === 'string'),
      ),
  )
}

export function changes(base: Step[], rows: Step[]) {
  const before = new Map(base.map((x, i) => [x.stepId, { x, i }]))
  const after = new Set(rows.map((x) => x.stepId))
  const removed = base.filter((x) => !after.has(x.stepId))
  const retained = base.filter((x) => after.has(x.stepId))
  let rank = 0
  const entries = rows
    .map((x, i) => {
      const prev = before.get(x.stepId)
      const tags: string[] = []
      if (!prev) tags.push('新增')
      else {
        if (JSON.stringify(clean(prev.x)) !== JSON.stringify(clean(x))) tags.push('修改')
        // Inserting or deleting another item does not count as reordering.
        if (retained[rank++].stepId !== x.stepId) tags.push('调序')
      }
      return { x, i, old: prev?.i, tags }
    })
    .filter((e) => e.tags.length)
  const tally = (tag: string) => entries.filter((e) => e.tags.includes(tag)).length
  return {
    entries,
    removed,
    total: entries.length + removed.length,
    summary:
      '新增 ' +
      tally('新增') +
      ' 项 · 修改 ' +
      tally('修改') +
      ' 项 · 删除 ' +
      removed.length +
      ' 项 · 调序 ' +
      tally('调序') +
      ' 项',
  }
}
