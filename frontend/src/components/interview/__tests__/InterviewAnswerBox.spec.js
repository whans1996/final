import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import InterviewAnswerBox from '@/components/interview/InterviewAnswerBox.vue'
import * as interviewsApi from '@/api/interviews'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { answer, pendingAnswer, question } from './fixtures'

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
