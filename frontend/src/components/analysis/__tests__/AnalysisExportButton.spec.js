import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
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
      apiError(409, { code: 'ANALYSIS_031', message: '분석이 끝난 뒤에 쓸 수 있어요.' }),
    )
    const wrapper = mount(AnalysisExportButton, { props: { analysisId: 42 } })

    await wrapper.find('[data-action="export-markdown"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="analysis-export"]').text()).toBe(
      '분석이 끝난 뒤에 쓸 수 있어요.',
    )
    expect(pitchFormat.saveBlob).not.toHaveBeenCalled()
  })
})

describe('AnalysisExportButton "Markdown 복사" (NU-3 AC36)', () => {
  const REPO = 'https://github.com/whans/todo-app'
  const MD = `# todo-app (v2)\n\n- 저장소: ${REPO} · 수준: 주니어`
  let writeText

  beforeEach(() => {
    vi.resetAllMocks()
    writeText = vi.fn().mockResolvedValue(undefined)
    vi.stubGlobal('navigator', { clipboard: { writeText } })
    analysesApi.downloadAnalysisMarkdown.mockResolvedValue({
      blob: new Blob([MD], { type: 'text/markdown' }),
      filename: 'todo-app-v2.md',
    })
  })
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  async function copyWith(props) {
    const wrapper = mount(AnalysisExportButton, { props: { analysisId: 42, ...props } })
    await wrapper.get('[data-action="copy-markdown"]').trigger('click')
    const checked = wrapper.get('input[name="include-links"]').element.checked
    await wrapper.get('[data-action="copy-markdown-confirm"]').trigger('click')
    await flushPromises()
    return { wrapper, checked }
  }

  it('AC36 공개된 저장소 주소 분석이면 링크 넣기가 켜진 채 같은 /export Markdown(지금 수준)을 그대로 복사한다', async () => {
    const { wrapper, checked } = await copyWith({
      level: 'JUNIOR',
      sourceType: 'URL',
      sourceUrl: REPO,
      isPublic: true,
    })

    expect(checked).toBe(true)
    expect(analysesApi.downloadAnalysisMarkdown).toHaveBeenCalledWith(42, { level: 'JUNIOR' })
    expect(writeText).toHaveBeenCalledWith(MD)
    expect(wrapper.get('[role="status"]').text()).toBe('복사했어요. 노션에 붙여 넣으세요')
    expect(pitchFormat.saveBlob).not.toHaveBeenCalled()
  })

  it('AC36 비공개 분석이거나 ZIP이거나 출처를 모르면 링크 넣기가 꺼진 채 저장소 주소를 빼고 복사한다', async () => {
    for (const props of [
      { sourceType: 'URL', sourceUrl: REPO, isPublic: false },
      { sourceType: 'ZIP', sourceUrl: null, isPublic: true },
      {},
    ]) {
      writeText.mockClear()
      const { checked } = await copyWith(props)
      expect(checked).toBe(false)
      expect(writeText).toHaveBeenCalledWith('# todo-app (v2)\n\n- 수준: 주니어')
    }
  })

  it('AC37 클립보드를 못 쓰면 "Markdown으로 내보내기"로 내려받으라고 안내한다', async () => {
    vi.stubGlobal('navigator', {})
    const { wrapper } = await copyWith({})

    expect(wrapper.get('[data-error="copy-markdown"]').text()).toContain('Markdown으로 내보내기')
  })
})
