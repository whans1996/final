import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import FlowSequence from '@/components/replay/FlowSequence.vue'

const steps = [
  { no: 1, layer: 'vue', title: '버튼 누름' },
  { no: 2, layer: 'controller', title: '요청 받기' },
  { no: 3, layer: 'service', title: '규칙 확인' },
  { no: 4, layer: 'mapper', title: '저장' },
]

describe('FlowSequence (UX-7 AC45·AC46)', () => {
  it('AC45 레인 5개와 단계 번호·응답 화살표를 그리고 지금 단계를 밝힌다', () => {
    const wrapper = mount(FlowSequence, { props: { steps, index: 2 } })
    expect(wrapper.findAll('[data-lane]').map((l) => l.text())).toEqual([
      '브라우저',
      'API 입구',
      '업무 처리',
      '데이터 접근',
      'DB',
    ])
    expect(wrapper.findAll('[data-seq-step]')).toHaveLength(4)
    expect(wrapper.get('[data-seq-step="2"]').attributes('aria-current')).toBe('step')
    expect(wrapper.get('[data-role="seq-response"]').text()).toBe('응답')
    expect(wrapper.get('svg').attributes('aria-label')).toContain('4단계 데이터 접근')
  })

  it('AC46 단계를 누르거나 Enter로 고르면 그 단계로 간다', async () => {
    const wrapper = mount(FlowSequence, { props: { steps, index: 0 } })
    await wrapper.get('[data-seq-step="3"]').trigger('click')
    await wrapper.get('[data-seq-step="1"]').trigger('keydown', { key: 'Enter' })
    expect(wrapper.emitted('go')).toEqual([[3], [1]])
  })
})
