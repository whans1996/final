import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import {
  CHUNK_RELOAD_KEY,
  HASH_OFFSET,
  RETRY_WINDOW_MS,
  SCROLL_WAIT_MS,
  chunkReloadFailed,
  handleChunkError,
  installNavigation,
  isChunkLoadError,
  routeTitle,
  scrollBehavior,
} from '@/router/navigation'
import ChunkReloadNotice from '@/components/common/ChunkReloadNotice.vue'

const loc = (path, extra = {}) => ({ path, fullPath: path, query: {}, hash: '', ...extra })

/** 문서 높이 (jsdom은 늘 0) */
function pageHeight(px) {
  Object.defineProperty(document.documentElement, 'scrollHeight', {
    configurable: true,
    value: px,
  })
}

describe('scrollBehavior (WP-12b AC13)', () => {
  afterEach(() => {
    delete document.documentElement.scrollHeight
    vi.useRealTimers()
  })

  it('AC13 다른 경로로 가면 맨 위로 간다', () => {
    expect(scrollBehavior(loc('/concepts/1'), loc('/concepts'), null)).toEqual({ top: 0 })
  })

  it('AC13 뒤로·앞으로 가면 저장된 위치로 간다', () => {
    pageHeight(2000)
    const saved = { left: 0, top: 420 }
    expect(scrollBehavior(loc('/concepts'), loc('/concepts/1'), saved)).toBe(saved)
  })

  it('UX-17 AC39 뒤로 갔을 때 목록이 아직 짧으면 그만큼 길어질 때까지 기다렸다가 저장된 위치로 간다', async () => {
    vi.useFakeTimers()
    pageHeight(300)
    const saved = { left: 0, top: 1500 }
    const done = vi.fn()
    Promise.resolve(scrollBehavior(loc('/concepts'), loc('/concepts/1'), saved)).then(done)

    await vi.advanceTimersByTimeAsync(300)
    expect(done).not.toHaveBeenCalled()
    pageHeight(4000)
    await vi.advanceTimersByTimeAsync(100)
    expect(done).toHaveBeenCalledWith(saved)
  })

  it('UX-17 AC39 끝내 길어지지 않으면 갈 수 있는 데까지 가고, 기다리는 동안 직접 스크롤하면 그만둔다', async () => {
    vi.useFakeTimers()
    pageHeight(300)
    const saved = { left: 0, top: 1500 }
    const late = vi.fn()
    scrollBehavior(loc('/concepts'), loc('/concepts/1'), saved).then(late)
    await vi.advanceTimersByTimeAsync(SCROLL_WAIT_MS + 100)
    expect(late).toHaveBeenCalledWith(saved)

    const touched = vi.fn()
    scrollBehavior(loc('/concepts'), loc('/concepts/1'), saved).then(touched)
    window.dispatchEvent(new Event('wheel'))
    await vi.advanceTimersByTimeAsync(100)
    expect(touched).toHaveBeenCalledWith(false)
  })

  it('UX-17 AC39 기다리는 사이 다른 화면으로 가면 앞 화면의 위치로 새 화면을 움직이지 않는다', async () => {
    vi.useFakeTimers()
    pageHeight(300)
    const late = vi.fn()
    scrollBehavior(loc('/concepts'), loc('/concepts/1'), { left: 0, top: 1500 }).then(late)
    await vi.advanceTimersByTimeAsync(100)
    expect(scrollBehavior(loc('/concepts/2'), loc('/concepts'), null)).toEqual({ top: 0 })
    pageHeight(4000)
    await vi.advanceTimersByTimeAsync(SCROLL_WAIT_MS)
    expect(late).toHaveBeenCalledExactlyOnceWith(false)
  })

  it('AC13 같은 경로에서 쿼리만 바뀌면(?tab=·?page=·?scenario=&step=) 움직이지 않는다', () => {
    const from = loc('/analyses/3', { query: { tab: 'files' } })
    expect(scrollBehavior(loc('/analyses/3', { query: { tab: 'concepts' } }), from, null)).toBe(
      false,
    )
    expect(
      scrollBehavior(
        loc('/workspace/3', { query: { scenario: '2', step: '4' } }),
        loc('/workspace/3', { query: { scenario: '2', step: '3' } }),
        null,
      ),
    ).toBe(false)
  })

  it('AC13 해시가 있는 주소로 가면 그 요소로, 헤더 높이만큼 띄워 간다', () => {
    expect(HASH_OFFSET).toBeGreaterThanOrEqual(56)
    expect(scrollBehavior(loc('/', { hash: '#sample' }), loc('/concepts'), null)).toEqual({
      el: '#sample',
      top: HASH_OFFSET,
    })
    // 같은 경로에서 해시만 바뀌어도 그 요소로
    expect(scrollBehavior(loc('/', { hash: '#sample' }), loc('/'), null)).toEqual({
      el: '#sample',
      top: HASH_OFFSET,
    })
  })

  it('AC13 해시가 그대로이고 쿼리만 바뀌면 움직이지 않는다', () => {
    expect(
      scrollBehavior(
        loc('/help', { hash: '#faq', query: { q: 'b' } }),
        loc('/help', { hash: '#faq', query: { q: 'a' } }),
        null,
      ),
    ).toBe(false)
  })
})

function memoryStorage() {
  const map = new Map()
  return {
    getItem: (k) => (map.has(k) ? map.get(k) : null),
    setItem: (k, v) => map.set(k, String(v)),
    removeItem: (k) => map.delete(k),
  }
}

describe('조각 로드 실패 (WP-12b AC16)', () => {
  let storage
  let assign
  beforeEach(() => {
    storage = memoryStorage()
    assign = vi.fn()
    chunkReloadFailed.value = false
  })

  it('AC16 브라우저마다 다른 조각 로드 실패 메시지를 알아보고, 다른 오류는 아니라고 본다', () => {
    for (const message of [
      'Failed to fetch dynamically imported module: https://x/assets/A-1.js',
      'Importing a module script failed.',
      'error loading dynamically imported module: https://x/assets/A-1.js',
    ]) {
      expect(isChunkLoadError(new TypeError(message))).toBe(true)
    }
    expect(isChunkLoadError(new Error('Cannot read properties of undefined'))).toBe(false)
    expect(isChunkLoadError(undefined)).toBe(false)
  })

  it('AC16 조각 로드가 실패하면 가려던 주소로 전체 새로고침한다', () => {
    const err = new TypeError('Failed to fetch dynamically imported module')

    expect(handleChunkError(err, '/concepts/1?x=1', { storage, assign, now: 1000 })).toBe(true)

    expect(assign).toHaveBeenCalledWith('/concepts/1?x=1')
    expect(JSON.parse(storage.getItem(CHUNK_RELOAD_KEY))).toEqual({
      path: '/concepts/1?x=1',
      at: 1000,
    })
    expect(chunkReloadFailed.value).toBe(false)
  })

  it('AC16 같은 주소에서 10초 안에 다시 실패하면 새로고침하지 않고 안내를 띄운다', () => {
    const err = new TypeError('Importing a module script failed.')
    handleChunkError(err, '/concepts/1', { storage, assign, now: 1000 })
    assign.mockClear()

    handleChunkError(err, '/concepts/1', { storage, assign, now: 1000 + RETRY_WINDOW_MS - 1 })

    expect(RETRY_WINDOW_MS).toBe(10_000)
    expect(assign).not.toHaveBeenCalled()
    expect(chunkReloadFailed.value).toBe(true)
  })

  it('AC16 10초가 지났거나 다른 주소면 다시 새로고침한다', () => {
    const err = new TypeError('Importing a module script failed.')
    handleChunkError(err, '/concepts/1', { storage, assign, now: 1000 })

    handleChunkError(err, '/concepts/1', { storage, assign, now: 1000 + RETRY_WINDOW_MS })
    handleChunkError(err, '/community', { storage, assign, now: 1000 + RETRY_WINDOW_MS + 1 })

    expect(assign).toHaveBeenCalledTimes(3)
    expect(chunkReloadFailed.value).toBe(false)
  })

  it('AC16 조각 로드가 아닌 오류는 건드리지 않는다', () => {
    expect(handleChunkError(new Error('boom'), '/x', { storage, assign, now: 1 })).toBe(false)
    expect(assign).not.toHaveBeenCalled()
    expect(storage.getItem(CHUNK_RELOAD_KEY)).toBeNull()
  })

  it('AC16 sessionStorage를 못 쓰면(사생활 모드) 새로고침은 하되 반복 방지 없이 오류 없이 지나간다', () => {
    const broken = {
      getItem: () => {
        throw new Error('denied')
      },
      setItem: () => {
        throw new Error('denied')
      },
      removeItem: () => {},
    }
    expect(() =>
      handleChunkError(new TypeError('Importing a module script failed.'), '/x', {
        storage: broken,
        assign,
        now: 1,
      }),
    ).not.toThrow()
    expect(assign).toHaveBeenCalledWith('/x')
  })

  it('AC16 window.sessionStorage 접근 자체가 던져도(저장소 차단) 새로고침한다 (Codex 리뷰)', () => {
    const original = Object.getOwnPropertyDescriptor(window, 'sessionStorage')
    Object.defineProperty(window, 'sessionStorage', {
      configurable: true,
      get() {
        throw new DOMException('denied', 'SecurityError')
      },
    })
    try {
      expect(() =>
        handleChunkError(new TypeError('Importing a module script failed.'), '/y', {
          assign,
          now: 1,
        }),
      ).not.toThrow()
      expect(assign).toHaveBeenCalledWith('/y')
    } finally {
      Object.defineProperty(window, 'sessionStorage', original)
    }
  })
})

describe('installNavigation (WP-12b AC16)', () => {
  let handlers
  let router
  let storage
  let assign
  let consoleError
  beforeEach(() => {
    handlers = { error: [], before: [], after: [] }
    router = {
      onError: (fn) => handlers.error.push(fn),
      beforeEach: (fn) => handlers.before.push(fn),
      afterEach: (fn) => handlers.after.push(fn),
    }
    storage = memoryStorage()
    assign = vi.fn()
    chunkReloadFailed.value = false
    consoleError = vi.spyOn(console, 'error').mockImplementation(() => {})
  })
  let uninstall
  afterEach(() => {
    uninstall?.()
    consoleError.mockRestore()
  })

  it('AC16 router.onError의 조각 로드 실패는 가려던 주소(to.fullPath)로 새로고침한다', () => {
    uninstall = installNavigation(router, { storage, assign, now: () => 5 })

    handlers.error[0](new TypeError('Failed to fetch dynamically imported module'), loc('/teams/2'))

    expect(assign).toHaveBeenCalledWith('/teams/2')
  })

  it('AC16 router.onError의 다른 오류는 지금처럼 콘솔에 남기고 새로고침하지 않는다', () => {
    uninstall = installNavigation(router, { storage, assign, now: () => 5 })
    const err = new Error('boom')

    handlers.error[0](err, loc('/teams/2'))

    expect(assign).not.toHaveBeenCalled()
    expect(consoleError).toHaveBeenCalledWith(err)
  })

  it('AC16 vite:preloadError면 기본 동작을 막고 이동 중인 주소로 새로고침한다', () => {
    uninstall = installNavigation(router, { storage, assign, now: () => 5 })
    handlers.before[0](loc('/feed'))

    const event = new Event('vite:preloadError', { cancelable: true })
    event.payload = new Error('Unable to preload CSS for /assets/FeedView-1.css')
    window.dispatchEvent(event)

    expect(event.defaultPrevented).toBe(true)
    expect(assign).toHaveBeenCalledWith('/feed')
  })

  it('AC16 이동이 성공하면 그 주소의 반복 방지 기록을 지운다', () => {
    uninstall = installNavigation(router, { storage, assign, now: () => 5 })
    storage.setItem(CHUNK_RELOAD_KEY, JSON.stringify({ path: '/feed', at: 1 }))

    handlers.after[0](loc('/feed'), loc('/'), undefined)

    expect(storage.getItem(CHUNK_RELOAD_KEY)).toBeNull()
  })

  it('AC16 해제하면 vite:preloadError를 더 받지 않는다', () => {
    uninstall = installNavigation(router, { storage, assign, now: () => 5 })
    uninstall()
    uninstall = null

    window.dispatchEvent(new Event('vite:preloadError', { cancelable: true }))

    expect(assign).not.toHaveBeenCalled()
  })
})

describe('ChunkReloadNotice (WP-12b AC16)', () => {
  afterEach(() => {
    chunkReloadFailed.value = false
  })

  it('AC16 평소에는 아무것도 그리지 않는다', () => {
    const w = mount(ChunkReloadNotice)
    expect(w.find('[role="alert"]').exists()).toBe(false)
  })

  it('AC16 반복 실패면 한 줄 안내와 새로고침 버튼을 보이고, 누르면 새로고침한다', async () => {
    const reload = vi.fn()
    const w = mount(ChunkReloadNotice, { props: { reload } })

    chunkReloadFailed.value = true
    await nextTick()

    const alert = w.get('[role="alert"]')
    expect(alert.text()).toContain('새 버전을 불러오지 못했어요. 새로고침해 주세요')
    await alert.get('button').trigger('click')
    expect(reload).toHaveBeenCalledTimes(1)
  })
})

describe('탭 제목 (WP-12b AC14)', () => {
  it('AC14 meta.title이 있으면 "{제목} · 왜이코드", 없으면 nav.label, 둘 다 없거나 빈 문자열이면 왜이코드 + 한 줄 문구(UX-8 AC46)', () => {
    expect(routeTitle({ meta: { title: '복습' } })).toBe('복습 · 왜이코드')
    expect(routeTitle({ meta: { nav: { label: '팀' } } })).toBe('팀 · 왜이코드')
    const landing = '왜이코드 · AI가 만든 내 프로젝트, 면접에서 설명할 수 있게'
    expect(routeTitle({ meta: { title: '' } })).toBe(landing)
    expect(routeTitle({ meta: {} })).toBe(landing)
  })
})

describe('이동 뒤 제목·포커스 (WP-12b AC14·AC15)', () => {
  let after
  let router
  let main
  beforeEach(() => {
    after = []
    router = { onError() {}, beforeEach() {}, afterEach: (fn) => after.push(fn) }
    document.body.innerHTML =
      '<nav><a id="side" href="/b">B</a></nav><main id="main" tabindex="-1"><input id="auto" /></main>'
    main = document.getElementById('main')
    document.title = ''
  })
  let uninstall
  afterEach(() => {
    uninstall?.()
    document.body.innerHTML = ''
  })
  const START = { path: '/', fullPath: '/', meta: {}, matched: [] }
  const go = async (to, from, failure) => {
    for (const fn of after) await fn(to, from, failure)
    await nextTick()
    await nextTick()
  }

  it('AC14 다른 경로로 이동이 끝나면 탭 제목을 바꾸고, 실패한 이동·쿼리만 바뀐 이동은 그대로 둔다', async () => {
    uninstall = installNavigation(router, { storage: memoryStorage(), assign: vi.fn() })

    await go(loc('/review-plans', { meta: { title: '복습' } }), loc('/dashboard'))
    expect(document.title).toBe('복습 · 왜이코드')

    document.title = 'DI · 왜이코드' // 상세 화면이 usePageTitle로 바꾼 제목
    await go(
      loc('/concepts/1', { query: { tab: 'b' }, meta: { title: '개념 카드' } }),
      loc('/concepts/1'),
    )
    expect(document.title).toBe('DI · 왜이코드')

    await go(loc('/x', { meta: { title: 'X' } }), loc('/concepts/1'), { type: 4 })
    expect(document.title).toBe('DI · 왜이코드')
  })

  it('AC15 앱 안에서 다른 경로로 가면 포커스가 #main으로 간다 (스크롤 없이)', async () => {
    uninstall = installNavigation(router, { storage: memoryStorage(), assign: vi.fn() })
    document.getElementById('side').focus()
    const focus = vi.spyOn(main, 'focus')

    await go(loc('/b', { meta: { title: 'B' } }), loc('/a'))

    expect(document.activeElement).toBe(main)
    expect(focus).toHaveBeenCalledWith({ preventScroll: true })
  })

  it('AC15 첫 진입·쿼리만 바뀐 이동에는 포커스를 옮기지 않는다', async () => {
    uninstall = installNavigation(router, { storage: memoryStorage(), assign: vi.fn() })
    const side = document.getElementById('side')
    side.focus()

    await go(loc('/b', { meta: { title: 'B' } }), START)
    expect(document.activeElement).toBe(side)

    await go(loc('/b', { query: { page: '2' }, meta: { title: 'B' } }), loc('/b'))
    expect(document.activeElement).toBe(side)
  })

  it('AC15 새 화면이 이미 #main 안으로 포커스를 옮겼으면(자동 포커스 입력) 그대로 둔다', async () => {
    uninstall = installNavigation(router, { storage: memoryStorage(), assign: vi.fn() })
    const auto = document.getElementById('auto')
    auto.focus()

    await go(loc('/b', { meta: { title: 'B' } }), loc('/a'))

    expect(document.activeElement).toBe(auto)
  })
})
