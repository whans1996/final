import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import LearningCalendar from '@/components/dashboard/LearningCalendar.vue'
import * as learningApi from '@/api/learning'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/learning')

/** spec AC23의 예: 12/01 가입, 목표량 3, 오늘 12/09 */
function december(partial = {}) {
  const statuses = ['MET', 'FREEZE', 'MET', 'FREEZE', 'MET', 'MET', 'NONE', 'READ', 'NONE']
  const counts = [3, 0, 4, 1, 3, 3, 0, 2, 0]
  return {
    month: '2026-12',
    dailyGoal: 3,
    todayCount: 0,
    streak: 0,
    freezesLeft: 0,
    milestone: null,
    hasPrevious: false,
    days: statuses.map((status, i) => ({
      date: `2026-12-0${i + 1}`,
      count: counts[i],
      status,
    })),
    ...partial,
  }
}

const cell = (wrapper, date) => wrapper.find(`td[data-date="${date}"]`)

describe('LearningCalendar (WP-7 AC27)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date('2026-12-09T03:00:00Z')) // 서울 12/09 12:00
  })
  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC27 이번 달을 7열 표로 그리고 상태를 모양·글자와 aria-label로 보인다', async () => {
    learningApi.fetchLearningCalendar.mockResolvedValue(december())
    const wrapper = mount(LearningCalendar)
    await flushPromises()

    expect(learningApi.fetchLearningCalendar).toHaveBeenCalledWith(undefined)
    expect(wrapper.find('[data-month]').text()).toBe('2026년 12월')
    expect(wrapper.findAll('thead th').map((th) => th.text())).toEqual([
      '일',
      '월',
      '화',
      '수',
      '목',
      '금',
      '토',
    ])
    expect(wrapper.findAll('tbody tr').every((tr) => tr.findAll('td').length === 7)).toBe(true)
    expect(cell(wrapper, '2026-12-01').text()).toContain('■')
    expect(cell(wrapper, '2026-12-01').attributes('aria-label')).toBe('12월 1일 목표 채움, 3개')
    expect(cell(wrapper, '2026-12-02').text()).toContain('쉼')
    expect(cell(wrapper, '2026-12-02').attributes('aria-label')).toBe('12월 2일 쉬는 날')
    expect(cell(wrapper, '2026-12-08').text()).toContain('□')
    expect(cell(wrapper, '2026-12-08').attributes('aria-label')).toBe('12월 8일 읽기만 함, 2개')
    expect(cell(wrapper, '2026-12-07').attributes('aria-label')).toBe('12월 7일 기록 없음')
    // 오늘 뒤는 날짜만
    expect(cell(wrapper, '2026-12-20').attributes('aria-label')).toBe('12월 20일')
    expect(cell(wrapper, '2026-12-20').attributes('data-status')).toBeUndefined()
  })

  it('AC27 가입한 이번 달이면 이전·다음 달이 없다', async () => {
    learningApi.fetchLearningCalendar.mockResolvedValue(december())
    const wrapper = mount(LearningCalendar)
    await flushPromises()

    expect(wrapper.find('[data-action="prev-month"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="next-month"]').exists()).toBe(false)
  })

  it('AC27 이전 달로 가면 그 달을 부르고, 거기서 다음 달로 돌아온다', async () => {
    learningApi.fetchLearningCalendar
      .mockResolvedValueOnce(december({ hasPrevious: true }))
      .mockResolvedValueOnce({
        ...december(),
        month: '2026-11',
        days: [{ date: '2026-11-20', count: 1, status: 'NONE' }],
      })
      .mockResolvedValueOnce(december())
    const wrapper = mount(LearningCalendar)
    await flushPromises()

    await wrapper.find('[data-action="prev-month"]').trigger('click')
    await flushPromises()
    expect(learningApi.fetchLearningCalendar).toHaveBeenLastCalledWith('2026-11')
    expect(wrapper.find('[data-month]').text()).toBe('2026년 11월')
    expect(wrapper.find('[data-action="prev-month"]').exists()).toBe(false) // 11/20 가입

    await wrapper.find('[data-action="next-month"]').trigger('click')
    await flushPromises()
    expect(learningApi.fetchLearningCalendar).toHaveBeenLastCalledWith('2026-12')
  })

  it('AC27 실패하면 메시지와 다시 시도', async () => {
    learningApi.fetchLearningCalendar
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류' }))
      .mockResolvedValueOnce(december())
    const wrapper = mount(LearningCalendar)
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류')
    await wrapper.find('[data-action="retry-calendar"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('table').exists()).toBe(true)
  })
})

describe('LearningCalendar (UC-9 U19)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date('2026-12-09T03:00:00Z'))
  })
  afterEach(() => {
    vi.useRealTimers()
  })

  it('UC-9 AC16 처음 달에 기록이 하나도 없으면 안내 한 줄·오늘 복습 링크를 보이고 달력은 접어 둔다', async () => {
    const { createRouter, createMemoryHistory } = await import('vue-router')
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/', component: { template: '<div />' } },
        { path: '/review/today', name: 'today-review', component: { template: '<div />' } },
      ],
    })
    learningApi.fetchLearningCalendar.mockResolvedValue(
      december({ days: [{ date: '2026-12-01', count: 0, status: 'NONE' }] }),
    )
    const wrapper = mount(LearningCalendar, { global: { plugins: [router] } })
    await flushPromises()

    expect(wrapper.find('[data-message="calendar-empty"]').text()).toContain(
      '첫 퀴즈를 풀면 여기에 ■가 채워져요.',
    )
    expect(wrapper.find('[data-action="calendar-start"]').attributes('href')).toBe('/review/today')
    expect(wrapper.find('table').exists()).toBe(false)
    await wrapper.find('[data-action="show-calendar"]').trigger('click')
    expect(wrapper.find('table').exists()).toBe(true)
  })

  it('UC-9 AC16 기록이 있으면 달력을 그대로 보인다', async () => {
    learningApi.fetchLearningCalendar.mockResolvedValue(december())
    const wrapper = mount(LearningCalendar)
    await flushPromises()
    expect(wrapper.find('[data-message="calendar-empty"]').exists()).toBe(false)
    expect(wrapper.find('table').exists()).toBe(true)
  })
})
