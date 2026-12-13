// @vitest-environment jsdom
import { afterEach, describe, expect, it, vi } from 'vitest'
import { exportCsv, serializeCsvValue } from './exportCsv'

afterEach(() => {
  vi.restoreAllMocks()
  vi.unstubAllGlobals()
  vi.useRealTimers()
})

function readBlob(blob) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(reader.result)
    reader.onerror = reject
    reader.readAsText(blob)
  })
}

describe('serializeCsvValue', () => {
  it('quotes CSV delimiters and formula-like text safely', () => {
    expect(serializeCsvValue('=HYPERLINK("https://example.com")')).toBe(
      `"'\u003dHYPERLINK(""https://example.com"")"`
    )
  })

  it('preserves numeric negative values and escapes embedded quotes', () => {
    expect(serializeCsvValue(-12)).toBe('"-12"')
    expect(serializeCsvValue('A "quoted" value')).toBe('"A ""quoted"" value"')
  })
})

describe('exportCsv', () => {
  it('downloads formula-safe CSV rows and revokes the object URL', async () => {
    const createObjectURL = vi.fn().mockReturnValue('blob:report')
    const revokeObjectURL = vi.fn()
    vi.stubGlobal('URL', { createObjectURL, revokeObjectURL })
    vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    const createElement = vi.spyOn(document, 'createElement')
    const timeout = vi.spyOn(globalThis, 'setTimeout')

    exportCsv([{ Name: '=1+1', Score: -2 }], 'report.csv', 'No rows')

    const blob = createObjectURL.mock.calls[0][0]
    const content = await readBlob(blob)
    const anchor = createElement.mock.results[0].value
    expect(content).toContain('"\'=1+1"')
    expect(anchor.download).toBe('report.csv')
    expect(createObjectURL).toHaveBeenCalledWith(expect.any(Blob))

    timeout.mock.calls[0][0]()
    expect(revokeObjectURL).toHaveBeenCalledWith('blob:report')
    clearTimeout(timeout.mock.results[0].value)
  })

  it('exports the supplied empty-state message when there are no rows', async () => {
    const createObjectURL = vi.fn().mockReturnValue('blob:empty')
    vi.stubGlobal('URL', { createObjectURL, revokeObjectURL: vi.fn() })
    vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})

    exportCsv([], 'empty.csv', 'No records')

    expect(await readBlob(createObjectURL.mock.calls[0][0])).toContain('"No records"')
  })
})
