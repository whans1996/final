import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import CodeViewer from '@/components/analysis/CodeViewer.vue'

const CONTENT = Array.from({ length: 40 }, (_, i) => `line ${i + 1}`).join('\n') + '\n'

function marked(wrapper) {
  return wrapper.findAll('[data-highlighted="true"]').map((l) => l.attributes('data-line'))
}

describe('CodeViewer (F-06 6절, I-1a AC15)', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('줄 번호를 붙이고 파일 끝 빈 줄은 보이지 않는다', () => {
    const wrapper = mount(CodeViewer, { props: { content: 'a\nb\n' } })

    expect(wrapper.findAll('[data-line]').map((l) => l.attributes('data-line'))).toEqual(['1', '2'])
  })

  it('AC15 범위를 강조하고 첫 줄을 화면 가운데로 스크롤한다', async () => {
    const scroll = vi.fn()
    Element.prototype.scrollIntoView = scroll

    const wrapper = mount(CodeViewer, {
      props: { content: CONTENT, highlight: { start: 12, end: 14 } },
      attachTo: document.body,
    })
    await flushPromises()

    expect(marked(wrapper)).toEqual(['12', '13', '14'])
    expect(scroll).toHaveBeenCalledWith({ block: 'center' })
    expect(scroll.mock.contexts.at(-1).getAttribute('data-line')).toBe('12')
    wrapper.unmount()
  })

  it('AC15 한 줄이면 그 줄만 강조한다', () => {
    const wrapper = mount(CodeViewer, {
      props: { content: CONTENT, highlight: { start: 7, end: 7 } },
    })

    expect(marked(wrapper)).toEqual(['7'])
  })

  it('AC15 파일 줄 수를 넘거나 역순·0이면 강조하지 않는다', () => {
    for (const highlight of [
      { start: 39, end: 41 },
      { start: 30, end: 12 },
      { start: 0, end: 2 },
      null,
    ]) {
      const wrapper = mount(CodeViewer, { props: { content: CONTENT, highlight } })
      expect(marked(wrapper)).toEqual([])
      expect(wrapper.findAll('[data-line]')).toHaveLength(40)
    }
  })

  it('AC15 scrollReady가 false면 강조만 하고 스크롤은 true가 될 때 한다 (모바일에서 위 목록이 늦게 그려지는 경우)', async () => {
    const scroll = vi.fn()
    Element.prototype.scrollIntoView = scroll

    const wrapper = mount(CodeViewer, {
      props: { content: CONTENT, highlight: { start: 12, end: 14 }, scrollReady: false },
    })
    await flushPromises()

    expect(marked(wrapper)).toEqual(['12', '13', '14'])
    expect(scroll).not.toHaveBeenCalled()

    await wrapper.setProps({ scrollReady: true })
    await flushPromises()

    expect(scroll).toHaveBeenCalledTimes(1)
    expect(scroll.mock.contexts[0].getAttribute('data-line')).toBe('12')
  })

  it('AC15 범위가 바뀌면 새 범위를 강조한다', async () => {
    const wrapper = mount(CodeViewer, {
      props: { content: CONTENT, highlight: { start: 1, end: 2 } },
    })

    await wrapper.setProps({ highlight: { start: 5, end: 5 } })

    expect(marked(wrapper)).toEqual(['5'])
  })

  it('WP5_AC10 강조한 줄에 왼쪽 3px 줄을 긋고 포커스를 첫 줄로 옮긴다', async () => {
    Element.prototype.scrollIntoView = vi.fn()
    const wrapper = mount(CodeViewer, {
      props: { content: CONTENT, highlight: { start: 12, end: 14 } },
      attachTo: document.body,
    })
    await flushPromises()
    const first = wrapper.get('[data-line="12"]')
    const BAR = 'shadow-[inset_3px_0_0_var(--vn-night-text)]'
    expect(first.classes()).toContain(BAR)
    expect(wrapper.get('[data-line="11"]').classes()).not.toContain(BAR)
    expect(document.activeElement).toBe(first.element)
    wrapper.unmount()
  })

  it('WP5_AC13 3,001줄 이상은 앞 3,000줄만 그리고 안내하며, 강조가 그 뒤면 앞뒤 1,500줄 창을 그린다', async () => {
    Element.prototype.scrollIntoView = vi.fn()
    const content = Array.from({ length: 5000 }, (_, i) => `x${i + 1}`).join('\n')
    const head = mount(CodeViewer, { props: { content } })
    expect(head.findAll('[data-line]')).toHaveLength(3000)
    expect(head.get('[data-message="code-window"]').text()).toBe(
      '앞 3,000줄만 보여요 (전체 5,000줄)',
    )

    const tail = mount(CodeViewer, { props: { content, highlight: { start: 4000, end: 4002 } } })
    await flushPromises()
    const lines = tail.findAll('[data-line]')
    expect(lines[0].attributes('data-line')).toBe('2500')
    expect(lines.at(-1).attributes('data-line')).toBe('5000')
    expect(marked(tail)).toEqual(['4000', '4001', '4002'])

    const short = mount(CodeViewer, {
      props: { content: 'a\nb' },
    })
    expect(short.find('[data-message="code-window"]').exists()).toBe(false)
  })

  it('WP5_AC10 같은 범위로 새 highlight 객체가 와도(다른 주소 변경) 스크롤·포커스를 다시 하지 않는다', async () => {
    const scroll = vi.fn()
    Element.prototype.scrollIntoView = scroll
    const wrapper = mount(CodeViewer, {
      props: { content: CONTENT, highlight: { start: 12, end: 14 } },
      attachTo: document.body,
    })
    await flushPromises()
    expect(scroll).toHaveBeenCalledTimes(1)
    document.activeElement.blur()

    await wrapper.setProps({ highlight: { start: 12, end: 14 } })
    await flushPromises()
    expect(scroll).toHaveBeenCalledTimes(1)
    expect(document.activeElement).not.toBe(wrapper.get('[data-line="12"]').element)

    await wrapper.setProps({ highlight: { start: 20, end: 20 } })
    await flushPromises()
    expect(scroll).toHaveBeenCalledTimes(2)
    expect(document.activeElement).toBe(wrapper.get('[data-line="20"]').element)
    wrapper.unmount()
  })
})

describe('CodeViewer 앞머리 접기 (AU-1 AC31)', () => {
  const JAVA = [
    '/*',
    ' * Licensed under the Apache License',
    ' */',
    'package demo;',
    'import a.A;',
    'import b.B;',
    'import c.C;',
    'public class X {',
    '  void run() {}',
    '}',
  ].join('\n')

  it('AC31 라이선스·import가 5줄을 넘으면 접고 "import N줄 펼치기"로 펼친다', async () => {
    const wrapper = mount(CodeViewer, { props: { content: JAVA, foldHeader: true } })
    const button = wrapper.get('[data-action="unfold-header"]')
    expect(button.text()).toContain('import 7줄 펼치기')
    expect(wrapper.find('[data-line="1"]').exists()).toBe(false)
    expect(wrapper.find('[data-line="8"]').text()).toContain('public class X')
    await button.trigger('click')
    expect(wrapper.find('[data-line="1"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="unfold-header"]').exists()).toBe(false)
  })

  it('AC31 칠할 줄이 앞머리 안이면 접지 않고, foldHeader가 없으면 그대로다', () => {
    const inHeader = mount(CodeViewer, {
      props: { content: JAVA, foldHeader: true, highlight: { start: 5, end: 5 } },
    })
    expect(inHeader.find('[data-action="unfold-header"]').exists()).toBe(false)
    const plain = mount(CodeViewer, { props: { content: JAVA } })
    expect(plain.find('[data-action="unfold-header"]').exists()).toBe(false)
    // UX-17: 긴 줄은 상자 안에서 줄을 바꾼다
    expect(plain.find('pre').classes()).toContain('whitespace-pre-wrap')
  })
})
