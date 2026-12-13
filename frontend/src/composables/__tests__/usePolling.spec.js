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
