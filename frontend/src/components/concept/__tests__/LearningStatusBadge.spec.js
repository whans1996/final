import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import LearningStatusBadge from '@/components/concept/LearningStatusBadge.vue'

describe('LearningStatusBadge (WP-13a AC4)', () => {
  it.each([
    ['WRONG', '오답 있음', 'danger'],
    ['PLANNED', '복습 예정', 'warning'],
    ['LEARNED', '학습함', 'success'],
    ['READ', '읽음', 'info'],
  ])('AC4 %s는 "%s" 배지(tone %s)다', (status, label, tone) => {
    const badge = mount(LearningStatusBadge, { props: { status } }).find(
      '[data-field="learning-status"]',
    )

    expect(badge.text()).toBe(label)
    expect(badge.attributes('data-tone')).toBe(tone)
  })

  it('AC4 상태마다 tone이 다르다', () => {
    const tones = ['WRONG', 'PLANNED', 'LEARNED', 'READ'].map((status) =>
      mount(LearningStatusBadge, { props: { status } }).find('[data-tone]').attributes('data-tone'),
    )
    expect(new Set(tones).size).toBe(4)
  })

  it('AC4 null이나 모르는 값이면 배지가 없다', () => {
    expect(mount(LearningStatusBadge, { props: { status: null } }).html()).not.toContain('span')
    expect(
      mount(LearningStatusBadge, { props: { status: 'DONE' } })
        .find('span')
        .exists(),
    ).toBe(false)
  })
})
