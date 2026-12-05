import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import InterviewAnswerBox from '@/components/interview/InterviewAnswerBox.vue'
import * as interviewsApi from '@/api/interviews'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { answer, pendingAnswer, question } from './fixtures'
import { createPinia, setActivePinia } from 'pinia'
import * as aiUsageApi from '@/api/aiUsage'
import { useAiUsageStore } from '@/stores/aiUsage'
import { usage } from '@/components/usage/__tests__/fixtures'

vi.mock('@/api/interviews', async (importOriginal) => {
  const actual = await importOriginal()
  return {
    ...actual,
    submitAnswer: vi.fn(),
    fetchAnswer: vi.fn(),
    retryAnswer: vi.fn(),
  }
})

async function mountBox(q = question()) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/concepts/:id', name: 'concept-detail', component: { template: '<div />' } }],
  })
  await router.push('/concepts/1')
  await router.isReady()
  const wrapper = mount(InterviewAnswerBox, {
    props: { question: q },
    global: { plugins: [router] },
  })
  await flushPromises()
  return wrapper
}

async function advance(ms) {
  await vi.advanceTimersByTimeAsync(ms)
  await flushPromises()
}

// resetAllMocks 뒤에도 기본 사용량을 돌려주게 구현을 vi.fn에 둔다 (Vitest는 reset 때 원래 구현으로 되돌린다)
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

// F-28a: 남은 AI 횟수 store가 마운트 때 사용량을 부른다
beforeEach(() => {
  setActivePinia(createPinia())
  vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
})

describe('InterviewAnswerBox (I-1b AC12·AC13)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC12 글자 수를 보이고 10자 미만·2,000자 초과면 보내기가 비활성이다', async () => {
    const wrapper = await mountBox()
    const input = wrapper.find('[data-input="answer"]')
    const send = () => wrapper.find('[data-action="send"]')

    expect(wrapper.find('[data-count]').text()).toBe('0/2000')
    expect(send().attributes('disabled')).toBeDefined()

    await input.setValue('   아홉 글자입니다   ')
    expect(wrapper.find('[data-count]').text()).toBe('8/2000')
    expect(send().attributes('disabled')).toBeDefined()

    await input.setValue('열 글자 이상인 답입니다')
    expect(send().attributes('disabled')).toBeUndefined()

    await input.setValue('가'.repeat(2001))
    expect(wrapper.find('[data-count]').text()).toBe('2001/2000')
    expect(send().attributes('disabled')).toBeDefined()
  })

  it('AC12 보내면 입력을 비우고 PENDING을 보이며 3초마다 조회해 DONE이면 멈추고 피드백을 보인다', async () => {
    interviewsApi.submitAnswer.mockResolvedValue(pendingAnswer({ id: 905 }))
    interviewsApi.fetchAnswer
      .mockResolvedValueOnce(pendingAnswer({ id: 905 }))
      .mockResolvedValue(answer({ id: 905 }))
    const wrapper = await mountBox()

    await wrapper.find('[data-input="answer"]').setValue('컨트롤러가 받고 서비스가 처리합니다.')
    await wrapper.find('[data-action="send"]').trigger('click')
    await flushPromises()

    expect(interviewsApi.submitAnswer).toHaveBeenCalledWith(
      301,
      '컨트롤러가 받고 서비스가 처리합니다.',
    )
    expect(wrapper.find('[data-input="answer"]').element.value).toBe('')
    expect(wrapper.find('[data-latest]').attributes('data-status')).toBe('PENDING')
    expect(wrapper.text()).toContain('피드백을 만드는 중입니다…')
    expect(wrapper.find('[data-action="send"]').attributes('disabled')).toBeDefined()
    expect(wrapper.emitted('change').at(-1)).toEqual([{ pending: true, count: 1 }])

    await advance(3000)
    expect(interviewsApi.fetchAnswer).toHaveBeenCalledWith(905, { signal: expect.any(AbortSignal) })
    await advance(3000)
    expect(wrapper.find('[data-latest]').attributes('data-status')).toBe('DONE')
    expect(wrapper.find('[data-feedback]').exists()).toBe(true)
    expect(wrapper.emitted('change').at(-1)).toEqual([{ pending: false, count: 1 }])

    await advance(9000)
    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(2)
  })

  it('AC12 400·409면 서버 문구를 입력란 아래에 보이고 입력을 지우지 않는다', async () => {
    interviewsApi.submitAnswer.mockRejectedValue(
      apiError(409, { code: 'INTERVIEW_001', message: '지금은 답을 보낼 수 없습니다.' }),
    )
    const wrapper = await mountBox()

    await wrapper.find('[data-input="answer"]').setValue('열 글자 이상인 답입니다')
    await wrapper.find('[data-action="send"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="send"]').text()).toBe('지금은 답을 보낼 수 없습니다.')
    expect(wrapper.find('[data-input="answer"]').element.value).toBe('열 글자 이상인 답입니다')
  })

  it('AC12 처음부터 PENDING 답이 있으면 조회를 시작하고 120회 넘으면 멈추고 상태 다시 확인을 보인다', async () => {
    interviewsApi.fetchAnswer.mockResolvedValue(pendingAnswer())
    const wrapper = await mountBox(question({ answers: [pendingAnswer()] }))

    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(1)
    for (let i = 0; i < 125; i += 1) await advance(3000)

    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(120)
    expect(wrapper.find('[data-message="timeout"]').text()).toBe('예상보다 오래 걸리고 있습니다.')
    interviewsApi.fetchAnswer.mockResolvedValue(answer())
    await wrapper.find('[data-action="recheck"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-latest]').attributes('data-status')).toBe('DONE')
  })

  it('AC13 최신 답이 FAILED면 문구와 다시 시도를 보이고 누르면 PENDING이 된다', async () => {
    const failed = answer({
      status: 'FAILED',
      errorCode: 'LLM_502',
      errorMessage: 'AI 응답 형식이 올바르지 않아 피드백을 만들지 못했습니다. 다시 시도해 주세요.',
      feedback: null,
    })
    interviewsApi.retryAnswer.mockResolvedValue(pendingAnswer())
    interviewsApi.fetchAnswer.mockResolvedValue(pendingAnswer())
    const wrapper = await mountBox(question({ answers: [failed] }))

    expect(wrapper.find('[data-error="failed"]').text()).toContain('AI 응답 형식이 올바르지 않아')
    await wrapper.find('[data-action="retry-answer"]').trigger('click')
    await flushPromises()

    expect(interviewsApi.retryAnswer).toHaveBeenCalledWith(901)
    expect(wrapper.find('[data-latest]').attributes('data-status')).toBe('PENDING')
  })

  it('AC13 이전 답이 있으면 "이전 답 n개"를 누르면 최신순으로 펼치고 답을 누르면 그 피드백을 보인다', async () => {
    const wrapper = await mountBox(
      question({
        answers: [
          answer({ id: 903 }),
          answer({ id: 902, createdAt: '2026-12-01T09:05:00+09:00' }),
          answer({ id: 901, status: 'FAILED', feedback: null, errorMessage: '실패 문구' }),
        ],
      }),
    )

    const toggle = wrapper.find('[data-action="toggle-history"]')
    expect(toggle.text()).toBe('이전 답 2개')
    expect(wrapper.find('[data-history]').exists()).toBe(false)
    await toggle.trigger('click')

    const items = wrapper.findAll('[data-history-answer]')
    expect(items.map((i) => i.attributes('data-history-answer'))).toEqual(['902', '901'])
    expect(items[0].text()).toContain('12/1 09:05')
    expect(items[0].text()).toContain('일부 빠졌어요')
    expect(items[1].text()).toContain('피드백 실패')

    await items[0].find('[data-action="select-history"]').trigger('click')
    expect(items[0].find('[data-feedback]').exists()).toBe(true)
    await items[1].find('[data-action="select-history"]').trigger('click')
    expect(wrapper.find('[data-history-answer="901"]').text()).toContain('실패 문구')
  })

  it('#324 보내는 중에 입력란을 고치면 응답 뒤에도 고친 내용을 남긴다', async () => {
    let resolveSubmit
    interviewsApi.submitAnswer.mockReturnValue(
      new Promise((resolve) => {
        resolveSubmit = resolve
      }),
    )
    interviewsApi.fetchAnswer.mockResolvedValue(pendingAnswer({ id: 905 }))
    const wrapper = await mountBox()
    const input = wrapper.find('[data-input="answer"]')

    await input.setValue('컨트롤러가 받고 서비스가 처리합니다.')
    await wrapper.find('[data-action="send"]').trigger('click')
    await input.setValue('다음에 보낼 답을 미리 고쳐 둡니다.')
    resolveSubmit(pendingAnswer({ id: 905 }))
    await flushPromises()

    expect(wrapper.find('[data-latest]').attributes('data-status')).toBe('PENDING')
    expect(input.element.value).toBe('다음에 보낼 답을 미리 고쳐 둡니다.')
  })

  it('#323 부모가 같은 질문을 다시 조회해 새 answers를 주면 답 목록에 반영한다', async () => {
    const wrapper = await mountBox(question({ answers: [answer({ id: 901 })] }))
    expect(wrapper.findAll('[data-history-answer]')).toHaveLength(0)

    await wrapper.setProps({
      question: question({
        answers: [answer({ id: 902, answer: '다른 탭에서 보낸 답입니다.' }), answer({ id: 901 })],
      }),
    })

    expect(wrapper.find('[data-my-answer]').text()).toBe('다른 탭에서 보낸 답입니다.')
    expect(wrapper.find('[data-action="toggle-history"]').text()).toBe('이전 답 1개')
    expect(wrapper.emitted('change').at(-1)).toEqual([{ pending: false, count: 2 }])
  })

  it('#323 방금 보낸 PENDING 답이 다시 조회한 목록보다 새로우면 지우지 않는다', async () => {
    interviewsApi.submitAnswer.mockResolvedValue(pendingAnswer({ id: 905 }))
    interviewsApi.fetchAnswer.mockResolvedValue(pendingAnswer({ id: 905 }))
    const wrapper = await mountBox(question({ answers: [answer({ id: 901 })] }))

    await wrapper.find('[data-input="answer"]').setValue('컨트롤러가 받고 서비스가 처리합니다.')
    await wrapper.find('[data-action="send"]').trigger('click')
    await flushPromises()
    await wrapper.setProps({ question: question({ answers: [answer({ id: 901 })] }) })

    expect(wrapper.find('[data-latest]').attributes('data-status')).toBe('PENDING')
    expect(wrapper.emitted('change').at(-1)).toEqual([{ pending: true, count: 2 }])
  })

  it('#323 다시 조회한 목록의 최신 답이 PENDING이면 조회를 다시 시작한다', async () => {
    interviewsApi.fetchAnswer.mockResolvedValue(answer({ id: 906 }))
    const wrapper = await mountBox(question({ answers: [answer({ id: 901 })] }))
    expect(interviewsApi.fetchAnswer).not.toHaveBeenCalled()

    await wrapper.setProps({
      question: question({ answers: [pendingAnswer({ id: 906 }), answer({ id: 901 })] }),
    })
    await flushPromises()

    expect(interviewsApi.fetchAnswer).toHaveBeenCalledWith(906, { signal: expect.any(AbortSignal) })
    expect(wrapper.find('[data-latest]').attributes('data-status')).toBe('DONE')
  })

  it('#323 다시 조회한 목록이 같은 PENDING 답이면 곧바로 다시 조회하지 않고 한 주기 뒤에 이어서 조회한다', async () => {
    interviewsApi.fetchAnswer.mockResolvedValue(pendingAnswer({ id: 905 }))
    const wrapper = await mountBox(question({ answers: [pendingAnswer({ id: 905 })] }))
    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(1)

    await wrapper.setProps({ question: question({ answers: [pendingAnswer({ id: 905 })] }) })
    await flushPromises()
    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(1)

    await advance(3000)
    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(2)
  })

  it('#323 조회 중에 목록이 바뀌면 늦게 온 응답이 새 최신 답을 덮지 않는다', async () => {
    let resolveFetch
    interviewsApi.fetchAnswer.mockReturnValue(
      new Promise((resolve) => {
        resolveFetch = resolve
      }),
    )
    const wrapper = await mountBox(question({ answers: [pendingAnswer({ id: 905 })] }))
    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(1)

    await wrapper.setProps({
      question: question({
        answers: [answer({ id: 910, answer: '다른 탭에서 보낸 답입니다.' }), answer({ id: 905 })],
      }),
    })
    resolveFetch(pendingAnswer({ id: 905 }))
    await flushPromises()

    expect(wrapper.find('[data-my-answer]').text()).toBe('다른 탭에서 보낸 답입니다.')
    expect(wrapper.find('[data-latest]').attributes('data-status')).toBe('DONE')
    expect(wrapper.emitted('change').at(-1)).toEqual([{ pending: false, count: 2 }])
    // 이전 답 905도 늦게 온 PENDING 응답에 덮이지 않고 완료 상태(피드백)를 그대로 보인다 (Codex P1)
    await wrapper.find('[data-action="toggle-history"]').trigger('click')
    expect(wrapper.find('[data-history-answer="905"]').text()).toContain('일부 빠졌어요')
    await advance(9000)
    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(1)
  })

  it('#323 보낸 답의 응답 전에 다시 조회가 그 답을 넣었으면 한 번만 보인다', async () => {
    let resolveSubmit
    interviewsApi.submitAnswer.mockReturnValue(
      new Promise((resolve) => {
        resolveSubmit = resolve
      }),
    )
    interviewsApi.fetchAnswer.mockResolvedValue(pendingAnswer({ id: 905 }))
    const wrapper = await mountBox(question({ answers: [answer({ id: 901 })] }))

    await wrapper.find('[data-input="answer"]').setValue('컨트롤러가 받고 서비스가 처리합니다.')
    await wrapper.find('[data-action="send"]').trigger('click')
    await wrapper.setProps({
      question: question({ answers: [pendingAnswer({ id: 905 }), answer({ id: 901 })] }),
    })
    resolveSubmit(pendingAnswer({ id: 905 }))
    await flushPromises()

    expect(wrapper.emitted('change').at(-1)).toEqual([{ pending: true, count: 2 }])
    expect(wrapper.find('[data-action="toggle-history"]').text()).toBe('이전 답 1개')
  })
})

describe('InterviewAnswerBox 남은 피드백 횟수 (F-28a AC12)', () => {
  const LONG = '컨트롤러가 요청을 받아 서비스에 넘깁니다.'

  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC12 남은 피드백 횟수를 "AI 피드백 받기" 옆에 보인다', async () => {
    const wrapper = await mountBox()
    expect(wrapper.find('[data-remaining="INTERVIEW_FEEDBACK"]').text()).toBe(
      '오늘 남은 피드백 7/10회 · 실패하거나 서버 오류면 차감하지 않아요',
    )
    wrapper.unmount()
  })

  it('AC12 0회면 안내를 보이고 보내기·다시 시도를 막지만 입력란은 쓸 수 있다', async () => {
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage({ feedback: 0 }))
    const wrapper = await mountBox(
      question({ answers: [answer({ status: 'FAILED', feedback: null, errorMessage: '실패' })] }),
    )
    await wrapper.find('[data-input="answer"]').setValue(LONG)

    expect(wrapper.find('[data-remaining="INTERVIEW_FEEDBACK"]').text()).toBe(
      '오늘 피드백 횟수를 모두 썼어요. 내일 다시 받을 수 있어요.',
    )
    expect(wrapper.find('[data-input="answer"]').attributes('disabled')).toBeUndefined()
    expect(wrapper.find('[data-action="send"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-action="retry-answer"]').attributes('disabled')).toBeDefined()
    await wrapper.find('[data-action="retry-answer"]').trigger('click')
    expect(interviewsApi.retryAnswer).not.toHaveBeenCalled()
    wrapper.unmount()
  })

  it('AC12 피드백이 FAILED로 끝나면 사용량을 다시 불러와, 실패로 돌아온 1회만큼 다시 시도를 풀어 준다 (리뷰 반영)', async () => {
    // 10번째 답을 보내 0회가 됐는데 그 피드백이 실패하면(FAILED는 세지 않음) 서버는 1회 남았다고 한다
    useAiUsageStore().usage = usage({ feedback: 0 })
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage({ feedback: 1 }))
    interviewsApi.fetchAnswer.mockResolvedValue(
      answer({ id: 905, status: 'FAILED', feedback: null, errorMessage: '실패' }),
    )
    const wrapper = await mountBox(question({ answers: [pendingAnswer({ id: 905 })] }))
    expect(wrapper.find('[data-action="send"]').attributes('disabled')).toBeDefined()

    await advance(3000)

    expect(wrapper.find('[data-remaining="INTERVIEW_FEEDBACK"]').text()).toBe(
      '오늘 남은 피드백 1/10회 · 실패하거나 서버 오류면 차감하지 않아요',
    )
    const retry = wrapper.find('[data-action="retry-answer"]')
    expect(retry.attributes('disabled')).toBeUndefined()
    expect(retry.attributes('aria-describedby')).toBe(
      wrapper.find('[data-remaining="INTERVIEW_FEEDBACK"]').attributes('id'),
    )
    wrapper.unmount()
  })

  it('AC12 질문 카드가 여러 개여도 사용량은 한 번만 부르고, 202·429 뒤 다시 부른다', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const first = await mountBox(question({ id: 301 }))
    const second = await mountBox(question({ id: 302 }))
    const calls = () => vi.mocked(aiUsageApi.fetchAiUsage).mock.calls.length
    expect(calls()).toBe(1)

    interviewsApi.submitAnswer.mockResolvedValue(pendingAnswer({ id: 905 }))
    interviewsApi.fetchAnswer.mockReturnValue(new Promise(() => {}))
    await first.find('[data-input="answer"]').setValue(LONG)
    await first.find('[data-action="send"]').trigger('click')
    await flushPromises()
    expect(calls()).toBe(2)

    const message = '오늘 면접 답 피드백 횟수(10회)를 모두 썼습니다. 내일 다시 받을 수 있어요.'
    interviewsApi.submitAnswer.mockRejectedValue(apiError(429, { code: 'INTERVIEW_002', message }))
    await second.find('[data-input="answer"]').setValue(LONG)
    await second.find('[data-action="send"]').trigger('click')
    await flushPromises()
    expect(second.find('[data-error="send"]').text()).toBe(message)
    expect(calls()).toBe(3)
    first.unmount()
    second.unmount()
  })
})
