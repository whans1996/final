import { afterEach, describe, expect, it } from 'vitest'
import { nextTick } from 'vue'
import { mount } from '@vue/test-utils'
import TextHighlighter from '../TextHighlighter.vue'
import { REDUCED, mockIntersectionObserver, mockMatchMedia, restoreBrowserMocks } from './motionEnv'

afterEach(restoreBrowserMocks)

describe('TextHighlighter (NU-1b AC-B9)', () => {
  it('NU1b AC-B9 감싼 글이 보이면 hl-sweep(형광펜 바탕 + text-on-highlight)을 delay만큼 늦춰 칠한다', async () => {
    const observers = mockIntersectionObserver()
    const wrapper = mount(TextHighlighter, {
      props: { delay: 300 },
      slots: { default: '필터가 컨트롤러보다 먼저 돈다' },
    })
    await nextTick()

    // 보이기 전: 칠하지 않는다 (다크 바탕에 검정 글자가 남지 않게 글자색도 아직 바꾸지 않는다)
    expect(wrapper.element.tagName).toBe('MARK')
    expect(wrapper.classes()).not.toContain('hl-sweep')
    expect(wrapper.classes()).not.toContain('text-on-highlight')

    observers[0].emit(true)
    await nextTick()
    expect(wrapper.text()).toBe('필터가 컨트롤러보다 먼저 돈다')
    expect(wrapper.classes()).toEqual(expect.arrayContaining(['hl-sweep', 'text-on-highlight']))
    const style = wrapper.attributes('style')
    expect(style).toContain('--hl-delay: 0.3s')
    expect(style).toContain('var(--color-highlight)')
    // 바탕이 칠해지기 전(delay 동안) 다크 바탕에 검정 글자가 보이지 않게 글자색도 delay만큼 늦춘다
    expect(style).toMatch(/transition: color 0s(?: ease)? var\(--hl-delay\)/)

    // 한 번 칠하면 화면 밖으로 나가도 지우지 않는다
    observers[0].emit(false)
    await nextTick()
    expect(wrapper.classes()).toContain('hl-sweep')
  })

  it('NU1b AC-B9 AC-G3 동작 줄이기면 칠해진 채로 보인다', async () => {
    mockMatchMedia(REDUCED)
    mockIntersectionObserver()
    const wrapper = mount(TextHighlighter, { props: { delay: 300 }, slots: { default: '근거' } })
    await nextTick()

    expect(wrapper.classes()).toEqual(expect.arrayContaining(['hl-sweep', 'text-on-highlight']))
    expect(wrapper.attributes('style')).toContain('animation: none')
  })
})
