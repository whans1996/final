import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import * as analysesApi from '@/api/analyses'
import WayRoad from '@/components/way/WayRoad.vue'
import ContinueCard from '../ContinueCard.vue'
import FlowStageDots from '@/components/analysis/flow/FlowStageDots.vue'

vi.mock('@/api/analyses')

const journey = { next: { kind: 'FLOW_UNIT', unitId: 1, title: '로그인', stage: 'READ' } }
const progress = { read: false, checked: false, explained: true, interviewAnswered: 0 }

async function mountCard(stage = 'READ') {
  const wrapper = mount(ContinueCard, {
    props: {
      journey: { next: { ...journey.next, stage } },
      analysisId: 7,
      projectId: 3,
      title: 'studymate',
    },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  await flushPromises()
  return wrapper
}
const STATES = { 끝냄: 'done', 지금: 'now', 아직: 'todo' }
const states = (w) =>
  w.findAll('[data-role="continue-steps"] li').map((li) => STATES[li.get('.sr-only').text()])

describe('ContinueCard 흐름 단계 (UX-17 AC25)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    localStorage.clear()
  })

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

describe('ContinueCard 큰 길 (UX-18 AC8)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    localStorage.clear()
  })
  afterEach(() => vi.useRealTimers())

  it('UX18 AC8 지금 흐름의 네 정류장 가운데 다음 할 일에 캐릭터가 서고, 버튼 하나가 그 할 일로 간다', async () => {
    analysesApi.fetchFlowUnit.mockResolvedValue({
      progress: { read: true, checked: false, explained: false, interviewAnswered: 0 },
      steps: [{ path: 'a/Auth.java', startLine: 3, endLine: 9, symbol: 'login' }],
      checks: { questions: [{}, {}, {}] },
    })
    const wrapper = await mountCard('CHECK')
    expect(wrapper.get('h2').text()).toBe('로그인 흐름, 확인할 차례예요')
    expect(wrapper.getComponent(WayRoad).props('at')).toBe(1)
    const stops = wrapper.findAll('[data-role="road-stop"]')
    expect(stops.map((s) => s.attributes('data-known'))).toEqual([
      'true',
      'false',
      'false',
      'false',
    ])
    expect(stops[1].attributes('aria-current')).toBe('step')
    expect(stops[1].text()).toContain('3문제')
    expect(wrapper.findAll('[data-variant="primary"]')).toHaveLength(1)
    expect(wrapper.get('[data-action="continue"]').text()).toBe('확인 문제 풀기')
    expect(wrapper.get('[data-role="next-line"]').text()).toContain('Auth.java:3–9')
  })

  it('UX18 AC8 지난번보다 나아갔으면 지난 칸에서 지금 칸으로 한 번 걸어오고, 다시 열면 지금 칸에 서 있다', async () => {
    analysesApi.fetchFlowUnit.mockResolvedValue({ steps: [] })
    ;(await mountCard('CHECK')).unmount()

    vi.useFakeTimers()
    const moved = await mountCard('EXPLAIN')
    expect(moved.getComponent(WayRoad).props('at')).toBe(1)
    expect(moved.get('[data-role="moved"]').text()).toBe('한 칸 더 왔어요')
    await vi.advanceTimersByTimeAsync(1000)
    expect(moved.getComponent(WayRoad).props('at')).toBe(2)
    moved.unmount()

    const again = await mountCard('EXPLAIN')
    expect(again.getComponent(WayRoad).props('at')).toBe(2)
    expect(again.find('[data-role="moved"]').exists()).toBe(false)
  })
})
