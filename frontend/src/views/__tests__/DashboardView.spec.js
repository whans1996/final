import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import DashboardView from '@/views/dashboard/DashboardView.vue'
import * as reviewPlansApi from '@/api/reviewPlans'
import * as analysesApi from '@/api/analyses'
import * as recommendationsApi from '@/api/recommendations'
import * as challengesApi from '@/api/challenges'
import * as learningApi from '@/api/learning'
import * as usersApi from '@/api/users'
import { myChallenge } from '@/components/challenge/__tests__/fixtures'
import { recommendation } from '@/components/recommendation/__tests__/fixtures'
import { apiError, mountAt } from './viewTestUtils'
import * as aiUsageApi from '@/api/aiUsage'
import { usage } from '@/components/usage/__tests__/fixtures'
import * as jobsApi from '@/api/jobs'
import * as careerApi from '@/api/career'
import * as onboardingApi from '@/api/onboarding'
import { resetCoachState } from '@/components/onboarding/useCoachMarks'
import { jobMap, jobs } from '@/components/job/__tests__/fixtures'
import { resetJourneys } from '@/composables/useJourney'
import { useAuthStore } from '@/stores/auth'

vi.mock('@/api/reviewPlans')
vi.mock('@/api/analyses')
vi.mock('@/api/recommendations')
vi.mock('@/api/challenges')
vi.mock('@/api/learning')
vi.mock('@/api/jobs')
vi.mock('@/api/users')
vi.mock('@/api/career')
vi.mock('@/api/onboarding')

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

function learningSummary(partial = {}) {
  return {
    learnedCount: 12,
    readCount: 3,
    wrongNoteCount: 4,
    quizAccuracy: 75,
    continueQuizzes: [
      { analysisId: 41, analysisTitle: '인증 흐름', quizId: 19, questionCount: 6 },
      { analysisId: 40, analysisTitle: '게시판', quizId: 18, questionCount: 5 },
      { analysisId: 39, analysisTitle: '제목 없는 분석', quizId: 17, questionCount: 4 },
    ],
    continueTotal: 5,
    todayReviewCount: 2,
    dailyGoal: 3,
    todayCount: 2,
    streak: 4,
    milestone: null,
    targetDate: null,
    plansBeforeTarget: null,
    nextConcept: {
      analysisId: 42,
      analysisTitle: 'realworld',
      stage: 2,
      concept: concept(35),
      origin: 'PREREQ',
      filePath: null,
      lineHint: null,
    },
    onboarding: {
      analyzed: true,
      quizzed: true,
      reviewed: true,
      flowRead: true,
      flowExplained: true,
      reviewDone: true,
    },
    explainableFlows: { explained: 2, goal: 5 },
    quizAccuracy14d: 80,
    reviewRetention14d: null,
    freezesLeft: 1,
    ...partial,
  }
}

const NEW_MEMBER = {
  todayReviewCount: 0,
  todayCount: 0,
  streak: 0,
  learnedCount: 0,
  readCount: 0,
  wrongNoteCount: 0,
  quizAccuracy: null,
  nextConcept: null,
  continueQuizzes: [],
  continueTotal: 0,
  onboarding: {
    analyzed: false,
    quizzed: false,
    reviewed: false,
    flowRead: false,
    flowExplained: false,
    reviewDone: false,
  },
  explainableFlows: { explained: 0, goal: 5 },
  quizAccuracy14d: null,
  reviewRetention14d: null,
  freezesLeft: 2,
}

function readinessProject(projectId, partial = {}) {
  return {
    projectId,
    projectName: `project${projectId}`,
    analysisId: 100 + projectId,
    analysisStatus: 'DONE',
    questionCount: 8,
    answeredCount: 5,
    goodCount: 2,
    ...partial,
  }
}

/** UX-7 AC86 목표 직무 준비도 응답 */
function careerReadiness(partial = {}) {
  return {
    set: true,
    jobRole: 'BACKEND',
    jobRoleName: '백엔드',
    company: null,
    interviewDate: null,
    posting: { hasPosting: false, total: 0, ready: 0, proven: 0, keywords: [] },
    tracks: [],
    ...partial,
  }
}

async function mountView(path = '/dashboard') {
  // 대시보드는 회원 화면이다 (학습 길 진행은 회원별로만 묻는다)
  const mounted = await mountAt(DashboardView, path, {
    beforeNavigate: () =>
      useAuthStore().setSession({
        accessToken: 'access-1',
        user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
      }),
  })
  await flushPromises()
  return mounted
}

const section = (wrapper, name) => wrapper.find(`[data-section="${name}"]`)

/** "기록 더 보기"를 펼친다 (details toggle) */
async function openMore(wrapper) {
  const details = wrapper.get('details[data-section="more-records"]')
  details.element.open = true
  await details.trigger('toggle')
  await flushPromises()
}

/** 화면 바로 아래 구역 (h1 제외) */
const topSections = (wrapper) =>
  [...wrapper.element.querySelectorAll('[data-section]')]
    .filter((el) => !el.parentElement.closest('[data-section]'))
    .map((el) => `${el.tagName.toLowerCase()}:${el.getAttribute('data-section')}`)

// resetAllMocks 뒤에도 기본 사용량을 돌려주게 구현을 vi.fn에 둔다 (Vitest는 reset 때 원래 구현으로 되돌린다)
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

beforeEach(() => {
  vi.resetAllMocks()
  resetJourneys()
  // UX-7 AC62: 기본은 학습 길이 없어 예전 이어서 하기(퀴즈·개념)로 돌아간다
  analysesApi.fetchJourney.mockRejectedValue(
    apiError(404, { code: 'ANALYSIS_404', message: '없음' }),
  )
  vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
  recommendationsApi.fetchRecommendations.mockResolvedValue({
    items: [recommendation(51), recommendation(52)],
  })
  challengesApi.fetchMyChallenges.mockResolvedValue({
    items: [myChallenge(7), myChallenge(6)],
    page: 1,
    size: 3,
    total: 2,
  })
  localStorage.clear()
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
  usersApi.fetchInterviewReadiness.mockResolvedValue({
    projects: [
      readinessProject(1),
      readinessProject(2, { questionCount: 0, analysisStatus: 'EXPLAINING' }),
    ],
  })
  jobsApi.fetchJobs.mockResolvedValue(jobs())
  jobsApi.fetchJobMap.mockResolvedValue(jobMap())
  careerApi.fetchCareerGoal.mockResolvedValue({ set: true, jobRole: 'BACKEND' })
  careerApi.fetchCareerReadiness.mockResolvedValue(careerReadiness())
  resetCoachState()
  onboardingApi.fetchOnboarding.mockResolvedValue({
    welcomeDoneAt: null,
    hasProject: null,
    coachSeen: [],
  })
})

describe('DashboardView (NU-3 C3 대시보드 3구역)', () => {
  it('UX-7 AC1·AC4 이어서 하기 카드가 첫 구역이고 퀴즈를 가리키며, 분석이 있으면 새 프로젝트 분석 버튼이 보인다', async () => {
    const { wrapper } = await mountView()
    const card = wrapper.get('[data-section="continue-card"] [data-role="continue-card"]')
    expect(card.text()).toContain('이어서 하기')
    expect(card.get('[data-action="continue"]').attributes('href')).toMatch(
      /^\/analyses\/\d+\/quiz$/,
    )
    expect(wrapper.get('[data-action="dashboard-new-analysis"]').attributes('href')).toBe(
      '/analyses/new',
    )
  })

  it('UX-7 AC62 이어서 하기는 최근 끝난 분석(내 프로젝트 첫 DONE 행)의 학습 길 다음 할 일을 주 버튼으로 보인다', async () => {
    analysesApi.fetchJourney.mockImplementation(async (id) => ({
      read: { done: true },
      organize: { done: true },
      solve: { done: true },
      speak: { done: false },
      next: { kind: 'INTERVIEW', targetId: null, name: null },
      analysisId: id,
    }))
    const { wrapper } = await mountView()

    const card = wrapper.get('[data-section="continue-card"] [data-role="continue-card"]')
    expect(card.attributes('data-kind')).toBe('journey')
    expect(card.text()).toContain('project1')
    expect(card.get('[data-role="continue-what"]').text()).toBe('내 코드로 말해 볼 차례예요')
    const button = card.get('[data-action="continue"]')
    expect(button.text()).toBe('면접 질문에 답해 보기')
    expect(button.attributes('href')).toBe('/analyses/101/talk')
    // 내 프로젝트 행과 같은 분석이라 한 번만 부른다
    expect(analysesApi.fetchJourney.mock.calls.map((c) => c[0])).toEqual([101])
  })

  it('UX-8 AC48 학습 길 다음 할 일이 흐름 단원이면 이어서 하기가 그 흐름(?flow=)으로 간다', async () => {
    analysesApi.fetchJourney.mockImplementation(async (id) => ({
      read: { done: true },
      organize: { done: false },
      solve: { done: false },
      speak: { done: false },
      next: { kind: 'FLOW_UNIT', unitId: 9, title: '로그인', stage: 'CHECK' },
      analysisId: id,
    }))
    const { wrapper } = await mountView()

    const card = wrapper.get('[data-section="continue-card"] [data-role="continue-card"]')
    expect(card.get('[data-role="continue-what"]').text()).toBe('로그인 흐름, 확인할 차례예요')
    // UX-18: 흐름 이름은 제목이 말하고 버튼은 할 일만 적는다
    const button = card.get('[data-action="continue"]')
    expect(button.text()).toBe('확인 문제 풀기')
    expect(button.attributes('href')).toBe('/analyses/101/learn/9')
  })

  it('UX-7 AC62 끝난 분석이 내 프로젝트에 없으면 학습 현황의 가장 최근 분석 학습 길을 쓴다', async () => {
    usersApi.fetchInterviewReadiness.mockResolvedValue({
      projects: [readinessProject(1, { analysisStatus: 'EXPLAINING' })],
    })
    analysesApi.fetchJourney.mockImplementation(async () => ({
      read: { done: false },
      organize: { done: false },
      solve: { done: false },
      speak: { done: false },
      next: { kind: 'TOUR', targetId: null, name: null },
    }))
    const { wrapper } = await mountView()

    // 퀴즈 41·다음 개념 42 중 더 최근인 42
    expect(analysesApi.fetchJourney).toHaveBeenCalledWith(42)
    const button = wrapper.get('[data-action="continue"]')
    expect(button.text()).toBe('코드 지도 따라 읽기')
    expect(button.attributes('href')).toBe('/analyses/42/map?tab=structure&tour=1')
  })

  it('UX-7 AC62 학습 길을 못 불러오면 예전처럼 이어 풀 퀴즈를 가리킨다', async () => {
    const { wrapper } = await mountView()

    const card = wrapper.get('[data-role="continue-card"]')
    expect(card.attributes('data-kind')).toBe('quiz')
    expect(card.get('[data-action="continue"]').attributes('href')).toBe('/analyses/41/quiz')
  })

  it('FR-1g AC85 UX18 AC8 구역이 이어서 하기 → 이번 주 → 주 지표 → 오늘의 길 → 내 프로젝트 → 기록 더 보기(기본 접힘)다', async () => {
    const { wrapper } = await mountView()

    expect(wrapper.find('h1').text()).toBe('내 길')
    expect(topSections(wrapper)).toEqual([
      'section:continue-card',
      'section:streak',
      'section:explainable-flows',
      'section:today-panel',
      'section:my-projects',
      'details:more-records',
    ])
    // 나머지(왜이코드 길·직무 준비도)는 접힘 안에 있다
    expect(wrapper.find('[data-section="career-readiness"]').exists()).toBe(false)
    const more = wrapper.get('details[data-section="more-records"]')
    expect(more.element.open).toBe(false)
    expect(more.get('summary').text()).toContain('기록 더 보기')
    // 지난 구역(오늘 복습할 카드·최근 분석)은 없다
    expect(section(wrapper, 'today').exists()).toBe(false)
    expect(section(wrapper, 'recent').exists()).toBe(false)
    expect(reviewPlansApi.fetchReviewPlans).not.toHaveBeenCalled()
    expect(analysesApi.fetchAnalyses).not.toHaveBeenCalled()
  })

  it('FR-1g AC78·AC80 주 지표는 "설명할 수 있는 흐름 n/5"이고 아래에 최근 14일 정답률·복습 유지율이 있다', async () => {
    const { wrapper } = await mountView()

    const card = section(wrapper, 'explainable-flows')
    expect(card.find('h2').text()).toBe('설명할 수 있는 흐름')
    expect(card.get('[data-field="explained"]').text()).toBe('2/5')
    expect(card.get('[role="progressbar"]').attributes('aria-valuetext')).toBe(
      '설명할 수 있는 흐름 2개 / 목표 5개',
    )
    expect(card.get('[data-stat="quiz-accuracy-14d"]').text()).toContain('80%')
    expect(card.get('[data-stat="review-retention-14d"]').text()).toContain('-')
    // 읽은 양은 주 지표에 쓰지 않는다
    expect(card.text()).not.toContain('읽음')
    expect(card.find('[data-field="first-goal-met"]').exists()).toBe(false)
  })

  it('FR-1g AC79 5개를 채우면 "5/5 달성"과 다음 목표 10이 보인다', async () => {
    learningApi.fetchLearningSummary.mockResolvedValue(
      learningSummary({ explainableFlows: { explained: 6, goal: 10 } }),
    )
    const { wrapper } = await mountView()

    const card = section(wrapper, 'explainable-flows')
    expect(card.get('[data-field="first-goal-met"]').text()).toBe('5/5 달성')
    expect(card.get('[data-field="explained"]').text()).toBe('6/10')
    expect(card.text()).toContain('다음 목표 10개')
  })

  it('FR-1g AC83 흐름 완료 축하는 지난번보다 설명한 흐름이 늘었을 때만 한 번 보인다', async () => {
    localStorage.removeItem('vibenote.dashboard.explainedFlows.1')
    const first = await mountView()
    // 첫 방문은 남기기만 한다
    expect(first.wrapper.find('[data-celebrate="flow"]').exists()).toBe(false)
    first.wrapper.unmount()

    learningApi.fetchLearningSummary.mockResolvedValue(
      learningSummary({ explainableFlows: { explained: 3, goal: 5 } }),
    )
    const second = await mountView()
    expect(second.wrapper.get('[data-celebrate="flow"]').text()).toContain('흐름을 하나 더')
    second.wrapper.unmount()

    const third = await mountView()
    expect(third.wrapper.find('[data-celebrate="flow"]').exists()).toBe(false)
    localStorage.removeItem('vibenote.dashboard.explainedFlows.1')
  })

  it('FR-1g AC82·AC83 연속 기록 카드는 연속 n일과 이번 달 남은 쉼이고, 축하는 7일만이다', async () => {
    const { wrapper } = await mountView()
    const card = section(wrapper, 'streak')
    expect(card.get('[data-field="streak"]').text()).toBe('연속 4일')
    expect(card.get('[data-stat="freezes-left"]').text()).toContain('1개')
    expect(card.find('[data-milestone]').exists()).toBe(false)
    wrapper.unmount()

    learningApi.fetchLearningSummary.mockResolvedValue(learningSummary({ streak: 7, milestone: 7 }))
    const seven = await mountView()
    expect(section(seven.wrapper, 'streak').get('[data-milestone]').text()).toBe(
      '7일 연속 학습했어요',
    )
  })

  it('FR-1g AC86 시연 장면 6 선택자 section[data-section=today-panel]이 그대로다', async () => {
    const { wrapper } = await mountView()
    expect(wrapper.find('section[data-section="today-panel"]').exists()).toBe(true)
  })

  it('AC14 오늘의 길과 내 프로젝트만 처음에 불러오고, 기록 더 보기는 펼칠 때 불러온다', async () => {
    const { wrapper } = await mountView()

    expect(learningApi.fetchLearningSummary).toHaveBeenCalledTimes(1)
    expect(usersApi.fetchInterviewReadiness).toHaveBeenCalledTimes(1)
    expect(challengesApi.fetchMyChallenges).not.toHaveBeenCalled()
    expect(learningApi.fetchNcsProgress).not.toHaveBeenCalled()
    // UX-18: "이번 주" 일곱 칸이 이번 주가 걸친 달만 부른다. 달력 절은 펼칠 때
    const weekCalls = learningApi.fetchLearningCalendar.mock.calls.length
    expect(section(wrapper, 'calendar').exists()).toBe(false)
    expect(recommendationsApi.fetchRecommendations).not.toHaveBeenCalled()
    expect(jobsApi.fetchJobMap).not.toHaveBeenCalled()
    expect(section(wrapper, 'challenges').exists()).toBe(false)

    await openMore(wrapper)

    const more = wrapper.get('details[data-section="more-records"]')
    const inside = more.findAll('[data-section]').map((s) => s.attributes('data-section'))
    for (const name of [
      'learning',
      'calendar',
      'ai-usage-panel',
      'ncs-progress',
      'job-map-card',
      'challenges',
      'recommendations',
    ]) {
      expect(inside).toContain(name)
    }
    expect(more.get('#job-map').attributes('data-section')).toBe('job-map-card')
    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledTimes(1)
    expect(learningApi.fetchNcsProgress).toHaveBeenCalledTimes(1)
    expect(learningApi.fetchLearningCalendar).toHaveBeenCalledTimes(weekCalls + 1)
    expect(recommendationsApi.fetchRecommendations).toHaveBeenCalledWith({ size: 5 })
    // 학습 현황은 오늘의 길과 같은 응답을 쓴다
    expect(learningApi.fetchLearningSummary).toHaveBeenCalledTimes(1)

    // 접었다 다시 펼쳐도 다시 부르지 않는다
    more.element.open = false
    await more.trigger('toggle')
    await openMore(wrapper)
    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledTimes(1)
  })

  it('AC14 주소가 #job-map이면 기록 더 보기를 펼친 채로 열어 직무 역량 지도로 간다', async () => {
    const { wrapper } = await mountView('/dashboard#job-map')

    const more = wrapper.get('details[data-section="more-records"]')
    expect(more.element.open).toBe(true)
    expect(more.find('#job-map').exists()).toBe(true)
    expect(jobsApi.fetchJobMap).toHaveBeenCalledTimes(1)
  })

  it('AC15 분석이 0개인 새 회원은 오늘의 길이 체크리스트이고 주 버튼은 "내 코드 분석 요청" 하나, 0만 있는 칸이 없다', async () => {
    learningApi.fetchLearningSummary.mockResolvedValue(learningSummary(NEW_MEMBER))
    usersApi.fetchInterviewReadiness.mockResolvedValue({ projects: [] })
    const { wrapper } = await mountView()

    const today = section(wrapper, 'today-panel')
    expect(today.get('[data-part="onboarding"]').text()).toContain('첫 여정 5칸')
    // 0만 있는 주 지표·연속 기록도 그리지 않는다
    expect(section(wrapper, 'explainable-flows').exists()).toBe(false)
    expect(section(wrapper, 'streak').exists()).toBe(false)
    // 화면 전체에서 주 버튼은 하나다 (내 프로젝트 빈 상태는 글자 링크)
    const primary = wrapper.findAll('[data-variant="primary"]')
    expect(primary).toHaveLength(1)
    expect(primary[0].text()).toBe('내 코드 분석 요청')
    expect(primary[0].attributes('href')).toBe('/analyses/new')
    // 0만 있는 칸: 오늘 복습 0개·0/3·연속 0일 (기록 더 보기는 접혀 있다)
    expect(wrapper.find('[data-today-review]').exists()).toBe(false)
    expect(wrapper.find('[data-goal]').exists()).toBe(false)
    expect(wrapper.find('[role="progressbar"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('연속 0일')
    expect(wrapper.text()).not.toContain('오늘 복습 0개')
    expect(section(wrapper, 'my-projects').text()).toContain('첫 분석을 요청해 보세요')
  })

  it('AC16 분석이 있으면 오늘의 길은 복습 시작 → 오늘 진행 막대 → 다음 개념 한 줄이고, 따로 된 복습 카드 묶음이 없다', async () => {
    const { wrapper } = await mountView()

    const today = wrapper.get('section[data-section="today-panel"]')
    expect(today.find('h2').text()).toBe('오늘의 길')
    expect(today.find('[data-part="onboarding"]').exists()).toBe(false)
    expect(today.get('[data-action="start-review"]').attributes('href')).toBe('/review')
    expect(today.get('[data-goal]').text()).toContain('오늘 2개 했어요 / 목표 3개')
    expect(today.get('[data-goal] [role="progressbar"]').attributes('aria-valuenow')).toBe('2')
    expect(today.get('[data-action="next-concept"]').attributes('href')).toBe('/concepts/35')
    expect(today.findAll('[data-concept-id]')).toHaveLength(0)
  })

  it('AC16 오늘 복습이 0이면 "오늘 복습할 카드가 없어요"이고 시작 버튼이 없다', async () => {
    learningApi.fetchLearningSummary.mockResolvedValue(learningSummary({ todayReviewCount: 0 }))
    const { wrapper } = await mountView()

    const today = section(wrapper, 'today-panel')
    expect(today.get('[data-today-review]').text()).toContain('오늘 복습할 카드가 없어요') // AU-1 AC59
    expect(today.find('[data-action="start-review"]').exists()).toBe(false)
  })

  it('AC17 내 프로젝트 구역은 설명 준비도 행과 면접 연습 링크를 보인다', async () => {
    usersApi.fetchInterviewReadiness.mockResolvedValue({
      projects: [readinessProject(1), readinessProject(2, { questionCount: 0 })],
    })
    const { wrapper } = await mountView()

    const projects = wrapper.get('section[data-section="my-projects"]')
    expect(usersApi.fetchInterviewReadiness.mock.calls[0][0]).toEqual({ limit: 10 })
    expect(projects.findAll('[data-project-row]')).toHaveLength(2)
    expect(projects.get('[data-action="practice-interview"]').attributes('href')).toBe(
      '/projects/1/interview',
    )
    expect(projects.get('[data-action="make-questions"]').attributes('href')).toBe(
      '/projects/2/interview',
    )
  })

  it('AC14·AC17 한 구역이 실패해도 다른 구역은 보이고, 그 구역만 다시 시도한다', async () => {
    learningApi.fetchLearningSummary
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '학습 오류' }))
      .mockResolvedValueOnce(learningSummary())
    usersApi.fetchInterviewReadiness.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '준비도 오류' }),
    )
    const { wrapper } = await mountView()

    expect(section(wrapper, 'today-panel').get('[role="alert"]').text()).toBe('학습 오류')
    expect(section(wrapper, 'my-projects').get('[role="alert"]').text()).toBe('준비도 오류')

    await section(wrapper, 'today-panel').get('[data-action="retry-today-panel"]').trigger('click')
    await flushPromises()

    expect(learningApi.fetchLearningSummary).toHaveBeenCalledTimes(2)
    expect(usersApi.fetchInterviewReadiness).toHaveBeenCalledTimes(1)
    expect(section(wrapper, 'today-panel').find('[role="alert"]').exists()).toBe(false)
    expect(section(wrapper, 'my-projects').find('[role="alert"]').exists()).toBe(true)
  })

  it('AC16 불러오는 동안 구역마다 로딩 문구를 보인다', async () => {
    learningApi.fetchLearningSummary.mockReturnValue(new Promise(() => {}))
    usersApi.fetchInterviewReadiness.mockReturnValue(new Promise(() => {}))
    const { wrapper } = await mountView()

    expect(section(wrapper, 'today-panel').text()).toContain('불러오는 중…')
    expect(section(wrapper, 'my-projects').text()).toContain('불러오는 중…')
  })
})

describe('DashboardView 공부할 프로젝트 고르기 (UX-17 AC35)', () => {
  const journey = (next) => ({
    read: { done: true },
    organize: { done: true },
    solve: { done: true },
    speak: { done: false },
    next,
  })
  beforeEach(() => {
    usersApi.fetchInterviewReadiness.mockResolvedValue({
      projects: [
        readinessProject(1),
        readinessProject(2),
        readinessProject(3, { analysisStatus: 'FAILED' }),
        readinessProject(4),
      ],
    })
    analysesApi.fetchJourney.mockImplementation(async (id) =>
      journey(
        id === 104
          ? { kind: 'FLOW_UNIT', unitId: 9, title: '로그인', stage: 'CHECK' }
          : { kind: 'INTERVIEW', targetId: null, name: null },
      ),
    )
  })

  it('UX-17 AC35 끝난 분석이 둘 이상이면 이어서 하기 대신 어떤 프로젝트를 공부할지 먼저 묻는다', async () => {
    const { wrapper } = await mountView()
    const choose = wrapper.get('[data-section="choose-project"]')
    expect(choose.text()).toContain('어떤 프로젝트를 공부할까요?')
    // 끝난 분석만, 내 프로젝트 패널에 보이지 않는 네 번째까지 다음 할 일과 함께
    const rows = choose.findAll('[data-action="choose-project"]')
    expect(rows.map((r) => r.attributes('data-project'))).toEqual(['1', '2', '4'])
    expect(rows[2].text()).toContain('로그인 흐름 · 확인 문제 풀기')
    expect(wrapper.find('[data-section="continue-card"]').exists()).toBe(false)
    expect(wrapper.find('[data-section="switch-project"]').exists()).toBe(false)
  })

  it('UX-17 AC35 고르면 이어서 하기가 그 프로젝트를 가리키고, 다시 열어도 기억하며, 위에서 바꿀 수 있다', async () => {
    const first = await mountView()
    await first.wrapper.get('[data-project="4"]').trigger('click')
    await flushPromises()
    const href = (w) => w.get('[data-action="continue"]').attributes('href')
    expect(first.wrapper.find('[data-section="choose-project"]').exists()).toBe(false)
    expect(href(first.wrapper)).toBe('/analyses/104/learn/9')

    const { wrapper } = await mountView()
    expect(href(wrapper)).toBe('/analyses/104/learn/9')
    const tabs = wrapper.get('[data-section="switch-project"]').findAll('[role="tab"]')
    expect(tabs.map((t) => t.text())).toEqual(['project1', 'project2', 'project4'])
    await tabs[0].trigger('click')
    await flushPromises()
    expect(href(wrapper)).toBe('/analyses/101/talk')
  })

  it('UX-17 AC35 고른 프로젝트의 학습 길을 못 불러와도 다른 프로젝트 퀴즈로 보내지 않고, 고르기 칸은 모르는 다음 할 일을 지어내지 않는다', async () => {
    analysesApi.fetchJourney.mockRejectedValue(new Error('network'))
    learningApi.fetchLearningSummary.mockResolvedValue(
      learningSummary({
        continueQuizzes: [
          { quizId: 9, analysisId: 102, analysisTitle: 'project2', questionCount: 5 },
        ],
        nextConcept: null,
      }),
    )
    const { wrapper } = await mountView()
    expect(wrapper.get('[data-project="1"]').text()).toBe('project1')
    await wrapper.get('[data-project="1"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[href="/analyses/102/quiz"]').exists()).toBe(false)
  })

  it('UX-17 AC35 고른 프로젝트가 없어졌으면 다시 묻고, 하나뿐이면 묻지 않는다', async () => {
    const first = await mountView()
    await first.wrapper.get('[data-project="4"]').trigger('click')
    usersApi.fetchInterviewReadiness.mockResolvedValue({
      projects: [readinessProject(1), readinessProject(2)],
    })
    const second = await mountView()
    expect(second.wrapper.find('[data-section="choose-project"]').exists()).toBe(true)

    usersApi.fetchInterviewReadiness.mockResolvedValue({ projects: [readinessProject(1)] })
    const third = await mountView()
    expect(third.wrapper.find('[data-section="choose-project"]').exists()).toBe(false)
    expect(third.wrapper.find('[data-section="continue-card"]').exists()).toBe(true)
  })

  const asks = (w) => w.find('[data-section="choose-project"]').exists()
  const rowsNow = (projects) => usersApi.fetchInterviewReadiness.mockResolvedValue({ projects })

  it('UX-17 AC35 새 분석이 끝나면 이유를 알리고 다시 묻는다. 고를 때 진행 중이던 분석이 나중에 끝나도 같다', async () => {
    const running = readinessProject(3, { analysisStatus: 'PROCESSING' })
    rowsNow([readinessProject(4), running, readinessProject(1)])
    const first = await mountView()
    expect(first.wrapper.find('[data-role="ask-reason"]').exists()).toBe(false)
    await first.wrapper.get('[data-project="1"]').trigger('click')

    // 아직 진행 중이면 고른 대로 둔다
    expect(asks((await mountView()).wrapper)).toBe(false)

    rowsNow([readinessProject(4), readinessProject(3), readinessProject(1)])
    const { wrapper } = await mountView()
    expect(asks(wrapper)).toBe(true)
    expect(wrapper.get('[data-role="ask-reason"]').text()).toContain('새로 끝난 분석')
    expect(wrapper.get('[data-project="3"]').text()).toContain('새 분석')
    expect(wrapper.get('[data-project="1"]').text()).not.toContain('새 분석')

    // 다시 고르면 또 기억한다
    await wrapper.get('[data-project="1"]').trigger('click')
    expect(asks((await mountView()).wrapper)).toBe(false)
  })

  it('UX-17 AC35 다음 개념도 고른 프로젝트의 학습 경로를 따르고, 고르기 전에는 다른 프로젝트 것을 보이지 않는다', async () => {
    rowsNow([readinessProject(4), readinessProject(1)])
    analysesApi.fetchLearningPath.mockResolvedValue({
      nextConceptId: 51,
      steps: [
        { stage: 1, status: 'LEARNED', concept: concept(50) },
        { stage: 3, status: 'TODO', concept: concept(51), origin: 'CODE' },
      ],
    })
    const { wrapper } = await mountView()
    const next = () => wrapper.get('[data-next-concept]')
    expect(next().find('[data-action="next-concept"]').exists()).toBe(false)

    await wrapper.get('[data-project="1"]').trigger('click')
    await flushPromises()
    expect(analysesApi.fetchLearningPath).toHaveBeenCalledWith(101)
    expect(next().get('[data-action="next-concept"]').attributes('href')).toBe('/concepts/51')
    expect(next().text()).toContain('project1 학습 경로 3번째')
  })

  it('UX-17 AC35 고른 분석을 지우면 같은 프로젝트에 다른 버전이 남아 있어도 다시 묻고, 다른 분석을 지운 것으로는 묻지 않는다', async () => {
    rowsNow([readinessProject(4), readinessProject(1)])
    const first = await mountView()
    await first.wrapper.get('[data-project="4"]').trigger('click')

    // 다른 프로젝트의 최신 분석을 지워 옛 버전이 보이는 것
    rowsNow([readinessProject(4), readinessProject(1, { analysisId: 90 })])
    expect(asks((await mountView()).wrapper)).toBe(false)

    rowsNow([readinessProject(4, { analysisId: 91 }), readinessProject(1)])
    const { wrapper } = await mountView()
    expect(asks(wrapper)).toBe(true)
    expect(wrapper.get('[data-role="ask-reason"]').text()).toContain('고른 분석이 없어졌')
  })
})

describe('DashboardView 기록 더 보기 제목 (UX-5)', () => {
  it('UX-5 "기록 더 보기" 제목은 꺾이지 않는 한 덩어리이고, 설명은 좁으면 아래 줄로 간다', async () => {
    const { wrapper } = await mountView()
    const summary = wrapper.get('details[data-section="more-records"] summary')
    const title = summary.get('[data-field="more-title"]')

    expect(title.text()).toContain('기록 더 보기')
    expect(title.classes()).toEqual(expect.arrayContaining(['whitespace-nowrap', 'shrink-0']))
    expect(summary.classes()).toContain('flex-wrap')
    expect(summary.findAll('span').at(-1).classes()).toEqual(
      expect.arrayContaining(['basis-full', 'sm:basis-auto']),
    )
  })
})

describe('DashboardView 기록 더 보기 안의 패널 (NU-3 AC14로 옮김)', () => {
  it('AC14(F-16 AC8) 맞춤 추천은 추천 카드를 보여 준다', async () => {
    const { wrapper } = await mountView()
    await openMore(wrapper)
    const recs = section(wrapper, 'recommendations')

    expect(recs.find('h2').text()).toBe('맞춤 추천')
    expect(recs.findAll('[data-concept-id]').map((c) => c.attributes('data-concept-id'))).toEqual([
      '51',
      '52',
    ])
  })

  it('F-25 AC14 참여 중 챌린지 절은 진행 중 참여 챌린지 최대 3개와 D-n·달성도 바, 전체 보기를 보여 준다', async () => {
    const { wrapper } = await mountView()
    await openMore(wrapper)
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
    await openMore(wrapper)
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
    await openMore(wrapper)

    expect(section(wrapper, 'challenges').find('[role="alert"]').text()).toBe('챌린지 오류')
    expect(section(wrapper, 'today-panel').find('[role="alert"]').exists()).toBe(false)
    expect(section(wrapper, 'my-projects').findAll('[data-project-row]')).toHaveLength(2)

    await section(wrapper, 'challenges').find('[data-action="retry-challenges"]').trigger('click')
    await flushPromises()

    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledTimes(2)
    expect(section(wrapper, 'challenges').findAll('[data-challenge-id]')).toHaveLength(2)
  })

  describe('L-1c', () => {
    it('AC14 학습 현황(학습함·읽음·정답률·오답 노트)과 이어서 학습 3개·외 n개를 한 요청으로 보여 준다', async () => {
      const { wrapper } = await mountView()
      await openMore(wrapper)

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
      await openMore(wrapper)

      expect(section(wrapper, 'learning-stats').find('[data-stat="accuracy"] dd').text()).toBe('-')
      expect(section(wrapper, 'continue').find('[data-message="continue-empty"]').text()).toBe(
        '모든 퀴즈를 풀었어요.',
      )
      expect(section(wrapper, 'continue').find('[data-action="new-analysis"]').exists()).toBe(false)
    })

    it('NU-2 AC3 끝난 분석이 하나도 없으면 "모든 퀴즈를 풀었어요" 대신 빈 상태 문구와 분석 요청 링크가 보인다', async () => {
      learningApi.fetchLearningSummary.mockResolvedValue(learningSummary(NEW_MEMBER))
      const { wrapper } = await mountView()
      await openMore(wrapper)

      const cont = section(wrapper, 'continue')
      expect(cont.text()).not.toContain('모든 퀴즈를 풀었어요')
      expect(cont.find('[data-message="continue-none"]').text()).toBe(
        '아직 푼 퀴즈가 없어요. 첫 분석을 요청하면 퀴즈가 만들어져요.',
      )
      expect(cont.find('[data-action="new-analysis"]').attributes('href')).toBe('/analyses/new')
    })

    it('AC14 조회가 실패하면 오늘의 길과 학습 현황에 오류가 보이고, 다시 시도하면 함께 다시 부른다', async () => {
      learningApi.fetchLearningSummary.mockRejectedValueOnce(
        apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
      )
      const { wrapper } = await mountView()
      await openMore(wrapper)
      const panel = section(wrapper, 'learning')

      expect(panel.find('[role="alert"]').text()).toContain('서버 오류')
      await panel.find('[role="alert"] button').trigger('click')
      await flushPromises()

      expect(learningApi.fetchLearningSummary).toHaveBeenCalledTimes(2)
      expect(section(wrapper, 'learning-stats').exists()).toBe(true)
      expect(section(wrapper, 'today-panel').find('[role="alert"]').exists()).toBe(false)
    })
  })

  it('K-2b AC10 능력단위별 이해도를 학습 현황과 따로 불러 진척 막대와 카드 목록 링크로 보여 준다', async () => {
    learningApi.fetchNcsProgress.mockResolvedValue([
      {
        code: 'B2',
        name: '능력단위 B2',
        level: 3,
        subClass: '응용SW엔지니어링',
        conceptCount: 4,
        learnedCount: 1,
        readCount: 0,
        wrongNoteCount: 0,
        progress: 25,
      },
    ])
    const { wrapper } = await mountView()
    await openMore(wrapper)
    const panel = section(wrapper, 'ncs-progress')

    expect(learningApi.fetchNcsProgress).toHaveBeenCalledTimes(1)
    expect(panel.find('h2').text()).toBe('능력단위별 이해도')
    const row = panel.get('[data-ncs-progress="B2"]')
    expect(row.find('[data-role="learned"]').text()).toBe('1/4장 학습')
    expect(row.find('[data-action="open-ncs-unit"]').attributes('href')).toBe(
      '/concepts?ncsUnit=B2',
    )
  })

  it('K-2b AC10 능력단위 이해도만 실패하면 이 절만 다시 시도', async () => {
    learningApi.fetchNcsProgress.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    const { wrapper } = await mountView()
    await openMore(wrapper)
    const panel = section(wrapper, 'ncs-progress')

    expect(panel.find('[role="alert"]').text()).toContain('서버 오류')
    expect(section(wrapper, 'learning-stats').exists()).toBe(true)
    await panel.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(section(wrapper, 'ncs-progress').find('[role="alert"]').exists()).toBe(false)
  })

  it('WP-7 AC27·NU1e AC-E5 이번 달 달력은 기록 더 보기 안에 있고 그림(aria-hidden)과 문장 요약을 둔다', async () => {
    const { wrapper } = await mountView()
    await openMore(wrapper)

    const calendar = section(wrapper, 'calendar')
    expect(calendar.get('table').attributes('aria-hidden')).toBe('true')
    expect(calendar.find('[data-calendar-summary]').exists()).toBe(true)
  })

  it('WP-8 AC22 능력단위별 이해도 아래에 직무 역량 지도 절이 있다', async () => {
    const { wrapper } = await mountView()
    await openMore(wrapper)

    const sections = wrapper.findAll('[data-section]').map((s) => s.attributes('data-section'))
    expect(sections.indexOf('job-map-card')).toBeGreaterThan(sections.indexOf('ncs-progress'))
    const card = section(wrapper, 'job-map-card')
    expect(card.find('h2').text()).toBe('직무 역량 지도')
    expect(card.findAll('[data-station]')).toHaveLength(4)
  })

  it('WP-8 AC22 직무 지도가 실패해도 다른 절은 그대로 보인다', async () => {
    jobsApi.fetchJobMap.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    const { wrapper } = await mountView()
    await openMore(wrapper)

    expect(section(wrapper, 'job-map-card').find('[role="alert"]').text()).toContain('서버 오류')
    expect(section(wrapper, 'today-panel').find('[role="alert"]').exists()).toBe(false)
  })
})

describe('DashboardView 시작 안내 (FR-1b AC18·AC19, UX-7 AC84를 3질문으로 대체)', () => {
  it('FR-1b AC18 3질문 전이고 목표가 없으면 오늘의 길 바로 아래에 3질문으로 가는 시작 안내가 뜨고 (UX-17: 주황 버튼은 이어서 하기 하나), 목표가 있으면 뜨지 않는다', async () => {
    careerApi.fetchCareerGoal.mockResolvedValue({ set: false, jobRole: null })
    const { wrapper } = await mountView()
    const guide = wrapper.find('[data-section="start-guide"]')
    expect(guide.exists()).toBe(true)
    const order = topSections(wrapper)
    expect(order.indexOf('section:start-guide')).toBe(order.indexOf('section:today-panel') + 1)
    expect(wrapper.findAll('[data-variant="primary"]')).toHaveLength(1)
    expect(guide.get('[data-action="start-guide-go"]').attributes('href')).toBe('/welcome')

    careerApi.fetchCareerGoal.mockResolvedValue({ set: true, jobRole: 'DATA' })
    resetCoachState()
    const again = await mountView()
    expect(again.wrapper.find('[data-section="start-guide"]').exists()).toBe(false)
  })

  it('FR-1b AC19 3질문을 마친 회원에게는 시작 안내가 뜨지 않는다', async () => {
    careerApi.fetchCareerGoal.mockResolvedValue({ set: false, jobRole: null })
    onboardingApi.fetchOnboarding.mockResolvedValue({
      welcomeDoneAt: '2026-12-22T09:00:00',
      hasProject: true,
      coachSeen: [],
    })
    const { wrapper } = await mountView()
    expect(wrapper.find('[data-section="start-guide"]').exists()).toBe(false)
  })
})
