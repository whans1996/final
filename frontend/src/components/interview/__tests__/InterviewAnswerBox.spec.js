import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import InterviewAnswerBox from '@/components/interview/InterviewAnswerBox.vue'
import VoiceAnswerRecorder from '@/components/interview/voice/VoiceAnswerRecorder.vue'
import * as interviewsApi from '@/api/interviews'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { answer, feedback, pendingAnswer, question } from './fixtures'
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

async function routerAt(path) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/concepts/:id', name: 'concept-detail', component: { template: '<div />' } }],
  })
  await router.push(path)
  await router.isReady()
  return router
}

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

// UC-5 P1: 초안이 sessionStorage에 남으므로 테스트끼리 섞이지 않게 비운다
afterEach(() => sessionStorage.clear())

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

    await wrapper.find('[data-input="answer"]').setValue('컨트롤러가 받고 서비스가 처리해요.')
    await wrapper.find('[data-action="send"]').trigger('click')
    await flushPromises()

    // WP-9 AC42: 꼬리 답·타이머 값을 함께 보낸다 (안 쓰면 null)
    expect(interviewsApi.submitAnswer).toHaveBeenCalledWith(
      301,
      '컨트롤러가 받고 서비스가 처리해요.',
      { followUpOf: null, elapsedSeconds: null },
    )
    expect(wrapper.find('[data-input="answer"]').element.value).toBe('')
    expect(wrapper.find('[data-latest]').attributes('data-status')).toBe('PENDING')
    expect(wrapper.text()).toContain('피드백을 만드는 중이에요…')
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
      apiError(409, { code: 'INTERVIEW_001', message: '지금은 답을 보낼 수 없어요.' }),
    )
    const wrapper = await mountBox()

    await wrapper.find('[data-input="answer"]').setValue('열 글자 이상인 답입니다')
    await wrapper.find('[data-action="send"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="send"]').text()).toBe('지금은 답을 보낼 수 없어요.')
    expect(wrapper.find('[data-input="answer"]').element.value).toBe('열 글자 이상인 답입니다')
  })

  it('AC12 처음부터 PENDING 답이 있으면 조회를 시작하고 120회 넘으면 멈추고 상태 다시 확인을 보인다', async () => {
    interviewsApi.fetchAnswer.mockResolvedValue(pendingAnswer())
    const wrapper = await mountBox(question({ answers: [pendingAnswer()] }))

    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(1)
    for (let i = 0; i < 125; i += 1) await advance(3000)

    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(120)
    expect(wrapper.find('[data-message="timeout"]').text()).toBe('예상보다 오래 걸리고 있어요.')
    interviewsApi.fetchAnswer.mockResolvedValue(answer())
    await wrapper.find('[data-action="recheck"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-latest]').attributes('data-status')).toBe('DONE')
  })

  it('리뷰14 조회가 한 번 실패해도 이어서 조회하고, 5번 이어서 실패하면 멈춰 다시 시도를 보인다', async () => {
    interviewsApi.fetchAnswer
      .mockRejectedValueOnce(new Error('network'))
      .mockResolvedValueOnce(pendingAnswer({ id: 905 }))
      .mockRejectedValue(new Error('network'))
    const wrapper = await mountBox(question({ answers: [pendingAnswer({ id: 905 })] }))
    await advance(3000)
    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-error="poll"]').exists()).toBe(false)

    await advance(30_000)
    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(7)
    expect(wrapper.find('[data-error="poll"]').exists()).toBe(true)

    interviewsApi.fetchAnswer.mockResolvedValue(answer({ id: 905 }))
    await wrapper.get('[data-action="retry-poll"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-latest]').attributes('data-status')).toBe('DONE')
  })

  it('AC13 최신 답이 FAILED면 문구와 다시 시도를 보이고 누르면 PENDING이 된다', async () => {
    const failed = answer({
      status: 'FAILED',
      errorCode: 'LLM_502',
      errorMessage: 'AI 응답 형식이 올바르지 않아 피드백을 만들지 못했어요. 다시 시도해 주세요.',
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

    await input.setValue('컨트롤러가 받고 서비스가 처리해요.')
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

    await wrapper.find('[data-input="answer"]').setValue('컨트롤러가 받고 서비스가 처리해요.')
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

    await wrapper.find('[data-input="answer"]').setValue('컨트롤러가 받고 서비스가 처리해요.')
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
      '오늘 피드백 7회 남음 · 실패하거나 서버 오류면 차감하지 않아요',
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
      '오늘 피드백 1회 남음 · 실패하거나 서버 오류면 차감하지 않아요',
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

    const message = '오늘 면접 답 피드백 횟수(10회)를 모두 썼어요. 내일 다시 받을 수 있어요.'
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

describe('InterviewAnswerBox 버전·힌트·꼬리 질문·타이머 (WP-9 AC39·AC41·AC42)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    localStorage.clear()
  })

  afterEach(() => {
    vi.useRealTimers()
    localStorage.clear()
  })

  it('AC41 피드백 DONE이면 먼저 등급·힌트와 "다시 답해 보기"·"피드백 전체 보기"만 보이고, 전체 보기를 누르면 펼친다', async () => {
    const wrapper = await mountBox(
      question({
        answers: [
          answer({ feedback: feedback({ hint: '서비스가 왜 따로 있는지 떠올려 보세요.' }) }),
        ],
      }),
    )
    const box = wrapper.find('[data-latest]')
    expect(box.find('[data-grade]').exists()).toBe(true)
    expect(box.find('[data-section="hint"]').text()).toContain(
      '서비스가 왜 따로 있는지 떠올려 보세요.',
    )
    expect(box.find('[data-action="answer-again"]').exists()).toBe(true)
    expect(box.find('[data-section="points"]').exists()).toBe(false)
    expect(box.find('[data-section="advice"]').exists()).toBe(false)
    expect(box.find('[data-message="ai-may-be-wrong"]').text()).toBe(
      'AI 피드백은 틀릴 수 있어요. 근거 코드로 확인하세요.',
    )

    await box.find('[data-action="toggle-feedback"]').trigger('click')
    expect(wrapper.find('[data-latest] [data-section="points"]').exists()).toBe(true)
    expect(wrapper.find('[data-latest] [data-section="advice"]').exists()).toBe(true)
  })

  it('AC41 꼬리 질문이 있으면 "꼬리 질문에 답하기"로 같은 답 칸을 꼬리 질문과 함께 열고, 보내면 followUpOf를 보낸다', async () => {
    interviewsApi.submitAnswer.mockResolvedValue(
      pendingAnswer({
        id: 902,
        followUpOf: 901,
        followUpQuestion: '트랜잭션은 어디서 시작하나요?',
      }),
    )
    const wrapper = await mountBox(
      question({
        answers: [
          answer({ id: 901, feedback: feedback({ followUp: '트랜잭션은 어디서 시작하나요?' }) }),
        ],
      }),
    )
    await wrapper.find('[data-action="follow-up"]').trigger('click')
    expect(wrapper.find('[data-section="follow-up-question"]').text()).toContain(
      '트랜잭션은 어디서 시작하나요?',
    )
    expect(wrapper.find('label[for="interview-answer-301"]').text()).toBe('꼬리 질문에 답하기')

    await wrapper.find('[data-input="answer"]').setValue('서비스 메서드에서 시작해요.')
    await wrapper.find('[data-action="send"]').trigger('click')
    await flushPromises()
    expect(interviewsApi.submitAnswer).toHaveBeenCalledWith(301, '서비스 메서드에서 시작해요.', {
      followUpOf: 901,
      elapsedSeconds: null,
    })
    expect(wrapper.find('[data-section="follow-up-question"]').exists()).toBe(false)
    expect(wrapper.find('[data-follow-up-of]').text()).toContain('트랜잭션은 어디서 시작하나요?')
    expect(wrapper.find('[data-latest] [data-version]').text()).toBe('꼬리 답 버전 1')
  })

  it('AC41 꼬리 답의 피드백에는 "꼬리 질문에 답하기"가 없고, "다시 답해 보기"는 꼬리 질문 모드를 끈다', async () => {
    const wrapper = await mountBox(
      question({
        answers: [
          answer({
            id: 902,
            followUpOf: 901,
            followUpQuestion: '꼬리',
            feedback: feedback({ followUp: '또 꼬리' }),
          }),
          answer({ id: 901, feedback: feedback({ followUp: '꼬리' }) }),
        ],
      }),
    )
    expect(wrapper.find('[data-latest] [data-action="follow-up"]').exists()).toBe(false)
    await wrapper.find('[data-latest] [data-action="answer-again"]').trigger('click')
    expect(wrapper.find('label[for="interview-answer-301"]').text()).toBe('내 답 쓰기')
  })

  it('AC39 답마다 "버전 n"과 걸린 시간을 보이고, "버전 비교"에서 두 버전을 나란히 보며 짚은 포인트 변화를 보인다', async () => {
    const wrapper = await mountBox(
      question({
        keyPoints: ['하나', '둘', '셋'],
        answers: [
          answer({
            id: 903,
            version: 2,
            answer: '두 번째 답입니다.',
            elapsedSeconds: 95,
            feedback: feedback({ grade: 'GOOD', coveredPoints: [1, 2], missedPoints: [3] }),
          }),
          answer({
            id: 901,
            version: 1,
            answer: '첫 번째 답입니다.',
            feedback: feedback({ grade: 'WEAK', coveredPoints: [1, 3], missedPoints: [2] }),
          }),
        ],
      }),
    )
    expect(wrapper.find('[data-latest] [data-version]').text()).toBe('버전 2')
    expect(wrapper.find('[data-latest] [data-elapsed]').text()).toBe('1분 35초')

    await wrapper.find('[data-action="toggle-compare"]').trigger('click')
    const compare = wrapper.find('[data-section="compare"]')
    expect(compare.find('[data-compare-change]').text()).toBe('새로 짚음 2번 · 놓침 3번')
    const v1 = compare.find('[data-compare-version="1"]')
    const v2 = compare.find('[data-compare-version="2"]')
    expect(v1.text()).toContain('첫 번째 답입니다.')
    expect(v1.text()).toContain('핵심이 빠졌어요')
    expect(v2.text()).toContain('잘 답했어요')
    expect(v2.text()).toContain('1분 35초')

    await compare.find('[data-input="compare-left"]').setValue(903)
    expect(wrapper.find('[data-compare-same]').exists()).toBe(true)
  })

  it('AC39 피드백이 끝나지 않은 버전과 비교하면 포인트 변화 대신 기다림·실패를 알린다 (Codex 리뷰)', async () => {
    const wrapper = await mountBox(
      question({
        keyPoints: ['하나', '둘', '셋'],
        answers: [
          pendingAnswer({ id: 903, version: 2, answer: '두 번째 답입니다.' }),
          answer({
            id: 901,
            version: 1,
            answer: '첫 번째 답입니다.',
            feedback: feedback({ grade: 'WEAK', coveredPoints: [1, 3], missedPoints: [2] }),
          }),
        ],
      }),
    )
    await wrapper.find('[data-action="toggle-compare"]').trigger('click')
    const change = wrapper.find('[data-section="compare"] [data-compare-change]').text()
    expect(change).toBe('버전 2 피드백을 기다리는 중이라 포인트 변화를 아직 볼 수 없어요')
    expect(change).not.toContain('놓침')
  })

  it('AC42 타이머는 기본 끔이고, 고르면 localStorage에 남고 쓰기 시작하면 줄며 0이면 알리되 보내기를 막지 않고 걸린 초를 보낸다', async () => {
    vi.useFakeTimers({
      toFake: ['setTimeout', 'clearTimeout', 'setInterval', 'clearInterval', 'Date'],
    })
    interviewsApi.submitAnswer.mockResolvedValue(pendingAnswer({ id: 905, elapsedSeconds: 65 }))
    const wrapper = await mountBox()
    const select = wrapper.find('[data-input="timer"]')
    expect(select.element.value).toBe('0')
    await select.setValue('60')
    expect(localStorage.getItem('vibenote.interviewTimer')).toBe('60')
    expect(wrapper.find('[data-timer]').exists()).toBe(false)

    await wrapper.find('[data-input="answer"]').setValue('컨트롤러가 받고 서비스가 처리해요.')
    expect(wrapper.find('[data-timer]').text()).toBe('1:00')
    await advance(15000)
    expect(wrapper.find('[data-timer]').text()).toBe('0:45')
    await advance(50000)
    expect(wrapper.find('[data-message="time-up"]').text()).toBe('시간이 다 됐어요')
    expect(wrapper.find('[data-action="send"]').attributes('disabled')).toBeUndefined()

    await wrapper.find('[data-action="send"]').trigger('click')
    await flushPromises()
    expect(interviewsApi.submitAnswer).toHaveBeenCalledWith(
      301,
      '컨트롤러가 받고 서비스가 처리해요.',
      { followUpOf: null, elapsedSeconds: 65 },
    )
    expect(wrapper.find('[data-latest] [data-elapsed]').text()).toBe('1분 5초')
  })

  it('NU-3 AC29 타이머 선택지는 끄기·1분·2분·3분이고 기본은 끄기다', async () => {
    const wrapper = await mountBox()
    const options = wrapper.findAll('[data-input="timer"] option')
    expect(options.map((o) => o.text())).toEqual(['끄기', '1분', '2분', '3분'])
    expect(options.map((o) => o.element.value)).toEqual(['0', '60', '120', '180'])
    expect(wrapper.find('[data-input="timer"]').element.value).toBe('0')
  })

  it('NU-3 AC29 옛 저장값 60·120은 1분·2분으로 읽고, 3분을 고르면 180이 남는다', async () => {
    localStorage.setItem('vibenote.interviewTimer', '60')
    const wrapper = await mountBox()
    const select = wrapper.find('[data-input="timer"]')
    expect(select.element.value).toBe('60')
    expect(select.element.selectedOptions[0].text).toBe('1분')
    await select.setValue('180')
    expect(localStorage.getItem('vibenote.interviewTimer')).toBe('180')

    localStorage.setItem('vibenote.interviewTimer', 'abc')
    const fallback = await mountBox()
    expect(fallback.find('[data-input="timer"]').element.value).toBe('0')
  })

  it('AC42 저장된 타이머 값으로 시작한다', async () => {
    localStorage.setItem('vibenote.interviewTimer', '120')
    const wrapper = await mountBox()
    expect(wrapper.find('[data-input="timer"]').element.value).toBe('120')
  })
})

describe('InterviewAnswerBox 꼬리 답 포인트 (이슈 460)', () => {
  // NU-1g AC-T2: 표시 기호를 ○·／로 바꿨다
  it('꼬리 답은 꼬리 질문의 포인트로 ○·／을 보이고, 옛 꼬리 답은 원래 질문 포인트를 쓴다', async () => {
    const followUp = answer({
      id: 905,
      followUpOf: 901,
      followUpQuestion: '체크 예외면?',
      followUpKeyPoints: ['롤백 규칙', 'rollbackFor'],
      feedback: feedback({ coveredPoints: [2], missedPoints: [1], conceptErrors: [] }),
    })
    const wrapper = await mountBox(question({ answers: [followUp, answer({ id: 901 })] }))
    await wrapper.find('[data-latest] [data-action="toggle-feedback"]').trigger('click')

    const points = wrapper.findAll('[data-latest] [data-point]')
    expect(points.map((p) => p.text())).toEqual(['／롤백 규칙', '○rollbackFor'])

    const legacy = await mountBox(
      question({
        answers: [answer({ id: 906, followUpOf: 901, followUpKeyPoints: null }), answer()],
      }),
    )
    await legacy.find('[data-latest] [data-action="toggle-feedback"]').trigger('click')
    expect(legacy.findAll('[data-latest] [data-point]')[0].text()).toContain(
      '컨트롤러는 요청 검증만 한다',
    )
  })

  it('리뷰15 쓰던 답이 있는 채 떠나면 답이 이 탭에 남는다고 사실대로 묻는다', async () => {
    const router = await routerAt('/concepts/1')
    const wrapper = mount(InterviewAnswerBox, {
      props: { question: question() },
      global: { plugins: [router] },
      attachTo: document.body,
    })
    await flushPromises()
    await wrapper.get('[data-input="answer"]').setValue('쓰던 답')
    router.push('/concepts/2')
    await flushPromises()
    const text = document.querySelector('[role="dialog"]').textContent
    expect(text).toContain('보내지 않은 답이 있어요')
    expect(text).toContain('이 브라우저 탭에만 남아요')
    expect(text).not.toContain('작성 중인 내용이 사라져요')
    wrapper.unmount()
  })

  it('읽기 전용이면 답 쓰기·다시 시도가 없다', async () => {
    const wrapper = mount(InterviewAnswerBox, {
      props: {
        question: question({ answers: [answer({ status: 'FAILED', feedback: null })] }),
        readonly: true,
      },
    })
    await flushPromises()
    expect(wrapper.find('[data-input="answer"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="retry-answer"]').exists()).toBe(false)
  })
})

describe('InterviewAnswerBox 초안 보존·떠나기 경고 (UC-5 P1)', () => {
  it('UC-5 AC14 쓰던 답은 다시 열어도 남고, 다른 화면으로 가면 확인창을 띄운다', async () => {
    const first = await mountBox()
    await first.find('textarea').setValue('트랜잭션은 서비스에서 겁니다')
    first.unmount()

    const again = await mountBox()
    expect(again.find('textarea').element.value).toBe('트랜잭션은 서비스에서 겁니다')
    const router = again.vm.$router
    router.addRoute({ path: '/dashboard', component: { template: '<div />' } })
    router.push('/dashboard')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/concepts/1')
    expect(again.findComponent({ name: 'ConfirmDialog' }).props('open')).toBe(true)
    again.unmount()
  })

  it('UC-5 AC14 답을 지우면 저장한 초안도 지운다', async () => {
    const wrapper = await mountBox()
    await wrapper.find('textarea').setValue('초안')
    expect(
      JSON.parse(sessionStorage.getItem(`vibenote.interviewDraft.${question().id}`)).text,
    ).toBe('초안')
    await wrapper.find('textarea').setValue('')
    expect(sessionStorage.getItem(`vibenote.interviewDraft.${question().id}`)).toBeNull()
    wrapper.unmount()
  })

  it('UC-5 AC14 꼬리 질문에 답하던 초안은 다시 열어도 꼬리 질문으로 보낸다 (PR #499 Codex)', async () => {
    interviewsApi.submitAnswer.mockResolvedValue(pendingAnswer({ id: 902, followUpOf: 901 }))
    const q = question({
      answers: [
        answer({ id: 901, feedback: feedback({ followUp: '트랜잭션은 어디서 시작하나요?' }) }),
      ],
    })
    const first = await mountBox(q)
    await first.find('[data-action="follow-up"]').trigger('click')
    await first.find('[data-input="answer"]').setValue('서비스 메서드에서 시작해요.')
    first.unmount()

    const again = await mountBox(q)
    expect(again.find('[data-section="follow-up-question"]').text()).toContain(
      '트랜잭션은 어디서 시작하나요?',
    )
    await again.find('[data-action="send"]').trigger('click')
    await flushPromises()
    expect(interviewsApi.submitAnswer).toHaveBeenCalledWith(301, '서비스 메서드에서 시작해요.', {
      followUpOf: 901,
      elapsedSeconds: null,
    })
    again.unmount()
  })

  it('UC-5 AC14 읽기 전용 질문은 남은 초안이 있어도 떠날 때 묻지 않는다 (PR #499 Codex)', async () => {
    sessionStorage.setItem(
      `vibenote.interviewDraft.${question().id}`,
      JSON.stringify({ text: '남은 초안', followUp: null }),
    )
    const wrapper = mount(InterviewAnswerBox, {
      props: { question: question(), readonly: true },
      global: { plugins: [await routerAt('/concepts/1')] },
    })
    await flushPromises()
    const router = wrapper.vm.$router
    router.addRoute({ path: '/dashboard', component: { template: '<div />' } })
    await router.push('/dashboard')
    expect(router.currentRoute.value.path).toBe('/dashboard')
    wrapper.unmount()
  })
})

describe('InterviewAnswerBox 음성 답 (FR-1e AC60·AC61)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC60 AC61 받아쓴 글을 고칠 수 있는 칸에 넣고 보내면 source VOICE와 전달력을 함께 보낸다', async () => {
    interviewsApi.submitAnswer.mockResolvedValue(pendingAnswer({ id: 950 }))
    interviewsApi.fetchAnswer.mockResolvedValue(pendingAnswer({ id: 950 }))
    const wrapper = await mountBox()
    const delivery = { syllablesPerMinute: 280, longPauses: 1, fillers: 2 }

    wrapper
      .findComponent(VoiceAnswerRecorder)
      .vm.$emit('transcribed', { text: '음 컨트롤러가 받아요', durationSeconds: 12, delivery })
    await flushPromises()
    const input = wrapper.find('[data-input="answer"]')
    expect(input.element.value).toBe('음 컨트롤러가 받아요')

    await input.setValue('컨트롤러가 요청을 받아 서비스에 넘겨요')
    await wrapper.find('[data-action="send"]').trigger('click')
    await flushPromises()

    expect(interviewsApi.submitAnswer).toHaveBeenCalledWith(
      301,
      '컨트롤러가 요청을 받아 서비스에 넘겨요',
      { followUpOf: null, elapsedSeconds: null, source: 'VOICE', delivery },
    )
    wrapper.unmount()
  })

  it('UX-17 AC31 녹음 중이거나 받아쓰는 중에는 보내지 못한다 (말한 내용이 빠진 답이 나가지 않게)', async () => {
    const wrapper = await mountBox()
    await wrapper.find('[data-input="answer"]').setValue('컨트롤러가 요청을 받아 서비스에 넘겨요')
    const send = () => wrapper.find('[data-action="send"]').attributes('disabled')
    const recorder = wrapper.findComponent(VoiceAnswerRecorder)
    recorder.vm.$emit('working', true)
    await flushPromises()
    expect(send()).toBeDefined()
    recorder.vm.$emit('working', false)
    await flushPromises()
    expect(send()).toBeUndefined()
    wrapper.unmount()
  })

  it('AC60 받아쓰기를 기다리는 동안 고친 답 칸은 덮어쓰지 않고 받아쓴 글을 아래에 붙인다 (Codex 리뷰)', async () => {
    interviewsApi.submitAnswer.mockResolvedValue(pendingAnswer({ id: 953 }))
    interviewsApi.fetchAnswer.mockResolvedValue(pendingAnswer({ id: 953 }))
    const wrapper = await mountBox()
    const delivery = { syllablesPerMinute: 250, longPauses: 0, fillers: 1 }
    const recorder = wrapper.findComponent(VoiceAnswerRecorder)
    const input = wrapper.find('[data-input="answer"]')

    recorder.vm.$emit('started')
    await input.setValue('기다리는 동안 직접 쓴 답이에요')
    recorder.vm.$emit('transcribed', { text: '음 컨트롤러가 받아요', durationSeconds: 8, delivery })
    await flushPromises()

    expect(input.element.value).toBe('기다리는 동안 직접 쓴 답이에요\n음 컨트롤러가 받아요')
    expect(wrapper.find('[data-message="transcript-merged"]').text()).toContain('그대로 두고')

    await wrapper.find('[data-action="send"]').trigger('click')
    await flushPromises()
    expect(interviewsApi.submitAnswer).toHaveBeenCalledWith(
      301,
      '기다리는 동안 직접 쓴 답이에요\n음 컨트롤러가 받아요',
      { followUpOf: null, elapsedSeconds: null, source: 'VOICE', delivery },
    )
    expect(wrapper.find('[data-message="transcript-merged"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('AC60 녹음 뒤 답 칸을 고치지 않았으면 받아쓴 글로 바꾸고, 받아쓴 글이 비면 답 칸을 그대로 둔다', async () => {
    const wrapper = await mountBox()
    const recorder = wrapper.findComponent(VoiceAnswerRecorder)
    const input = wrapper.find('[data-input="answer"]')
    const delivery = { syllablesPerMinute: 200, longPauses: 0, fillers: 0 }

    await input.setValue('녹음 전에 쓴 답')
    recorder.vm.$emit('started')
    recorder.vm.$emit('transcribed', { text: '다시 말한 답이에요', durationSeconds: 4, delivery })
    await flushPromises()
    expect(input.element.value).toBe('다시 말한 답이에요')
    // UX-17 AC31: 받아쓴 글은 틀릴 수 있어 보내기 전에 늘 확인하게 한다
    expect(wrapper.get('[data-message="transcript-merged"]').text()).toContain('다르게 적힌 곳')

    recorder.vm.$emit('started')
    recorder.vm.$emit('transcribed', { text: '  ', durationSeconds: 2, delivery })
    await flushPromises()
    expect(input.element.value).toBe('다시 말한 답이에요')
    wrapper.unmount()
  })

  it('AC60 받아쓴 글을 모두 지우고 새로 쓰면 글 답으로 보낸다', async () => {
    interviewsApi.submitAnswer.mockResolvedValue(pendingAnswer({ id: 951 }))
    interviewsApi.fetchAnswer.mockResolvedValue(pendingAnswer({ id: 951 }))
    const wrapper = await mountBox()

    wrapper.findComponent(VoiceAnswerRecorder).vm.$emit('transcribed', {
      text: '받아쓴 글입니다 열 글자',
      durationSeconds: 5,
      delivery: { syllablesPerMinute: 100, longPauses: 0, fillers: 0 },
    })
    await flushPromises()
    const input = wrapper.find('[data-input="answer"]')
    await input.setValue('')
    await input.setValue('직접 쓴 답이에요 열 글자 넘게')
    await wrapper.find('[data-action="send"]').trigger('click')
    await flushPromises()

    expect(interviewsApi.submitAnswer).toHaveBeenCalledWith(301, '직접 쓴 답이에요 열 글자 넘게', {
      followUpOf: null,
      elapsedSeconds: null,
    })
    wrapper.unmount()
  })

  it('AC60 AC61 받아쓴 초안은 새로고침 뒤에도 음성 답과 전달력을 되살려 보낸다 (Codex 리뷰)', async () => {
    interviewsApi.submitAnswer.mockResolvedValue(pendingAnswer({ id: 952 }))
    interviewsApi.fetchAnswer.mockResolvedValue(pendingAnswer({ id: 952 }))
    const delivery = { syllablesPerMinute: 300, longPauses: 0, fillers: 1 }
    const first = await mountBox()
    first.findComponent(VoiceAnswerRecorder).vm.$emit('transcribed', {
      text: '받아쓴 답을 새로고침 전에 남겨요',
      durationSeconds: 8,
      delivery,
    })
    await flushPromises()
    first.unmount()

    const again = await mountBox()
    expect(again.find('[data-input="answer"]').element.value).toBe(
      '받아쓴 답을 새로고침 전에 남겨요',
    )
    await again.find('[data-action="send"]').trigger('click')
    await flushPromises()

    expect(interviewsApi.submitAnswer).toHaveBeenCalledWith(
      301,
      '받아쓴 답을 새로고침 전에 남겨요',
      {
        followUpOf: null,
        elapsedSeconds: null,
        source: 'VOICE',
        delivery,
      },
    )
    again.unmount()
  })

  it('AC54 AC56 이전 답을 펼쳐도 주장별 대조와 항목 점수를 보인다 (Codex 리뷰)', async () => {
    const rubric = {
      evidence: 3,
      why: 4,
      tradeoff: 2,
      delivery: null,
      total: 60,
      whyTip: null,
      tradeoffTip: null,
    }
    const claims = [
      { text: '컨트롤러가 받는다', verdict: 'SUPPORTED', evidence: null, reason: '맞아요' },
    ]
    const q = question({
      answers: [answer({ id: 902, version: 2 }), answer({ id: 901, version: 1, claims, rubric })],
    })
    const wrapper = await mountBox(q)

    await wrapper.find('[data-action="toggle-history"]').trigger('click')
    await wrapper
      .find('[data-history-answer="901"] [data-action="select-history"]')
      .trigger('click')

    const older = wrapper.find('[data-history-answer="901"]')
    expect(older.find('[data-section="answer-match"]').exists()).toBe(true)
    expect(older.find('[data-claim="1"]').text()).toContain('컨트롤러가 받는다')
    expect(older.find('[data-section="rubric"]').text()).toContain('60')
    wrapper.unmount()
  })

  it('AC60 AC61 #324 받아쓴 답을 보내는 중에 고친 초안은 피드백 뒤 다시 보내도 음성 답으로 보낸다 (Codex 리뷰)', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    try {
      let resolveSubmit
      interviewsApi.submitAnswer.mockReturnValueOnce(
        new Promise((resolve) => {
          resolveSubmit = resolve
        }),
      )
      interviewsApi.fetchAnswer.mockResolvedValue(answer({ id: 953 }))
      const delivery = { syllablesPerMinute: 260, longPauses: 2, fillers: 0 }
      const wrapper = await mountBox()
      wrapper.findComponent(VoiceAnswerRecorder).vm.$emit('transcribed', {
        text: '받아쓴 첫 답을 그대로 보내요',
        durationSeconds: 9,
        delivery,
      })
      await flushPromises()
      const input = wrapper.find('[data-input="answer"]')

      await wrapper.find('[data-action="send"]').trigger('click')
      await input.setValue('받아쓴 답을 보내는 사이 고쳐 둡니다')
      resolveSubmit(pendingAnswer({ id: 953 }))
      await flushPromises()
      expect(input.element.value).toBe('받아쓴 답을 보내는 사이 고쳐 둡니다')

      await advance(3000)
      expect(wrapper.find('[data-latest]').attributes('data-status')).toBe('DONE')
      interviewsApi.submitAnswer.mockResolvedValueOnce(pendingAnswer({ id: 954 }))
      await wrapper.find('[data-action="send"]').trigger('click')
      await flushPromises()

      expect(interviewsApi.submitAnswer).toHaveBeenLastCalledWith(
        301,
        '받아쓴 답을 보내는 사이 고쳐 둡니다',
        { followUpOf: null, elapsedSeconds: null, source: 'VOICE', delivery },
      )
      wrapper.unmount()
    } finally {
      vi.useRealTimers()
    }
  })
})

describe('InterviewAnswerBox 화면 점검 3·4', () => {
  beforeEach(() => sessionStorage.clear())

  it('점검3 녹음 중이면 글이 없어도 떠날 때 묻고, 녹음이 사라진다고 알린다', async () => {
    const wrapper = await mountBox()
    const router = wrapper.vm.$router
    router.addRoute({ path: '/dashboard', component: { template: '<div />' } })
    wrapper.findComponent(VoiceAnswerRecorder).vm.$emit('busy', true)
    await flushPromises()
    router.push('/dashboard')
    await flushPromises()
    const dialog = wrapper.findComponent({ name: 'ConfirmDialog' })
    expect(dialog.props('open')).toBe(true)
    expect(dialog.props('title')).toContain('녹음')
    // 같은 화면의 탭 이동도 카드가 사라지므로 묻는다
    dialog.vm.$emit('cancel')
    await flushPromises()
    router.push('/concepts/1?tab=pitch')
    await flushPromises()
    expect(router.currentRoute.value.query.tab).toBeUndefined()

    wrapper.findComponent(VoiceAnswerRecorder).vm.$emit('busy', false)
    await flushPromises()
    await router.push('/dashboard')
    expect(router.currentRoute.value.path).toBe('/dashboard')
    wrapper.unmount()
  })

  it('점검4 리허설이 남긴 저장 꼬리 질문 초안은 그 번호로 보낸다', async () => {
    const q = question({ answers: [answer({ id: 901, feedback: feedback() })] })
    sessionStorage.setItem(
      `vibenote.interviewDraft.${q.id}`,
      JSON.stringify({
        text: '통합 테스트로 확인했어요.',
        followUp: { of: 901, question: '어떻게 확인했나요?', no: 1 },
      }),
    )
    interviewsApi.submitAnswer.mockResolvedValue(pendingAnswer({ id: 902, followUpNo: 1 }))
    const wrapper = await mountBox(q)
    expect(wrapper.get('[data-section="follow-up-question"]').text()).toContain(
      '어떻게 확인했나요?',
    )
    await wrapper.get('[data-action="send"]').trigger('click')
    await flushPromises()
    expect(interviewsApi.submitAnswer).toHaveBeenLastCalledWith(q.id, '통합 테스트로 확인했어요.', {
      followUpOf: null,
      followUpNo: 1,
      elapsedSeconds: null,
    })
    wrapper.unmount()
  })

  it('UX18 AC17 답을 보내면 빈 답 칸을 접고 기다리는 문구와 내 답을 보인다, 실패하면 쓰던 글이 남는다', async () => {
    vi.mocked(interviewsApi.submitAnswer).mockRejectedValueOnce(apiError(500, { message: '오류' }))
    const wrapper = await mountBox()
    const input = wrapper.get('[data-input="answer"]')
    await input.setValue('컨트롤러가 요청을 받아 서비스에 넘겨요')
    await wrapper.get('[data-action="send"]').trigger('click')
    await flushPromises()
    expect(input.isVisible()).toBe(true)
    expect(input.element.value).toBe('컨트롤러가 요청을 받아 서비스에 넘겨요')
    expect(wrapper.emitted('sent')).toBeUndefined()

    vi.mocked(interviewsApi.submitAnswer).mockResolvedValueOnce(
      pendingAnswer({ answer: '컨트롤러가 요청을 받아 서비스에 넘겨요' }),
    )
    await wrapper.get('[data-action="send"]').trigger('click')
    await flushPromises()
    expect(wrapper.emitted('sent')).toHaveLength(1)
    expect(wrapper.emitted('composing').at(-1)).toEqual([false])
    expect(wrapper.get('[data-latest]').attributes('data-status')).toBe('PENDING')
    expect(wrapper.get('[data-latest] [role="status"]').text()).toContain('피드백을 만드는 중')
    expect(wrapper.get('[data-my-answer]').text()).toBe('컨트롤러가 요청을 받아 서비스에 넘겨요')
  })
})
