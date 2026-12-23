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

describe('PitchScriptCard 고치던 글 보존 (화면 점검 7)', () => {
  const KEY = 'vibenote.pitch.1.42.short'
  const open = (props = {}) =>
    mount(PitchScriptCard, {
      props: { title: '30초 소개', text: 'AI가 쓴 글', max: 600, draftKey: KEY, ...props },
    })
  beforeEach(() => sessionStorage.clear())

  it('점검7 고치던 글은 카드가 사라졌다 다시 생겨도 이어 고치고, 취소하면 지운다', async () => {
    const first = open()
    await first.get('[data-action="edit"]').trigger('click')
    expect(sessionStorage.getItem(KEY)).toBeNull() // 아직 고치지 않았다
    await first.get('[data-input="script"]').setValue('내가 고치던 글')
    first.unmount()

    const again = open()
    expect(again.get('[data-input="script"]').element.value).toBe('내가 고치던 글')
    await again.get('[data-action="cancel"]').trigger('click')
    expect(sessionStorage.getItem(KEY)).toBeNull()
    expect(again.get('[data-script]').text()).toBe('AI가 쓴 글')
    again.unmount()
  })

  it('점검7 저장에 성공하면 지우고, 실패하면 남긴다', async () => {
    const wrapper = open()
    await wrapper.get('[data-action="edit"]').trigger('click')
    await wrapper.get('[data-input="script"]').setValue('고친 글')
    await wrapper.get('[data-action="save"]').trigger('click')
    await wrapper.setProps({ saving: true })
    await wrapper.setProps({ saving: false, saveError: '저장하지 못했어요' })
    expect(sessionStorage.getItem(KEY)).toBe('고친 글')

    await wrapper.get('[data-action="save"]').trigger('click')
    await wrapper.setProps({ saving: true, saveError: '' })
    await wrapper.setProps({ saving: false, text: '고친 글' })
    expect(sessionStorage.getItem(KEY)).toBeNull()
    expect(wrapper.find('[data-input="script"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('점검7 저장된 글과 같은 초안은 열지 않고 버린다', () => {
    sessionStorage.setItem(KEY, 'AI가 쓴 글')
    const wrapper = open()
    expect(wrapper.find('[data-input="script"]').exists()).toBe(false)
    expect(sessionStorage.getItem(KEY)).toBeNull()
    wrapper.unmount()
  })
})
