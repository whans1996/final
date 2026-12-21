import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import LandingSteps from '@/views/landing/LandingSteps.vue'

// UX-8 AC47: 랜딩 단계 소개는 분석 → 흐름 따라 읽기 → 확인 → 내 말로 설명 → 면접 다섯 칸, 문단은 칸마다 한 줄
describe('LandingSteps (UX-8 AC47)', () => {
  it('AC47 다섯 칸이 순서대로 있고 1024 이상 5열이다', () => {
    const wrapper = mount(LandingSteps)
    const steps = wrapper.findAll('[data-role="steps"] > li')
    expect(steps.map((s) => s.get('h3').text())).toEqual([
      '1단계 분석',
      '2단계 흐름 따라 읽기',
      '3단계 확인',
      '4단계 내 말로 설명',
      '5단계 면접',
    ])
    expect(wrapper.get('[data-role="steps"]').classes()).toContain('lg:grid-cols-5')
  })

  it('AC47 칸마다 설명 문단은 한 문장 하나(마침표 하나)이고 40자 안팎이다', () => {
    const texts = mount(LandingSteps)
      .findAll('[data-role="step-text"]')
      .map((p) => p.text())
    expect(texts).toHaveLength(5)
    for (const text of texts) {
      expect(text.match(/[.!?]/g)).toHaveLength(1)
      expect(text.length).toBeLessThanOrEqual(40)
    }
  })

  it('AC47 확인 예시는 색만이 아니라 ○·／와 (정답)·(오답) 글자로 구분한다', () => {
    const check = mount(LandingSteps).findAll('[data-role="steps"] > li')[2]
    expect(check.text()).toContain('(정답)')
    expect(check.text()).toContain('(오답)')
  })
})
