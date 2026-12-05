import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import {
  CHUNK_RELOAD_KEY,
  HASH_OFFSET,
  RETRY_WINDOW_MS,
  chunkReloadFailed,
  handleChunkError,
  installNavigation,
  isChunkLoadError,
  scrollBehavior,
} from '@/router/navigation'
import ChunkReloadNotice from '@/components/common/ChunkReloadNotice.vue'

const loc = (path, extra = {}) => ({ path, fullPath: path, query: {}, hash: '', ...extra })

describe('scrollBehavior (WP-12b AC13)', () => {
  it('AC13 다른 경로로 가면 맨 위로 간다', () => {
    expect(scrollBehavior(loc('/concepts/1'), loc('/concepts'), null)).toEqual({ top: 0 })
  })

  it('AC13 뒤로·앞으로 가면 저장된 위치로 간다', () => {
    const saved = { left: 0, top: 420 }
    expect(scrollBehavior(loc('/concepts'), loc('/concepts/1'), saved)).toBe(saved)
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
