import { beforeEach, describe, expect, it, vi } from 'vitest'

const createHighlighterCore = vi.fn()
const createJavaScriptRegexEngine = vi.fn(() => 'js-engine')
vi.mock('shiki/core', () => ({ createHighlighterCore }))
vi.mock('shiki/engine/javascript', () => ({ createJavaScriptRegexEngine }))
vi.mock('shiki/themes/github-light.mjs', () => ({ default: { name: 'github-light' } }))
vi.mock('shiki/themes/github-dark.mjs', () => ({ default: { name: 'github-dark' } }))
vi.mock('shiki/langs/java.mjs', () => ({ default: [{ name: 'java' }] }))
vi.mock('shiki/langs/xml.mjs', () => ({ default: [{ name: 'xml' }] }))

function fakeHighlighter() {
  return {
    loadLanguage: vi.fn(() => Promise.resolve()),
    codeToTokens: vi.fn((code) => ({ tokens: [[{ content: code }]] })),
  }
}

// 모듈 단위 캐시를 테스트마다 비우려고 새로 불러온다
async function freshTokenize() {
  vi.resetModules()
  const { useShiki } = await import('@/composables/useShiki')
  return useShiki().tokenize
}

beforeEach(() => {
  createHighlighterCore.mockReset()
})

describe('useShiki (U-1a AC6)', () => {
  it('AC6 하이라이터를 한 번 만들어 재사용하고 언어도 한 번만 불러온다', async () => {
    const highlighter = fakeHighlighter()
    createHighlighterCore.mockResolvedValue(highlighter)
    const tokenize = await freshTokenize()

    await Promise.all([tokenize('a', 'java'), tokenize('b', 'java')])
    const tokens = await tokenize('c', 'xml')

    expect(createHighlighterCore).toHaveBeenCalledTimes(1)
    expect(createHighlighterCore.mock.calls[0][0].engine).toBe('js-engine')
    expect(highlighter.loadLanguage).toHaveBeenCalledTimes(2)
    expect(highlighter.codeToTokens).toHaveBeenLastCalledWith('c', {
      lang: 'xml',
      themes: { light: 'github-light', dark: 'github-dark' },
      defaultColor: false,
    })
    expect(tokens).toEqual([[{ content: 'c' }]])
  })

  it('AC6 만들기에 실패하면 캐시를 비워 다음 호출에서 다시 시도한다', async () => {
    createHighlighterCore
      .mockRejectedValueOnce(new Error('chunk load failed'))
      .mockResolvedValueOnce(fakeHighlighter())
    const tokenize = await freshTokenize()

    await expect(tokenize('a', 'java')).rejects.toThrow('chunk load failed')
    await expect(tokenize('a', 'java')).resolves.toEqual([[{ content: 'a' }]])
    expect(createHighlighterCore).toHaveBeenCalledTimes(2)
  })

  it('AC6 언어 불러오기에 실패하면 그 언어만 다시 시도한다', async () => {
    const highlighter = fakeHighlighter()
    highlighter.loadLanguage.mockRejectedValueOnce(new Error('lang failed'))
    createHighlighterCore.mockResolvedValue(highlighter)
    const tokenize = await freshTokenize()

    await expect(tokenize('a', 'java')).rejects.toThrow('lang failed')
    await expect(tokenize('a', 'java')).resolves.toEqual([[{ content: 'a' }]])
    expect(createHighlighterCore).toHaveBeenCalledTimes(1)
    expect(highlighter.loadLanguage).toHaveBeenCalledTimes(2)
  })

  it('AC14 모르는 언어면 Shiki를 불러오지 않고 null', async () => {
    const tokenize = await freshTokenize()
    await expect(tokenize('a', 'cobol')).resolves.toBeNull()
    expect(createHighlighterCore).not.toHaveBeenCalled()
  })
})
