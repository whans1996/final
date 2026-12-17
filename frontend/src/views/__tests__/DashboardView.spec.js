import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import DashboardView from '@/views/dashboard/DashboardView.vue'
import * as reviewPlansApi from '@/api/reviewPlans'
import * as analysesApi from '@/api/analyses'
import * as recommendationsApi from '@/api/recommendations'
import * as challengesApi from '@/api/challenges'
import * as learningApi from '@/api/learning'
import { myChallenge } from '@/components/challenge/__tests__/fixtures'
import { recommendation } from '@/components/recommendation/__tests__/fixtures'
import { apiError, mountAt } from './viewTestUtils'
import * as aiUsageApi from '@/api/aiUsage'
import { usage } from '@/components/usage/__tests__/fixtures'
import * as jobsApi from '@/api/jobs'
import { jobMap, jobs } from '@/components/job/__tests__/fixtures'
import {
  REDUCED,
  mockIntersectionObserver,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/reviewPlans')
vi.mock('@/api/analyses')
vi.mock('@/api/recommendations')
vi.mock('@/api/challenges')
vi.mock('@/api/learning')
vi.mock('@/api/jobs')

function learningSummary(partial = {}) {
  return {
    learnedCount: 12,
    readCount: 3,
    wrongNoteCount: 4,
    quizAccuracy: 75,
    continueQuizzes: [
      {
        analysisId: 41,
        analysisTitle: '인증 흐름',
        quizId: 19,
        questionCount: 6,
        analysisCreatedAt: '2026-11-29T20:41:10+09:00',
      },
      {
        analysisId: 40,
        analysisTitle: '게시판',
        quizId: 18,
        questionCount: 5,
        analysisCreatedAt: '2026-11-28T20:41:10+09:00',
      },
      {
        analysisId: 39,
        analysisTitle: '제목 없는 분석',
        quizId: 17,
        questionCount: 4,
        analysisCreatedAt: '2026-11-27T20:41:10+09:00',
      },
    ],
    continueTotal: 5,
    todayReviewCount: 2,
    dailyGoal: 3,
    todayCount: 2,
    streak: 4,
    milestone: null,
    targetDate: null,
    plansBeforeTarget: null,
    nextConcept: null,
    ...partial,
  }
}

function concept(id) {
  return {
    id,
    name: `복습${id}`,
    category: 'spring',
    difficulty: 'JUNIOR',
    summary: '요약',
    avgRating: 0,
    wishCount: 0,
  }
}

function plan(id, planDate, status = 'TODO') {
  return { id, planDate, status, reason: 'WRONG', doneAt: null, concept: concept(100 + id) }
}

function plans(partial = {}) {
  return {
    today: '2026-11-20',
    from: '2026-11-20',
    to: '2026-11-26',
    overdue: [plan(1, '2026-11-18')],
    items: [plan(2, '2026-11-20'), plan(3, '2026-11-20', 'DONE'), plan(4, '2026-11-21')],
    ...partial,
  }
}

function analysis(id, partial = {}) {
  return {
    id,
    title: `분석${id}`,
    projectName: `project${id}`,
    status: 'DONE',
    progress: 100,
    level: 'JUNIOR',
    sourceType: 'ZIP',
    isPublic: false,
    createdAt: '2026-11-19T15:30:00+09:00',
    ...partial,
  }
}

async function mountView() {
  const mounted = await mountAt(DashboardView, '/dashboard')
  await flushPromises()
  return mounted
}

const section = (wrapper, name) => wrapper.find(`[data-section="${name}"]`)

// resetAllMocks 뒤에도 기본 사용량을 돌려주게 구현을 vi.fn에 둔다 (Vitest는 reset 때 원래 구현으로 되돌린다)
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

// F-28a: 남은 AI 횟수 store가 마운트 때 사용량을 부른다
beforeEach(() => {
  vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
})

describe('DashboardView (F-16 SC-04)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(plans())
    analysesApi.fetchAnalyses.mockResolvedValue({
      items: [analysis(9), analysis(8, { title: null, status: 'EXPLAINING' })],
      page: 1,
      size: 3,
      total: 2,
    })
    recommendationsApi.fetchRecommendations.mockResolvedValue({
      items: [recommendation(51), recommendation(52)],
    })
    challengesApi.fetchMyChallenges.mockResolvedValue({
      items: [myChallenge(7), myChallenge(6)],
      page: 1,
      size: 3,
      total: 2,
    })
    learningApi.fetchLearningSummary.mockResolvedValue(learningSummary())
    learningApi.fetchNcsProgress.mockResolvedValue([])
    learningApi.fetchLearningCalendar.mockResolvedValue({
      month: '2026-12',
      dailyGoal: 3,
      todayCount: 2,
      streak: 4,
      freezesLeft: 2,
      milestone: null,
      hasPrevious: false,
      days: [{ date: '2026-12-01', count: 3, status: 'MET' }],
    })
  })

  describe('WP-7 오늘 할 일', () => {
    afterEach(() => {
      vi.useRealTimers()
    })

    it('AC27 처음 시작 다음에 오늘 복습 수와 시작, 목표량 진행, 연속, 이번 달 달력이 보인다', async () => {
      const { wrapper } = await mountView()

      const panel = section(wrapper, 'today-panel')
      expect(panel.find('h2').text()).toBe('오늘 할 일')
      expect(panel.find('[data-today-review]').text()).toContain('오늘 복습 2개')
      expect(panel.find('[data-action="start-today"]').attributes('href')).toBe('/review')
      expect(panel.find('[data-goal]').text()).toContain('□ 2 / 3')
      expect(panel.find('[data-goal]').text()).toContain('4일')
      expect(learningApi.fetchLearningCalendar).toHaveBeenCalledTimes(1)
      expect(panel.find('table').exists()).toBe(true)
      expect(panel.find('[data-milestone]').exists()).toBe(false)
      expect(panel.find('[data-target]').exists()).toBe(false)
      expect(panel.find('[data-next-concept]').exists()).toBe(false)
      // 학습 현황과 같은 요청을 쓴다
      expect(learningApi.fetchLearningSummary).toHaveBeenCalledTimes(1)
    })

    it('AC27 오늘 복습이 없으면 시작 버튼이 없고 목표를 채웠으면 ■', async () => {
      learningApi.fetchLearningSummary.mockResolvedValue(
        learningSummary({ todayReviewCount: 0, todayCount: 3 }),
      )
      const { wrapper } = await mountView()

      const panel = section(wrapper, 'today-panel')
      expect(panel.find('[data-action="start-today"]').exists()).toBe(false)
      expect(panel.find('[data-goal]').text()).toContain('■ 3 / 3')
    })

    it('AC24 연속 7일이 된 날은 글자 배지 한 줄이 보인다', async () => {
      learningApi.fetchLearningSummary.mockResolvedValue(
        learningSummary({ streak: 7, todayCount: 3, milestone: 7 }),
      )
      const { wrapper } = await mountView()

      const badge = section(wrapper, 'today-panel').find('[data-milestone]')
      expect(badge.text()).toBe('7일 연속 학습했어요')
      expect(badge.find('[data-tone]').exists()).toBe(true)
    })

    it('UC-8 AC7 다음에 배울 개념이 있으면 카드 링크와 분석의 단계가 한 줄로 보인다', async () => {
      learningApi.fetchLearningSummary.mockResolvedValue(
        learningSummary({
          nextConcept: {
            analysisId: 42,
            analysisTitle: 'realworld',
            stage: 2,
            concept: concept(35),
            origin: 'PREREQ',
            filePath: null,
            lineHint: null,
          },
        }),
      )
      const { wrapper } = await mountView()

      const line = section(wrapper, 'today-panel').find('[data-next-concept]')
      expect(line.text()).toContain('다음에 배울 개념')
      expect(line.text()).toContain('복습35')
      expect(line.text()).toContain('realworld 분석의 2단계')
      expect(line.find('[data-action="next-concept"]').attributes('href')).toBe('/concepts/35')
    })

    it('AC25 면접일이 있으면 D-n과 그날까지 복습 수가 보인다', async () => {
      vi.useFakeTimers({ toFake: ['Date'] })
      vi.setSystemTime(new Date('2026-12-07T03:00:00Z'))
      learningApi.fetchLearningSummary.mockResolvedValue(
        learningSummary({ targetDate: '2026-12-15', plansBeforeTarget: 5 }),
      )
      const { wrapper } = await mountView()

      expect(section(wrapper, 'today-panel').find('[data-target]').text()).toBe(
        '면접까지 D-8 · 그날까지 복습 5개',
      )
    })
  })

  it('AC8 제목과 세 절을 각각 불러온다', async () => {
    const { wrapper } = await mountView()

    expect(wrapper.find('h1').text()).toBe('대시보드')
    expect(reviewPlansApi.fetchReviewPlans).toHaveBeenCalledWith()
    expect(analysesApi.fetchAnalyses).toHaveBeenCalledWith({ page: 1, size: 3 })
    expect(recommendationsApi.fetchRecommendations).toHaveBeenCalledWith({ size: 5 })
    expect(section(wrapper, 'today').exists()).toBe(true)
    expect(section(wrapper, 'recommendations').exists()).toBe(true)
    expect(section(wrapper, 'recent').exists()).toBe(true)
  })

  it('AC8 오늘 복습은 밀린 복습과 오늘 날짜의 TODO만 보여 준다', async () => {
    const { wrapper } = await mountView()
    const today = section(wrapper, 'today')

    expect(today.find('h2').text()).toBe('오늘 복습할 카드 2개')
    expect(today.findAll('[data-concept-id]').map((c) => c.attributes('data-concept-id'))).toEqual([
      '101',
      '102',
    ])
    expect(today.find('a[href="/review?tab=plans"]').text()).toBe('복습 계획 보기') // NU-3 AC10
  })

  it('WP-7 AC26·이슈466_AC5 처음 시작은 분석 요청 → 퀴즈(최근 퀴즈로 바로) 순서를 ■□로 보이고 카드 둘러보기는 선택이다', async () => {
    learningApi.fetchLearningSummary.mockResolvedValue(
      learningSummary({
        onboarding: { analyzed: true, quizzed: false, reviewed: false },
        continueQuizzes: [{ analysisId: 7, analysisTitle: 'todo-app', quizId: 3 }],
      }),
    )
    const { wrapper } = await mountView()

    const onboarding = section(wrapper, 'onboarding')
    expect(onboarding.find('h2').text()).toBe('처음 오셨네요')
    expect(onboarding.find('[data-step="analyze"]').text()).toBe('■1.내 코드 분석 요청 (했어요)')
    const quiz = onboarding.find('[data-step="quiz"]')
    expect(quiz.text()).toBe('□2.퀴즈 풀고 복습 시작')
    expect(quiz.find('a').attributes('href')).toBe('/analyses/7/quiz')
    const browse = onboarding.find('[data-step="browse"]')
    expect(browse.text()).toBe('선택 · 개념 카드 둘러보기')
    expect(browse.find('a').attributes('href')).toBe('/concepts')
  })

  it('이슈466_AC5 풀 퀴즈가 아직 없으면 퀴즈 단계는 내 분석 목록으로 간다', async () => {
    learningApi.fetchLearningSummary.mockResolvedValue(
      learningSummary({
        onboarding: { analyzed: true, quizzed: false, reviewed: false },
        continueQuizzes: [],
      }),
    )
    const { wrapper } = await mountView()

    expect(section(wrapper, 'onboarding').find('[data-step="quiz"] a').attributes('href')).toBe(
      '/analyses',
    )
  })

  it('WP-7 AC26 기록이 없으면 두 단계가 모두 □이고 분석 요청 링크가 있다', async () => {
    learningApi.fetchLearningSummary.mockResolvedValue(
      learningSummary({ onboarding: { analyzed: false, quizzed: false, reviewed: false } }),
    )
    const { wrapper } = await mountView()

    const onboarding = section(wrapper, 'onboarding')
    expect(onboarding.findAll('[data-done]')).toHaveLength(0)
    expect(onboarding.find('[data-step="analyze"] a').attributes('href')).toBe('/analyses/new')
  })

  it('WP-7 AC26 분석과 퀴즈를 끝냈으면 처음 시작 절이 없다', async () => {
    learningApi.fetchLearningSummary.mockResolvedValue(
      learningSummary({ onboarding: { analyzed: true, quizzed: true, reviewed: false } }),
    )
    const { wrapper } = await mountView()

    expect(section(wrapper, 'onboarding').exists()).toBe(false)
  })

  it('WP-7 AC26 오늘 복습 절은 다음 행동 버튼이 있다: 복습이 있으면 /review, 없으면 카드 둘러보기', async () => {
    const { wrapper } = await mountView()
    expect(section(wrapper, 'today').find('[data-action="start-review"]').attributes('href')).toBe(
      '/review',
    )

    reviewPlansApi.fetchReviewPlans.mockResolvedValue({ ...plans(), overdue: [], items: [] })
    const empty = await mountView()
    expect(
      section(empty.wrapper, 'today').find('[data-action="browse-concepts"]').attributes('href'),
    ).toBe('/concepts')
  })

  it('AC13(L-1b) 오늘 복습 절에 오답 노트 링크가 있다', async () => {
    const { wrapper } = await mountView()

    const link = section(wrapper, 'today').find('[data-action="wrong-notes"]')
    expect(link.text()).toBe('오답 노트')
    expect(link.attributes('href')).toBe('/review?tab=wrong')
  })

  it('AC8 오늘 복습이 5개를 넘으면 5개만 보이고 외 k개를 알린다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(
      plans({
        overdue: [1, 2, 3, 4].map((id) => plan(id, '2026-11-19')),
        items: [5, 6, 7].map((id) => plan(id, '2026-11-20')),
      }),
    )
    const { wrapper } = await mountView()
    const today = section(wrapper, 'today')

    expect(today.find('h2').text()).toBe('오늘 복습할 카드 7개')
    expect(today.findAll('[data-concept-id]')).toHaveLength(5)
    expect(today.find('[data-message="more"]').text()).toBe('외 2개')
  })

  it('AC8 오늘 복습이 없으면 안내 문구를 보여 준다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(
      plans({ overdue: [], items: [plan(3, '2026-11-20', 'DONE')] }),
    )
    const { wrapper } = await mountView()

    expect(section(wrapper, 'today').text()).toContain('오늘 복습할 카드가 없어요.')
  })

  it('AC8 맞춤 추천은 추천 카드를 보여 준다', async () => {
    const { wrapper } = await mountView()
    const recs = section(wrapper, 'recommendations')

    expect(recs.find('h2').text()).toBe('맞춤 추천')
    expect(recs.findAll('[data-concept-id]').map((c) => c.attributes('data-concept-id'))).toEqual([
      '51',
      '52',
    ])
  })

  it('AC8 최근 분석은 제목(없으면 프로젝트 이름)·상태·요청일과 링크를 보여 준다', async () => {
    const { wrapper } = await mountView()
    const recent = section(wrapper, 'recent')
    const rows = recent.findAll('[data-analysis-id]')

    expect(rows).toHaveLength(2)
    expect(rows[0].attributes('href')).toBe('/analyses/9')
    expect(rows[0].text()).toContain('분석9')
    expect(rows[0].text()).toContain('분석 완료')
    expect(rows[0].text()).toContain('11월 19일')
    expect(rows[1].text()).toContain('project8')
    expect(rows[1].text()).toContain('설명 생성 중')
    expect(recent.find('a[href="/analyses"]').text()).toBe('전체 보기')
  })

  it('AC8 최근 분석이 없으면 안내 문구와 분석 요청 링크를 보여 준다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue({ items: [], page: 1, size: 3, total: 0 })
    const { wrapper } = await mountView()
    const recent = section(wrapper, 'recent')

    expect(recent.text()).toContain('아직 분석한 코드가 없어요.')
    expect(recent.find('a[href="/analyses/new"]').text()).toBe('분석 요청')
  })

  it('AC8 한 절이 실패해도 다른 절은 보이고, 그 절만 다시 시도한다', async () => {
    reviewPlansApi.fetchReviewPlans
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '복습 오류' }))
      .mockResolvedValueOnce(plans())
    analysesApi.fetchAnalyses.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '분석 오류' }),
    )
    const { wrapper } = await mountView()

    expect(section(wrapper, 'today').find('[role="alert"]').text()).toBe('복습 오류')
    expect(section(wrapper, 'recent').find('[role="alert"]').text()).toBe('분석 오류')
    expect(section(wrapper, 'recommendations').findAll('[data-concept-id]')).toHaveLength(2)

    await section(wrapper, 'today').find('[data-action="retry-today"]').trigger('click')
    await flushPromises()

    expect(reviewPlansApi.fetchReviewPlans).toHaveBeenCalledTimes(2)
    expect(analysesApi.fetchAnalyses).toHaveBeenCalledTimes(1)
    expect(section(wrapper, 'today').findAll('[data-concept-id]')).toHaveLength(2)
  })

  it('AC8 불러오는 동안 절마다 로딩 문구를 보인다', async () => {
    reviewPlansApi.fetchReviewPlans.mockReturnValue(new Promise(() => {}))
    analysesApi.fetchAnalyses.mockReturnValue(new Promise(() => {}))
    recommendationsApi.fetchRecommendations.mockReturnValue(new Promise(() => {}))
    const { wrapper } = await mountView()

    expect(section(wrapper, 'today').text()).toContain('불러오는 중…')
    expect(section(wrapper, 'recent').text()).toContain('불러오는 중…')
    expect(section(wrapper, 'recommendations').text()).toContain('추천을 만드는 중…')
  })

  it('F-25 AC14 참여 중 챌린지 절은 진행 중 참여 챌린지 최대 3개와 D-n·달성도 바, 전체 보기를 보여 준다', async () => {
    const { wrapper } = await mountView()
    const challenges = section(wrapper, 'challenges')

    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledWith({
      status: 'ONGOING',
      page: 1,
      size: 3,
    })
    expect(challenges.find('h2').text()).toBe('참여 중 챌린지')
    expect(challenges.findAll('[data-challenge-id]').map((r) => r.attributes('href'))).toEqual([
      '/challenges/7',
      '/challenges/6',
    ])
    expect(challenges.findAll('[data-field="dday"]')).toHaveLength(2)
    expect(challenges.findAll('[role="progressbar"]')).toHaveLength(2)
    expect(challenges.find('[data-action="all-challenges"]').attributes('href')).toBe(
      '/challenges?status=MY',
    )
  })

  it('F-25 AC14 참여 중인 챌린지가 없으면 안내와 챌린지 둘러보기 링크', async () => {
    challengesApi.fetchMyChallenges.mockResolvedValue({ items: [], page: 1, size: 3, total: 0 })
    const { wrapper } = await mountView()
    const challenges = section(wrapper, 'challenges')

    expect(challenges.text()).toContain('참여 중인 챌린지가 없어요.')
    expect(challenges.find('[data-action="browse-challenges"]').attributes('href')).toBe(
      '/challenges',
    )
  })

  it('F-25 AC14 이 절만 실패하면 절 안에 메시지와 다시 시도, 다른 절은 그대로다', async () => {
    challengesApi.fetchMyChallenges.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '챌린지 오류' }),
    )
    const { wrapper } = await mountView()

    expect(section(wrapper, 'challenges').find('[role="alert"]').text()).toBe('챌린지 오류')
    expect(section(wrapper, 'today').find('[role="alert"]').exists()).toBe(false)
    expect(section(wrapper, 'recent').findAll('[data-analysis-id]')).toHaveLength(2)

    await section(wrapper, 'challenges').find('[data-action="retry-challenges"]').trigger('click')
    await flushPromises()

    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledTimes(2)
    expect(section(wrapper, 'challenges').findAll('[data-challenge-id]')).toHaveLength(2)
  })

  describe('L-1c', () => {
    it('AC14 학습 현황(학습함·읽음·정답률·오답 노트)과 이어서 학습 3개·외 n개를 한 요청으로 보여 준다', async () => {
      const { wrapper } = await mountView()

      expect(learningApi.fetchLearningSummary).toHaveBeenCalledTimes(1)
      const stats = section(wrapper, 'learning-stats')
      expect(stats.find('h2').text()).toBe('학습 현황')
      expect(stats.find('[data-stat="learned"] dd').text()).toBe('12')
      expect(stats.find('[data-stat="read"] dd').text()).toBe('3')
      expect(stats.find('[data-stat="accuracy"] dd').text()).toBe('75%')
      expect(stats.find('[data-action="stat-wrong-notes"]').text()).toBe('4개')
      expect(stats.find('[data-action="stat-wrong-notes"]').attributes('href')).toBe(
        '/review?tab=wrong',
      )

      const cont = section(wrapper, 'continue')
      expect(cont.find('h2').text()).toBe('이어서 학습')
      const rows = cont.findAll('[data-continue-analysis]')
      expect(rows.map((r) => r.attributes('data-continue-analysis'))).toEqual(['41', '40', '39'])
      expect(rows[0].text()).toContain('인증 흐름')
      expect(rows[0].find('[data-action="solve-quiz"]').attributes('href')).toBe(
        '/analyses/41/quiz',
      )
      expect(cont.find('[data-message="continue-more"]').text()).toBe('외 2개')
    })

    it('AC14 정답률이 null이면 "-", 안 푼 퀴즈가 없으면 "모든 퀴즈를 풀었어요"', async () => {
      learningApi.fetchLearningSummary.mockResolvedValue(
        learningSummary({ quizAccuracy: null, continueQuizzes: [], continueTotal: 0 }),
      )
      const { wrapper } = await mountView()

      expect(section(wrapper, 'learning-stats').find('[data-stat="accuracy"] dd').text()).toBe('-')
      expect(section(wrapper, 'continue').find('[data-message="continue-empty"]').text()).toBe(
        '모든 퀴즈를 풀었어요.',
      )
      expect(section(wrapper, 'continue').find('[data-message="continue-more"]').exists()).toBe(
        false,
      )
      // 분석이 있으면 분석 요청 링크는 없다
      expect(section(wrapper, 'continue').find('[data-action="new-analysis"]').exists()).toBe(false)
    })

    it('AC14 분석이 하나도 없으면 빈 이어서 학습에 분석 요청 링크가 보인다', async () => {
      analysesApi.fetchAnalyses.mockResolvedValue({ items: [], page: 1, size: 3, total: 0 })
      learningApi.fetchLearningSummary.mockResolvedValue(
        learningSummary({ continueQuizzes: [], continueTotal: 0 }),
      )
      const { wrapper } = await mountView()

      expect(
        section(wrapper, 'continue').find('[data-action="new-analysis"]').attributes('href'),
      ).toBe('/analyses/new')
    })

    it('NU-2 AC3 분석이 하나도 없으면 "모든 퀴즈를 풀었어요" 대신 빈 상태 문구가 보인다', async () => {
      analysesApi.fetchAnalyses.mockResolvedValue({ items: [], page: 1, size: 3, total: 0 })
      learningApi.fetchLearningSummary.mockResolvedValue(
        learningSummary({ continueQuizzes: [], continueTotal: 0 }),
      )
      const { wrapper } = await mountView()

      const cont = section(wrapper, 'continue')
      expect(cont.find('[data-message="continue-empty"]').exists()).toBe(false)
      expect(cont.text()).not.toContain('모든 퀴즈를 풀었어요')
      expect(cont.find('[data-message="continue-none"]').text()).toBe(
        '아직 푼 퀴즈가 없어요. 첫 분석을 요청하면 퀴즈가 만들어져요.',
      )
    })

    it('AC14 조회가 실패하면 오류와 다시 시도가 보이고, 누르면 다시 부른다', async () => {
      learningApi.fetchLearningSummary.mockRejectedValueOnce(
        apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
      )
      const { wrapper } = await mountView()
      const panel = section(wrapper, 'learning')

      expect(panel.find('[role="alert"]').text()).toContain('서버 오류')
      await panel.find('[role="alert"] button').trigger('click')
      await flushPromises()

      expect(learningApi.fetchLearningSummary).toHaveBeenCalledTimes(2)
      expect(section(wrapper, 'learning-stats').exists()).toBe(true)
    })
  })

  describe('K-2b', () => {
    const unit = (code, partial = {}) => ({
      code,
      name: `능력단위 ${code}`,
      level: 3,
      subClass: '응용SW엔지니어링',
      conceptCount: 4,
      learnedCount: 1,
      readCount: 0,
      wrongNoteCount: 0,
      progress: 25,
      ...partial,
    })

    it('AC10 능력단위별 이해도를 학습 현황과 따로 불러 진척 막대와 카드 목록 링크로 보여 준다', async () => {
      learningApi.fetchNcsProgress.mockResolvedValue([
        unit('A1', { progress: 0, learnedCount: 0, wrongNoteCount: 2 }),
        unit('B2'),
      ])
      const { wrapper } = await mountView()
      const panel = section(wrapper, 'ncs-progress')

      expect(learningApi.fetchNcsProgress).toHaveBeenCalledTimes(1)
      expect(panel.find('h2').text()).toBe('능력단위별 이해도')
      const rows = panel.findAll('[data-ncs-progress]')
      expect(rows.map((r) => r.attributes('data-ncs-progress'))).toEqual(['A1', 'B2'])
      expect(rows[0].find('[data-role="wrong-badge"]').text()).toBe('오답 2')
      expect(rows[1].find('[data-role="wrong-badge"]').exists()).toBe(false)
      expect(rows[1].find('[data-role="learned"]').text()).toBe('1/4장 학습')
      expect(rows[1].find('[data-role="bar"]').attributes('style')).toContain('width: 25%')
      expect(rows[0].find('[data-action="open-ncs-unit"]').attributes('href')).toBe(
        '/concepts?ncsUnit=A1',
      )
    })

    it('AC10 비어 있으면 안내 문구, 실패하면 이 절만 다시 시도', async () => {
      const { wrapper } = await mountView()
      expect(section(wrapper, 'ncs-progress').text()).toContain('아직 학습한 능력단위가 없어요.')

      learningApi.fetchNcsProgress.mockRejectedValueOnce(
        apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
      )
      const again = (await mountView()).wrapper
      const panel = section(again, 'ncs-progress')
      expect(panel.find('[role="alert"]').text()).toContain('서버 오류')
      expect(section(again, 'learning-stats').exists()).toBe(true)
      await panel.find('[role="alert"] button').trigger('click')
      await flushPromises()
      expect(section(again, 'ncs-progress').find('[role="alert"]').exists()).toBe(false)
    })
  })

  describe('NU-1e AC-E5 오늘 할 일 길', () => {
    afterEach(() => {
      restoreBrowserMocks()
      vi.useRealTimers()
    })

    const withAllStops = () =>
      learningSummary({
        targetDate: '2026-12-15',
        plansBeforeTarget: 5,
        nextConcept: {
          analysisId: 42,
          analysisTitle: 'realworld',
          stage: 2,
          concept: concept(35),
          origin: 'PREREQ',
          filePath: null,
          lineHint: null,
        },
      })

    it('NU1e AC-E5 오늘 할 일 4칸이 번호 역으로 이어진 길이고, 들어오면 선이 한 번 그려지고 빛 점이 한 번 지나간다', async () => {
      learningApi.fetchLearningSummary.mockResolvedValue(withAllStops())
      const { wrapper } = await mountView()

      const panel = wrapper.get('section[data-section="today-panel"]')
      const path = panel.get('[data-role="today-path"]')
      const stops = path.findAll('ol > li')
      expect(stops).toHaveLength(4)
      // 번호 역은 장식(aria-hidden)이고 1부터 차례로 붙는다
      expect(stops.map((li) => li.get('span[aria-hidden="true"]').text())).toEqual([
        '1',
        '2',
        '3',
        '4',
      ])
      const line = path.get('[data-role="today-path-line"]')
      expect(line.attributes('aria-hidden')).toBe('true')
      expect(line.attributes('style')).toContain('vn-rail-fill')
      const glow = path.get('[data-role="today-glow"]')
      expect(glow.element.closest('svg').getAttribute('aria-hidden')).toBe('true')
      const glowStyle = glow.attributes('style')
      expect(glowStyle).toContain('vn-glow-once')
      // 반복 없음: 한 번 지나가는 빛 점
      expect(glowStyle).not.toContain('infinite')
      expect(glowStyle).not.toContain('vn-glow-dot')
    })

    it('NU1e AC-E5 길이 화면에 들어오기 전에는 그리지 않고, 들어오면 그린다', async () => {
      const observers = mockIntersectionObserver()
      const { wrapper } = await mountView()

      const path = section(wrapper, 'today-panel').get('[data-role="today-path"]')
      expect(path.get('[data-role="today-path-line"]').attributes('style')).toContain('scaleX(0)')
      expect(path.find('[data-role="today-glow"]').exists()).toBe(false)

      const io = observers.find((o) => o.targets.has(path.element))
      io.emit(true)
      await flushPromises()
      expect(path.get('[data-role="today-path-line"]').attributes('style')).toContain(
        'vn-rail-fill',
      )
      expect(path.find('[data-role="today-glow"]').exists()).toBe(true)
    })

    it('NU1e AC-E5 동작 줄이기면 길이 다 그려진 채로 보이고 빛 점이 없다', async () => {
      mockMatchMedia(REDUCED)
      learningApi.fetchLearningSummary.mockResolvedValue(withAllStops())
      const { wrapper } = await mountView()

      const path = section(wrapper, 'today-panel').get('[data-role="today-path"]')
      expect(path.get('[data-role="today-path-line"]').attributes('style')).toBeUndefined()
      expect(path.find('[data-role="today-glow"]').exists()).toBe(false)
    })

    it('NU1e AC-E5 기존 선택자(today-panel, start-today·start-review·next-concept·wrong-notes)를 그대로 둔다', async () => {
      learningApi.fetchLearningSummary.mockResolvedValue(withAllStops())
      const { wrapper } = await mountView()

      const panel = wrapper.get('section[data-section="today-panel"]')
      expect(panel.find('[data-action="start-today"]').attributes('href')).toBe('/review')
      expect(panel.find('[data-action="next-concept"]').attributes('href')).toBe('/concepts/35')
      expect(wrapper.find('[data-action="start-review"]').attributes('href')).toBe('/review')
      expect(wrapper.find('[data-action="wrong-notes"]').attributes('href')).toBe(
        '/review?tab=wrong',
      )
    })

    it('NU1e AC-E5 달력은 그림(aria-hidden)이고 문장 요약을 따로 둔다', async () => {
      vi.useFakeTimers({ toFake: ['Date'] })
      vi.setSystemTime(new Date('2026-12-07T03:00:00Z'))
      const { wrapper } = await mountView()

      const panel = section(wrapper, 'today-panel')
      expect(panel.get('table').attributes('aria-hidden')).toBe('true')
      expect(panel.get('[data-calendar-summary]').text()).toBe(
        '12월에 목표를 채운 날은 1일이에요. 오늘은 아직 채우지 않았어요.',
      )
    })
  })
})

describe('DashboardView 직무 역량 지도 (WP-8 AC22)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    learningApi.fetchNcsProgress.mockResolvedValue([])
    jobsApi.fetchJobs.mockResolvedValue(jobs())
    jobsApi.fetchJobMap.mockResolvedValue(jobMap())
  })

  it('AC22 능력단위별 이해도 아래에 직무 역량 지도 절이 있다', async () => {
    const { wrapper } = await mountView()

    const sections = wrapper.findAll('[data-section]').map((s) => s.attributes('data-section'))
    expect(sections.indexOf('job-map-card')).toBeGreaterThan(sections.indexOf('ncs-progress'))
    const card = section(wrapper, 'job-map-card')
    expect(card.find('h2').text()).toBe('직무 역량 지도')
    expect(card.findAll('[data-station]')).toHaveLength(4)
  })

  it('AC22 직무 지도가 실패해도 다른 절은 그대로 보인다', async () => {
    jobsApi.fetchJobMap.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(plans())

    const { wrapper } = await mountView()

    expect(section(wrapper, 'job-map-card').find('[role="alert"]').text()).toContain('서버 오류')
    expect(section(wrapper, 'today').find('[role="alert"]').exists()).toBe(false)
  })
})
