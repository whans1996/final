// UX-8 AC23~AC28·AC32 분석 결과 화면의 흐름 단원 분기 (spec docs/specs/UX-8-interview-flow-units.md 2.6절).
// 흐름 목록 API(UX-8a)는 머지 전이라 3절 계약 그대로의 mock 응답을 쓴다 (flow/__tests__/fixtures).
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import AnalysisDetailView from '@/views/AnalysisDetailView.vue'
import * as analysesApi from '@/api/analyses'
import * as aiUsageApi from '@/api/aiUsage'
import { useAuthStore } from '@/stores/auth'
import { resetJourneys } from '@/composables/useJourney'
import { usage } from '@/components/usage/__tests__/fixtures'
import { flowList, flowUnit } from '@/components/analysis/flow/__tests__/fixtures'
import { apiError, mountAt } from './viewTestUtils'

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

const RESULT_TABS = '[role="tablist"][aria-label="분석 결과"]'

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
  const mounted = await mountAt(AnalysisDetailView, path, { beforeNavigate: login })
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

describe('AnalysisDetailView 흐름 단원 첫 화면 (UX-8 AC23·AC24)', () => {
  it('AC23 ui=FLOW_UNITS이고 흐름이 있으면 탭 대신 한눈에 카드와 흐름 목록이 보인다', async () => {
    const { wrapper } = await mountDetail()

    expect(wrapper.find(RESULT_TABS).exists()).toBe(false)
    const glance = wrapper.get('[data-section="flow-glance"]')
    expect(glance.get('[data-field="glance-summary"]').text()).toBe(
      '할 일을 등록하는 Todo 서비스입니다.',
    )
    expect(glance.get('[data-field="glance-stack"]').text()).toContain('Spring Boot')
    // 층 요약은 /map 층 요약 3줄까지
    expect(glance.findAll('[data-glance-layer]')).toHaveLength(3)
    expect(glance.get('[data-field="read-time"]').text()).toBe('다 읽는 데 약 3분')
    // 나머지 개요는 더 보기 안
    expect(glance.find('[data-section="tech-stack"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-flow-unit]')).toHaveLength(2)
    wrapper.unmount()
  })

  it('AC24 목록 행은 번호·이름·한 줄·METHOD 경로·4단계 점·이어서 버튼이고 맨 위에 진행 한 문장이 있다', async () => {
    const { wrapper } = await mountDetail()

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
    expect(row.get('[data-action="open-flow-unit"]').text()).toBe('이어서 · 확인 →')
    // 학습 길 막대 대신 흐름 진행 한 문장 (AC32)
    expect(wrapper.find('[data-role="journey-bar"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('AC24 설명한 흐름이 없으면 "첫 흐름부터 따라가 볼까요?"', async () => {
    analysesApi.fetchFlowUnits.mockResolvedValue(flowList({ summary: { total: 2, explained: 0 } }))
    const { wrapper } = await mountDetail()

    expect(wrapper.get('[data-role="flow-summary"]').text()).toContain('첫 흐름부터 따라가 볼까요?')
    wrapper.unmount()
  })

  it('AC24·AC28 "이어서"를 누르면 ?flow={unitId}로 그 흐름을 연다', async () => {
    const { wrapper, router } = await mountDetail()

    await wrapper.get('[data-flow-unit="42"] [data-action="open-flow-unit"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query.flow).toBe('42')
    expect(analysesApi.fetchFlowUnit).toHaveBeenCalledWith(42, 42, expect.anything())
    expect(wrapper.find('[data-section="flow-unit"]').exists()).toBe(true)
    // nextStage CHECK라 확인 단계로 연다
    expect(
      wrapper.get('[data-flow-stage][aria-current="step"]').attributes('data-flow-stage'),
    ).toBe('check')
    wrapper.unmount()
  })
})

describe('AnalysisDetailView 보조 도구·고르는 중 (UX-8 AC25·AC26)', () => {
  it('AC25 보조 도구를 누르면 지금 탭 화면으로 가고 "흐름으로 돌아가기"가 있다', async () => {
    const { wrapper, router } = await mountDetail()

    const tools = wrapper.get('[data-section="flow-tools"]')
    expect(tools.findAll('[data-tool]').map((t) => t.attributes('data-tool'))).toEqual([
      'structure',
      'concepts',
      'quiz',
      'files',
      'flows',
    ])
    await tools.get('[data-tool="structure"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query.tab).toBe('structure')
    expect(wrapper.find(RESULT_TABS).exists()).toBe(true)
    await wrapper.get('[data-action="back-to-flows"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query.tab).toBeUndefined()
    expect(wrapper.find('[data-section="flow-home"]').exists()).toBe(true)
    // AI에게 묻기 버튼은 흐름 화면에도 그대로 (UX-7 AC58)
    expect(wrapper.find('[data-action="open-qa"]').exists()).toBe(true)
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
    const { wrapper } = await mountDetail()

    const picking = wrapper.get('[data-state="flow-picking"]')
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
})

describe('AnalysisDetailView 고르는 중 조회 실패 (UX-8 AC26)', () => {
  it('AC26 고르는 중에 목록 조회가 한 번 실패해도 폴링을 이어 가 끝난 목록으로 바뀐다 (Codex P2)', async () => {
    analysesApi.fetchFlowUnits
      .mockResolvedValueOnce(
        flowList({ status: 'RUNNING', units: [], summary: { total: 0, explained: 0 } }),
      )
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500' }))
      .mockResolvedValue(flowList())
    analysesApi.fetchFullRun.mockResolvedValue({ status: 'RUNNING', phases: [] })
    const { wrapper } = await mountDetail()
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

describe('AnalysisDetailView 되돌리기 (UX-8 AC27)', () => {
  it.each([
    ['ui=CLASSIC', () => flowList({ ui: 'CLASSIC' })],
    ['status OFF', () => flowList({ status: 'OFF', units: [] })],
  ])('AC27 %s면 지금(UX-7) 탭 화면 그대로다', async (_, list) => {
    analysesApi.fetchFlowUnits.mockResolvedValue(list())
    const { wrapper } = await mountDetail()

    expect(wrapper.find(RESULT_TABS).exists()).toBe(true)
    expect(wrapper.find('[data-section="flow-home"]').exists()).toBe(false)
    expect(wrapper.find('[data-section="flow-none"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('AC27 ui=CLASSIC이면 전체 실행이 흐름을 고르는 중이어도 목록·진행을 다시 받지 않는다', async () => {
    analysesApi.fetchFlowUnits.mockResolvedValue(
      flowList({ ui: 'CLASSIC', status: 'RUNNING', units: [] }),
    )
    const { wrapper } = await mountDetail()

    await vi.advanceTimersByTimeAsync(9000)
    await flushPromises()
    expect(analysesApi.fetchFlowUnits).toHaveBeenCalledTimes(1)
    expect(analysesApi.fetchFullRun).not.toHaveBeenCalled()
    expect(wrapper.find(RESULT_TABS).exists()).toBe(true)
    wrapper.unmount()
  })

  it('AC27 ?view=classic이면 목록을 부르지 않고 지금 화면 그대로다', async () => {
    const { wrapper } = await mountDetail('/analyses/42?view=classic')

    expect(analysesApi.fetchFlowUnits).not.toHaveBeenCalled()
    expect(wrapper.find(RESULT_TABS).exists()).toBe(true)
    wrapper.unmount()
  })

  it('AC27 목록 API가 실패하면 지금 화면 그대로다', async () => {
    analysesApi.fetchFlowUnits.mockRejectedValue(apiError(500, { code: 'COMMON_500' }))
    const { wrapper } = await mountDetail()

    expect(wrapper.find(RESULT_TABS).exists()).toBe(true)
    expect(wrapper.find('[data-section="flow-home"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('AC27 NONE이면 지도 위에 한 줄과 주인에게 "흐름 만들기", 누르면 POST 뒤 고르는 중으로 바뀐다', async () => {
    analysesApi.fetchFlowUnits
      .mockResolvedValueOnce(
        flowList({ status: 'NONE', units: [], summary: { total: 0, explained: 0 } }),
      )
      .mockResolvedValue(
        flowList({ status: 'PENDING', units: [], summary: { total: 0, explained: 0 } }),
      )
    analysesApi.startFlowUnits.mockResolvedValue({ status: 'PENDING' })
    analysesApi.fetchFullRun.mockResolvedValue({ status: 'RUNNING', phases: [] })
    const { wrapper } = await mountDetail()

    expect(wrapper.find(RESULT_TABS).exists()).toBe(true)
    expect(wrapper.get('[data-message="flow-none"]').text()).toBe(
      '이 저장소에서는 요청 흐름을 찾지 못했어요.',
    )
    await wrapper.get('[data-action="make-flows"]').trigger('click')
    await flushPromises()

    expect(analysesApi.startFlowUnits).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-state="flow-picking"]').exists()).toBe(true)
    wrapper.unmount()
  })

  it('AC27 NONE이어도 남의 분석에는 "흐름 만들기"가 없다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ mine: false }))
    analysesApi.fetchFlowUnits.mockResolvedValue(
      flowList({ status: 'NONE', units: [], summary: { total: 0, explained: 0 } }),
    )
    const { wrapper } = await mountDetail()

    expect(wrapper.find('[data-message="flow-none"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="make-flows"]').exists()).toBe(false)
    wrapper.unmount()
  })
})

describe('AnalysisDetailView 흐름 하나 주소 (UX-8 AC28)', () => {
  it('AC28 ?flow=&stage=로 새로 고침해도 그 흐름의 그 단계가 열리고, 단계를 누르면 주소가 바뀐다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42?flow=42&stage=read')

    expect(
      wrapper.get('[data-flow-stage][aria-current="step"]').attributes('data-flow-stage'),
    ).toBe('read')
    expect(wrapper.find('[data-section="flow-read"]').exists()).toBe(true)

    await wrapper.get('[data-flow-stage="interview"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toMatchObject({ flow: '42', stage: 'interview' })

    router.back()
    await flushPromises()
    await vi.waitFor(() => expect(router.currentRoute.value.query.stage).toBe('read'))
    wrapper.unmount()
  })

  it('AC28 "흐름 목록"을 누르면 첫 화면으로 돌아간다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42?flow=42')

    await wrapper.get('[data-action="flow-back"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query.flow).toBeUndefined()
    expect(wrapper.find('[data-section="flow-home"]').exists()).toBe(true)
    wrapper.unmount()
  })
})

describe('AnalysisDetailView 머리 바 다음 (UX-8 AC38)', () => {
  it('AC38 journey next.kind=FLOW_UNIT이면 "다음: 할 일 추가 흐름 · 확인 문제 풀기"이고 그 흐름(?flow=)으로 간다', async () => {
    analysesApi.fetchJourney.mockResolvedValue({
      read: { tourDone: true, readFiles: 1, totalFiles: 2, goal: 1, readFileIds: [], done: true },
      organize: { checked: 0, goal: 1, linked: 0, done: true },
      solve: { answered: 0, total: 3, submitted: false, done: false },
      speak: { answered: 0, goal: 1, questions: 0, available: true, done: false },
      next: { kind: 'FLOW_UNIT', unitId: 42, title: '할 일 추가', stage: 'CHECK' },
    })
    const { wrapper, router } = await mountDetail()

    const link = wrapper.get('[data-section="result-bar"] [data-next-link]')
    expect(link.text()).toBe('다음: 할 일 추가 흐름 · 확인 문제 풀기 →')
    expect(link.attributes('data-next')).toBe('journey-flow_unit')
    await link.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query.flow).toBe('42')
    // 목적 단계까지 연다: 이미 그 흐름을 보고 있어도 처음 연 단계로 돌아가지 않게 (Codex P2)
    expect(router.currentRoute.value.query.stage).toBe('check')
    expect(wrapper.find('[data-section="flow-unit"]').exists()).toBe(true)
    wrapper.unmount()
  })
})
