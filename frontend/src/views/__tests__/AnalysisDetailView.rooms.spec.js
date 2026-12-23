// FR-1a 방 틀: 옆 서랍(AC5·AC7), 대기 화면 먼저 채운 것·예측(AC8), 파일 크기(AC12)
// (spec docs/specs/FR-1-flow-redesign.md 2.1절. 방 주소·별칭은 router/__tests__/analysisRooms.spec.js, 여정 막대·한눈에 방은 flow spec)
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import * as analysesApi from '@/api/analyses'
import * as quizzesApi from '@/api/quizzes'
import * as conceptsApi from '@/api/concepts'
import { useAuthStore } from '@/stores/auth'
import { resetJourneys } from '@/composables/useJourney'
import { mountAt, RouterViewHost } from './viewTestUtils'

vi.mock('@/api/analyses')
vi.mock('@/api/concepts')
vi.mock('@/api/quizzes')
vi.mock('@/api/challenges')
vi.mock('@/api/interviews')
vi.mock('@/api/analysisExplanations')
vi.mock('@/api/jobs')
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })
}

function detail(partial) {
  return {
    id: 42,
    title: 'todo-app',
    memo: null,
    mine: true,
    owner: { id: 1, nickname: '코딩초보' },
    projectName: 'todo-app',
    project: null,
    sourceType: 'ZIP',
    level: 'JUNIOR',
    status: 'DONE',
    progress: 100,
    isPublic: false,
    maxFlows: 6,
    fileCount: 2,
    explainedFileCount: 2,
    liteMode: false,
    overview: {
      summary: '할 일을 등록하는 Todo 서비스입니다. 회원별로 목록을 나눕니다.',
      techStack: ['Spring Boot'],
      layers: [{ layer: 'controller', role: 'HTTP 요청을 받습니다.' }],
      readingOrder: [],
      apis: [
        { method: 'GET', path: '/api/todos' },
        { method: 'POST', path: '/api/todos' },
      ],
    },
    ...partial,
  }
}

const concepts = {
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
}

async function mountDetail(path = '/analyses/42', { attachTo } = {}) {
  const mounted = await mountAt(RouterViewHost, path, { beforeNavigate: login, attachTo })
  await flushPromises()
  return mounted
}

beforeEach(() => {
  vi.resetAllMocks()
  resetJourneys()
  localStorage.clear()
  vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  analysesApi.fetchAnalysisStatus.mockResolvedValue({
    analysisId: 42,
    status: 'DONE',
    progress: 100,
  })
  analysesApi.fetchAnalysis.mockResolvedValue(detail())
  analysesApi.fetchAnalysisFiles.mockResolvedValue([])
  analysesApi.fetchAnalysisFlows.mockResolvedValue([])
  analysesApi.fetchAnalysisConcepts.mockResolvedValue(concepts)
  analysesApi.fetchConversations.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
})

afterEach(() => {
  vi.useRealTimers()
})

describe('옆 서랍 (FR-1a AC5·AC6)', () => {
  it('AC5 ?drawer=ask로 새로 열면 서랍이 열린 채 시작하고, 닫으면 주소에서 지운다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42/learn?tab=concepts&drawer=ask', {
      attachTo: document.body,
    })

    const drawer = wrapper.get('aside[data-role="side-drawer"]')
    expect(drawer.isVisible()).toBe(true)
    expect(drawer.find('[data-section="code-qa"]').exists()).toBe(true)
    // AC6: 배우기 방에서 연 묻기는 지금 방을 맥락으로 받는다
    expect(wrapper.findComponent({ name: 'CodeQaPanel' }).props('context')).toMatchObject({
      room: 'LEARN',
      fileId: null,
    })

    await wrapper.get('[data-action="close-drawer"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42/learn?tab=concepts')
    expect(wrapper.find('[data-action="open-drawer"]').exists()).toBe(true)
    // 닫으면 포커스가 길잡이 버튼으로 돌아온다 (body로 빠지지 않게)
    expect(document.activeElement).toBe(wrapper.get('[data-action="open-drawer"]').element)
    wrapper.unmount()
  })

  it('UX-17 AC39 서랍을 닫고 뒤로 가도 닫은 서랍이 다시 열리지 않는다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42/learn?tab=concepts', {
      attachTo: document.body,
    })
    await wrapper.get('[data-action="open-drawer"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query.drawer).toBe('ask')
    await wrapper.get('[data-action="close-drawer"]').trigger('click')
    await flushPromises()

    router.back()
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42/learn?tab=concepts')
    wrapper.unmount()
  })
})

describe('개념 이름은 서랍 카드로 (FR-1a AC7)', () => {
  it('AC7 배우기 방 개념을 누르면 화면을 옮기지 않고 서랍 카드에 요약과 내 코드 등장 줄을 보인다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue({
      id: 12,
      name: '의존성 주입 (DI)',
      summary: '공통 요약',
      viewerLevel: 'JUNIOR',
      levels: [{ level: 'JUNIOR', summary: '필요한 객체를 밖에서 넣어 줘요.' }],
      // 카드 상세의 appearances는 보는 사람의 최근 분석 10개뿐이라 이 분석 줄이 없을 수 있다 (PR #584 Codex)
      appearances: [
        { analysisId: 99, fileId: 5, filePath: 'other/X.java', startLine: 1, endLine: 1 },
      ],
    })
    const item = (fileId, filePath, startLine, endLine, grade) => ({
      ...concepts.items[0],
      fileId,
      filePath,
      startLine,
      endLine,
      grade,
    })
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      ...concepts,
      items: [
        item(102, 'src/TodoService.java', 8, 9, 'CODE'),
        item(103, 'src/TodoRepository.java', 3, 3, 'AI'),
        { ...item(104, 'src/Other.java', 1, 1, 'CODE'), concept: { id: 13, name: '다른 개념' } },
      ],
    })
    const { wrapper, router } = await mountDetail('/analyses/42/learn?tab=concepts')

    await wrapper.get('[data-panel="concepts"] a[href="/concepts/12"]').trigger('click')
    await flushPromises()

    expect(analysesApi.fetchAnalysisConcepts).toHaveBeenCalledWith(42)
    expect(router.currentRoute.value.path).toBe('/analyses/42/learn')
    expect(router.currentRoute.value.query).toEqual({ tab: 'concepts', drawer: 'card', card: '12' })
    expect(conceptsApi.fetchConcept).toHaveBeenCalledWith(12)
    const card = wrapper.get('aside[data-role="side-drawer"] [data-section="drawer-card"]')
    expect(card.get('[data-field="drawer-card-name"]').text()).toBe('의존성 주입 (DI)')
    expect(card.get('[data-field="drawer-card-summary"]').text()).toBe(
      '필요한 객체를 밖에서 넣어 줘요.',
    )
    // 이 분석 범위 목록에서 이 개념의 줄만, 지도 방 파일 보기로 바로 가는 주소
    const lines = card.findAll('[data-action="drawer-card-line"]')
    expect(lines).toHaveLength(2)
    // 카드를 읽던 그대로(서랍 카드 열린 채) 코드 근거를 본다 (PR #584 Codex)
    expect(lines[0].attributes('href')).toBe(
      '/analyses/42/map?drawer=card&card=12&tab=files&file=102&lines=8-9',
    )
    // AC9: 줄마다 근거 등급대로 (코드에서 찾은 줄 / AI가 고른 줄)
    const facts = card.findAll('[data-section="drawer-card-lines"] li [data-fact]')
    expect(facts.map((f) => f.attributes('data-fact'))).toEqual(['code', 'ai'])
    expect(card.get('[data-action="drawer-card-open"]').attributes('href')).toBe('/concepts/12')
  })

  it('AC7 Ctrl을 누른 채 누르면(새 탭) 서랍을 열지 않는다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42/learn?tab=concepts')
    await wrapper
      .get('[data-panel="concepts"] a[href="/concepts/12"]')
      .trigger('click', { ctrlKey: true })
    await flushPromises()
    expect(router.currentRoute.value.query.drawer).toBeUndefined()
  })
})

describe('대기 화면 (FR-1a AC8·AC9)', () => {
  function running(partial) {
    return {
      analysisId: 42,
      status: 'EXPLAINING',
      progress: 51,
      overviewReady: true,
      selectedFileCount: 2,
      explainedFileCount: 1,
      ...partial,
    }
  }

  it('AC8·AC9 진행 중이면 저장된 요약·스택·층·API부터 표시와 함께 보이고, 예측을 고르면 끝난 뒤 한눈에 방이 비교한다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(running())
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ status: 'EXPLAINING', progress: 51 }))

    // 먼저 아무것도 저장되지 않은 때 예측을 고른다
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ status: 'EXPLAINING', progress: 20, overview: null }),
    )
    const early = await mountDetail()
    await early.wrapper.get('[data-section="predict"] [data-guess="few"]').trigger('click')
    await flushPromises()
    expect(early.wrapper.find('[data-message="predict-saved"]').exists()).toBe(true)
    early.wrapper.unmount()

    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ status: 'EXPLAINING', progress: 51, stackSummary: 'Spring Boot' }),
    )
    const { wrapper } = await mountDetail()

    const preview = wrapper.get('[data-section="overview-preview"]')
    expect(preview.get('h2').text()).toBe('먼저 채워진 것')
    expect(preview.get('[data-field="preview-summary"] [data-fact="ai"]').text()).toContain(
      'AI 설명',
    )
    expect(preview.get('[data-field="preview-stack"]').text()).toContain('Spring Boot')
    expect(preview.find('[data-field="preview-stack"] [data-fact="code"]').exists()).toBe(true)
    expect(preview.find('[data-preview-layer="controller"]').exists()).toBe(true)
    expect(preview.get('[data-field="preview-apis"]').text()).toContain('API 2개')
    // 결과 방은 아직 없다
    expect(wrapper.find('[data-role="journey-rail"]').exists()).toBe(false)
    // 이미 고른 예측은 그대로 남는다
    expect(wrapper.find('[data-message="predict-saved"]').exists()).toBe(true)
    wrapper.unmount()

    // 끝난 뒤: 실제 API 2개 → 1~5개를 고른 예측은 맞음
    analysesApi.fetchAnalysisStatus.mockResolvedValue({
      analysisId: 42,
      status: 'DONE',
      progress: 100,
    })
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    const done = await mountDetail()
    expect(done.wrapper.get('[data-message="prediction"]').text()).toContain('1~5개 → 맞혔어요')
  })

  it('AC8 API가 이미 채워졌는데 아직 고르지 않았으면 답이 보이므로 예측을 묻지 않는다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(running())
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ status: 'EXPLAINING', progress: 51 }))
    const { wrapper } = await mountDetail()
    expect(wrapper.get('[data-field="preview-apis"]').text()).toContain('API 2개')
    expect(wrapper.find('[data-section="predict"]').exists()).toBe(false)
    // stackSummary 없이 overview.techStack만이면 AI 설명
    expect(wrapper.find('[data-field="preview-stack"] [data-fact="ai"]').exists()).toBe(true)
  })

  it('AC8 아직 저장된 것이 없으면 미리 보기 대신 단계만 보이고, 층·API는 응답에 있는 것만 보인다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      running({ overviewReady: false, progress: 30 }),
    )
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ status: 'EXPLAINING', overview: null }))
    const { wrapper } = await mountDetail()
    expect(wrapper.find('[data-section="overview-preview"]').exists()).toBe(false)
    expect(wrapper.find('[data-section="predict"]').exists()).toBe(true)
    wrapper.unmount()

    analysesApi.fetchAnalysisStatus.mockResolvedValue(running())
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({
        status: 'EXPLAINING',
        overview: { summary: '요약만 있어요.', techStack: [], layers: [], apis: [] },
      }),
    )
    const partial = await mountDetail()
    const preview = partial.wrapper.get('[data-section="overview-preview"]')
    expect(preview.text()).toContain('요약만 있어요.')
    expect(preview.find('[data-preview-layer]').exists()).toBe(false)
    expect(preview.find('[data-field="preview-apis"]').exists()).toBe(false)
  })
})

describe('파일 나누기 (FR-1a AC12)', () => {
  const FILES = [
    'views/AnalysisDetailView.vue',
    'views/analysis/rooms/OverviewRoom.vue',
    'views/analysis/rooms/MapRoom.vue',
    'views/analysis/rooms/LearnRoom.vue',
    'views/analysis/rooms/TalkRoom.vue',
    'components/analysis/room/RoomLayout.vue',
    'components/analysis/room/JourneyRail.vue',
    'components/analysis/room/SideDrawer.vue',
    'components/analysis/room/DrawerConceptCard.vue',
    'components/analysis/room/FactBadge.vue',
    'components/analysis/AnalysisProgressPanel.vue',
    'composables/useAnalysisRoom.js',
    'composables/useRoomDrawer.js',
  ]

  it.each(FILES)('AC12 %s는 500줄 이하다', (path) => {
    const lines = readFileSync(resolve('src', path), 'utf8').split('\n').length
    expect(lines).toBeLessThanOrEqual(500)
  })
})

describe('배우기 방 하위 보기 (FR-1d AC49)', () => {
  it('AC49 ?tab=concepts·?tab=quiz는 배우기 방 안에서 개념·퀴즈 보기를 그대로 연다', async () => {
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({
      quizId: 3,
      analysisId: 42,
      questions: [],
      lastAttempt: null,
    })
    const concepts = await mountDetail('/analyses/42/learn?tab=concepts')
    const panel = concepts.wrapper.get('[data-section="learn-room"] [data-panel="concepts"]')
    expect(panel.isVisible()).toBe(true)
    expect(panel.findComponent({ name: 'AnalysisConceptsTab' }).exists()).toBe(true)
    concepts.wrapper.unmount()

    const quiz = await mountDetail('/analyses/42/learn?tab=quiz')
    expect(quiz.router.currentRoute.value.path).toBe('/analyses/42/learn')
    const quizPanel = quiz.wrapper.get('[data-section="learn-room"] [data-panel="quiz"]')
    expect(quizPanel.findComponent({ name: 'AnalysisQuizTab' }).exists()).toBe(true)
    quiz.wrapper.unmount()
  })
})

describe('지도 방 선택 단원 (FR-1d AC46)', () => {
  it('AC46 내 분석 파일 보기에서 파일을 담아 단원을 만들면 배우기 방 그 단원으로 가고, 열린 서랍은 그대로 둔다', async () => {
    analysesApi.createCustomFlowUnit.mockResolvedValue({ unitId: 77, status: 'PENDING' })
    analysesApi.fetchFlowUnits.mockResolvedValue({
      ui: 'FLOW_UNITS',
      status: 'DONE',
      summary: { total: 0, explained: 0 },
      units: [],
    })
    const { wrapper, router } = await mountDetail('/analyses/42/map?tab=files&file=101&drawer=ask')

    const picker = wrapper.get('[data-section="custom-unit"]')
    await picker.get('[data-action="custom-add"]').trigger('click')
    await picker.get('[data-action="custom-create"]').trigger('click')
    await flushPromises()

    expect(analysesApi.createCustomFlowUnit).toHaveBeenCalledWith(42, { fileIds: [101] })
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42/learn/77?drawer=ask')
    wrapper.unmount()
  })
  it('AC48 만들면 방 사이에서 유지되는 흐름 목록을 바로 다시 불러오고, 만드는 중이면 끝날 때까지 따라간다 (PR #592 Codex)', async () => {
    const custom = (status) => ({
      id: 77,
      no: 101,
      title: '내가 고른 코드',
      oneLine: null,
      method: 'CUSTOM',
      path: 'src/A.java',
      stepCount: 3,
      grounded: true,
      source: 'CUSTOM',
      status,
      nextStage: 'READ',
    })
    const list = (units) => ({
      ui: 'FLOW_UNITS',
      status: 'DONE',
      summary: { total: 0, explained: 0 },
      units,
    })
    analysesApi.createCustomFlowUnit.mockResolvedValue({ unitId: 77, status: 'PENDING' })
    analysesApi.fetchFlowUnits
      .mockResolvedValueOnce(list([]))
      .mockResolvedValueOnce(list([custom('PENDING')]))
      .mockResolvedValue(list([custom('DONE')]))
    const { wrapper } = await mountDetail('/analyses/42/map?tab=files&file=101')
    expect(analysesApi.fetchFlowUnits).toHaveBeenCalledTimes(1)

    const picker = wrapper.get('[data-section="custom-unit"]')
    await picker.get('[data-action="custom-add"]').trigger('click')
    await picker.get('[data-action="custom-create"]').trigger('click')
    await flushPromises()
    expect(analysesApi.fetchFlowUnits).toHaveBeenCalledTimes(2)

    await vi.advanceTimersByTimeAsync(3000)
    await flushPromises()
    expect(analysesApi.fetchFlowUnits).toHaveBeenCalledTimes(3)
    // 다 만들어졌으니 더 부르지 않는다
    await vi.advanceTimersByTimeAsync(9000)
    await flushPromises()
    expect(analysesApi.fetchFlowUnits).toHaveBeenCalledTimes(3)
    wrapper.unmount()
  })
})
