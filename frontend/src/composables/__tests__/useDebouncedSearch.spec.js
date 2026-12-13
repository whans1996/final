import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick, ref } from 'vue'
import { useDebouncedSearch } from '@/composables/useDebouncedSearch'

function setup(current) {
  const input = ref('')
  const search = vi.fn()
  let api
  const wrapper = mount({
    setup() {
      api = useDebouncedSearch(input, search, { current })
      return () => null
    },
  })
  return { input, search, api, wrapper }
}

describe('useDebouncedSearch (UC-9 U10)', () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  it('UC-9 AC10 입력을 멈추고 0.3초 뒤 한 번 검색한다', async () => {
    const { input, search } = setup()
    input.value = 'j'
    await nextTick()
    vi.advanceTimersByTime(200)
    input.value = 'jw'
    await nextTick()
    vi.advanceTimersByTime(299)
    expect(search).not.toHaveBeenCalled()
    vi.advanceTimersByTime(1)
    expect(search).toHaveBeenCalledTimes(1)
    expect(search).toHaveBeenCalledWith({ debounced: true })
  })

  it('UC-9 AC10 Enter(searchNow)는 기다리지 않고 바로 검색하고 기다리던 검색은 버린다', async () => {
    const { input, search, api } = setup()
    input.value = 'jwt'
    await nextTick()
    api.searchNow()
    expect(search).toHaveBeenCalledWith({ debounced: false })
    vi.advanceTimersByTime(1000)
    expect(search).toHaveBeenCalledTimes(1)
  })

  it('UC-9 AC10 지금 적용된 검색어와 같아지는 변경(주소에서 다시 채우기)은 검색하지 않는다', async () => {
    const { input, search } = setup(() => 'jwt')
    input.value = 'jwt '
    await nextTick()
    vi.advanceTimersByTime(1000)
    expect(search).not.toHaveBeenCalled()
  })

  it('UC-9 AC10 화면을 떠나면 기다리던 검색을 하지 않는다', async () => {
    const { input, search, wrapper } = setup()
    input.value = 'jwt'
    await nextTick()
    wrapper.unmount()
    vi.advanceTimersByTime(1000)
    expect(search).not.toHaveBeenCalled()
  })
})
