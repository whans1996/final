import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import CodeQaPanel from '@/components/analysis/CodeQaPanel.vue'
import * as analysesApi from '@/api/analyses'
import { fetchAiUsage } from '@/api/aiUsage'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')
vi.mock('@/api/aiUsage', () => ({ fetchAiUsage: vi.fn() }))

function usage(remaining = 18) {
  return {
    date: '2026-12-10',
    resetsAt: '2026-12-11T00:00:00+09:00',
    aiAvailable: true,
    items: [{ kind: 'QA', limit: 20, used: 20 - remaining, remaining }],
  }
}

const answered = {
  id: 77,
  question: '주문 저장은 어디서 트랜잭션을 거나요?',
  answer: 'OrderService.save의 @Transactional이 묶습니다 [1].',
  found: true,
  citations: [{ fileId: 4120, path: 'src/order/OrderService.java', startLine: 41, endLine: 55 }],
  presetKey: null,
  createdAt: '2026-12-10T14:03:11',
}

const notFound = {
  id: 78,
  question: '배포는 어떻게 하나요?',
  answer: '이 분석의 코드에서 근거를 찾지 못했어요. 질문을 파일·함수 이름으로 좁혀 보세요.',
  found: false,
  citations: [],
  presetKey: null,
  createdAt: '2026-12-10T14:05:00',
}

async function mountPanel(props = {}) {
  const wrapper = mount(CodeQaPanel, { props: { analysisId: 42, mine: true, ...props } })
  await flushPromises()
  return wrapper
}

async function type(wrapper, text) {
  await wrapper.find('textarea[name="question"]').setValue(text)
}

describe('CodeQaPanel (WP-11 AC30~AC32)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    fetchAiUsage.mockResolvedValue(usage())
    analysesApi.fetchQuestions.mockResolvedValue({ items: [notFound], page: 1, size: 20, total: 1 })
  })

  it('AC30 질문을 보내면 답이 위에 쌓이고 출처를 누르면 파일·줄로 알린다', async () => {
    analysesApi.askQuestion.mockResolvedValue(answered)
    const wrapper = await mountPanel()

    await type(wrapper, '  주문 저장은 어디서 트랜잭션을 거나요? ')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(analysesApi.askQuestion).toHaveBeenCalledWith(42, {
      question: '주문 저장은 어디서 트랜잭션을 거나요?',
      presetKey: null,
    })
    const questions = wrapper.findAll('[data-question]')
    expect(questions.map((q) => q.attributes('data-question'))).toEqual(['77', '78'])
    const citation = wrapper.find('[data-action="open-citation"]')
    expect(citation.text()).toContain('L41-L55')
    await citation.trigger('click')
    expect(wrapper.emitted('select-file')).toEqual([[4120, '41-55']])
    expect(wrapper.find('textarea').element.value).toBe('')
  })

  it('AC30 found false는 회색 안내, 남은 횟수와 주인이 아니면 선정 파일 안내를 보인다', async () => {
    const wrapper = await mountPanel({ mine: false })

    const answer = wrapper.find('[data-question="78"] [data-found]')
    expect(answer.attributes('data-found')).toBe('false')
    expect(answer.classes()).toContain('text-text-muted')
    expect(wrapper.find('[data-remaining="QA"]').text()).toContain('오늘 남은 질문 18/20회')
    expect(wrapper.find('[data-message="selected-only"]').text()).toBe(
      '공개된 선정 파일 안에서만 답해요.',
    )
    const mineWrapper = await mountPanel({ mine: true })
    expect(mineWrapper.find('[data-message="selected-only"]').exists()).toBe(false)
  })

  it('AC30 보내는 동안 버튼은 "답을 찾는 중…"이고 다시 누를 수 없다', async () => {
    let resolve
    analysesApi.askQuestion.mockReturnValue(new Promise((r) => (resolve = r)))
    const wrapper = await mountPanel()
    await type(wrapper, '질문')

    await wrapper.find('form').trigger('submit')
    await flushPromises()
    const button = wrapper.find('[data-action="ask-question"]')
    expect(button.text()).toContain('답을 찾는 중…')
    await wrapper.find('form').trigger('submit')
    expect(analysesApi.askQuestion).toHaveBeenCalledTimes(1)

    resolve(answered)
    await flushPromises()
    expect(wrapper.find('[data-action="ask-question"]').text()).toContain('보내기')
  })

  it('AC30 429·502는 입력창 아래에 안내하고 빈 질문은 보내지 않는다', async () => {
    const wrapper = await mountPanel()
    await wrapper.find('form').trigger('submit')
    expect(analysesApi.askQuestion).not.toHaveBeenCalled()

    analysesApi.askQuestion.mockRejectedValueOnce(
      apiError(502, { code: 'QA_502', message: '답을 만들지 못했어요. 횟수는 차감되지 않았어요' }),
    )
    await type(wrapper, '질문')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[data-error="ask"]').text()).toContain('횟수는 차감되지 않았어요')
    expect(wrapper.find('textarea').element.value).toBe('질문')

    analysesApi.askQuestion.mockRejectedValueOnce(
      apiError(429, { code: 'QA_429', message: '오늘 코드 질문 횟수(20회)를 모두 썼습니다' }),
    )
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[data-error="ask"]').text()).toContain('모두 썼어요')
  })

  it('AC30 응답 없이 끊기면(시간 초과·연결) 늦어진다고 알리고 목록과 남은 횟수를 다시 불러온다', async () => {
    const wrapper = await mountPanel()
    expect(analysesApi.fetchQuestions).toHaveBeenCalledTimes(1)
    analysesApi.askQuestion.mockRejectedValueOnce(
      Object.assign(new Error('timeout of 180000ms exceeded'), { code: 'ECONNABORTED' }),
    )

    await type(wrapper, '질문')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[data-error="ask"]').text()).toContain('답이 늦어지고 있어요')
    expect(analysesApi.fetchQuestions).toHaveBeenCalledTimes(2)
    expect(wrapper.find('textarea').element.value).toBe('질문')
  })

  it('AC31 미리 정한 질문 버튼은 입력창만 채우고 보낼 때 presetKey가 간다', async () => {
    analysesApi.askQuestion.mockResolvedValue({ ...answered, presetKey: 'storage' })
    const wrapper = await mountPanel()

    const presets = wrapper.findAll('[data-preset]')
    expect(presets.map((p) => p.text())).toEqual([
      '이 프로젝트는 어디서 시작하나요?',
      '데이터는 어디에 저장되나요?',
      '오류는 어떻게 처리하나요?',
    ])
    await wrapper.find('[data-preset="storage"]').trigger('click')
    expect(wrapper.find('textarea').element.value).toBe('데이터는 어디에 저장되나요?')
    expect(analysesApi.askQuestion).not.toHaveBeenCalled()

    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(analysesApi.askQuestion).toHaveBeenCalledWith(42, {
      question: '데이터는 어디에 저장되나요?',
      presetKey: 'storage',
    })
  })

  it('AC32 붙인 파일·줄 범위를 칩으로 보이고 보낼 때 함께 보내며 ✕로 뺀다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue({
      id: 4120,
      path: 'src/order/OrderService.java',
    })
    analysesApi.askQuestion.mockResolvedValue(answered)
    const wrapper = await mountPanel({ attach: { fileId: 4120, startLine: 12, endLine: 30 } })

    expect(wrapper.find('[data-attach]').text()).toContain('src/order/OrderService.java:L12-L30')
    await type(wrapper, '이 부분은 왜 이렇게 했나요?')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(analysesApi.askQuestion).toHaveBeenCalledWith(42, {
      question: '이 부분은 왜 이렇게 했나요?',
      presetKey: null,
      fileId: 4120,
      startLine: 12,
      endLine: 30,
    })

    await wrapper.find('[data-action="clear-attach"]').trigger('click')
    expect(wrapper.emitted('clear-attach')).toHaveLength(1)
  })

  it('AC29 목록을 못 불러오면 다시 시도할 수 있다', async () => {
    analysesApi.fetchQuestions.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    const wrapper = await mountPanel()
    expect(wrapper.text()).toContain('서버 오류')
  })
})
