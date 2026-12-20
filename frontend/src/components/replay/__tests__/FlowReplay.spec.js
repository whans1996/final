import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'

vi.mock('@/api/analyses', () => ({ fetchAnalysisFile: vi.fn() }))
// 진짜 useLatestRequest를 쓰되, 만든 요청을 모아 언마운트 뒤 무효인지 본다 (AC10)
const begun = []
vi.mock('@/composables/useLatestRequest', async (importOriginal) => {
  const actual = await importOriginal()
  return {
    useLatestRequest: () => {
      const latest = actual.useLatestRequest()
      return {
        ...latest,
        begin: () => {
          const req = latest.begin()
          begun.push(req)
          return req
        },
      }
    },
  }
})
const tokenize = vi.fn()
vi.mock('@/composables/useShiki', () => ({ useShiki: () => ({ tokenize }) }))

const { fetchAnalysisFile } = await import('@/api/analyses')
const { default: FlowReplay, AUTO_PLAY_MS } = await import('@/components/replay/FlowReplay.vue')

// 테스트 조각은 직접 쓴 것이다 (eval 데이터를 쓰지 않는다)
const CONTROLLER = [
  'public class TodoController {', // 1
  '  @PostMapping', // 2
  '  public Todo create(@RequestBody TodoRequest req) {', // 3
  '    return service.create(req);', // 4
  '  }', // 5
  '}', // 6
].join('\n')
const SERVICE = [
  'public class TodoService {', // 1
  '  public Todo create(TodoRequest req) {', // 2
  '    return repo.save(req);', // 3
  '  }', // 4
  '}', // 5
].join('\n')

const FILES = {
  10: { id: 10, path: 'src/TodoController.java', content: CONTROLLER },
  11: { id: 11, path: 'src/TodoService.java', content: SERVICE },
}

const FLOW = {
  id: 7,
  method: 'POST',
  path: '/api/todos',
  status: 'DONE',
  summary: '할 일을 등록한다',
  steps: [
    {
      no: 1,
      layer: 'controller',
      fileId: 10,
      path: 'src/TodoController.java',
      symbol: 'TodoController.create',
      title: '요청 받기',
      description: '본문을 받는다',
    },
    {
      no: 2,
      layer: 'service',
      fileId: 11,
      path: 'src/TodoService.java',
      symbol: 'TodoService.create',
      title: '저장',
      description: '저장소에 넘긴다',
    },
    {
      no: 3,
      layer: 'service',
      fileId: 11,
      path: 'src/TodoService.java',
      symbol: 'TodoService.missing',
      title: '없는 메서드',
      description: '못 찾는 단계',
    },
    {
      no: 4,
      layer: null,
      fileId: null,
      path: 'application.yml',
      symbol: null,
      title: '설정·보안',
      description: '분석 밖 파일',
    },
  ],
}

function deferred() {
  let resolve
  let reject
  const promise = new Promise((res, rej) => {
    resolve = res
    reject = rej
  })
  return { promise, resolve, reject }
}

function mockMotion(reduce) {
  window.matchMedia = vi.fn(() => ({
    matches: reduce,
    addEventListener: vi.fn(),
    removeEventListener: vi.fn(),
  }))
}

const wrappers = []
function mountReplay(flow = FLOW) {
  const wrapper = mount(FlowReplay, { props: { analysisId: 3, flow }, attachTo: document.body })
  wrappers.push(wrapper)
  return wrapper
}

const progress = (w) => w.get('[data-replay-progress]').text()
const button = (w, name) => w.get(`[data-action="${name}"]`)
const highlightedLines = (w) =>
  w.findAll('[data-highlighted="true"]').map((el) => Number(el.attributes('data-line')))

let scrollTo
beforeEach(() => {
  fetchAnalysisFile.mockReset()
  fetchAnalysisFile.mockImplementation((_, fileId) => Promise.resolve(FILES[fileId]))
  tokenize.mockReset()
  tokenize.mockResolvedValue(null)
  scrollTo = vi.fn()
  Element.prototype.scrollTo = scrollTo
  mockMotion(false)
})

afterEach(() => {
  while (wrappers.length) wrappers.pop().unmount()
  delete Element.prototype.scrollTo
  delete window.matchMedia
  vi.useRealTimers()
})

describe('FlowReplay 재생 패널 (U-1a AC7)', () => {
  it('AC7 1단계에서 시작해 진행 표시·칩·단계 내용·파일 경로·코드를 보여 준다', async () => {
    const wrapper = mountReplay()
    await flushPromises()

    expect(progress(wrapper)).toBe('1 / 4')
    expect(wrapper.get('[data-replay-progress]').attributes('aria-live')).toBe('polite')
    const chips = wrapper.findAll('[data-step-chip]')
    expect(chips).toHaveLength(4)
    expect(chips[0].text()).toContain('1')
    expect(chips[0].text()).toContain('API 입구')
    expect(chips[0].attributes('aria-current')).toBe('step')
    expect(chips[1].attributes('aria-current')).toBeUndefined()
    expect(wrapper.text()).toContain('요청 받기')
    expect(wrapper.text()).toContain('TodoController.create')
    expect(wrapper.text()).toContain('본문을 받는다')
    expect(wrapper.text()).toContain('TodoController.java')
    expect(fetchAnalysisFile).toHaveBeenCalledWith(3, 10)
    expect(wrapper.find('[role="region"]').exists()).toBe(true)
  })

  it('AC7 "목록으로"를 누르면 close를 내보낸다', async () => {
    const wrapper = mountReplay()
    await button(wrapper, 'replay-close').trigger('click')
    expect(wrapper.emitted('close')).toHaveLength(1)
  })

  it('WP5_AC26 stepNo로 시작 단계를 받고, 단계를 옮기면 update:stepNo, stepNo가 바뀌면 그 단계로 간다', async () => {
    const wrapper = mount(FlowReplay, {
      props: { analysisId: 3, flow: FLOW, stepNo: 3 },
      attachTo: document.body,
    })
    wrappers.push(wrapper)
    await flushPromises()
    expect(progress(wrapper)).toBe('3 / 4')
    expect(wrapper.emitted('update:stepNo')).toBeUndefined()

    await button(wrapper, 'replay-next').trigger('click')
    expect(wrapper.emitted('update:stepNo')).toEqual([[4]])

    await wrapper.setProps({ stepNo: 1 })
    expect(progress(wrapper)).toBe('1 / 4')
    await wrapper.setProps({ stepNo: 99 })
    expect(progress(wrapper)).toBe('4 / 4')
  })
})

describe('FlowReplay 단계 이동 (U-1a AC8)', () => {
  it('AC8 이전·다음·칩·←→ 키로 단계를 바꾸고 처음·끝에서는 버튼이 비활성', async () => {
    const wrapper = mountReplay()
    await flushPromises()
    expect(button(wrapper, 'replay-prev').attributes('disabled')).toBeDefined()

    await button(wrapper, 'replay-next').trigger('click')
    expect(progress(wrapper)).toBe('2 / 4')
    await wrapper.findAll('[data-step-chip]')[3].trigger('click')
    expect(progress(wrapper)).toBe('4 / 4')
    expect(button(wrapper, 'replay-next').attributes('disabled')).toBeDefined()

    const panel = wrapper.get('[data-replay]')
    await panel.trigger('keydown', { key: 'ArrowLeft' })
    expect(progress(wrapper)).toBe('3 / 4')
    await panel.trigger('keydown', { key: 'ArrowRight' })
    expect(progress(wrapper)).toBe('4 / 4')
    await panel.trigger('keydown', { key: 'ArrowRight' })
    expect(progress(wrapper)).toBe('4 / 4')
  })

  it('NU1e AC-E4 층 쌓기 판(aria-hidden)이 칩·다음·←→가 바꾼 같은 단계의 층으로 요청 점을 옮긴다', async () => {
    const wrapper = mountReplay()
    await flushPromises()
    const stack = () => wrapper.get('[data-role="layer-stack"]')
    expect(stack().attributes('aria-hidden')).toBe('true')
    const at = () => stack().find('[data-role="request-dot"]').attributes('data-layer-at')
    const first = at()
    await button(wrapper, 'replay-next').trigger('click')
    const second = at()
    await wrapper.get('[data-replay]').trigger('keydown', { key: 'ArrowLeft' })
    expect(at()).toBe(first)
    await wrapper.findAll('[data-step-chip]')[1].trigger('click')
    expect(at()).toBe(second)
    expect(wrapper.get('[data-step-chip][aria-current="step"]').attributes('aria-label')).toMatch(
      /^2단계 /,
    )
  })

  it('NU1e AC-E4 판은 재생 칸이 넓을 때만 설명 옆에 두고, 좁으면 위에 쌓는다 (컨테이너 기준)', async () => {
    const wrapper = mountReplay()
    await flushPromises()
    expect(wrapper.get('[data-replay]').classes()).toContain('@container')
    const body = wrapper.get('[data-role="replay-body"]').classes()
    expect(body).toContain('@4xl:grid-cols-[minmax(0,420px)_minmax(0,1fr)]')
    expect(body.some((c) => c.startsWith('lg:grid-cols-'))).toBe(false)
  })

  it('AC8 단계 symbol의 블록에 형광펜을 칠하고 범위 첫 줄로 스크롤한다', async () => {
    const wrapper = mountReplay()
    await flushPromises()
    expect(highlightedLines(wrapper)).toEqual([3, 4, 5])
    expect(scrollTo).toHaveBeenCalled()

    await button(wrapper, 'replay-next').trigger('click')
    await flushPromises()
    expect(highlightedLines(wrapper)).toEqual([2, 3, 4])
  })

  it('AC8 같은 fileId는 패널이 열린 동안 다시 부르지 않는다', async () => {
    const wrapper = mountReplay()
    await flushPromises()
    await button(wrapper, 'replay-next').trigger('click')
    await flushPromises()
    await button(wrapper, 'replay-next').trigger('click')
    await flushPromises()
    await button(wrapper, 'replay-prev').trigger('click')
    await button(wrapper, 'replay-prev').trigger('click')
    await flushPromises()

    expect(fetchAnalysisFile.mock.calls.map((c) => c[1])).toEqual([10, 11])
  })

  it('AC8 위치를 못 찾으면 형광펜 없이 맨 위를 보여 주고 안내를 띄운다', async () => {
    const wrapper = mountReplay()
    await flushPromises()
    await wrapper.findAll('[data-step-chip]')[2].trigger('click')
    await flushPromises()

    expect(highlightedLines(wrapper)).toEqual([])
    expect(wrapper.text()).toContain('이 단계의 코드 위치를 찾지 못했어요. 파일 전체를 보여 줘요.')
    expect(scrollTo).toHaveBeenLastCalledWith(expect.objectContaining({ top: 0 }))
  })
})

describe('FlowReplay 파일 없음·실패 (U-1a AC9)', () => {
  it('AC9 fileId가 null이면 코드 상자 대신 안내', async () => {
    const wrapper = mountReplay()
    await flushPromises()
    await wrapper.findAll('[data-step-chip]')[3].trigger('click')
    await flushPromises()

    expect(wrapper.text()).toContain('이 단계의 파일은 분석에 포함되지 않았어요.')
    expect(wrapper.find('[role="region"]').exists()).toBe(false)
  })

  it('AC9 불러오기 실패면 서버 message와 "다시 시도"(그 파일만), 다른 단계 이동은 된다', async () => {
    fetchAnalysisFile.mockRejectedValueOnce({
      response: { data: { code: 'ANALYSIS_001', message: '파일을 찾을 수 없어요.' } },
    })
    const wrapper = mountReplay()
    await flushPromises()

    expect(wrapper.text()).toContain('파일을 찾을 수 없어요.')
    expect(button(wrapper, 'replay-next').attributes('disabled')).toBeUndefined()

    await button(wrapper, 'replay-retry').trigger('click')
    await flushPromises()
    expect(fetchAnalysisFile).toHaveBeenLastCalledWith(3, 10)
    expect(fetchAnalysisFile).toHaveBeenCalledTimes(2)
    expect(highlightedLines(wrapper)).toEqual([3, 4, 5])
  })

  it('AC9 불러오는 중에는 상태 문구를 보여 준다', async () => {
    fetchAnalysisFile.mockReturnValueOnce(new Promise(() => {}))
    const wrapper = mountReplay()
    await flushPromises()
    expect(wrapper.get('[role="status"]').text()).toContain('코드를 불러오는 중')
  })
})

describe('FlowReplay 늦은 응답 (U-1a AC10)', () => {
  it('AC10 앞 단계 파일 응답이 늦게 오면 무시하고 지금 단계만 보여 준다', async () => {
    const slow = deferred()
    fetchAnalysisFile.mockReturnValueOnce(slow.promise)
    const wrapper = mountReplay()
    await button(wrapper, 'replay-next').trigger('click')
    await flushPromises()
    slow.resolve(FILES[10])
    await flushPromises()

    expect(progress(wrapper)).toBe('2 / 4')
    expect(wrapper.get('[role="region"]').text()).toContain('public class TodoService')
    expect(highlightedLines(wrapper)).toEqual([2, 3, 4])
  })

  it('AC10 늦은 응답으로 버린 파일은 그 단계로 돌아가면 다시 부른다', async () => {
    const slow = deferred()
    fetchAnalysisFile.mockReturnValueOnce(slow.promise)
    const wrapper = mountReplay()
    await button(wrapper, 'replay-next').trigger('click')
    await button(wrapper, 'replay-prev').trigger('click')
    await flushPromises()
    slow.resolve(FILES[10])
    await flushPromises()

    expect(progress(wrapper)).toBe('1 / 4')
    expect(highlightedLines(wrapper)).toEqual([3, 4, 5])
  })

  it('AC10 패널이 사라지면 진행 중인 요청 결과를 버린다', async () => {
    const slow = deferred()
    fetchAnalysisFile.mockReturnValueOnce(slow.promise)
    begun.length = 0
    const wrapper = mountReplay()
    expect(begun).toHaveLength(1)
    expect(begun[0].isCurrent()).toBe(true)
    wrapper.unmount()
    wrappers.length = 0
    expect(begun[0].isCurrent()).toBe(false)
    expect(begun[0].signal.aborted).toBe(true)
    slow.resolve(FILES[10])
    await flushPromises()
    expect(fetchAnalysisFile).toHaveBeenCalledTimes(1)
  })
})

describe('FlowReplay 자동 재생 (U-1a AC11)', () => {
  it('AC11 4초마다 다음 단계로 넘어가고 마지막에서 멈춘다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    const wrapper = mountReplay()
    await flushPromises()
    expect(AUTO_PLAY_MS).toBe(4000)

    await button(wrapper, 'replay-play').trigger('click')
    expect(button(wrapper, 'replay-play').text()).toContain('일시정지')
    await vi.advanceTimersByTimeAsync(3999)
    expect(progress(wrapper)).toBe('1 / 4')
    await vi.advanceTimersByTimeAsync(1)
    await flushPromises()
    expect(progress(wrapper)).toBe('2 / 4')

    await vi.advanceTimersByTimeAsync(AUTO_PLAY_MS * 5)
    await flushPromises()
    expect(progress(wrapper)).toBe('4 / 4')
    expect(button(wrapper, 'replay-play').text()).toContain('자동 재생')
  })

  it('AC11 파일을 불러오는 중이면 표시가 끝난 뒤부터 4초를 센다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    const slow = deferred()
    fetchAnalysisFile.mockImplementation((_, fileId) =>
      fileId === 11 ? slow.promise : Promise.resolve(FILES[fileId]),
    )
    const wrapper = mountReplay()
    await flushPromises()
    await button(wrapper, 'replay-play').trigger('click')
    await vi.advanceTimersByTimeAsync(AUTO_PLAY_MS)
    expect(progress(wrapper)).toBe('2 / 4')

    await vi.advanceTimersByTimeAsync(AUTO_PLAY_MS * 2)
    expect(progress(wrapper)).toBe('2 / 4')
    slow.resolve(FILES[11])
    await flushPromises()
    await vi.advanceTimersByTimeAsync(AUTO_PLAY_MS - 1)
    expect(progress(wrapper)).toBe('2 / 4')
    await vi.advanceTimersByTimeAsync(1)
    expect(progress(wrapper)).toBe('3 / 4')
  })

  it('AC11 칩·키로 옮기면 4초를 다시 세고, 이전·다음을 누르면 멈춘다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    const wrapper = mountReplay()
    await flushPromises()
    await button(wrapper, 'replay-play').trigger('click')
    await vi.advanceTimersByTimeAsync(3000)
    await wrapper.findAll('[data-step-chip]')[1].trigger('click')
    await flushPromises()
    await vi.advanceTimersByTimeAsync(3000)
    expect(progress(wrapper)).toBe('2 / 4')
    await vi.advanceTimersByTimeAsync(1000)
    expect(progress(wrapper)).toBe('3 / 4')

    await button(wrapper, 'replay-prev').trigger('click')
    expect(button(wrapper, 'replay-play').text()).toContain('자동 재생')
    await vi.advanceTimersByTimeAsync(AUTO_PLAY_MS * 2)
    expect(progress(wrapper)).toBe('2 / 4')
  })

  it('AC11 패널이 사라지면 타이머를 지운다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    const wrapper = mountReplay()
    await flushPromises()
    await button(wrapper, 'replay-play').trigger('click')
    expect(vi.getTimerCount()).toBeGreaterThan(0)
    wrapper.unmount()
    wrappers.length = 0
    expect(vi.getTimerCount()).toBe(0)
  })

  it('AC11 동작 줄이기가 꺼져 있으면 형광펜을 애니메이션으로 칠하고 smooth로 스크롤한다', async () => {
    const wrapper = mountReplay()
    await flushPromises()
    expect(wrapper.get('[data-line="3"]').classes()).toContain('replay-sweep')
    expect(scrollTo).toHaveBeenLastCalledWith(expect.objectContaining({ behavior: 'smooth' }))
  })
})

describe('FlowReplay 숨긴 탭 (UC-5 D4, PR 499 Codex)', () => {
  it('UC-5 AC4 담은 탭 패널이 숨겨지면 자동 재생을 멈추고 단계를 옮기지 않는다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    const { defineComponent, h, ref: vueRef, nextTick } = await import('vue')
    const { default: TabActiveScope } = await import('@/components/common/TabActiveScope.vue')
    const active = vueRef(true)
    const host = mount(
      defineComponent({
        setup: () => () =>
          h(TabActiveScope, { active: active.value }, () =>
            h(FlowReplay, { analysisId: 3, flow: FLOW }),
          ),
      }),
      { attachTo: document.body },
    )
    wrappers.push(host)
    await flushPromises()
    await button(host, 'replay-play').trigger('click')
    expect(button(host, 'replay-play').text()).toContain('일시정지')

    active.value = false
    await nextTick()
    await vi.advanceTimersByTimeAsync(AUTO_PLAY_MS * 3)
    await flushPromises()
    expect(progress(host)).toBe('1 / 4')
    expect(button(host, 'replay-play').text()).toContain('자동 재생')
  })
})

describe('FlowReplay 동작 줄이기 (U-1a AC12)', () => {
  it('AC12 reduce면 자동 재생 버튼이 없고 형광펜은 바로, 스크롤은 auto', async () => {
    mockMotion(true)
    const wrapper = mountReplay()
    await flushPromises()

    expect(wrapper.find('[data-action="replay-play"]').exists()).toBe(false)
    expect(wrapper.get('[data-line="3"]').classes()).not.toContain('replay-sweep')
    expect(wrapper.get('[data-line="3"]').attributes('data-highlighted')).toBe('true')
    expect(scrollTo).toHaveBeenLastCalledWith(expect.objectContaining({ behavior: 'auto' }))
  })
})

describe('FlowReplay 접근성 (U-1a AC13)', () => {
  it('AC13 "다시 시도" 버튼 이름에 보이는 글자가 들어 있고, 자동 재생은 바뀌는 이름만 쓴다', async () => {
    fetchAnalysisFile.mockRejectedValueOnce({ response: { data: { message: '실패' } } })
    const wrapper = mountReplay()
    await flushPromises()

    expect(button(wrapper, 'replay-retry').attributes('aria-label')).toContain('다시 시도')
    expect(button(wrapper, 'replay-play').attributes('aria-pressed')).toBeUndefined()
  })

  it('AC13 열리면 패널에 포커스가 간다 (←→ 키를 바로 쓰게)', async () => {
    const wrapper = mountReplay()
    await flushPromises()
    expect(document.activeElement).toBe(wrapper.get('[data-replay]').element)
  })

  it('AC13 버튼은 모두 aria-label이 있다', async () => {
    const wrapper = mountReplay()
    await flushPromises()
    for (const el of wrapper.findAll('button')) {
      expect(el.attributes('aria-label')).toBeTruthy()
    }
  })

  it('WP5_AC9 단계에 startLine이 있으면 BE 범위로 칠하고 ■□ 표시를 붙인다', async () => {
    const steps = FLOW.steps.map((s, i) =>
      i === 0 ? { ...s, startLine: 2, endLine: 3, grade: 'CODE' } : { ...s, grade: 'AI' },
    )
    const wrapper = mountReplay({ ...FLOW, steps })
    await flushPromises()
    // FE findSymbolRange는 3~5줄이지만 BE가 준 2~3줄을 쓴다
    expect(highlightedLines(wrapper)).toEqual([2, 3])
    const mark = wrapper.get('[data-e2e="grade-mark"]')
    expect(mark.attributes('data-grade')).toBe('CODE')
    expect(mark.text()).toContain('■')
    expect(mark.text()).toContain('TodoController.create L2-3 · 코드에서 찾았어요')

    await button(wrapper, 'replay-next').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-e2e="grade-mark"]').text()).toContain('□')
  })
})
