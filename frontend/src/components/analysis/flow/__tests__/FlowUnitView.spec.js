// UX-8 AC29~AC34 흐름 하나 4단계 (spec docs/specs/UX-8-interview-flow-units.md 2.7절). API는 3절 계약대로 mock.
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import FlowUnitView from '../FlowUnitView.vue'
import * as analysesApi from '@/api/analyses'
import * as quizzesApi from '@/api/quizzes'
import * as interviewsApi from '@/api/interviews'
import { flowUnit, guestFlowUnit } from './fixtures'
import { setMotionPreference } from '@/composables/useReducedMotion'
import { question as interviewQuestion } from '@/components/interview/__tests__/fixtures'

import VoiceAnswerRecorder from '@/components/interview/voice/VoiceAnswerRecorder.vue'

vi.mock('@/api/analyses')
vi.mock('@/api/quizzes')
vi.mock('@/api/interviews')

const Blank = { template: '<div />' }

async function mountUnit(props = {}, options = {}) {
  setActivePinia(createPinia())
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/analyses/:id', name: 'analysis-detail', component: Blank },
      { path: '/projects/:id/interview', name: 'project-interview', component: Blank },
      { path: '/concepts/:id', name: 'concept-detail', component: Blank },
      { path: '/:p(.*)*', component: Blank },
    ],
  })
  await router.push('/analyses/42')
  await router.isReady()
  const wrapper = mount(FlowUnitView, {
    props: { analysisId: 42, unitId: 42, loggedIn: true, projectId: 7, ...props },
    global: { plugins: [router] },
    ...options,
  })
  await flushPromises()
  return wrapper
}

/** navigate 이벤트를 stage·step prop으로 돌려 주는 부모 흉내 */
async function follow(wrapper) {
  const events = wrapper.emitted('navigate') ?? []
  const last = events.at(-1)?.[0]
  if (last) await wrapper.setProps({ stage: last.stage, step: last.step ?? null })
  await flushPromises()
  return last
}

beforeEach(() => {
  vi.resetAllMocks()
  sessionStorage.clear()
  localStorage.clear()
  analysesApi.fetchFlowUnit.mockResolvedValue(flowUnit())
  analysesApi.fetchAnalysisFile.mockResolvedValue({ id: 310, content: 'a\nb\nc\nd' })
  analysesApi.markFlowUnitRead.mockResolvedValue({ read: true })
  interviewsApi.fetchInterview.mockResolvedValue({ status: 'DONE', questions: [] })
})

afterEach(() => {
  vi.useRealTimers()
})

describe('FlowUnitView 진행 표시 (UX-8 AC28)', () => {
  it('AC28 위에 읽기 → 확인 → 내 말로 → 면접, 지금 단계 aria-current, 끝난 단계는 (끝남)', async () => {
    const wrapper = await mountUnit()

    const steps = wrapper.findAll('[data-flow-stage]')
    expect(steps.map((s) => s.text().replace(/\s+/g, ' '))).toEqual([
      '읽기 (끝남)',
      '확인',
      '내 말로',
      '면접',
    ])
    expect(
      wrapper.get('[data-flow-stage][aria-current="step"]').attributes('data-flow-stage'),
    ).toBe('check')
    // 지금 단계 내용 하나만
    expect(wrapper.findAll('[data-stage-panel]')).toHaveLength(1)
    await steps[3].trigger('click')
    expect(wrapper.emitted('navigate').at(-1)[0]).toEqual({ stage: 'interview', step: null })
  })
})

describe('FlowUnitView 윗줄 (UX-18 AC7)', () => {
  it('UX18 AC7 나가기(X)·진행 길·몇 번째인지 한 줄이 있고, X는 배우기로 돌아간다', async () => {
    const wrapper = await mountUnit({ stage: 'read', step: 2 })
    const top = wrapper.get('[data-role="flow-top"]')
    expect(top.get('[data-role="step-count"]').text()).toBe('2 / 3')
    const bar = top.get('[role="progressbar"]')
    expect(bar.attributes('aria-valuetext')).toBe('읽기 2 / 3')
    const at2 = Number(bar.attributes('aria-valuenow'))
    await wrapper.setProps({ step: 3 })
    expect(Number(bar.attributes('aria-valuenow'))).toBeGreaterThan(at2)

    const close = top.get('[data-action="flow-back"]')
    expect(close.attributes('aria-label')).toBe('배우기로 돌아가기')
    await close.trigger('click')
    expect(wrapper.emitted('back')).toHaveLength(1)
  })
})

describe('FlowUnitView 읽기 (UX-8 AC29·AC34)', () => {
  it('AS-1 AC4 엔티티 단계는 흐름의 길에서 데이터 층을 짚고 테이블 이름을 보인다', async () => {
    const unit = flowUnit()
    unit.steps[0] = { ...unit.steps[0], layer: 'domain', table: { name: 'posts' } }
    analysesApi.fetchFlowUnit.mockResolvedValue(unit)
    const wrapper = await mountUnit({ stage: 'read' })

    expect(
      wrapper.get('[data-role="flow-rail"] [aria-current="step"]').attributes('data-layer'),
    ).toBe('db')
    expect(wrapper.get('[data-read-step] [data-role="entity-table"]').text()).toContain(
      '테이블 posts',
    )
  })

  it('AC29 단계를 하나씩: 흐름의 길·파일:줄 코드·문장·왜?(눌러 연다), 다음으로 넘기고 마지막에 "다 읽었어요"가 읽음을 남긴 뒤 확인으로 간다', async () => {
    const wrapper = await mountUnit({ stage: 'read' })

    const read = wrapper.get('[data-section="flow-read"]')
    // FR-1d AC52 → UX-17: 흐름의 길이 첫 단계(화면) 층을 지금으로 짚고, 안 연 왜?는 물음표로 말려 있다
    const now = wrapper.get('[data-role="flow-rail"] [aria-current="step"]')
    expect(now.attributes('data-layer')).toBe('fe')
    expect(now.attributes('data-puzzled')).toBe('true')
    expect(read.get('[data-read-step]').attributes('data-read-step')).toBe('1')
    expect(read.get('[data-field="sentence"]').text()).toContain('addTodo()')
    expect(read.find('[data-field="why"]').exists()).toBe(false)
    await read.get('[data-action="open-why"]').trigger('click')
    expect(
      wrapper.get('[data-role="flow-rail"] [aria-current="step"]').attributes('data-puzzled'),
    ).toBeUndefined()
    // FR-1d AC45: 왜? 줄 끝에 "AI 설명" 표시가 붙는다
    expect(read.get('[data-field="why"]').text()).toContain(
      '왜? 화면에서 받은 입력을 서버로 넘기는 시작점이에요.',
    )
    expect(read.get('[data-action="step-file"]').text()).toBe('TodoView.vue:2–3')
    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledWith(42, 310)
    expect(read.find('[data-role="step-code"]').exists()).toBe(true)

    await read.get('[data-action="read-next"]').trigger('click')
    expect(await follow(wrapper)).toEqual({ stage: 'read', step: 2, replace: true })
    expect(wrapper.get('[data-read-step]').attributes('data-read-step')).toBe('2')
    await wrapper.get('[data-action="read-next"]').trigger('click')
    await follow(wrapper)

    await wrapper.get('[data-action="read-done"]').trigger('click')
    await flushPromises()
    expect(analysesApi.markFlowUnitRead).toHaveBeenCalledWith(42, 42)
    expect(wrapper.emitted('changed')).toBeTruthy()
    expect(wrapper.emitted('navigate').at(-1)[0]).toEqual({ stage: 'check', step: null })
  })

  it('AC39 흐름을 열어도 근거 줄로 페이지를 끌어내리지 않는다 (scrollIntoView 없음, 코드 상자 안만)', async () => {
    const scrollIntoView = vi.fn()
    Element.prototype.scrollIntoView = scrollIntoView
    try {
      const wrapper = await mountUnit({ stage: 'read' })
      await flushPromises()
      expect(wrapper.find('[data-role="step-code"] [data-line="2"]').exists()).toBe(true)
      await wrapper.get('[data-action="read-next"]').trigger('click')
      await follow(wrapper)
      expect(scrollIntoView).not.toHaveBeenCalled()
    } finally {
      delete Element.prototype.scrollIntoView
    }
  })

  it('AC29 한 단계의 파일을 못 받아도 이미 받은 파일 단계로 돌아가면 오류 문구 없이 코드가 보인다', async () => {
    analysesApi.fetchAnalysisFile.mockImplementation((_, fileId) =>
      fileId === 101
        ? Promise.reject(new Error('down'))
        : Promise.resolve({ id: fileId, content: 'a\nb\nc\nd' }),
    )
    const wrapper = await mountUnit({ stage: 'read' })
    await wrapper.setProps({ step: 2 })
    await flushPromises()
    expect(wrapper.find('[data-section="flow-read"] [role="alert"]').exists()).toBe(true)

    await wrapper.setProps({ step: 1 })
    await flushPromises()
    expect(wrapper.find('[data-section="flow-read"] [role="alert"]').exists()).toBe(false)
    expect(wrapper.find('[data-role="step-code"]').exists()).toBe(true)
  })

  it('AC34 근거가 약한 단계는 "추정" 배지, 이름이 비면 METHOD 경로를 이름 자리에', async () => {
    analysesApi.fetchFlowUnit.mockResolvedValue(flowUnit({ title: '', grounded: false }))
    const wrapper = await mountUnit({ stage: 'read', step: 3 })

    expect(wrapper.get('[data-field="flow-title"]').text()).toBe('POST /api/todos')
    expect(wrapper.get('header').find('[data-badge="guess"]').exists()).toBe(true)
    expect(wrapper.get('[data-read-step]').attributes('data-read-step')).toBe('3')
    expect(wrapper.get('[data-read-step]').find('[data-badge="guess"]').exists()).toBe(true)
  })
})

describe('FlowUnitView 따라가기 스텝퍼 (FR-1d AC42·AC45)', () => {
  it('AC42 지금 단계의 코드 줄과 흐름의 길 역이 같은 길 색(way)이고, ←/→ 키로 넘긴다', async () => {
    const wrapper = await mountUnit({ stage: 'read' }, { attachTo: document.body })

    const current = wrapper.get('[data-role="flow-rail"] [aria-current="step"]')
    expect(current.find('.bg-way').exists()).toBe(true)
    const line = wrapper.get('[data-role="step-code"] [data-highlighted="true"]')
    expect(line.classes()).toContain('shadow-[inset_4px_0_0_var(--vn-way)]')

    document.body.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowRight', bubbles: true }))
    expect(await follow(wrapper)).toEqual({ stage: 'read', step: 2, replace: true })
    expect(wrapper.get('[data-read-step]').attributes('data-read-step')).toBe('2')

    document.body.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowLeft', bubbles: true }))
    expect(await follow(wrapper)).toEqual({ stage: 'read', step: 1, replace: true })
    wrapper.unmount()
  })

  it('AC45 확인 문항은 "AI 설명"(문항 글)과 "코드에서 확인"(돌아갈 단계·예측 코드)을 함께 단다', async () => {
    const wrapper = await mountUnit({ stage: 'check' })
    const facts = wrapper.get('[data-field="check-facts"]')
    expect(facts.findAll('[data-fact]').map((f) => f.attributes('data-fact'))).toEqual([
      'ai',
      'code',
    ])
  })

  it('AC45 파일·줄 위치는 "코드에서 확인", AI가 쓴 단계 문장과 왜? 줄은 "AI 설명" (PR #592 Codex)', async () => {
    const wrapper = await mountUnit({ stage: 'read' })
    const read = wrapper.get('[data-section="flow-read"]')
    expect(read.get('[data-field="step-where"] [data-fact]').attributes('data-fact')).toBe('code')
    expect(read.get('[data-field="sentence-fact"]').attributes('data-fact')).toBe('ai')
    await read.get('[data-action="open-why"]').trigger('click')
    expect(read.get('[data-field="why"] [data-fact]').attributes('data-fact')).toBe('ai')
  })
})

describe('FlowUnitView 확인 (UX-8 AC30)', () => {
  const row = (questionId, correct, answerIndex = 0) => ({
    questionId,
    correct,
    selectedIndex: correct ? answerIndex : 1,
    answerIndex,
    choices: ['a', 'b'],
    explanation: `해설 ${questionId}`,
  })
  const gradeEach = (byId) =>
    quizzesApi.submitQuizAttempt.mockImplementation((_, [answer]) =>
      Promise.resolve({
        score: byId[answer.questionId] ? 1 : 0,
        total: 1,
        results: [row(answer.questionId, byId[answer.questionId])],
        reviewAdded: [],
      }),
    )

  it('UX18 AC14 답을 확인하면 그 자리에서 채점하고, 풀이가 올라온 뒤 다음 문항으로 간다', async () => {
    gradeEach({ 901: true, 903: false })
    const wrapper = await mountUnit({ stage: 'check' })
    const check = wrapper.get('[data-section="flow-check"]')
    expect(check.findAll('[data-question]')).toHaveLength(1)
    expect(check.get('[data-action="one-next"]').attributes('disabled')).toBeDefined()
    expect(wrapper.get('[data-role="step-count"]').text()).toBe('1 / 2')
    const way = () => Number(wrapper.get('[data-way="bar"]').attributes('aria-valuenow'))
    const before = way()

    await check.get('[data-choice="0"] input').setValue(true)
    await check.get('[data-action="one-next"]').trigger('click')
    await flushPromises()
    expect(quizzesApi.submitQuizAttempt).toHaveBeenLastCalledWith(
      77,
      [{ questionId: 901, selectedIndex: 0, confident: false }],
      { partial: true },
    )
    const right = check.get('[data-section="quiz-feedback"]')
    expect(right.attributes('data-correct')).toBe('true')
    expect(right.text()).toContain('맞았어요!')
    expect(right.get('[data-part="explanation"]').text()).toBe('해설 901')
    expect(way()).toBeGreaterThan(before)

    await check.get('[data-action="one-next"]').trigger('click')
    // 두 번째 문항은 PREDICT_NEXT (코드 칸, AC35)
    expect(check.find('[data-section="quiz-feedback"]').exists()).toBe(false)
    expect(check.find('[data-part="code"]').exists()).toBe(true)
    await check.get('[data-choice="1"] input').setValue(true)
    await check.get('[data-action="one-next"]').trigger('click')
    await flushPromises()
    const wrongSheet = check.get('[data-section="quiz-feedback"]')
    expect(wrongSheet.text()).toContain('다른 길이에요')
    expect(check.get('[data-choice="1"]').text()).toContain('내 답')
    expect(check.get('[data-choice="0"]').text()).toContain('정답')
    await wrongSheet.get('[data-action="go-step-3"]').trigger('click')
    expect(wrapper.emitted('navigate').at(-1)[0]).toEqual({ stage: 'read', step: 3 })
  })

  it('UX18 AC14 채점한 문항은 다시 열어도 채점된 채로 이어진다', async () => {
    gradeEach({ 901: true, 903: true })
    const wrapper = await mountUnit({ stage: 'check' })
    await wrapper.get('[data-choice="0"] input').setValue(true)
    await wrapper.get('[data-action="one-next"]').trigger('click')
    await flushPromises()
    wrapper.unmount()

    const again = await mountUnit({ stage: 'check' })
    expect(again.get('[data-section="quiz-feedback"]').attributes('data-correct')).toBe('true')
    expect(quizzesApi.submitQuizAttempt).toHaveBeenCalledTimes(1)
  })

  it('UX18 AC14 마지막 문항을 채점하면 결과를 열기 전에 나가도 진행을 다시 받는다', async () => {
    gradeEach({ 901: true, 903: true })
    const wrapper = await mountUnit({ stage: 'check' })
    const grade = async () => {
      await wrapper.get('[data-choice="0"] input').setValue(true)
      await wrapper.get('[data-action="one-next"]').trigger('click')
      await flushPromises()
    }
    await grade()
    const loaded = analysesApi.fetchFlowUnit.mock.calls.length
    await wrapper.get('[data-action="one-next"]').trigger('click')
    expect(analysesApi.fetchFlowUnit).toHaveBeenCalledTimes(loaded)
    await grade()

    expect(analysesApi.fetchFlowUnit).toHaveBeenCalledTimes(loaded + 1)
    expect(wrapper.find('[data-section="quiz-feedback"]').exists()).toBe(true)
    wrapper.unmount()

    // 다 맞힌 흐름을 다시 풀면 채점이 끝난 초안이 아니라 첫 문항부터 푼다
    const unit = flowUnit()
    unit.checks.questions = unit.checks.questions.map((q) => ({ ...q, lastResult: 'CORRECT' }))
    analysesApi.fetchFlowUnit.mockResolvedValue(unit)
    const again = await mountUnit({ stage: 'check' })
    await again.get('[data-action="check-again"]').trigger('click')
    expect(again.find('[data-section="quiz-feedback"]').exists()).toBe(false)
    expect(again.get('[data-role="step-count"]').text()).toBe('1 / 2')
  })

  it('AC30 다 풀면 틀린 문항을 "N단계 다시 보기"로 그 단계 읽기에 잇는다', async () => {
    gradeEach({ 901: true, 903: false })
    const wrapper = await mountUnit({ stage: 'check' })
    for (const choice of [0, 1]) {
      await wrapper.get(`[data-choice="${choice}"] input`).setValue(true)
      await wrapper.get('[data-action="one-next"]').trigger('click')
      await flushPromises()
      await wrapper.get('[data-action="one-next"]').trigger('click')
    }
    expect(wrapper.get('[data-message="one-score"]').text()).toBe('2문항 중 1문항 맞혔어요')
    const wrong = wrapper.get('[data-role="check-wrong"]')
    expect(wrong.text()).toContain('2번을 틀렸어요.')
    await wrong.get('[data-action="go-step-3"]').trigger('click')
    expect(wrapper.emitted('navigate').at(-1)[0]).toEqual({ stage: 'read', step: 3 })
    expect(wrapper.find('[data-action="check-next"]').exists()).toBe(false)
  })

  it('UX18 AC15 다 맞히면 파일을 지나가는 순서로 눌러 길을 잇고, 결과는 서버에 보내지 않는다', async () => {
    const steps = [
      ['web/TodoView.vue', 'addTodo'],
      ['api/TodoController.java', 'create'],
      ['service/TodoService.java', 'create'],
    ].map(([path, symbol], i) => ({ ...flowUnit().steps[0], order: i + 1, path, symbol }))
    analysesApi.fetchFlowUnit.mockResolvedValue(flowUnit({ steps }))
    gradeEach({ 901: true, 903: true })
    const wrapper = await mountUnit({ stage: 'check' })
    for (let i = 0; i < 2; i++) {
      await wrapper.get('[data-choice="0"] input').setValue(true)
      await wrapper.get('[data-action="one-next"]').trigger('click')
      await flushPromises()
      await wrapper.get('[data-action="one-next"]').trigger('click')
    }
    const sent = quizzesApi.submitQuizAttempt.mock.calls.length
    await wrapper.get('[data-action="check-order"]').trigger('click')
    const game = wrapper.get('[data-section="flow-order"]')
    const press = (name) =>
      game
        .findAll('[data-order-card]')
        .find((c) => c.text() === name)
        .trigger('click')

    await press('TodoController.java')
    await press('TodoView.vue')
    expect(game.get('[data-action="order-check"]').attributes('disabled')).toBeDefined()
    await press('TodoService.java')
    await game.get('[data-action="order-check"]').trigger('click')
    expect(game.get('[data-section="order-result"]').text()).toContain('2칸이 바뀌었어요')

    await game.get('[data-action="order-retry"]').trigger('click')
    for (const name of ['TodoView.vue', 'TodoController.java', 'TodoService.java'])
      await press(name)
    await game.get('[data-action="order-check"]').trigger('click')
    expect(game.get('[data-section="order-result"]').text()).toContain('길이 이어졌어요!')
    expect(quizzesApi.submitQuizAttempt).toHaveBeenCalledTimes(sent)
    await game.get('[data-action="check-next"]').trigger('click')
    expect(wrapper.emitted('navigate').at(-1)[0]).toEqual({ stage: 'explain', step: null })
  })

  it('AC30 모두 맞으면 내 말로 단계로 가는 버튼', async () => {
    quizzesApi.submitQuizAttempt.mockResolvedValue({
      score: 2,
      total: 2,
      results: [
        { questionId: 901, correct: true, selectedIndex: 0, answerIndex: 0, choices: [] },
        { questionId: 903, correct: true, selectedIndex: 0, answerIndex: 0, choices: [] },
      ],
    })
    const wrapper = await mountUnit({ stage: 'check' })
    for (let i = 0; i < 2; i++) {
      await wrapper.get('[data-choice="0"] input').setValue(true)
      await wrapper.get('[data-action="one-next"]').trigger('click')
      await flushPromises()
      await wrapper.get('[data-action="one-next"]').trigger('click')
    }

    await wrapper.get('[data-action="check-next"]').trigger('click')
    expect(wrapper.emitted('navigate').at(-1)[0]).toEqual({ stage: 'explain', step: null })
  })

  it('AC30 문항이 0개면 "확인 문제 없음"과 바로 다음', async () => {
    analysesApi.fetchFlowUnit.mockResolvedValue(
      flowUnit({ checks: { available: true, quizId: null, questions: [] } }),
    )
    const wrapper = await mountUnit({ stage: 'check' })

    expect(wrapper.get('[data-message="no-checks"]').text()).toBe('확인 문제 없음')
    await wrapper.get('[data-action="check-next"]').trigger('click')
    expect(wrapper.emitted('navigate').at(-1)[0].stage).toBe('explain')
  })
})

describe('FlowUnitView 선택 단원 만드는 중 (FR-1d AC46)', () => {
  it('AC46 만드는 중(PENDING)인 선택 단원은 "만드는 중"을 보이고 2초마다 다시 받아 끝나면 4단계를 연다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    const pending = {
      ...flowUnit({ id: 77, source: 'CUSTOM', method: 'CUSTOM', path: 'src/A.java' }),
      status: 'PENDING',
      steps: [],
    }
    analysesApi.fetchFlowUnit.mockResolvedValueOnce(pending).mockResolvedValue({
      ...flowUnit({ id: 77, source: 'CUSTOM', method: 'CUSTOM', path: 'src/A.java' }),
      status: 'DONE',
    })
    const wrapper = await mountUnit({ unitId: 77 })

    expect(wrapper.get('[data-state="custom-pending"]').text()).toContain('만드는 중')
    expect(wrapper.find('[data-section="flow-read"]').exists()).toBe(false)
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()

    expect(analysesApi.fetchFlowUnit).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-state="custom-pending"]').exists()).toBe(false)
    expect(wrapper.get('[data-field="flow-route"]').text()).toBe('src/A.java')
    expect(wrapper.find('[data-role="flow-stage-steps"], nav, ol').exists()).toBe(true)
  })

  it('UX-17 AC39 만드는 중에 조회가 계속 실패하면 "만드는 중"에 머물지 않고 까닭과 다시 확인 버튼을 보인다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    const pending = { ...flowUnit({ id: 77 }), status: 'PENDING', steps: [] }
    analysesApi.fetchFlowUnit
      .mockResolvedValueOnce(pending)
      .mockRejectedValue({ response: { status: 500, data: { message: '서버 오류' } } })
    const wrapper = await mountUnit({ unitId: 77 })
    await vi.advanceTimersByTimeAsync(2000 * 4)
    expect(wrapper.find('[data-state="custom-pending"]').exists()).toBe(true)
    await vi.advanceTimersByTimeAsync(2000 * 3)
    await flushPromises()

    const calls = analysesApi.fetchFlowUnit.mock.calls.length
    expect(wrapper.find('[data-state="custom-pending"]').exists()).toBe(false)
    expect(wrapper.get('[role="alert"]').text()).toContain('서버 오류')
    await vi.advanceTimersByTimeAsync(10000)
    expect(analysesApi.fetchFlowUnit).toHaveBeenCalledTimes(calls)

    // 다시 확인하면 만드는 중을 이어 지켜본다
    analysesApi.fetchFlowUnit
      .mockResolvedValueOnce(pending)
      .mockResolvedValue({ ...flowUnit({ id: 77 }), status: 'DONE' })
    await wrapper.get('[data-action="flow-retry"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-state="custom-pending"]').exists()).toBe(true)
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()
    expect(wrapper.find('[data-stage-panel]').exists()).toBe(true)
  })

  it('UX-17 AC39 만드는 중에 분석이 지워지면(404) 바로 멈추고 찾을 수 없다고 알린다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchFlowUnit
      .mockResolvedValueOnce({ ...flowUnit({ id: 77 }), status: 'PENDING', steps: [] })
      .mockRejectedValue({ response: { status: 404, data: { code: 'ANALYSIS_404' } } })
    const wrapper = await mountUnit({ unitId: 77 })
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()
    expect(wrapper.find('[data-message="flow-not-found"]').exists()).toBe(true)
    await vi.advanceTimersByTimeAsync(10000)
    expect(analysesApi.fetchFlowUnit).toHaveBeenCalledTimes(2)
  })

  it('AC46 만들기에 실패한(FAILED) 선택 단원은 실패 문구를 보인다', async () => {
    analysesApi.fetchFlowUnit.mockResolvedValue({ ...flowUnit({ id: 77 }), status: 'FAILED' })
    const wrapper = await mountUnit({ unitId: 77 })
    expect(wrapper.get('[data-state="custom-failed"]').text()).toContain('만들지 못했어요')
  })
})

describe('FlowUnitView 확인 근거 (FR-1d AC44)', () => {
  it('AC44 돌아갈 단계(근거 줄)가 없는 AI 확인 문항은 보이지 않는다', async () => {
    const unit = flowUnit()
    analysesApi.fetchFlowUnit.mockResolvedValue({
      ...unit,
      checks: {
        ...unit.checks,
        questions: [
          ...unit.checks.questions,
          { ...unit.checks.questions[0], id: 904, question: '근거 없는 문항', stepOrder: null },
        ],
      },
    })
    const wrapper = await mountUnit({ stage: 'check' })
    const solver = wrapper.getComponent({ name: 'QuizOneByOne' })
    expect(solver.props('quiz').questions.map((q) => q.id)).toEqual([901, 903])
  })
})

/** 끝난 첨삭 하나 (UX-8 AC31·FR-1d AC51) */
const doneItem = (passed) => ({
  id: 931,
  flowUnitId: 42,
  status: 'DONE',
  text: '할 일 추가 요청은 컨트롤러가 @Valid로 검사한 다음 서비스가 사용자 id를 붙여 저장해요.',
  passed,
  result: {
    items: [
      {
        verdict: 'CORRECT',
        quote: '서비스가 사용자 id를 붙여 저장해요',
        comment: '맞아요.',
        stepOrder: 2,
        startLine: 1,
        endLine: 2,
      },
      {
        verdict: 'MISSING',
        quote: null,
        comment: '응답이 빠졌어요.',
        stepOrder: 3,
        startLine: 1,
        endLine: 1,
      },
    ],
    feedback: '응답까지 말하면 더 단단해요.',
  },
  errorCode: null,
})

describe('FlowUnitView 내 말로 (UX-8 AC31)', () => {
  it('AC31 도움 한 줄 아래 쓰고 제출 → PENDING → 통과면 "설명할 수 있음"과 면접 단계 버튼', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchFlowSelfExplanations
      .mockResolvedValueOnce({ items: [] })
      .mockResolvedValueOnce({
        items: [{ id: 931, status: 'PENDING', text: 'x', passed: null, result: null }],
      })
      .mockResolvedValue({ items: [doneItem(true)] })
    analysesApi.requestFlowSelfExplanation.mockResolvedValue({ id: 931, status: 'PENDING' })
    const wrapper = await mountUnit({ stage: 'explain' })

    const form = wrapper.get('[data-form="flow-explain"]')
    expect(form.get('label').text()).toBe(
      '요청이 들어와서 돌아갈 때까지, 내 말로 쓰거나 말해 보세요',
    )
    await form.get('textarea').setValue(doneItem(true).text)
    await form.trigger('submit')
    await flushPromises()

    expect(analysesApi.requestFlowSelfExplanation).toHaveBeenCalledWith(42, 42, doneItem(true).text)
    expect(wrapper.get('[data-state="pending"]').text()).toBe('첨삭하는 중이에요…')
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()

    const result = wrapper.get('[data-section="flow-explain-result"]')
    expect(result.get('[data-badge="explained"]').text()).toBe('설명할 수 있음')
    // UX-17: 마침표까지 함께 표시해 다음 줄이 "."으로 시작하지 않는다
    expect(result.get('[data-mark="CORRECT"]').text()).toContain('저장해요.')
    // stepOrder는 "N단계", 누르면 그 단계 읽기. 빠진 점은 빠진 것 묶음에 든다 (UX-17 시안 S-Proof)
    const missing = result.get('[data-verdict="MISSING"]')
    expect(missing.text()).toContain('3단계')
    expect(missing.element.closest('[data-group]').querySelector('h3').textContent).toMatch(/빠/)
    await result.get('[data-verdict="CORRECT"] button').trigger('click')
    expect(wrapper.emitted('navigate').at(-1)[0]).toEqual({ stage: 'read', step: 2 })
    await wrapper.get('[data-action="explain-next"]').trigger('click')
    expect(wrapper.emitted('navigate').at(-1)[0].stage).toBe('interview')
  })

  it('AC31 주소에 단계 없이 열어 첨삭이 통과해 진행이 INTERVIEW로 바뀌어도 결과 화면에 머문다 (Codex P1)', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchFlowUnit
      .mockResolvedValueOnce(flowUnit({ nextStage: 'EXPLAIN' }))
      .mockResolvedValue(flowUnit({ nextStage: 'INTERVIEW' }))
    analysesApi.fetchFlowSelfExplanations
      .mockResolvedValueOnce({ items: [] })
      .mockResolvedValue({ items: [doneItem(true)] })
    analysesApi.requestFlowSelfExplanation.mockResolvedValue({ id: 931, status: 'PENDING' })
    const wrapper = await mountUnit()
    expect(wrapper.get('[aria-current="step"]').attributes('data-flow-stage')).toBe('explain')

    const form = wrapper.get('[data-form="flow-explain"]')
    await form.get('textarea').setValue(doneItem(true).text)
    await form.trigger('submit')
    await flushPromises()
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()

    expect(analysesApi.fetchFlowUnit.mock.calls.length).toBeGreaterThan(1)
    expect(wrapper.get('[aria-current="step"]').attributes('data-flow-stage')).toBe('explain')
    expect(wrapper.get('[data-badge="explained"]').text()).toBe('설명할 수 있음')
  })

  it('AC31 쓰던 글은 읽기 단계로 코드를 보러 갔다 와도 남고, 제출하면 지운다 (Codex P2)', async () => {
    analysesApi.fetchFlowSelfExplanations.mockResolvedValue({ items: [] })
    analysesApi.requestFlowSelfExplanation.mockResolvedValue({ id: 931, status: 'PENDING' })
    const wrapper = await mountUnit({ stage: 'explain' })
    const draft = '요청이 컨트롤러로 들어와 서비스가 검사하고 매퍼로 저장한 뒤 응답을 돌려준다.'
    await wrapper.get('[data-form="flow-explain"] textarea').setValue(draft)

    await wrapper.setProps({ stage: 'read' })
    await flushPromises()
    await wrapper.setProps({ stage: 'explain' })
    await flushPromises()
    const textarea = wrapper.get('[data-form="flow-explain"] textarea')
    expect(textarea.element.value).toBe(draft)

    await wrapper.get('[data-form="flow-explain"]').trigger('submit')
    await flushPromises()
    expect(Object.keys(sessionStorage).some((k) => k.startsWith('vibenote.flowExplain.'))).toBe(
      false,
    )
  })

  it('UX-17 AC32 말로 설명하면 받아쓴 글을 쓰던 글 아래에 붙이고 보내지 않으며, 틀린 코드 이름을 눌러 고친다', async () => {
    analysesApi.fetchFlowSelfExplanations.mockResolvedValue({ items: [] })
    interviewsApi.transcribeFlowExplanation.mockResolvedValue({ text: '투두 뷰가 보내요' })
    const wrapper = await mountUnit({ stage: 'explain' })
    const textarea = wrapper.get('[data-form="flow-explain"] textarea')
    await textarea.setValue('먼저 쓴 글')
    const recorder = wrapper.getComponent(VoiceAnswerRecorder)
    expect(recorder.props('label')).toBe('말로 설명하기')

    const blob = new Blob(['소리'])
    const said = await recorder.props('transcribe')(blob, 4)
    recorder.vm.$emit('transcribed', said)
    await flushPromises()

    expect(interviewsApi.transcribeFlowExplanation).toHaveBeenCalledWith(
      wrapper.props('analysisId'),
      wrapper.props('unitId'),
      blob,
      4,
    )
    expect(textarea.element.value).toBe('먼저 쓴 글\n투두 뷰가 보내요')
    expect(wrapper.get('[data-message="transcript"]').text()).toContain('고친 뒤')
    expect(analysesApi.requestFlowSelfExplanation).not.toHaveBeenCalled()

    textarea.element.setSelectionRange(7, 11)
    await wrapper.get('[data-code-name="TodoView"]').trigger('click')
    expect(textarea.element.value).toBe('먼저 쓴 글\nTodoView가 보내요')
  })

  it('UX-17 AC39 보내자마자 화면을 떠나도 보낸 글을 초안에서 지우고, 기다리는 사이 고친 글은 남긴다', async () => {
    analysesApi.fetchFlowSelfExplanations.mockResolvedValue({ items: [] })
    let answer
    analysesApi.requestFlowSelfExplanation.mockImplementation(
      () => new Promise((r) => (answer = r)),
    )
    const drafts = () => Object.keys(sessionStorage).filter((k) => k.includes('flowExplain'))
    const sendWith = async (wrapper, text) => {
      await wrapper.get('[data-form="flow-explain"] textarea').setValue(text)
      await wrapper.get('[data-form="flow-explain"]').trigger('submit')
      await flushPromises()
    }
    const first = await mountUnit({ stage: 'explain' })
    await sendWith(first, '가'.repeat(40))
    expect(drafts()).toHaveLength(1)
    first.unmount()
    answer({ id: 931, status: 'PENDING' })
    await flushPromises()
    expect(drafts()).toEqual([])

    const second = await mountUnit({ stage: 'explain' })
    await sendWith(second, '나'.repeat(40))
    await second.get('[data-form="flow-explain"] textarea').setValue('나'.repeat(45))
    answer({ id: 932, status: 'PENDING' })
    await flushPromises()
    expect(sessionStorage.getItem(drafts()[0])).toBe('나'.repeat(45))
  })

  it('UX-17 AC32 녹음 중에는 보내지 못하고, 보내지 못한 녹음만 남았으면 글로 쓴 설명은 보낼 수 있다', async () => {
    analysesApi.fetchFlowSelfExplanations.mockResolvedValue({ items: [] })
    const wrapper = await mountUnit({ stage: 'explain' })
    await wrapper.get('[data-form="flow-explain"] textarea').setValue('가'.repeat(40))
    const recorder = wrapper.getComponent(VoiceAnswerRecorder)
    const send = () => wrapper.get('[data-action="send-flow-explain"]').attributes('disabled')
    recorder.vm.$emit('busy', true)
    recorder.vm.$emit('working', true)
    await flushPromises()
    expect(send()).toBeDefined()

    recorder.vm.$emit('working', false) // 전송 실패: busy는 그대로 참이다
    await flushPromises()
    expect(send()).toBeUndefined()

    // 그 녹음은 단계를 옮기면 사라지므로 먼저 묻는다
    const router = wrapper.vm.$router
    const { path } = router.currentRoute.value
    router.push({ path, query: { stage: 'read' } })
    await flushPromises()
    expect(document.body.textContent).toContain('녹음이 사라져요')
    expect(router.currentRoute.value.query.stage).not.toBe('read')
  })

  it('AC31 첨삭을 기다리다 조회가 한 번 실패해도 다시 확인해 결과를 보인다 (Codex P2)', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchFlowSelfExplanations
      .mockResolvedValueOnce({ items: [] })
      .mockRejectedValueOnce(new Error('network'))
      .mockResolvedValue({ items: [doneItem(true)] })
    analysesApi.requestFlowSelfExplanation.mockResolvedValue({ id: 931, status: 'PENDING' })
    const wrapper = await mountUnit({ stage: 'explain' })
    const form = wrapper.get('[data-form="flow-explain"]')
    await form.get('textarea').setValue(doneItem(true).text)
    await form.trigger('submit')
    await flushPromises()
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()

    expect(wrapper.get('[data-badge="explained"]').text()).toBe('설명할 수 있음')
  })

  it('AC31 다시 연 화면에서 처리 중이던 첨삭이 통과해도 흐름 진행을 다시 받는다 (Codex P2)', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchFlowSelfExplanations
      .mockResolvedValueOnce({
        items: [{ id: 931, status: 'PENDING', text: 'x', passed: null, result: null }],
      })
      .mockResolvedValue({ items: [doneItem(true)] })
    const wrapper = await mountUnit({ stage: 'explain' })
    const before = analysesApi.fetchFlowUnit.mock.calls.length
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()

    expect(wrapper.get('[data-badge="explained"]').text()).toBe('설명할 수 있음')
    expect(analysesApi.fetchFlowUnit.mock.calls.length).toBe(before + 1)
    expect(wrapper.emitted('changed')).toBeTruthy()
  })

  it('AC31 첨삭 생성이 실패하면 보낸 글을 쓰는 칸에 되돌린다 (Codex P2)', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    const body = doneItem(true).text
    analysesApi.fetchFlowSelfExplanations.mockResolvedValueOnce({ items: [] }).mockResolvedValue({
      items: [{ id: 931, status: 'FAILED', text: body, passed: null, result: null }],
    })
    analysesApi.requestFlowSelfExplanation.mockResolvedValue({ id: 931, status: 'PENDING' })
    const wrapper = await mountUnit({ stage: 'explain' })
    const form = wrapper.get('[data-form="flow-explain"]')
    await form.get('textarea').setValue(body)
    await form.trigger('submit')
    await flushPromises()
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()

    expect(wrapper.get('[data-form="flow-explain"] textarea').element.value).toBe(body)
  })

  it('AC31 통과가 아니면 빠진 점·틀린 점과 "다시 써 보기"(지난 글을 채운 쓰는 칸)', async () => {
    analysesApi.fetchFlowSelfExplanations.mockResolvedValue({ items: [doneItem(false)] })
    const wrapper = await mountUnit({ stage: 'explain' })

    expect(wrapper.find('[data-badge="explained"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="explain-next"]').exists()).toBe(false)
    expect(wrapper.get('[data-field="tally"]').text()).toContain('빠진 것 1')
    await wrapper.get('[data-action="explain-rewrite"]').trigger('click')

    expect(wrapper.get('[data-field="flow-explain-text"]').element.value).toBe(doneItem(false).text)
  })
})

describe('FlowUnitView 흐름 완료 축하 (FR-1d AC51)', () => {
  afterEach(() => {
    setMotionPreference(null)
  })

  async function passOnce() {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchFlowSelfExplanations
      .mockResolvedValueOnce({ items: [] })
      .mockResolvedValue({ items: [doneItem(true)] })
    analysesApi.requestFlowSelfExplanation.mockResolvedValue({ id: 931, status: 'PENDING' })
    const wrapper = await mountUnit({ stage: 'explain' })
    const form = wrapper.get('[data-form="flow-explain"]')
    await form.get('textarea').setValue(doneItem(true).text)
    await form.trigger('submit')
    await flushPromises()
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()
    return wrapper
  }

  it('AC51 설명이 통과한 그때 축하(물음표가 길로 펴짐 + 글)를 한 번 보인다', async () => {
    const wrapper = await passOnce()
    const party = wrapper.get('[data-role="flow-celebration"]')
    expect(party.attributes('role')).toBe('status')
    expect(party.text()).toContain('이 흐름을 내 말로 설명할 수 있어요')
    expect(party.attributes('data-motion')).toBe('on')
  })

  it('AC51 모션 끄기면 움직임 없이 글로만 축하한다', async () => {
    setMotionPreference('off')
    const wrapper = await passOnce()
    const party = wrapper.get('[data-role="flow-celebration"]')
    expect(party.attributes('data-motion')).toBe('off')
    expect(party.text()).toContain('이 흐름을 내 말로 설명할 수 있어요')
  })

  it('AC51 이미 통과한 결과를 다시 열면 축하하지 않는다 (이때만)', async () => {
    analysesApi.fetchFlowSelfExplanations.mockResolvedValue({ items: [doneItem(true)] })
    const wrapper = await mountUnit({ stage: 'explain' })
    expect(wrapper.get('[data-badge="explained"]').exists()).toBe(true)
    expect(wrapper.find('[data-role="flow-celebration"]').exists()).toBe(false)
  })
})

describe('FlowUnitView 면접 (UX-8 AC32)', () => {
  it('AC32 그 흐름 면접 질문을 기존 면접 카드로 보이고 "모든 면접 질문 보기"는 프로젝트 면접 화면', async () => {
    interviewsApi.fetchInterview.mockResolvedValue({
      status: 'DONE',
      questions: [
        interviewQuestion({
          id: 5120,
          category: 'FLOW',
          question: '할 일을 추가할 때 요청이 어떤 층을 거치는지 설명해 주세요.',
          flowUnitId: 42,
        }),
      ],
    })
    const wrapper = await mountUnit({ stage: 'interview' })

    const section = wrapper.get('[data-section="flow-interview"]')
    expect(interviewsApi.fetchInterview).toHaveBeenCalledWith(42, expect.anything())
    expect(section.text()).toContain('할 일을 추가할 때 요청이 어떤 층을 거치는지 설명해 주세요.')
    expect(section.find('[data-flow-question]').exists()).toBe(false)
    expect(section.get('[data-action="all-interview"]').attributes('href')).toBe(
      '/projects/7/interview?analysisId=42',
    )
  })

  it('AC32 면접 카드에서 답이 끝나면 흐름을 다시 받아 진행을 맞추고 changed를 낸다 (처음 받은 답 목록으로는 내지 않음)', async () => {
    interviewsApi.fetchInterview.mockResolvedValue({
      status: 'DONE',
      questions: [interviewQuestion({ id: 5120, category: 'FLOW', flowUnitId: 42 })],
    })
    const wrapper = await mountUnit({ stage: 'interview' })
    const card = wrapper.getComponent({ name: 'InterviewQuestionCard' })
    const loads = analysesApi.fetchFlowUnit.mock.calls.length

    // 답 칸이 마운트 때 받은 답 목록으로 한 번 알린 것은 진행 변화가 아니다
    expect(wrapper.emitted('changed')).toBeFalsy()

    card.vm.$emit('answers-change', { pending: true, count: 9 })
    await flushPromises()
    expect(wrapper.emitted('changed')).toBeFalsy()
    card.vm.$emit('answers-change', { pending: false, count: 9 })
    await flushPromises()
    expect(wrapper.emitted('changed')).toHaveLength(1)
    expect(analysesApi.fetchFlowUnit.mock.calls.length).toBe(loads + 1)
  })

  it('AC32 분석 면접 질문에 아직 없으면 질문 글만 보이고 면접 화면에서 답하게 한다', async () => {
    const wrapper = await mountUnit({ stage: 'interview' })

    expect(wrapper.get('[data-flow-question="5120"]').text()).toContain(
      '면접 화면에서 답할 수 있어요.',
    )
  })
})

describe('FlowUnitView 길 완성 (UX-18 AC14)', () => {
  const PROGRESS = { read: true, checked: true, explained: true, interviewAnswered: 0 }
  beforeEach(() => {
    interviewsApi.fetchInterview.mockResolvedValue({
      status: 'DONE',
      questions: [interviewQuestion({ id: 5120, category: 'FLOW', flowUnitId: 42 })],
    })
  })
  const withProgress = (progress) => flowUnit({ progress: { ...PROGRESS, ...progress } })
  async function answer(wrapper) {
    const card = wrapper.getComponent({ name: 'InterviewQuestionCard' })
    card.vm.$emit('answers-change', { pending: true, count: 9 })
    card.vm.$emit('answers-change', { pending: false, count: 9 })
    await flushPromises()
  }

  it('UX18 AC14 면접 답의 피드백으로 네 단계가 다 끝나면 질문 카드 아래에 길 완성을 보이고 위쪽 길이 다 찬다', async () => {
    analysesApi.fetchFlowUnit.mockResolvedValue(withProgress({}))
    const wrapper = await mountUnit({ stage: 'interview' })
    expect(wrapper.find('[data-role="flow-complete"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="complete-review"]').exists()).toBe(false)

    analysesApi.fetchFlowUnit.mockResolvedValue(withProgress({ interviewAnswered: 1 }))
    await answer(wrapper)

    const block = wrapper.get('[data-role="flow-complete"]')
    expect(block.attributes('role')).toBe('status')
    expect(block.text()).toContain('이 흐름의 길을 끝까지 걸었어요!')
    expect(block.findAll('[data-done="true"]')).toHaveLength(4)
    // 피드백이 있는 질문 카드는 그대로 위에 남는다
    const card = wrapper.getComponent({ name: 'InterviewQuestionCard' }).element
    expect(
      card.compareDocumentPosition(block.element) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy()
    const bar = wrapper.get('[data-role="flow-top"] [data-way="bar"]')
    expect(bar.attributes('aria-valuenow')).toBe(bar.attributes('aria-valuemax'))
    // 움직이는 캐릭터는 큰 길 위 하나: 위쪽 길의 캐릭터는 내려온다
    expect(bar.findComponent({ name: 'WayBuddy' }).exists()).toBe(false)
    expect(wrapper.get('[data-action="complete-review"]').attributes('href')).toBe('/review')
    expect(wrapper.get('[data-action="complete-home"]').attributes('href')).toBe('/dashboard')
    expect(wrapper.get('[data-action="all-interview"]').attributes('data-variant')).toBe('ghost')
  })

  it('UX18 AC14 다른 단계가 남았으면 면접을 답해도 길 완성을 보이지 않는다', async () => {
    analysesApi.fetchFlowUnit.mockResolvedValue(withProgress({ checked: false }))
    const wrapper = await mountUnit({ stage: 'interview' })
    analysesApi.fetchFlowUnit.mockResolvedValue(
      withProgress({ checked: false, interviewAnswered: 1 }),
    )
    await answer(wrapper)
    expect(wrapper.find('[data-role="flow-complete"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="complete-review"]').exists()).toBe(false)
  })

  it('UX18 AC14 이미 다 끝낸 흐름은 열기만 하면 버튼만 두고, 새 답의 피드백이 오면 길 완성을 다시 보인다', async () => {
    analysesApi.fetchFlowUnit.mockResolvedValue(withProgress({ interviewAnswered: 1 }))
    const wrapper = await mountUnit({ stage: 'interview' })
    expect(wrapper.find('[data-role="flow-complete"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="complete-review"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="complete-home"]').exists()).toBe(true)

    // 피드백을 못 만든 답은 세지 않는다
    await answer(wrapper)
    expect(wrapper.find('[data-role="flow-complete"]').exists()).toBe(false)

    analysesApi.fetchFlowUnit.mockResolvedValue(withProgress({ interviewAnswered: 2 }))
    await answer(wrapper)
    expect(wrapper.findAll('[data-role="flow-complete"]')).toHaveLength(1)
  })
})

describe('FlowUnitView 비주인 (UX-8 AC33)', () => {
  it('AC33 비주인은 진행 표시가 읽기만이고, 다른 단계 주소로 오면 "분석 주인만 할 수 있어요"', async () => {
    analysesApi.fetchFlowUnit.mockResolvedValue(guestFlowUnit())
    const wrapper = await mountUnit({ loggedIn: false })

    expect(
      wrapper.findAll('[data-flow-stage]').map((s) => s.attributes('data-flow-stage')),
    ).toEqual(['read'])
    expect(wrapper.find('[data-section="flow-read"]').exists()).toBe(true)

    await wrapper.setProps({ stage: 'check' })
    expect(wrapper.get('[data-message="owner-only"]').text()).toBe('분석 주인만 할 수 있어요.')
  })

  it('AC33 비회원은 마지막 단계에 "다 읽었어요"가 없고 읽음을 남기지 않는다', async () => {
    analysesApi.fetchFlowUnit.mockResolvedValue(guestFlowUnit())
    const wrapper = await mountUnit({ loggedIn: false, stage: 'read', step: 3 })

    expect(wrapper.find('[data-action="read-done"]').exists()).toBe(false)
    expect(analysesApi.markFlowUnitRead).not.toHaveBeenCalled()
  })
})

describe('FlowUnitView 화면 점검 1·12·13', () => {
  const graded = (rows) => ({
    score: rows.filter((r) => r[1]).length,
    total: rows.length,
    results: rows.map(([questionId, correct]) => ({
      questionId,
      correct,
      selectedIndex: 0,
      answerIndex: correct ? 0 : 1,
      choices: [],
    })),
  })
  async function answer(wrapper) {
    await wrapper.get('[data-choice="0"] input').setValue(true)
    await wrapper.get('[data-action="one-next"]').trigger('click')
    await flushPromises()
  }
  const go = (wrapper) => wrapper.get('[data-action="one-next"]').trigger('click')

  it('점검13 틀린 뒤 다시 풀기를 누르면 지난 채점 표시를 비운다', async () => {
    quizzesApi.submitQuizAttempt.mockResolvedValue(
      graded([
        [901, true],
        [903, false],
      ]),
    )
    const wrapper = await mountUnit({ stage: 'check' })
    await answer(wrapper)
    await go(wrapper)
    await answer(wrapper)
    await go(wrapper)
    expect(wrapper.find('[data-role="check-wrong"]').exists()).toBe(true)
    await wrapper.get('[data-action="retry-wrong"]').trigger('click')
    expect(wrapper.find('[data-role="check-wrong"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="check-next"]').exists()).toBe(false)
  })

  it('점검13 모두 맞힌 뒤 처음부터 다시 풀면 다음으로 가는 버튼도 거둔다', async () => {
    quizzesApi.submitQuizAttempt.mockResolvedValue(
      graded([
        [901, true],
        [903, true],
      ]),
    )
    const wrapper = await mountUnit({ stage: 'check' })
    await answer(wrapper)
    await go(wrapper)
    await answer(wrapper)
    await go(wrapper)
    expect(wrapper.find('[data-action="check-next"]').exists()).toBe(true)
    await wrapper.get('[data-action="retry-all"]').trigger('click')
    expect(wrapper.find('[data-action="check-next"]').exists()).toBe(false)
  })

  it('점검1 푸는 사이 확인 문항이 바뀌어 QUIZ_400이면 흐름을 다시 받아 고른 답을 두고 이어 푼다', async () => {
    const unit = flowUnit()
    const last = unit.checks.questions.find((q) => q.id === 903)
    const changed = flowUnit({
      checks: { ...unit.checks, questions: [last, { ...last, id: 905 }] },
    })
    analysesApi.fetchFlowUnit.mockResolvedValueOnce(unit).mockResolvedValue(changed)
    quizzesApi.submitQuizAttempt
      .mockResolvedValueOnce(graded([[901, true]]))
      .mockRejectedValue(
        Object.assign(new Error('400'), { response: { status: 400, data: { code: 'QUIZ_400' } } }),
      )
    const wrapper = await mountUnit({ stage: 'check' })
    await answer(wrapper)
    await go(wrapper)
    await answer(wrapper)

    expect(analysesApi.fetchFlowUnit).toHaveBeenCalledTimes(2)
    expect(wrapper.get('[data-section="quiz-one"] [role="alert"]').text()).toContain(
      '고른 답은 그대로',
    )
    expect(wrapper.get('[data-message="one-progress"]').text()).toContain('1 / 2')
    expect(wrapper.get('[data-question="903"] [data-choice="0"] input').element.checked).toBe(true)
  })

  it('점검12 면접 질문을 못 받으면 다시 시도로 다시 받는다', async () => {
    interviewsApi.fetchInterview.mockRejectedValueOnce(new Error('network'))
    const wrapper = await mountUnit({ stage: 'interview' })
    await wrapper.get('[data-action="retry-flow-interview"]').trigger('click')
    await flushPromises()
    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-action="retry-flow-interview"]').exists()).toBe(false)
  })

  it('리뷰14 첨삭을 기다리다 5번 이어서 실패하면 멈추고 오류와 "다시 확인"을 보인다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchFlowSelfExplanations
      .mockResolvedValueOnce({ items: [] })
      .mockRejectedValue(new Error('network'))
    analysesApi.requestFlowSelfExplanation.mockResolvedValue({ id: 931, status: 'PENDING' })
    const wrapper = await mountUnit({ stage: 'explain' })
    await wrapper
      .get('[data-form="flow-explain"] textarea')
      .setValue('요청이 컨트롤러로 들어와 서비스가 검사하고 매퍼로 저장한 뒤 응답을 돌려준다.')
    await wrapper.get('[data-form="flow-explain"]').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[data-action="recheck"]').exists()).toBe(false)
    await vi.advanceTimersByTimeAsync(60_000)
    await flushPromises()

    expect(analysesApi.fetchFlowSelfExplanations).toHaveBeenCalledTimes(1 + 5)
    expect(wrapper.get('[data-section="flow-explain"] [role="alert"]').text()).not.toBe('')
    analysesApi.fetchFlowSelfExplanations.mockResolvedValue({ items: [doneItem(true)] })
    await wrapper.get('[data-action="recheck"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-action="recheck"]').exists()).toBe(false)
    expect(wrapper.find('[data-section="flow-explain-result"]').exists()).toBe(true)
  })
})
