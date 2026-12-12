import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import AnalysisConceptRerun from '@/components/analysis/AnalysisConceptRerun.vue'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')

function mountRerun(props = {}) {
  return mount(AnalysisConceptRerun, { props: { analysisId: 42, ...props } })
}

describe('AnalysisConceptRerun (WP-5 AC35·AC36)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('WP5_AC36 FAILED면 "개념 추출에 실패했어요 · 다시 뽑기 (남은 n회)", EMPTY면 "개념을 찾지 못했어요"', () => {
    const failed = mountRerun({ conceptStatus: 'FAILED', rerunsLeft: 2 })
    const empty = mountRerun({ conceptStatus: 'EMPTY', rerunsLeft: 1 })

    expect(failed.get('[data-message="concept-status"]').text()).toBe('개념 추출에 실패했어요')
    expect(failed.get('[data-action="rerun-concepts"]').text()).toBe('다시 뽑기 (남은 2회)')
    expect(empty.get('[data-message="concept-status"]').text()).toBe('개념을 찾지 못했어요')
    expect(empty.get('[data-action="rerun-concepts"]').text()).toBe('다시 뽑기 (남은 1회)')
  })

  it('WP5_AC36 null·READY이고 실패 파일이 없으면 아무것도 없다, 남은 0회면 버튼을 끈다', () => {
    expect(mountRerun({ conceptStatus: null }).html()).not.toContain('result-issues')
    expect(mountRerun({ conceptStatus: 'READY' }).html()).not.toContain('result-issues')
    const none = mountRerun({ conceptStatus: 'FAILED', rerunsLeft: 0 })
    expect(none.get('[data-action="rerun-concepts"]').attributes('disabled')).toBeDefined()
  })

  it('WP5_AC35 다시 뽑기를 누르면 요청하고 RUNNING을 알린 뒤, 3초마다 분석을 다시 불러 끝나면 결과를 알린다', async () => {
    analysesApi.rerunConcepts.mockResolvedValue({ conceptStatus: 'RUNNING', conceptRerunsLeft: 1 })
    const wrapper = mountRerun({ conceptStatus: 'FAILED', rerunsLeft: 2 })

    await wrapper.get('[data-action="rerun-concepts"]').trigger('click')
    await flushPromises()
    expect(analysesApi.rerunConcepts).toHaveBeenCalledWith(42)
    expect(wrapper.emitted('updated')).toEqual([
      [{ conceptStatus: 'RUNNING', conceptRerunsLeft: 1 }],
    ])

    await wrapper.setProps({ conceptStatus: 'RUNNING', rerunsLeft: 1 })
    expect(wrapper.get('[data-message="concept-running"]').text()).toBe('개념을 다시 뽑는 중이에요')
    analysesApi.fetchAnalysis.mockResolvedValueOnce({ conceptStatus: 'RUNNING' })
    await vi.advanceTimersByTimeAsync(3000)
    expect(wrapper.emitted('updated')).toHaveLength(1)

    analysesApi.fetchAnalysis.mockResolvedValue({ conceptStatus: 'READY', conceptRerunsLeft: 1 })
    await vi.advanceTimersByTimeAsync(3000)
    expect(wrapper.emitted('updated')[1]).toEqual([
      { conceptStatus: 'READY', conceptRerunsLeft: 1 },
    ])
    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(2)
  })

  it('WP5_AC35 거절되면 서버 메시지를 보인다', async () => {
    analysesApi.rerunConcepts.mockRejectedValue(
      apiError(409, { code: 'ANALYSIS_030', message: '지금은 개념을 다시 뽑을 수 없습니다.' }),
    )
    const wrapper = mountRerun({ conceptStatus: 'EMPTY', rerunsLeft: 2 })

    await wrapper.get('[data-action="rerun-concepts"]').trigger('click')
    await flushPromises()

    expect(wrapper.get('[data-error="rerun-concepts"]').text()).toBe(
      '지금은 개념을 다시 뽑을 수 없습니다.',
    )
  })

  it('WP5_AC35 다른 화면에서 이미 바뀌어 409 ANALYSIS_030이면 분석을 다시 불러 지금 상태를 알린다', async () => {
    analysesApi.rerunConcepts.mockRejectedValue(
      apiError(409, { code: 'ANALYSIS_030', message: '지금은 개념을 다시 뽑을 수 없습니다.' }),
    )
    analysesApi.fetchAnalysis.mockResolvedValue({ conceptStatus: 'READY', conceptRerunsLeft: 1 })
    const wrapper = mountRerun({ conceptStatus: 'EMPTY', rerunsLeft: 2 })

    await wrapper.get('[data-action="rerun-concepts"]').trigger('click')
    await flushPromises()

    expect(wrapper.emitted('updated')).toEqual([[{ conceptStatus: 'READY', conceptRerunsLeft: 1 }]])
  })

  it('WP5_AC35 다른 거절(503)이면 상태를 다시 불러오지 않는다', async () => {
    analysesApi.rerunConcepts.mockRejectedValue(
      apiError(503, { code: 'LLM_001', message: '잠시 뒤 다시 시도해 주세요.' }),
    )
    const wrapper = mountRerun({ conceptStatus: 'EMPTY', rerunsLeft: 2 })

    await wrapper.get('[data-action="rerun-concepts"]').trigger('click')
    await flushPromises()

    expect(wrapper.get('[data-error="rerun-concepts"]').text()).toBe('잠시 뒤 다시 시도해 주세요.')
    expect(analysesApi.fetchAnalysis).not.toHaveBeenCalled()
    expect(wrapper.emitted('updated')).toBeUndefined()
  })

  it('WP5_AC36 설명을 만들지 못한 파일이 있으면 개수를 보이고 누르면 open-files를 낸다', async () => {
    const wrapper = mountRerun({ conceptStatus: 'READY', failedFileCount: 3 })

    const link = wrapper.get('[data-action="open-failed-files"]')
    expect(link.text()).toBe('설명을 만들지 못한 파일 3개')
    await link.trigger('click')
    expect(wrapper.emitted('open-files')).toHaveLength(1)
  })
})
