import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import AnalysisExportButton from '@/components/analysis/AnalysisExportButton.vue'
import * as analysesApi from '@/api/analyses'
import * as quizzesApi from '@/api/quizzes'
import * as challengesApi from '@/api/challenges'
import * as interviewsApi from '@/api/interviews'
import { myChallenge, page } from '@/components/challenge/__tests__/fixtures'
import { useAuthStore } from '@/stores/auth'
import { authGuard, routes } from '@/router'
import { apiError, mountAt, RouterViewHost } from './viewTestUtils'
import * as aiUsageApi from '@/api/aiUsage'
import { useAiUsageStore } from '@/stores/aiUsage'
import { usage } from '@/components/usage/__tests__/fixtures'
import * as levelApi from '@/api/analysisExplanations'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import { explanationsResponse, levelsResponse } from '@/components/analysis/__tests__/levelFixtures'
import * as jobsApi from '@/api/jobs'
import { EMPTY_FOCUS, jobFocus, jobs } from '@/components/job/__tests__/fixtures'
import { resetJourneys } from '@/composables/useJourney'

vi.mock('@/api/analyses')
vi.mock('@/api/quizzes')
vi.mock('@/api/challenges')
vi.mock('@/api/interviews')
vi.mock('@/api/analysisExplanations')
vi.mock('@/api/jobs')
// 구조 탭 그래프는 U-1b Vue Flow(동적 import)다. 화면 테스트에서는 받은 구조만 표시하는 stub으로 둔다
vi.mock('@/components/graph/StructureGraph.vue', async () => {
  const { defineComponent, h } = await import('vue')
  return {
    __esModule: true,
    default: defineComponent({
      name: 'StructureGraph',
      props: { structure: Object },
      setup: (props) => () =>
        h('div', { 'data-role': 'structure-graph' }, String(props.structure.edges.length)),
    }),
  }
})

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })
}

function status(partial) {
  return {
    analysisId: 42,
    status: 'FETCHING',
    progress: 5,
    errorCode: null,
    errorMessage: null,
    updatedAt: '2026-11-24T14:20:01+09:00',
    ...partial,
  }
}

// 결과 탭 줄의 탭만 (코드 지도 탭 안의 "층 지도·파일 관계" 보기 탭은 빼고, AX-1 AC41에서 코드 지도가 기본 탭이 됐다)
// FR-1a: 예전 결과 탭 줄은 지도 방 하위 보기(기능 지도·파일 연결·파일·실행 흐름)와 배우기 방 하위 보기(흐름·개념·퀴즈)로 나뉘었다
const RESULT_TAB = '[role="tablist"][aria-label="지도 보기"] [role="tab"]'
const LEARN_TAB = '[role="tablist"][aria-label="배우기 보기"] [role="tab"]'

async function mountDetail(path = '/analyses/42') {
  const mounted = await mountAt(RouterViewHost, path, { beforeNavigate: login })
  await flushPromises()
  return mounted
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
  vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
})

describe('AnalysisDetailView (F-05a AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC15 로그인하지 않았어도 인증 가드가 로그인 화면으로 보내지 않는다 (WP-1 AC6이 바꿈, 비회원 화면은 guest spec)', () => {
    const route = routes.find((r) => r.path.startsWith('/analyses/:id'))
    const to = { meta: route.meta, fullPath: '/analyses/42' }

    expect(authGuard(to, { isLoggedIn: false })).toBe(true)
  })

  it('AC15 상태를 바로 1회, 이후 2초마다 조회하며 단계 라벨과 진행률 막대를 보여 준다', async () => {
    analysesApi.fetchAnalysisStatus
      .mockResolvedValueOnce(status({ status: 'FETCHING', progress: 5 }))
      .mockResolvedValueOnce(status({ status: 'FILTERING', progress: 15 }))
      .mockResolvedValue(status({ status: 'SELECTING', progress: 25 }))

    const { wrapper } = await mountDetail()

    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(1)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledWith(42)
    expect(wrapper.text()).toContain('코드 수집 중')
    expect(wrapper.find('[role="progressbar"]').attributes('aria-valuenow')).toBe('5')

    await advance(1999)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(1)
    await advance(1)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(2)
    expect(wrapper.text()).toContain('파일 검사 중')
    expect(wrapper.find('[role="progressbar"]').attributes('aria-valuenow')).toBe('15')

    await advance(2000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(3)
    expect(wrapper.text()).toContain('중요한 파일 고르는 중')
    wrapper.unmount()
  })

  it('AC15 DONE이면 완료 안내를 보여 주고 폴링을 멈춘다', async () => {
    analysesApi.fetchAnalysisStatus
      .mockResolvedValueOnce(status({ status: 'SELECTING', progress: 25 }))
      .mockResolvedValue(status({ status: 'DONE', progress: 100 }))

    const { wrapper } = await mountDetail()
    await advance(2000)

    expect(wrapper.find('[data-message="done"]').text()).toBe('분석 완료')
    await advance(10000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(2)
  })

  it('AC15 FAILED면 errorMessage와 다시 요청하기 링크를 보여 주고 폴링을 멈춘다', async () => {
    const message = '저장소 압축 파일이 너무 큽니다. 크기를 줄여서 다시 올려 주세요.'
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      status({ status: 'FAILED', progress: 15, errorCode: 'ANALYSIS_413', errorMessage: message }),
    )

    const { wrapper } = await mountDetail()

    expect(wrapper.find('[data-message="failed"]').text()).toContain(message)
    expect(wrapper.find('a[data-action="retry"]').attributes('href')).toBe('/analyses/new')
    expect(wrapper.text()).toContain('분석 실패')
    await advance(10000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(1)
  })

  it('AC15 화면을 떠나면 폴링을 멈춘다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'FILTERING', progress: 15 }))

    const { wrapper } = await mountDetail()
    wrapper.unmount()
    await advance(10000)

    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(1)
  })

  it('AC15 404면 "분석을 찾을 수 없어요."를 보여 주고 멈춘다', async () => {
    analysesApi.fetchAnalysisStatus.mockRejectedValue(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없어요.', details: null }),
    )

    const { wrapper } = await mountDetail()

    expect(wrapper.text()).toContain('분석을 찾을 수 없어요.')
    expect(wrapper.find('[role="progressbar"]').exists()).toBe(false)
    await advance(10000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(1)
  })

  it('AC15·UC-5 AC5 그 밖의 에러는 서버 메시지를 보여 주고 간격을 늘려(4초) 다시 조회한다', async () => {
    const message = '서버에서 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.'
    analysesApi.fetchAnalysisStatus
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message }))
      .mockResolvedValue(status({ status: 'FILTERING', progress: 15 }))

    const { wrapper } = await mountDetail()
    expect(wrapper.find('[role="alert"]').text()).toBe(message)

    await advance(2000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(1)
    await advance(2000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('파일 검사 중')
    wrapper.unmount()
  })

  it('UC-5 AC5 5번 연속 실패하면 멈추고 "다시 시도"를 보이며, 누르면 다시 조회한다', async () => {
    const message = '서버 오류'
    analysesApi.fetchAnalysisStatus.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message }),
    )

    const { wrapper } = await mountDetail()
    // 2 → 4 → 8 → 16초 뒤 다섯 번째 실패 (간격 4·8·16·30초)
    await advance(4000)
    await advance(8000)
    await advance(16000)
    await advance(30000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(5)
    await advance(60000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(5)

    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'FILTERING', progress: 15 }))
    await wrapper.find('[data-action="retry-guest"]').trigger('click')
    await flushPromises()
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(6)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('UC-5 AC5 다른 분석으로 옮기면 실패 횟수를 이어받지 않는다 (PR #501 Codex)', async () => {
    analysesApi.fetchAnalysisStatus.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    const { wrapper, router } = await mountDetail('/analyses/42')
    await advance(4000)
    await advance(8000)
    await advance(16000)
    await advance(30000)
    expect(wrapper.find('[data-action="retry-guest"]').exists()).toBe(true)

    await router.push('/analyses/43')
    await flushPromises()
    // 43의 첫 조회도 실패하지만 처음 실패라 멈추지 않고 다시 조회한다
    expect(wrapper.find('[data-action="retry-guest"]').exists()).toBe(false)
    const before = analysesApi.fetchAnalysisStatus.mock.calls.length
    await advance(4000)
    expect(analysesApi.fetchAnalysisStatus.mock.calls.length).toBeGreaterThan(before)
    wrapper.unmount()
  })

  it('AC15 다른 분석으로 이동하면 새 id로 다시 폴링하고 이전 폴링은 멈춘다', async () => {
    analysesApi.fetchAnalysisStatus.mockImplementation(async (id) =>
      status({ analysisId: id, status: 'FILTERING', progress: 15 }),
    )

    const { wrapper, router } = await mountDetail('/analyses/42')
    await router.push('/analyses/43')
    await flushPromises()
    await advance(2000)

    const ids = analysesApi.fetchAnalysisStatus.mock.calls.map(([id]) => id)
    expect(ids).toEqual([42, 43, 43])
    wrapper.unmount()
  })
})

function detail(partial) {
  return {
    id: 42,
    title: 'todo-app',
    memo: null,
    mine: true,
    owner: { id: 1, nickname: '코딩초보' },
    projectName: 'todo-app',
    sourceType: 'ZIP',
    level: 'JUNIOR',
    status: 'DONE',
    progress: 100,
    isPublic: false,
    maxFlows: 6,
    errorCode: null,
    errorMessage: null,
    createdAt: '2026-11-24T14:20:00+09:00',
    fileCount: 2,
    explainedFileCount: 2,
    liteMode: false,
    overview: {
      summary: '할 일을 등록하는 Todo 서비스입니다.',
      techStack: ['Spring Boot'],
      layers: [{ layer: 'controller', role: 'HTTP 요청을 받습니다.' }],
      readingOrder: [{ fileId: 101, path: 'src/TodoController.java', reason: '먼저 봐요.' }],
      apis: [{ method: 'GET', path: '/api/todos', fileId: 101 }],
    },
    ...partial,
  }
}

const files = [
  {
    id: 101,
    path: 'src/TodoController.java',
    layer: 'controller',
    role: '컨트롤러',
    summary: '설명',
  },
  { id: 102, path: 'src/TodoService.java', layer: 'service', role: '서비스', summary: '설명' },
]

describe('AnalysisDetailView 결과 탭 (F-06 AC13~AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    // UX-7 AC52: 학습 길 진행은 모듈 전역 store라 테스트마다 비운다
    resetJourneys()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    // AX-1 AC41: 탭 순서가 바뀌어 세 번째 탭(실행 흐름)을 여는 테스트가 있다
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.fetchAnalysisFile.mockImplementation(async (_, fileId) => ({
      ...files.find((f) => f.id === fileId),
      content: 'class A {}',
    }))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AX1 AC40·AC43 → FR-1a AC4 머리는 한 줄 바(상태·수준 ▾)이고, 다음 할 일은 여정 막대 한 곳에만 있다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])

    const { wrapper } = await mountDetail('/analyses/42/map')

    const bar = wrapper.get('[data-section="result-bar"]')
    expect(bar.find('[data-status="badge"]').exists()).toBe(true)
    expect(bar.get('[data-message="done"]').text()).toBe('분석 완료')
    expect(bar.find('[data-next-link]').exists()).toBe(false)
    const next = wrapper.get('[data-role="journey-rail"] [data-action="rail-next"]')
    expect(next.text()).toBe('다음 할 일: 실행 흐름 하나 만들기')
    // 예전 판단의 같은 화면 쿼리도 방 주소로 바로 간다 (AC14)
    expect(next.attributes('href')).toBe('/analyses/42/map?tab=flows')
    expect(wrapper.findAll('[data-e2e="next-action"]')).toHaveLength(1)
    expect(wrapper.find('[data-section="next-action"]').exists()).toBe(false)
    const tabsBar = wrapper.get('[data-tabs-bar]')
    expect(tabsBar.classes()).toEqual(expect.arrayContaining(['sticky', 'top-16']))
    const details = bar.get('[data-section="result-details"]')
    expect(details.attributes('style')).toContain('display: none')
    await bar.get('[data-action="toggle-result-details"]').trigger('click')
    expect(details.attributes('style') ?? '').not.toContain('display: none')
    expect(details.find('[data-message="coverage"]').text()).toContain('설명한 파일')
  })

  it('UX-7 AC52 → FR-1a AC4 학습 길 진행이 있으면 여정 막대의 다음 할 일이 next로 간다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchJourney.mockResolvedValue({
      read: {
        tourDone: true,
        readFiles: 1,
        totalFiles: 2,
        goal: 2,
        readFileIds: [102],
        done: false,
      },
      organize: { checked: 0, goal: 5, linked: 3, done: false },
      solve: { answered: 0, total: 5, submitted: false, done: false },
      speak: { answered: 0, goal: 3, questions: 0, available: true, done: false },
      next: { kind: 'FILE', targetId: 101, name: 'src/A.java' },
    })

    const { wrapper } = await mountDetail()

    expect(analysesApi.fetchJourney).toHaveBeenCalledWith(42)
    // FR-1a AC4: 여정 막대는 방 네 개와 지금 방, 다음 할 일 한 줄(학습 길 next)
    const rail = wrapper.get('[data-role="journey-rail"]')
    expect(rail.findAll('[data-room]').map((r) => r.attributes('data-room'))).toEqual([
      'OVERVIEW',
      'MAP',
      'LEARN',
      'TALK',
    ])
    expect(rail.get('[aria-current="page"]').attributes('data-room')).toBe('OVERVIEW')
    expect(wrapper.findAll('[data-e2e="next-action"]')).toHaveLength(1)
    const next = rail.get('[data-action="rail-next"]')
    expect(next.attributes('data-next')).toBe('journey-file')
    expect(next.text()).toBe('다음 할 일: A.java 읽기')
    expect(next.attributes('href')).toBe('/analyses/42/map?tab=files&file=101')
  })

  it('UC-5 AC6 → FR-1a AC4 서랍을 연 채 다음 할 일로 가도 서랍·대화·수준을 이어 준다 (PR #584 Codex)', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchConversations.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    analysesApi.fetchConversation.mockResolvedValue([])
    analysesApi.fetchJourney.mockResolvedValue({
      read: {
        tourDone: true,
        readFiles: 1,
        totalFiles: 2,
        goal: 2,
        readFileIds: [102],
        done: false,
      },
      organize: { checked: 0, goal: 5, linked: 3, done: false },
      solve: { answered: 0, total: 5, submitted: false, done: false },
      speak: { answered: 0, goal: 3, questions: 0, available: true, done: false },
      next: { kind: 'FILE', targetId: 101, name: 'src/A.java' },
    })

    const { wrapper } = await mountDetail('/analyses/42?drawer=ask&conversation=70')
    const next = wrapper.get('[data-action="rail-next"]')
    // 목적지 쿼리(tab·file)는 그대로, 서랍·대화가 붙는다
    expect(next.attributes('href')).toBe(
      '/analyses/42/map?drawer=ask&conversation=70&tab=files&file=101',
    )
  })

  it('UX-7 AC52 퀴즈 탭 안에서 전체 풀이를 제출하면 학습 길 진행을 다시 받는다 (PR #561 Codex)', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({
      quizId: 3,
      analysisId: 42,
      questions: [],
      lastAttempt: null,
    })
    const { wrapper } = await mountDetail('/analyses/42?tab=quiz')
    const before = analysesApi.fetchJourney.mock.calls.length

    const tab = wrapper.findComponent({ name: 'AnalysisQuizTab' })
    tab.vm.$emit('submitted', { partial: true })
    await flushPromises()
    expect(analysesApi.fetchJourney.mock.calls.length).toBe(before)
    tab.vm.$emit('submitted', { partial: false })
    await flushPromises()
    expect(analysesApi.fetchJourney.mock.calls.length).toBe(before + 1)
  })

  it('UX-7 AC52 → FR-1a AC4 방을 옮기면 학습 길 진행을 다시 받아 다음 할 일을 새로 고친다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    const { wrapper } = await mountDetail()
    await flushPromises()
    const before = analysesApi.fetchJourney.mock.calls.length
    expect(before).toBeGreaterThan(0)

    await wrapper.get('[data-role="journey-rail"] [data-room="MAP"]').trigger('click')
    await flushPromises()
    const afterMove = analysesApi.fetchJourney.mock.calls.length
    expect(afterMove).toBeGreaterThan(before)
    // 같은 방 안 보기를 바꿀 때는 다시 받지 않는다
    await wrapper.find('[data-tab="flows"]').trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(analysesApi.fetchJourney.mock.calls.length).toBe(afterMove)
  })

  it('UC-5 D4 → FR-1a 배우기 방 개념·퀴즈 보기는 한 번 열면 숨겨 두고 다시 그리지 않는다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({
      quizId: 3,
      analysisId: 42,
      questions: [],
      lastAttempt: null,
    })
    analysesApi.fetchShareLinks.mockResolvedValue([])
    const { wrapper } = await mountDetail('/analyses/42/learn?tab=concepts')
    const concepts = wrapper.findComponent({ name: 'AnalysisConceptsTab' })
    expect(concepts.exists()).toBe(true)

    await wrapper.find('[data-tab="quiz"]').trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(wrapper.findComponent({ name: 'AnalysisQuizTab' }).exists()).toBe(true)
    // 개념 보기는 숨겨졌을 뿐 같은 컴포넌트가 남아 있다
    expect(wrapper.findComponent({ name: 'AnalysisConceptsTab' }).vm.$.uid).toBe(concepts.vm.$.uid)

    await wrapper.find('[data-tab="concepts"]').trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(wrapper.findComponent({ name: 'AnalysisConceptsTab' }).vm.$.uid).toBe(concepts.vm.$.uid)
  })

  it('AX1 AC40 관리·공유는 제목 옆 ⋯ 버튼이다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())

    const { wrapper } = await mountDetail()

    const toggle = wrapper.get('[data-action="toggle-manage"]')
    expect(toggle.element.closest('[data-section="result-bar"]').querySelector('h1')).not.toBeNull()
    expect(toggle.text()).toContain('관리·공유')
  })

  it('FR-1a AC2 지도 방 하위 보기는 지도·파일 연결·파일·실행 흐름·보는 법(UX-17 AC29, UX18 AC12), 배우기 방은 개념·퀴즈다 (묻기는 탭이 아니다)', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())

    const { wrapper, router } = await mountDetail('/analyses/42/map')

    expect(wrapper.findAll(RESULT_TAB).map((t) => t.text())).toEqual([
      '지도',
      '파일 연결',
      '파일',
      '실행 흐름',
      '보는 법',
    ])
    await router.push('/analyses/42/learn')
    await flushPromises()
    expect(wrapper.findAll(LEARN_TAB).map((t) => t.text())).toEqual(['개념', '퀴즈'])
    expect(wrapper.find('[data-tab="qa"]').exists()).toBe(false)
  })

  it('AC13 → FR-1a AC1 처음부터 DONE이면 상세를 1회 불러와 제목과 한눈에 방을 보이고, 자세한 개요는 접어 둔다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())

    const { wrapper } = await mountDetail()

    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(1)
    expect(analysesApi.fetchAnalysis).toHaveBeenCalledWith(42, { signal: expect.any(AbortSignal) })
    expect(wrapper.find('h1').text()).toBe('todo-app')
    expect(wrapper.get('[data-field="one-line"]').text()).toContain('Todo 서비스')
    const glance = wrapper.get('[data-section="project-glance"]')
    expect(glance.find('[data-section="summary"]').exists()).toBe(false)
    await glance.get('button').trigger('click')
    await flushPromises()
    expect(glance.find('[data-section="summary"]').text()).toContain('Todo 서비스')
    expect(analysesApi.fetchAnalysisFiles).not.toHaveBeenCalled()
  })

  it('F-27 AC11 liteMode면 탭 위에 간이 모드 배너를, 아니면 배너를 보여 주지 않는다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ liteMode: true }))

    const { wrapper } = await mountDetail()

    const banner = wrapper.find('[data-message="lite-mode"]')
    expect(banner.exists()).toBe(true)
    expect(banner.attributes('role')).toBe('status')
    expect(banner.text()).toBe(
      '일부 결과는 간이 모드(서버의 로컬 AI)로 만들어 설명이 짧거나 덜 정확할 수 있어요.',
    )
    const html = wrapper.find('.result').html()
    expect(html.indexOf('data-message="lite-mode"')).toBeLessThan(
      html.indexOf('data-role="journey-rail"'),
    )

    analysesApi.fetchAnalysis.mockResolvedValue(detail({ liteMode: false }))
    const second = await mountDetail()
    expect(second.wrapper.find('[data-message="lite-mode"]').exists()).toBe(false)
  })

  it('AC13 폴링 중 DONE으로 바뀌면 그때 상세를 다시 불러와 결과 탭을 보여 준다', async () => {
    analysesApi.fetchAnalysisStatus
      .mockResolvedValueOnce(status({ status: 'EXPLAINING', progress: 45 }))
      .mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis
      .mockResolvedValueOnce(detail({ status: 'EXPLAINING', progress: 45, overview: null }))
      .mockResolvedValue(detail())

    const { wrapper } = await mountDetail()
    expect(wrapper.text()).toContain('설명 생성 중')
    // F-19 AC13: 진행 중에도 관리 영역을 위해 상세를 1회 불러온다
    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[role="tab"]').exists()).toBe(false)

    await advance(2000)
    await advance(10000)

    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(2)
    expect(wrapper.find('h1').text()).toBe('todo-app')
    // FR-1a AC4: 결과가 준비되면 여정 막대의 방 네 개가 보인다
    expect(wrapper.findAll('[data-role="journey-rail"] [data-room]')).toHaveLength(4)
  })

  it('AC13 FAILED면 결과 탭 없이 F-05a 실패 화면 그대로다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      status({
        status: 'FAILED',
        progress: 40,
        errorCode: 'LLM_503',
        errorMessage: 'AI 응답 실패',
      }),
    )
    // F-19부터 FAILED도 관리 영역(삭제)을 위해 상세를 1회 불러온다
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ status: 'FAILED', overview: null }))

    const { wrapper } = await mountDetail()

    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[data-message="failed"]').text()).toContain('AI 응답 실패')
    expect(wrapper.find('[role="tab"]').exists()).toBe(false)
  })

  it('AC15 상세가 실패하면 서버 message와 "다시 시도" 버튼을 보여 주고, 누르면 다시 불러온다', async () => {
    const message = '서버에서 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.'
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message }))
      .mockResolvedValue(detail())

    const { wrapper } = await mountDetail()
    expect(wrapper.find('[role="alert"]').text()).toBe(message)

    await wrapper.find('[data-action="retry-detail"]').trigger('click')
    await flushPromises()

    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(2)
    expect(wrapper.find('h1').text()).toBe('todo-app')
  })

  it('F-28b 파일 탭에서 요청 설명이 끝나면 설명 수·간이 모드를 다시 불러온다 (Codex P2)', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ liteMode: false }))
    const { wrapper } = await mountDetail('/analyses/42?tab=files')
    expect(wrapper.find('[data-message="lite-mode"]').exists()).toBe(false)
    const before = analysesApi.fetchAnalysis.mock.calls.length

    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ liteMode: true, explainedFileCount: 99, title: '바뀌면 안 되는 제목' }),
    )
    wrapper.findComponent({ name: 'AnalysisFilesTab' }).vm.$emit('explained', { id: 101 })
    await flushPromises()

    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(before + 1)
    expect(wrapper.find('[data-message="lite-mode"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('99')
    expect(wrapper.find('h1').text()).toBe('todo-app')
  })

  it('AC14 "파일" 탭을 누르면 쿼리에 tab=files가 남고 파일 목록을 보여 준다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    const { wrapper, router } = await mountDetail('/analyses/42/map')

    await wrapper.find('[data-tab="files"]').trigger('mousedown', { button: 0 })
    await flushPromises()

    expect(router.currentRoute.value.query).toEqual({ tab: 'files' })
    expect(wrapper.find('[data-tab="files"]').attributes('aria-selected')).toBe('true')
    expect(wrapper.findAll('[data-file-id]')).toHaveLength(2)
  })

  it('WP5_AC5 탭 줄은 BaseTabs(← → 키는 BaseTabs AC11)이고 "파일"을 고르면 ?tab=files다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    const { wrapper, router } = await mountDetail('/analyses/42/map')

    const tabs = wrapper.findAll(RESULT_TAB)
    expect(tabs[2].attributes('data-tab')).toBe('files')
    expect(tabs[2].text()).toBe('파일')
    await tabs[2].trigger('mousedown', { button: 0 })
    await flushPromises()

    expect(router.currentRoute.value.query.tab).toBe('files')
    expect(wrapper.find(`${RESULT_TAB}[aria-selected="true"]`).text()).toBe('파일')
  })

  it('WP5_AC5 키보드로 옮긴 탭은 방문 기록을 쌓지 않고(replace), 누른 탭은 기록에 남긴다(push)', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    const { wrapper, router } = await mountDetail('/analyses/42/map?tab=structure')
    const replace = vi.spyOn(router, 'replace')
    const push = vi.spyOn(router, 'push')
    const tabs = () => wrapper.findAll(RESULT_TAB)

    await tabs()[1].trigger('keydown', { key: 'ArrowRight' })
    await tabs()[2].trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(replace).toHaveBeenCalledTimes(1)
    expect(router.currentRoute.value.query.tab).toBe('files')

    await tabs()[3].trigger('pointerdown')
    await tabs()[3].trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(push).toHaveBeenCalledTimes(1)
    expect(replace).toHaveBeenCalledTimes(1)
  })

  it('AC14 ?tab=files&file=101로 열면 파일 탭과 선택 파일을 복원하고, 뒤로 가기로 이전 선택으로 돌아간다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())

    const { wrapper, router } = await mountDetail('/analyses/42?tab=files&file=101')

    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledWith(42, 101)
    expect(wrapper.find('[data-file-id="101"]').attributes('aria-current')).toBe('true')

    await wrapper.find('[data-file-id="102"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '102' })
    expect(analysesApi.fetchAnalysisFile).toHaveBeenLastCalledWith(42, 102)

    router.back()
    await flushPromises()
    await advance(0)
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '101' })
    expect(analysesApi.fetchAnalysisFile).toHaveBeenLastCalledWith(42, 101)
    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(1)
  })

  it('AC13 개요(프로젝트 한눈에)의 읽는 순서를 누르면 파일 탭에서 그 파일을 선택한다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    // FR-1a AC3: 예전 개요 주소는 한눈에 방으로 간다. 자세한 개요는 "프로젝트 한눈에"를 펼쳐 본다
    const { wrapper, router } = await mountDetail('/analyses/42?tab=overview')
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42')
    await wrapper.get('[data-section="project-glance"] button').trigger('click')
    await flushPromises()

    await wrapper.find('[data-section="reading-order"] a').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.path).toBe('/analyses/42/map')
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '101' })
    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledWith(42, 101)
  })
  it('F-07 AC14 ?tab=flows로 열면 실행 흐름 탭에서 개요 apis를 보여 주고, 단계 경로를 누르면 파일 탭으로 간다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisFlows.mockResolvedValue([
      {
        id: 7,
        method: 'GET',
        path: '/api/todos',
        status: 'DONE',
        errorCode: null,
        errorMessage: null,
        summary: '목록을 조회해요.',
        steps: [
          {
            no: 1,
            layer: 'controller',
            fileId: 101,
            path: 'src/TodoController.java',
            symbol: 'TodoController.list',
            title: '요청 받기',
            description: '설명',
            startLine: 12,
            endLine: 30,
            grade: 'CODE',
          },
        ],
        createdAt: '2026-12-09T10:00:00+09:00',
      },
    ])

    const { wrapper, router } = await mountDetail('/analyses/42?tab=flows')

    expect(wrapper.find('[data-tab="flows"]').attributes('aria-selected')).toBe('true')
    expect(analysesApi.fetchAnalysisFlows).toHaveBeenCalledWith(42)
    expect(wrapper.find('input[data-api="GET /api/todos"]').exists()).toBe(true)

    // WP-5 AC10: 단계에 줄 범위가 있으면 lines가 붙는다
    await wrapper.find('[data-action="open-file"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '101', lines: '12-30' })
  })

  it('F-21a AC14 구조(파일 연결) 탭은 ?tab=structure로 열면 복원하며 연결 목록의 파일을 누르면 파일 탭으로 간다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisStructure.mockResolvedValue({
      nodes: [
        { fileId: 101, path: 'src/A.java', name: 'A.java', layer: 'controller', role: null },
        { fileId: 102, path: 'src/B.java', name: 'B.java', layer: 'service', role: null },
      ],
      edges: [{ from: 101, to: 102, type: 'IMPORT', line: 4 }],
      unresolved: [],
      edgesTruncated: false,
      unresolvedTruncated: false,
    })

    const { wrapper, router } = await mountDetail('/analyses/42?tab=structure')

    const tabs = wrapper.findAll(RESULT_TAB)
    expect(tabs[1].text()).toBe('파일 연결')
    expect(tabs[1].attributes('aria-selected')).toBe('true')
    expect(analysesApi.fetchAnalysisStructure).toHaveBeenCalledWith(42, { scope: 'all' })
    // AX-1 AC18: 기본은 층 지도라 그래프는 "파일 관계" 보기에서 본다
    await wrapper.find('[data-view="graph"]').trigger('click')
    await vi.waitFor(() => expect(wrapper.find('[data-role="structure-graph"]').text()).toBe('1'))

    // UC-4 AC11: 연결 목록은 펼쳤을 때만 그린다
    const edges = wrapper.find('details[data-section="edges"]')
    edges.element.open = true
    await edges.trigger('toggle')
    await wrapper.find('details[data-section="edges"] li a').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '101' })
  })

  it('UC-4 AC9 ?tab=map으로 열어도 파일 연결 탭이 열린다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisStructure.mockResolvedValue({
      nodes: [],
      edges: [],
      unresolved: [],
      edgesTruncated: false,
      unresolvedTruncated: false,
    })

    const { wrapper } = await mountDetail('/analyses/42?tab=map')

    const tabs = wrapper.findAll(RESULT_TAB)
    expect(tabs[1].text()).toBe('파일 연결')
    expect(tabs[1].attributes('aria-selected')).toBe('true')
    expect(analysesApi.fetchAnalysisStructure).toHaveBeenCalledWith(42, { scope: 'all' })
  })

  it('WP5_AC6 ?flow=로 열면 겹친 흐름을 코드 지도에 넘기고, 겹치지 않음을 고르면 flow를 지운다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisStructure.mockResolvedValue({
      nodes: [],
      edges: [],
      unresolved: [],
      edgesTruncated: false,
      unresolvedTruncated: false,
    })
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])

    const { wrapper, router } = await mountDetail('/analyses/42?tab=structure&flow=9')
    const tab = wrapper.findComponent({ name: 'AnalysisStructureTab' })
    expect(tab.props('flowId')).toBe(9)

    tab.vm.$emit('select-flow', null)
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'structure' })
    tab.vm.$emit('select-flow', 10)
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'structure', flow: '10' })
  })

  it('WP5_AC26 실행 흐름 탭에 ?flow=&step=을 넘기고, 시나리오를 바꾸면 기록에 남겨 뒤로 가기로 이전 시나리오·단계로 돌아온다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])

    const { wrapper, router } = await mountDetail('/analyses/42?tab=flows&flow=8&step=2')
    const tab = wrapper.findComponent({ name: 'AnalysisFlowsTab' })
    expect(tab.props('flowId')).toBe(8)
    expect(tab.props('step')).toBe(2)

    tab.vm.$emit('select-flow', 7, { step: 1, replace: false })
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'flows', flow: '7', step: '1' })
    tab.vm.$emit('select-flow', 7, { step: 3, replace: true })
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'flows', flow: '7', step: '3' })

    router.back()
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'flows', flow: '8', step: '2' })
    expect(wrapper.findComponent({ name: 'AnalysisFlowsTab' }).props('step')).toBe(2)

    tab.vm.$emit('flow-deleted', 8)
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'flows' })
  })

  it('F-21a AC14 남의 공개 분석에서도 구조 탭을 연다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ mine: false, owner: { id: 7, nickname: 'vibecoder' } }),
    )
    analysesApi.fetchAnalysisStructure.mockResolvedValue({
      nodes: [],
      edges: [],
      unresolved: [],
      edgesTruncated: false,
      unresolvedTruncated: false,
    })

    const { wrapper } = await mountDetail('/analyses/42?tab=structure')

    expect(wrapper.find(`${RESULT_TAB}[aria-selected="true"]`).text()).toBe('파일 연결')
    await wrapper.find('[data-view="graph"]').trigger('click')
    expect(wrapper.find('[data-message="map-no-edges"]').exists()).toBe(true)
  })

  it('#200 → UX-17 끝난 분석에는 "← 내 분석" 링크가 없다 (옆 메뉴 내 프로젝트가 맡는다). 남의 공개 분석에는 주인 이름', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    const own = await mountDetail()
    expect(own.wrapper.find('[data-action="back-to-mine"]').exists()).toBe(false)

    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ mine: false, owner: { id: 7, nickname: 'vibecoder' } }),
    )
    const other = await mountDetail()
    expect(other.wrapper.find('[data-action="back-to-mine"]').exists()).toBe(false)
    expect(other.wrapper.text()).not.toContain('내 분석')
    expect(other.wrapper.find('[data-section="owner"]').text()).toBe('vibecoder님의 분석')
  })

  it('#200 상세를 못 받아 누구 것인지 모르면 "← 내 분석" 링크를 남긴다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockRejectedValue(apiError(500, { code: 'COMMON_500' }))
    const { wrapper } = await mountDetail()
    expect(wrapper.find('[data-error="detail"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="back-to-mine"]').exists()).toBe(true)
  })

  it('F-08 AC8 개념 탭은 실행 흐름 다음이고, ?tab=concepts로 열면 복원하며 위치를 누르면 파일 탭으로 간다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [
        {
          concept: {
            id: 12,
            name: '의존성 주입 (DI)',
            category: 'spring',
            difficulty: 'BEGINNER',
            summary: '요약',
            avgRating: 0,
            wishCount: 0,
          },
          fileId: 102,
          filePath: 'src/TodoService.java',
          lineHint: 'L8',
          contextNote: '생성자로 받습니다.',
        },
      ],
      pendingCount: 0,
    })

    const { wrapper, router } = await mountDetail('/analyses/42?tab=concepts')

    // FR-1a AC3: 예전 개념 탭 주소는 배우기 방 "개념"으로 간다
    expect(router.currentRoute.value.path).toBe('/analyses/42/learn')
    const tabs = wrapper.findAll(LEARN_TAB)
    expect(tabs.map((t) => t.text())).toEqual(['개념', '퀴즈'])
    expect(tabs[0].attributes('aria-selected')).toBe('true')
    expect(analysesApi.fetchAnalysisConcepts).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-concept-id="12"]').exists()).toBe(true)

    await wrapper.find('[data-action="open-file"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42/map')
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '102' })
  })

  it('F-14 AC9 퀴즈 탭은 개념 다음이고, ?tab=quiz로 열면 복원해 문항 수와 풀이 링크를 보여 준다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({
      quizId: 3,
      analysisId: 42,
      questions: [1, 2, 3, 4, 5].map((n) => ({
        id: n,
        no: n,
        question: 'q',
        choices: ['a', 'b', 'c', 'd'],
      })),
      lastAttempt: null,
    })

    const { wrapper } = await mountDetail('/analyses/42?tab=quiz')

    const tabs = wrapper.findAll(LEARN_TAB)
    expect(tabs.map((t) => t.text())).toEqual(['개념', '퀴즈'])
    expect(tabs[1].attributes('aria-selected')).toBe('true')
    expect(quizzesApi.fetchAnalysisQuiz).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-message="count"]').text()).toBe('객관식 5문항')
    // UX-7 AC59: 기본은 탭 안 "한 문항씩", "한 번에 보기"를 고르면 풀이 화면 링크
    expect(wrapper.find('[data-action="start-quiz"]').exists()).toBe(true)
    await wrapper.get('[data-action="quiz-mode"][data-mode="all"]').trigger('click')
    expect(wrapper.find('[data-action="start-quiz"]').attributes('href')).toBe('/analyses/42/quiz')
    localStorage.removeItem('vibenote.quizMode')
  })

  it('UX-7 AC89 퀴즈 탭 아래 실무 과제의 근거 보기를 누르면 파일 탭에서 그 줄을 칠한다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({
      quizId: 3,
      analysisId: 42,
      questions: [],
      lastAttempt: null,
    })
    analysesApi.fetchPracticeTasks.mockResolvedValue({
      tasks: [
        {
          rule: 'SYSTEM_OUT',
          title: '콘솔 출력 대신 로그 쓰기',
          why: '운영에서는 로그로 남겨요.',
          fixHint: 'Logger를 써요.',
          fileId: 101,
          path: 'src/A.java',
          startLine: 1,
          endLine: 2,
        },
      ],
    })

    const { router, wrapper } = await mountDetail('/analyses/42?tab=quiz')

    expect(analysesApi.fetchPracticeTasks).toHaveBeenCalledWith(42, expect.anything())
    const panel = wrapper.get('[data-panel="quiz"]')
    expect(panel.text()).toContain('실무 수준으로 고쳐 보기')
    await panel.get('button[data-action="show-evidence"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toMatchObject({
      tab: 'files',
      file: '101',
      lines: '1-2',
    })
  })

  it('L-1a AC10 재생성을 시작하고 다른 탭에 갔다 돌아와도 만드는 중을 이어 가고, 실패하면 서버가 돌려준 횟수를 보인다', async () => {
    const done = status({ status: 'DONE', progress: 100 })
    analysesApi.fetchAnalysisStatus
      .mockResolvedValueOnce(done)
      .mockResolvedValue({ ...done, quizStatus: 'GENERATING' })
    analysesApi.fetchAnalysis.mockResolvedValue({
      ...detail(),
      quizStatus: 'FAILED',
      quizRegenerationsLeft: 2,
    })
    quizzesApi.fetchAnalysisQuiz.mockRejectedValue(
      apiError(404, { code: 'QUIZ_404', message: '퀴즈를 찾을 수 없어요.' }),
    )
    quizzesApi.regenerateQuiz.mockResolvedValue({
      analysisId: 42,
      quizStatus: 'GENERATING',
      quizRegenerationsLeft: 1,
    })

    const { wrapper } = await mountDetail('/analyses/42?tab=quiz')
    await wrapper.find('[data-action="regenerate"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-message="generating"]').exists()).toBe(true)

    await wrapper.findAll(LEARN_TAB)[0].trigger('mousedown', { button: 0 })
    await flushPromises()
    await wrapper.find('[data-tab="quiz"]').trigger('mousedown', { button: 0 })
    await flushPromises()

    expect(wrapper.find('[data-message="generating"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="regenerate"]').exists()).toBe(false)
    const before = analysesApi.fetchAnalysisStatus.mock.calls.length
    await advance(2000)
    expect(analysesApi.fetchAnalysisStatus.mock.calls.length).toBe(before + 1)

    // 생성이 실패로 끝나면 서버가 쓴 횟수를 돌려준다 (AU-1 AC5): 다시 받은 남은 횟수(2회)를 보인다
    analysesApi.fetchAnalysisStatus.mockResolvedValue({ ...done, quizStatus: 'FAILED' })
    await advance(2000)
    expect(wrapper.find('[data-action="regenerate"]').text()).toBe('퀴즈 다시 만들기 (남은 2회)')
  })
})

describe('AnalysisDetailView 저장소 링크 (F-05b AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC14 URL 분석이면 제목 근처에 새 탭으로 여는 "저장소 보기" 링크가 있다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ sourceType: 'URL', sourceUrl: 'https://github.com/octo/todo-app' }),
    )

    const { wrapper } = await mountDetail()

    const link = wrapper.find('[data-action="source"]')
    expect(link.exists()).toBe(true)
    expect(link.text()).toBe('저장소 보기')
    expect(link.attributes('href')).toBe('https://github.com/octo/todo-app')
    expect(link.attributes('target')).toBe('_blank')
    expect(link.attributes('rel')).toBe('noopener noreferrer')
  })

  it('AC14 ZIP 분석에는 링크가 없다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ sourceUrl: null }))

    const { wrapper } = await mountDetail()

    expect(wrapper.find('h1').text()).toBe('todo-app')
    expect(wrapper.find('[data-action="source"]').exists()).toBe(false)
  })

  it('AC14 저장소 수집에 실패하면 errorMessage와 다시 요청하기를 보여 준다', async () => {
    const message =
      '저장소를 찾을 수 없어요. 공개 저장소인지, 주소가 맞는지, 기본 브랜치에 코드가 있는지 확인해 주세요.'
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      status({ status: 'FAILED', progress: 5, errorCode: 'ANALYSIS_004', errorMessage: message }),
    )

    const { wrapper } = await mountDetail()

    expect(wrapper.find('[data-message="failed"]').text()).toContain(message)
    expect(wrapper.find('[data-action="retry"]').text()).toBe('다시 요청하기')
  })
})

describe('AnalysisDetailView 분석 관리·공개 분석 (F-19)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('AC13 주인이면 관리 영역, 메모(줄바꿈 유지), DONE일 때 "커뮤니티에 질문하기" 링크를 보여 준다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ memo: 'JWT 필터\n순서 다시 보기' }))

    const { wrapper } = await mountDetail()

    expect(wrapper.find('[aria-label="분석 관리"]').exists()).toBe(true)
    expect(wrapper.find('[data-section="memo"]').text()).toBe('JWT 필터\n순서 다시 보기')
    expect(wrapper.find('[data-section="owner"]').exists()).toBe(false)
    const ask = wrapper.find('[data-action="ask-community"]')
    expect(ask.text()).toBe('커뮤니티에 질문하기')
    expect(ask.attributes('href')).toBe('/community/write?analysisId=42')
  })

  it('이슈 467 관리·공유는 접혀 있다가 버튼으로 열고, Esc로 닫으면 포커스가 버튼으로 돌아온다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())

    const { wrapper } = await mountAt(RouterViewHost, '/analyses/42', {
      beforeNavigate: login,
      attachTo: document.body,
    })
    await flushPromises()

    const toggle = wrapper.find('[data-action="toggle-manage"]')
    const region = wrapper.find('#analysis-manage')
    expect(toggle.text()).toContain('관리·공유')
    expect(toggle.attributes('aria-expanded')).toBe('false')
    expect(toggle.attributes('aria-controls')).toBe('analysis-manage')
    expect(region.isVisible()).toBe(false)
    // 공유 범위 설명·내보내기·커뮤니티 질문은 메뉴 안에 그대로 있다 (AC4)
    expect(region.find('[aria-label="분석 관리"]').exists()).toBe(true)
    expect(region.find('[data-action="ask-community"]').exists()).toBe(true)
    // 첫 화면에서 방(여정 막대)이 관리 항목보다 먼저 보이게: 접힌 동안 관리 패널은 보이지 않는다
    expect(wrapper.find('[data-role="journey-rail"]').exists()).toBe(true)

    await toggle.trigger('click')
    expect(toggle.attributes('aria-expanded')).toBe('true')
    expect(region.isVisible()).toBe(true)

    await region.find('[data-action="ask-community"]').trigger('keydown', { key: 'Escape' })
    expect(toggle.attributes('aria-expanded')).toBe('false')
    expect(region.isVisible()).toBe(false)
    expect(document.activeElement).toBe(toggle.element)
    wrapper.unmount()
  })

  it('이슈 467 남의 분석에는 관리·공유 버튼이 없다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ mine: false, owner: { id: 7, nickname: 'vibecoder' } }),
    )

    const { wrapper } = await mountDetail()

    expect(wrapper.find('[data-action="toggle-manage"]').exists()).toBe(false)
  })

  it('#211 내 분석이 DONE이면 진행 중인 분석 챌린지 달성도를 보여 준다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    challengesApi.fetchMyChallenges.mockResolvedValue(
      page([myChallenge(5, { goalType: 'ANALYSIS_COUNT', goalValue: 3, progress: 2 })]),
    )

    const { wrapper } = await mountDetail()

    expect(wrapper.find('[data-challenge-id="5"]').text()).toContain('2 / 3회')
  })

  it('#211 남의 분석이거나 진행 중이면 챌린지 달성도를 부르지 않는다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ mine: false, owner: { id: 7, nickname: 'vibecoder' } }),
    )
    await mountDetail()

    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      status({ status: 'EXPLAINING', progress: 45 }),
    )
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ status: 'EXPLAINING', overview: null }))
    await mountDetail()

    expect(challengesApi.fetchMyChallenges).not.toHaveBeenCalled()
  })

  it('AC13 FAILED면 관리 영역(삭제)은 있고 질문 링크는 없다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      status({ status: 'FAILED', progress: 40, errorCode: 'LLM_503', errorMessage: '실패' }),
    )
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ status: 'FAILED', overview: null }))

    const { wrapper } = await mountDetail()

    expect(wrapper.find('[data-action="delete"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="ask-community"]').exists()).toBe(false)
  })

  it('AC13 진행 중이면 관리 영역에서 제목·메모를 고칠 수 있고, 공개는 꺼져 있으며 삭제·질문은 없다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      status({ status: 'EXPLAINING', progress: 45 }),
    )
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ status: 'EXPLAINING', progress: 45, overview: null, memo: '나중에 볼 것' }),
    )

    const { wrapper } = await mountDetail()

    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[aria-label="분석 관리"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="edit"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="visibility"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-action="delete"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="ask-community"]').exists()).toBe(false)
    expect(wrapper.find('[data-section="memo"]').text()).toBe('나중에 볼 것')
    // 진행 상태 화면은 그대로다
    expect(wrapper.text()).toContain('설명 생성 중')
  })

  it('AC13 진행 중에 상세를 못 불러오면 서버 message와 "다시 시도" 버튼을 보여 준다', async () => {
    const message = '서버에서 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.'
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      status({ status: 'EXPLAINING', progress: 45 }),
    )
    analysesApi.fetchAnalysis
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message }))
      .mockResolvedValue(detail({ status: 'EXPLAINING', overview: null }))

    const { wrapper } = await mountDetail()
    expect(wrapper.find('[data-error="detail"]').text()).toBe(message)
    // 다음 폴링이 상세를 다시 부르지 않는다 (같은 단계)
    await advance(2000)
    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(1)

    await wrapper.find('[data-action="retry-detail"]').trigger('click')
    await flushPromises()

    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[aria-label="분석 관리"]').exists()).toBe(true)
  })

  it('AC13 FAILED에서 상세를 못 불러오면 서버 message와 "다시 시도" 버튼을 보여 준다', async () => {
    const message = '서버에서 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.'
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      status({ status: 'FAILED', progress: 40, errorCode: 'LLM_503', errorMessage: '실패' }),
    )
    analysesApi.fetchAnalysis
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message }))
      .mockResolvedValue(detail({ status: 'FAILED', overview: null }))

    const { wrapper } = await mountDetail()
    expect(wrapper.find('[data-message="failed"]').text()).toContain('실패')
    expect(wrapper.find('[data-error="detail"]').text()).toBe(message)

    await wrapper.find('[data-action="retry-detail"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-action="delete"]').exists()).toBe(true)
  })

  it('AC13 삭제에 성공하면 내 분석 목록으로 이동한다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.deleteAnalysis.mockResolvedValue(undefined)
    vi.spyOn(window, 'confirm').mockReturnValue(true)

    const { wrapper, router } = await mountDetail()
    // 목록 화면은 지연 로딩 라우트라 이동 완료 대신 이동 요청을 확인한다
    const push = vi.spyOn(router, 'push')
    await wrapper.find('[data-action="delete"]').trigger('click')
    await flushPromises()

    expect(analysesApi.deleteAnalysis).toHaveBeenCalledWith(42)
    expect(push).toHaveBeenCalledWith({ name: 'analyses' })
  })

  it('AC13 제목을 고치면 h1이 바뀐 제목으로 바뀐다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.updateAnalysis.mockResolvedValue(detail({ title: '할 일 앱 백엔드' }))

    const { wrapper } = await mountDetail()
    await wrapper.find('[data-action="edit"]').trigger('click')
    await wrapper.find('[data-field="title"]').setValue('할 일 앱 백엔드')
    await wrapper.find('[data-form="edit"]').trigger('submit')
    await flushPromises()

    expect(wrapper.find('h1').text()).toBe('할 일 앱 백엔드')
  })

  it('AC14 → FR-1a AC2 남의 공개 분석이면 닉네임 링크, 배우기 방에 퀴즈 없음, 관리·질문·메모 없음', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ mine: false, memo: null, isPublic: true, owner: { id: 7, nickname: 'vibecoder' } }),
    )

    const { wrapper } = await mountDetail('/analyses/42?tab=quiz')

    const owner = wrapper.find('[data-section="owner"] a')
    expect(owner.text()).toBe('vibecoder님의 분석')
    expect(owner.attributes('href')).toBe('/users/7')
    expect(wrapper.findAll(LEARN_TAB).map((t) => t.text())).toEqual(['개념'])
    // WP-11 AC30 → FR-1a AC5: 로그인한 회원에게는 남의 분석에도 AI에게 묻기 버튼
    expect(wrapper.get('[data-action="open-drawer"]').text()).toBe('AI에게 묻기')
    // ?tab=quiz로 들어와도 볼 수 있는 "개념"을 연다
    expect(wrapper.find(`${LEARN_TAB}[aria-selected="true"]`).text()).toBe('개념')
    expect(wrapper.find('[aria-label="분석 관리"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="ask-community"]').exists()).toBe(false)
    expect(wrapper.find('[data-section="memo"]').exists()).toBe(false)
    expect(quizzesApi.fetchAnalysisQuiz).not.toHaveBeenCalled()
  })

  it('AC14 남의 분석의 실행 흐름 탭은 읽기 전용이다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ mine: false, owner: { id: 7, nickname: 'vibecoder' } }),
    )

    const { wrapper } = await mountDetail('/analyses/42?tab=flows')

    expect(wrapper.find('[aria-label="API 선택"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="request-flows"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('아직 만든 실행 흐름이 없어요.')
  })

  it('AC12 수집에 실패한 URL 분석은 FAILED 화면에도 상태의 sourceUrl로 "저장소 보기" 링크를 보여 준다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      status({
        status: 'FAILED',
        progress: 5,
        errorCode: 'ANALYSIS_004',
        errorMessage: '저장소를 찾을 수 없어요.',
        sourceUrl: 'https://github.com/octo/todo-app',
      }),
    )
    analysesApi.fetchAnalysis.mockRejectedValue(apiError(500, { code: 'COMMON_500' }))

    const { wrapper } = await mountDetail()

    const link = wrapper.find('[data-action="source"]')
    expect(link.attributes('href')).toBe('https://github.com/octo/todo-app')
    expect(link.attributes('target')).toBe('_blank')
    expect(wrapper.find('[data-message="failed"]').exists()).toBe(true)
  })
})

describe('AnalysisDetailView 실패 분석 재실행 (L-1a AC9)', () => {
  const failedStatus = (partial) =>
    status({
      status: 'FAILED',
      progress: 40,
      errorCode: 'LLM_503',
      errorMessage: 'AI 응답 실패',
      ...partial,
    })
  const failedUrl = () =>
    detail({
      status: 'FAILED',
      overview: null,
      sourceType: 'URL',
      sourceUrl: 'https://github.com/octo/todo-app',
    })

  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('AC9 URL 분석이면 "같은 설정으로 다시 실행"을 누르면 새 분석으로 바꿔 진행 상태를 다시 폴링한다', async () => {
    analysesApi.fetchAnalysisStatus.mockImplementation(async (id) =>
      id === 57 ? status({ analysisId: 57, status: 'FETCHING', progress: 5 }) : failedStatus(),
    )
    analysesApi.fetchAnalysis.mockImplementation(async (id) =>
      id === 57 ? detail({ id: 57, status: 'FETCHING', overview: null }) : failedUrl(),
    )
    analysesApi.rerunAnalysis.mockResolvedValue({ analysisId: 57, status: 'FETCHING' })

    const { wrapper, router } = await mountDetail()
    const replace = vi.spyOn(router, 'replace')
    const button = wrapper.find('[data-action="rerun"]')
    expect(button.text()).toBe('같은 설정으로 다시 실행')
    expect(wrapper.find('[data-message="zip-rerun"]').exists()).toBe(false)

    await button.trigger('click')
    await flushPromises()

    expect(analysesApi.rerunAnalysis).toHaveBeenCalledWith(42)
    expect(replace).toHaveBeenCalledWith({ path: '/analyses/57' })
    expect(router.currentRoute.value.path).toBe('/analyses/57')
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenLastCalledWith(57)
    expect(wrapper.text()).toContain('코드 수집 중')
    expect(wrapper.find('[data-action="rerun"]').exists()).toBe(false)

    await advance(2000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenLastCalledWith(57)
    wrapper.unmount()
  })

  it('AC9 요청 중에는 버튼이 비활성이다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(failedStatus())
    analysesApi.fetchAnalysis.mockResolvedValue(failedUrl())
    analysesApi.rerunAnalysis.mockReturnValue(new Promise(() => {}))

    const { wrapper } = await mountDetail()
    await wrapper.find('[data-action="rerun"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-action="rerun"]').attributes('disabled')).toBeDefined()
    expect(analysesApi.rerunAnalysis).toHaveBeenCalledTimes(1)
  })

  it('AC9 429·409·404면 버튼 아래에 서버 메시지를 보이고 화면은 그대로다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(failedStatus())
    analysesApi.fetchAnalysis.mockResolvedValue(failedUrl())
    const message = '오늘 분석 요청 횟수(5회)를 모두 썼어요.'
    analysesApi.rerunAnalysis.mockRejectedValue(apiError(429, { code: 'ANALYSIS_429', message }))

    const { wrapper, router } = await mountDetail()
    await wrapper.find('[data-action="rerun"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="rerun"]').text()).toBe(message)
    expect(router.currentRoute.value.path).toBe('/analyses/42')
    expect(wrapper.find('[data-action="rerun"]').attributes('disabled')).toBeUndefined()
    expect(wrapper.find('[data-message="failed"]').text()).toContain('AI 응답 실패')
  })

  it('AU-1 AC18 크기 때문에 실패한 URL 분석은 다시 실행 대신 ZIP 안내와 버튼만 보인다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      failedStatus({
        progress: 5,
        errorCode: 'ANALYSIS_413',
        errorMessage: '저장소 아카이브가 200MB를 넘습니다. ZIP으로 필요한 코드만 올려 주세요.',
        sourceUrl: 'https://github.com/octo/todo-app',
      }),
    )
    analysesApi.fetchAnalysis.mockResolvedValue(failedUrl())

    const { wrapper } = await mountDetail()

    expect(wrapper.find('[data-action="rerun"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="too-large"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="zip"]').attributes('href')).toBe('/analyses/new?source=ZIP')
    // Codex #549: 하위 폴더를 골라도 저장소 아카이브 전체를 받으므로 ANALYSIS_413은 그대로라 "하위 폴더만 분석"은 두지 않는다
    expect(wrapper.find('[data-action="subdir"]').exists()).toBe(false)
    expect(wrapper.get('[data-message="too-large"]').text()).toContain('필요한 폴더만 ZIP으로')
  })

  it('AC9 ZIP 분석이면 ZIP을 다시 올리라고 안내하고 요청 화면 링크를 보여 준다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(failedStatus())
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ status: 'FAILED', overview: null }))

    const { wrapper } = await mountDetail()

    expect(wrapper.find('[data-message="zip-rerun"]').text()).toBe(
      'ZIP 분석은 원본을 보관하지 않아요. ZIP 파일을 다시 올려 주세요.',
    )
    expect(wrapper.find('a[data-action="retry"]').attributes('href')).toBe('/analyses/new')
    expect(wrapper.find('[data-action="rerun"]').exists()).toBe(false)
  })

  it('AC9 상세를 아직 못 불러왔으면 기존 "다시 요청하기" 링크를 보인다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(failedStatus())
    analysesApi.fetchAnalysis.mockRejectedValue(apiError(500, { code: 'COMMON_500', message: 'x' }))

    const { wrapper } = await mountDetail()

    expect(wrapper.find('a[data-action="retry"]').text()).toBe('다시 요청하기')
    expect(wrapper.find('[data-action="rerun"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="zip-rerun"]').exists()).toBe(false)
  })
})

describe('AnalysisDetailView 프로젝트 링크 (P-1a AC16)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  const ref = {
    project: { id: 12, name: 'todo-app' },
    version: {
      id: 31,
      number: 2,
      commitSha: '9f2c4e1a7b3d5f60812c9e4a1b2c3d4e5f607182',
      commitMessage: 'feat: JWT 로그인',
      committedAt: '2026-11-28T14:02:11+09:00',
    },
  }

  it('AC16 주인이면 제목 근처에 "프로젝트 이름 · v번호" 링크(→ /projects/:id)가 있다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail(ref))

    const { wrapper } = await mountDetail()

    const link = wrapper.find('a[data-section="project"]')
    expect(link.text()).toBe('todo-app · v2')
    expect(link.attributes('href')).toBe('/projects/12')
  })

  it('이슈466_AC1 다음 행동에 분석의 프로젝트 id를 넘긴다 (면접 준비 링크)', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail(ref))

    const { wrapper } = await mountDetail()

    expect(wrapper.findComponent({ name: 'AnalysisNextAction' }).props('projectId')).toBe(12)
  })

  it('AC16 버전이 아직 없으면 이름만 링크로 보인다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'FETCHING', progress: 5 }))
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ ...ref, version: null, status: 'FETCHING', overview: null }),
    )

    const { wrapper } = await mountDetail()

    const link = wrapper.find('a[data-section="project"]')
    expect(link.text()).toBe('todo-app')
    expect(link.attributes('href')).toBe('/projects/12')
    wrapper.unmount()
  })

  it('AC16 주인이 아니면(공개·팀 공유) 링크 없이 이름만 보인다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ ...ref, mine: false, owner: { id: 7, nickname: 'vibecoder' } }),
    )

    const { wrapper } = await mountDetail()

    const label = wrapper.find('[data-section="project"]')
    expect(label.text()).toBe('todo-app · v2')
    expect(label.element.tagName).not.toBe('A')
    expect(label.find('a').exists()).toBe(false)
  })
})

describe('AnalysisDetailView ZIP 다시 올리기 (P-1a AC4·AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC15 실패한 내 ZIP 분석의 "ZIP 다시 올리기"는 같은 프로젝트의 새 버전으로 간다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      status({
        status: 'FAILED',
        progress: 15,
        errorCode: 'ANALYSIS_415',
        errorMessage: '지원하지 않는 스택',
      }),
    )
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({
        status: 'FAILED',
        overview: null,
        project: { id: 13, name: 'shop.zip' },
        version: null,
      }),
    )

    const { wrapper } = await mountDetail()

    expect(wrapper.find('a[data-action="retry"]').attributes('href')).toBe(
      '/analyses/new?projectId=13',
    )
  })
})

describe('AnalysisDetailView 면접 준비 탭 (I-1a AC12·AC13·AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockImplementation(async (_, fileId) => ({
      ...files.find((f) => f.id === fileId),
      content: 'a\nb\nc\nd',
    }))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AX1 AC42 → FR-1a AC3 예전 ?tab=interview는 말하기 방으로 간다 (내 분석이면 면접 준비)', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ project: { id: 9, name: 'todo-app' }, version: { id: 3, number: 1 } }),
    )

    const { wrapper, router } = await mountDetail('/analyses/42?tab=interview')

    expect(router.currentRoute.value.fullPath).toBe('/analyses/42/talk')
    expect(wrapper.get('[aria-current="page"][data-room]').attributes('data-room')).toBe('TALK')
    expect(wrapper.findComponent({ name: 'InterviewTab' }).exists()).toBe(true)
  })

  it('AX1 AC42 → FR-1a AC3 남의 공개 분석이면 ?tab=interview여도 말하기 방에서 내 분석이 아니라고 알린다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ mine: false, isPublic: true, owner: { id: 7, nickname: 'vibecoder' } }),
    )

    const { wrapper, router } = await mountDetail('/analyses/42?tab=interview')

    expect(router.currentRoute.value.path).toBe('/analyses/42/talk')
    expect(wrapper.find('[data-message="talk-not-mine"]').exists()).toBe(true)
    expect(wrapper.findComponent({ name: 'InterviewTab' }).exists()).toBe(false)
    expect(interviewsApi.fetchInterview).not.toHaveBeenCalled()
  })

  it('AC15 ?tab=files&file=101&lines=2-3이면 그 줄들을 강조하고, 다른 파일을 고르면 lines를 지운다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())

    const { wrapper, router } = await mountDetail('/analyses/42?tab=files&file=101&lines=2-3')

    const marked = wrapper.findAll('[data-highlighted="true"]')
    expect(marked.map((l) => l.attributes('data-line'))).toEqual(['2', '3'])

    await wrapper.find('[data-file-id="102"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '102' })
    expect(wrapper.findAll('[data-highlighted="true"]')).toHaveLength(0)
  })

  it('AC15 lines 형식이 틀리면 강조하지 않고 파일만 보인다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())

    const { wrapper } = await mountDetail('/analyses/42?tab=files&file=101&lines=30-12')

    expect(wrapper.findAll('[data-line]')).toHaveLength(4)
    expect(wrapper.findAll('[data-highlighted="true"]')).toHaveLength(0)
  })
})

describe('AnalysisDetailView 예전 바뀐 부분 주소 (AX-1 AC42)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AX1 AC42 ?tab=changes&base=..는 코드 지도 "바뀐 파일만"을 켠 채 열고 기준(base)을 남긴다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ baseVersionNumber: 1 }))

    const { wrapper, router } = await mountDetail('/analyses/42?tab=changes&base=40')

    expect(router.currentRoute.value.query).toEqual({ tab: 'structure', changed: '1', base: '40' })
    expect(wrapper.find(`${RESULT_TAB}[aria-selected="true"]`).text()).toBe('파일 연결')
    expect(wrapper.findAll(RESULT_TAB).map((t) => t.text())).not.toContain('바뀐 부분')
    expect(wrapper.findComponent({ name: 'AnalysisStructureTab' }).props('initialChanged')).toBe(
      true,
    )
    // 기준 유지: base를 지도까지 넘긴다 (Codex 리뷰)
    expect(wrapper.findComponent({ name: 'AnalysisStructureTab' }).props('initialBase')).toBe(40)
    expect(analysesApi.fetchAnalysisChanges).not.toHaveBeenCalled()
  })

  it('AX1 AC42 → FR-1a AC3 ?tab=overview·?glance=1은 한눈에 방으로 간다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())

    const { wrapper, router } = await mountDetail('/analyses/42?tab=overview')
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42')
    expect(wrapper.find('[data-section="project-id"]').text()).toContain('Todo 서비스')
    wrapper.unmount()

    const glance = await mountDetail('/analyses/42?glance=1')
    expect(glance.router.currentRoute.value.fullPath).toBe('/analyses/42')
  })
})

describe('AnalysisDetailView 코드 검색·내보내기 (WP-11 AC14·AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockImplementation(async (_, fileId) => ({
      ...files.find((f) => f.id === fileId),
      content: 'a\nb',
    }))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC14 파일 탭 코드 검색 결과 줄을 누르면 ?tab=files&file=&lines=로 그 줄을 연다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.searchAnalysisCode.mockResolvedValue({
      query: 'Todo',
      hits: [{ fileId: 102, path: 'src/TodoService.java', line: 2, preview: 'b' }],
      truncated: false,
    })

    const { wrapper, router } = await mountDetail('/analyses/42?tab=files&file=101')
    await wrapper.find('[data-section="code-search"] input[name="q"]').setValue(' Todo ')
    await wrapper.find('[data-section="code-search"] form').trigger('submit')
    await flushPromises()

    expect(analysesApi.searchAnalysisCode).toHaveBeenCalledWith(42, 'Todo', {
      signal: expect.any(AbortSignal),
    })
    await wrapper.find('[data-action="open-hit"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '102', lines: '2' })
  })

  it('AC15 완료된 내 분석의 머리에만 "Markdown으로 내보내기"가 있다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    const { wrapper } = await mountDetail('/analyses/42')
    expect(wrapper.find('[data-action="export-markdown"]').text()).toContain(
      'Markdown으로 내보내기',
    )
    wrapper.unmount()

    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ mine: false, isPublic: true, owner: { id: 7, nickname: 'vibecoder' } }),
    )
    const other = await mountDetail('/analyses/42')
    expect(other.wrapper.find('[data-action="export-markdown"]').exists()).toBe(false)
  })

  it('NU3 #537 내보내기 버튼에 분석의 sourceType·sourceUrl·isPublic을 넘겨 Markdown 복사의 저장소 링크 기본값을 정한다', async () => {
    const REPO = 'https://github.com/octo/todo-app'
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ sourceType: 'URL', sourceUrl: REPO, isPublic: true }),
    )
    const { wrapper } = await mountDetail('/analyses/42')
    const button = wrapper.findComponent(AnalysisExportButton)
    expect(button.props()).toMatchObject({ sourceType: 'URL', sourceUrl: REPO, isPublic: true })
    wrapper.unmount()

    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    const zip = await mountDetail('/analyses/42')
    expect(zip.wrapper.findComponent(AnalysisExportButton).props()).toMatchObject({
      sourceType: 'ZIP',
      isPublic: false,
    })
  })

  it('AU-1 AC58 → FR-1a AC3·AC5 예전 ?tab=ask 주소는 한눈에 방 위에 서랍 묻기(?drawer=ask)를 연다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchConversations.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })

    const { wrapper, router } = await mountDetail('/analyses/42?tab=ask')

    expect(router.currentRoute.value.path).toBe('/analyses/42')
    expect(router.currentRoute.value.query).toEqual({ drawer: 'ask' })
    expect(wrapper.find('aside[data-role="side-drawer"] [data-section="code-qa"]').exists()).toBe(
      true,
    )
  })

  it('AC30 → FR-1a AC3·AC5 예전 ?tab=qa 주소는 서랍 묻기를 열고, 파일을 골랐으면 지도 방 파일 보기 위에 연다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchConversations.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })

    const { wrapper, router } = await mountDetail('/analyses/42?tab=qa')

    expect(router.currentRoute.value.query).toEqual({ drawer: 'ask' })
    const panel = wrapper.get('aside[data-role="side-drawer"]')
    expect(panel.find('[data-section="code-qa"]').exists()).toBe(true)
    // 서랍이 열려 있으면 여는 버튼은 숨긴다
    expect(wrapper.find('[data-action="open-drawer"]').exists()).toBe(false)
    expect(analysesApi.fetchConversations).toHaveBeenCalledWith(42, { page: 1 }, expect.anything())
    wrapper.unmount()

    const withFile = await mountDetail('/analyses/42?tab=question&file=101')
    expect(withFile.router.currentRoute.value.path).toBe('/analyses/42/map')
    expect(withFile.router.currentRoute.value.query).toEqual({
      tab: 'files',
      file: '101',
      drawer: 'ask',
    })
    expect(withFile.wrapper.find('aside[data-role="side-drawer"]').exists()).toBe(true)
  })

  it('WP15 AC15 → FR-1a AC5 고른 대화는 ?conversation=으로 주소에 남고 새로 고침 뒤에도 그 대화를 연다 (예전 ?ask=1도 서랍)', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchConversations.mockResolvedValue({
      items: [{ conversationId: 70, title: 'q', turns: 1, lastAskedAt: '2026-12-10T10:00:00' }],
      page: 1,
      size: 20,
      total: 1,
    })
    analysesApi.fetchConversation.mockResolvedValue([])

    const { wrapper, router } = await mountDetail('/analyses/42?ask=1&conversation=70')
    expect(router.currentRoute.value.query).toEqual({ drawer: 'ask', conversation: '70' })
    expect(analysesApi.fetchConversation).toHaveBeenCalledWith(42, 70, expect.anything())

    await wrapper.find('[data-action="new-conversation"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ drawer: 'ask' })

    await wrapper.find('[data-action="select-conversation"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ drawer: 'ask', conversation: '70' })
  })

  it('UC-5 AC4 → FR-1a AC5 서랍에서 새 대화가 생겨도 지금 보기를 바꾸지 않고, 보기를 옮겨도 그 대화를 그대로 연다 (PR #499 Codex)', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchConversations.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    analysesApi.fetchConversation.mockResolvedValue([])
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])

    const { wrapper, router } = await mountDetail('/analyses/42/map?tab=files&drawer=ask')
    wrapper.findComponent({ name: 'CodeQaPanel' }).vm.$emit('select-conversation', 81)
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({
      tab: 'files',
      drawer: 'ask',
      conversation: '81',
    })

    await wrapper.find('[data-tab="flows"]').trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({
      tab: 'flows',
      drawer: 'ask',
      conversation: '81',
    })
    expect(wrapper.findComponent({ name: 'CodeQaPanel' }).props('conversationId')).toBe(81)
  })

  it('UC-5 AC6 → FR-1a AC5 서랍을 연 채 지도 방 안 보기를 옮겼다 돌아와도 보던 대화를 그대로 연다 (남긴 초안이 그 대화에 이어 묻게, PR 499 Codex)', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchConversations.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    analysesApi.fetchConversation.mockResolvedValue([])

    const { wrapper, router } = await mountDetail('/analyses/42/map?drawer=ask&conversation=70')
    await wrapper.find('[data-tab="files"]').trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(router.currentRoute.value.query).toMatchObject({ tab: 'files', conversation: '70' })

    await wrapper.find('[data-tab="structure"]').trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(router.currentRoute.value.query).toMatchObject({
      tab: 'structure',
      drawer: 'ask',
      conversation: '70',
    })
    expect(wrapper.findComponent({ name: 'CodeQaPanel' }).props('conversationId')).toBe(70)
  })

  it('UC-5 AC6 → FR-1a AC5 서랍을 연 채 여정 막대로 다른 방에 가도 서랍과 보던 대화가 그대로다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchConversations.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    analysesApi.fetchConversation.mockResolvedValue([])

    const { wrapper, router } = await mountDetail('/analyses/42/map?drawer=ask&conversation=70')
    const rail = wrapper.get('[data-role="journey-rail"]')
    expect(rail.get('[data-room="LEARN"]').attributes('href')).toBe(
      '/analyses/42/learn?drawer=ask&conversation=70',
    )
    await rail.get('[data-room="LEARN"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42/learn')
    expect(router.currentRoute.value.query).toMatchObject({ drawer: 'ask', conversation: '70' })
    expect(wrapper.find('aside[data-role="side-drawer"]').exists()).toBe(true)
    expect(wrapper.findComponent({ name: 'CodeQaPanel' }).props('conversationId')).toBe(70)
  })

  it('FR-1a AC5 머리 줄 AI에게 묻기 버튼으로 서랍을 열고 닫으면 대화 id를 기억한다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchConversations.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    analysesApi.fetchConversation.mockResolvedValue([])

    const { wrapper, router } = await mountDetail('/analyses/42/map?tab=files&file=101')
    expect(wrapper.find('aside[data-role="side-drawer"]').exists()).toBe(false)

    // 지금 보기·파일은 그대로 두고 서랍만 연다. 파일 보기에서 보던 파일은 (줄을 칠하지 않았어도) 맥락으로 붙는다
    await wrapper.get('[data-action="open-drawer"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '101', drawer: 'ask' })
    expect(wrapper.find('aside[data-role="side-drawer"]').exists()).toBe(true)
    const qa = () => wrapper.findComponent({ name: 'CodeQaPanel' })
    expect(qa().props('attach')).toEqual({ fileId: 101, startLine: null, endLine: null })
    qa().vm.$emit('select-conversation', 70)
    await flushPromises()
    expect(router.currentRoute.value.query.conversation).toBe('70')

    // 보내지 않은 질문을 쓰다가 닫아도 (PR #561 Codex) 서랍은 숨기기만 해서 초안이 남는다
    await wrapper
      .get('aside[data-role="side-drawer"] textarea[name="question"]')
      .setValue('이 줄은 왜?')
    await wrapper.get('[data-action="close-drawer"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '101' })
    expect(wrapper.get('aside[data-role="side-drawer"]').attributes('style')).toContain(
      'display: none',
    )

    // 다시 열면 기억한 대화로
    await wrapper.get('[data-action="open-drawer"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({
      tab: 'files',
      file: '101',
      drawer: 'ask',
      conversation: '70',
    })
    expect(qa().props('conversationId')).toBe(70)
    expect(
      wrapper.get('aside[data-role="side-drawer"] textarea[name="question"]').element.value,
    ).toBe('이 줄은 왜?')
  })

  it('UC-5 AC6 → FR-1a AC5 다른 분석으로 옮기면 기억한 대화 id를 버린다 (PR 499 Codex)', async () => {
    analysesApi.fetchAnalysis.mockImplementation(async (id) => detail({ id }))
    analysesApi.fetchConversations.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    analysesApi.fetchConversation.mockResolvedValue([])

    const { wrapper, router } = await mountDetail('/analyses/42/map?drawer=ask&conversation=70')
    await wrapper.get('[data-action="close-drawer"]').trigger('click')
    await flushPromises()
    await router.push('/analyses/43/map?tab=files')
    await flushPromises()
    await wrapper.get('[data-action="open-drawer"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', drawer: 'ask' })
  })

  it('AC32 → FR-1a AC6 파일 보기에서 줄을 칠했으면 "이 줄에 대해 묻기"로 그 파일·줄을 붙인 채 서랍 묻기를 연다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchConversations.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })

    const { wrapper, router } = await mountDetail('/analyses/42/map?tab=files&file=101')
    expect(wrapper.find('[data-action="ask-lines"]').exists()).toBe(false)
    await router.push('/analyses/42/map?tab=files&file=101&lines=1-2')
    await flushPromises()

    await wrapper.find('[data-action="ask-lines"]').trigger('click')
    await flushPromises()
    // 파일 보기와 파일·줄은 그대로 두고 서랍만 연다
    expect(router.currentRoute.value.query).toEqual({
      tab: 'files',
      file: '101',
      lines: '1-2',
      drawer: 'ask',
    })
    expect(wrapper.find('[data-attach]').text()).toContain('src/TodoController.java:L1-L2')
    // AC6: 묻기 패널은 지금 방·파일·줄 맥락을 받는다 (FR-1c가 쓴다)
    expect(wrapper.findComponent({ name: 'CodeQaPanel' }).props('context')).toMatchObject({
      room: 'MAP',
      fileId: 101,
      startLine: 1,
      endLine: 2,
    })

    // 붙인 맥락을 빼면 줄만 지우고 파일 선택은 그대로 둔다
    await wrapper.find('[data-action="clear-attach"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '101', drawer: 'ask' })
    expect(wrapper.find('[data-attach]').exists()).toBe(false)
  })

  it('AC30 → FR-1a AC5 묻기 답의 출처를 누르면 지도 방 파일 보기에서 그 줄을 칠한다 (서랍과 대화는 그대로)', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchConversations.mockResolvedValue({
      items: [{ conversationId: 1, title: 'q', turns: 1, lastAskedAt: '2026-12-10T10:00:00' }],
      page: 1,
      size: 20,
      total: 1,
    })
    analysesApi.fetchConversation.mockResolvedValue([
      {
        id: 1,
        conversationId: 1,
        question: 'q',
        answer: 'a [1]',
        found: true,
        citations: [{ fileId: 101, path: 'src/TodoController.java', startLine: 1, endLine: 2 }],
        presetKey: null,
        createdAt: '2026-12-10T10:00:00',
      },
    ])

    const { wrapper, router } = await mountDetail('/analyses/42?drawer=ask&conversation=1')
    await wrapper.find('[data-action="open-citation"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42/map')
    expect(router.currentRoute.value.query).toEqual({
      tab: 'files',
      file: '101',
      lines: '1-2',
      drawer: 'ask',
      conversation: '1',
    })
    expect(wrapper.find('[data-panel="files"]').exists()).toBe(true)
    expect(wrapper.find('aside[data-role="side-drawer"]').isVisible()).toBe(true)
  })
})

describe('AnalysisDetailView 단계 표시·개요 미리 보기·커버리지 (F-28a AC9~AC11)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  const progress = (partial) =>
    status({ overviewReady: false, selectedFileCount: 0, explainedFileCount: 0, ...partial })

  it.each([
    [false, 1],
    [true, 0],
  ])(
    'NU1e AC-E6 개요 판이 처음 보일 때 한 번만 기운 판에서 내려앉는다 (동작 줄이기 %s → animate %i회)',
    async (reduce, times) => {
      window.matchMedia = vi.fn((query) => ({
        matches: reduce && query === '(prefers-reduced-motion: reduce)',
        media: query,
        addEventListener: vi.fn(),
        removeEventListener: vi.fn(),
      }))
      const animate = vi.fn()
      Element.prototype.animate = animate
      analysesApi.fetchAnalysisStatus.mockResolvedValue(
        progress({
          status: 'EXPLAINING',
          progress: 57,
          overviewReady: true,
          selectedFileCount: 30,
        }),
      )
      analysesApi.fetchAnalysis.mockResolvedValue(detail({ status: 'EXPLAINING' }))
      try {
        const { wrapper } = await mountDetail()
        await advance(2000)
        await advance(2000)
        expect(wrapper.find('[data-section="overview-preview"]').exists()).toBe(true)
        // 판(개요 미리 보기 구역)의 움직임만 센다. 안의 지도 노드는 따로 차례로 나타난다 (FR-1a AC13, #579)
        const plate = animate.mock.contexts.filter(
          (el) => el.getAttribute('data-section') === 'overview-preview',
        )
        expect(plate).toHaveLength(times)
        // 동작 줄이기면 판도 노드도 움직이지 않는다
        expect(animate.mock.calls.length > 0).toBe(times > 0)
        expect(animate.mock.calls.every(([, options]) => options.iterations === undefined)).toBe(
          true,
        )
      } finally {
        delete Element.prototype.animate
        delete window.matchMedia
      }
    },
  )

  it('AC9 진행 중이면 단계 목록을 보이고 개요가 저장된 폴링에서 상세를 한 번 더 불러 개요 미리 보기를 보인다', async () => {
    analysesApi.fetchAnalysisStatus
      .mockResolvedValueOnce(
        progress({ status: 'EXPLAINING', progress: 40, selectedFileCount: 30 }),
      )
      .mockResolvedValueOnce(
        progress({
          status: 'EXPLAINING',
          progress: 51,
          overviewReady: true,
          selectedFileCount: 30,
          explainedFileCount: 6,
        }),
      )
      .mockResolvedValue(
        progress({
          status: 'EXPLAINING',
          progress: 57,
          overviewReady: true,
          selectedFileCount: 30,
          explainedFileCount: 12,
        }),
      )
    analysesApi.fetchAnalysis
      .mockResolvedValueOnce(detail({ status: 'EXPLAINING', overview: null }))
      .mockResolvedValue(detail({ status: 'EXPLAINING' }))

    const { wrapper } = await mountDetail()

    const steps = wrapper.findAll('[data-step]')
    expect(steps.map((s) => s.attributes('data-step'))).toEqual([
      'fetch',
      'filter',
      'select',
      'overview',
      'files',
      'concepts',
      'quiz',
    ])
    expect(wrapper.find('[data-step="overview"]').attributes('data-state')).toBe('current')
    expect(wrapper.find('[data-section="overview-preview"]').exists()).toBe(false)
    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(1)

    await advance(2000)
    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-step="overview"]').attributes('data-state')).toBe('done')
    const files = wrapper.find('[data-step="files"]')
    expect(files.attributes('data-state')).toBe('current')
    expect(files.text()).toContain('파일 설명 6/30')
    const preview = wrapper.find('[data-section="overview-preview"]')
    expect(preview.text()).toContain('할 일을 등록하는 Todo 서비스입니다.')
    expect(preview.find('[data-preview-layer="controller"]').text()).toContain(
      'HTTP 요청을 받습니다.',
    )
    expect(preview.find('[data-message="preview-hint"]').text()).toBe(
      '분석이 끝나면 파일·흐름·개념·퀴즈가 열려요',
    )
    expect(wrapper.find('[role="tablist"]').exists()).toBe(false)

    // 개요 단계가 지난 뒤로는 상세를 다시 부르지 않는다 (DONE 전까지)
    await advance(2000)
    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-step="files"]').text()).toContain('파일 설명 12/30')
    wrapper.unmount()
  })

  it('AC9 FAILED면 진행률로 멈춘 단계를 실패로 보이고 미리 보기는 없다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      progress({
        status: 'FAILED',
        progress: 70,
        overviewReady: true,
        errorCode: 'LLM_503',
        errorMessage: 'AI 응답 실패',
      }),
    )
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ status: 'FAILED' }))

    const { wrapper } = await mountDetail()

    expect(wrapper.find('[data-step="files"]').attributes('data-state')).toBe('done')
    expect(wrapper.find('[data-step="concepts"]').attributes('data-state')).toBe('failed')
    expect(wrapper.find('[data-step="quiz"]').attributes('data-state')).toBe('pending')
    expect(wrapper.find('[data-section="overview-preview"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('AC10 DONE이면 인덱스·선별·설명 수와 제외 수를 보인다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({
        indexedFileCount: 120,
        droppedFileCount: 15,
        fileCount: 30,
        explainedFileCount: 28,
      }),
    )

    const { wrapper } = await mountDetail()

    expect(wrapper.find('[data-message="coverage"]').text()).toContain(
      '파일 120개 중 중요한 30개를 골라 28개를 설명했어요',
    )
    expect(wrapper.find('[data-message="dropped"]').text()).toBe(
      '상한을 넘거나 예제·시연 폴더라서 15개 파일은 제외했어요',
    )
    wrapper.unmount()
  })

  it('NU-2 AC1·AX1 AC40 "어떻게 골랐나요?"는 머리 바 ▾ 안에 접혀 있어 탭 줄이 첫 화면에 들어온다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ indexedFileCount: 40, droppedFileCount: 0, fileCount: 30, explainedFileCount: 30 }),
    )
    const { wrapper } = await mountDetail()
    const wrap = wrapper.find('[data-section="result-details"] [data-role="how-selected-wrap"]')
    expect(wrapper.get('[data-section="result-details"]').attributes('style')).toContain(
      'display: none',
    )
    expect(wrap.find('[data-section="how-selected"]').exists()).toBe(true)
    wrapper.unmount()
  })

  it('AC10 제외한 파일이 없으면 제외 문구가 없고, 인덱스 수가 없으면(F-26a 이전) 예전 문구다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ indexedFileCount: 40, droppedFileCount: 0, fileCount: 30, explainedFileCount: 30 }),
    )
    const first = await mountDetail()
    expect(first.wrapper.find('[data-message="coverage"]').text()).toContain(
      '파일 40개 중 중요한 30개를 골라',
    )
    expect(first.wrapper.find('[data-message="dropped"]').exists()).toBe(false)
    first.wrapper.unmount()

    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ indexedFileCount: null, droppedFileCount: null }),
    )
    const second = await mountDetail()
    expect(second.wrapper.find('[data-message="coverage"]').text()).toContain('설명한 파일 2/2개')
    expect(second.wrapper.find('[data-message="dropped"]').exists()).toBe(false)
    second.wrapper.unmount()
  })

  describe('AC11 실패한 URL 분석의 다시 실행', () => {
    const failed = () =>
      status({ status: 'FAILED', progress: 40, errorCode: 'LLM_503', errorMessage: 'AI 응답 실패' })
    const failedUrl = () =>
      detail({
        status: 'FAILED',
        overview: null,
        sourceType: 'URL',
        sourceUrl: 'https://github.com/octo/todo-app',
      })

    it('AC11 남은 분석이 있으면 횟수를 보이고, 0이면 안내와 함께 버튼을 막는다', async () => {
      analysesApi.fetchAnalysisStatus.mockResolvedValue(failed())
      analysesApi.fetchAnalysis.mockResolvedValue(failedUrl())

      const first = await mountDetail()
      expect(first.wrapper.find('[data-remaining="ANALYSIS"]').text()).toBe(
        '오늘 분석 2회 남음 · 실패하거나 서버 오류면 차감하지 않아요',
      )
      expect(first.wrapper.find('[data-action="rerun"]').attributes('disabled')).toBeUndefined()
      first.wrapper.unmount()

      vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage({ analysis: 0 }))
      const second = await mountDetail()
      expect(second.wrapper.find('[data-remaining="ANALYSIS"]').text()).toBe(
        '오늘 분석 횟수를 모두 썼어요. 내일 다시 요청할 수 있어요.',
      )
      expect(second.wrapper.find('[data-action="rerun"]').attributes('disabled')).toBeDefined()
      await second.wrapper.find('[data-action="rerun"]').trigger('click')
      expect(analysesApi.rerunAnalysis).not.toHaveBeenCalled()
      second.wrapper.unmount()
    })

    it('AC11 남아 있던 "다 썼음" 값이 있어도 실패 화면에서 다시 불러와 다시 실행을 막지 않는다 (리뷰 반영)', async () => {
      analysesApi.fetchAnalysisStatus.mockResolvedValue(failed())
      analysesApi.fetchAnalysis.mockResolvedValue(failedUrl())
      vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage({ analysis: 1 }))

      const { wrapper } = await mountAt(RouterViewHost, '/analyses/42', {
        beforeNavigate: () => {
          login()
          useAiUsageStore().usage = usage({ analysis: 0 })
        },
      })
      await flushPromises()

      expect(wrapper.find('[data-remaining="ANALYSIS"]').text()).toBe(
        '오늘 분석 1회 남음 · 실패하거나 서버 오류면 차감하지 않아요',
      )
      const button = wrapper.find('[data-action="rerun"]')
      expect(button.attributes('disabled')).toBeUndefined()
      expect(button.attributes('aria-describedby')).toBe(
        wrapper.find('[data-remaining="ANALYSIS"]').attributes('id'),
      )
      wrapper.unmount()
    })

    it('AC11 429면 서버 문구를 보이고 사용량을 다시 불러온다', async () => {
      analysesApi.fetchAnalysisStatus.mockResolvedValue(failed())
      analysesApi.fetchAnalysis.mockResolvedValue(failedUrl())
      const message = '오늘 분석 요청 횟수(5회)를 모두 사용했습니다. 내일 다시 시도해 주세요.'
      analysesApi.rerunAnalysis.mockRejectedValue(apiError(429, { code: 'ANALYSIS_429', message }))

      const { wrapper } = await mountDetail()
      const before = vi.mocked(aiUsageApi.fetchAiUsage).mock.calls.length
      await wrapper.find('[data-action="rerun"]').trigger('click')
      await flushPromises()

      expect(wrapper.find('[data-error="rerun"]').text()).toBe(message)
      expect(vi.mocked(aiUsageApi.fetchAiUsage).mock.calls.length).toBe(before + 1)
      wrapper.unmount()
    })
  })
})

describe('AnalysisDetailView 설명 수준 (WP-6 AC13·AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockImplementation(async (_, fileId) => ({
      ...files.find((f) => f.id === fileId),
      content: 'class A {}',
    }))
    levelApi.fetchLevels.mockResolvedValue(
      levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 3, totalUnits: 3 }] } }),
    )
    // PR②부터 원래 수준 설명(고친 글·메모·신고가 붙은 문단)도 읽는다. 원래 수준 개요 문단이 없으면 상세의 글을 그대로 보인다
    levelApi.fetchExplanations.mockImplementation(async (_, level) =>
      level === 'SENIOR'
        ? explanationsResponse('SENIOR', {
            overview: { summary: { text: '숙련 개요 요약' }, layers: [], readingOrder: [] },
          })
        : explanationsResponse(level, { status: 'ORIGINAL', overview: null }),
    )
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  // AX-1 AC41: 개요 글은 코드 지도 탭 "프로젝트 한눈에" 카드 안이다 (?glance=1이면 펼친 채)
  const summaryText = (wrapper) => wrapper.find('[data-section="summary"]').text()
  // FR-1a AC1: 자세한 개요는 한눈에 방의 "프로젝트 한눈에"를 펼쳐 본다
  async function openGlance(wrapper) {
    await wrapper.get('[data-section="project-glance"] button').trigger('click')
    await flushPromises()
  }

  it('AC13 → FR-1a 한눈에 방 위에 수준 전환이 있고 만든 수준을 누르면 ?level=로 바꿔 개요 글이 그 수준이 된다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42')
    await openGlance(wrapper)
    expect(levelApi.fetchLevels).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-section="level-switcher"]').exists()).toBe(true)
    expect(summaryText(wrapper)).toContain('Todo 서비스')

    await wrapper.find('[data-level="SENIOR"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query.level).toBe('SENIOR')
    expect(summaryText(wrapper)).toContain('숙련 개요 요약')
    // 첫 화면 한 문장도 같은 수준 (PR #584 Codex)
    expect(wrapper.get('[data-field="one-line"]').text()).toContain('숙련 개요 요약')

    // 원래 수준으로 돌아가면 level을 뺀다
    await wrapper.find('[data-level="JUNIOR"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query.level).toBeUndefined()
    expect(summaryText(wrapper)).toContain('Todo 서비스')
    expect(wrapper.get('[data-field="one-line"]').text()).toContain('Todo 서비스')
  })

  it('AC13 ?level=로 들어오면 그 수준을 보이고, 방·보기·파일을 옮겨도 level이 남는다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42?level=SENIOR')
    await openGlance(wrapper)
    expect(summaryText(wrapper)).toContain('숙련 개요 요약')
    expect(wrapper.find('[data-level="SENIOR"]').attributes('aria-pressed')).toBe('true')

    await wrapper.get('[data-role="journey-rail"] [data-room="MAP"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42/map?level=SENIOR')
    await wrapper.find('[data-tab="files"]').trigger('mousedown', { button: 0 })
    await flushPromises()
    await wrapper.find('[data-file-id="102"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toMatchObject({
      tab: 'files',
      file: '102',
      level: 'SENIOR',
    })
  })

  it('AC13 볼 수 없는 수준(작업 없음)이 주소에 있으면 원래 수준으로 보이고 주소에서 level을 지운다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42?tab=files&level=BEGINNER')
    await flushPromises()
    expect(wrapper.find('[data-level="JUNIOR"]').attributes('aria-pressed')).toBe('true')
    expect(levelApi.fetchExplanations).not.toHaveBeenCalledWith(42, 'BEGINNER')
    expect(router.currentRoute.value.query.level).toBeUndefined()
    expect(router.currentRoute.value.query.tab).toBe('files')
  })

  it('AC13 파일 탭에서 없는 수준을 요청하면 지금 파일을 focusFileId로 보낸다', async () => {
    levelApi.requestLevel.mockResolvedValue({
      level: 'BEGINNER',
      status: 'PENDING',
      doneUnits: 0,
      failedUnits: 0,
      totalUnits: 4,
      errorCode: null,
      requestedAt: null,
      finishedAt: null,
    })
    const { wrapper, router } = await mountDetail('/analyses/42?tab=files&file=101')
    await wrapper.find('[data-level="BEGINNER"]').trigger('click')
    await flushPromises()
    expect(levelApi.requestLevel).toHaveBeenCalledWith(42, 'BEGINNER', { focusFileId: 101 })
    expect(router.currentRoute.value.query.level).toBe('BEGINNER')
    expect(wrapper.find('[data-section="level-progress"]').text()).toContain(
      '입문 설명을 만드는 중…',
    )
  })

  it('AC13 수준이 바꾸지 않는 탭(개념)에서는 수준 전환을 숨기고, 화면을 떠나면 수준 폴링을 멈춘다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({ items: [] })
    const { wrapper } = await mountDetail('/analyses/42?tab=concepts')
    expect(wrapper.find('[data-section="level-switcher"]').exists()).toBe(false)
    expect(useAnalysisExplanationsStore().analysisId).toBe(42)
    wrapper.unmount()
    expect(useAnalysisExplanationsStore().analysisId).toBeNull()
  })
})

describe('AnalysisDetailView 직무 강조 (WP-8 AC24)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    jobsApi.fetchJobs.mockResolvedValue(jobs())
  })

  it('AC24 → FR-1a 지도 방에 직무 한 줄과 상위 파일을 보이고, 파일을 누르면 파일 보기 그 파일로 간다', async () => {
    jobsApi.fetchJobFocus.mockResolvedValue(jobFocus())

    const { wrapper, router } = await mountDetail('/analyses/42/map?tab=structure')

    expect(jobsApi.fetchJobFocus).toHaveBeenCalledWith(42, undefined, {
      signal: expect.any(AbortSignal),
    })
    expect(wrapper.find('[data-role="job-focus-line"]').text()).toBe(
      '내 직무(DB엔지니어링)와 이어지는 곳: 파일 4개 · 개념 2개',
    )

    await wrapper.find('[data-action="open-job-file"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query).toMatchObject({ tab: 'files', file: '41' })
  })

  it('AC24 개념 탭의 해당 행에 "내 직무" 배지를 붙인다', async () => {
    jobsApi.fetchJobFocus.mockResolvedValue(jobFocus())
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [
        {
          concept: { id: 7, name: 'MyBatis 동적 SQL', category: 'mybatis', difficulty: 'JUNIOR' },
          fileId: 41,
          filePath: 'src/main/resources/mapper/UserMapper.xml',
          lineHint: 'L12-L30',
          contextNote: null,
        },
        {
          concept: { id: 9, name: '화면 상태', category: 'vue', difficulty: 'JUNIOR' },
          fileId: 50,
          filePath: 'src/App.vue',
          lineHint: null,
          contextNote: null,
        },
      ],
      pendingCount: 0,
    })

    const { wrapper } = await mountDetail('/analyses/42?tab=concepts')

    const rows = wrapper.findAll('[data-concept-item]')
    expect(rows[0].find('[data-job-badge]').exists()).toBe(true)
    expect(rows[1].find('[data-job-badge]').exists()).toBe(false)
  })

  it('AC24 희망 직무가 없으면(job null) "직무로 보기" 선택만 있고 고르면 ?job=으로 다시 부른다', async () => {
    jobsApi.fetchJobFocus.mockResolvedValueOnce(EMPTY_FOCUS).mockResolvedValue(jobFocus())

    const { wrapper } = await mountDetail('/analyses/42/map?tab=structure')

    expect(wrapper.find('[data-role="job-focus-line"]').exists()).toBe(false)
    await wrapper.find('select[data-role="job-select"]').setValue('DB')
    await flushPromises()

    expect(jobsApi.fetchJobFocus).toHaveBeenLastCalledWith(42, 'DB', {
      signal: expect.any(AbortSignal),
    })
    expect(wrapper.find('[data-role="job-focus-line"]').exists()).toBe(true)
  })

  it('AC24 → FR-1a 지도 방에서 고른 직무가 배우기 방 개념 강조에도 이어진다 (PR #584 Codex)', async () => {
    jobsApi.fetchJobFocus.mockResolvedValueOnce(EMPTY_FOCUS).mockResolvedValue(jobFocus())
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [
        {
          concept: { id: 7, name: 'MyBatis 동적 SQL', category: 'mybatis', difficulty: 'JUNIOR' },
          fileId: 41,
          filePath: 'src/main/resources/mapper/UserMapper.xml',
          lineHint: 'L12-L30',
          contextNote: null,
        },
      ],
      pendingCount: 0,
    })
    const { wrapper, router } = await mountDetail('/analyses/42/map?tab=structure')
    await wrapper.find('select[data-role="job-select"]').setValue('DB')
    await flushPromises()

    await router.push('/analyses/42/learn?tab=concepts')
    await flushPromises()
    // 배우기 방이 다시 불러도 고른 직무(DB)로 부르고, 개념 행에 배지가 붙는다
    for (const call of jobsApi.fetchJobFocus.mock.calls.slice(1)) expect(call[1]).toBe('DB')
    expect(wrapper.find('[data-concept-item] [data-job-badge]').exists()).toBe(true)
  })

  it('AC24 job-focus 요청이 실패해도 지도 방의 다른 보기는 그대로 쓴다', async () => {
    jobsApi.fetchJobFocus.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )

    const { wrapper } = await mountDetail('/analyses/42/map?tab=structure')

    expect(wrapper.find('[data-section="job-focus"] [role="alert"]').text()).toContain('서버 오류')
    expect(wrapper.findAll(RESULT_TAB)).toHaveLength(5)

    jobsApi.fetchJobFocus.mockResolvedValue(jobFocus())
    await wrapper.find('[data-action="retry-job-focus"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-role="job-focus-line"]').exists()).toBe(true)
  })
})

describe('AnalysisDetailView 중점·개념 다시 뽑기·설명 못 만든 파일 (WP-5 AC32·AC35·AC36)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({ items: [], pendingCount: 0 })
    jobsApi.fetchJobFocus.mockResolvedValue(EMPTY_FOCUS)
    jobsApi.fetchJobs.mockResolvedValue(jobs())
  })

  it('WP5_AC32 요청 때 적은 중점이 있으면 "중점: …"을 보이고, 없으면 줄이 없다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ focus: '로그인과 JWT 인증 흐름' }))
    const { wrapper } = await mountDetail()
    expect(wrapper.find('[data-section="focus"]').text()).toBe('중점: 로그인과 JWT 인증 흐름')

    analysesApi.fetchAnalysis.mockResolvedValue(detail({ focus: null }))
    const { wrapper: plain } = await mountDetail()
    expect(plain.find('[data-section="focus"]').exists()).toBe(false)
  })

  it('WP5_AC36 → FR-1a 지도 방과 배우기 방 "개념" 위에 개념 추출 실패·다시 뽑기와 설명 못 만든 파일 수를 보이고, 파일 수를 누르면 파일 보기로 간다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({
        conceptStatus: 'FAILED',
        conceptRerunsLeft: 2,
        fileCount: 3,
        explainedFileCount: 1,
      }),
    )
    const { wrapper, router } = await mountDetail('/analyses/42/map')

    expect(wrapper.find('[data-message="concept-status"]').text()).toBe('개념 추출에 실패했어요')
    expect(wrapper.find('[data-action="rerun-concepts"]').text()).toBe('다시 뽑기 (남은 2회)')
    expect(wrapper.find('[data-action="open-failed-files"]').text()).toBe(
      '설명을 만들지 못한 파일 2개',
    )

    await wrapper.find('[data-action="open-failed-files"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toMatchObject({ tab: 'files' })
    // UC-5 D4: 다른 보기는 숨겨 둘 뿐 지우지 않으므로, 지금 보이는 파일 보기 안에 없는지 본다
    expect(wrapper.find('[data-panel="files"] [data-section="result-issues"]').exists()).toBe(false)

    await router.push('/analyses/42?tab=concepts')
    await flushPromises()
    expect(wrapper.find('[data-panel="concepts"] [data-action="rerun-concepts"]').exists()).toBe(
      true,
    )
  })

  it('UC-5 AC4 지도에서 파일을 넣으면 숨겨 둔 파일 탭이 목록을 다시 부른다 (PR #499 Codex)', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisFiles.mockResolvedValue([])
    analysesApi.fetchAnalysisStructure.mockResolvedValue({
      nodes: [],
      edges: [],
      unresolved: [],
      edgesTruncated: false,
      unresolvedTruncated: false,
    })
    const { wrapper, router } = await mountDetail('/analyses/42?tab=files')
    const before = analysesApi.fetchAnalysisFiles.mock.calls.length
    await router.push('/analyses/42?tab=structure')
    await flushPromises()
    wrapper
      .findComponent({ name: 'AnalysisStructureTab' })
      .vm.$emit('selection-changed', { id: 9, selected: true, explainStatus: 'DONE' })
    await flushPromises()
    await router.push('/analyses/42?tab=files')
    await flushPromises()
    expect(analysesApi.fetchAnalysisFiles.mock.calls.length).toBeGreaterThan(before)
  })

  it('UC-5 AC4 파일 탭의 넣기·빼기와 흐름 만들기·지우기를 숨겨 둔 지도에도 알린다 (PR #499 Codex)', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisFiles.mockResolvedValue([])
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.fetchAnalysisStructure.mockResolvedValue({
      nodes: [],
      edges: [],
      unresolved: [],
      edgesTruncated: false,
      unresolvedTruncated: false,
    })
    const { wrapper, router } = await mountDetail('/analyses/42?tab=structure')
    await router.push('/analyses/42?tab=files')
    await flushPromises()
    const structureCalls = analysesApi.fetchAnalysisStructure.mock.calls.length
    wrapper
      .findComponent({ name: 'AnalysisFilesTab' })
      .vm.$emit('selection-changed', { id: 9, selected: false, explainStatus: 'DONE' })
    await flushPromises()
    expect(analysesApi.fetchAnalysisStructure.mock.calls.length).toBeGreaterThan(structureCalls)

    await router.push('/analyses/42?tab=flows')
    await flushPromises()
    const flowCalls = analysesApi.fetchAnalysisFlows.mock.calls.length
    wrapper.findComponent({ name: 'AnalysisFlowsTab' }).vm.$emit('flow-deleted', 3)
    await flushPromises()
    expect(analysesApi.fetchAnalysisFlows.mock.calls.length).toBeGreaterThan(flowCalls)
  })

  it('UC-5 AC4 지도에서 흐름을 만들면 숨겨 둔 흐름 탭을 다시 열 때 새로 부른다 (PR #499 Codex)', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.fetchAnalysisStructure.mockResolvedValue({
      nodes: [],
      edges: [],
      unresolved: [],
      edgesTruncated: false,
      unresolvedTruncated: false,
    })
    const { wrapper, router } = await mountDetail('/analyses/42?tab=flows')
    await router.push('/analyses/42?tab=structure')
    await flushPromises()
    const calls = analysesApi.fetchAnalysisFlows.mock.calls.length
    wrapper.findComponent({ name: 'AnalysisStructureTab' }).vm.$emit('flows-changed')
    await flushPromises()
    expect(wrapper.find('[data-panel="flows"]').exists()).toBe(false)
    await router.push('/analyses/42?tab=flows')
    await flushPromises()
    expect(wrapper.find('[data-panel="flows"]').exists()).toBe(true)
    expect(analysesApi.fetchAnalysisFlows.mock.calls.length).toBeGreaterThan(calls)
  })

  it('UC-5 AC4 숨긴 지도에서 만든 흐름이 흐름 탭을 보는 중에 끝나면 보이는 흐름 목록도 다시 부른다 (PR 499 Codex)', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.fetchAnalysisStructure.mockResolvedValue({
      nodes: [],
      edges: [],
      unresolved: [],
      edgesTruncated: false,
      unresolvedTruncated: false,
    })
    const { wrapper, router } = await mountDetail('/analyses/42?tab=structure')
    const map = wrapper.findComponent({ name: 'AnalysisStructureTab' })
    await router.push('/analyses/42?tab=flows')
    await flushPromises()
    const calls = analysesApi.fetchAnalysisFlows.mock.calls.length
    map.vm.$emit('flows-changed')
    await flushPromises()
    expect(wrapper.find('[data-panel="flows"]').exists()).toBe(true)
    expect(analysesApi.fetchAnalysisFlows.mock.calls.length).toBeGreaterThan(calls)
  })

  it('UX-7 AC26 단수형 탭 이름(flow)은 그 탭(flows)을 안내 없이 연다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    const { wrapper } = await mountDetail('/analyses/42?tab=flow')
    expect(wrapper.find('[data-panel="flows"]').exists()).toBe(true)
    expect(wrapper.find('[data-message="invalid-tab"]').exists()).toBe(false)
  })

  it('UC-5 AC6 → UX-7 AC26·FR-1a AC5 방 안 주소의 보기가 없으면 안내 없이 첫 보기를 보이고, 다른 보기로 가도 conversation은 그대로 둔다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    const { wrapper, router } = await mountDetail('/analyses/42/map?tab=nope&conversation=7')
    expect(wrapper.find('[data-message="invalid-tab"]').exists()).toBe(false)
    expect(wrapper.find('[data-panel="features"]').exists()).toBe(true)

    await wrapper.find('[data-tab="files"]').trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(router.currentRoute.value.query.tab).toBe('files')
    // 대화는 보기가 아니라 서랍 것이라 보기를 옮겨도 지우지 않는다 (서랍을 열면 그 대화)
    expect(router.currentRoute.value.query.conversation).toBe('7')
  })

  it('UC-5 AC4 방 안에서 보기 A → B → A로 돌아와도 A를 다시 불러오지 않고, 처음 열기 전에는 그리지 않는다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisStructure.mockResolvedValue({
      nodes: [],
      edges: [],
      unresolved: [],
      edgesTruncated: false,
      unresolvedTruncated: false,
    })
    const { wrapper, router } = await mountDetail('/analyses/42/map?tab=files')
    expect(wrapper.find('[data-panel="structure"]').exists()).toBe(false)

    await router.push('/analyses/42/map?tab=structure')
    await flushPromises()
    expect(analysesApi.fetchAnalysisStructure).toHaveBeenCalledTimes(1)
    await router.push('/analyses/42/map?tab=files')
    await flushPromises()
    await router.push('/analyses/42/map?tab=structure')
    await flushPromises()
    expect(analysesApi.fetchAnalysisStructure).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[data-panel="structure"]').exists()).toBe(true)
  })

  it('NU1e AC-E2 → FR-1a 배우기 방에서 개념 연결을 바꾼 뒤 지도 방으로 돌아오면 파일 보기를 새로 그린다 (Codex #525)', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ conceptStatus: 'READY' }))
    const { wrapper, router } = await mountDetail('/analyses/42/map?tab=files')
    const before = analysesApi.fetchAnalysisFiles.mock.calls.length
    await router.push('/analyses/42/learn?tab=concepts')
    await flushPromises()
    wrapper.findComponent({ name: 'AnalysisConceptsTab' }).vm.$emit('links-changed')
    await flushPromises()
    await router.push('/analyses/42/map?tab=files')
    await flushPromises()
    // 방을 옮기면 방 화면을 새로 그리므로, 바뀐 연결을 다시 불러온다
    expect(wrapper.findComponent({ name: 'AnalysisFilesTab' }).exists()).toBe(true)
    expect(analysesApi.fetchAnalysisFiles.mock.calls.length).toBeGreaterThan(before)
  })

  it('WP5_AC36 방금 넣어 설명을 만드는 중인 파일은 "설명을 만들지 못한 파일" 수에 넣지 않고, 설명이 끝나면 다시 센다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ conceptStatus: 'READY', fileCount: 3, explainedFileCount: 2 }),
    )
    const { wrapper, router } = await mountDetail('/analyses/42?tab=files')
    expect(wrapper.find('[data-action="open-failed-files"]').exists()).toBe(false)

    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ conceptStatus: 'READY', fileCount: 4, explainedFileCount: 2 }),
    )
    wrapper
      .findComponent({ name: 'AnalysisFilesTab' })
      .vm.$emit('selection-changed', { id: 301, selected: true, explainStatus: 'PENDING' })
    await flushPromises()
    await router.push('/analyses/42/map?tab=structure')
    await flushPromises()
    expect(wrapper.find('[data-action="open-failed-files"]').text()).toBe(
      '설명을 만들지 못한 파일 1개',
    )

    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ conceptStatus: 'READY', fileCount: 4, explainedFileCount: 3 }),
    )
    await router.push('/analyses/42?tab=files')
    await flushPromises()
    wrapper.findComponent({ name: 'AnalysisFilesTab' }).vm.$emit('explained', { id: 301 })
    await flushPromises()
    await router.push('/analyses/42/map?tab=structure')
    await flushPromises()
    expect(wrapper.find('[data-action="open-failed-files"]').text()).toBe(
      '설명을 만들지 못한 파일 1개',
    )
  })

  it('WP5_AC36 파일 탭 밖(코드 지도)에서 넣은 파일도 설명이 실패하면 화면이 알아채 "못 만든 파일"로 센다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    try {
      analysesApi.fetchAnalysis.mockResolvedValue(
        detail({ conceptStatus: 'READY', fileCount: 4, explainedFileCount: 3 }),
      )
      const { wrapper, router } = await mountDetail('/analyses/42?tab=structure')
      analysesApi.fetchAnalysis.mockResolvedValue(
        detail({ conceptStatus: 'READY', fileCount: 5, explainedFileCount: 3 }),
      )
      wrapper
        .findComponent({ name: 'AnalysisStructureTab' })
        .vm.$emit('selection-changed', { id: 301, selected: true, explainStatus: 'PENDING' })
      await flushPromises()
      await router.push('/analyses/42/map?tab=structure')
      await flushPromises()
      expect(wrapper.find('[data-action="open-failed-files"]').text()).toBe(
        '설명을 만들지 못한 파일 1개',
      )

      analysesApi.fetchAnalysisFiles.mockResolvedValue([
        { id: 301, path: 'x/New.java', selected: true, summary: null, explainStatus: 'FAILED' },
      ])
      await advance(3000)

      expect(analysesApi.fetchAnalysisFiles).toHaveBeenCalledWith(42)
      expect(wrapper.find('[data-action="open-failed-files"]').text()).toBe(
        '설명을 만들지 못한 파일 2개',
      )
      wrapper.unmount()
    } finally {
      vi.useRealTimers()
    }
  })

  it('WP5_AC35 다시 뽑기를 누르면 RUNNING 안내로 바뀐다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ conceptStatus: 'EMPTY', conceptRerunsLeft: 1 }),
    )
    analysesApi.rerunConcepts.mockResolvedValue({ conceptStatus: 'RUNNING', conceptRerunsLeft: 0 })
    const { wrapper } = await mountDetail('/analyses/42/map')

    await wrapper.find('[data-action="rerun-concepts"]').trigger('click')
    await flushPromises()

    expect(analysesApi.rerunConcepts).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-message="concept-running"]').text()).toBe(
      '개념을 다시 뽑는 중이에요',
    )
    wrapper.unmount()
  })

  it('WP5_AC36 남의 분석이거나 conceptStatus가 null이고 실패 파일이 없으면 안내가 없다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ conceptStatus: null }))
    const { wrapper } = await mountDetail('/analyses/42/map')
    expect(wrapper.find('[data-section="result-issues"]').exists()).toBe(false)

    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ mine: false, conceptStatus: 'FAILED', conceptRerunsLeft: 2 }),
    )
    const { wrapper: others } = await mountDetail('/analyses/42/map')
    expect(others.find('[data-section="result-issues"]').exists()).toBe(false)
  })
})
