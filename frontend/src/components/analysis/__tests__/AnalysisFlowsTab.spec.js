import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { RouterLinkStub, flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import AnalysisFlowsTab from '@/components/analysis/AnalysisFlowsTab.vue'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { routes } from '@/router'
import * as levelApi from '@/api/analysisExplanations'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import * as aiUsageApi from '@/api/aiUsage'
import { useAiUsageStore } from '@/stores/aiUsage'
import { usage } from '@/components/usage/__tests__/fixtures'
import { explanationsResponse, levelsResponse, showLevel } from './levelFixtures'
import { webStepText } from '@/utils/webLayerTemplates'

vi.mock('@/api/analyses')
vi.mock('@/api/analysisExplanations')
// WP-5 AC26: 흐름 재생(코드 상자)을 여는 테스트가 있어 Shiki를 부르지 않게 둔다
vi.mock('@/composables/useShiki', () => ({
  useShiki: () => ({ tokenize: () => Promise.resolve(null) }),
}))
// WP-2b: 탭이 AI 사용량(잠시 멈춤)을 불러온다. resetAllMocks 뒤에도 기본값을 주게 구현을 vi.fn에 둔다
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

const apis = [
  { method: 'GET', path: '/api/todos', fileId: 101 },
  { method: 'POST', path: '/api/todos', fileId: 101 },
  { method: 'PATCH', path: '/api/todos/{id}', fileId: 101 },
  { method: 'DELETE', path: '/api/todos/{id}', fileId: 101 },
]

function flow(partial) {
  return {
    id: 7,
    method: 'POST',
    path: '/api/todos',
    status: 'PENDING',
    errorCode: null,
    errorMessage: null,
    summary: null,
    steps: null,
    createdAt: '2026-12-09T10:00:00+09:00',
    ...partial,
  }
}

// FAILED가 아닌 DONE 흐름 n개. API 4개 × 정상·실패 경로 순서(GET 정상, GET 실패, POST 정상 …)로 채운다 (WP-5 AC24 상한 6)
function doneFlows(n) {
  const slots = apis.flatMap((api) =>
    ['NORMAL', 'FAILURE'].map((scenario) => ({ method: api.method, path: api.path, scenario })),
  )
  return slots
    .slice(0, n)
    .map((slot, i) => flow({ id: i + 1, ...slot, status: 'DONE', summary: 's', steps: [] }))
}

async function mountTab(props = {}) {
  const wrapper = mount(AnalysisFlowsTab, {
    props: { analysisId: 42, apis, maxFlows: 6, ...props },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  await flushPromises()
  return wrapper
}

// WP-5 AC23: API마다 정상·실패 경로 체크박스가 있다. 시나리오를 빼면 정상
function checkbox(wrapper, api, scenario = 'NORMAL') {
  return wrapper.find(`input[data-api="${api}"][data-scenario="${scenario}"]`)
}

function submitButton(wrapper) {
  return wrapper.find('[data-action="request-flows"]')
}

async function advance(ms) {
  await vi.advanceTimersByTimeAsync(ms)
  await flushPromises()
}

describe('AnalysisFlowsTab (F-07)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('#458 만들던 흐름이 FAILED로 끝나면 사용량을 다시 불러온다 (FAILED는 세지 않아 남은 횟수가 늘어난다, PR #471 Codex)', async () => {
    analysesApi.fetchAnalysisFlows
      .mockResolvedValueOnce([flow({ id: 7, status: 'PENDING' })])
      .mockResolvedValue([flow({ id: 7, status: 'FAILED', errorCode: 'LLM_503' })])
    const wrapper = await mountTab()
    const before = aiUsageApi.fetchAiUsage.mock.calls.length

    await advance(3000)

    expect(aiUsageApi.fetchAiUsage.mock.calls.length).toBe(before + 1)
    wrapper.unmount()
  })

  it('#458 읽기 전용(남의 공개 분석)에서는 흐름이 FAILED로 끝나도 내 사용량을 부르지 않는다 (PR #471 Codex)', async () => {
    analysesApi.fetchAnalysisFlows
      .mockResolvedValueOnce([flow({ id: 7, status: 'PENDING' })])
      .mockResolvedValue([flow({ id: 7, status: 'FAILED', errorCode: 'LLM_503' })])
    const wrapper = await mountTab({ readonly: true })

    await advance(3000)

    expect(aiUsageApi.fetchAiUsage).not.toHaveBeenCalled()
    wrapper.unmount()
  })

  it('AC14 흐름 목록을 불러와 API를 체크박스로 보여 주고 이미 있는 API는 상태 배지와 함께 막는다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([
      flow({
        id: 7,
        method: 'GET',
        path: '/api/todos',
        status: 'DONE',
        summary: '요약',
        steps: [],
      }),
      flow({ id: 8, method: 'PATCH', path: '/api/todos/{id}', status: 'FAILED' }),
    ])

    const wrapper = await mountTab()

    expect(analysesApi.fetchAnalysisFlows).toHaveBeenCalledWith(42)
    expect(wrapper.findAll('input[type="checkbox"]')).toHaveLength(8)
    expect(checkbox(wrapper, 'GET /api/todos').attributes('disabled')).toBeDefined()
    expect(checkbox(wrapper, 'PATCH /api/todos/{id}').attributes('disabled')).toBeDefined()
    expect(checkbox(wrapper, 'POST /api/todos').attributes('disabled')).toBeUndefined()
    const done = wrapper.find('[data-api-row="GET /api/todos"]')
    expect(done.find('[data-method]').text()).toBe('GET')
    expect(done.text()).toContain('완료')
    expect(wrapper.find('[data-api-row="PATCH /api/todos/{id}"]').text()).toContain('실패')
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
  })

  it('UC-5 AC2 "실행 흐름 만들기"와 남은 횟수가 API 목록 위에 있다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    const wrapper = await mountTab()
    const html = wrapper.html()
    const button = html.indexOf('data-action="request-flows"')
    const firstRow = html.indexOf('data-api-row=')
    expect(button).toBeGreaterThan(-1)
    expect(button).toBeLessThan(firstRow)
    expect(wrapper.find('[data-section="flow-request-actions"] #flow-usage-note').exists()).toBe(
      true,
    )
  })

  it('AC14 남은 개수까지만 체크되고 버튼에 고른 개수를 보여 준다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue(doneFlows(4))
    const wrapper = await mountTab()

    expect(wrapper.text()).toContain('2개 더 만들 수 있어요')
    await checkbox(wrapper, 'PATCH /api/todos/{id}').setValue(true)
    await checkbox(wrapper, 'DELETE /api/todos/{id}').setValue(true)

    expect(
      checkbox(wrapper, 'PATCH /api/todos/{id}', 'FAILURE').attributes('disabled'),
    ).toBeDefined()
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
    expect(submitButton(wrapper).text()).toBe('실행 흐름 만들기 (2개)')
  })

  it('AC14 apis가 비면 안내 문구를 보여 준다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])

    const wrapper = await mountTab({ apis: [] })

    expect(wrapper.text()).toContain('탐지된 API가 없어 실행 흐름을 만들 수 없어요.')
    expect(wrapper.find('input[type="checkbox"]').exists()).toBe(false)
  })

  it('AC14·WP5_AC24 FAILED가 아닌 흐름이 6개면 한도 안내를 보여 주고 체크할 수 없다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue(doneFlows(6))

    const wrapper = await mountTab()

    expect(wrapper.text()).toContain('실행 흐름은 분석 하나에 6개까지 만들 수 있어요.')
    expect(checkbox(wrapper, 'DELETE /api/todos/{id}').attributes('disabled')).toBeDefined()
    expect(
      checkbox(wrapper, 'DELETE /api/todos/{id}', 'FAILURE').attributes('disabled'),
    ).toBeDefined()
  })

  it('리뷰22 상한은 서버가 준 maxFlows다: 2면 흐름 2개에서 막고 2개까지라고 안내한다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue(doneFlows(2))

    const wrapper = await mountTab({ maxFlows: 2 })

    expect(wrapper.text()).toContain('실행 흐름은 분석 하나에 2개까지 만들 수 있어요.')
    expect(checkbox(wrapper, 'DELETE /api/todos/{id}').attributes('disabled')).toBeDefined()
  })

  it('WP5_AC24 남은 자리가 3개보다 많아도 한 번에 3개까지만 고른다 (요청 하나에 1~3개)', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.requestAnalysisFlows.mockResolvedValue([])
    const wrapper = await mountTab()

    await checkbox(wrapper, 'GET /api/todos').setValue(true)
    await checkbox(wrapper, 'GET /api/todos', 'FAILURE').setValue(true)
    await checkbox(wrapper, 'POST /api/todos').setValue(true)

    expect(wrapper.text()).toContain('한 번에 3개까지 고를 수 있어요')
    expect(checkbox(wrapper, 'POST /api/todos', 'FAILURE').attributes('disabled')).toBeDefined()
    expect(checkbox(wrapper, 'GET /api/todos').attributes('disabled')).toBeUndefined()

    await submitButton(wrapper).trigger('click')
    await flushPromises()
    expect(analysesApi.requestAnalysisFlows.mock.calls[0][1]).toHaveLength(3)
  })

  it('WP5_AC24 FAILED가 아닌 흐름이 5개면 하나 더 만들 수 있다 (FAILED는 세지 않는다)', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([
      ...doneFlows(5),
      flow({
        id: 9,
        method: 'DELETE',
        path: '/api/todos/{id}',
        status: 'FAILED',
        errorMessage: 'x',
      }),
    ])

    const wrapper = await mountTab()

    expect(wrapper.text()).toContain('1개 더 만들 수 있어요')
    expect(
      checkbox(wrapper, 'PATCH /api/todos/{id}', 'FAILURE').attributes('disabled'),
    ).toBeUndefined()
  })

  it('WP5_AC23 API마다 정상·실패 경로를 골라 시나리오와 함께 요청하고, 이미 있는 시나리오만 막는다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([
      flow({
        id: 7,
        method: 'POST',
        path: '/api/todos',
        scenario: 'FAILURE',
        status: 'DONE',
        summary: '요약',
        steps: [],
      }),
    ])
    analysesApi.requestAnalysisFlows.mockResolvedValue([
      flow({ id: 7, scenario: 'FAILURE', status: 'DONE', summary: '요약', steps: [] }),
      flow({ id: 8, method: 'POST', path: '/api/todos', scenario: 'NORMAL' }),
      flow({ id: 9, method: 'GET', path: '/api/todos', scenario: 'FAILURE' }),
    ])
    const wrapper = await mountTab()

    const row = wrapper.find('[data-api-row="POST /api/todos"]')
    expect(row.text()).toContain('정상')
    expect(row.text()).toContain('실패 경로')
    expect(checkbox(wrapper, 'POST /api/todos', 'FAILURE').attributes('disabled')).toBeDefined()
    expect(checkbox(wrapper, 'POST /api/todos', 'NORMAL').attributes('disabled')).toBeUndefined()

    await checkbox(wrapper, 'POST /api/todos', 'NORMAL').setValue(true)
    await checkbox(wrapper, 'GET /api/todos', 'FAILURE').setValue(true)
    await submitButton(wrapper).trigger('click')
    await flushPromises()

    expect(analysesApi.requestAnalysisFlows).toHaveBeenCalledWith(42, [
      { method: 'GET', path: '/api/todos', scenario: 'FAILURE' },
      { method: 'POST', path: '/api/todos', scenario: 'NORMAL' },
    ])
    // 같은 API의 두 시나리오는 카드 하나로 묶이고 정상이 먼저 보인다 (AC26)
    expect(wrapper.find('[data-flow="8"] [data-scenario]').text()).toBe('(정상)')
    expect(wrapper.find('[data-flow-group="POST /api/todos"]').text()).toContain('실패 경로')
  })

  it('AC15 요청 뒤 PENDING이 있으면 3초마다 다시 불러오고 모두 끝나면 멈춘다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValueOnce([])
    analysesApi.requestAnalysisFlows.mockResolvedValue([flow({ id: 7 })])
    const wrapper = await mountTab()

    await checkbox(wrapper, 'POST /api/todos').setValue(true)
    analysesApi.fetchAnalysisFlows.mockResolvedValueOnce([flow({ id: 7 })])
    analysesApi.fetchAnalysisFlows.mockResolvedValueOnce([
      flow({ id: 7, status: 'DONE', summary: '요약', steps: [] }),
    ])
    await submitButton(wrapper).trigger('click')
    await flushPromises()

    expect(analysesApi.requestAnalysisFlows).toHaveBeenCalledWith(42, [
      { method: 'POST', path: '/api/todos', scenario: 'NORMAL' },
    ])
    expect(wrapper.text()).toContain('실행 흐름을 만드는 중이에요…')
    const callsAfterRequest = analysesApi.fetchAnalysisFlows.mock.calls.length

    const refreshOriginal = vi
      .spyOn(useAnalysisExplanationsStore(), 'refreshOriginal')
      .mockResolvedValue()
    await advance(3000)
    expect(analysesApi.fetchAnalysisFlows.mock.calls.length).toBe(callsAfterRequest + 1)
    expect(refreshOriginal).not.toHaveBeenCalled()
    await advance(3000)
    expect(analysesApi.fetchAnalysisFlows.mock.calls.length).toBe(callsAfterRequest + 2)
    expect(wrapper.text()).toContain('요약')
    // 흐름이 새로 DONE이 되면 새 문단에 고치기·신고가 붙게 원래 수준 설명을 다시 읽는다 (WP-6 PR② Codex)
    expect(refreshOriginal).toHaveBeenCalledTimes(1)
    expect(refreshOriginal).toHaveBeenCalledWith(42)
    // WP-5 Codex #434: 분석 상세 "다음 행동"이 다시 판단하게 알린다
    expect(wrapper.emitted('flows-done')).toHaveLength(1)

    await advance(9000)
    expect(analysesApi.fetchAnalysisFlows.mock.calls.length).toBe(callsAfterRequest + 2)
  })

  it('AC15 처음부터 PENDING이 있으면 폴링하고 화면을 떠나면 멈춘다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([flow({ id: 7 })])
    const wrapper = await mountTab()

    await advance(3000)
    expect(analysesApi.fetchAnalysisFlows).toHaveBeenCalledTimes(2)

    wrapper.unmount()
    await advance(9000)
    expect(analysesApi.fetchAnalysisFlows).toHaveBeenCalledTimes(2)
  })

  it('AC15 요청 응답 전에 화면을 떠나면 응답이 와도 폴링을 시작하지 않는다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    let resolveRequest
    analysesApi.requestAnalysisFlows.mockReturnValue(
      new Promise((resolve) => {
        resolveRequest = resolve
      }),
    )
    const wrapper = await mountTab()

    await checkbox(wrapper, 'POST /api/todos').setValue(true)
    await submitButton(wrapper).trigger('click')
    wrapper.unmount()
    resolveRequest([flow({ id: 7 })])
    await flushPromises()

    await advance(9000)
    expect(analysesApi.fetchAnalysisFlows).toHaveBeenCalledTimes(1)
  })

  it('AC16 FAILED 카드의 다시 만들기는 그 API 하나만 POST한다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([
      flow({
        id: 8,
        method: 'PATCH',
        path: '/api/todos/{id}',
        status: 'FAILED',
        errorCode: 'LLM_503',
        errorMessage: 'AI 응답을 받지 못했어요. 잠시 후 다시 시도해 주세요.',
      }),
    ])
    analysesApi.requestAnalysisFlows.mockResolvedValue([
      flow({ id: 8, method: 'PATCH', path: '/api/todos/{id}' }),
    ])
    const wrapper = await mountTab()

    expect(wrapper.text()).toContain('AI 응답을 받지 못했어요. 잠시 후 다시 시도해 주세요.')
    await wrapper.find('[data-action="retry-flow"]').trigger('click')
    await flushPromises()

    expect(analysesApi.requestAnalysisFlows).toHaveBeenCalledWith(42, [
      { method: 'PATCH', path: '/api/todos/{id}', scenario: 'NORMAL' },
    ])
  })

  it('AC16 POST가 실패하면 서버 메시지와 다시 시도를 보여 주고 선택은 유지한다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.requestAnalysisFlows.mockRejectedValueOnce(
      apiError(400, {
        code: 'ANALYSIS_003',
        message: '실행 흐름은 분석 하나에 6개까지 만들 수 있어요.',
      }),
    )
    const wrapper = await mountTab()
    await checkbox(wrapper, 'POST /api/todos').setValue(true)

    await submitButton(wrapper).trigger('click')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toBe(
      '실행 흐름은 분석 하나에 6개까지 만들 수 있어요.',
    )
    expect(checkbox(wrapper, 'POST /api/todos').element.checked).toBe(true)

    analysesApi.requestAnalysisFlows.mockResolvedValueOnce([flow({ id: 7 })])
    await wrapper.find('[data-action="retry-request"]').trigger('click')
    await flushPromises()
    expect(analysesApi.requestAnalysisFlows).toHaveBeenCalledTimes(2)
    expect(analysesApi.requestAnalysisFlows).toHaveBeenLastCalledWith(42, [
      { method: 'POST', path: '/api/todos', scenario: 'NORMAL' },
    ])
  })

  it('AC16 POST가 4xx로 실패하면 목록을 다시 불러 남은 개수를 맞춘다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValueOnce([])
    analysesApi.requestAnalysisFlows.mockRejectedValueOnce(
      apiError(400, {
        code: 'ANALYSIS_003',
        message: '실행 흐름은 분석 하나에 6개까지 만들 수 있어요.',
      }),
    )
    const wrapper = await mountTab()
    await checkbox(wrapper, 'POST /api/todos').setValue(true)
    analysesApi.fetchAnalysisFlows.mockResolvedValueOnce(doneFlows(6))

    await submitButton(wrapper).trigger('click')
    await flushPromises()

    expect(analysesApi.fetchAnalysisFlows).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-message="limit"]').exists()).toBe(true)
    expect(wrapper.find('[role="alert"]').text()).toBe(
      '실행 흐름은 분석 하나에 6개까지 만들 수 있어요.',
    )
  })

  it('AC16 남은 개수가 0이면 FAILED 카드의 다시 만들기를 막는다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([
      ...doneFlows(6),
      flow({
        id: 9,
        method: 'DELETE',
        path: '/api/todos/{id}',
        status: 'FAILED',
        errorMessage: 'x',
      }),
    ])
    const wrapper = await mountTab()

    expect(wrapper.find('[data-action="retry-flow"]').attributes('disabled')).toBeDefined()
  })

  it('리뷰14 만드는 중 조회가 실패해도 이어서 조회하고, 5번 이어서 실패하면 멈춰 다시 시도를 보인다', async () => {
    const failure = apiError(500, { code: 'COMMON_500', message: '서버 오류' })
    analysesApi.fetchAnalysisFlows
      .mockResolvedValueOnce([flow()])
      .mockRejectedValueOnce(failure)
      .mockResolvedValueOnce([flow()])
      .mockRejectedValue(failure)
    const wrapper = await mountTab()
    await advance(6000)
    expect(analysesApi.fetchAnalysisFlows).toHaveBeenCalledTimes(3)
    expect(wrapper.find('[data-action="retry-load"]').exists()).toBe(false)
    await advance(30_000)
    expect(analysesApi.fetchAnalysisFlows).toHaveBeenCalledTimes(8)
    expect(wrapper.find('[data-action="retry-load"]').exists()).toBe(true)
  })

  it('AC16 GET이 실패하면 서버 메시지와 다시 시도를 보여 준다', async () => {
    analysesApi.fetchAnalysisFlows.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '서버에서 오류가 발생했습니다.' }),
    )
    const wrapper = await mountTab()

    expect(wrapper.find('[role="alert"]').text()).toBe('서버에서 오류가 발생했습니다.')
    analysesApi.fetchAnalysisFlows.mockResolvedValueOnce([])
    await wrapper.find('[data-action="retry-load"]').trigger('click')
    await flushPromises()

    expect(analysesApi.fetchAnalysisFlows).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.findAll('input[type="checkbox"]')).toHaveLength(8)
  })
})

describe('AnalysisFlowsTab 읽기 전용 (F-19 AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
  })

  it('AC14 readonly면 API 선택·만들기·다시 만들기를 숨기고 흐름 카드만 보여 준다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([
      flow({ id: 7, status: 'DONE', summary: '할 일을 만듭니다.', steps: [] }),
      flow({ id: 8, method: 'GET', status: 'FAILED', errorMessage: '실패했습니다.' }),
    ])

    const wrapper = await mountTab({ readonly: true })

    expect(wrapper.find('[aria-label="API 선택"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="request-flows"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="retry-flow"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('할 일을 만듭니다.')
    expect(wrapper.text()).toContain('실패했습니다.')
  })

  it('AC14 readonly이고 흐름이 없으면 안내 문구를 보여 준다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])

    const wrapper = await mountTab({ readonly: true })

    expect(wrapper.text()).toContain('아직 만든 실행 흐름이 없어요.')
    expect(wrapper.findAll('input[type="checkbox"]')).toHaveLength(0)
  })

  it('UX-7 AC65 흐름이 없으면 지도 따라 읽기로 안내한다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    const wrapper = await mountTab()
    const link = wrapper.getComponent('[data-action="empty-tour"]')
    expect(link.props('to')).toEqual({ query: { tab: 'structure', tour: '1' } })
  })
})

describe('AnalysisFlowsTab 수준 전환 (WP-6 AC13·AC14)', () => {
  const done = flow({
    status: 'DONE',
    summary: '원래 흐름 요약',
    steps: [
      {
        no: 1,
        layer: 'controller',
        fileId: 101,
        path: 'src/TodoController.java',
        symbol: 'create',
        title: '요청 받기',
        description: '원래 단계 설명',
      },
      {
        no: 2,
        layer: 'service',
        fileId: 102,
        path: 'src/TodoService.java',
        symbol: 'save',
        title: '저장',
        description: '원래 저장 설명',
      },
    ],
  })

  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    analysesApi.fetchAnalysisFlows.mockResolvedValue([done])
  })

  afterEach(() => {
    useAnalysisExplanationsStore().leave()
  })

  async function mountLeveled({ levels, explanations }) {
    await showLevel(levelApi, useAnalysisExplanationsStore(), { levels, explanations })
    const router = createRouter({ history: createMemoryHistory(), routes })
    await router.push('/analyses/42?tab=flows&level=SENIOR')
    await router.isReady()
    const wrapper = mount(AnalysisFlowsTab, {
      props: { analysisId: 42, apis, maxFlows: 6 },
      global: { plugins: [router] },
    })
    await flushPromises()
    return wrapper
  }

  // W-1 AC11: 웹 바깥 층 고정 글도 지금 보이는 수준으로 고른다
  const webLayer = {
    before: [
      {
        key: 'DISPATCHER',
        evidence: [{ fileId: 101, path: 'src/TodoController.java', line: 1 }],
        moreEvidence: 0,
        concepts: [],
      },
    ],
    after: [],
  }

  it('W1 AC11 보고 있는 수준(숙련)의 웹 단계 글을 보인다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([{ ...done, webLayer }])
    const wrapper = await mountLeveled({
      levels: levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 2 }] } }),
      explanations: explanationsResponse('SENIOR', { flows: [] }),
    })

    expect(wrapper.find('[data-web-step="DISPATCHER"] [data-web-text]').text()).toBe(
      webStepText('DISPATCHER', 'SENIOR').description,
    )
  })

  it('W1 AC11 수준 정보가 없으면 주니어 글을 보인다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([{ ...done, webLayer }])
    const router = createRouter({ history: createMemoryHistory(), routes })
    await router.push('/analyses/42?tab=flows')
    await router.isReady()
    const wrapper = mount(AnalysisFlowsTab, {
      props: { analysisId: 42, apis, maxFlows: 6 },
      global: { plugins: [router] },
    })
    await flushPromises()

    expect(wrapper.find('[data-web-step="DISPATCHER"] [data-web-text]').text()).toBe(
      webStepText('DISPATCHER', 'JUNIOR').description,
    )
  })

  it('AC13 만든 수준이면 흐름 요약·단계 제목·설명을 그 수준 글로 바꾸고 단계 파일은 그대로다', async () => {
    const wrapper = await mountLeveled({
      levels: levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 2 }] } }),
      explanations: explanationsResponse('SENIOR', {
        flows: [
          {
            flowId: 7,
            endpoint: 'POST /api/todos',
            summary: { text: '숙련 흐름 요약' },
            steps: [
              {
                no: 1,
                layer: 'controller',
                fileId: 101,
                path: 'src/TodoController.java',
                symbol: 'create',
                title: '진입점',
                description: { text: '숙련 단계 1' },
              },
              {
                no: 2,
                layer: 'service',
                fileId: 102,
                path: 'src/TodoService.java',
                symbol: 'save',
                title: '트랜잭션',
                description: { text: '숙련 단계 2' },
              },
            ],
          },
        ],
      }),
    })
    const card = wrapper.find('[data-flow="7"]')
    expect(card.text()).toContain('숙련 흐름 요약')
    const steps = card.findAll('[data-step]').map((li) => li.text())
    expect(steps[0]).toContain('진입점')
    expect(steps[0]).toContain('숙련 단계 1')
    expect(steps[0]).toContain('src/TodoController.java')
    expect(steps[1]).toContain('숙련 단계 2')
    expect(card.text()).not.toContain('원래 흐름 요약')
  })

  it('AC13 만드는 중이면 원래 흐름 글을 흐리게, AC14 끝난 수준에 빠졌으면 안내를 보인다', async () => {
    const pending = await mountLeveled({
      levels: levelsResponse({ statuses: { SENIOR: ['RUNNING', { totalUnits: 4 }] } }),
      explanations: explanationsResponse('SENIOR', { status: 'RUNNING' }),
    })
    expect(pending.find('[data-flow="7"]').text()).toContain('원래 흐름 요약')
    expect(pending.find('[data-flow="7"] [data-state="level-pending"]').exists()).toBe(true)
    pending.unmount()
    useAnalysisExplanationsStore().leave()

    const missing = await mountLeveled({
      levels: levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 3 }] } }),
      explanations: explanationsResponse('SENIOR'),
    })
    expect(missing.find('[data-flow="7"] [data-message="level-missing"]').exists()).toBe(true)
  })

  it('WP5_AC25 실패 경로를 찾지 못한 흐름(단계 0개)은 다른 수준에서도 빠짐 안내 없이 원래 글이다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([
      flow({
        id: 9,
        status: 'DONE',
        scenario: 'FAILURE',
        summary: '실패 경로 요약',
        steps: [],
      }),
    ])
    const wrapper = await mountLeveled({
      levels: levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 3 }] } }),
      explanations: explanationsResponse('SENIOR'),
    })

    const card = wrapper.find('[data-flow="9"]')
    expect(card.text()).toContain('실패 경로 요약')
    expect(card.find('[data-message="level-missing"]').exists()).toBe(false)
    expect(card.find('[data-state="level-pending"]').exists()).toBe(false)
  })
})

describe('AnalysisFlowsTab AI 잠시 멈춤 (WP-2b #383)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
  })

  const failed = () =>
    flow({ status: 'FAILED', errorCode: 'LLM_503', errorMessage: '실패했습니다.' })

  it('#458 흐름 하루 한도를 다 쓰면 만들기·다시 만들기를 끄고 남은 횟수 안내를 보인다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ flow: 0 }))
    analysesApi.fetchAnalysisFlows.mockResolvedValue([failed()])

    const wrapper = await mountTab()
    await checkbox(wrapper, 'GET /api/todos').setValue(true)

    expect(wrapper.find('[data-action="request-flows"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-action="retry-flow"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('#flow-usage-note').text()).toBe(
      '오늘 실행 흐름 만들기 횟수를 모두 썼어요. 내일 다시 만들 수 있어요.',
    )
  })

  it('#458 남은 횟수가 있으면 안내하고, 만들면 사용량을 다시 불러온다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ flow: 3 }))
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.requestAnalysisFlows.mockResolvedValue([
      flow({ method: 'GET', path: '/api/todos' }),
    ])

    const wrapper = await mountTab()
    expect(wrapper.find('#flow-usage-note').text()).toContain('오늘 실행 흐름 3회 남음')
    const before = aiUsageApi.fetchAiUsage.mock.calls.length
    await checkbox(wrapper, 'GET /api/todos').setValue(true)
    await wrapper.find('[data-action="request-flows"]').trigger('click')
    await flushPromises()

    expect(aiUsageApi.fetchAiUsage.mock.calls.length).toBe(before + 1)
  })

  it('WP-2b aiAvailable=false면 FAILED 흐름의 다시 만들기를 끄고 안내를 보인다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ aiAvailable: false }))
    analysesApi.fetchAnalysisFlows.mockResolvedValue([failed()])

    const wrapper = await mountTab()

    expect(wrapper.find('[data-action="retry-flow"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-message="paused"]').text()).toBe(
      'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
    )
  })

  it('WP-2b 다시 만들기가 503 LLM_001이면 사용량을 다시 불러와 버튼을 끈다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValueOnce(usage())
    analysesApi.fetchAnalysisFlows.mockResolvedValue([failed()])
    analysesApi.requestAnalysisFlows.mockRejectedValueOnce(
      apiError(503, {
        code: 'LLM_001',
        message: 'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
      }),
    )
    const wrapper = await mountTab()
    expect(wrapper.find('[data-action="retry-flow"]').attributes('disabled')).toBeUndefined()

    aiUsageApi.fetchAiUsage.mockResolvedValueOnce(usage({ aiAvailable: false }))
    await wrapper.find('[data-action="retry-flow"]').trigger('click')
    await flushPromises()

    expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-action="retry-flow"]').attributes('disabled')).toBeDefined()
    // 카드의 안내만 남기고 서버 문구·"다시 시도"는 보이지 않는다 (리뷰 권장 1)
    expect(wrapper.find('[data-action="retry-request"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-message="paused"]')).toHaveLength(1)
  })

  it('WP-2b 503 LLM_001인데 사용량을 다시 불러도 멈춤이 아니면 서버 문구를 그대로 보인다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([failed()])
    analysesApi.requestAnalysisFlows.mockRejectedValueOnce(
      apiError(503, {
        code: 'LLM_001',
        message: 'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
      }),
    )
    const wrapper = await mountTab()

    await wrapper.find('[data-action="retry-flow"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toBe(
      'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
    )
    expect(wrapper.find('[data-action="retry-request"]').attributes('disabled')).toBeUndefined()
  })

  it('WP-2b 오류 뒤 멈춤이 알려지면 FAILED 흐름을 다시 보내는 "다시 시도"도 끈다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([failed()])
    analysesApi.requestAnalysisFlows.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '서버에서 오류가 발생했습니다.' }),
    )
    const wrapper = await mountTab()
    await wrapper.find('[data-action="retry-flow"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-action="retry-request"]').attributes('disabled')).toBeUndefined()

    aiUsageApi.fetchAiUsage.mockResolvedValueOnce(usage({ aiAvailable: false }))
    await useAiUsageStore().refresh()
    await flushPromises()

    expect(wrapper.find('[data-action="retry-request"]').attributes('disabled')).toBeDefined()
  })

  it('WP-2b readonly(남의 공개 분석)면 AI 사용량을 부르지 않는다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([failed()])

    await mountTab({ readonly: true })

    expect(aiUsageApi.fetchAiUsage).not.toHaveBeenCalled()
  })
})

describe('AnalysisFlowsTab 시나리오 바꾸기 (WP-5 AC26)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    analysesApi.fetchAnalysisFile.mockResolvedValue({ id: 101, path: 'A.java', content: 'a' })
  })

  const step = (no) => ({
    no,
    layer: 'controller',
    fileId: 101,
    path: 'src/TodoController.java',
    symbol: 'create',
    title: `단계 ${no}`,
    description: '설명',
  })
  const normal = flow({ id: 7, status: 'DONE', summary: '정상 요약', steps: [step(1), step(2)] })
  const failure = flow({
    id: 8,
    scenario: 'FAILURE',
    status: 'DONE',
    summary: '실패 요약',
    steps: [step(1), step(2), step(3)],
  })

  function scenarioOption(wrapper, label) {
    return wrapper
      .findAll('[data-flow-group="POST /api/todos"] [role="option"]')
      .find((o) => o.text().includes(label))
  }

  it('WP5_AC26 같은 API의 시나리오는 카드 하나로 묶고, 정상이 먼저 보이며 바꾸면 그 흐름을 보이고 select-flow를 낸다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([normal, failure])
    const wrapper = await mountTab()

    expect(wrapper.findAll('[data-flow]')).toHaveLength(1)
    expect(wrapper.find('[data-flow="7"]').exists()).toBe(true)

    await scenarioOption(wrapper, '실패 경로').trigger('click')

    expect(wrapper.find('[data-flow="8"]').exists()).toBe(true)
    expect(wrapper.find('[data-flow="7"]').exists()).toBe(false)
    expect(wrapper.emitted('select-flow')).toEqual([[8, { step: null, replace: false }]])
  })

  it('WP5_AC26 주소의 흐름·단계(flowId·step)로 그 시나리오 재생을 연다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([normal, failure])
    const wrapper = await mountTab({ flowId: 8, step: 3 })

    expect(wrapper.find('[data-flow="8"] [data-replay-progress]').text()).toBe('3 / 3')

    await wrapper.setProps({ flowId: 7, step: 2 })
    expect(wrapper.find('[data-flow="7"] [data-replay-progress]').text()).toBe('2 / 2')
  })

  it('WP5_AC26 재생 중에 시나리오를 바꾸면 1단계로, 재생을 열면 push·단계를 옮기면 replace·닫으면 단계를 지운다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([normal, failure])
    const wrapper = await mountTab({ flowId: 7, step: 2 })

    await scenarioOption(wrapper, '실패 경로').trigger('click')
    expect(wrapper.emitted('select-flow').at(-1)).toEqual([8, { step: 1, replace: false }])

    await wrapper.setProps({ flowId: 8, step: 1 })
    await wrapper.find('[data-action="replay-next"]').trigger('click')
    expect(wrapper.emitted('select-flow').at(-1)).toEqual([8, { step: 2, replace: true }])
    await wrapper.find('[data-action="replay-close"]').trigger('click')
    expect(wrapper.emitted('select-flow').at(-1)).toEqual([8, { step: null, replace: true }])

    await wrapper.setProps({ flowId: 8, step: null })
    await wrapper.find('[data-action="open-replay"]').trigger('click')
    expect(wrapper.emitted('select-flow').at(-1)).toEqual([8, { step: 1, replace: false }])
  })
})

describe('AnalysisFlowsTab 흐름 삭제 (WP-5 AC27)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
  })

  function confirmDialog(wrapper) {
    return wrapper.findComponent({ name: 'ConfirmDialog' })
  }

  it('WP5_AC27 "삭제"는 확인 창을 한 번 거쳐 지우고, 목록에서 빼며 상한 칸을 비운다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue(doneFlows(6))
    analysesApi.deleteFlow.mockResolvedValue()
    const wrapper = await mountTab()
    expect(wrapper.find('[data-message="limit"]').exists()).toBe(true)

    await wrapper.find('[data-flow="1"] [data-action="delete-flow"]').trigger('click')
    expect(confirmDialog(wrapper).props('open')).toBe(true)
    expect(analysesApi.deleteFlow).not.toHaveBeenCalled()
    confirmDialog(wrapper).vm.$emit('confirm')
    await flushPromises()

    expect(analysesApi.deleteFlow).toHaveBeenCalledWith(42, 1)
    expect(wrapper.find('[data-flow="1"]').exists()).toBe(false)
    expect(wrapper.emitted('flow-deleted')).toEqual([[1]])
    expect(confirmDialog(wrapper).props('open')).toBe(false)
    expect(wrapper.text()).toContain('1개 더 만들 수 있어요')
  })

  it('WP5_AC27 취소하면 지우지 않는다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue(doneFlows(1))
    const wrapper = await mountTab()

    await wrapper.find('[data-action="delete-flow"]').trigger('click')
    confirmDialog(wrapper).vm.$emit('cancel')
    confirmDialog(wrapper).vm.$emit('update:open', false)
    await flushPromises()

    expect(analysesApi.deleteFlow).not.toHaveBeenCalled()
    expect(wrapper.find('[data-flow="1"]').exists()).toBe(true)
  })

  it('WP5_AC27 서버가 거절하면(만드는 중 409) 메시지를 보이고 목록을 다시 불러온다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue(doneFlows(1))
    analysesApi.deleteFlow.mockRejectedValue(
      apiError(409, { code: 'ANALYSIS_027', message: '만드는 중인 실행 흐름은 지울 수 없어요.' }),
    )
    const wrapper = await mountTab()
    // 부하가 크면 폴링 한 주기가 끼어들 수 있어 횟수 대신 거절 뒤 다시 불렀는지를 본다 (pre-push 불안정, 12-13)
    const before = analysesApi.fetchAnalysisFlows.mock.calls.length

    await wrapper.find('[data-action="delete-flow"]').trigger('click')
    confirmDialog(wrapper).vm.$emit('confirm')
    await flushPromises()

    expect(wrapper.find('[data-error="delete"]').text()).toBe(
      '만드는 중인 실행 흐름은 지울 수 없어요.',
    )
    expect(analysesApi.fetchAnalysisFlows.mock.calls.length).toBeGreaterThan(before)
  })

  describe('AX-1 AC24 모든 요청 경로', () => {
    const routes = {
      status: 'DONE',
      routes: [
        {
          method: 'POST',
          path: '/api/todos',
          grounded: true,
          steps: [
            {
              order: 1,
              layer: 'controller',
              fileId: 101,
              path: 'be/web/TodoController.java',
              symbol: 'create',
              startLine: 16,
              endLine: 19,
              sentence: '`create()`가 받습니다.',
              grounded: true,
            },
          ],
        },
      ],
    }

    async function openRoutes(wrapper) {
      const details = wrapper.find('[data-section="all-routes"]')
      details.element.open = true
      await details.trigger('toggle')
      await flushPromises()
    }

    it('접힘을 열 때 경로를 불러오고 근거 줄은 select-file로 올린다', async () => {
      analysesApi.fetchAnalysisFlows.mockResolvedValue([])
      analysesApi.fetchRoutes.mockResolvedValue(routes)
      const wrapper = await mountTab()
      expect(analysesApi.fetchRoutes).not.toHaveBeenCalled()

      await openRoutes(wrapper)
      await wrapper.find('[data-action="open-lines"]').trigger('click')

      expect(analysesApi.fetchRoutes).toHaveBeenCalledWith(42)
      expect(wrapper.emitted('select-file')).toEqual([[101, '16-19']])
      wrapper.unmount()
    })

    it('"자세한 흐름 만들기"는 그 API의 정상 경로 흐름을 요청하고, 이미 있으면 그 흐름을 고른다', async () => {
      analysesApi.fetchAnalysisFlows.mockResolvedValue([])
      analysesApi.fetchRoutes.mockResolvedValue(routes)
      analysesApi.requestAnalysisFlows.mockResolvedValue([flow({ id: 9 })])
      const wrapper = await mountTab()
      await openRoutes(wrapper)

      await wrapper.find('[data-action="make-flow"]').trigger('click')
      await flushPromises()

      expect(analysesApi.requestAnalysisFlows).toHaveBeenCalledWith(42, [
        { method: 'POST', path: '/api/todos', scenario: 'NORMAL' },
      ])
      await wrapper.find('[data-action="make-flow"]').trigger('click')
      expect(wrapper.emitted('select-flow')).toEqual([[9, { step: null, replace: false }]])
      wrapper.unmount()
    })
  })
})

describe('AnalysisFlowsTab API 고르기 (UX-7 AC44)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
  })
  const many = [
    { method: 'DELETE', path: '/api/studies/{id}' },
    { method: 'GET', path: '/api/studies' },
    { method: 'POST', path: '/api/auth/login' },
    { method: 'GET', path: '/api/members/me' },
    { method: 'PUT', path: '/api/members/me' },
    { method: 'GET', path: '/api/studies/{id}' },
  ]

  it('AC44 검색 칸·첫 경로 조각 묶음·추천 3개가 있고 추천을 누르면 정상 경로가 골라진다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    const wrapper = await mountTab({ apis: many })
    expect(wrapper.findAll('[data-api-group]').map((g) => g.text())).toEqual([
      'studies',
      'auth',
      'members',
    ])
    const rec = wrapper.findAll('[data-recommended]')
    expect(rec.map((b) => b.attributes('data-recommended'))).toEqual([
      'GET /api/studies',
      'GET /api/members/me',
      'POST /api/auth/login',
    ])
    await rec[0].trigger('click')
    expect(checkbox(wrapper, 'GET /api/studies').element.checked).toBe(true)

    await wrapper.get('[data-role="api-search"]').setValue('login')
    expect(wrapper.findAll('[data-api-row]')).toHaveLength(1)
    await wrapper.get('[data-role="api-search"]').setValue('없는것')
    expect(wrapper.get('[data-message="no-api-match"]').text()).toContain('없는것')
  })
})
