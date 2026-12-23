import { flushPromises, mount } from '@vue/test-utils'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import * as learningApi from '@/api/learning'
import StreakCard from '../StreakCard.vue'

vi.mock('@/api/learning')

async function mountCard(summary = { streak: 2, freezesLeft: 1 }) {
  const wrapper = mount(StreakCard, { props: { summary } })
  await flushPromises()
  return wrapper
}

describe('StreakCard 이번 주 (UX-18 AC8)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ now: new Date('2026-12-02T03:00:00Z'), toFake: ['Date'] })
  })
  afterEach(() => vi.useRealTimers())

  it('UX18 AC8 월요일부터 일곱 칸이고, 두 달에 걸친 주는 두 달을 불러 걸은 날과 쉰 날을 글자로도 알린다', async () => {
    learningApi.fetchLearningCalendar.mockImplementation((month) =>
      Promise.resolve({
        days:
          month === '2026-11'
            ? [{ date: '2026-11-30', status: 'FREEZE' }]
            : [{ date: '2026-12-01', status: 'MET' }],
      }),
    )
    const wrapper = await mountCard()
    const days = wrapper.findAll('[data-day]')
    expect(days).toHaveLength(7)
    expect(days[0].attributes('data-day')).toBe('2026-11-30')
    expect(days[0].text()).toContain('쉬어 갔어요')
    expect(days[1].text()).toContain('목표를 채웠어요')
    expect(days[2].attributes('aria-current')).toBe('date')
    expect(days[2].text()).toBe('수')
  })

  it('UX18 AC8 달력을 못 불러와도 연속 기록은 보인다', async () => {
    learningApi.fetchLearningCalendar.mockRejectedValue(new Error('끊김'))
    const wrapper = await mountCard()
    expect(wrapper.find('[data-role="week"]').exists()).toBe(false)
    expect(wrapper.get('[data-field="streak"]').text()).toBe('연속 2일')
  })
})
