import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import TeamWeeklyBars from '../TeamWeeklyBars.vue'

describe('TeamWeeklyBars (AU-1 AC50)', () => {
  it('AU1 AC50 4주를 오래된 순으로, 막대와 숫자 글자를 함께 보이고 마지막 주는 "이번 주"다', () => {
    const wrapper = mount(TeamWeeklyBars, {
      props: {
        weeks: [
          { weekStart: '2026-11-16', quiz: 0, review: 0 },
          { weekStart: '2026-11-23', quiz: 4, review: 1 },
          { weekStart: '2026-11-30', quiz: 17, review: 3 },
          { weekStart: '2026-12-07', quiz: 1, review: 1 },
        ],
      },
    })
    const rows = wrapper.findAll('[data-week]')
    expect(rows.map((r) => r.text())).toEqual([
      '11/16 주 퀴즈 0 · 복습 0',
      '11/23 주 퀴즈 4 · 복습 1',
      '11/30 주 퀴즈 17 · 복습 3',
      '이번 주 퀴즈 1 · 복습 1',
    ])
    // 가장 많은 주(20)가 꽉 찬 막대
    expect(rows[2].get('[data-role="quiz-bar"]').attributes('style')).toContain('height: 85%')
    expect(rows[2].get('[data-role="review-bar"]').attributes('style')).toContain('height: 15%')
    expect(rows[0].get('[aria-hidden="true"]').exists()).toBe(true)
  })
})
