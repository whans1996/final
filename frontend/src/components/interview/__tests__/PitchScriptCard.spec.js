import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import PitchScriptCard from '@/components/interview/PitchScriptCard.vue'

describe('PitchScriptCard (I-2 AC15)', () => {
  const original = navigator.clipboard

  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
    Object.defineProperty(navigator, 'clipboard', { value: original, configurable: true })
  })

  it('AC15 글자 수와 읽는 시간(초당 5자, 올림)을 보인다', () => {
    const wrapper = mount(PitchScriptCard, {
      props: { title: '30초 소개', text: '가'.repeat(151) },
    })

    expect(wrapper.find('h3').text()).toBe('30초 소개')
    expect(wrapper.find('[data-meta]').text()).toBe('151자 · 약 31초')
  })

  it('AC15 복사에 성공하면 복사했어요를 보이고 2초 뒤 지운다', async () => {
    const writeText = vi.fn().mockResolvedValue()
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true })
    const wrapper = mount(PitchScriptCard, { props: { title: '2분 소개', text: '소개 본문' } })

    await wrapper.find('[data-action="copy"]').trigger('click')
    await flushPromises()

    expect(writeText).toHaveBeenCalledWith('소개 본문')
    expect(wrapper.find('[data-message="copy"]').text()).toBe('복사했어요')
    await vi.advanceTimersByTimeAsync(2000)
    expect(wrapper.find('[data-message="copy"]').exists()).toBe(false)
  })

  it('AC15 복사에 실패하거나 클립보드가 없으면 직접 복사하라고 안내한다', async () => {
    Object.defineProperty(navigator, 'clipboard', {
      value: { writeText: vi.fn().mockRejectedValue(new Error('denied')) },
      configurable: true,
    })
    const wrapper = mount(PitchScriptCard, { props: { title: '2분 소개', text: '소개 본문' } })

    await wrapper.find('[data-action="copy"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-message="copy"]').text()).toBe(
      '복사하지 못했어요. 직접 선택해 복사해 주세요.',
    )

    Object.defineProperty(navigator, 'clipboard', { value: undefined, configurable: true })
    await wrapper.find('[data-action="copy"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-message="copy"]').text()).toContain('복사하지 못했어요.')
  })
})
