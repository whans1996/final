// UX-18 AC8: 분석 진행 "길을 놓고 있어요". 길 끝의 캐릭터가 상태를 따라간다.
import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import AnalysisProgressSteps from '@/components/analysis/AnalysisProgressSteps.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'

const mountSteps = (status) => mount(AnalysisProgressSteps, { props: { status } })
const trail = (wrapper) => wrapper.get('[data-role="progress-trail"]').attributes('style')

describe('AnalysisProgressSteps (UX-18)', () => {
  it('UX18 AC8 진행 중이면 안전모를 쓴 캐릭터가 일하고, 단계가 넘어가면 길이 더 놓인다', async () => {
    const wrapper = mountSteps({ status: 'FETCHING', progress: 5 })
    const buddy = wrapper.getComponent(WayBuddy)
    expect(buddy.props()).toMatchObject({ prop: 'helmet', pose: 'q', mood: 'focus' })
    const before = trail(wrapper)

    await wrapper.setProps({ status: { status: 'EXTRACTING', progress: 72 } })
    expect(trail(wrapper)).not.toBe(before)
    expect(wrapper.get('[aria-current="step"]').attributes('data-step')).toBe('concepts')
  })

  it('UX18 AC8 실패하면 캐릭터가 고개를 숙이고 멈춘 단계를 글자로 알린다', () => {
    const wrapper = mountSteps({ status: 'FAILED', progress: 27 })
    expect(wrapper.getComponent(WayBuddy).props()).toMatchObject({ pose: 'droop', mood: 'sad' })
    expect(wrapper.get('[data-state="failed"] [data-role="step-state"]').text()).toBe('실패')
  })
})
