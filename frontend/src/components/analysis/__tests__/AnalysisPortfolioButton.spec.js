import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import AnalysisPortfolioButton from '@/components/analysis/AnalysisPortfolioButton.vue'
import * as analysesApi from '@/api/analyses'
import * as pitchFormat from '@/utils/pitchFormat'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')
vi.mock('@/utils/pitchFormat')

describe('AnalysisPortfolioButton (UX-7 AC90)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC90 누르면 서버가 준 파일 이름으로 포트폴리오 Markdown을 저장한다', async () => {
    const blob = new Blob(['# todo-app'], { type: 'text/markdown' })
    analysesApi.downloadAnalysisPortfolio.mockResolvedValue({
      blob,
      filename: 'todo-app-포트폴리오-v2.md',
    })
    const wrapper = mount(AnalysisPortfolioButton, { props: { analysisId: 42 } })

    await wrapper.find('[data-action="export-portfolio"]').trigger('click')
    await flushPromises()

    expect(analysesApi.downloadAnalysisPortfolio).toHaveBeenCalledWith(42)
    expect(pitchFormat.saveBlob).toHaveBeenCalledWith(blob, 'todo-app-포트폴리오-v2.md')
    expect(wrapper.find('[data-error="analysis-portfolio"]').exists()).toBe(false)
  })

  it('AC90 끝나지 않은 분석(ready=false)이면 버튼이 꺼지고 안내를 보인다', async () => {
    const wrapper = mount(AnalysisPortfolioButton, { props: { analysisId: 42, ready: false } })

    expect(wrapper.find('[data-action="export-portfolio"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-message="portfolio-not-ready"]').text()).toBe(
      '분석이 끝나면 내보낼 수 있어요.',
    )
    await wrapper.find('[data-action="export-portfolio"]').trigger('click')
    await flushPromises()
    expect(analysesApi.downloadAnalysisPortfolio).not.toHaveBeenCalled()
  })

  it('AC90 실패하면 서버 문구를 보이고 저장하지 않는다', async () => {
    analysesApi.downloadAnalysisPortfolio.mockRejectedValue(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없습니다.' }),
    )
    const wrapper = mount(AnalysisPortfolioButton, { props: { analysisId: 42 } })

    await wrapper.find('[data-action="export-portfolio"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="analysis-portfolio"]').text()).toBe(
      '분석을 찾을 수 없습니다.',
    )
    expect(pitchFormat.saveBlob).not.toHaveBeenCalled()
  })
})
