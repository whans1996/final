import { flushPromises, mount } from '@vue/test-utils'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { defineComponent, h, ref } from 'vue'
import CodeViewer from '@/components/analysis/CodeViewer.vue'
import FlowCodePointer from '../FlowCodePointer.vue'

// jsdom은 자리를 재지 못하므로 코드 상자 200~400, 근거 줄은 lineTop에 둔다
let lineTop = 300
function rect(top, height) {
  return { top, height, bottom: top + height, left: 0, right: 0, width: 0 }
}
function stubLayout() {
  vi.spyOn(Element.prototype, 'getBoundingClientRect').mockImplementation(function () {
    if (this.dataset.line) return rect(lineTop, 24)
    if (this.getAttribute('role') === 'region') return rect(200, 200)
    if (this.dataset.action === 'step-file') return rect(110, 20)
    return rect(100, 300)
  })
}
const Box = defineComponent({
  props: { highlight: { type: Object, default: null } },
  setup(props) {
    const viewer = ref(null)
    return () =>
      h('div', [
        h(FlowCodePointer, { viewer: viewer.value, highlight: props.highlight }),
        h('button', { 'data-action': 'step-file' }, 'a.js:2'),
        h(CodeViewer, { ref: viewer, content: 'a\nb\nc', highlight: props.highlight }),
      ])
  },
})
async function box(highlight) {
  stubLayout()
  const wrapper = mount(Box, { props: { highlight }, attachTo: document.body })
  await flushPromises()
  return { wrapper, arrow: wrapper.get('[data-part="code-pointer"]') }
}

describe('FlowCodePointer (UX-17 AC26)', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    lineTop = 300
  })

  it('AC26 내려온 길이 근거 줄의 높이에서 꺾여 그 줄을 가리킨다', async () => {
    const { wrapper, arrow } = await box({ start: 2, end: 2 })
    expect(arrow.attributes('data-points')).toBe('line')
    // 줄 위 300 - 상자 위 100 + 첫 글줄 절반
    expect(arrow.get('path').attributes('d')).toMatch(/L45 21[12](\.\d+)?L/)
    wrapper.unmount()
  })

  it('AC26 코드를 스크롤해 줄이 벗어나면 벗어난 쪽에서 멈춘다', async () => {
    const { wrapper, arrow } = await box({ start: 2, end: 2 })
    const region = wrapper.get('[role="region"]')
    lineTop = 500
    await region.trigger('scroll')
    expect(arrow.attributes('data-points')).toBe('below')
    lineTop = 90
    await region.trigger('scroll')
    expect(arrow.attributes('data-points')).toBe('above')
    wrapper.unmount()
  })

  it('AC26 근거 줄이 없으면 빈 곳이 아니라 파일 이름을 가리킨다', async () => {
    const { wrapper, arrow } = await box(null)
    expect(arrow.attributes('data-points')).toBe('name')
    expect(arrow.attributes('aria-hidden')).toBe('true')
    wrapper.unmount()
  })
})
