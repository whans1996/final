import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { nextTick } from 'vue'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

// OS 다크 설정(matchMedia)을 흉내 낸다. setDark()로 OS 설정이 바뀐 것처럼 change를 보낸다.
function mockMatchMedia(initialDark) {
  const listeners = new Set()
  const mql = {
    matches: initialDark,
    media: '(prefers-color-scheme: dark)',
    addEventListener: (_, fn) => listeners.add(fn),
    removeEventListener: (_, fn) => listeners.delete(fn),
  }
  window.matchMedia = vi.fn(() => mql)
  return {
    setDark(value) {
      mql.matches = value
      listeners.forEach((fn) => fn({ matches: value }))
    },
  }
}

/** 모듈 상태(싱글턴)를 매번 새로 받는다 */
async function loadTheme() {
  vi.resetModules()
  return import('@/composables/useTheme')
}

const isDark = () => document.documentElement.classList.contains('dark')

beforeEach(() => {
  localStorage.clear()
  document.documentElement.className = ''
})

afterEach(() => {
  delete window.matchMedia
})

describe('useTheme (F-29a)', () => {
  // AM-1 AC10 (#243): A 화면 이전이 끝나 11-27에 꺼 둔 OS 다크 따르기를 다시 켰다.
  it('AM-1 AC10 저장된 테마가 없고 OS가 다크면 다크로 보인다', async () => {
    mockMatchMedia(true)
    const { initTheme, useTheme, FOLLOW_SYSTEM } = await loadTheme()
    initTheme()
    expect(FOLLOW_SYSTEM).toBe(true)
    expect(useTheme().theme.value).toBe('system')
    expect(useTheme().resolved.value).toBe('dark')
    expect(isDark()).toBe(true)
  })

  it('AC4 OS가 라이트면 dark가 붙지 않는다', async () => {
    mockMatchMedia(false)
    const { initTheme } = await loadTheme()
    initTheme()
    expect(isDark()).toBe(false)
  })

  it('AM-1 AC10 system일 때 OS 설정이 바뀌면 바로 따라 바뀐다', async () => {
    const os = mockMatchMedia(false)
    const { initTheme } = await loadTheme()
    initTheme()
    os.setDark(true)
    await nextTick()
    expect(isDark()).toBe(true)
    os.setDark(false)
    await nextTick()
    expect(isDark()).toBe(false)
  })

  it('AC5 setTheme은 즉시 반영하고 vibenote.theme에 저장한다', async () => {
    const os = mockMatchMedia(false)
    const { useTheme } = await loadTheme()
    const { theme, setTheme, resolved } = useTheme()
    setTheme('dark')
    await nextTick()
    expect(theme.value).toBe('dark')
    expect(resolved.value).toBe('dark')
    expect(isDark()).toBe(true)
    expect(localStorage.getItem('vibenote.theme')).toBe('dark')

    // 직접 고른 테마는 OS 설정 변화를 따라가지 않는다
    os.setDark(false)
    await nextTick()
    expect(isDark()).toBe(true)

    setTheme('light')
    await nextTick()
    expect(isDark()).toBe(false)
    expect(localStorage.getItem('vibenote.theme')).toBe('light')

    // 직접 고른 light도 OS가 다크로 바뀌어도 그대로다 (AM-1 AC10)
    os.setDark(true)
    await nextTick()
    expect(isDark()).toBe(false)
  })

  it('AC5 새로 불러와도(새로고침) 저장한 테마가 유지된다', async () => {
    mockMatchMedia(false)
    localStorage.setItem('vibenote.theme', 'dark')
    const { initTheme, useTheme } = await loadTheme()
    initTheme()
    expect(useTheme().theme.value).toBe('dark')
    expect(isDark()).toBe(true)
  })

  it('AC5 저장값이 세 값이 아니면 system으로 보고, 잘못된 setTheme 값은 무시한다', async () => {
    mockMatchMedia(true)
    localStorage.setItem('vibenote.theme', 'purple')
    const { initTheme, useTheme } = await loadTheme()
    initTheme()
    const { theme, setTheme } = useTheme()
    expect(theme.value).toBe('system')
    expect(isDark()).toBe(true) // system이라 OS 다크를 따른다 (AM-1 AC10)
    setTheme('sepia')
    expect(theme.value).toBe('system')
  })

  it('AC5 matchMedia·localStorage가 없거나 막혀도 라이트로 동작한다', async () => {
    const getItem = vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new Error('blocked')
    })
    const setItem = vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new Error('blocked')
    })
    const { initTheme, useTheme } = await loadTheme()
    initTheme()
    expect(isDark()).toBe(false)
    useTheme().setTheme('dark')
    await nextTick()
    expect(isDark()).toBe(true)
    getItem.mockRestore()
    setItem.mockRestore()
  })
})

describe('index.html 테마 스크립트 (F-29a AC5 깜빡임 방지)', () => {
  const html = readFileSync(resolve('index.html'), 'utf8') // vitest root = frontend
  const head = html.slice(0, html.indexOf('</head>'))
  const inline = head.match(/<script>([\s\S]*?)<\/script>/)

  function runInline() {
    new Function(inline[1])()
  }

  it('AC5 head에 앱보다 먼저 도는 인라인 스크립트가 10줄 이내로 있다', () => {
    expect(inline).not.toBeNull()
    expect(inline[1].trim().split('\n').length).toBeLessThanOrEqual(10)
  })

  it('AC5 저장값 dark면 dark를 붙이고 light면 붙이지 않는다', () => {
    mockMatchMedia(true)
    localStorage.setItem('vibenote.theme', 'dark')
    runInline()
    expect(isDark()).toBe(true)
    document.documentElement.className = ''
    localStorage.setItem('vibenote.theme', 'light')
    runInline()
    expect(isDark()).toBe(false)
  })

  it('AM-1 AC10 저장값이 없거나 잘못되면 OS 설정을 따른다 (useTheme과 같은 규칙)', () => {
    const os = mockMatchMedia(true)
    localStorage.setItem('vibenote.theme', 'purple')
    runInline()
    expect(isDark()).toBe(true)
    document.documentElement.className = ''
    localStorage.clear()
    runInline()
    expect(isDark()).toBe(true)
    os.setDark(false)
    runInline()
    expect(isDark()).toBe(false)
  })

  it('AM-1 AC10 저장값이 system이면 OS 설정을 따른다', () => {
    mockMatchMedia(true)
    localStorage.setItem('vibenote.theme', 'system')
    runInline()
    expect(isDark()).toBe(true)
  })

  it('AM-1 AC10 저장소가 막혀도 OS 다크면 다크다 (useTheme readStored()와 같은 규칙)', () => {
    mockMatchMedia(true)
    const getItem = vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new Error('blocked')
    })
    runInline()
    getItem.mockRestore()
    expect(isDark()).toBe(true)
  })

  it('AM-1 AC10 저장값이 light면 OS가 다크여도 라이트다', () => {
    mockMatchMedia(true)
    localStorage.setItem('vibenote.theme', 'light')
    runInline()
    expect(isDark()).toBe(false)
  })

  it('AM-1 AC10 matchMedia·localStorage가 없어도 에러 없이 라이트다', () => {
    const getItem = vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new Error('blocked')
    })
    expect(() => runInline()).not.toThrow()
    expect(isDark()).toBe(false)
    getItem.mockRestore()
    localStorage.clear()
    expect(() => runInline()).not.toThrow() // matchMedia 없음
    expect(isDark()).toBe(false)
  })
})
