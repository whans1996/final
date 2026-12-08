import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import FileExplainRequest from '@/components/analysis/FileExplainRequest.vue'
import * as analysesApi from '@/api/analyses'
import * as aiUsageApi from '@/api/aiUsage'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { usage } from '@/components/usage/__tests__/fixtures'

vi.mock('@/api/analyses')
vi.mock('@/api/aiUsage')

function file(partial) {
  return {
    id: 2041,
    path: 'src/util/Dates.java',
    layer: 'other',
    role: null,
    summary: null,
    whyThisWay: null,
    commonMisconception: null,
    content: 'class Dates {}',
    selected: false,
    explainStatus: null,
    ...partial,
  }
}

async function mountRequest(partial) {
  const wrapper = mount(FileExplainRequest, {
    props: { analysisId: 42, file: file(partial) },
  })
  await flushPromises()
  return wrapper
}

const button = (wrapper) => wrapper.find('[data-action="request-explanation"]')

describe('FileExplainRequest (F-28b AC12·AC13)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    setActivePinia(createPinia())
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ file: 13 }))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC12 버튼과 오늘 남은 파일 설명 횟수를 보인다', async () => {
    const wrapper = await mountRequest()

    expect(button(wrapper).text()).toBe('AI 설명 받기')
    expect(button(wrapper).attributes('disabled')).toBeUndefined()
    const note = wrapper.find('[data-remaining="FILE_EXPLANATION"]')
    expect(note.text()).toBe('오늘 남은 파일 설명 13/20회 · 실패하거나 서버 오류면 차감하지 않아요')
    expect(button(wrapper).attributes('aria-describedby')).toBe(note.attributes('id'))
  })

  it('AC12 남은 0회면 버튼을 막고 안내 문구를 보인다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ file: 0 }))
    const wrapper = await mountRequest()

    expect(button(wrapper).attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-remaining="FILE_EXPLANATION"]').text()).toBe(
      '오늘 파일 설명 횟수를 모두 썼어요. 내일 다시 받을 수 있어요.',
    )
  })

  it('AC12 다시 마운트할 때마다 사용량을 새로 불러와 실패로 돌아온 횟수를 반영한다 (Codex P2)', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ file: 0 }))
    const first = await mountRequest()
    expect(button(first).attributes('disabled')).toBeDefined()
    first.unmount()

    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ file: 1 }))
    const second = await mountRequest()
    expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(2)
    expect(button(second).attributes('disabled')).toBeUndefined()
  })

  it('AC12 사용량 조회가 실패하면 남은 횟수 줄만 비우고 버튼은 막지 않는다', async () => {
    aiUsageApi.fetchAiUsage.mockRejectedValue(apiError(500, { message: '오류' }))
    const wrapper = await mountRequest()

    expect(wrapper.find('[data-remaining="FILE_EXPLANATION"]').text()).toBe('')
    expect(button(wrapper).attributes('disabled')).toBeUndefined()
  })

  it('AC13 누르면 202 PENDING → 3초 폴링 → DONE이면 멈추고 explained로 새 파일을 알린다', async () => {
    analysesApi.requestFileExplanation.mockResolvedValue(file({ explainStatus: 'PENDING' }))
    analysesApi.fetchAnalysisFile
      .mockResolvedValueOnce(file({ explainStatus: 'PENDING' }))
      .mockResolvedValueOnce(
        file({ explainStatus: 'DONE', role: '날짜 도우미', summary: '날짜를 바꿉니다.' }),
      )
    const wrapper = await mountRequest()

    await button(wrapper).trigger('click')
    await flushPromises()
    expect(analysesApi.requestFileExplanation).toHaveBeenCalledWith(42, 2041)
    expect(wrapper.find('[data-state="pending"]').text()).toBe('AI가 이 파일을 설명하는 중이에요…')
    expect(button(wrapper).exists()).toBe(false)
    expect(analysesApi.fetchAnalysisFile).not.toHaveBeenCalled()
    expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(2) // 마운트 + 202 뒤

    await vi.advanceTimersByTimeAsync(3000)
    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledTimes(1)
    expect(wrapper.emitted('explained')).toBeUndefined()

    await vi.advanceTimersByTimeAsync(3000)
    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledTimes(2)
    expect(wrapper.emitted('explained')[0][0]).toMatchObject({
      explainStatus: 'DONE',
      summary: '날짜를 바꿉니다.',
    })
    expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(3)

    await vi.advanceTimersByTimeAsync(9000)
    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledTimes(2)
  })

  it('AC13 FAILED가 되면 실패 문구와 다시 시도를 보이고 누르면 다시 요청한다', async () => {
    analysesApi.requestFileExplanation.mockResolvedValue(file({ explainStatus: 'PENDING' }))
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ explainStatus: 'FAILED' }))
    const wrapper = await mountRequest()

    await button(wrapper).trigger('click')
    await flushPromises()
    await vi.advanceTimersByTimeAsync(3000)

    expect(wrapper.find('[data-state="failed"]').text()).toBe('설명을 만들지 못했어요.')
    expect(button(wrapper).text()).toBe('다시 시도')
    expect(wrapper.emitted('explained')[0][0].explainStatus).toBe('FAILED')

    await button(wrapper).trigger('click')
    await flushPromises()
    expect(analysesApi.requestFileExplanation).toHaveBeenCalledTimes(2)
  })

  it('AC13 처음부터 PENDING인 파일이면 바로 폴링한다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ explainStatus: 'PENDING' }))
    const wrapper = await mountRequest({ explainStatus: 'PENDING' })

    expect(wrapper.find('[data-state="pending"]').exists()).toBe(true)
    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledTimes(1)
    await vi.advanceTimersByTimeAsync(3000)
    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledTimes(2)
  })

  it('AC13 429면 서버 메시지를 보이고 사용량을 다시 불러온다', async () => {
    analysesApi.requestFileExplanation.mockRejectedValue(
      apiError(429, {
        code: 'ANALYSIS_011',
        message: '오늘 파일 설명 횟수(20회)를 모두 썼습니다. 내일 다시 받을 수 있어요.',
      }),
    )
    const wrapper = await mountRequest()

    await button(wrapper).trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-state="error"]').text()).toBe(
      '오늘 파일 설명 횟수(20회)를 모두 썼습니다. 내일 다시 받을 수 있어요.',
    )
    expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-state="pending"]').exists()).toBe(false)
  })

  it('AC13 409면 서버 메시지를 보인다', async () => {
    analysesApi.requestFileExplanation.mockRejectedValue(
      apiError(409, { code: 'ANALYSIS_010', message: '이미 설명이 있는 파일입니다.' }),
    )
    const wrapper = await mountRequest()

    await button(wrapper).trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-state="error"]').text()).toBe('이미 설명이 있는 파일입니다.')
  })

  it('AC13 확인 중 파일·분석이 지워져 404면 폴링을 멈추고 안내한다 (리뷰 반영)', async () => {
    analysesApi.fetchAnalysisFile.mockRejectedValue(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없습니다.' }),
    )
    const wrapper = await mountRequest({ explainStatus: 'PENDING' })

    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[data-state="gone"]').text()).toContain(
      '파일을 찾을 수 없어 확인을 멈췄어요.',
    )
    expect(button(wrapper).exists()).toBe(false)
    await vi.advanceTimersByTimeAsync(9000)
    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledTimes(1)
  })

  it('AC13 상태 문구는 같은 라이브 영역에서 바뀐다 (리뷰 반영, 접근성)', async () => {
    analysesApi.fetchAnalysisFile
      .mockResolvedValueOnce(file({ explainStatus: 'PENDING' }))
      .mockResolvedValue(file({ explainStatus: 'FAILED' }))
    const wrapper = await mountRequest({ explainStatus: 'PENDING' })
    const live = wrapper.find('[role="status"]')
    expect(live.text()).toBe('AI가 이 파일을 설명하는 중이에요…')

    await vi.advanceTimersByTimeAsync(3000)
    expect(wrapper.find('[role="status"]').element).toBe(live.element)
    expect(live.text()).toBe('설명을 만들지 못했어요.')
  })

  it('AC13 화면을 떠나면 폴링을 멈춘다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ explainStatus: 'PENDING' }))
    const wrapper = await mountRequest({ explainStatus: 'PENDING' })
    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledTimes(1)

    wrapper.unmount()
    await vi.advanceTimersByTimeAsync(9000)
    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledTimes(1)
  })
})

describe('FileExplainRequest AI 잠시 멈춤 (WP-2 AC24)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
  })

  it('WP5_AC36 분석에 든 파일(selected)의 설명이 없으면 "다시 설명 받기"다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage())
    const wrapper = await mountRequest({ selected: true })

    expect(button(wrapper).text()).toBe('다시 설명 받기')
  })

  it('AC24 aiAvailable=false면 버튼을 끄고 잠시 멈춤 안내를 보인다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ aiAvailable: false }))
    const wrapper = await mountRequest()

    expect(button(wrapper).attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-remaining="FILE_EXPLANATION"]').text()).toBe(
      'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
    )
  })

  it('AC24 접수가 503 LLM_001이면 사용량을 다시 불러온다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage())
    analysesApi.requestFileExplanation.mockRejectedValue(
      apiError(503, {
        code: 'LLM_001',
        message: 'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
      }),
    )
    const wrapper = await mountRequest()
    const before = aiUsageApi.fetchAiUsage.mock.calls.length

    await button(wrapper).trigger('click')
    await flushPromises()

    expect(aiUsageApi.fetchAiUsage.mock.calls.length).toBeGreaterThan(before)
  })
})
