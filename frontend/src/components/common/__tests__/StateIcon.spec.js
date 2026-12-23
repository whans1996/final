import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import StateIcon from '@/components/common/StateIcon.vue'

describe('StateIcon (UX-1, AU-1 AC51)', () => {
  it.each([
    ['done', 'text-success'],
    ['partial', 'text-text'],
    ['todo', 'text-text-muted'],
    ['wrong', 'text-danger'],
  ])('AU1_AC51 %s 상태는 장식 아이콘(aria-hidden)이고 모양마다 다른 색 %s', (state, color) => {
    const icon = mount(StateIcon, { props: { state } }).find('svg')
    expect(icon.attributes('aria-hidden')).toBe('true')
    expect(icon.attributes('data-state-icon')).toBe(state)
    expect(icon.classes()).toContain(color)
  })

  it('AU1_AC51 상태를 주지 않으면 남음(빈 원)이다', () => {
    expect(mount(StateIcon).find('svg').attributes('data-state-icon')).toBe('todo')
  })
})
