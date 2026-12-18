import { describe, expect, it, vi, beforeEach } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import LearningHeatmap from '../LearningHeatmap.vue'
import { fetchLearningHeatmap } from '@/api/learning'

vi.mock('@/api/learning', () => ({ fetchLearningHeatmap: vi.fn() }))

describe('LearningHeatmap (AU-1 AC50)', () => {
  beforeEach(() => vi.mocked(fetchLearningHeatmap).mockReset())

  it('AU1 AC50 12주를 요청해 주(열)×요일 칸을 그리고 하루 수를 진하기 단계로 보인다', async () => {
    vi.mocked(fetchLearningHeatmap).mockResolvedValue({
      from: '2026-09-28',
      to: '2026-12-17',
      days: [
        { date: '2026-12-14', quiz: 1, review: 1 },
        { date: '2026-12-15', quiz: 3, review: 1 },
        { date: '2026-12-17', quiz: 5, review: 2 },
      ],
    })
    const wrapper = mount(LearningHeatmap)
    await flushPromises()

    expect(fetchLearningHeatmap).toHaveBeenCalledWith(12)
    const weeks = wrapper.findAll('[data-week]')
    expect(weeks).toHaveLength(12)
    // 마지막 주 12-14(월)~: 오늘(수, 12-17) 뒤 칸은 날짜가 없다
    const last = weeks[11].findAll('span')
    expect(last.map((c) => c.attributes('data-date') ?? null)).toEqual([
      '2026-12-14',
      '2026-12-15',
      '2026-12-16',
      '2026-12-17',
      null,
      null,
      null,
    ])
    expect(last[0].classes()).toContain('bg-primary/25')
    expect(last[1].classes()).toContain('bg-primary/60')
    expect(last[2].classes()).toContain('bg-surface-2')
    expect(last[3].classes()).toContain('bg-primary')
    expect(last[3].attributes('title')).toBe('12월 17일 퀴즈 5 · 복습 2')
    expect(wrapper.get('[data-role="heatmap-summary"]').text()).toBe(
      '최근 12주 동안 3일 공부했어요 · 퀴즈 9개 · 복습 4개',
    )
    expect(wrapper.get('[data-role="heatmap-legend"]').text()).toContain('6 이상')
  })

  it('AU1 AC50 실패하면 메시지와 다시 시도를 보인다', async () => {
    vi.mocked(fetchLearningHeatmap)
      .mockRejectedValueOnce({ response: { data: { message: '잠시 뒤 다시 시도하세요' } } })
      .mockResolvedValueOnce({ from: '2026-12-14', to: '2026-12-14', days: [] })
    const wrapper = mount(LearningHeatmap)
    await flushPromises()
    expect(wrapper.text()).toContain('잠시 뒤 다시 시도하세요')

    await wrapper.get('[data-action="retry-heatmap"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-role="heatmap-summary"]').text()).toContain('0일')
  })
})
