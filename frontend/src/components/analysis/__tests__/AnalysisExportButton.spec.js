import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import AnalysisExportButton from '@/components/analysis/AnalysisExportButton.vue'
import * as analysesApi from '@/api/analyses'
import * as pitchFormat from '@/utils/pitchFormat'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')
vi.mock('@/utils/pitchFormat')

describe('AnalysisExportButton (WP-11 AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC15 누르면 서버가 준 파일 이름(<제목>-v<버전>.md)으로 저장한다', async () => {
    const blob = new Blob(['# todo-app (v2)'], { type: 'text/markdown' })
    analysesApi.downloadAnalysisMarkdown.mockResolvedValue({ blob, filename: 'todo-app-v2.md' })
    const wrapper = mount(AnalysisExportButton, { props: { analysisId: 42 } })

    await wrapper.find('[data-action="export-markdown"]').trigger('click')
    await flushPromises()

    expect(analysesApi.downloadAnalysisMarkdown).toHaveBeenCalledWith(42, { level: undefined })
    expect(pitchFormat.saveBlob).toHaveBeenCalledWith(blob, 'todo-app-v2.md')
  })

  it('AC15 지금 보는 수준(level)을 함께 보내 그 수준 설명으로 내보낸다 (Codex)', async () => {
    const blob = new Blob(['# todo-app'], { type: 'text/markdown' })
    analysesApi.downloadAnalysisMarkdown.mockResolvedValue({ blob, filename: 'todo-app.md' })
    const wrapper = mount(AnalysisExportButton, { props: { analysisId: 42, level: 'JUNIOR' } })

    await wrapper.find('[data-action="export-markdown"]').trigger('click')
    await flushPromises()

    expect(analysesApi.downloadAnalysisMarkdown).toHaveBeenCalledWith(42, { level: 'JUNIOR' })
  })

  it('AC15 진행 중이라 409면 서버 문구를 보이고 저장하지 않는다', async () => {
    analysesApi.downloadAnalysisMarkdown.mockRejectedValue(
      apiError(409, { code: 'ANALYSIS_031', message: '분석이 끝난 뒤에 쓸 수 있습니다.' }),
    )
    const wrapper = mount(AnalysisExportButton, { props: { analysisId: 42 } })

    await wrapper.find('[data-action="export-markdown"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="analysis-export"]').text()).toBe(
      '분석이 끝난 뒤에 쓸 수 있습니다.',
    )
    expect(pitchFormat.saveBlob).not.toHaveBeenCalled()
  })
})
