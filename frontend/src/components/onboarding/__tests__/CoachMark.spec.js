import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { defineComponent, h, nextTick } from 'vue'
import { RouterView, createMemoryHistory, createRouter } from 'vue-router'
import CoachHost from '@/components/onboarding/CoachHost.vue'
import { resetCoachState } from '@/components/onboarding/useCoachMarks'
import { useCoachRestart } from '@/components/onboarding/useCoachRestart'
import * as onboardingApi from '@/api/onboarding'

vi.mock('@/api/onboarding')

const DONE = '2026-12-22T09:00:00'

const Dashboard = defineComponent({
  props: { withMap: { type: Boolean, default: true } },
  render() {
    return h('div', [
      h('a', { href: '/analyses/new', 'data-coach': 'analyze-start' }, '분석 시작'),
      this.withMap ? h('a', { href: '/analyses/1/map', 'data-coach': 'map' }, '지도 보기') : null,
      h('a', { href: '/analyses/1/learn', 'data-coach': 'first-flow' }, '첫 흐름 읽기'),
      h('section', { 'data-coach': 'today-path', tabindex: '-1' }, '오늘의 길'),
    ])
  },
})
const MapRoom = defineComponent({
  render: () =>
    h('div', [
      h('h2', { 'data-coach': 'map-room', tabindex: '-1' }, '지도 방'),
      h('p', { 'data-coach': 'custom-tip', 'data-coach-text': '직접 단 글' }, '덤'),
    ]),
})

function makeRouter(dashboardProps = {}) {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/dashboard', name: 'dashboard', component: Dashboard, props: dashboardProps },
      { path: '/analyses/:id/map', name: 'map', component: MapRoom },
      { path: '/analyses/:id/learn', name: 'learn', component: { render: () => h('p', '배우기') } },
      { path: '/analyses/new', name: 'new', component: { render: () => h('p', '새 분석') } },
    ],
  })
}

const Shell = defineComponent({
  setup() {
    const restart = useCoachRestart()
    return () =>
      h('div', [
        h('button', { 'data-action': 'restart', onClick: restart }, '도움말 다시 보기'),
        h(RouterView),
        h(CoachHost, { tries: 2, interval: 1 }),
      ])
  },
})

async function mountAt(path, onboarding, dashboardProps) {
  onboardingApi.fetchOnboarding.mockResolvedValue(onboarding)
  onboardingApi.saveOnboarding.mockImplementation(async (patch) => ({
    ...onboarding,
    ...('coachSeen' in patch ? { coachSeen: patch.coachSeen } : {}),
  }))
  const router = makeRouter(dashboardProps)
  router.push(path)
  await router.isReady()
  const wrapper = mount(Shell, { global: { plugins: [router] }, attachTo: document.body })
  await flushPromises()
  await new Promise((r) => setTimeout(r, 5))
  await flushPromises()
  return { wrapper, router }
}

const bubble = () => document.querySelector('[data-coach-bubble]')
const click = async (action) => {
  document.querySelector(`[data-action="${action}"]`).click()
  await flushPromises()
  await new Promise((r) => setTimeout(r, 5))
  await flushPromises()
}

describe('CoachMark·CoachHost (FR-1b 말풍선 도움말)', () => {
  let wrapper
  beforeEach(() => {
    vi.resetAllMocks()
    resetCoachState()
  })
  afterEach(() => {
    wrapper?.unmount()
    document.body.innerHTML = ''
  })

  it('AC21 3질문을 마치기 전에는 말풍선이 없다', async () => {
    ;({ wrapper } = await mountAt('/dashboard', {
      welcomeDoneAt: null,
      hasProject: null,
      coachSeen: [],
    }))
    expect(bubble()).toBeNull()
  })

  it('AC21 핵심 4개를 차례로 보이고 "다음"은 본 것으로 남긴다', async () => {
    ;({ wrapper } = await mountAt('/dashboard', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: [],
    }))
    expect(bubble().dataset.coachBubble).toBe('analyze-start')
    expect(bubble().textContent).toContain('처음 둘러보기 1/4')
    await click('coach-next')
    expect(onboardingApi.saveOnboarding).toHaveBeenLastCalledWith({ coachSeen: ['analyze-start'] })
    expect(bubble().dataset.coachBubble).toBe('map')
    await click('coach-next')
    await click('coach-next')
    expect(bubble().dataset.coachBubble).toBe('today-path')
    await click('coach-next')
    expect(bubble()).toBeNull()
  })

  it('AC21 "바로 해 보기"는 그 자리로 간다', async () => {
    ;({ wrapper } = await mountAt('/dashboard', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: ['analyze-start'],
    }))
    const link = document.querySelector('[data-coach="map"]')
    const go = vi.fn((e) => e.preventDefault())
    link.addEventListener('click', go)
    await click('coach-go')
    expect(go).toHaveBeenCalled()
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({
      coachSeen: ['analyze-start', 'map'],
    })
  })

  it('AC21 "그만 보기"는 핵심 4개를 본 것으로 하고 더는 띄우지 않는다', async () => {
    ;({ wrapper } = await mountAt('/dashboard', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: [],
    }))
    await click('coach-stop')
    expect(onboardingApi.saveOnboarding).toHaveBeenLastCalledWith({
      coachSeen: ['analyze-start', 'map', 'first-flow', 'today-path', 'off'],
    })
    expect(bubble()).toBeNull()
  })

  it('AC21 대시보드에 자리가 없는 핵심 key는 본 것으로 넘긴다', async () => {
    ;({ wrapper } = await mountAt(
      '/dashboard',
      {
        welcomeDoneAt: DONE,
        hasProject: true,
        coachSeen: ['analyze-start', 'first-flow', 'today-path'],
      },
      { withMap: false },
    ))
    expect(bubble()).toBeNull()
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({
      coachSeen: ['analyze-start', 'first-flow', 'today-path', 'map'],
    })
  })

  it('AC22 핵심 4개를 본 회원은 다른 화면을 처음 열 때 그 화면 말풍선 하나만 한 번 본다', async () => {
    const core = ['analyze-start', 'map', 'first-flow', 'today-path']
    ;({ wrapper } = await mountAt('/analyses/1/map', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: core,
    }))
    expect(bubble().dataset.coachBubble).toBe('map-room')
    expect(bubble().textContent).toContain('지도 방')
    // 뜨자마자 본 것으로 남긴다
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({ coachSeen: [...core, 'map-room'] })
    await click('coach-close')
    expect(bubble()).toBeNull()
  })

  it('AC22 핵심을 다 보기 전에는 다른 화면 말풍선을 띄우지 않는다', async () => {
    ;({ wrapper } = await mountAt('/analyses/1/map', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: [],
    }))
    expect(bubble()).toBeNull()
  })

  it('AC25 포커스가 말풍선으로 가고 대상과 aria-describedby로 이어지며 Esc로 닫히고 포커스가 대상으로 돌아온다', async () => {
    ;({ wrapper } = await mountAt('/dashboard', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: [],
    }))
    await nextTick()
    const box = bubble()
    expect(document.activeElement).toBe(box)
    const target = document.querySelector('[data-coach="analyze-start"]')
    const textId = target.getAttribute('aria-describedby')
    expect(document.getElementById(textId).textContent).toContain('GitHub 주소나 ZIP')
    expect(box.getAttribute('role')).toBe('dialog')
    box.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }))
    await flushPromises()
    expect(bubble()).toBeNull()
    expect(target.hasAttribute('aria-describedby')).toBe(false)
    expect(document.activeElement).toBe(target)
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({ coachSeen: ['analyze-start'] })
  })

  it('AC23 "도움말 다시 보기"는 본 기록을 지우고 대시보드 핵심 4개부터 다시 보인다', async () => {
    const core = ['analyze-start', 'map', 'first-flow', 'today-path', 'off']
    const r = await mountAt('/analyses/1/map', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: core,
    })
    wrapper = r.wrapper
    expect(bubble()).toBeNull()
    await click('restart')
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({ coachSeen: [] })
    expect(r.router.currentRoute.value.name).toBe('dashboard')
    await new Promise((res) => setTimeout(res, 5))
    await flushPromises()
    expect(bubble().dataset.coachBubble).toBe('analyze-start')
  })
})
