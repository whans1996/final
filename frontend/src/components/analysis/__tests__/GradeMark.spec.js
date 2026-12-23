import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import GradeMark from '@/components/analysis/GradeMark.vue'
import { linesQuery, stepGradeReason } from '@/utils/flowEvidence'

describe('GradeMark (WP-5 AC8)', () => {
  it('WP5_AC8 CODE는 ■ 코드로 확인, AI는 □ AI 해석이고 이유는 툴팁·aria-describedby로 읽힌다', () => {
    const code = mount(GradeMark, { props: { grade: 'CODE', reason: '이유 한 줄' } })
    expect(code.text()).toContain('■')
    expect(code.text()).toContain('코드로 확인')
    const tip = code.get('[role="tooltip"]')
    expect(tip.text()).toBe('이유 한 줄')
    expect(code.attributes('aria-describedby')).toBe(tip.attributes('id'))
    expect(code.attributes('tabindex')).toBe('0')

    const ai = mount(GradeMark, { props: { grade: 'AI' } })
    expect(ai.text()).toContain('□')
    expect(ai.text()).toContain('AI 해석')
    expect(ai.find('[role="tooltip"]').exists()).toBe(false)
    expect(ai.attributes('tabindex')).toBeUndefined()
  })
})

describe('GradeMark 툴팁 위치 (WP-5 ui-verifier)', () => {
  it('WP5_AC8 화면 오른쪽 끝 근처면 툴팁을 오른쪽에 맞춰 화면 안으로 펼친다', async () => {
    const w = mount(GradeMark, { props: { grade: 'AI', reason: '이유' } })
    w.element.getBoundingClientRect = () => ({ left: window.innerWidth - 50 })
    await w.trigger('mouseenter')
    expect(w.get('[role="tooltip"]').attributes('data-align')).toBe('end')
    expect(w.get('[role="tooltip"]').classes()).toContain('right-0')

    w.element.getBoundingClientRect = () => ({ left: 10 })
    await w.trigger('focusin')
    expect(w.get('[role="tooltip"]').attributes('data-align')).toBe('start')
  })
})

describe('stepGradeReason (WP-5 AC8)', () => {
  const step = { symbol: 'TodoService.create', fileId: 2, startLine: 40, endLine: 52 }

  it('WP5_AC8 판정 이유 한 줄을 만든다', () => {
    expect(stepGradeReason({ ...step, grade: 'CODE' }, null)).toBe(
      'TodoService.create L40-52 · 코드에서 찾았어요',
    )
    expect(stepGradeReason({ ...step, grade: 'CODE' }, { fileId: 1 })).toBe(
      'TodoService.create L40-52 · 앞 단계 파일과 코드로 이어짐',
    )
    expect(stepGradeReason({ ...step, grade: 'CODE' }, { fileId: 2 })).toBe(
      'TodoService.create L40-52 · 앞 단계와 같은 파일',
    )
    expect(stepGradeReason({ ...step, grade: 'AI' }, { fileId: 1 })).toBe(
      'TodoService.create L40-52 · 앞 단계와 이어진 코드를 찾지 못했어요',
    )
    expect(stepGradeReason({ ...step, startLine: null, grade: 'AI' }, null)).toBe(
      '코드에서 이 메서드를 찾지 못했어요',
    )
    expect(stepGradeReason({ fileId: null, grade: 'AI' }, null)).toBe(
      '분석에 포함되지 않은 파일이라 코드로 확인하지 못했어요',
    )
    expect(stepGradeReason({ ...step }, null)).toBe('')
  })

  it('WP5_AC10 줄 범위를 주소 값으로 바꾼다', () => {
    expect(linesQuery(12, 30)).toBe('12-30')
    expect(linesQuery(18, 18)).toBe('18')
    expect(linesQuery(18, null)).toBe('18')
    expect(linesQuery(null, null)).toBeNull()
  })
})
