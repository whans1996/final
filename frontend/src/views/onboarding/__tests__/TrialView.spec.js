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

async function open(
  path = '/try',
  { loggedIn = false, samples = [{ analysisId: 3, title: 'todo-app' }], keepMocks = false } = {},
) {
  if (!keepMocks) {
    samplesApi.fetchSamples.mockResolvedValue(samples)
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
    analysesApi.fetchAnalysisFile.mockResolvedValue({ content: '' })
  }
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
      '읽기',
      '확인',
      '내 말로',
      '면접',
    ])
    expect(wrapper.find('[data-trial-stage="read"]').attributes('aria-current')).toBe('step')
    expect(wrapper.find('[data-stage-panel="read"]').exists()).toBe(true)
  })

  it('AC15 샘플이 없으면 안내와 샘플 목록 링크를 보인다', async () => {
    const { wrapper } = await open('/try', { samples: [] })
    expect(wrapper.find('[data-state="trial-empty"]').exists()).toBe(true)
    expect(wrapper.find('[data-state="trial-empty"] a').attributes('href')).toBe('/samples')
    expect(analysesApi.fetchFlowUnits).not.toHaveBeenCalled()
  })

  it('AC15 불러오지 못하면 문구와 다시 시도를 보이고, 다시 시도하면 불러온다', async () => {
    const { wrapper } = await open('/try')
    expect(wrapper.find('[data-state="trial-error"]').exists()).toBe(false)
    analysesApi.fetchFlowUnit.mockRejectedValueOnce(new Error('x'))
    const failed = await open('/try?analysis=3&unit=9', { keepMocks: true })
    expect(failed.wrapper.find('[data-state="trial-error"]').exists()).toBe(true)
    await failed.wrapper.find('[data-action="trial-retry"]').trigger('click')
    await flushPromises()
    expect(failed.wrapper.find('[data-stage-panel="read"]').exists()).toBe(true)
  })

  it('AC15 주소의 단원이 바뀌면 그 단원을 다시 불러오고, 단계만 바뀌면 다시 부르지 않는다', async () => {
    const { wrapper, router } = await open('/try?analysis=3&unit=9')
    expect(analysesApi.fetchFlowUnit).toHaveBeenCalledTimes(1)
    await wrapper.find('[data-trial-stage="check"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query.stage).toBe('check')
    expect(analysesApi.fetchFlowUnit).toHaveBeenCalledTimes(1)
    await router.push('/try?analysis=3&unit=8')
    await flushPromises()
    expect(analysesApi.fetchFlowUnit).toHaveBeenLastCalledWith(3, 8)
  })

  it('AC16 확인 단계는 샘플 퀴즈로 화면에서 채점한다', async () => {
    const { wrapper } = await open('/try?analysis=3&unit=9&stage=check')
    expect(wrapper.find('[data-stage-panel="check"]').exists()).toBe(true)
    expect(samplesApi.fetchSampleQuiz).toHaveBeenCalledWith(3, 9)
    // 비회원 방식(화면 채점, 서버에 제출하지 않음)으로 그린다
    const quiz = wrapper.findComponent({ name: 'SampleQuiz' })
    expect(quiz.props()).toMatchObject({ analysisId: 3, guest: true })
  })

  it('AC16 확인 단계를 떠났다 돌아와도 퀴즈를 새로 그리지 않아 고른 답·채점 결과가 남는다 (Codex 리뷰)', async () => {
    const { wrapper } = await open('/try?analysis=3&unit=9&stage=check')
    const quiz = wrapper.findComponent({ name: 'SampleQuiz' })
    for (const key of ['read', 'explain', 'check']) {
      await wrapper.find(`[data-trial-stage="${key}"]`).trigger('click')
      await flushPromises()
    }
    expect(wrapper.find('[data-stage-panel="check"] [data-trial-check]').isVisible()).toBe(true)
    // 같은 컴포넌트가 그대로 있다 (다시 마운트하면 문제를 다시 받고 답이 지워진다)
    expect(wrapper.findComponent({ name: 'SampleQuiz' }).vm.$.uid).toBe(quiz.vm.$.uid)
    expect(samplesApi.fetchSampleQuiz).toHaveBeenCalledTimes(1)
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
    // "내 코드로 해 보기"라서 가입하면 분석 요청으로 (UX-17 AC41)
    expect(redirectOf('trial-explain')).toBe('/analyses/new')
    expect(redirectOf('trial-save')).toBe('/try?analysis=3&unit=9&stage=explain')
    expect(redirectOf('trial-my-code')).toBe('/analyses/new')
  })

  it('TR-1 AC1 저장 버튼은 사실대로 "가입하고 이어 하기"라고 쓴다', async () => {
    const { wrapper } = await open('/try?analysis=3&unit=9&stage=explain')
    const save = wrapper.find('[data-action="trial-save"]')
    expect(save.text()).toContain('가입하고 이어 하기')
    expect(save.text()).not.toContain('결과 저장')
  })

  it('AC17 가입한 회원이 돌아오면 가입 안내 대신 내 코드로 해 보기를 보인다', async () => {
    const { wrapper } = await open('/try?analysis=3&unit=9&stage=interview', { loggedIn: true })
    expect(wrapper.find('[data-action="trial-interview"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="trial-my-code"]').attributes('href')).toBe('/analyses/new')
    expect(wrapper.find('[data-action="trial-save"]').exists()).toBe(false)
  })
})

describe('TrialView 샘플에서 할 수 있는 일 (화면 점검 5)', () => {
  beforeEach(() => vi.resetAllMocks())

  it.each(['explain', 'interview'])(
    '점검5 %s 단계는 비회원·회원 모두에게 샘플이 읽기·확인까지라고 알린다',
    async (stage) => {
      const guest = await open(`/try?analysis=3&unit=9&stage=${stage}`)
      const gate = guest.wrapper.get(`[data-trial-gate="${stage}"]`)
      expect(gate.get('h2').text()).toContain('내 코드로 해요')
      expect(gate.text()).toContain('샘플은 읽기와 확인까지')
      expect(gate.get('a').text()).toBe('가입하고 내 코드로 해 보기')

      const member = await open(`/try?analysis=3&unit=9&stage=${stage}`, { loggedIn: true })
      const mine = member.wrapper.get(`[data-trial-gate="${stage}"]`)
      expect(mine.text()).toContain('샘플은 읽기와 확인까지')
      expect(mine.get('a').text()).toBe('내 코드로 해 보기')
    },
  )
})
