// FR-1a AC13 (#579): 대기 화면 "먼저 채워진 것"의 지도 노드가 층 → API 순서로 하나씩 나타난다.
// jsdom에는 Web Animations가 없어 Element.prototype.animate를 심어 호출 순서·늦춤을 본다.
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { ref } from 'vue'
import { createMemoryHistory, createRouter } from 'vue-router'
import { rerunAnalysis } from '@/api/analyses'
import AnalysisProgressPanel from '@/components/analysis/AnalysisProgressPanel.vue'
import { setMotionPreference } from '@/composables/useReducedMotion'

vi.mock('@/api/analyses')
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

const status = (partial) => ({
  analysisId: 42,
  status: 'EXPLAINING',
  progress: 51,
  overviewReady: true,
  selectedFileCount: 2,
  explainedFileCount: 1,
  ...partial,
})

const overview = (partial) => ({
  summary: '할 일을 등록하는 Todo 서비스입니다.',
  techStack: ['Spring Boot'],
  layers: [
    { layer: 'service', role: '할 일 규칙을 처리합니다.' },
    { layer: 'controller', role: 'HTTP 요청을 받습니다.' },
  ],
  readingOrder: [],
  apis: [],
  ...partial,
})

const analysis = (partial) => ({ id: 42, sourceType: 'ZIP', overview: overview(), ...partial })

const STUBS = {
  RouterLink: RouterLinkStub,
  AnalysisProgressSteps: true,
  AnalysisProgressLog: true,
  AnalysisProgressControls: true,
  AiRemainingNote: true,
}

const NOTICE = { permission: ref('default'), enabled: ref(false), enable: () => {} }

let animate
let wrapper

async function mountPanel(props = {}, { path = null } = {}) {
  const plugins = [createPinia()]
  setActivePinia(plugins[0])
  if (path) {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/:all(.*)*', component: { template: '<div />' } }],
    })
    await router.push(path)
    await router.isReady()
    plugins.push(router)
  }
  wrapper = mount(AnalysisProgressPanel, {
    props: { status: status(), analysis: analysis(), mine: true, notice: NOTICE, ...props },
    global: { plugins, stubs: STUBS },
  })
  await flushPromises()
  return wrapper
}

/** 지도 노드(층·API 줄)에 건 움직임만: [{ node, delay, duration, fill, from }] (판이 내려앉는 움직임은 뺀다) */
function nodeMotions() {
  return animate.mock.calls
    .map(([frames, options], i) => {
      const el = animate.mock.contexts[i]
      const node =
        el.getAttribute('data-preview-layer') ??
        (el.getAttribute('data-field') === 'preview-apis' ? 'apis' : null)
      return {
        node,
        delay: options.delay ?? 0,
        duration: options.duration,
        fill: options.fill,
        from: frames[0],
      }
    })
    .filter((m) => m.node)
}

beforeEach(() => {
  vi.resetAllMocks()
  localStorage.clear()
  setMotionPreference(null)
  animate = vi.fn()
  Element.prototype.animate = animate
})

afterEach(() => {
  wrapper?.unmount()
  delete Element.prototype.animate
  setMotionPreference(null)
})

describe('대기 화면 지도 노드 등장 (FR-1a AC13, #579)', () => {
  it('AC13 층(읽는 순서대로) → API 순서로 하나씩 늦춰 나타난다', async () => {
    await mountPanel({ analysis: analysis({ overview: overview({ apis: [{}, {}] }) }) })

    const motions = nodeMotions()
    // 화면 순서: 층은 sortByLayer(controller → service), 그다음 API 줄
    expect(motions.map((m) => m.node)).toEqual(['controller', 'service', 'apis'])
    // 판이 처음 내려앉는 중이라 첫 노드도 조금 기다렸다 나타난다
    expect(motions[0].delay).toBeGreaterThan(0)
    expect(motions[0].delay).toBeLessThan(motions[1].delay)
    expect(motions[1].delay).toBeLessThan(motions[2].delay)
    // 안 보이다가 나타난다 (끝 상태는 원래 모양)
    expect(motions.every((m) => m.from.opacity === 0)).toBe(true)
    // 늦추는 동안에도 안 보인 채다 (보였다가 사라졌다가 다시 나타나지 않게)
    expect(motions.every((m) => ['backwards', 'both'].includes(m.fill))).toBe(true)
    // 들어올 때 한 번의 길이(--vn-dur-enter 1.2초) 안에 끝난다
    const last = motions.at(-1)
    expect(last.delay + last.duration).toBeLessThanOrEqual(1200)
  })

  it('AC13 나중 응답에 들어온 노드만 새로 나타나고, 이미 보인 노드는 다시 움직이지 않는다', async () => {
    await mountPanel({
      analysis: analysis({
        overview: overview({ layers: [{ layer: 'controller', role: 'HTTP 요청을 받습니다.' }] }),
      }),
    })
    expect(nodeMotions().map((m) => m.node)).toEqual(['controller'])

    animate.mockClear()
    await wrapper.setProps({ analysis: analysis({ overview: overview() }) })
    await flushPromises()
    expect(nodeMotions().map((m) => m.node)).toEqual(['service'])

    animate.mockClear()
    await wrapper.setProps({
      status: status({ progress: 70 }),
      analysis: analysis({ overview: overview({ apis: [{}] }) }),
    })
    await flushPromises()
    const late = nodeMotions()
    expect(late.map((m) => m.node)).toEqual(['apis'])
    // 혼자 들어온 노드는 기다리지 않고 바로 나타난다
    expect(late[0].delay).toBe(0)
  })

  it('AC13 한 번에 들어온 노드가 이미 보인 노드 사이사이에 끼어도 화면 위 → 아래 순서로 나타난다', async () => {
    await mountPanel({
      analysis: analysis({
        overview: overview({ layers: [{ layer: 'service', role: '할 일 규칙을 처리합니다.' }] }),
      }),
    })
    animate.mockClear()
    await wrapper.setProps({
      analysis: analysis({
        overview: overview({
          layers: [
            { layer: 'mapper', role: 'DB에 저장합니다.' },
            { layer: 'service', role: '할 일 규칙을 처리합니다.' },
            { layer: 'controller', role: 'HTTP 요청을 받습니다.' },
          ],
          apis: [{}],
        }),
      }),
    })
    await flushPromises()
    const motions = nodeMotions()
    // 화면 순서 controller(service 위) → mapper(service 아래) → API 줄
    expect(motions.map((m) => m.node)).toEqual(['controller', 'mapper', 'apis'])
    expect(motions.map((m) => m.delay)).toEqual([0, 120, 240])
  })

  it('AC13 노드가 아주 많아도 마지막 노드가 1.2초 안에 나타난다', async () => {
    const layers = ['controller', 'service', 'mapper', 'domain', 'config', 'test', 'vue', 'js'].map(
      (layer) => ({ layer, role: '역할' }),
    )
    await mountPanel({ analysis: analysis({ overview: overview({ layers, apis: [{}] }) }) })
    const motions = nodeMotions()
    expect(motions).toHaveLength(9)
    for (const [, options] of animate.mock.calls) {
      expect((options.delay ?? 0) + options.duration).toBeLessThanOrEqual(1200)
    }
  })

  it('AC13 설정에서 모션을 껐으면 노드가 움직임 없이 바로 보인다', async () => {
    setMotionPreference('off')
    await mountPanel({ analysis: analysis({ overview: overview({ apis: [{}] }) }) })
    expect(animate).not.toHaveBeenCalled()
    expect(wrapper.findAll('[data-preview-layer]')).toHaveLength(2)
    expect(wrapper.find('[data-field="preview-apis"]').exists()).toBe(true)
  })

  it('AC13 주소에 ?motion=off가 있으면 노드가 움직임 없이 바로 보인다', async () => {
    await mountPanel(
      { analysis: analysis({ overview: overview({ apis: [{}] }) }) },
      { path: '/analyses/42?motion=off' },
    )
    expect(animate).not.toHaveBeenCalled()
    expect(wrapper.findAll('[data-preview-layer]')).toHaveLength(2)
  })

  it('AC13 OS 동작 줄이기면 노드가 움직임 없이 바로 보인다', async () => {
    const matchMedia = window.matchMedia
    window.matchMedia = (query) => ({
      matches: query.includes('prefers-reduced-motion'),
      addEventListener: () => {},
      removeEventListener: () => {},
    })
    try {
      await mountPanel({ analysis: analysis({ overview: overview({ apis: [{}] }) }) })
      expect(animate).not.toHaveBeenCalled()
    } finally {
      window.matchMedia = matchMedia
    }
  })

  it('AC13 Web Animations가 없는 브라우저에서도 노드는 그대로 보인다', async () => {
    delete Element.prototype.animate
    await mountPanel({ analysis: analysis({ overview: overview({ apis: [{}] }) }) })
    expect(wrapper.findAll('[data-preview-layer]')).toHaveLength(2)
    expect(wrapper.get('[data-field="preview-apis"]').text()).toContain('API 1개')
  })
})

describe('AnalysisProgressPanel 다시 실행 (UX-17 AC39)', () => {
  const failed = {
    status: status({ status: 'FAILED', overviewReady: false, errorMessage: '실패했어요' }),
    analysis: analysis({ sourceType: 'URL' }),
  }

  it('UX-17 AC39 다시 실행을 기다리다 화면을 떠났으면 새 분석으로 끌고 가지 않는다', async () => {
    let finish
    vi.mocked(rerunAnalysis).mockReturnValue(new Promise((resolve) => (finish = resolve)))
    const w = await mountPanel(failed, { path: '/analyses/42' })
    const replace = vi.spyOn(w.vm.$router, 'replace')
    await w.get('[data-action="rerun"]').trigger('click')

    w.unmount()
    finish({ analysisId: 43 })
    await flushPromises()
    expect(replace).not.toHaveBeenCalled()
  })

  it('UX-17 AC39 그대로 있으면 새 분석으로 옮겨 간다', async () => {
    vi.mocked(rerunAnalysis).mockResolvedValue({ analysisId: 43 })
    const w = await mountPanel(failed, { path: '/analyses/42' })
    await w.get('[data-action="rerun"]').trigger('click')
    await flushPromises()
    expect(w.vm.$router.currentRoute.value.path).toBe('/analyses/43')
  })
})
