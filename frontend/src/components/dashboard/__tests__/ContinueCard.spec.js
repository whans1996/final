import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as analysesApi from '@/api/analyses'
import ContinueCard from '../ContinueCard.vue'
import FlowStageDots from '@/components/analysis/flow/FlowStageDots.vue'

vi.mock('@/api/analyses')

const journey = { next: { kind: 'FLOW_UNIT', unitId: 1, title: '로그인', stage: 'READ' } }
const progress = { read: false, checked: false, explained: true, interviewAnswered: 0 }

async function mountCard() {
  const wrapper = mount(ContinueCard, {
    props: { journey, analysisId: 7, projectId: 3, title: 'studymate' },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  await flushPromises()
  return wrapper
}
const states = (w) =>
  w.findAll('[data-role="continue-steps"] li').map((li) => li.attributes('data-state'))

describe('ContinueCard 흐름 단계 (UX-17 AC25)', () => {
  beforeEach(() => vi.resetAllMocks())

  it('AC25 뒤 단계를 먼저 끝냈으면 끝낸 것으로 보이고 남은 단계에서 뺀다', async () => {
    analysesApi.fetchFlowUnit.mockResolvedValue({ progress, steps: [] })
    const wrapper = await mountCard()
    expect(states(wrapper)).toEqual(['now', 'todo', 'done', 'todo'])
    expect(wrapper.get('[data-role="steps-left"]').text()).toBe('남은 단계 3개')
  })

  it('AC25 흐름을 못 불러와도 지금 단계는 보인다', async () => {
    analysesApi.fetchFlowUnit.mockRejectedValue(new Error('끊김'))
    expect(states(await mountCard())).toEqual(['now', 'todo', 'todo', 'todo'])
  })

  it('AC25 흐름 목록의 점도 지금 할 단계 하나만 표시한다', () => {
    const wrapper = mount(FlowStageDots, { props: { progress, now: true } })
    const now = wrapper.findAll('[data-stage-dot]').filter((d) => d.html().includes('font-bold'))
    expect(now.map((d) => d.attributes('data-stage-dot'))).toEqual(['read'])
  })
})
