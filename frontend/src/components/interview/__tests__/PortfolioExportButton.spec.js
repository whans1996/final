import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import PortfolioExportButton from '@/components/interview/PortfolioExportButton.vue'
import * as pitchesApi from '@/api/pitches'
import * as pitchFormat from '@/utils/pitchFormat'
import { apiError, deferred } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/pitches')
vi.mock('@/utils/pitchFormat')

describe('PortfolioExportButton (I-2 AC16)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC16 소개 자료가 DONE이 아니면 비활성이고 안내를 보인다', () => {
    const wrapper = mount(PortfolioExportButton, { props: { analysisId: 42, ready: false } })

    expect(wrapper.find('[data-action="export"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-message="export-not-ready"]').text()).toBe(
      '소개 자료를 먼저 만들어 주세요.',
    )
  })

  it('AC16 누르면 받는 동안 비활성이고 서버 파일 이름으로 저장한다', async () => {
    const pending = deferred()
    pitchesApi.downloadPortfolio.mockReturnValue(pending.promise)
    const wrapper = mount(PortfolioExportButton, { props: { analysisId: 42, ready: true } })

    await wrapper.find('[data-action="export"]').trigger('click')
    expect(wrapper.find('[data-action="export"]').attributes('disabled')).toBeDefined()
    const blob = new Blob(['# todo'])
    pending.resolve({ blob, filename: 'todo-app-v3.md' })
    await flushPromises()

    expect(pitchesApi.downloadPortfolio).toHaveBeenCalledWith(42)
    expect(pitchFormat.saveBlob).toHaveBeenCalledWith(blob, 'todo-app-v3.md')
    expect(wrapper.find('[data-action="export"]').attributes('disabled')).toBeUndefined()
  })

  it('AC16 실패하면 서버 문구를 버튼 아래에 보인다', async () => {
    pitchesApi.downloadPortfolio.mockRejectedValue(
      apiError(409, { code: 'PITCH_001', message: '소개 자료를 먼저 만들어 주세요.' }),
    )
    const wrapper = mount(PortfolioExportButton, { props: { analysisId: 42, ready: true } })

    await wrapper.find('[data-action="export"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="export"]').text()).toBe('소개 자료를 먼저 만들어 주세요.')
    expect(pitchFormat.saveBlob).not.toHaveBeenCalled()
  })
})
