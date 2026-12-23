import { defineComponent, h } from 'vue'
import { mount } from '@vue/test-utils'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { usePolling } from '@/composables/usePolling'

let visibility = 'visible'

function setVisibility(value) {
  visibility = value
  document.dispatchEvent(new Event('visibilitychange'))
}

function mountPolling(task, options) {
  let api
  const wrapper = mount(
    defineComponent({
      setup() {
        api = usePolling(task, options)
        return () => h('div')
      },
    }),
  )
  return { wrapper, api }
}

describe('usePolling', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    visibility = 'visible'
    vi.spyOn(document, 'visibilityState', 'get').mockImplementation(() => visibility)
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('보이는 동안 interval마다 다시 실행하고 false를 돌려주면 멈춘다', async () => {
    let calls = 0
    const task = vi.fn(async () => {
      calls += 1
      return calls < 3
    })
    const { api } = mountPolling(task, { interval: 2000 })
    api.start()
    await vi.advanceTimersByTimeAsync(0)
    expect(task).toHaveBeenCalledTimes(1)
    await vi.advanceTimersByTimeAsync(2000)
    expect(task).toHaveBeenCalledTimes(2)
    await vi.advanceTimersByTimeAsync(2000)
    expect(task).toHaveBeenCalledTimes(3)
    await vi.advanceTimersByTimeAsync(10000)
    expect(task).toHaveBeenCalledTimes(3)
  })

  // 강사 리뷰 14: 조회 실패를 몇 번까지 다시 볼지는 usePolling이 정한다
  const failure = (status) =>
    Object.assign(new Error(`status ${status}`), status ? { response: { status } } : {})

  it('리뷰14 네 번 연속 실패해도 이어서 조회하고, 성공하면 실패 횟수를 처음부터 센다', async () => {
    let calls = 0
    const task = vi.fn(async () => {
      calls += 1
      if (calls <= 4 || (calls >= 6 && calls <= 9)) throw failure(calls % 2 ? 502 : null)
      return calls < 10
    })
    const onError = vi.fn()
    const { api } = mountPolling(task, { interval: 1000, onError })
    api.start()
    await vi.advanceTimersByTimeAsync(20_000)

    expect(task).toHaveBeenCalledTimes(10)
    expect(onError).toHaveBeenCalledTimes(8)
    expect(onError.mock.calls.every(([, { stopped }]) => stopped === false)).toBe(true)
  })

  it('리뷰14 다섯 번 연속 실패하면 멈추고 stopped를 알리며, start()하면 다시 다섯 번까지 본다', async () => {
    const task = vi.fn(async () => {
      throw failure(500)
    })
    const onError = vi.fn()
    const { api } = mountPolling(task, { interval: 1000, onError })
    api.start()
    await vi.advanceTimersByTimeAsync(20_000)
    expect(task).toHaveBeenCalledTimes(5)
    expect(onError.mock.calls.map(([, { stopped }]) => stopped)).toEqual([
      false,
      false,
      false,
      false,
      true,
    ])

    api.start()
    await vi.advanceTimersByTimeAsync(20_000)
    expect(task).toHaveBeenCalledTimes(10)
  })

  it.each([
    [404, 1],
    [403, 1],
    [408, 5],
    [429, 5],
  ])('리뷰14 %i 실패는 %i번 조회하고 멈춘다', async (status, times) => {
    const task = vi.fn(async () => {
      throw failure(status)
    })
    const { api } = mountPolling(task, { interval: 1000 })
    api.start()
    await vi.advanceTimersByTimeAsync(20_000)
    expect(task).toHaveBeenCalledTimes(times)
  })

  it('리뷰14 멈추거나 화면을 떠난 뒤 늦게 온 실패는 알리지 않고 다시 조회하지 않는다', async () => {
    let reject
    const task = vi.fn(() => new Promise((_, r) => (reject = r)))
    const onError = vi.fn()
    const { api } = mountPolling(task, { interval: 1000, onError })
    api.start()
    api.stop()
    reject(failure(500))
    await vi.advanceTimersByTimeAsync(5000)
    expect(onError).not.toHaveBeenCalled()
    expect(task).toHaveBeenCalledTimes(1)
  })

  it('UC-5 AC5 interval이 함수면 매번 다음 간격을 그 값으로 정한다', async () => {
    const delays = [1000, 5000]
    const task = vi.fn(async () => true)
    const { api } = mountPolling(task, { interval: () => delays.shift() ?? 9999 })
    api.start()
    await vi.advanceTimersByTimeAsync(0)
    await vi.advanceTimersByTimeAsync(1000)
    expect(task).toHaveBeenCalledTimes(2)
    await vi.advanceTimersByTimeAsync(4999)
    expect(task).toHaveBeenCalledTimes(2)
    await vi.advanceTimersByTimeAsync(1)
    expect(task).toHaveBeenCalledTimes(3)
    api.stop()
  })

  it('AC12 탭이 숨겨진 동안 다음 실행을 하지 않고, 보이면 즉시 1회 실행한 뒤 원래 간격으로 이어 간다', async () => {
    const task = vi.fn(async () => true)
    const { api } = mountPolling(task, { interval: 2000 })
    api.start()
    await vi.advanceTimersByTimeAsync(0)
    expect(task).toHaveBeenCalledTimes(1)

    setVisibility('hidden')
    // 보일 때 걸어 둔 타이머도 숨기는 순간 거둔다 (리뷰 반영)
    await vi.advanceTimersByTimeAsync(2000)
    expect(task).toHaveBeenCalledTimes(1)
    await vi.advanceTimersByTimeAsync(60000)
    expect(task).toHaveBeenCalledTimes(1)

    setVisibility('visible')
    await vi.advanceTimersByTimeAsync(0)
    expect(task).toHaveBeenCalledTimes(2)
    await vi.advanceTimersByTimeAsync(2000)
    expect(task).toHaveBeenCalledTimes(3)
  })

  it('AC12 hiddenInterval을 주면 숨겨진 동안 그 간격으로 돌고, 보이면 바로 원래 간격으로 돌아간다', async () => {
    const task = vi.fn(async () => true)
    let notify = true
    const { api } = mountPolling(task, {
      interval: 2000,
      hiddenInterval: () => (notify ? 10000 : 0),
    })
    setVisibility('hidden')
    api.start()
    await vi.advanceTimersByTimeAsync(0)
    expect(task).toHaveBeenCalledTimes(1)
    await vi.advanceTimersByTimeAsync(9999)
    expect(task).toHaveBeenCalledTimes(1)
    await vi.advanceTimersByTimeAsync(1)
    expect(task).toHaveBeenCalledTimes(2)

    setVisibility('visible')
    await vi.advanceTimersByTimeAsync(0)
    expect(task).toHaveBeenCalledTimes(3)
    await vi.advanceTimersByTimeAsync(2000)
    expect(task).toHaveBeenCalledTimes(4)

    // 알림을 끄면(0) 숨긴 동안 멈춘다
    notify = false
    setVisibility('hidden')
    await vi.advanceTimersByTimeAsync(2000)
    expect(task).toHaveBeenCalledTimes(4)
    await vi.advanceTimersByTimeAsync(30000)
    expect(task).toHaveBeenCalledTimes(4)
  })

  it('AC12 화면을 떠나면 다시 보여도 실행하지 않는다', async () => {
    const task = vi.fn(async () => true)
    const { api, wrapper } = mountPolling(task, { interval: 2000 })
    api.start()
    await vi.advanceTimersByTimeAsync(0)
    setVisibility('hidden')
    await vi.advanceTimersByTimeAsync(2000)
    wrapper.unmount()
    setVisibility('visible')
    await vi.advanceTimersByTimeAsync(10000)
    expect(task).toHaveBeenCalledTimes(1)
  })

  it('AC12 보일 때 화면이 직접 start()로 다시 시작하면 한 번만 실행한다 (NotificationBell)', async () => {
    const task = vi.fn(async () => true)
    const { api } = mountPolling(task, { interval: 60000 })
    document.addEventListener('visibilitychange', () => {
      if (document.visibilityState === 'visible') api.start()
    })
    api.start()
    await vi.advanceTimersByTimeAsync(0)
    setVisibility('hidden')
    await vi.advanceTimersByTimeAsync(60000)
    expect(task).toHaveBeenCalledTimes(1)
    setVisibility('visible')
    await vi.advanceTimersByTimeAsync(0)
    expect(task).toHaveBeenCalledTimes(2)
  })
})

describe('usePolling 숨긴 탭 패널 (UC-5 D4, PR 501 Codex)', () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  it('UC-5 AC4 TabActiveScope가 숨겨지면 멈추고, 다시 보이면 바로 1회 실행한 뒤 이어 간다', async () => {
    const { ref: vueRef, nextTick } = await import('vue')
    const { default: TabActiveScope } = await import('@/components/common/TabActiveScope.vue')
    const task = vi.fn(async () => true)
    const Child = defineComponent({
      setup() {
        usePolling(task, { interval: 1000 }).start()
        return () => h('span')
      },
    })
    const active = vueRef(true)
    const wrapper = mount(
      defineComponent({
        setup: () => () => h(TabActiveScope, { active: active.value }, () => h(Child)),
      }),
    )
    await vi.advanceTimersByTimeAsync(0)
    expect(task).toHaveBeenCalledTimes(1)
    await vi.advanceTimersByTimeAsync(1000)
    expect(task).toHaveBeenCalledTimes(2)

    active.value = false
    await nextTick()
    await vi.advanceTimersByTimeAsync(5000)
    expect(task).toHaveBeenCalledTimes(2)

    active.value = true
    await nextTick()
    await vi.advanceTimersByTimeAsync(0)
    expect(task).toHaveBeenCalledTimes(3)
    await vi.advanceTimersByTimeAsync(1000)
    expect(task).toHaveBeenCalledTimes(4)
    wrapper.unmount()
  })
})
