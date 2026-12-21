import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import AnalysisQuizTab from '@/components/analysis/AnalysisQuizTab.vue'
import * as quizzesApi from '@/api/quizzes'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/quizzes')
vi.mock('@/api/analyses')

function quiz(partial) {
  return {
    quizId: 3,
    analysisId: 42,
    questions: [1, 2, 3, 4, 5, 6].map((n) => ({
      id: 20 + n,
      no: n,
      question: `질문 ${n}`,
      choices: ['a', 'b', 'c', 'd'],
    })),
    lastAttempt: null,
    ...partial,
  }
}

async function mountTab() {
  const wrapper = mount(AnalysisQuizTab, {
    props: { analysisId: 42 },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  await flushPromises()
  return wrapper
}

describe('AnalysisQuizTab (F-14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    // 이 묶음은 기존 "한 번에 보기"(풀이 화면 링크)를 본다. 기본 "한 문항씩"은 아래 UX-7 묶음
    localStorage.setItem('vibenote.quizMode', 'all')
    quizzesApi.fetchQuizAttempts.mockResolvedValue([])
  })

  it('AC10(L-1b) 지난 풀이가 있으면 그 퀴즈의 풀이 기록을 보이고, 없으면 부르지 않는다', async () => {
    quizzesApi.fetchQuizAttempts.mockResolvedValue([
      { attemptId: 15, score: 5, total: 6, createdAt: '2026-11-09T07:05:12+09:00' },
    ])
    quizzesApi.fetchAnalysisQuiz.mockResolvedValueOnce(quiz())
    const none = await mountTab()
    expect(none.find('[data-section="attempt-history"]').exists()).toBe(false)
    expect(quizzesApi.fetchQuizAttempts).not.toHaveBeenCalled()

    quizzesApi.fetchAnalysisQuiz.mockResolvedValueOnce(
      quiz({
        lastAttempt: { attemptId: 15, score: 5, total: 6, createdAt: '2026-11-09T07:05:12+09:00' },
      }),
    )
    const wrapper = await mountTab()
    expect(quizzesApi.fetchQuizAttempts).toHaveBeenCalledWith(3)
    const history = wrapper.find('[data-section="attempt-history"]')
    expect(history.find('[data-attempt="15"] [data-part="score"]').text()).toBe('5/6')
  })

  it('AC9 퀴즈를 1회 불러와 문항 수와 "퀴즈 풀기" 버튼을 보여 준다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())

    const wrapper = await mountTab()

    expect(quizzesApi.fetchAnalysisQuiz).toHaveBeenCalledTimes(1)
    expect(quizzesApi.fetchAnalysisQuiz).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-message="count"]').text()).toBe('객관식 6문항')
    expect(wrapper.find('[data-message="last-attempt"]').exists()).toBe(false)
    const start = wrapper.findComponent(RouterLinkStub)
    expect(start.props('to')).toBe('/analyses/42/quiz')
    expect(start.text()).toBe('퀴즈 풀기')
  })

  it('UC-2 신고 인정으로 보이는 문항이 0개면 "퀴즈 풀기" 대신 안내를 보여 준다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz({ questions: [] }))

    const wrapper = await mountTab()

    expect(wrapper.find('[data-action="start-quiz"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="no-visible"]').text()).toContain('풀 문항이 남지 않았어요')
  })

  it('AC9 지난 풀이가 있으면 점수·시각과 "다시 풀기"를 보여 준다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(
      quiz({
        lastAttempt: { attemptId: 15, score: 5, total: 6, createdAt: '2026-11-09T07:05:12+09:00' },
      }),
    )

    const wrapper = await mountTab()

    expect(wrapper.find('[data-message="last-attempt"]').text()).toBe('지난 풀이 5/6 · 11/9 07:05')
    expect(wrapper.findComponent(RouterLinkStub).text()).toBe('다시 풀기')
  })

  it('AC9 QUIZ_404면 퀴즈를 만들지 못했다고 안내한다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockRejectedValue(
      apiError(404, { code: 'QUIZ_404', message: '퀴즈를 찾을 수 없어요.' }),
    )

    const wrapper = await mountTab()

    expect(wrapper.text()).toContain('이 분석은 퀴즈를 만들지 못했어요.')
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    // UC-5 AC18: 퀴즈 풀기 링크 대신 개념 탭·오늘 복습으로 가는 행동만 둔다
    expect(wrapper.findAllComponents(RouterLinkStub).map((l) => l.props('to'))).toEqual([
      { query: { tab: 'concepts' } },
      { name: 'today-review' },
    ])
  })

  it('AC9 로딩 중 문구를 보여 주고, 그 밖의 실패는 서버 message와 다시 시도 버튼으로 재요청한다', async () => {
    let resolve
    quizzesApi.fetchAnalysisQuiz.mockReturnValueOnce(new Promise((r) => (resolve = r)))
    const wrapper = mount(AnalysisQuizTab, {
      props: { analysisId: 42 },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    expect(wrapper.text()).toContain('퀴즈를 불러오는 중…')
    resolve(quiz())
    await flushPromises()
    expect(wrapper.text()).not.toContain('퀴즈를 불러오는 중…')

    quizzesApi.fetchAnalysisQuiz.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '잠시 후 다시 시도해 주세요.' }),
    )
    const failed = await mountTab()
    expect(failed.find('[role="alert"]').text()).toBe('잠시 후 다시 시도해 주세요.')

    quizzesApi.fetchAnalysisQuiz.mockResolvedValueOnce(quiz())
    await failed.find('[data-action="retry-load"]').trigger('click')
    await flushPromises()
    expect(failed.find('[role="alert"]').exists()).toBe(false)
    expect(failed.find('[data-message="count"]').text()).toBe('객관식 6문항')
  })
})

describe('AnalysisQuizTab 퀴즈 다시 만들기 (L-1a AC10)', () => {
  const missing = () => apiError(404, { code: 'QUIZ_404', message: '퀴즈를 찾을 수 없어요.' })
  const quizStatus = (value) => ({
    analysisId: 42,
    status: 'DONE',
    progress: 100,
    errorCode: null,
    errorMessage: null,
    quizStatus: value,
  })

  async function mountWith(props) {
    const wrapper = mount(AnalysisQuizTab, {
      props: { analysisId: 42, ...props },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    await flushPromises()
    return wrapper
  }

  async function advance(ms) {
    await vi.advanceTimersByTimeAsync(ms)
    await flushPromises()
  }

  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC10 생성에 실패했고 남은 횟수가 있으면 "퀴즈 다시 만들기 (남은 n회)" 버튼을 보여 준다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockRejectedValue(missing())

    const wrapper = await mountWith({ quizStatus: 'FAILED', regenerationsLeft: 2 })

    expect(wrapper.text()).toContain('퀴즈를 만들지 못했어요.')
    expect(wrapper.find('[data-action="regenerate"]').text()).toBe('퀴즈 다시 만들기 (남은 2회)')
    // #559: 실패 이유와 할 수 있는 일을 함께 보인다
    expect(wrapper.find('[data-message="quiz-failed-reason"]').text()).toContain(
      '코드에서 근거를 확인할 수 있는 문항',
    )
  })

  it('#559 서버가 기록한 실패 이유마다 다른 안내를 보인다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockRejectedValue(missing())
    const cases = {
      LLM_UNAVAILABLE: 'AI 서비스가 응답하지 않아',
      ALL_REJECTED: '정답이 하나로 정해지지 않는 문항뿐이라',
      NO_VALID_QUESTIONS: '근거를 확인할 수 있는 문항을 만들지 못했어요',
    }
    for (const [failReason, text] of Object.entries(cases)) {
      const wrapper = await mountWith({ quizStatus: 'FAILED', regenerationsLeft: 1, failReason })
      expect(wrapper.find('[data-message="quiz-failed-reason"]').text()).toContain(text)
    }
  })

  it('AC10 남은 횟수가 0이면 버튼 없이 횟수를 다 썼다고 안내한다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockRejectedValue(missing())

    const wrapper = await mountWith({ quizStatus: 'FAILED', regenerationsLeft: 0 })

    expect(wrapper.text()).toContain('퀴즈를 만들지 못했어요.')
    expect(wrapper.text()).toContain('다시 만들기 횟수를 모두 썼어요.')
    expect(wrapper.find('[data-action="regenerate"]').exists()).toBe(false)
  })

  it('AC10 버튼을 누르면 만드는 중을 보이고 2초마다 상태를 조회해 READY면 퀴즈를 불러온다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockRejectedValueOnce(missing()).mockResolvedValue(quiz())
    quizzesApi.regenerateQuiz.mockResolvedValue({
      analysisId: 42,
      quizStatus: 'GENERATING',
      quizRegenerationsLeft: 1,
    })
    analysesApi.fetchAnalysisStatus
      .mockResolvedValueOnce(quizStatus('GENERATING'))
      .mockResolvedValue(quizStatus('READY'))

    const wrapper = await mountWith({ quizStatus: 'FAILED', regenerationsLeft: 2 })
    await wrapper.find('[data-action="regenerate"]').trigger('click')
    await flushPromises()

    expect(quizzesApi.regenerateQuiz).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-message="generating"]').text()).toBe('퀴즈를 만드는 중이에요…')
    expect(analysesApi.fetchAnalysisStatus).not.toHaveBeenCalled()

    await advance(2000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(1)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-message="generating"]').exists()).toBe(true)

    await advance(2000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(2)
    expect(quizzesApi.fetchAnalysisQuiz).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-message="count"]').text()).toBe('객관식 6문항')

    await advance(10000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(2)
  })

  it('WP-7 AC20 주인이 "문항 더 만들기"로 수·난이도를 보내면 READY 뒤 늘어난 문항 수를 알린다', async () => {
    const more = quiz({
      owner: true,
      hiddenQuestions: [],
      questions: [...quiz().questions, { id: 31, no: 7, question: '새 질문', choices: ['a', 'b'] }],
    })
    quizzesApi.fetchAnalysisQuiz
      .mockResolvedValueOnce(quiz({ owner: true, hiddenQuestions: [] }))
      .mockResolvedValue(more)
    quizzesApi.regenerateQuiz.mockResolvedValue({
      analysisId: 42,
      quizStatus: 'GENERATING',
      quizRegenerationsLeft: 2,
    })
    analysesApi.fetchAnalysisStatus.mockResolvedValue(quizStatus('READY'))

    const wrapper = await mountWith({ quizStatus: 'READY', regenerationsLeft: 3 })
    expect(wrapper.find('[data-disclosure="more-questions"]').text()).toContain(
      '문항 더 만들기 (남은 3회)',
    )
    await wrapper.find('[data-disclosure="more-questions"] button').trigger('click')
    await flushPromises()
    await wrapper.find('select[name="count"]').setValue(3)
    await wrapper.find('input[name="difficulty"][value="HARD"]').setValue(true)
    await wrapper.find('form[data-form="more-questions"]').trigger('submit')
    await flushPromises()

    expect(quizzesApi.regenerateQuiz).toHaveBeenCalledWith(42, { count: 3, difficulty: 'HARD' })
    expect(wrapper.find('[data-message="generating"]').exists()).toBe(true)
    await advance(2000)
    expect(wrapper.find('[data-message="count"]').text()).toBe('객관식 7문항')
    expect(wrapper.find('[data-message="more-result"]').text()).toBe('1문항을 더 만들었어요.')
  })

  it('WP-7 AC20 남은 횟수가 없거나 주인이 아니면 "문항 더 만들기"가 없다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz({ owner: true, hiddenQuestions: [] }))
    const used = await mountWith({ quizStatus: 'READY', regenerationsLeft: 0 })
    expect(used.find('[data-disclosure="more-questions"]').exists()).toBe(false)

    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz({ owner: false, hiddenQuestions: [] }))
    const shared = await mountWith({ quizStatus: 'READY', regenerationsLeft: 3 })
    expect(shared.find('[data-disclosure="more-questions"]').exists()).toBe(false)
  })

  it('AC10 처음부터 GENERATING이면 만드는 중을 보이고, FAILED가 되면 실패 문구와 갱신된 남은 횟수로 돌아간다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockRejectedValue(missing())
    analysesApi.fetchAnalysisStatus.mockResolvedValue(quizStatus('FAILED'))

    const wrapper = await mountWith({ quizStatus: 'GENERATING', regenerationsLeft: 1 })

    expect(wrapper.find('[data-message="generating"]').exists()).toBe(true)
    await advance(2000)

    expect(wrapper.find('[data-message="generating"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('퀴즈를 만들지 못했어요.')
    expect(wrapper.find('[data-action="regenerate"]').text()).toBe('퀴즈 다시 만들기 (남은 1회)')
  })

  it('AC10 재생성 뒤 FAILED가 되면 응답의 남은 횟수로 버튼을 갱신한다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockRejectedValue(missing())
    quizzesApi.regenerateQuiz.mockResolvedValue({
      analysisId: 42,
      quizStatus: 'GENERATING',
      quizRegenerationsLeft: 0,
    })
    analysesApi.fetchAnalysisStatus.mockResolvedValue(quizStatus('FAILED'))

    const wrapper = await mountWith({ quizStatus: 'FAILED', regenerationsLeft: 1 })
    await wrapper.find('[data-action="regenerate"]').trigger('click')
    await advance(2000)

    expect(wrapper.text()).toContain('다시 만들기 횟수를 모두 썼어요.')
    expect(wrapper.find('[data-action="regenerate"]').exists()).toBe(false)
  })

  it('AC10 탭을 떠나면 폴링을 멈춘다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockRejectedValue(missing())
    analysesApi.fetchAnalysisStatus.mockResolvedValue(quizStatus('GENERATING'))

    const wrapper = await mountWith({ quizStatus: 'GENERATING', regenerationsLeft: 2 })
    await advance(2000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(1)
    wrapper.unmount()
    await advance(10000)

    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(1)
  })

  it('AC10 6분(180회) 넘게 GENERATING이면 폴링을 멈추고 "상태 다시 확인"으로 다시 조회한다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    analysesApi.fetchAnalysisStatus.mockResolvedValue(quizStatus('GENERATING'))

    const wrapper = await mountWith({ quizStatus: 'GENERATING', regenerationsLeft: 2 })
    await advance(2000 * 179)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(179)
    expect(wrapper.find('[data-message="generating-slow"]').exists()).toBe(false)

    await advance(2000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(180)
    expect(wrapper.find('[data-message="generating-slow"]').text()).toBe(
      '퀴즈를 만드는 데 예상보다 오래 걸리고 있어요. 잠시 뒤 상태를 다시 확인해 주세요.',
    )
    await advance(10000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(180)

    analysesApi.fetchAnalysisStatus.mockResolvedValue(quizStatus('READY'))
    await wrapper.find('[data-action="recheck"]').trigger('click')
    await flushPromises()

    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(181)
    expect(wrapper.find('[data-message="count"]').text()).toBe('객관식 6문항')
  })

  it('AC10 429·409·404면 서버 메시지를 보인다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockRejectedValue(missing())
    const message = '이 분석의 퀴즈 다시 만들기 횟수(3회)를 모두 썼어요.'
    quizzesApi.regenerateQuiz.mockRejectedValue(apiError(429, { code: 'QUIZ_429', message }))

    const wrapper = await mountWith({ quizStatus: 'FAILED', regenerationsLeft: 1 })
    await wrapper.find('[data-action="regenerate"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="regenerate"]').text()).toBe(message)
    expect(wrapper.find('[data-message="generating"]').exists()).toBe(false)
    expect(analysesApi.fetchAnalysisStatus).not.toHaveBeenCalled()
  })

  it('WP-7 AC19 주인에게만 "문항 관리" 펼침이 있다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValueOnce(quiz({ owner: true, hiddenQuestions: [] }))
    const mine = await mountTab()
    expect(mine.find('[data-disclosure="question-manager"]').exists()).toBe(true)

    quizzesApi.fetchAnalysisQuiz.mockResolvedValueOnce(quiz({ owner: false, hiddenQuestions: [] }))
    const shared = await mountTab()
    expect(shared.find('[data-disclosure="question-manager"]').exists()).toBe(false)
  })

  it('AX-1 AC29 → UX-7 AC21 보강 문항이 있으면 "핵심 파일 M개 + 다른 파일 N개"로 나눠 보인다', async () => {
    const q = quiz()
    q.questions[4].origin = 'EXPANDED'
    q.questions[5].origin = 'EXPANDED'
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(q)
    const wrapper = await mountTab()
    expect(wrapper.find('[data-message="expanded-count"]').text()).toBe(
      `핵심 파일 ${q.questions.length - 2}개 + 다른 파일 2개`,
    )
  })

  it('AC35 흐름 확인 문항은 "흐름 확인 문항 n개" 줄로 따로 세고 핵심 파일 수에 넣지 않는다', async () => {
    const q = quiz()
    q.questions[4].origin = 'EXPANDED'
    q.questions[5].origin = 'FLOW'
    q.questions[5].flowUnitId = 17
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(q)
    const wrapper = await mountTab()
    expect(wrapper.find('[data-message="flow-count"]').text()).toContain('흐름 확인 문항 1개')
    expect(wrapper.find('[data-message="expanded-count"]').text().replace(/\s+/g, ' ')).toBe(
      `핵심 파일 ${q.questions.length - 2}개 + 다른 파일 1개`,
    )
  })

  it('AX-1 AC29 보강 문항이 없으면 따로 알리지 않는다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    const wrapper = await mountTab()
    expect(wrapper.find('[data-message="expanded-count"]').exists()).toBe(false)
  })
})

describe('AnalysisQuizTab 푸는 방식 (UX-7 AC59·AC60)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    localStorage.removeItem('vibenote.quizMode')
    sessionStorage.clear() // 한 문항씩 풀던 답 초안이 다음 테스트로 넘어가지 않게
    quizzesApi.fetchQuizAttempts.mockResolvedValue([])
  })
  afterEach(() => localStorage.removeItem('vibenote.quizMode'))

  it('UX-7 AC59 기본은 "한 문항씩": "퀴즈 풀기"를 누르면 탭 안에서 첫 문항 하나만 보인다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    const wrapper = await mountTab()

    const one = wrapper.get('[data-action="quiz-mode"][data-mode="one"]')
    expect(one.attributes('aria-pressed')).toBe('true')
    expect(wrapper.findComponent(RouterLinkStub).exists()).toBe(false)
    expect(wrapper.find('[data-section="quiz-one"]').exists()).toBe(false)

    await wrapper.get('[data-action="start-quiz"]').trigger('click')
    expect(wrapper.find('[data-section="quiz-one"]').exists()).toBe(true)
    expect(wrapper.findAll('[data-question]')).toHaveLength(1)
    expect(wrapper.find('[data-action="start-quiz"]').exists()).toBe(false)
  })

  it('UX-7 AC59 "한 번에 보기"를 고르면 기존 풀이 화면 링크로 바뀌고 vibenote.quizMode에 기억한다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    const wrapper = await mountTab()

    await wrapper.get('[data-action="quiz-mode"][data-mode="all"]').trigger('click')
    expect(localStorage.getItem('vibenote.quizMode')).toBe('all')
    expect(wrapper.findComponent(RouterLinkStub).props('to')).toBe('/analyses/42/quiz')

    // 다시 열어도 기억한다
    const again = await mountTab()
    expect(again.get('[data-action="quiz-mode"][data-mode="all"]').attributes('aria-pressed')).toBe(
      'true',
    )
    expect(again.findComponent(RouterLinkStub).props('to')).toBe('/analyses/42/quiz')
  })

  it('UX-7 AC59 한 문항씩 풀다가 "한 번에 보기"로 바꿨다 돌아와도 풀던 답과 문항이 남는다 (PR #561 Codex)', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    const wrapper = await mountTab()
    await wrapper.get('[data-action="start-quiz"]').trigger('click')
    await wrapper.find('[data-question] input[value="0"]').setValue(true)
    await wrapper.get('[data-action="one-next"]').trigger('click')
    const progress = wrapper.get('[data-message="one-progress"]').text()

    await wrapper.get('[data-action="quiz-mode"][data-mode="all"]').trigger('click')
    expect(wrapper.get('[data-section="quiz-one"]').attributes('style')).toContain('display: none')
    await wrapper.get('[data-action="quiz-mode"][data-mode="one"]').trigger('click')

    expect(wrapper.get('[data-section="quiz-one"]').attributes('style') ?? '').not.toContain(
      'display: none',
    )
    expect(wrapper.get('[data-message="one-progress"]').text()).toBe(progress)
    await wrapper.get('[data-action="one-prev"]').trigger('click')
    expect(wrapper.find('[data-question] input[value="0"]').element.checked).toBe(true)
  })

  it('UX-7 AC59·AC60 한 문항씩 다 풀면 기존 API로 한 번 제출하고, 지난 풀이를 고치고, 틀린 문항만 다시 풀기가 있다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(
      quiz({ questions: quiz().questions.slice(0, 2) }),
    )
    const attempt = {
      attemptId: 30,
      score: 1,
      total: 2,
      createdAt: '2026-12-20T09:00:00+09:00',
      results: [21, 22].map((id) => ({
        questionId: id,
        no: id - 20,
        question: `질문 ${id - 20}`,
        choices: ['a', 'b', 'c', 'd'],
        selectedIndex: 0,
        answerIndex: id === 21 ? 0 : 1,
        correct: id === 21,
        explanation: '해설',
        concept: null,
        review: null,
      })),
      reviewAdded: [],
    }
    quizzesApi.submitQuizAttempt.mockResolvedValue(attempt)
    const wrapper = await mountTab()
    await wrapper.get('[data-action="start-quiz"]').trigger('click')

    for (let i = 0; i < 2; i += 1) {
      await wrapper.find('[data-question] input[value="0"]').setValue(true)
      await wrapper.get('[data-action="one-next"]').trigger('click')
      await flushPromises()
    }
    expect(quizzesApi.submitQuizAttempt).toHaveBeenCalledWith(3, [
      { questionId: 21, selectedIndex: 0, confident: false },
      { questionId: 22, selectedIndex: 0, confident: false },
    ])
    expect(wrapper.get('[data-message="last-attempt"]').text()).toContain('지난 풀이 1/2')

    await wrapper.get('[data-action="one-next"]').trigger('click')
    await wrapper.get('[data-action="one-next"]').trigger('click')
    expect(wrapper.get('[data-action="retry-wrong"]').text()).toBe('틀린 1문항만 다시 풀기')
  })
})

describe('AnalysisQuizTab 근거 없는 문항 (FR-1d AC44)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    localStorage.setItem('vibenote.quizMode', 'one')
    quizzesApi.fetchQuizAttempts.mockResolvedValue([])
  })

  afterEach(() => {
    localStorage.clear()
  })

  it('AC44 근거 줄이 없는 AI 문항은 세지도 풀지도 않고 "빼고 보여요"를 알린다', async () => {
    const base = quiz()
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({
      ...base,
      questions: base.questions.map((q, i) => ({
        ...q,
        evidence: i < 2 ? null : { fileId: 1, path: 'A.java', quote: 'x', startLine: 1 },
        stepOrder: null,
      })),
    })
    const wrapper = await mountTab()

    expect(wrapper.get('[data-message="count"]').text()).toBe('객관식 4문항')
    expect(wrapper.get('[data-message="hidden-ungrounded"]').text()).toContain('2개')
    await wrapper.get('[data-action="start-quiz"]').trigger('click')
    await flushPromises()
    const solver = wrapper.getComponent({ name: 'QuizOneByOne' })
    expect(solver.props('quiz').questions.map((q) => q.id)).toEqual([23, 24, 25, 26])
  })
})
