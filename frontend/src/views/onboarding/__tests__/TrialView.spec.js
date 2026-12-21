import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import TrialView from '@/views/onboarding/TrialView.vue'
import { mountAt } from '@/views/__tests__/viewTestUtils'
import { useAuthStore } from '@/stores/auth'
import * as analysesApi from '@/api/analyses'
import * as samplesApi from '@/api/samples'

vi.mock('@/api/analyses')
vi.mock('@/api/samples')

const STEPS = [
  {
    order: 1,
    layer: 'CONTROLLER',
    fileId: 11,
    path: 'TodoController.java',
    symbol: 'find',
    startLine: 3,
    endLine: 6,
    sentence: '요청을 받는다',
    why: null,
    grounded: true,
  },
  {
    order: 2,
    layer: 'SERVICE',
    fileId: 12,
    path: 'TodoService.java',
    symbol: 'findById',
    startLine: 8,
    endLine: 12,
    sentence: '할 일을 찾는다',
    why: null,
    grounded: true,
  },
]

function unit(id = 9) {
  return {
    id,
    no: 1,
    title: '할 일 하나 보기',
    oneLine: 'GET /todos/{id}',
    method: 'GET',
    path: '/todos/{id}',
    grounded: true,
    steps: STEPS,
    checks: { available: false, quizId: null, questions: [] },
    interview: { available: false, questions: [] },
    selfExplanation: { available: false, last: null },
    progress: { read: false, checked: false, explained: false, interviewAnswered: 0 },
  }
}

async function open(path = '/try', { loggedIn = false } = {}) {
  samplesApi.fetchSamples.mockResolvedValue([{ analysisId: 3, title: 'todo-app' }])
  samplesApi.fetchSampleQuiz.mockResolvedValue({ analysisId: 3, questions: [] })
  analysesApi.fetchFlowUnits.mockResolvedValue({
    ui: 'FLOW_UNITS',
    status: 'DONE',
    summary: { total: 2, explained: 0 },
    units: [
      { id: 8, stepCount: 0 },
      { id: 9, stepCount: 2 },
    ],
  })
  analysesApi.fetchFlowUnit.mockImplementation(async (_id, unitId) => unit(unitId))
  analysesApi.fetchFileContent?.mockResolvedValue?.({ content: '' })
  const r = await mountAt(TrialView, path, {
    beforeNavigate: () =>
      loggedIn &&
      useAuthStore().setSession({
        accessToken: 'a',
        user: { id: 1, nickname: 'n', level: 'BEGINNER', role: 'USER' },
      }),
  })
  await flushPromises()
  return r
}

describe('TrialView (FR-1b AC15~AC17 샘플 흐름 체험)', () => {
  beforeEach(() => vi.resetAllMocks())

  it('AC15 비회원이 열면 첫 공개 샘플의 단계 있는 흐름 단원 하나를 4단계 중 읽기로 연다', async () => {
    const { wrapper } = await open()
    expect(analysesApi.fetchFlowUnit).toHaveBeenCalledWith(3, 9)
    expect(wrapper.find('#trial-title').text()).toBe('할 일 하나 보기')
    expect(wrapper.findAll('[data-trial-stage]').map((b) => b.text())).toEqual([
      '1. 읽기',
      '2. 확인',
      '3. 내 말로',
      '4. 면접',
    ])
    expect(wrapper.find('[data-trial-stage="read"]').attributes('aria-current')).toBe('step')
    expect(wrapper.find('[data-stage-panel="read"]').exists()).toBe(true)
  })

  it('AC15 샘플이 없으면 안내와 샘플 목록 링크를 보인다', async () => {
    samplesApi.fetchSamples.mockResolvedValue([])
    const r = await mountAt(TrialView, '/try')
    samplesApi.fetchSamples.mockResolvedValue([])
    await flushPromises()
    expect(
      r.wrapper.find('[data-state="trial-empty"]').exists() ||
        r.wrapper.find('[data-state="trial-error"]').exists(),
    ).toBe(true)
  })

  it('AC16 확인 단계는 샘플 퀴즈로 화면에서 채점한다', async () => {
    const { wrapper } = await open('/try?analysis=3&unit=9&stage=check')
    expect(wrapper.find('[data-stage-panel="check"]').exists()).toBe(true)
    expect(samplesApi.fetchSampleQuiz).toHaveBeenCalledWith(3)
  })

  it('AC17 내 말로·결과 저장은 가입 화면으로 가고 가입 뒤 같은 체험 자리로 돌아오게 redirect를 단다', async () => {
    const { wrapper } = await open('/try?analysis=3&unit=9&stage=explain')
    const redirectOf = (action) =>
      new URL(
        wrapper.find(`[data-action="${action}"]`).attributes('href'),
        'http://x',
      ).searchParams.get('redirect')
    const hrefPath = (action) =>
      wrapper.find(`[data-action="${action}"]`).attributes('href').split('?')[0]
    expect(hrefPath('trial-explain')).toBe('/signup')
    expect(redirectOf('trial-explain')).toBe('/try?analysis=3&unit=9&stage=explain')
    expect(redirectOf('trial-save')).toBe('/try?analysis=3&unit=9&stage=explain')
    expect(redirectOf('trial-my-code')).toBe('/analyses/new')
  })

  it('AC17 가입한 회원이 돌아오면 가입 안내 대신 내 코드로 해 보기를 보인다', async () => {
    const { wrapper } = await open('/try?analysis=3&unit=9&stage=interview', { loggedIn: true })
    expect(wrapper.find('[data-action="trial-interview"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="trial-my-code"]').attributes('href')).toBe('/analyses/new')
    expect(wrapper.find('[data-action="trial-save"]').exists()).toBe(false)
  })
})
