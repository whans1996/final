import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import AnalysisFlowCard from '@/components/analysis/AnalysisFlowCard.vue'
import { flowMarkdown } from '@/utils/flowMarkdown'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'

vi.mock('@/api/analyses', () => ({
  fetchAnalysisFile: vi.fn(() =>
    Promise.resolve({
      id: 101,
      path: 'src/main/java/todo/TodoController.java',
      content: 'class A {}',
    }),
  ),
}))
const tokenize = vi.fn(() => Promise.resolve(null))
vi.mock('@/composables/useShiki', () => ({ useShiki: () => ({ tokenize }) }))

function flow(partial) {
  return {
    id: 7,
    method: 'POST',
    path: '/api/todos',
    status: 'DONE',
    errorCode: null,
    errorMessage: null,
    summary: '새 할 일을 등록하면 컨트롤러가 입력을 검사합니다.',
    steps: [
      {
        no: 1,
        layer: 'controller',
        fileId: 101,
        path: 'src/main/java/todo/TodoController.java',
        symbol: 'TodoController.create',
        title: '요청 받기',
        description: '@RequestBody로 본문을 받습니다.',
      },
      {
        no: 2,
        layer: null,
        fileId: null,
        path: 'src/Unknown.java',
        symbol: null,
        title: '알 수 없는 단계',
        description: '설명',
      },
    ],
    createdAt: '2026-12-09T10:00:00+09:00',
    ...partial,
  }
}

describe('AnalysisFlowCard (F-07)', () => {
  // 요약·단계 설명은 문단 컴포넌트가 수준 전환 store에서 고친 글을 찾는다 (WP-6 PR②)
  beforeEach(() => setActivePinia(createPinia()))

  it('AC15 DONE이면 요약과 단계(번호, 레이어, title, symbol, 설명)를 보여 준다', () => {
    const wrapper = mount(AnalysisFlowCard, { props: { flow: flow() } })

    expect(wrapper.find('[data-method]').text()).toBe('POST')
    expect(wrapper.text()).toContain('/api/todos')
    expect(wrapper.text()).toContain('완료')
    expect(wrapper.text()).toContain('새 할 일을 등록하면 컨트롤러가 입력을 검사합니다.')
    const steps = wrapper.findAll('[data-step]')
    expect(steps).toHaveLength(2)
    expect(steps[0].text()).toContain('1')
    expect(steps[0].text()).toContain('컨트롤러')
    expect(steps[0].text()).toContain('요청 받기')
    expect(steps[0].text()).toContain('TodoController.create')
    expect(steps[0].text()).toContain('@RequestBody로 본문을 받습니다.')
  })

  it('AC15 fileId가 있는 단계 경로를 누르면 파일을 고르고 없으면 링크가 아니다', async () => {
    const wrapper = mount(AnalysisFlowCard, { props: { flow: flow() } })

    const links = wrapper.findAll('[data-action="open-file"]')
    expect(links).toHaveLength(1)
    await links[0].trigger('click')

    expect(wrapper.emitted('select-file')).toEqual([[101, null]])
    expect(wrapper.findAll('[data-step]')[1].text()).toContain('src/Unknown.java')
  })

  it('이슈 468 남에게 가린 선별 밖 파일 단계는 경로 대신 "공개하지 않는 파일"이고 글은 보인다', () => {
    const hidden = flow().steps.map((s, i) =>
      i === 1 ? { ...s, path: null, symbol: null, fileId: null, layer: null } : s,
    )
    const wrapper = mount(AnalysisFlowCard, { props: { flow: flow({ steps: hidden }) } })

    const step = wrapper.findAll('[data-step]')[1]
    expect(step.find('[data-step-hidden]').text()).toBe('공개하지 않는 파일')
    expect(step.text()).toContain('알 수 없는 단계')
    expect(step.find('[data-action="open-file"]').exists()).toBe(false)
  })

  it('AC15 PENDING이면 생성 중 문구를 보여 준다', () => {
    const wrapper = mount(AnalysisFlowCard, {
      props: { flow: flow({ status: 'PENDING', summary: null, steps: null }) },
    })

    expect(wrapper.text()).toContain('생성 중')
    expect(wrapper.text()).toContain('실행 흐름을 만드는 중입니다…')
    expect(wrapper.find('[data-step]').exists()).toBe(false)
  })

  it('AC16 FAILED면 errorMessage와 다시 만들기를 보여 주고 누르면 retry를 보낸다', async () => {
    const wrapper = mount(AnalysisFlowCard, {
      props: {
        flow: flow({
          status: 'FAILED',
          errorCode: 'LLM_502',
          errorMessage: 'AI 응답 형식이 올바르지 않습니다.',
          summary: null,
          steps: null,
        }),
      },
    })

    expect(wrapper.text()).toContain('실패')
    expect(wrapper.text()).toContain('AI 응답 형식이 올바르지 않습니다.')
    await wrapper.find('[data-action="retry-flow"]').trigger('click')
    expect(wrapper.emitted('retry')).toHaveLength(1)
  })

  it('U-1a AC7 DONE 카드(남의 공개 분석 포함)에 "흐름 재생"을 누르면 단계 목록 자리에 재생이 열리고 "목록으로"로 돌아온다', async () => {
    const wrapper = mount(AnalysisFlowCard, {
      props: { flow: flow(), analysisId: 3, readonly: true },
    })

    await wrapper.get('[data-action="open-replay"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-replay]').exists()).toBe(true)
    expect(wrapper.find('[data-step]').exists()).toBe(false)
    expect(wrapper.find('[data-action="open-replay"]').exists()).toBe(false)

    await wrapper.get('[data-action="replay-close"]').trigger('click')
    expect(wrapper.find('[data-replay]').exists()).toBe(false)
    expect(wrapper.findAll('[data-step]')).toHaveLength(2)
  })

  it('U-1a AC13 재생을 열면 패널로, "목록으로"면 "흐름 재생" 버튼으로 포커스를 옮긴다', async () => {
    const wrapper = mount(AnalysisFlowCard, {
      props: { flow: flow(), analysisId: 3 },
      attachTo: document.body,
    })

    await wrapper.get('[data-action="open-replay"]').trigger('click')
    await flushPromises()
    expect(document.activeElement).toBe(wrapper.get('[data-replay]').element)

    await wrapper.get('[data-action="replay-close"]').trigger('click')
    await flushPromises()
    expect(document.activeElement).toBe(wrapper.get('[data-action="open-replay"]').element)
    wrapper.unmount()
  })

  it.each([
    ['PENDING', { status: 'PENDING', summary: null, steps: null }],
    ['FAILED', { status: 'FAILED', errorMessage: '실패', summary: null, steps: null }],
    ['steps 빈 배열', { steps: [] }],
  ])('U-1a AC7 %s 카드에는 "흐름 재생"이 없다', (_, partial) => {
    const wrapper = mount(AnalysisFlowCard, { props: { flow: flow(partial), analysisId: 3 } })
    expect(wrapper.find('[data-action="open-replay"]').exists()).toBe(false)
  })

  it('U-1a AC14 재생을 열기 전에는 Shiki를 부르지 않는다', async () => {
    tokenize.mockClear()
    const wrapper = mount(AnalysisFlowCard, { props: { flow: flow(), analysisId: 3 } })
    await flushPromises()
    expect(tokenize).not.toHaveBeenCalled()

    await wrapper.get('[data-action="open-replay"]').trigger('click')
    await flushPromises()
    expect(tokenize).toHaveBeenCalledWith('class A {}', 'java')
  })
})

describe('AnalysisFlowCard 시나리오 (WP-5 AC23·AC25)', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it.each([
    [undefined, '(정상)'],
    ['NORMAL', '(정상)'],
    ['FAILURE', '(실패 경로)'],
  ])('WP5_AC23 scenario %s 카드 머리에 %s를 붙인다', (scenario, label) => {
    const wrapper = mount(AnalysisFlowCard, { props: { flow: flow({ scenario }) } })

    expect(wrapper.find('header [data-scenario]').text()).toBe(label)
  })

  it('WP5_AC25 실패 경로 흐름이 DONE이고 단계가 없으면 못 찾았다는 안내와 요약을 보이고 재생 버튼은 없다', () => {
    const wrapper = mount(AnalysisFlowCard, {
      props: {
        flow: flow({
          scenario: 'FAILURE',
          steps: [],
          summary: '검증 실패 경로가 코드에 없습니다.',
        }),
        analysisId: 3,
      },
    })

    expect(wrapper.find('[data-message="no-failure-path"]').text()).toBe(
      '코드에서 실패 경로를 찾지 못했어요',
    )
    expect(wrapper.text()).toContain('검증 실패 경로가 코드에 없습니다.')
    expect(wrapper.find('[data-action="open-replay"]').exists()).toBe(false)
  })

  it.each([
    ['DONE', {}],
    ['FAILED', { status: 'FAILED', errorMessage: 'x', summary: null, steps: null }],
  ])('WP5_AC27 내 %s 흐름에는 "삭제"가 있고 누르면 delete를 보낸다', async (_, partial) => {
    const wrapper = mount(AnalysisFlowCard, { props: { flow: flow(partial) } })

    await wrapper.get('[data-action="delete-flow"]').trigger('click')

    expect(wrapper.emitted('delete')).toEqual([[expect.objectContaining({ id: 7 })]])
  })

  it('WP5_AC28 DONE 카드의 "글로 복사"는 Markdown을 클립보드에 넣고 "복사했어요"를 알린다', async () => {
    const writeText = vi.fn(() => Promise.resolve())
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true })
    const done = flow()
    const wrapper = mount(AnalysisFlowCard, { props: { flow: done, readonly: true } })

    await wrapper.get('[data-action="copy-flow"]').trigger('click')
    await flushPromises()

    expect(writeText).toHaveBeenCalledWith(flowMarkdown(done, 'JUNIOR'))
    expect(wrapper.get('[data-message="copy"]').text()).toBe('복사했어요')
  })

  it('WP5_AC28 주인이 고친 요약·단계 설명은 화면처럼 고친 글로 복사한다', async () => {
    const writeText = vi.fn(() => Promise.resolve())
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true })
    const store = useAnalysisExplanationsStore()
    const edited = { summary: '고친 요약', 'steps.0': '고친 단계 설명' }
    vi.spyOn(store, 'paragraph').mockImplementation((id, target) =>
      id === 3 && target.targetType === 'FLOW' && target.targetId === 7 && edited[target.field]
        ? { text: edited[target.field], edited: true, aiText: '원문' }
        : null,
    )
    const done = flow()
    const wrapper = mount(AnalysisFlowCard, { props: { flow: done, analysisId: 3 } })

    await wrapper.get('[data-action="copy-flow"]').trigger('click')
    await flushPromises()

    const copied = writeText.mock.calls[0][0]
    expect(copied).toContain('고친 요약')
    expect(copied).toContain('고친 단계 설명')
    expect(copied).not.toContain(done.summary)
  })

  it('이슈380 흐름 재생 패널도 주인이 고친 단계 글(지금 수준 문단)을 받는다', async () => {
    const store = useAnalysisExplanationsStore()
    vi.spyOn(store, 'paragraph').mockImplementation((id, target) =>
      id === 3 && target.targetId === 7 && target.field === 'steps.0'
        ? { text: '고친 단계 설명', edited: true, aiText: '원문' }
        : null,
    )
    const done = flow()
    const wrapper = mount(AnalysisFlowCard, { props: { flow: done, analysisId: 3 } })

    await wrapper.get('[data-action="open-replay"]').trigger('click')
    await flushPromises()

    const replayed = wrapper.findComponent({ name: 'FlowReplay' }).props('flow')
    expect(replayed.steps[0].description).toBe('고친 단계 설명')
    expect(replayed.steps[1].description).toBe(done.steps[1].description)
  })

  it('WP5_AC28 클립보드를 쓸 수 없으면 복사하지 못했다고 알리고, PENDING·FAILED에는 버튼이 없다', async () => {
    Object.defineProperty(navigator, 'clipboard', { value: undefined, configurable: true })
    const wrapper = mount(AnalysisFlowCard, { props: { flow: flow() } })

    await wrapper.get('[data-action="copy-flow"]').trigger('click')
    await flushPromises()

    expect(wrapper.get('[data-message="copy"]').text()).toBe('복사하지 못했어요')
    for (const partial of [
      { status: 'PENDING', summary: null, steps: null },
      { status: 'FAILED', errorMessage: 'x', summary: null, steps: null },
    ]) {
      const other = mount(AnalysisFlowCard, { props: { flow: flow(partial) } })
      expect(other.find('[data-action="copy-flow"]').exists()).toBe(false)
    }
  })

  it('WP5_AC27 PENDING 흐름과 남의 분석(readonly)에는 "삭제"가 없다', () => {
    const pending = mount(AnalysisFlowCard, {
      props: { flow: flow({ status: 'PENDING', summary: null, steps: null }) },
    })
    const others = mount(AnalysisFlowCard, { props: { flow: flow(), readonly: true } })

    expect(pending.find('[data-action="delete-flow"]').exists()).toBe(false)
    expect(others.find('[data-action="delete-flow"]').exists()).toBe(false)
  })

  it('WP5_AC26 replayStep이 있으면 재생을 그 단계로 열고, 열기·옮기기·닫기를 replay로 올리며 null이면 닫는다', async () => {
    const wrapper = mount(AnalysisFlowCard, {
      props: { flow: flow(), analysisId: 3, replayStep: 2 },
    })
    await flushPromises()
    expect(wrapper.get('[data-replay-progress]').text()).toBe('2 / 2')

    await wrapper.get('[data-action="replay-prev"]').trigger('click')
    expect(wrapper.emitted('replay')).toEqual([[1]])
    await wrapper.setProps({ replayStep: null })
    expect(wrapper.find('[data-replay]').exists()).toBe(false)

    await wrapper.get('[data-action="open-replay"]').trigger('click')
    await wrapper.get('[data-action="replay-close"]').trigger('click')
    expect(wrapper.emitted('replay')).toEqual([[1], [1], [null]])
  })

  it('WP5_AC25 정상 흐름은 단계가 없어도 실패 경로 안내를 보이지 않는다', () => {
    const wrapper = mount(AnalysisFlowCard, { props: { flow: flow({ steps: [] }) } })

    expect(wrapper.find('[data-message="no-failure-path"]').exists()).toBe(false)
  })
})

describe('AnalysisFlowCard AI 잠시 멈춤 (WP-2b #383)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('WP-2b paused면 FAILED 카드의 다시 만들기를 끄고 잠시 멈춤 안내를 보인다', async () => {
    const failed = flow({
      status: 'FAILED',
      errorCode: 'LLM_503',
      errorMessage: '실패',
      summary: null,
      steps: null,
    })
    const wrapper = mount(AnalysisFlowCard, { props: { flow: failed, paused: true } })
    await flushPromises()

    expect(wrapper.find('[data-action="retry-flow"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-message="paused"]').text()).toBe(
      'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
    )
  })

  it('WP-2b paused가 아니면 안내 없이 다시 만들기를 켠다', async () => {
    const failed = flow({
      status: 'FAILED',
      errorCode: 'LLM_503',
      errorMessage: '실패',
      summary: null,
      steps: null,
    })
    const wrapper = mount(AnalysisFlowCard, { props: { flow: failed } })
    await flushPromises()

    expect(wrapper.find('[data-action="retry-flow"]').attributes('disabled')).toBeUndefined()
    expect(wrapper.find('[data-message="paused"]').exists()).toBe(false)
  })
})

describe('AnalysisFlowCard 웹 바깥 층 (W-1 AC11·AC12)', () => {
  beforeEach(() => setActivePinia(createPinia()))

  const ev = { fileId: 101, path: 'src/main/java/todo/TodoController.java', line: 3 }
  const webLayer = {
    before: [
      {
        key: 'FE_CALL',
        evidence: [{ fileId: 131, path: 'frontend/src/views/TodoList.vue', line: 42 }],
        moreEvidence: 0,
        concepts: [],
      },
      {
        key: 'DISPATCHER',
        evidence: [ev],
        moreEvidence: 0,
        concepts: [{ id: 158, name: 'DispatcherServlet 요청 처리 흐름' }],
      },
    ],
    after: [{ key: 'HTTP_RESPONSE', evidence: [ev], moreEvidence: 0, concepts: [] }],
  }

  function render(partial, props = {}) {
    return mount(AnalysisFlowCard, {
      props: { flow: flow(partial), analysisId: 42, ...props },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
  }

  // 목록 순서: 웹 앞 단계 → 내 코드 단계 → 웹 뒤 단계
  function order(wrapper) {
    return wrapper
      .findAll('ol > li')
      .map((li) => li.attributes('data-web-step') ?? `code-${li.find('strong').text()}`)
  }

  it('AC11 내 코드 단계 앞에 before, 뒤에 after 웹 단계를 끼운다', () => {
    const wrapper = render({ webLayer })

    expect(order(wrapper)).toEqual([
      'FE_CALL',
      'DISPATCHER',
      'code-요청 받기',
      'code-알 수 없는 단계',
      'HTTP_RESPONSE',
    ])
    // 웹 단계는 번호 대신 아이콘이라 내 코드 단계 번호는 그대로다
    expect(wrapper.findAll('[data-step]')).toHaveLength(2)
  })

  it('AC11 웹 단계 근거를 누르면 select-file을 올린다', async () => {
    const wrapper = render({ webLayer })

    await wrapper.find('[data-web-step="FE_CALL"] [data-action="open-evidence"]').trigger('click')

    expect(wrapper.emitted('select-file')).toEqual([[131, '42']])
  })

  it('AC12 "웹 흐름 접기"를 누르면 웹 단계가 숨고 다시 펼칠 수 있다', async () => {
    const wrapper = render({ webLayer })
    const toggle = wrapper.find('[data-action="toggle-web"]')
    expect(toggle.text()).toBe('웹 흐름 접기')
    expect(toggle.attributes('aria-expanded')).toBe('true')
    const list = wrapper.find('ol')
    expect(list.attributes('id')).toBeTruthy()
    expect(toggle.attributes('aria-controls')).toBe(list.attributes('id'))

    await toggle.trigger('click')

    expect(wrapper.findAll('[data-web-step]')).toHaveLength(0)
    expect(wrapper.findAll('[data-step]')).toHaveLength(2)
    expect(wrapper.find('[data-action="toggle-web"]').text()).toBe('웹 흐름 펼치기')
    await wrapper.find('[data-action="toggle-web"]').trigger('click')
    expect(wrapper.findAll('[data-web-step]')).toHaveLength(3)
  })

  it('AC12 webLayer가 null이거나 비었으면 웹 단계와 접기 버튼이 없다', () => {
    for (const layer of [null, { before: [], after: [] }]) {
      const wrapper = render({ webLayer: layer })
      expect(wrapper.find('[data-web-step]').exists()).toBe(false)
      expect(wrapper.find('[data-action="toggle-web"]').exists()).toBe(false)
    }
  })

  it('AC12 흐름 재생을 열면 웹 단계와 접기 버튼을 감추고 재생은 내 코드 단계만 받는다', async () => {
    const wrapper = render({ webLayer })

    await wrapper.find('[data-action="open-replay"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-web-step]').exists()).toBe(false)
    expect(wrapper.find('[data-action="toggle-web"]').exists()).toBe(false)
    const replay = wrapper.findComponent({ name: 'FlowReplay' })
    expect(replay.props('flow').steps).toHaveLength(2)
  })

  it('WP5_AC8·AC10 단계에 ■□ 표시와 파일:줄을 붙이고, 누르면 줄 범위와 함께 select-file을 낸다', async () => {
    const base = flow()
    const steps = [
      { ...base.steps[0], startLine: 40, endLine: 52, grade: 'CODE' },
      { ...base.steps[1], grade: 'AI' },
    ]
    const wrapper = mount(AnalysisFlowCard, { props: { flow: { ...base, steps } } })

    const marks = wrapper.findAll('[data-e2e="grade-mark"]')
    expect(marks.map((m) => m.attributes('data-grade'))).toEqual(['CODE', 'AI'])
    expect(marks[0].text()).toContain('■')
    expect(marks[0].text()).toContain('코드로 확인')
    expect(marks[0].get('[role="tooltip"]').text()).toBe(
      'TodoController.create L40-52 · 코드에서 찾았어요',
    )
    expect(marks[0].attributes('aria-describedby')).toBe(
      marks[0].get('[role="tooltip"]').attributes('id'),
    )
    expect(marks[1].text()).toContain('□')
    expect(marks[1].text()).toContain('분석에 포함되지 않은 파일이라')

    expect(wrapper.get('[data-step-lines]').text()).toBe(':L40-52')
    await wrapper.get('[data-action="open-file"]').trigger('click')
    expect(wrapper.emitted('select-file')).toEqual([[101, '40-52']])
  })

  it('WP5_AC8 grade가 없는 예전 흐름은 표시를 붙이지 않는다', () => {
    const wrapper = mount(AnalysisFlowCard, { props: { flow: flow() } })
    expect(wrapper.find('[data-e2e="grade-mark"]').exists()).toBe(false)
    expect(wrapper.find('[data-step-lines]').exists()).toBe(false)
  })
})
