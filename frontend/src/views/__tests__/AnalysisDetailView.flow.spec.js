// UX-8 AC23~AC28·AC32 흐름 단원 (spec docs/specs/UX-8-interview-flow-units.md 2.6절) → FR-1a 방 네 개:
// 흐름 목록·단원 하나는 배우기 방(/learn, /learn/:unitId), 한눈에 방은 대표 흐름 앞 5개(AC1). 되돌리기 스위치는 없다(결정 5).
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import * as analysesApi from '@/api/analyses'
import * as aiUsageApi from '@/api/aiUsage'
import { useAuthStore } from '@/stores/auth'
import { resetJourneys } from '@/composables/useJourney'
import { usage } from '@/components/usage/__tests__/fixtures'
import FlowUnitHome from '@/components/analysis/flow/FlowUnitHome.vue'
import { flowList, flowUnit } from '@/components/analysis/flow/__tests__/fixtures'
import { apiError, mountAt, RouterViewHost } from './viewTestUtils'

vi.mock('@/api/analyses')
vi.mock('@/api/quizzes')
vi.mock('@/api/challenges')
vi.mock('@/api/interviews')
vi.mock('@/api/analysisExplanations')
vi.mock('@/api/jobs')
vi.mock('@/components/graph/StructureGraph.vue', async () => {
  const { defineComponent, h } = await import('vue')
  return {
    __esModule: true,
    default: defineComponent({ name: 'StructureGraph', setup: () => () => h('div') }),
  }
})
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

const MAP_TABS = '[data-tabs="map"]'
const LEARN_TABS = '[data-tabs="learn"]'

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
    project: { id: 7, name: 'todo-app' },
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
      summary: '할 일을 등록하는 Todo 서비스입니다.',
      techStack: ['Spring Boot', 'Vue'],
      layers: [{ layer: 'controller', role: 'HTTP 요청을 받습니다.' }],
      readingOrder: [],
      apis: [],
    },
    ...partial,
  }
}

async function mountDetail(path = '/analyses/42') {
  const mounted = await mountAt(RouterViewHost, path, { beforeNavigate: login })
  await flushPromises()
  return mounted
}

beforeEach(() => {
  vi.resetAllMocks()
  resetJourneys()
  vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
  analysesApi.fetchAnalysisStatus.mockResolvedValue({
    analysisId: 42,
    status: 'DONE',
    progress: 100,
  })
  analysesApi.fetchAnalysis.mockResolvedValue(detail())
  analysesApi.fetchAnalysisFiles.mockResolvedValue([])
  analysesApi.fetchAnalysisFlows.mockResolvedValue([])
  analysesApi.fetchAnalysisMap.mockResolvedValue({
    layers: [
      { group: 'API', label: 'API 입구', summary: '요청을 받아 서비스로 넘겨요.' },
      { group: 'SERVICE', label: '업무 처리', summary: '할 일 규칙을 처리해요.' },
      { group: 'DATA', label: '데이터 접근', summary: 'DB에 저장해요.' },
      { group: 'TEST', label: '테스트', summary: '서비스를 검사해요.' },
    ],
  })
  analysesApi.fetchFlowUnits.mockResolvedValue(flowList())
  analysesApi.fetchFlowUnit.mockResolvedValue(flowUnit())
  analysesApi.fetchAnalysisFile.mockResolvedValue({ id: 101, content: 'a\nb\nc' })
})

afterEach(() => {
  vi.useRealTimers()
})

describe('한눈에 방 대표 흐름 (FR-1a AC1)', () => {
  it('AC1 끝난 분석의 /analyses/:id는 한 문장·스택·API 수와 대표 흐름(앞 5개)을 보이고, 흐름을 누르면 /learn/:unitId로 간다', async () => {
    const { wrapper, router } = await mountDetail()

    expect(router.currentRoute.value.name).toBe('analysis-overview')
    expect(wrapper.get('[data-field="one-line"]').text()).toContain(
      '할 일을 등록하는 Todo 서비스입니다.',
    )
    expect(wrapper.get('[data-field="stack"]').text()).toMatch(/Spring Boot.*Vue/)
    expect(wrapper.get('[data-field="api-count"]').text()).toContain('0개')
    // AC9: AI가 덧붙인 것이 섞인 overview.techStack은 AI 설명, 한 문장도 AI 설명, API 수는 코드
    expect(wrapper.find('[data-field="stack"] [data-fact="ai"]').exists()).toBe(true)
    expect(wrapper.find('[data-section="project-id"] [data-fact="ai"]').exists()).toBe(true)
    expect(wrapper.find('dl:has([data-field="api-count"]) [data-fact="code"]').exists()).toBe(true)
    const flows = wrapper.findAll('[data-top-flow]')
    expect(flows).toHaveLength(2)
    expect(flows[0].attributes('href')).toBe('/analyses/42/learn/41')

    await flows[1].trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42/learn/42')
    expect(wrapper.find('[data-section="flow-unit"]').exists()).toBe(true)
    wrapper.unmount()
  })

  it('AC9 설정 파일에서 찾은 스택(stackSummary)이 있으면 그것을 코드에서 확인으로 보인다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ stackSummary: 'Spring Boot 4 · MySQL' }))
    const { wrapper } = await mountDetail()
    const stack = wrapper.get('[data-field="stack"]')
    expect(stack.text()).toMatch(/Spring Boot 4.*MySQL/)
    expect(stack.find('[data-fact="code"]').exists()).toBe(true)
    // UX-18: 한 문장의 AI 설명 표시는 문장 바로 아래에 있고, 스택에는 코드 표시만 붙는다
    expect(
      stack
        .findAll('[data-fact]')
        .map((f) => f.attributes('data-fact'))
        .at(-1),
    ).toBe('code')
    expect(stack.findAll('[data-fact="ai"]')).toHaveLength(0)
    expect(wrapper.findAll('[data-section="project-id"] [data-fact="ai"]')).toHaveLength(1)
    wrapper.unmount()
  })

  it('AC1 대표 흐름·지도 링크도 열린 서랍·대화·설명 수준을 이어 준다 (PR #584 Codex)', async () => {
    analysesApi.fetchConversations.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    analysesApi.fetchConversation.mockResolvedValue([])
    const { wrapper } = await mountDetail('/analyses/42?drawer=ask&conversation=70&level=SENIOR')
    const flows = wrapper.findAll('[data-top-flow]')
    expect(flows[0].attributes('href')).toBe(
      '/analyses/42/learn/41?level=SENIOR&drawer=ask&conversation=70',
    )
    wrapper.unmount()
  })

  it('AC1 흐름이 5개를 넘으면 한눈에 방은 앞 5개만 보인다', async () => {
    const base = flowList().units[1]
    const units = Array.from({ length: 7 }, (_, i) => ({
      ...base,
      id: 100 + i,
      no: i + 1,
      title: `흐름 ${i + 1}`,
    }))
    analysesApi.fetchFlowUnits.mockResolvedValue(
      flowList({ units, summary: { total: 7, explained: 0 } }),
    )
    const { wrapper } = await mountDetail()
    const flows = wrapper.findAll('[data-top-flow]')
    expect(flows).toHaveLength(5)
    expect(flows[4].attributes('href')).toBe('/analyses/42/learn/104')
    wrapper.unmount()
  })

  it('AC2 방 사이를 오가고 브라우저 뒤로 가기로 돌아온다', async () => {
    const { wrapper, router } = await mountDetail()

    const rail = wrapper.get('[data-role="journey-rail"]')
    expect(rail.get('[aria-current="page"]').attributes('data-room')).toBe('OVERVIEW')
    await rail.get('[data-room="MAP"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42/map')
    expect(wrapper.find(MAP_TABS).exists()).toBe(true)
    await wrapper.get('[data-role="journey-rail"] [data-room="TALK"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42/talk')
    expect(wrapper.find('[data-section="talk-room"]').exists()).toBe(true)

    router.back()
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/analyses/42/map'))
    await flushPromises()
    expect(wrapper.find(MAP_TABS).exists()).toBe(true)
    wrapper.unmount()
  })
})

describe('배우기 방 흐름 단원 (UX-8 AC23·AC24)', () => {
  it('AC23 흐름이 있으면 배우기 방 첫 보기는 흐름 목록이고, 한눈에 방과 같은 요약은 되풀이하지 않는다 (UX-17 AC33)', async () => {
    const { wrapper } = await mountDetail('/analyses/42/learn')

    expect(wrapper.find('[data-section="flow-glance"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-flow-unit]')).toHaveLength(2)
    expect(wrapper.get(`${LEARN_TABS} [aria-selected="true"]`).text()).toBe('흐름 따라가기')
    wrapper.unmount()
  })

  it('AC23 아직 흐름이 없으면 한눈에 카드로 프로젝트를 먼저 보인다', async () => {
    analysesApi.fetchFlowUnits.mockResolvedValue(
      flowList({ status: 'RUNNING', units: [], summary: { total: 0, explained: 0 } }),
    )
    const { wrapper } = await mountDetail('/analyses/42/learn')

    const glance = wrapper.get('[data-section="flow-glance"]')
    expect(glance.get('[data-field="glance-summary"]').text()).toBe(
      '할 일을 등록하는 Todo 서비스입니다.',
    )
    expect(glance.get('[data-field="glance-stack"]').text()).toContain('Spring Boot')
    expect(glance.findAll('[data-glance-layer]')).toHaveLength(3)
    expect(glance.get('[data-field="read-time"]').text()).toBe('다 읽는 데 약 3분')
    wrapper.unmount()
  })

  it('AC24 목록 행은 번호·이름·한 줄·METHOD 경로·4단계 점·이어서 버튼이고 맨 위에 진행 한 문장이 있다', async () => {
    const { wrapper } = await mountDetail('/analyses/42/learn')

    expect(wrapper.get('[data-role="flow-summary"]').text()).toBe(
      '흐름 2개 중 1개를 설명할 수 있어요',
    )
    const row = wrapper.get('[data-flow-unit="42"]')
    expect(row.get('[data-field="flow-title"]').text()).toBe('할 일 추가')
    expect(row.text()).toContain('입력한 할 일을 검사해서 DB에 저장해요')
    expect(row.get('[data-field="flow-route"]').text()).toBe('POST /api/todos')
    const dots = row.findAll('[data-stage-dot]')
    expect(dots.map((d) => d.attributes('data-stage-dot'))).toEqual([
      'read',
      'check',
      'explain',
      'interview',
    ])
    expect(dots.map((d) => d.attributes('data-done'))).toEqual(['true', 'false', 'false', 'false'])
    expect(row.get('[data-action="open-flow-unit"]').text()).toBe('이어서 · 확인')
    wrapper.unmount()
  })

  it('AC24 설명한 흐름이 없으면 "첫 흐름부터 따라가 볼까요?"', async () => {
    analysesApi.fetchFlowUnits.mockResolvedValue(flowList({ summary: { total: 2, explained: 0 } }))
    const { wrapper } = await mountDetail('/analyses/42/learn')

    expect(wrapper.get('[data-role="flow-summary"]').text()).toContain('첫 흐름부터 따라가 볼까요?')
    wrapper.unmount()
  })

  it('AC24·AC28 "이어서"를 누르면 /learn/{unitId}로 그 흐름을 연다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42/learn')

    await wrapper.get('[data-flow-unit="42"] [data-action="open-flow-unit"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.path).toBe('/analyses/42/learn/42')
    expect(analysesApi.fetchFlowUnit).toHaveBeenCalledWith(42, 42, expect.anything())
    expect(wrapper.find('[data-section="flow-unit"]').exists()).toBe(true)
    expect(
      wrapper.get('[data-flow-stage][aria-current="step"]').attributes('data-flow-stage'),
    ).toBe('check')
    wrapper.unmount()
  })
})

describe('보조 도구·고르는 중 (UX-8 AC25·AC26)', () => {
  it('AC25 보조 도구 기능 지도는 지도 방으로, 개념은 배우기 방 개념 보기로 간다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42/learn')

    const tools = wrapper.get('[data-section="flow-tools"]')
    expect(tools.findAll('[data-tool]').map((t) => t.attributes('data-tool'))).toEqual([
      'features',
      'concepts',
      'quiz',
      'files',
      'flows',
    ])
    await tools.get('[data-tool="features"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42/map?tab=features')
    expect(wrapper.find(MAP_TABS).exists()).toBe(true)
    // 길잡이 버튼은 어느 방에나 (FR-1a AC5)
    expect(wrapper.find('[data-action="open-drawer"]').exists()).toBe(true)

    router.back()
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/analyses/42/learn'))
    await flushPromises()
    await wrapper.get('[data-section="flow-tools"] [data-tool="concepts"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42/learn?tab=concepts')
    wrapper.unmount()
  })

  it('AC26 흐름을 고르는 중이면 진행 줄을 보이고 한눈에·보조 도구는 쓸 수 있으며, 끝나면 목록으로 바뀐다', async () => {
    analysesApi.fetchFlowUnits
      .mockResolvedValueOnce(
        flowList({ status: 'RUNNING', units: [], summary: { total: 0, explained: 0 } }),
      )
      .mockResolvedValue(flowList())
    analysesApi.fetchFullRun.mockResolvedValue({
      status: 'RUNNING',
      phase: 'FLOWS',
      phases: [{ phase: 'FLOWS', status: 'RUNNING', done: 1, total: 4, failed: 0 }],
    })
    const { wrapper } = await mountDetail('/analyses/42/learn')

    const picking = wrapper.get('[data-section="flow-home"] [data-state="flow-picking"]')
    expect(picking.text()).toContain('핵심 흐름을 고르는 중이에요')
    expect(picking.text()).toContain('흐름 4개 중 1개 준비')
    expect(wrapper.find('[data-section="flow-glance"]').exists()).toBe(true)
    expect(wrapper.find('[data-section="flow-tools"]').exists()).toBe(true)

    await vi.advanceTimersByTimeAsync(3000)
    await flushPromises()
    expect(wrapper.find('[data-state="flow-picking"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-flow-unit]')).toHaveLength(2)
    wrapper.unmount()
  })

  it('AS-1 AC1 흐름이 뒤에서 완성되면 새로고침하지 않아도 스택별 깊이가 바뀐다', async () => {
    const depth = (value) => [{ name: 'Java', files: 2, reached: 2, depth: value }]
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ stackDepths: depth('STRUCTURE') }))
    analysesApi.fetchFlowUnits
      .mockResolvedValueOnce(
        flowList({ status: 'RUNNING', units: [], summary: { total: 0, explained: 0 } }),
      )
      .mockResolvedValue(flowList())
    analysesApi.fetchFullRun.mockResolvedValue({ status: 'RUNNING', phases: [] })
    const { wrapper } = await mountDetail('/analyses/42/learn')
    const shown = () => wrapper.getComponent(FlowUnitHome).props('analysis').stackDepths[0].depth
    expect(shown()).toBe('STRUCTURE')
    const before = analysesApi.fetchAnalysis.mock.calls.length

    analysesApi.fetchAnalysis.mockResolvedValue(detail({ stackDepths: depth('FLOW') }))
    await vi.advanceTimersByTimeAsync(3000)
    await flushPromises()
    expect(shown()).toBe('FLOW')
    expect(analysesApi.fetchAnalysis.mock.calls.length).toBe(before + 1)
    wrapper.unmount()
  })

  it('AC26 고르는 중에 목록 조회가 한 번 실패해도 폴링을 이어 가 끝난 목록으로 바뀐다 (Codex P2)', async () => {
    analysesApi.fetchFlowUnits
      .mockResolvedValueOnce(
        flowList({ status: 'RUNNING', units: [], summary: { total: 0, explained: 0 } }),
      )
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500' }))
      .mockResolvedValue(flowList())
    analysesApi.fetchFullRun.mockResolvedValue({ status: 'RUNNING', phases: [] })
    const { wrapper } = await mountDetail('/analyses/42/learn')
    expect(wrapper.find('[data-state="flow-picking"]').exists()).toBe(true)

    await vi.advanceTimersByTimeAsync(3000)
    await flushPromises()
    await vi.advanceTimersByTimeAsync(3000)
    await flushPromises()
    expect(wrapper.find('[data-state="flow-picking"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-flow-unit]')).toHaveLength(2)
    wrapper.unmount()
  })
})

describe('흐름이 없을 때 (UX-8 AC27 → FR-1 결정 5: 되돌리기 없음)', () => {
  it('AC27 목록 API가 실패하면 배우기 방은 개념 보기부터 보인다', async () => {
    analysesApi.fetchFlowUnits.mockRejectedValue(apiError(500, { code: 'COMMON_500' }))
    const { wrapper } = await mountDetail('/analyses/42/learn')

    expect(wrapper.get(`${LEARN_TABS} [aria-selected="true"]`).text()).toBe('개념')
    expect(wrapper.find('[data-section="flow-home"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('UX-17 AC39 목록 API가 실패하면 배우기 방과 한눈에 방이 까닭과 "다시 시도"를 보이고, 누르면 흐름이 돌아온다', async () => {
    analysesApi.fetchFlowUnits.mockRejectedValue(apiError(500, { code: 'COMMON_500' }))
    const { wrapper, router } = await mountDetail('/analyses/42/learn')
    expect(wrapper.get('[data-message="flow-list-failed"]').text()).toContain('불러오지 못했어요')

    await router.push('/analyses/42')
    await flushPromises()
    const notice = wrapper.get('[data-section="top-flows"] [data-message="flow-list-failed"]')
    expect(notice.text()).toContain('불러오지 못했어요')
    expect(wrapper.find('[data-message="flow-none"]').exists()).toBe(false)

    analysesApi.fetchFlowUnits.mockResolvedValue(flowList())
    await notice.get('[data-action="retry-flows"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-message="flow-list-failed"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-top-flow]')).toHaveLength(2)
    wrapper.unmount()
  })

  it('FR-1a AC3 ?view=classic은 지도 방으로 간다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42?view=classic')

    expect(router.currentRoute.value.path).toBe('/analyses/42/map')
    expect(wrapper.find(MAP_TABS).exists()).toBe(true)
    wrapper.unmount()
  })

  it('AC27 NONE이면 배우기 방에 한 줄과 주인에게 "흐름 만들기", 누르면 POST 뒤 고르는 중으로 바뀐다', async () => {
    analysesApi.fetchFlowUnits
      .mockResolvedValueOnce(
        flowList({ status: 'NONE', units: [], summary: { total: 0, explained: 0 } }),
      )
      .mockResolvedValue(
        flowList({ status: 'PENDING', units: [], summary: { total: 0, explained: 0 } }),
      )
    analysesApi.startFlowUnits.mockResolvedValue({ status: 'PENDING' })
    analysesApi.fetchFullRun.mockResolvedValue({ status: 'RUNNING', phases: [] })
    const { wrapper } = await mountDetail('/analyses/42/learn')

    expect(wrapper.get('[data-message="flow-none"]').text()).toBe(
      '이 저장소에서는 요청 흐름을 찾지 못했어요.',
    )
    await wrapper.get('[data-action="make-flows"]').trigger('click')
    await flushPromises()

    expect(analysesApi.startFlowUnits).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-state="flow-picking"]').exists()).toBe(true)
    wrapper.unmount()
  })

  it('AC27 → FR-1a 한눈에 방에서 흐름 만들기가 거절되면 그 사유를 버튼 옆에 보인다 (PR #584 Codex)', async () => {
    analysesApi.fetchFlowUnits.mockResolvedValue(
      flowList({ status: 'NONE', units: [], summary: { total: 0, explained: 0 } }),
    )
    analysesApi.startFlowUnits.mockRejectedValue(
      apiError(422, {
        code: 'ANALYSIS_036',
        message: '요청 경로를 찾지 못해 흐름을 만들 수 없어요.',
      }),
    )
    const { wrapper } = await mountDetail('/analyses/42')

    await wrapper.get('[data-section="overview-room"] [data-action="make-flows"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-error="make-flows"]').text()).toBe(
      '요청 경로를 찾지 못해 흐름을 만들 수 없어요.',
    )
    wrapper.unmount()
  })

  it('AS-1 AC2 흐름이 없으면 한눈에 방에서 이유와 함께 파일을 직접 고르는 곳으로 안내한다', async () => {
    analysesApi.fetchFlowUnits.mockResolvedValue(
      flowList({ status: 'NONE', units: [], summary: { total: 0, explained: 0 } }),
    )
    const { wrapper, router } = await mountDetail('/analyses/42')

    const box = wrapper.get('[data-section="overview-room"] [data-section="flow-none"]')
    expect(box.get('[data-message="flow-none"]').text()).toContain('컨트롤러')
    expect(box.get('[data-message="flow-pick"]').text()).toContain('직접')
    await box.get('[data-action="pick-files"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42/map')
    expect(router.currentRoute.value.query.tab).toBe('files')
    wrapper.unmount()
  })

  it('AS-1 AC2 남의 분석이면 이유만 보이고 직접 고르기는 없다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ mine: false }))
    analysesApi.fetchFlowUnits.mockResolvedValue(
      flowList({ status: 'NONE', units: [], summary: { total: 0, explained: 0 } }),
    )
    const { wrapper } = await mountDetail('/analyses/42')

    const box = wrapper.get('[data-section="overview-room"] [data-section="flow-none"]')
    expect(box.get('[data-message="flow-none"]').text()).toContain('컨트롤러')
    expect(box.find('[data-action="pick-files"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('AC27 NONE이어도 남의 분석에는 "흐름 만들기"가 없다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ mine: false }))
    analysesApi.fetchFlowUnits.mockResolvedValue(
      flowList({ status: 'NONE', units: [], summary: { total: 0, explained: 0 } }),
    )
    const { wrapper } = await mountDetail('/analyses/42/learn')

    expect(wrapper.find('[data-message="flow-none"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="make-flows"]').exists()).toBe(false)
    wrapper.unmount()
  })
})

describe('흐름 하나 주소 (UX-8 AC28)', () => {
  it('AC28·FR-1a AC3 옛 ?flow=&stage=는 /learn/:unitId?stage=로 바뀌고, 단계를 누르면 주소가 바뀐다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42?flow=42&stage=read')

    expect(router.currentRoute.value.fullPath).toBe('/analyses/42/learn/42?stage=read')
    expect(
      wrapper.get('[data-flow-stage][aria-current="step"]').attributes('data-flow-stage'),
    ).toBe('read')
    expect(wrapper.find('[data-section="flow-read"]').exists()).toBe(true)

    await wrapper.get('[data-flow-stage="interview"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42/learn/42')
    expect(router.currentRoute.value.query).toMatchObject({ stage: 'interview' })

    router.back()
    await flushPromises()
    await vi.waitFor(() => expect(router.currentRoute.value.query.stage).toBe('read'))
    wrapper.unmount()
  })

  it('AC28 "흐름 목록"을 누르면 배우기 방 목록으로 돌아간다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42/learn/42')

    await wrapper.get('[data-action="flow-back"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/analyses/42/learn')
    expect(wrapper.find('[data-section="flow-home"]').exists()).toBe(true)
    wrapper.unmount()
  })
})

describe('여정 막대 다음 할 일 (UX-8 AC38 → FR-1a AC4)', () => {
  it('AC4·AC38 journey next.kind=FLOW_UNIT이면 "할 일 추가 흐름 · 확인 문제 풀기"이고 그 흐름의 목적 단계로 간다', async () => {
    analysesApi.fetchJourney.mockResolvedValue({
      read: { tourDone: true, readFiles: 1, totalFiles: 2, goal: 1, readFileIds: [], done: true },
      organize: { checked: 0, goal: 1, linked: 0, done: true },
      solve: { answered: 0, total: 3, submitted: false, done: false },
      speak: { answered: 0, goal: 1, questions: 0, available: true, done: false },
      next: { kind: 'FLOW_UNIT', unitId: 42, title: '할 일 추가', stage: 'CHECK' },
    })
    const { wrapper, router } = await mountDetail()

    const link = wrapper.get('[data-role="journey-rail"] [data-action="rail-next"]')
    expect(link.text()).toBe('다음 할 일: 할 일 추가 흐름 · 확인 문제 풀기')
    await link.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42/learn/42')
    // 목적 단계까지 연다: 이미 그 흐름을 보고 있어도 처음 연 단계로 돌아가지 않게 (Codex P2)
    expect(router.currentRoute.value.query.stage).toBe('check')
    expect(wrapper.find('[data-section="flow-unit"]').exists()).toBe(true)
    wrapper.unmount()
  })
})
