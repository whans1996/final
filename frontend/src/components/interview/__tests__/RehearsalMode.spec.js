import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'
import RehearsalMode from '@/components/interview/RehearsalMode.vue'
import RehearsalSummary from '@/components/interview/RehearsalSummary.vue'
import * as interviewsApi from '@/api/interviews'
import * as aiUsageApi from '@/api/aiUsage'
import { useAiUsageStore } from '@/stores/aiUsage'
import { usage } from '@/components/usage/__tests__/fixtures'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { answer, feedback, pendingAnswer, question } from './fixtures'

vi.mock('@/api/interviews', async (importOriginal) => ({
  ...(await importOriginal()),
  submitAnswer: vi.fn(),
  fetchAnswer: vi.fn(),
}))
vi.mock('@/api/aiUsage', () => ({ fetchAiUsage: vi.fn() }))

const ANSWER_TEXT = '컨트롤러가 받고 서비스가 트랜잭션을 맡아요.'

const questions = () => [
  question({ id: 301, no: 1, category: 'STRUCTURE', question: '구조 질문' }),
  question({ id: 302, no: 2, category: 'FLOW', question: '흐름 질문' }),
]

let lastRouter
async function mountRehearsal(qs = questions()) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div />' } },
      { path: '/concepts/:id', name: 'concept-detail', component: { template: '<div />' } },
    ],
  })
  await router.push('/')
  await router.isReady()
  lastRouter = router
  const wrapper = mount(RehearsalMode, {
    props: { questions: qs },
    global: { plugins: [router] },
    attachTo: document.body,
  })
  await flushPromises()
  return wrapper
}

async function advance(ms) {
  await vi.advanceTimersByTimeAsync(ms)
  await flushPromises()
}

async function answerWith(wrapper, text = ANSWER_TEXT) {
  await wrapper.get('[data-input="rehearsal-answer"]').setValue(text)
  await wrapper.get('[data-action="submit-next"]').trigger('click')
  await flushPromises()
}

describe('RehearsalMode (NU-3 AC32)', () => {
  let wrapper

  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
    localStorage.clear()
    sessionStorage.clear()
    vi.useFakeTimers({
      toFake: ['setTimeout', 'clearTimeout', 'setInterval', 'clearInterval', 'Date'],
    })
  })

  afterEach(() => {
    wrapper?.unmount()
    wrapper = null
    vi.useRealTimers()
  })

  it('AC32 질문을 한 번에 하나씩 보이고 제목으로 포커스를 옮기며, 제출하면 답 API로 보내고 피드백이 오면 그 자리에서 보인다', async () => {
    interviewsApi.submitAnswer.mockResolvedValue(pendingAnswer({ id: 901, questionId: 301 }))
    interviewsApi.fetchAnswer.mockResolvedValue(answer({ id: 901, questionId: 301 }))
    wrapper = await mountRehearsal()

    const heading = wrapper.get('[data-part="rehearsal-question"]')
    expect(heading.text()).toContain('Q1.')
    expect(heading.text()).toContain('구조 질문')
    expect(wrapper.text()).not.toContain('흐름 질문')
    expect(document.activeElement).toBe(heading.element)
    expect(wrapper.get('[data-role="progress"]').text()).toBe('1 / 2')
    // 10자 미만이면 제출할 수 없다
    await wrapper.get('[data-input="rehearsal-answer"]').setValue('짧아요')
    expect(wrapper.get('[data-action="submit-next"]').attributes('disabled')).toBeDefined()

    await advance(5000)
    await answerWith(wrapper)
    expect(interviewsApi.submitAnswer).toHaveBeenCalledWith(301, ANSWER_TEXT, {
      followUpOf: null,
      elapsedSeconds: 5,
    })
    expect(wrapper.get('[data-section="rehearsal-feedback"]').text()).toContain(
      '피드백을 만드는 중이에요',
    )

    await advance(3000)
    expect(interviewsApi.fetchAnswer).toHaveBeenCalledWith(901)
    expect(wrapper.find('[data-feedback] [data-grade="PARTIAL"]').exists()).toBe(true)

    await wrapper.get('[data-action="next"]').trigger('click')
    await flushPromises()
    const next = wrapper.get('[data-part="rehearsal-question"]')
    expect(next.text()).toContain('Q2.')
    expect(next.text()).toContain('흐름 질문')
    expect(document.activeElement).toBe(next.element)
  })

  it('AC32 답을 보내는 중에 넘어가거나 그만두면 늦게 온 응답은 그 질문 기록에만 남고 지금 화면을 바꾸지 않는다 (Codex P2)', async () => {
    let resolve
    interviewsApi.submitAnswer.mockReturnValue(new Promise((r) => (resolve = r)))
    interviewsApi.fetchAnswer.mockResolvedValue(answer({ id: 901, questionId: 301 }))
    wrapper = await mountRehearsal()

    await answerWith(wrapper)
    await wrapper.get('[data-action="skip"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-part="rehearsal-question"]').text()).toContain('Q2.')
    await wrapper.get('[data-input="rehearsal-answer"]').setValue('Q2 초안')

    resolve(pendingAnswer({ id: 901, questionId: 301 }))
    await flushPromises()
    // Q2 답 단계 그대로: 입력란·초안 유지, 피드백 칸 없음
    expect(wrapper.get('[data-part="rehearsal-question"]').text()).toContain('Q2.')
    expect(wrapper.find('[data-section="rehearsal-feedback"]').exists()).toBe(false)
    expect(wrapper.get('[data-input="rehearsal-answer"]').element.value).toBe('Q2 초안')

    // 그만하면 돌아보기, Q1 답은 기록에 남는다
    await wrapper.get('[data-action="stop-rehearsal"]').trigger('click')
    await advance(3000)
    const summary = wrapper.getComponent(RehearsalSummary)
    expect(summary.exists()).toBe(true)
    expect(interviewsApi.fetchAnswer).toHaveBeenCalledWith(901)
  })

  it('AC32 답을 보내는 동안 답 칸은 읽기 전용이라 보낸 뒤 고친 글이 응답으로 지워지지 않는다 (Codex P2)', async () => {
    let resolve
    interviewsApi.submitAnswer.mockReturnValue(new Promise((r) => (resolve = r)))
    wrapper = await mountRehearsal()

    await answerWith(wrapper)
    const box = wrapper.get('[data-input="rehearsal-answer"]')
    expect(box.attributes('readonly')).toBeDefined()

    resolve(pendingAnswer({ id: 901, questionId: 301 }))
    await flushPromises()
    expect(wrapper.find('[data-section="rehearsal-feedback"]').exists()).toBe(true)
  })

  it('AC32 그만한 뒤 늦게 온 응답이 돌아보기를 덮어쓰지 않는다 (Codex P2)', async () => {
    let resolve
    interviewsApi.submitAnswer.mockReturnValue(new Promise((r) => (resolve = r)))
    interviewsApi.fetchAnswer.mockResolvedValue(answer({ id: 901, questionId: 301 }))
    wrapper = await mountRehearsal()

    await answerWith(wrapper)
    await wrapper.get('[data-action="stop-rehearsal"]').trigger('click')
    await flushPromises()
    resolve(pendingAnswer({ id: 901, questionId: 301 }))
    await flushPromises()
    expect(wrapper.findComponent(RehearsalSummary).exists()).toBe(true)
    expect(wrapper.find('[data-section="rehearsal-feedback"]').exists()).toBe(false)
  })

  it('리뷰14 피드백이 6분을 넘기면 시간 초과와 "상태 다시 확인"을 보이고, 누르면 다시 조회한다', async () => {
    const waiting = pendingAnswer({ id: 901, questionId: 301 })
    interviewsApi.submitAnswer.mockResolvedValue(waiting)
    interviewsApi.fetchAnswer.mockResolvedValue(waiting)
    wrapper = await mountRehearsal()
    await answerWith(wrapper)
    await advance(3000 * 119)
    expect(wrapper.find('[data-message="timeout"]').exists()).toBe(false)
    await advance(3000 * 5)

    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(120)
    expect(wrapper.get('[data-message="timeout"]').text()).toContain('예상보다 오래')

    // 돌아보기로 가도 멈췄다는 표시와 다시 확인이 있다
    await wrapper.get('[data-action="stop-rehearsal"]').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('[data-message="timeout"]')).toHaveLength(1)
    interviewsApi.fetchAnswer.mockResolvedValue(answer({ id: 901, questionId: 301 }))
    await wrapper.get('[data-action="recheck"]').trigger('click')
    await flushPromises()
    expect(interviewsApi.fetchAnswer).toHaveBeenCalledTimes(121)
    expect(wrapper.find('[data-message="timeout"]').exists()).toBe(false)
    expect(wrapper.get('[data-row="301"] [data-state]').attributes('data-state')).toBe('PARTIAL')
  })

  it('AC32 쓰던 답이 있으면 다른 화면이나 같은 화면의 탭(?tab)으로 갈 때 떠나기를 묻고, 머물면 답이 남는다 (Codex P2)', async () => {
    wrapper = await mountRehearsal()
    await wrapper.get('[data-input="rehearsal-answer"]').setValue('쓰던 답')

    lastRouter.push('/?tab=pitch')
    await flushPromises()
    const dialog = document.querySelector('[role="dialog"]')
    expect(dialog?.textContent).toContain('작성 중인 내용이 사라져요')
    ;[...dialog.querySelectorAll('button')].find((b) => b.textContent.trim() === '머물기').click()
    await flushPromises()
    expect(lastRouter.currentRoute.value.query.tab).toBeUndefined()
    expect(wrapper.get('[data-input="rehearsal-answer"]').element.value).toBe('쓰던 답')
  })

  it('AC32 꼬리 질문이 있으면 "꼬리 질문 답하기"로 꼬리 답을 보내고, "넘어가기"면 다음 질문으로 간다', async () => {
    const withFollowUp = answer({
      id: 901,
      questionId: 301,
      feedback: feedback({ followUp: '체크 예외면 어떻게 되나요?' }),
    })
    interviewsApi.submitAnswer
      .mockResolvedValueOnce(withFollowUp)
      .mockResolvedValueOnce(pendingAnswer({ id: 902, questionId: 301, followUpOf: 901 }))
    interviewsApi.fetchAnswer.mockResolvedValue(
      answer({ id: 902, questionId: 301, followUpOf: 901 }),
    )
    wrapper = await mountRehearsal()

    await answerWith(wrapper)
    await wrapper.get('[data-action="answer-follow-up"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-section="rehearsal-follow-up"]').text()).toContain(
      '체크 예외면 어떻게 되나요?',
    )
    await answerWith(wrapper, '체크 예외는 기본으로 롤백하지 않아요.')
    expect(interviewsApi.submitAnswer).toHaveBeenLastCalledWith(
      301,
      '체크 예외는 기본으로 롤백하지 않아요.',
      { followUpOf: 901, elapsedSeconds: 0 },
    )
    // 꼬리 답을 보내면 바로 다음 질문
    expect(wrapper.get('[data-part="rehearsal-question"]').text()).toContain('Q2.')
  })

  it('AC32 꼬리 질문을 "넘어가기"로 건너뛸 수 있다', async () => {
    interviewsApi.submitAnswer.mockResolvedValue(
      answer({ id: 901, feedback: feedback({ followUp: '꼬리?' }) }),
    )
    wrapper = await mountRehearsal()
    await answerWith(wrapper)
    await wrapper.get('[data-action="skip-follow-up"]').trigger('click')
    await flushPromises()
    expect(interviewsApi.submitAnswer).toHaveBeenCalledTimes(1)
    expect(wrapper.get('[data-part="rehearsal-question"]').text()).toContain('Q2.')
  })

  it('AC32 "그만하기"로 언제든 끝내면 돌아보기를 보이고, 돌아보기에서 닫으면 close를 알린다', async () => {
    wrapper = await mountRehearsal()
    await wrapper.get('[data-action="stop-rehearsal"]').trigger('click')
    await flushPromises()

    const summary = wrapper.getComponent(RehearsalSummary)
    expect(summary.props('rows').map((r) => r.state)).toEqual(['NONE', 'NONE'])
    expect(wrapper.find('[data-part="rehearsal-question"]').exists()).toBe(false)
    summary.vm.$emit('close')
    expect(wrapper.emitted('close')).toHaveLength(1)
  })

  it('AC32 답하지 않고 넘어가고 마지막 질문을 끝내면 돌아보기로 간다', async () => {
    interviewsApi.submitAnswer.mockResolvedValue(answer({ id: 905, questionId: 302 }))
    wrapper = await mountRehearsal()
    await wrapper.get('[data-action="skip"]').trigger('click')
    await flushPromises()
    await advance(65000)
    await answerWith(wrapper)
    await wrapper.get('[data-action="next"]').trigger('click')
    await flushPromises()

    const rows = wrapper.getComponent(RehearsalSummary).props('rows')
    expect(rows.map((r) => [r.number, r.state, r.covered, r.missed, r.elapsedSeconds])).toEqual([
      [1, 'NONE', null, null, null],
      [2, 'PARTIAL', 1, 1, 65],
    ])
    expect(wrapper.getComponent(RehearsalSummary).props('totalSeconds')).toBe(65)
  })

  it('AC32 AC29 타이머는 저장된 선택값으로 줄고 0이 되면 알리되 제출은 막지 않는다', async () => {
    localStorage.setItem('vibenote.interviewTimer', '60')
    wrapper = await mountRehearsal()
    expect(wrapper.get('[data-input="timer"]').element.value).toBe('60')
    expect(wrapper.get('[data-timer]').text()).toBe('1:00')
    await advance(15000)
    expect(wrapper.get('[data-timer]').text()).toBe('0:45')
    await advance(50000)
    expect(wrapper.get('[data-message="time-up"]').text()).toBe('시간이 다 됐어요')
    await wrapper.get('[data-input="rehearsal-answer"]').setValue(ANSWER_TEXT)
    expect(wrapper.get('[data-action="submit-next"]').attributes('disabled')).toBeUndefined()
  })

  it('AC33 오늘 피드백 한도를 다 썼으면 답을 보내지 않고 저장만 한 뒤 다음 질문으로 가며 안내를 보인다', async () => {
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage({ feedback: 0 }))
    useAiUsageStore().usage = usage({ feedback: 0 })
    wrapper = await mountRehearsal()

    await answerWith(wrapper)
    expect(interviewsApi.submitAnswer).not.toHaveBeenCalled()
    expect(JSON.parse(sessionStorage.getItem('vibenote.interviewDraft.301'))).toEqual({
      text: ANSWER_TEXT,
      followUp: null,
    })
    expect(wrapper.get('[data-message="feedback-limit"]').text()).toBe(
      '피드백은 한도가 풀리면 받을 수 있어요',
    )
    expect(wrapper.get('[data-part="rehearsal-question"]').text()).toContain('Q2.')
  })

  it('AC33 보내다가 429 INTERVIEW_002가 오면 저장만 하고 안내를 보인다, 다른 오류는 그 자리에 알린다', async () => {
    interviewsApi.submitAnswer
      .mockRejectedValueOnce(
        apiError(409, { code: 'INTERVIEW_001', message: '진행 중인 답이 있어요' }),
      )
      .mockRejectedValueOnce(apiError(429, { code: 'INTERVIEW_002', message: '한도' }))
    wrapper = await mountRehearsal()

    await answerWith(wrapper)
    expect(wrapper.get('[data-error="submit"]').text()).toBe('진행 중인 답이 있어요')
    expect(wrapper.get('[data-part="rehearsal-question"]').text()).toContain('Q1.')

    await wrapper.get('[data-action="submit-next"]').trigger('click')
    await flushPromises()
    expect(sessionStorage.getItem('vibenote.interviewDraft.301')).not.toBeNull()
    expect(wrapper.find('[data-message="feedback-limit"]').exists()).toBe(true)
    expect(wrapper.get('[data-part="rehearsal-question"]').text()).toContain('Q2.')
  })

  it('AC33 돌아보기의 "다시 답하기"는 그 질문으로 돌아가고, 다 답하면 다시 돌아보기로 온다', async () => {
    interviewsApi.submitAnswer.mockResolvedValue(answer({ id: 901, questionId: 301 }))
    wrapper = await mountRehearsal()
    await answerWith(wrapper)
    await wrapper.get('[data-action="stop-rehearsal"]').trigger('click')
    await flushPromises()

    wrapper.getComponent(RehearsalSummary).vm.$emit('retry', 0)
    await flushPromises()
    expect(wrapper.get('[data-part="rehearsal-question"]').text()).toContain('Q1.')
    interviewsApi.submitAnswer.mockResolvedValue(
      answer({
        id: 903,
        questionId: 301,
        feedback: feedback({ grade: 'GOOD', coveredPoints: [1, 2], missedPoints: [] }),
      }),
    )
    await answerWith(wrapper)
    await wrapper.get('[data-action="next"]').trigger('click')
    await flushPromises()
    const rows = wrapper.getComponent(RehearsalSummary).props('rows')
    expect(rows[0].state).toBe('GOOD')
  })

  it('AU-1 AC45 저장한 꼬리 질문은 빠진 요소를 파고드는 것부터 물어 대화처럼 이어 가고, 돌아보기에 3요소 충족 수를 보인다', async () => {
    const followUps = [
      { question: '왜 그렇게 나눴나요?', intent: 'WHY', keyPoints: ['책임'] },
      { question: '다른 방법은요?', intent: 'ALTERNATIVE', keyPoints: ['대안'] },
      { question: '어떻게 확인했나요?', intent: 'VERIFY', keyPoints: ['테스트'] },
    ]
    const qs = [
      question({ id: 301, no: 1, category: 'STRUCTURE', question: '구조 질문', followUps }),
      question({ id: 302, no: 2, category: 'FLOW', question: '흐름 질문' }),
    ]
    const original = answer({
      id: 901,
      questionId: 301,
      feedback: feedback({
        followUp: null,
        elements: { evidence: true, alternative: true, result: false },
      }),
    })
    interviewsApi.submitAnswer
      .mockResolvedValueOnce(original)
      .mockResolvedValueOnce(
        answer({ id: 902, questionId: 301, followUpNo: 3, followUpKeyPoints: ['테스트'] }),
      )
      .mockResolvedValueOnce(
        answer({ id: 903, questionId: 301, followUpNo: 1, followUpKeyPoints: ['책임'] }),
      )
    wrapper = await mountRehearsal(qs)

    await answerWith(wrapper)
    // 결과·검증이 빠져 검증 꼬리 질문(3번)을 먼저 묻는다
    expect(wrapper.get('[data-role="next-follow-up"]').text()).toContain('어떻게 확인했나요?')
    await wrapper.get('[data-action="answer-follow-up"]').trigger('click')
    await flushPromises()
    await answerWith(wrapper, '통합 테스트로 확인했어요. 실패 경로도 넣었어요.')
    expect(interviewsApi.submitAnswer).toHaveBeenLastCalledWith(
      301,
      '통합 테스트로 확인했어요. 실패 경로도 넣었어요.',
      { followUpOf: null, followUpNo: 3, elapsedSeconds: 0 },
    )
    // 꼬리 답의 피드백을 보이고 다음 꼬리 질문으로 이어 간다
    expect(wrapper.get('[data-role="answered-follow-up"]').text()).toContain('어떻게 확인했나요?')
    expect(wrapper.get('[data-role="next-follow-up"]').text()).toContain('왜 그렇게 나눴나요?')
    await wrapper.get('[data-action="answer-follow-up"]').trigger('click')
    await flushPromises()
    await answerWith(wrapper, '책임을 나눠 바꿀 때 영향이 작아요.')
    expect(interviewsApi.submitAnswer).toHaveBeenLastCalledWith(
      301,
      '책임을 나눠 바꿀 때 영향이 작아요.',
      { followUpOf: null, followUpNo: 1, elapsedSeconds: 0 },
    )
    expect(wrapper.get('[data-role="next-follow-up"]').text()).toContain('다른 방법은요?')
    await wrapper.get('[data-action="skip-follow-up"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-part="rehearsal-question"]').text()).toContain('Q2.')

    await wrapper.get('[data-action="stop-rehearsal"]').trigger('click')
    await flushPromises()
    const rows = wrapper.getComponent(RehearsalSummary).props('rows')
    expect(rows.map((r) => r.elements)).toEqual([2, null])
  })

  it('AU-1 AC45 저장한 꼬리 질문 답이 한도에 걸리면 입력을 지우지 않고 그 자리에 머물며, 넘어가기로 나갈 수 있다 (Codex #549)', async () => {
    const followUps = [{ question: '어떻게 확인했나요?', intent: 'VERIFY', keyPoints: ['테스트'] }]
    const qs = [
      question({ id: 301, no: 1, category: 'STRUCTURE', question: '구조 질문', followUps }),
      question({ id: 302, no: 2, category: 'FLOW', question: '흐름 질문' }),
    ]
    interviewsApi.submitAnswer
      .mockResolvedValueOnce(
        answer({
          id: 901,
          questionId: 301,
          feedback: feedback({
            followUp: null,
            elements: { evidence: true, alternative: true, result: false },
          }),
        }),
      )
      .mockRejectedValueOnce(apiError(429, { code: 'INTERVIEW_002', message: '한도' }))
    wrapper = await mountRehearsal(qs)

    await answerWith(wrapper)
    await wrapper.get('[data-action="answer-follow-up"]').trigger('click')
    await flushPromises()
    const text = '통합 테스트로 확인했어요. 실패 경로도 넣었어요.'
    await answerWith(wrapper, text)

    expect(wrapper.get('[data-input="rehearsal-answer"]').element.value).toBe(text)
    expect(wrapper.get('[data-part="rehearsal-question"]').text()).toContain('Q1.')
    expect(wrapper.find('[data-message="feedback-limit"]').exists()).toBe(true)
    await wrapper.get('[data-action="skip"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-part="rehearsal-question"]').text()).toContain('Q2.')
  })
})

describe('RehearsalMode 쓰던 답 지키기 (화면 점검 4)', () => {
  let wrapper
  const stored = (id) => JSON.parse(sessionStorage.getItem(`vibenote.interviewDraft.${id}`))

  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
    localStorage.clear()
    sessionStorage.clear()
  })
  afterEach(() => wrapper?.unmount())

  it('점검4 쓰던 글이 있으면 "답하지 않고 넘어가기"·"그만하기"가 초안으로 남기고, 한도 안내는 보이지 않는다', async () => {
    wrapper = await mountRehearsal()
    await wrapper.get('[data-input="rehearsal-answer"]').setValue('짧은 메모')
    await wrapper.get('[data-action="skip"]').trigger('click')
    await flushPromises()
    expect(stored(301)).toEqual({ text: '짧은 메모', followUp: null })
    expect(wrapper.get('[data-input="rehearsal-answer"]').element.value).toBe('')
    expect(wrapper.find('[data-message="feedback-limit"]').exists()).toBe(false)

    await wrapper.get('[data-input="rehearsal-answer"]').setValue('둘째 메모')
    await wrapper.get('[data-action="stop-rehearsal"]').trigger('click')
    await flushPromises()
    expect(stored(302).text).toBe('둘째 메모')
    const summary = wrapper.getComponent(RehearsalSummary)
    expect(summary.props('rows').map((r) => r.state)).toEqual(['SAVED', 'SAVED'])
    expect(summary.props('limited')).toBe(false)
    // 글은 초안으로 남았으니 떠날 때 다시 묻지 않는다
    await lastRouter.push('/concepts/1')
    expect(lastRouter.currentRoute.value.path).toBe('/concepts/1')
  })

  it('점검4 질문 카드에 쓰던 초안이 있으면 덮어쓰지 않고 아래에 붙인다', async () => {
    sessionStorage.setItem(
      'vibenote.interviewDraft.301',
      JSON.stringify({ text: '카드에서 쓴 글', followUp: null, voice: null }),
    )
    wrapper = await mountRehearsal()
    await wrapper.get('[data-input="rehearsal-answer"]').setValue('리허설에서 쓴 글')
    await wrapper.get('[data-action="skip"]').trigger('click')
    expect(stored(301).text).toBe('카드에서 쓴 글\n\n리허설에서 쓴 글')
  })

  it('점검4 이미 답한 질문을 다시 쓰다 그만두어도 앞 답의 피드백은 돌아보기에 남는다', async () => {
    interviewsApi.submitAnswer.mockResolvedValue(answer({ id: 901, questionId: 301 }))
    wrapper = await mountRehearsal()
    await answerWith(wrapper)
    await wrapper.get('[data-action="stop-rehearsal"]').trigger('click')
    wrapper.getComponent(RehearsalSummary).vm.$emit('retry', 0)
    await flushPromises()
    await wrapper.get('[data-input="rehearsal-answer"]').setValue('다시 쓰던 글')
    await wrapper.get('[data-action="stop-rehearsal"]').trigger('click')
    await flushPromises()
    expect(wrapper.getComponent(RehearsalSummary).props('rows')[0].state).toBe('PARTIAL')
    expect(stored(301).text).toBe('다시 쓰던 글')
  })

  it('점검4 저장한 꼬리 질문에 쓰던 답도 그 꼬리 질문과 함께 남긴다', async () => {
    const followUps = [{ question: '어떻게 확인했나요?', intent: 'VERIFY', keyPoints: ['테스트'] }]
    interviewsApi.submitAnswer.mockResolvedValue(
      answer({ id: 901, questionId: 301, feedback: feedback({ followUp: null }) }),
    )
    wrapper = await mountRehearsal([
      question({ id: 301, no: 1, category: 'STRUCTURE', question: '구조 질문', followUps }),
    ])
    await answerWith(wrapper)
    await wrapper.get('[data-action="answer-follow-up"]').trigger('click')
    await wrapper.get('[data-input="rehearsal-answer"]').setValue('테스트로요')
    await wrapper.get('[data-action="stop-rehearsal"]').trigger('click')
    expect(stored(301)).toEqual({
      text: '테스트로요',
      followUp: { of: 901, question: '어떻게 확인했나요?', no: 1 },
    })
  })

  it('점검4 마지막 질문을 보내는 중에 넘어가 돌아보기로 왔으면 늦은 응답이 화면을 되돌리지 않는다', async () => {
    let resolve
    interviewsApi.submitAnswer.mockReturnValue(new Promise((r) => (resolve = r)))
    wrapper = await mountRehearsal(questions().slice(0, 1))
    await answerWith(wrapper)
    await wrapper.get('[data-action="skip"]').trigger('click')
    await flushPromises()
    expect(wrapper.findComponent(RehearsalSummary).exists()).toBe(true)
    resolve(pendingAnswer({ id: 901, questionId: 301 }))
    await flushPromises()
    expect(wrapper.findComponent(RehearsalSummary).exists()).toBe(true)
    expect(sessionStorage.getItem('vibenote.interviewDraft.301')).toBeNull()
  })

  it('점검4 보내는 중에 넘어간 답이 실패하면 초안으로 남긴다', async () => {
    let reject
    interviewsApi.submitAnswer.mockReturnValue(new Promise((_, r) => (reject = r)))
    wrapper = await mountRehearsal()
    await answerWith(wrapper)
    await wrapper.get('[data-action="skip"]').trigger('click')
    reject(apiError(500, { code: 'COMMON_500', message: '서버 오류' }))
    await flushPromises()
    expect(stored(301).text).toBe(ANSWER_TEXT)
    expect(wrapper.find('[data-message="feedback-limit"]').exists()).toBe(false)
  })
})
