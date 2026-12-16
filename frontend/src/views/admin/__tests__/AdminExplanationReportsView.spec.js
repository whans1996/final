import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import * as api from '@/api/adminExplanationReports'
import { apiError, mountAt } from '@/views/__tests__/viewTestUtils'
import AdminExplanationReportsView from '@/views/admin/AdminExplanationReportsView.vue'

vi.mock('@/api/adminExplanationReports')

const reports = (code = 0, hard = 0, level = 0) => ({
  CODE_MISMATCH: code,
  HARD_TO_UNDERSTAND: hard,
  LEVEL_MISMATCH: level,
})

function stats({ days = 30, levels, switches = [] } = {}) {
  return {
    days,
    levels: levels ?? [
      { level: 'BEGINNER', explanationSets: 4, reports: reports(1, 2, 3), levelMismatchRate: 0.5 },
      { level: 'JUNIOR', explanationSets: 10, reports: reports(0, 1, 0), levelMismatchRate: 0 },
      { level: 'SENIOR', explanationSets: 0, reports: reports(), levelMismatchRate: 0 },
    ],
    switches,
  }
}

// NU-1h AC-H3: 신고 3종 탭 머리(ReportTabs)가 RouterLink라 라우터를 붙여 띄운다
async function mountView() {
  const { wrapper } = await mountAt(AdminExplanationReportsView, '/admin/explanation-reports')
  await flushPromises()
  return wrapper
}

describe('AdminExplanationReportsView (WP-6 F4 AC26)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC26 수준별 묶음 수·이유별 신고·수준 안 맞음 비율과 전환 방향 표를 보인다', async () => {
    api.fetchExplanationReportStats.mockResolvedValue(
      stats({ switches: [{ from: 'JUNIOR', to: 'BEGINNER', count: 3 }] }),
    )
    const wrapper = await mountView()

    expect(api.fetchExplanationReportStats).toHaveBeenCalledWith(30, expect.anything())
    const beginner = wrapper.find('[data-level="BEGINNER"]')
    expect(beginner.findAll('th, td').map((c) => c.text())).toEqual([
      '입문',
      '4',
      '1',
      '2',
      '3',
      '50%',
    ])
    expect(wrapper.find('[data-state="no-reports"]').exists()).toBe(false)
    const row = wrapper.find('[data-switch]')
    expect(row.findAll('td').map((c) => c.text())).toEqual(['주니어', '입문', '3'])
  })

  it('AC26 기간 7·30·90일을 고르면 그 기간으로 다시 읽는다', async () => {
    api.fetchExplanationReportStats.mockResolvedValue(stats())
    const wrapper = await mountView()
    expect(wrapper.find('[data-days="30"]').attributes('aria-pressed')).toBe('true')

    api.fetchExplanationReportStats.mockResolvedValue(stats({ days: 7 }))
    await wrapper.find('[data-days="7"]').trigger('click')
    await flushPromises()

    expect(api.fetchExplanationReportStats).toHaveBeenLastCalledWith(7, expect.anything())
    expect(wrapper.find('[data-days="7"]').attributes('aria-pressed')).toBe('true')
    expect(wrapper.findAll('[data-days]').map((b) => b.text())).toEqual(['7일', '30일', '90일'])
  })

  it('AC26 신고가 하나도 없으면 아직 신고가 없어요를 보인다', async () => {
    api.fetchExplanationReportStats.mockResolvedValue(
      stats({
        levels: ['BEGINNER', 'JUNIOR', 'SENIOR'].map((level) => ({
          level,
          explanationSets: 2,
          reports: reports(),
          levelMismatchRate: 0,
        })),
      }),
    )
    const wrapper = await mountView()

    expect(wrapper.find('[data-state="no-reports"]').text()).toBe('아직 신고가 없어요')
    expect(wrapper.text()).toContain('이 기간에 만든 수준 전환이 없어요')
  })

  it('AC26 불러오지 못하면 서버 메시지를 보인다', async () => {
    api.fetchExplanationReportStats.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '잠시 후 다시 시도해 주세요' }),
    )
    const wrapper = await mountView()

    expect(wrapper.text()).toContain('잠시 후 다시 시도해 주세요')
  })
})
