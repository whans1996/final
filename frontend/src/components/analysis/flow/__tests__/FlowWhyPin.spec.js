import { flushPromises, mount } from '@vue/test-utils'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { defineComponent, h, ref } from 'vue'
import CodeViewer from '@/components/analysis/CodeViewer.vue'
import FlowWhyPin from '../FlowWhyPin.vue'

// jsdom은 자리를 재지 못하므로 바깥 상자 100, 코드 상자 200~400, 근거 줄은 lineTop에 둔다
let lineTop = 300
function rect(top, height) {
  return { top, height, bottom: top + height, left: 0, right: 0, width: 0 }
}
function stubLayout() {
  vi.spyOn(Element.prototype, 'getBoundingClientRect').mockImplementation(function () {
    if (this.dataset.line) return rect(lineTop, 24)
    if (this.getAttribute('role') === 'region') return rect(200, 200)
    return rect(100, 300)
  })
}
const Box = defineComponent({
  props: { highlight: { type: Object, default: null } },
  setup(props) {
    const viewer = ref(null)
    return () =>
      h('div', [
        h(CodeViewer, { ref: viewer, content: 'a\nb\nc', highlight: props.highlight }),
        h(FlowWhyPin, { viewer: viewer.value, highlight: props.highlight }, () =>
          h('button', '왜?'),
        ),
      ])
  },
})
async function box(highlight) {
  stubLayout()
  const wrapper = mount(Box, { props: { highlight }, attachTo: document.body })
  await flushPromises()
  return { wrapper, pin: wrapper.get('[data-part="why-pin"]') }
}

describe('FlowWhyPin (UX-18 AC14)', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    lineTop = 300
  })

  it('UX18 AC14 "왜?" 단추가 근거 줄 높이에 선다', async () => {
    const { wrapper, pin } = await box({ start: 2, end: 2 })
    expect(pin.attributes('data-points')).toBe('line')
    // 줄 가운데 312 - 바깥 상자 위 100
    expect(pin.element.style.top).toBe('212px')
    expect(pin.get('button').text()).toBe('왜?')
    wrapper.unmount()
  })

  it('UX18 AC14 코드를 굴려 줄이 벗어나면 벗어난 쪽 상자 끝에서 멈춘다', async () => {
    const { wrapper, pin } = await box({ start: 2, end: 2 })
    const region = wrapper.get('[role="region"]')
    lineTop = 500
    await region.trigger('scroll')
    expect(pin.attributes('data-points')).toBe('below')
    expect(pin.element.style.top).toBe('270px')
    lineTop = 90
    await region.trigger('scroll')
    expect(pin.attributes('data-points')).toBe('above')
    expect(pin.element.style.top).toBe('130px')
    wrapper.unmount()
  })

  it('UX18 AC14 근거 줄이 없으면 코드 상자 아래에 그대로 둔다', async () => {
    const { wrapper, pin } = await box(null)
    expect(pin.attributes('data-points')).toBe('none')
    expect(pin.element.style.top).toBe('')
    wrapper.unmount()
  })
})
