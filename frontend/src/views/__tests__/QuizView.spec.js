import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { reviewLabel } from '@/utils/quizFormat'
import { flushPromises } from '@vue/test-utils'
import QuizView from '@/views/QuizView.vue'
import QuizQuestion from '@/components/quiz/QuizQuestion.vue'
import ChallengeProgressNotice from '@/components/challenge/ChallengeProgressNotice.vue'
import * as quizzesApi from '@/api/quizzes'
import * as challengesApi from '@/api/challenges'
import * as reviewPlansApi from '@/api/reviewPlans'
import * as learningApi from '@/api/learning'
import * as analysesApi from '@/api/analyses'
import { myChallenge, page } from '@/components/challenge/__tests__/fixtures'
import { apiError, deferred, mountAt } from './viewTestUtils'
import { useAuthStore } from '@/stores/auth'
import {
  mockMatchMedia,
  REDUCED,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/quizzes')
vi.mock('@/api/challenges')
vi.mock('@/api/reviewPlans')
vi.mock('@/api/learning')
vi.mock('@/api/analyses')

const QUESTIONS = [
  { id: 21, no: 1, question: '첫 질문\n둘째 줄', choices: ['a1', 'b1', 'c1', 'd1'] },
  { id: 22, no: 2, question: '두 번째 질문', choices: ['a2', 'b2', 'c2', 'd2'] },
]

const CONCEPT = {
  id: 57,
  name: 'JWT 기반 인증',
  category: 'security',
  difficulty: 'JUNIOR',
  summary: '토큰으로 사용자를 확인해요.',
  avgRating: 4,
  wishCount: 2,
}

function quiz() {
  return { quizId: 3, analysisId: 42, questions: QUESTIONS, lastAttempt: null }
}

function attempt(partial) {
  return {
    attemptId: 16,
    score: 1,
    total: 2,
    createdAt: '2026-11-19T17:42:05+09:00',
    results: [
      {
        questionId: 21,
        no: 1,
        question: QUESTIONS[0].question,
        choices: QUESTIONS[0].choices,
        selectedIndex: 0,
        answerIndex: 0,
        correct: true,
        explanation: '해설 1',
        concept: null,
      },
      {
        questionId: 22,
        no: 2,
        question: QUESTIONS[1].question,
        choices: QUESTIONS[1].choices,
        selectedIndex: 3,
        answerIndex: 1,
        correct: false,
        explanation: '해설 2',
        concept: CONCEPT,
      },
    ],
    reviewAdded: [{ conceptId: 57, planDate: '2026-11-20' }],
    ...partial,
  }
}

async function mountQuiz() {
  const mounted = await mountAt(QuizView, '/analyses/42/quiz')
  await flushPromises()
  return mounted
}

async function choose(wrapper, questionId, index) {
  await wrapper.find(`input[name="q-${questionId}"][value="${index}"]`).setValue(true)
}

function submitButton(wrapper) {
  return wrapper.find('[data-action="submit"]')
}

describe('QuizView (F-14 SC-08)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC10 문항마다 번호·질문과 4지선다를 보여 주고, 모두 답해야 제출 버튼이 켜진다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())

    const { wrapper } = await mountQuiz()

    expect(quizzesApi.fetchAnalysisQuiz).toHaveBeenCalledWith(42)
    const items = wrapper.findAll('[data-question]')
    expect(items).toHaveLength(2)
    expect(items[0].text()).toContain('1.')
    expect(items[0].find('[data-part="question"]').text()).toBe('첫 질문\n둘째 줄')
    expect(items[0].findAll('input[type="radio"]')).toHaveLength(4)
    expect(items[1].text()).toContain('b2')
    expect(wrapper.find('[data-message="progress"]').text()).toBe('0/2 답함')
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()

    await choose(wrapper, 21, 0)
    expect(wrapper.find('[data-message="progress"]').text()).toBe('1/2 답함')
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()

    await choose(wrapper, 22, 3)
    expect(wrapper.find('[data-message="progress"]').text()).toBe('2/2 답함')
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
  })

  it('AC10 제출 중에는 버튼을 끄고, 성공하면 점수·정오·해설·개념 카드와 복습 안내를 보여 준다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    let resolve
    quizzesApi.submitQuizAttempt.mockReturnValue(new Promise((r) => (resolve = r)))
    const { wrapper } = await mountQuiz()
    await choose(wrapper, 22, 3)
    await choose(wrapper, 21, 0)

    await submitButton(wrapper).trigger('click')

    expect(quizzesApi.submitQuizAttempt).toHaveBeenCalledWith(3, [
      { questionId: 21, selectedIndex: 0, confident: false },
      { questionId: 22, selectedIndex: 3, confident: false },
    ])
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    resolve(attempt())
    await flushPromises()

    expect(wrapper.find('[data-message="score"]').text()).toBe('2문항 중 1문항 맞혔어요')
    const results = wrapper.findAll('[data-question]')
    expect(results[0].find('[data-result]').text()).toBe('정답')
    expect(results[1].find('[data-result]').text()).toBe('오답')
    expect(results[1].find('[data-selected]').text()).toContain('d2')
    expect(results[1].find('[data-answer]').text()).toContain('b2')
    expect(results[1].find('[data-part="explanation"]').text()).toBe('해설 2')
    expect(results[0].find('[data-concept-id]').exists()).toBe(false)
    expect(results[1].find('[data-concept-id]').attributes('href')).toBe('/concepts/57')
    expect(wrapper.find('[data-message="review-added"]').text()).toBe(
      '틀린 개념 1개를 11월 20일 복습 계획에 추가했어요.',
    )
    // F-15 AC12: 문구 뒤에 복습 계획 링크
    expect(wrapper.find('[data-action="review-plans"]').attributes('href')).toBe(
      '/review?tab=plans',
    )
    expect(wrapper.find('input[type="radio"]').exists()).toBe(false)
  })

  it('#211 제출하면 점수 아래에 진행 중인 퀴즈 챌린지 달성도를 보여 주고, 다시 제출하면 다시 부른다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    quizzesApi.submitQuizAttempt.mockResolvedValue(attempt())
    challengesApi.fetchMyChallenges.mockResolvedValue(page([myChallenge(1, { progress: 4 })]))
    const { wrapper } = await mountQuiz()
    expect(challengesApi.fetchMyChallenges).not.toHaveBeenCalled()

    await choose(wrapper, 21, 0)
    await choose(wrapper, 22, 1)
    await submitButton(wrapper).trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-challenge-id="1"]').text()).toContain('4 / 10회')

    quizzesApi.submitQuizAttempt.mockResolvedValue(attempt({ attemptId: 17 }))
    challengesApi.fetchMyChallenges.mockResolvedValue(page([myChallenge(1, { progress: 5 })]))
    await wrapper.find('[data-action="retry-quiz"]').trigger('click')
    expect(wrapper.find('[data-section="challenge-progress"]').exists()).toBe(false)
    await choose(wrapper, 21, 0)
    await choose(wrapper, 22, 1)
    await submitButton(wrapper).trigger('click')
    await flushPromises()

    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-challenge-id="1"]').text()).toContain('5 / 10회')
  })

  it('L-1c AC12 오답 카드마다 복습 날짜가 다르면 요약에 날짜별 개수를 보인다 (PR #275 Codex 리뷰)', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    quizzesApi.submitQuizAttempt.mockResolvedValue(
      attempt({
        reviewAdded: [
          { conceptId: 57, planDate: '2026-11-21' },
          { conceptId: 58, planDate: '2026-11-20' },
          { conceptId: 59, planDate: '2026-11-21' },
        ],
      }),
    )
    const { wrapper } = await mountQuiz()
    await choose(wrapper, 21, 0)
    await choose(wrapper, 22, 3)

    await submitButton(wrapper).trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-message="review-added"]').text()).toBe(
      '틀린 개념 3개를 복습 계획에 추가했어요 (11월 20일 1개, 11월 21일 2개).',
    )
  })

  it('AC10 reviewAdded가 비면 복습 안내를 보여 주지 않는다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    quizzesApi.submitQuizAttempt.mockResolvedValue(attempt({ reviewAdded: [] }))
    const { wrapper } = await mountQuiz()
    await choose(wrapper, 21, 0)
    await choose(wrapper, 22, 3)

    await submitButton(wrapper).trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-message="score"]').exists()).toBe(true)
    expect(wrapper.find('[data-message="review-added"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="review-plans"]').exists()).toBe(false)
  })

  it('AC10 "다시 풀기"는 답을 비우고 풀이 화면으로, "분석으로 돌아가기"는 퀴즈 탭으로 간다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    quizzesApi.submitQuizAttempt.mockResolvedValue(attempt())
    const { wrapper, router } = await mountQuiz()
    await choose(wrapper, 21, 0)
    await choose(wrapper, 22, 3)
    await submitButton(wrapper).trigger('click')
    await flushPromises()
    const scrollTo = vi.spyOn(window, 'scrollTo').mockImplementation(() => {})

    await wrapper.find('[data-action="retry-quiz"]').trigger('click')

    // 결과 화면 맨 아래의 버튼을 눌러도 풀이 화면 맨 위(1번 문항)부터 보이게 한다
    expect(scrollTo).toHaveBeenCalledWith({ top: 0 })
    scrollTo.mockRestore()
    expect(wrapper.find('[data-message="score"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="progress"]').text()).toBe('0/2 답함')
    expect(wrapper.findAll('input[type="radio"]:checked')).toHaveLength(0)
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()

    // 상세 화면은 지연 로딩이라 클릭 이동 대신 링크 주소로 확인한다
    expect(wrapper.find('[data-action="back"]').attributes('href')).toBe(
      '/analyses/42/learn?tab=quiz',
    )
    expect(router.resolve('/analyses/42/learn?tab=quiz').name).toBe('analysis-learn')
  })

  it('AC10 제출이 실패하면 서버 message를 보여 주고 고른 답을 유지한다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    // QUIZ_400(문항이 바뀜)은 다시 불러오기로 따로 다룬다 (WP-7b) → 일반 실패는 서버 오류로 본다
    quizzesApi.submitQuizAttempt.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버 오류가 발생했습니다.' }),
    )
    const { wrapper } = await mountQuiz()
    await choose(wrapper, 21, 2)
    await choose(wrapper, 22, 1)

    await submitButton(wrapper).trigger('click')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toBe('서버 오류가 발생했습니다.')
    expect(wrapper.find('input[name="q-21"][value="2"]').element.checked).toBe(true)
    expect(wrapper.find('input[name="q-22"][value="1"]').element.checked).toBe(true)
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
  })

  it('AC10 퀴즈가 없으면(QUIZ_404) 안내하고, 그 밖의 조회 실패는 다시 시도할 수 있다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockRejectedValueOnce(
      apiError(404, { code: 'QUIZ_404', message: '퀴즈를 찾을 수 없어요.' }),
    )
    const { wrapper: missing } = await mountQuiz()
    expect(missing.text()).toContain('이 분석은 퀴즈를 만들지 못했어요.')

    quizzesApi.fetchAnalysisQuiz.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '잠시 후 다시 시도해 주세요.' }),
    )
    const { wrapper } = await mountQuiz()
    expect(wrapper.find('[role="alert"]').text()).toContain('잠시 후 다시 시도해 주세요.')

    quizzesApi.fetchAnalysisQuiz.mockResolvedValueOnce(quiz())
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('[data-question]')).toHaveLength(2)
  })

  it('AC13(F-20b) ?team=T로 들어오면 "팀으로 돌아가기"를 보여 주고 다시 풀어도 쿼리가 남는다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    quizzesApi.submitQuizAttempt.mockResolvedValue(attempt())
    const { wrapper, router } = await mountAt(QuizView, '/analyses/42/quiz?team=12')
    await flushPromises()

    const back = () => wrapper.find('[data-action="back"]')
    expect(back().text()).toBe('팀으로 돌아가기')
    expect(back().attributes('href')).toBe('/teams/12')

    await choose(wrapper, 21, 0)
    await choose(wrapper, 22, 3)
    await submitButton(wrapper).trigger('click')
    await flushPromises()
    expect(back().text()).toBe('팀으로 돌아가기')
    vi.spyOn(window, 'scrollTo').mockImplementation(() => {})
    await wrapper.find('[data-action="retry-quiz"]').trigger('click')
    expect(router.currentRoute.value.query.team).toBe('12')
    expect(back().attributes('href')).toBe('/teams/12')
  })

  it('AC13(F-20b) 조회가 404(ANALYSIS_404)여도 팀 링크를 보여 준다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockRejectedValue(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없어요.' }),
    )
    const { wrapper } = await mountAt(QuizView, '/analyses/42/quiz?team=12')
    await flushPromises()

    expect(wrapper.text()).toContain('분석을 찾을 수 없어요.')
    expect(wrapper.find('[data-action="back"]').attributes('href')).toBe('/teams/12')
  })

  it('AC13(F-20b) team이 숫자가 아니면 F-14 그대로 분석으로 돌아간다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    const { wrapper } = await mountAt(QuizView, '/analyses/42/quiz?team=abc')
    await flushPromises()

    const back = wrapper.find('[data-action="back"]')
    expect(back.text()).toBe('분석으로 돌아가기')
    expect(back.attributes('href')).toBe('/analyses/42/learn?tab=quiz')
  })

  describe('L-1b', () => {
    const labels = (wrapper, questionId) =>
      wrapper.findAll(`[data-question="${questionId}"] [data-choice]`).map((c) => c.text())

    async function solve(wrapper, first, second) {
      await choose(wrapper, 21, first)
      await choose(wrapper, 22, second)
      await submitButton(wrapper).trigger('click')
      await flushPromises()
    }

    it('AC11 처음은 저장된 순서이고, 다시 풀면 문항마다 선지 순서가 직전과 다르게 섞인다', async () => {
      quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
      quizzesApi.submitQuizAttempt.mockResolvedValue(attempt())
      vi.spyOn(window, 'scrollTo').mockImplementation(() => {})
      const { wrapper } = await mountQuiz()
      expect(labels(wrapper, 21)).toEqual(['a1', 'b1', 'c1', 'd1'])
      expect(labels(wrapper, 22)).toEqual(['a2', 'b2', 'c2', 'd2'])
      await solve(wrapper, 0, 3)
      // 결과 화면도 직전 화면과 같은 순서다
      expect(labels(wrapper, 22)[3]).toContain('d2')

      const random = vi.spyOn(Math, 'random').mockReturnValue(0)
      await wrapper.find('[data-action="retry-quiz"]').trigger('click')
      // random 0 → Fisher–Yates가 [1, 2, 3, 0]을 만든다
      expect(labels(wrapper, 21)).toEqual(['b1', 'c1', 'd1', 'a1'])
      expect(labels(wrapper, 22)).toEqual(['b2', 'c2', 'd2', 'a2'])
      // 문항 순서는 그대로다
      expect(wrapper.findAll('[data-question]').map((q) => q.attributes('data-question'))).toEqual([
        '21',
        '22',
      ])
      expect(wrapper.findAll('input[type="radio"]:checked')).toHaveLength(0)

      await solve(wrapper, 0, 3)
      await wrapper.find('[data-action="retry-quiz"]').trigger('click')
      expect(labels(wrapper, 21)).not.toEqual(['b1', 'c1', 'd1', 'a1'])
      random.mockRestore()
    })

    it('AC11 섞인 화면에서 고른 선지는 저장된 위치로 제출하고, 결과 강조는 섞인 순서의 맞는 선지에 붙는다', async () => {
      quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
      quizzesApi.submitQuizAttempt.mockResolvedValue(attempt())
      vi.spyOn(window, 'scrollTo').mockImplementation(() => {})
      const { wrapper } = await mountQuiz()
      await solve(wrapper, 0, 3)
      vi.spyOn(Math, 'random').mockReturnValue(0)
      await wrapper.find('[data-action="retry-quiz"]').trigger('click')
      vi.mocked(Math.random).mockRestore()

      // 섞인 화면 [b, c, d, a]에서 22번은 셋째 자리(d2), 21번은 넷째 자리(a1)를 고른다
      const q22 = wrapper.findAll('[data-question="22"] input[type="radio"]')
      await q22[2].setValue(true)
      const q21 = wrapper.findAll('[data-question="21"] input[type="radio"]')
      await q21[3].setValue(true)
      await submitButton(wrapper).trigger('click')
      await flushPromises()

      expect(quizzesApi.submitQuizAttempt).toHaveBeenLastCalledWith(3, [
        { questionId: 21, selectedIndex: 0, confident: false },
        { questionId: 22, selectedIndex: 3, confident: false },
      ])
      const result = wrapper.find('[data-question="22"]')
      const shown = result.findAll('[data-choice]')
      expect(shown.map((c) => c.attributes('data-choice'))).toEqual(['1', '2', '3', '0'])
      // 정답(저장 위치 1 = b2)은 화면 첫 자리, 내 답(저장 위치 3 = d2)은 셋째 자리
      expect(shown[0].attributes('data-answer')).toBeDefined()
      expect(shown[0].text()).toContain('b2')
      expect(shown[2].attributes('data-selected')).toBeDefined()
      expect(shown[2].text()).toContain('d2')
    })

    it('AC12 ?from=wrong-notes로 들어오면 "오답 노트로 돌아가기"를 보여 준다', async () => {
      quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
      const { wrapper } = await mountAt(QuizView, '/analyses/42/quiz?from=wrong-notes')
      await flushPromises()

      const back = wrapper.find('[data-action="back"]')
      expect(back.text()).toBe('오답 노트로 돌아가기')
      expect(back.attributes('href')).toBe('/review?tab=wrong') // NU-3 AC10
    })

    it('AC14 조회 중에 분석이 바뀌면 늦게 온 이전 분석의 응답을 버린다', async () => {
      const first = deferred()
      const second = deferred()
      quizzesApi.fetchAnalysisQuiz
        .mockReturnValueOnce(first.promise)
        .mockReturnValueOnce(second.promise)
      const { wrapper, router } = await mountAt(QuizView, '/analyses/42/quiz')

      await router.push('/analyses/43/quiz')
      second.resolve({ ...quiz(), quizId: 4, analysisId: 43, questions: [QUESTIONS[1]] })
      await flushPromises()
      first.resolve(quiz())
      await flushPromises()

      expect(quizzesApi.fetchAnalysisQuiz).toHaveBeenLastCalledWith(43)
      expect(wrapper.findAll('[data-question]').map((q) => q.attributes('data-question'))).toEqual([
        '22',
      ])
    })
  })

  describe('L-1c', () => {
    async function submitted(results) {
      quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
      quizzesApi.submitQuizAttempt.mockResolvedValue(attempt({ results, reviewAdded: [] }))
      challengesApi.fetchMyChallenges.mockResolvedValue(page([]))
      const { wrapper } = await mountQuiz()
      await choose(wrapper, 21, 0)
      await choose(wrapper, 22, 3)
      await submitButton(wrapper).trigger('click')
      await flushPromises()
      return wrapper
    }

    function result(questionId, correct, review, concept = null) {
      const base = attempt().results.find((r) => r.questionId === questionId)
      return { ...base, correct, review, concept }
    }

    it.each([
      [{ action: 'ADDED', planDate: '2026-11-30' }, '11월 30일 복습에 넣었어요'],
      [{ action: 'ALREADY_PLANNED', planDate: '2026-12-02' }, '이미 12월 2일 복습에 있어요'],
      [
        { action: 'CARD_PENDING', planDate: '2026-11-30' },
        '검수 중인 카드라 공개되면 복습에 나타나요',
      ],
      [{ action: 'NO_CARD', planDate: null }, '연결된 카드가 없어 복습에 넣지 않았어요'],
    ])('AC12 오답 문항에 복습 처리 %o 한 줄을 보여 준다', async (review, text) => {
      const wrapper = await submitted([result(21, true, null), result(22, false, review)])

      const items = wrapper.findAll('[data-question]')
      expect(items[0].find('[data-review]').exists()).toBe(false)
      expect(items[1].find(`[data-review="${review.action}"]`).text()).toBe(text)
      expect(wrapper.find('[data-message="review-completed"]').exists()).toBe(false)
    })

    it('AC12 정답으로 복습을 마친 개념은 "복습을 마쳤어요"와 점수 아래 "복습 완료 n개"를 보여 준다', async () => {
      const done = { action: 'COMPLETED', planDate: '2026-11-25' }
      const wrapper = await submitted([
        result(21, true, done, CONCEPT),
        result(22, true, done, CONCEPT),
      ])

      const items = wrapper.findAll('[data-question]')
      expect(items[0].find('[data-review="COMPLETED"]').text()).toBe('복습을 마쳤어요 (학습함)')
      expect(items[1].find('[data-review="COMPLETED"]').exists()).toBe(true)
      // 같은 개념의 두 문항은 1개로 센다
      expect(wrapper.find('[data-message="review-completed"]').text()).toBe('복습 완료 1개')
      expect(wrapper.find('[data-action="review-plans"]').exists()).toBe(true)
    })
  })
  describe('U-1c 마이크로 보상', () => {
    function result(questionId, correct, review = null, concept = null) {
      const base = attempt().results.find((r) => r.questionId === questionId)
      return { ...base, correct, review, concept }
    }

    async function submittedWith(value) {
      quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
      quizzesApi.submitQuizAttempt.mockResolvedValue(value)
      challengesApi.fetchMyChallenges.mockResolvedValue(page([]))
      const { wrapper } = await mountQuiz()
      await choose(wrapper, 21, 0)
      await choose(wrapper, 22, 3)
      await submitButton(wrapper).trigger('click')
      await flushPromises()
      return wrapper
    }

    it('WP-7 AC15 점수 문장은 늘 있는 role=status 안에 한 번에 들어간다', async () => {
      const wrapper = await submittedWith(attempt())
      expect(wrapper.find('[data-message="score"]').text()).toBe('2문항 중 1문항 맞혔어요')
    })

    it('NU1f AC-F4 채점 표시는 정오와 관계없이 문항 순서대로 300ms씩 늦춰 그린다 (U-1c AC5 튀기 지연을 대신함)', async () => {
      const both = await submittedWith(
        attempt({ score: 2, results: [result(21, true), result(22, true)], reviewAdded: [] }),
      )
      expect(both.findAllComponents(QuizQuestion).map((q) => q.props('popDelay'))).toEqual([0, 300])

      const one = await submittedWith(attempt())
      expect(one.findAllComponents(QuizQuestion).map((q) => q.props('popDelay'))).toEqual([0, 300])
    })

    it('AC6 만점이면 축하 배너를 보인다 (NU-1f: 색종이 없음, #519)', async () => {
      const wrapper = await submittedWith(
        attempt({ score: 2, results: [result(21, true), result(22, true)], reviewAdded: [] }),
      )

      const banner = wrapper.get('[data-message="celebration"]')
      expect(banner.attributes('role')).toBe('status')
      expect(banner.text()).toContain('만점이에요! 모든 문항을 맞혔어요')
      // NU-1f: 물음길 금지 목록(폭죽)에 따라 색종이를 뺐다 (#519)
      expect(wrapper.find('[data-burst]').exists()).toBe(false)
    })

    it('AC6 만점이 아니어도 학습함이 된 개념이 있으면 개념 수 배너를 보인다 (NU-1f: 색종이 없음)', async () => {
      const done = { action: 'COMPLETED', planDate: '2026-11-25' }
      const wrapper = await submittedWith(
        attempt({
          results: [result(21, true, done, CONCEPT), result(22, false)],
          reviewAdded: [],
        }),
      )

      expect(wrapper.get('[data-message="celebration"]').text()).toContain(
        '개념 1개를 학습함으로 만들었어요',
      )
      // NU-1f: 물음길 금지 목록(폭죽)에 따라 색종이를 뺐다 (#519)
      expect(wrapper.find('[data-burst]').exists()).toBe(false)
    })

    it('AC6 축하 조건이 아니면 배너가 없다', async () => {
      const wrapper = await submittedWith(attempt())
      expect(wrapper.find('[data-message="celebration"]').exists()).toBe(false)
      expect(wrapper.find('[data-burst]').exists()).toBe(false)
    })

    it('AC6 다시 풀기를 누르면 배너가 사라지고, 다시 제출하면 새 결과로 판정한다', async () => {
      const wrapper = await submittedWith(
        attempt({ score: 2, results: [result(21, true), result(22, true)], reviewAdded: [] }),
      )
      expect(wrapper.find('[data-message="celebration"]').exists()).toBe(true)

      await wrapper.get('[data-action="retry-quiz"]').trigger('click')
      expect(wrapper.find('[data-message="celebration"]').exists()).toBe(false)

      quizzesApi.submitQuizAttempt.mockResolvedValue(attempt({ attemptId: 17 }))
      await choose(wrapper, 21, 0)
      await choose(wrapper, 22, 3)
      await submitButton(wrapper).trigger('click')
      await flushPromises()
      expect(wrapper.find('[data-message="score"]').text()).toBe('2문항 중 1문항 맞혔어요')
      expect(wrapper.find('[data-message="celebration"]').exists()).toBe(false)
    })

    it('AC9 챌린지 달성도에 이번 풀이 시각을 since로 넘긴다', async () => {
      const wrapper = await submittedWith(attempt())
      expect(wrapper.getComponent(ChallengeProgressNotice).props('since')).toBe(
        '2026-11-19T17:42:05+09:00',
      )
    })

    it('AC9 이번 풀이로 챌린지를 달성하면 축하 조건이 아니어도 "방금 달성!"이 나온다 (NU-1f: 색종이 없음, #519)', async () => {
      quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
      quizzesApi.submitQuizAttempt.mockResolvedValue(attempt())
      challengesApi.fetchMyChallenges.mockResolvedValue(
        page([
          myChallenge(1, { goalValue: 3, progress: 3, completedAt: '2026-11-19T17:42:05+09:00' }),
        ]),
      )
      const { wrapper } = await mountQuiz()
      await choose(wrapper, 21, 0)
      await choose(wrapper, 22, 3)
      await submitButton(wrapper).trigger('click')
      await flushPromises()

      expect(wrapper.find('[data-message="celebration"]').exists()).toBe(false)
      expect(wrapper.find('[data-badge="just-completed"]').exists()).toBe(true)
      // NU-1f: 물음길 금지 목록(폭죽)에 따라 색종이를 뺐다 (#519)
      expect(wrapper.find('[data-burst]').exists()).toBe(false)
    })
  })
})

describe('QuizView WP-7 학습 루프', () => {
  function result(questionId, correct, review = null, concept = null) {
    const base = attempt().results.find((r) => r.questionId === questionId)
    return { ...base, correct, review, concept }
  }

  beforeEach(() => {
    vi.resetAllMocks()
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    challengesApi.fetchMyChallenges.mockResolvedValue(page([]))
    reviewPlansApi.fetchTodayReview.mockResolvedValue({ today: '2026-11-19', total: 0, items: [] })
    learningApi.fetchLearningSummary.mockResolvedValue({ continueQuizzes: [] })
  })

  async function submitWith(value, { confidentOn = [] } = {}) {
    quizzesApi.submitQuizAttempt.mockResolvedValue(value)
    const { wrapper } = await mountQuiz()
    await choose(wrapper, 21, 0)
    await choose(wrapper, 22, 3)
    for (const id of confidentOn) {
      await wrapper.find(`[data-question="${id}"] [data-confident]`).setValue(true)
    }
    await submitButton(wrapper).trigger('click')
    await flushPromises()
    return wrapper
  }

  it('WP-7 AC5 확신해요를 체크한 문항은 confident true로 보낸다', async () => {
    await submitWith(attempt(), { confidentOn: [22] })

    expect(quizzesApi.submitQuizAttempt).toHaveBeenCalledWith(3, [
      { questionId: 21, selectedIndex: 0, confident: false },
      { questionId: 22, selectedIndex: 3, confident: true },
    ])
  })

  it('WP-7 AC14 RESET이면 "확신했는데 틀려서 … 다시 볼게요"(이미 밀린 복습이면 오늘 복습), COMPLETED면 다음 복습 날짜를 붙인다', async () => {
    // 오늘 = 서울 2026-11-19 (Date만 고정)
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date('2026-11-19T10:00:00+09:00'))
    const wrapper = await submitWith(
      attempt({
        results: [
          result(
            21,
            true,
            {
              action: 'COMPLETED',
              planDate: '2026-11-19',
              grade: 'GOOD',
              nextPlanDate: '2026-11-22',
            },
            CONCEPT,
          ),
          result(
            22,
            false,
            { action: 'RESET', planDate: '2026-11-20', grade: null, nextPlanDate: null },
            CONCEPT,
          ),
        ],
        reviewAdded: [],
      }),
    )

    expect(wrapper.find('[data-review="COMPLETED"]').text()).toBe(
      '복습을 마쳤어요 (학습함) · 11월 22일에 다시 볼게요',
    )
    expect(wrapper.find('[data-review="RESET"]').text()).toBe(
      '확신했는데 틀려서 11월 20일에 다시 볼게요',
    )
    // 이미 밀린 복습(11-17)이면 날짜는 그대로라 지난 날짜 대신 오늘 복습으로 안내한다
    expect(reviewLabel({ action: 'RESET', planDate: '2026-11-17' })).toBe(
      '확신했는데 틀려서 오늘 복습에 넣어 두었어요',
    )
    vi.useRealTimers()
  })

  it('이슈464 AC7 RECHECK면 같은 날 틀린 뒤 맞혀서 복습을 내일 다시 확인한다고 알린다', () => {
    vi.useFakeTimers()
    vi.setSystemTime(new Date('2026-11-19T08:30:00Z'))
    expect(reviewLabel({ action: 'RECHECK', planDate: '2026-11-20' })).toBe(
      '오늘 틀렸던 개념이라 11월 20일에 한 번 더 확인할게요',
    )
    vi.useRealTimers()
  })

  it('UX-7 AC19 제출 뒤 다음 복습 날짜와 장 수가 보인다 (잡힌 복습이 없으면 없음)', async () => {
    learningApi.fetchLearningSummary.mockResolvedValue({
      todayReviewCount: 0,
      continueQuizzes: [],
      nextReview: { date: '2026-12-22', count: 3 },
    })
    const wrapper = await submitWith(attempt())
    expect(wrapper.get('[data-next-actions] [data-message="next-review"]').text()).toBe(
      '다음 복습: 12월 22일 · 3장',
    )
  })

  it('WP-7 AC14 점수 아래 "다음에 할 일": 틀린 문항만 다시 풀기·오늘 복습·다른 분석의 이어서 풀 퀴즈', async () => {
    learningApi.fetchLearningSummary.mockResolvedValue({
      todayReviewCount: 4,
      continueQuizzes: [
        { analysisId: 42, analysisTitle: '지금 분석', quizId: 3 },
        { analysisId: 8, analysisTitle: 'todo-app', quizId: 5 },
      ],
    })
    const wrapper = await submitWith(attempt())

    const next = wrapper.find('[data-next-actions]')
    expect(next.find('[data-next="wrong"]').text()).toBe('틀린 1문항만 다시 풀기')
    expect(next.find('[data-next="wrong"]').attributes('href')).toBe('/analyses/42/quiz?only=22')
    // #403: 오늘 복습 본문 전체를 받지 않고 요약의 수를 쓴다
    expect(reviewPlansApi.fetchTodayReview).not.toHaveBeenCalled()
    expect(next.find('[data-next="review"]').text()).toBe('오늘 복습 4개 시작')
    expect(next.find('[data-next="review"]').attributes('href')).toBe('/review')
    expect(next.find('[data-next="quiz"]').text()).toBe('다음 퀴즈: todo-app')
    expect(next.find('[data-next="quiz"]').attributes('href')).toBe('/analyses/8/quiz')
  })

  it('이슈466_AC2 오답·오늘 복습·다음 퀴즈가 모두 없으면 면접 준비·다른 분석을 권한다 (막다른 길 없음)', async () => {
    learningApi.fetchLearningSummary.mockResolvedValue({ todayReviewCount: 0, continueQuizzes: [] })
    const base = attempt()
    const allRight = attempt({
      score: 2,
      results: base.results.map((r) => ({ ...r, selectedIndex: r.answerIndex, correct: true })),
      reviewAdded: [],
    })
    const wrapper = await submitWith(allRight)

    const next = wrapper.find('[data-next-actions]')
    expect(next.exists()).toBe(true)
    expect(next.find('[data-next="interview"]').attributes('href')).toBe('/interview')
    expect(next.find('[data-next="analyses"]').attributes('href')).toBe('/analyses')
    expect(next.find('[data-next="wrong"]').exists()).toBe(false)
  })

  it('UC-8 AC10 다음에 할 일 맨 앞에 이 분석 학습 경로의 다음 개념 카드 링크가 있다', async () => {
    learningApi.fetchLearningSummary.mockResolvedValue({ todayReviewCount: 0, continueQuizzes: [] })
    analysesApi.fetchLearningPath.mockResolvedValue({
      steps: [
        { stage: 1, concept: { id: 35, name: '의존성 주입' }, status: 'LEARNED' },
        { stage: 2, concept: { id: 57, name: 'JWT 기반 인증' }, status: 'TODO' },
      ],
      nextConceptId: 57,
      total: 2,
      learned: 1,
    })
    const base = attempt()
    const allRight = attempt({
      score: 2,
      results: base.results.map((r) => ({ ...r, selectedIndex: r.answerIndex, correct: true })),
      reviewAdded: [],
    })
    const wrapper = await submitWith(allRight)

    expect(analysesApi.fetchLearningPath).toHaveBeenCalledWith(42)
    const items = wrapper.findAll('[data-next-actions] li')
    expect(items[0].find('[data-next="path"]').text()).toBe('학습 경로 다음: JWT 기반 인증')
    expect(items[0].find('a').attributes('href')).toBe('/concepts/57')
    // 경로 다음 개념이 있으면 막다른 길 대안(면접·다른 분석)은 보이지 않는다
    expect(wrapper.find('[data-next="interview"]').exists()).toBe(false)
  })

  it('UC-8 AC10 경로를 못 읽거나 다음 개념이 없으면 그 항목만 빠진다', async () => {
    learningApi.fetchLearningSummary.mockResolvedValue({ todayReviewCount: 4, continueQuizzes: [] })
    analysesApi.fetchLearningPath.mockRejectedValue(new Error('boom'))
    let wrapper = await submitWith(attempt())
    expect(wrapper.find('[data-next="path"]').exists()).toBe(false)
    expect(wrapper.find('[data-next="review"]').exists()).toBe(true)

    analysesApi.fetchLearningPath.mockResolvedValue({
      steps: [],
      nextConceptId: null,
      total: 0,
      learned: 0,
    })
    wrapper = await submitWith(attempt())
    expect(wrapper.find('[data-next="path"]').exists()).toBe(false)
    expect(wrapper.find('[data-next="review"]').exists()).toBe(true)
  })

  it('WP-7 AC15 점수는 올라가는 숫자 없이 role=status 안의 문장이다', async () => {
    const wrapper = await submitWith(attempt())

    const score = wrapper.get('[data-message="score"]')
    expect(score.text()).toBe('2문항 중 1문항 맞혔어요')
    expect(score.element.parentElement.getAttribute('role')).toBe('status')
    expect(score.element.parentElement.getAttribute('aria-live')).toBe('polite')
  })
})

describe('QuizView WP-7 틀린 문항만 다시 풀기·풀이 보존 (AC16·AC17)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    sessionStorage.clear()
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    challengesApi.fetchMyChallenges.mockResolvedValue(page([]))
    learningApi.fetchLearningSummary.mockResolvedValue({ continueQuizzes: [] })
  })

  it('AC16 ?only=22면 그 문항만 보이고 partial로 제출한다', async () => {
    quizzesApi.submitQuizAttempt.mockResolvedValue(
      attempt({ score: 1, total: 1, results: [{ ...attempt().results[1], correct: true }] }),
    )
    const { wrapper } = await mountAt(QuizView, '/analyses/42/quiz?only=22,999')
    await flushPromises()

    expect(wrapper.findAll('[data-question]').map((q) => q.attributes('data-question'))).toEqual([
      '22',
    ])
    expect(wrapper.find('[data-message="progress"]').text()).toContain('0/1 답함')
    await choose(wrapper, 22, 1)
    await submitButton(wrapper).trigger('click')
    await flushPromises()

    expect(quizzesApi.submitQuizAttempt).toHaveBeenCalledWith(
      3,
      [{ questionId: 22, selectedIndex: 1, confident: false }],
      { partial: true },
    )
    expect(wrapper.find('[data-message="score"]').text()).toBe('1문항 중 1문항 맞혔어요')
  })

  it('UX-17 AC39 틀린 문항을 다시 풀다가 뒤로 가면 풀던 답을 지우기 전에 묻는다', async () => {
    const { wrapper, router } = await mountQuiz()
    await router.push('/analyses/42/quiz?only=22')
    await flushPromises()
    await choose(wrapper, 22, 1)

    router.back()
    await vi.waitFor(() => expect(document.querySelector('[role="dialog"]')).not.toBeNull())
    expect(router.currentRoute.value.query.only).toBe('22')
    const stay = [...document.querySelectorAll('[role="dialog"] button')].find(
      (b) => b.textContent.trim() === '머물기',
    )
    stay.click()
    await flushPromises()
    expect(router.currentRoute.value.query.only).toBe('22')
    expect(wrapper.find('input[name="q-22"][value="1"]').element.checked).toBe(true)
    wrapper.unmount()
  })

  it('AC16 only의 문항이 퀴즈에 하나도 없으면 전체 문항이다', async () => {
    const { wrapper } = await mountAt(QuizView, '/analyses/42/quiz?only=abc,999')
    await flushPromises()

    expect(wrapper.findAll('[data-question]')).toHaveLength(2)
  })

  it('AC16 결과의 "틀린 n문항만 다시 풀기"를 누르면 그 문항만 남은 새 풀이가 된다', async () => {
    quizzesApi.submitQuizAttempt.mockResolvedValue(attempt())
    const { wrapper, router } = await mountQuiz()
    await choose(wrapper, 21, 0)
    await choose(wrapper, 22, 3)
    await submitButton(wrapper).trigger('click')
    await flushPromises()

    await router.push(wrapper.find('[data-next="wrong"]').attributes('href'))
    await flushPromises()

    expect(wrapper.find('[data-message="score"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-question]').map((q) => q.attributes('data-question'))).toEqual([
      '22',
    ])
  })

  it('AC17 고른 답·확신 체크는 sessionStorage에 남아 다시 열면 돌아오고, 제출하면 지운다', async () => {
    const first = await mountQuiz()
    await choose(first.wrapper, 21, 2)
    await first.wrapper.find('[data-question="21"] [data-confident]').setValue(true)
    expect(JSON.parse(sessionStorage.getItem('vibenote.quiz.0.3'))).toEqual({
      answers: { 21: 2 },
      confident: { 21: true },
    })
    first.wrapper.unmount()

    quizzesApi.submitQuizAttempt.mockResolvedValue(attempt())
    const { wrapper } = await mountQuiz()
    expect(wrapper.find('input[name="q-21"][value="2"]').element.checked).toBe(true)
    expect(wrapper.find('[data-question="21"] [data-confident]').element.checked).toBe(true)
    expect(wrapper.find('[data-message="progress"]').text()).toContain('1/2 답함')

    await choose(wrapper, 22, 3)
    await submitButton(wrapper).trigger('click')
    await flushPromises()
    expect(sessionStorage.getItem('vibenote.quiz.0.3')).toBeNull()
  })

  it('AC17 하나라도 답했고 제출 전에 다른 화면으로 가면 답이 이 탭에 잠시 남는다고 사실대로 묻고(강사 리뷰 15), 머물기면 남는다', async () => {
    const { wrapper, router } = await mountQuiz()
    await choose(wrapper, 21, 0)

    router.push('/dashboard')
    await flushPromises()

    const dialog = document.body.querySelector('[role="alertdialog"], [role="dialog"]')
    expect(dialog?.textContent).toContain('푼 답이 사라질 수 있어요')
    expect(dialog?.textContent).toContain('이 브라우저 탭에만 잠시 남아요')
    const stayButton = [...dialog.querySelectorAll('button')].find((b) =>
      b.textContent.includes('머물기'),
    )
    stayButton.click()
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42/quiz')
    wrapper.unmount()
  })

  it('리뷰16 "한 문항씩"으로 풀던 답을 이어 받고, 제출하면 지운다', async () => {
    sessionStorage.setItem(
      'vibenote.quiz.0.3',
      JSON.stringify({ answers: { 21: 2 }, confident: {}, index: 1, onlyIds: null }),
    )
    quizzesApi.submitQuizAttempt.mockResolvedValue(attempt())
    const { wrapper } = await mountQuiz()
    expect(wrapper.find('input[name="q-21"][value="2"]').element.checked).toBe(true)
    await choose(wrapper, 22, 3)
    await submitButton(wrapper).trigger('click')
    await flushPromises()
    expect(sessionStorage.getItem('vibenote.quiz.0.3')).toBeNull()
  })

  it('리뷰16 ?only=로 일부만 제출하면 낸 문항의 답만 지우고 풀던 나머지는 남긴다', async () => {
    sessionStorage.setItem(
      'vibenote.quiz.0.3',
      JSON.stringify({ answers: { 21: 2 }, confident: { 21: true }, index: 0, onlyIds: null }),
    )
    quizzesApi.submitQuizAttempt.mockResolvedValue(
      attempt({ score: 1, total: 1, results: [{ ...attempt().results[1], correct: true }] }),
    )
    const { wrapper } = await mountAt(QuizView, '/analyses/42/quiz?only=22')
    await flushPromises()
    await choose(wrapper, 22, 1)
    await submitButton(wrapper).trigger('click')
    await flushPromises()
    expect(JSON.parse(sessionStorage.getItem('vibenote.quiz.0.3'))).toEqual({
      answers: { 21: 2 },
      confident: { 21: true },
    })
  })

  it('AC17·AC19 제출이 QUIZ_400(문항이 바뀜)이면 퀴즈를 다시 불러오고 안내한다', async () => {
    quizzesApi.submitQuizAttempt.mockRejectedValue(
      apiError(400, { code: 'QUIZ_400', message: '모든 문항에 한 번씩 답해 주세요.' }),
    )
    const { wrapper } = await mountQuiz()
    await choose(wrapper, 21, 0)
    await choose(wrapper, 22, 1)
    await submitButton(wrapper).trigger('click')
    await flushPromises()

    expect(quizzesApi.fetchAnalysisQuiz).toHaveBeenCalledTimes(2)
    expect(wrapper.text()).toContain('문항이 바뀌었어요')
    expect(wrapper.find('input[name="q-21"][value="0"]').element.checked).toBe(true)
  })

  it('AC16 ?only=로 푼 문항을 또 틀려 같은 주소의 "틀린 문항만 다시 풀기"를 눌러도 새 풀이가 된다 (Codex P1)', async () => {
    quizzesApi.submitQuizAttempt.mockResolvedValue(
      attempt({ score: 0, total: 1, results: [attempt().results[1]] }),
    )
    const { wrapper } = await mountAt(QuizView, '/analyses/42/quiz?only=22')
    await flushPromises()
    await choose(wrapper, 22, 3)
    await submitButton(wrapper).trigger('click')
    await flushPromises()
    const link = wrapper.find('[data-next="wrong"]')
    expect(link.attributes('href')).toBe('/analyses/42/quiz?only=22')

    await link.trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-message="score"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="progress"]').text()).toContain('0/1 답함')
  })

  it('AC17 보존본은 로그인 사용자별로 나뉜다 (Codex P2)', async () => {
    const { wrapper } = await mountAt(QuizView, '/analyses/42/quiz', {
      beforeNavigate: () =>
        useAuthStore().setSession({
          accessToken: 'a',
          user: { id: 7, nickname: 'n', level: 'JUNIOR', role: 'USER' },
        }),
    })
    await flushPromises()
    await choose(wrapper, 21, 2)

    expect(sessionStorage.getItem('vibenote.quiz.7.3')).not.toBeNull()
    expect(sessionStorage.getItem('vibenote.quiz.0.3')).toBeNull()
  })
})

describe('QuizView 빨간 펜 채점 (NU-1f AC-F4)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    quizzesApi.submitQuizAttempt.mockResolvedValue(attempt())
    challengesApi.fetchMyChallenges.mockResolvedValue(page([]))
    learningApi.fetchLearningSummary.mockResolvedValue({ todayReviewCount: 0, continueQuizzes: [] })
  })
  afterEach(() => {
    vi.useRealTimers()
    restoreBrowserMocks()
  })

  async function submitted() {
    const { wrapper } = await mountQuiz()
    // 장면 4와 같은 선택자로 푼다: 문항마다 첫 label[data-choice]
    for (const q of wrapper.findAll('li[data-question]')) {
      await q.find('label[data-choice] input').setValue(true)
    }
    await wrapper.get('[data-action="submit"]').trigger('click')
    await flushPromises()
    return wrapper
  }

  const stroke = (el) => el.get('[data-role="pen-stroke"]').attributes('style')
  // 가운데 줄·밑줄(RedPen strike·underline)은 겉 상자를 왼→오로 잘라 펼친다(vn-wipe)
  const wipe = (el) => el.get('[data-role="pen-wipe"]').attributes('style') ?? ''

  it('NU1f AC-F4 제출하면 문항마다 ○·／ 빨간 펜과 내 답 줄긋기가 그려지고 "정답·오답·내 답" 글자가 함께 있다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    quizzesApi.submitQuizAttempt.mockResolvedValue(
      attempt({
        results: attempt().results.map((r) =>
          r.questionId === 22 ? { ...r, selectedIndex: 0 } : r,
        ),
      }),
    )
    const wrapper = await submitted()
    vi.advanceTimersByTime(300 + 350)
    await flushPromises()

    const [first, second] = wrapper.findAll('li[data-question]')
    const ok = first.get('[data-role="grade-pen"]')
    expect(ok.attributes('data-variant')).toBe('circle')
    expect(stroke(ok)).toContain('vn-draw')
    expect(first.get('[data-role="grade-text"]').text()).toMatch(/○\s*정답/)

    const bad = second.get('[data-role="grade-pen"]')
    expect(bad.attributes('data-variant')).toBe('slash')
    expect(stroke(bad)).toContain('vn-draw')
    expect(second.get('[data-role="grade-text"]').text()).toMatch(/／\s*오답/)
    const mine = second.get('[data-selected]')
    expect(wipe(mine.get('[data-variant="strike"]'))).toContain('vn-wipe')
    expect(mine.text()).toContain('내 답')
    expect(second.get('[data-answer]').text()).toContain('정답')
  })

  it('NU1f AC-F4 장면 4 선택자가 그대로다 (li[data-question]·label[data-choice]·submit·score·explanation)', async () => {
    const { wrapper } = await mountQuiz()
    expect(wrapper.findAll('li[data-question]')).toHaveLength(2)
    expect(wrapper.findAll('li[data-question]')[0].findAll('label[data-choice]')).toHaveLength(4)
    const wrapped = await submitted()
    expect(wrapped.find('[data-message="score"]').text()).toBe('2문항 중 1문항 맞혔어요')
    expect(wrapped.findAll('[data-part="explanation"]')).toHaveLength(2)
  })

  it('NU1f AC-F4 제출 뒤 점수 문장에 밑줄을 한 번 긋고, "다음에 할 일"은 오른쪽 aside에 있다', async () => {
    const wrapper = await submitted()
    const score = wrapper.get('[data-message="score"]')
    expect(score.get('[data-variant="underline"]').exists()).toBe(true)
    expect(wipe(score)).toContain('vn-wipe')
    const aside = wrapper.get('aside[data-section="quiz-next"]')
    expect(aside.attributes('aria-label')).toBe('다음에 할 일')
    expect(aside.find('[data-next-actions]').exists()).toBe(true)
  })

  it('AU-1 AC33 풀기 전에는 빈 오른쪽 열 없이 문항이 본문 폭을 다 쓴다 (UX-17)', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    const { wrapper } = await mountQuiz()
    const layout = wrapper.get('[data-role="quiz-layout"]').classes()
    expect(layout).not.toContain('lg:grid-cols-[minmax(0,1fr)_17.5rem]')
    expect(layout).toEqual(expect.arrayContaining(['w-full', 'grid-cols-1']))
  })

  it('NU1f AC-F4 1024 이상 "다음에 할 일" 칸은 17.5rem으로 고정해 글이 단어마다 꺾이지 않고, 헤더 아래에 붙는다', async () => {
    const wrapper = await submitted()
    const layout = wrapper.get('[data-role="quiz-layout"]').classes()
    expect(layout).toContain('lg:grid-cols-[minmax(0,1fr)_17.5rem]')
    expect(wrapper.get('aside[data-section="quiz-next"]').classes()).toContain('lg:top-18')
  })

  it('WP-7 AC14 NU1f AC-F4 "다음에 할 일"은 점수 아래에 온다: DOM에서 문항보다 앞이고, 1024 이상은 오른쪽 열에서 점수·문항 두 줄에 걸쳐 붙는다', async () => {
    const wrapper = await submitted()
    const aside = wrapper.get('aside[data-section="quiz-next"]')
    const score = wrapper.get('[data-message="score"]').element
    const firstQuestion = wrapper.get('li[data-question]').element
    const retry = wrapper.get('[data-action="retry-quiz"]').element
    const follows = (a, b) =>
      Boolean(a.compareDocumentPosition(b) & Node.DOCUMENT_POSITION_FOLLOWING)
    // 좁은 화면(한 열)에서는 DOM 순서대로 쌓인다: 점수 → 다음에 할 일 → 문항 → 다시 풀기
    expect(follows(score, aside.element)).toBe(true)
    expect(follows(aside.element, firstQuestion)).toBe(true)
    expect(follows(aside.element, retry)).toBe(true)
    // 1024 이상: 오른쪽 열에 점수·문항 두 줄을 걸쳐 둔다
    expect(aside.classes()).toEqual(
      expect.arrayContaining(['lg:col-start-2', 'lg:row-start-1', 'lg:row-span-2', 'lg:sticky']),
    )
  })

  it('NU1f AC-F4 제출 전에는 채점 표시도 다음에 할 일도 없다', async () => {
    const { wrapper } = await mountQuiz()
    expect(wrapper.find('[data-role="grade-pen"]').exists()).toBe(false)
    expect(wrapper.find('aside[data-section="quiz-next"]').exists()).toBe(false)
  })

  it('NU1f AC-G3 동작 줄이기면 제출하자마자 채점 표시·밑줄이 끝 상태로 보인다', async () => {
    mockMatchMedia(REDUCED)
    const wrapper = await submitted()
    const strokes = wrapper.findAll('[data-role="grade-pen"]').map((el) => stroke(el))
    expect(strokes).toHaveLength(2)
    for (const style of strokes) {
      expect(style).toContain('stroke-dashoffset: 0')
      expect(style).not.toContain('animation')
    }
    const wipes = [
      wipe(wrapper.get('[data-selected] [data-variant="strike"]')),
      wipe(wrapper.get('[data-message="score"]')),
    ]
    for (const style of wipes) {
      expect(style).not.toContain('clip-path')
      expect(style).not.toContain('animation')
    }
  })
})

describe('QuizView 근거 링크·뒤로 가기 (NU-3 AC4·AC30)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  const EVIDENCE = {
    path: 'src/study/StudyService.java',
    quote: 'studyMapper.insert(study);',
    fileId: 412,
    startLine: 31,
    endLine: 31,
  }

  async function submitAll(results) {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    quizzesApi.submitQuizAttempt.mockResolvedValue(attempt({ results }))
    const { wrapper } = await mountQuiz()
    await choose(wrapper, 21, 0)
    await choose(wrapper, 22, 3)
    await submitButton(wrapper).trigger('click')
    await flushPromises()
    return wrapper
  }

  it('AC4 결과가 나오면 개념 등장 위치를 한 번 받아, evidence가 없는 문항은 "개념이 나온 줄" 링크를 단다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [
        { concept: { id: 57 }, fileId: null, filePath: null, startLine: null, endLine: null },
        { concept: { id: 57 }, fileId: 9, filePath: 'src/auth/Jwt.java', startLine: 4, endLine: 8 },
      ],
      hiddenConcepts: [],
      pendingCount: 0,
    })
    const base = attempt().results
    const wrapper = await submitAll([
      { ...base[0], evidence: EVIDENCE },
      { ...base[1], evidence: null },
    ])

    expect(analysesApi.fetchAnalysisConcepts).toHaveBeenCalledTimes(1)
    expect(analysesApi.fetchAnalysisConcepts).toHaveBeenCalledWith(42)
    const first = wrapper.get('[data-question="21"] [data-part="evidence"]')
    expect(first.attributes('data-source')).toBe('evidence')
    expect(first.get('[data-action="open-evidence"]').attributes('href')).toBe(
      '/analyses/42/map?tab=files&file=412&lines=31',
    )
    const second = wrapper.get('[data-question="22"] [data-part="evidence"]')
    expect(second.attributes('data-source')).toBe('concept')
    expect(second.text()).toContain('개념이 나온 줄')
    expect(second.get('[data-action="open-evidence"]').attributes('href')).toBe(
      '/analyses/42/map?tab=files&file=9&lines=4-8',
    )
  })

  it('AC4 모든 문항에 evidence가 있으면 개념 위치를 부르지 않는다', async () => {
    const base = attempt().results
    await submitAll(base.map((r) => ({ ...r, evidence: EVIDENCE })))
    expect(analysesApi.fetchAnalysisConcepts).not.toHaveBeenCalled()
  })

  it('AC4 evidence도 개념 위치도 없으면(개념 조회 실패 포함) 링크가 없다', async () => {
    analysesApi.fetchAnalysisConcepts.mockRejectedValue(new Error('boom'))
    const base = attempt().results
    const wrapper = await submitAll(base.map((r) => ({ ...r, evidence: null })))
    expect(wrapper.find('[data-part="evidence"]').exists()).toBe(false)
    expect(wrapper.find('[data-part="explanation"]').exists()).toBe(true)
  })

  it('AC30 뒤로 가기는 "<분석 제목> 분석으로 돌아가기"이고 퀴즈 탭으로 간다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue({ id: 42, title: 'studymate', projectName: null })
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    const { wrapper } = await mountQuiz()

    expect(analysesApi.fetchAnalysis).toHaveBeenCalledWith(42, expect.anything())
    const back = wrapper.get('[data-action="back"]')
    expect(back.text()).toBe('studymate 분석으로 돌아가기')
    expect(back.attributes('href')).toBe('/analyses/42/learn?tab=quiz')
  })

  it('AC30 제목이 없으면 프로젝트 이름, 둘 다 없거나 조회에 실패하면 "분석으로 돌아가기"', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue({ id: 42, title: null, projectName: 'todo-app' })
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    const { wrapper } = await mountQuiz()
    expect(wrapper.get('[data-action="back"]').text()).toBe('todo-app 분석으로 돌아가기')
    wrapper.unmount()

    analysesApi.fetchAnalysis.mockRejectedValue(new Error('boom'))
    const failed = await mountQuiz()
    expect(failed.wrapper.get('[data-action="back"]').text()).toBe('분석으로 돌아가기')
  })

  it('AC30 팀·오답 노트에서 들어오면 분석 제목을 부르지 않고 원래 문구다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue(quiz())
    const { wrapper } = await mountAt(QuizView, '/analyses/42/quiz?from=wrong-notes')
    await flushPromises()
    expect(analysesApi.fetchAnalysis).not.toHaveBeenCalled()
    expect(wrapper.get('[data-action="back"]').text()).toBe('오답 노트로 돌아가기')
  })
})
