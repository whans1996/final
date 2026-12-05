import { afterEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import BaseKbd from '@/components/common/BaseKbd.vue'

const setPlatform = (platform) => vi.spyOn(navigator, 'platform', 'get').mockReturnValue(platform)

afterEach(() => vi.restoreAllMocks())

// WP-12a AC8: 키캡
describe('BaseKbd (WP-12a AC8)', () => {
  it('AC8 맥에서는 Ctrl을 ⌘로 그리고 접근 이름(sr-only 글자)은 "Command K"다', () => {
    setPlatform('MacIntel')
    const wrapper = mount(BaseKbd, { props: { keys: ['Ctrl', 'K'] } })
    expect(wrapper.element.tagName).toBe('KBD')
    expect(wrapper.attributes('aria-label')).toBeUndefined()
    expect(wrapper.find('.sr-only').text()).toBe('Command K')
    const caps = wrapper.findAll('kbd kbd')
    expect(caps.map((c) => c.text())).toEqual(['⌘', 'K'])
    for (const cap of caps) expect(cap.attributes('aria-hidden')).toBe('true')
  })

  it('AC8 그 밖에서는 Ctrl 그대로이고 접근 이름(sr-only 글자)은 "Ctrl K"다', () => {
    setPlatform('Win32')
    const wrapper = mount(BaseKbd, { props: { keys: ['Ctrl', 'K'] } })
    expect(wrapper.find('.sr-only').text()).toBe('Ctrl K')
    expect(wrapper.findAll('kbd kbd').map((c) => c.text())).toEqual(['Ctrl', 'K'])
  })

  it('AC8 Mod도 맥 ⌘·그 밖 Ctrl이고, 한 글자 키는 그대로다', () => {
    setPlatform('Win32')
    expect(
      mount(BaseKbd, { props: { keys: ['Mod', 'k'] } })
        .find('.sr-only')
        .text(),
    ).toBe('Ctrl k')
    expect(
      mount(BaseKbd, { props: { keys: ['?'] } })
        .find('.sr-only')
        .text(),
    ).toBe('?')
  })

  it('AC8 키캡은 고정폭 글꼴 1px 선 상자다', () => {
    setPlatform('Win32')
    const cap = mount(BaseKbd, { props: { keys: ['1'] } }).find('kbd kbd')
    expect(cap.classes()).toEqual(expect.arrayContaining(['font-mono', 'border', 'rounded-sm']))
    expect(cap.classes().filter((c) => c.startsWith('shadow'))).toEqual([])
  })
})
