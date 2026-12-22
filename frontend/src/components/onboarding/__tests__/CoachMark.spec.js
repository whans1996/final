import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { defineComponent, h, nextTick } from 'vue'
import { createPinia, setActivePinia } from 'pinia'
import { RouterView, createMemoryHistory, createRouter } from 'vue-router'
import CoachHost from '@/components/onboarding/CoachHost.vue'
import { resetCoachState, useCoachMarks } from '@/components/onboarding/useCoachMarks'
import { useCoachRestart } from '@/components/onboarding/useCoachRestart'
import { useAuthStore } from '@/stores/auth'
import * as onboardingApi from '@/api/onboarding'

vi.mock('@/api/onboarding')

const DONE = '2026-12-22T09:00:00'

// 늦게 그려지는 자리를 테스트가 직접 연다 (실제 시간에 기대지 않게)
const late = { open: null }

const Dashboard = defineComponent({
  props: {
    withMap: { type: Boolean, default: true },
    /** 분석 시작 자리가 늦게 그려진다 (학습 현황을 받은 뒤) */
    late: { type: Boolean, default: false },
  },
  data() {
    return { ready: !this.late }
  },
  mounted() {
    late.open = () => (this.ready = true)
  },
  render() {
    // 실제 대시보드처럼 자리를 다 그린 뒤에 data-coach-ready를 단다
    return h('div', { 'data-coach-ready': this.ready ? '' : undefined }, [
      this.ready
        ? h(
            'a',
            { href: '/analyses/new', 'data-coach': 'analyze-start', 'data-spot': 'first' },
            '분석 시작',
          )
        : null,
      this.ready
        ? h('a', { href: '/analyses/new', 'data-coach': 'analyze-start' }, '첫 여정: 분석 시작')
        : null,
      this.withMap ? h('a', { href: '/analyses/1/map', 'data-coach': 'map' }, '지도 보기') : null,
      h('a', { href: '/analyses/1/learn', 'data-coach': 'first-flow' }, '첫 흐름 읽기'),
      h('section', { 'data-coach': 'today-path', tabindex: '-1' }, '오늘의 길'),
    ])
  },
})
// 분석 상세처럼 조회가 끝나야 방을 그리는 화면 (테스트가 slow.open()으로 연다)
const slow = { open: null }
const MapRoom = defineComponent({
  data() {
    return { ready: !this.$route.query.slow }
  },
  mounted() {
    slow.open = () => (this.ready = true)
  },
  render() {
    return this.ready
      ? h('div', [
          h('a', { href: '/analyses/new', 'data-coach': 'analyze-start' }, '기능 지도의 분석 칸'),
          h('h2', { 'data-coach': 'map-room', tabindex: '-1' }, '지도 방'),
          h('p', { 'data-coach': 'custom-tip', 'data-coach-text': '직접 단 글' }, '덤'),
        ])
      : h('p', '불러오는 중…')
  },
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
  props: { tries: { type: Number, default: 2 }, interval: { type: Number, default: 1 } },
  setup(props) {
    const restart = useCoachRestart()
    return () =>
      h('div', [
        h('button', { 'data-action': 'restart', onClick: restart }, '도움말 다시 보기'),
        h(RouterView),
        h(CoachHost, { tries: props.tries, interval: props.interval }),
      ])
  },
})

const settle = async (ms = 5) => {
  await flushPromises()
  await new Promise((r) => setTimeout(r, ms))
  await flushPromises()
}

async function mountAt(
  path,
  onboarding,
  dashboardProps,
  { userId = 7, tries = 2, interval = 1 } = {},
) {
  onboardingApi.fetchOnboarding.mockResolvedValue(onboarding)
  // BE처럼: 보낸 key는 이미 본 것에 더하고, 빈 배열이면 모두 지운다
  let server = { ...onboarding }
  onboardingApi.saveOnboarding.mockImplementation(async (patch) => {
    server = {
      ...server,
      ...(patch.welcomeDone ? { welcomeDoneAt: server.welcomeDoneAt ?? DONE } : {}),
      ...('coachSeen' in patch
        ? {
            coachSeen: patch.coachSeen.length
              ? [...new Set([...server.coachSeen, ...patch.coachSeen])]
              : [],
          }
        : {}),
    }
    return server
  })
  const pinia = createPinia()
  setActivePinia(pinia)
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: userId, nickname: '새싹', level: 'BEGINNER', role: 'USER' },
  })
  const router = makeRouter(dashboardProps)
  router.push(path)
  await router.isReady()
  const wrapper = mount(Shell, {
    props: { tries, interval },
    global: { plugins: [pinia, router] },
    attachTo: document.body,
  })
  await settle()
  return { wrapper, router }
}

const bubble = () => document.querySelector('[data-coach-bubble]')
const click = async (action) => {
  document.querySelector(`[data-action="${action}"]`).click()
  await settle()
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
    expect(bubble().querySelector('[data-field="coach-step"]').textContent).toContain('1/4')
    // 같은 key 자리가 둘이면 화면에서 먼저 나오는 곳(첫 홈의 기능 지도)을 가리킨다 (FR-1-ui 10절)
    expect(document.querySelector('[data-coach-active]').dataset.spot).toBe('first')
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
    // 새로 본 key만 보낸다 (BE가 더한다)
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({ coachSeen: ['map'] })
  })

  it('AC21 링크가 아닌 자리(오늘의 길)의 "바로 해 보기"는 안의 버튼을 누르지 않고 그 자리로 포커스를 옮긴다', async () => {
    ;({ wrapper } = await mountAt('/dashboard', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: ['analyze-start', 'map', 'first-flow'],
    }))
    const section = document.querySelector('[data-coach="today-path"]')
    const inner = document.createElement('button')
    const pressed = vi.fn()
    inner.addEventListener('click', pressed)
    section.appendChild(inner)
    await click('coach-go')
    expect(pressed).not.toHaveBeenCalled()
    expect(document.activeElement).toBe(section)
    expect(bubble()).toBeNull()
  })

  it('AC21 앞 차례 자리가 늦게 그려져도(학습 현황이 늦거나 실패) 차례를 건너뛰지 않고, 본 것으로 저장하지도 않고 기다린다', async () => {
    ;({ wrapper } = await mountAt(
      '/dashboard',
      { welcomeDoneAt: DONE, hasProject: true, coachSeen: [] },
      { late: true },
    ))
    // 오늘의 길 자리는 이미 있지만 1번(분석 시작)이 그려질 때까지 띄우지 않는다.
    // 찾는 횟수(2번)가 다 지나도 대시보드가 다 그려지기 전에는 자리 없는 key를 본 것으로 넘기지 않는다 (reviewer)
    await settle(40)
    expect(bubble()).toBeNull()
    expect(onboardingApi.saveOnboarding).not.toHaveBeenCalled()
    late.open()
    await vi.waitFor(() => expect(bubble()?.dataset.coachBubble).toBe('analyze-start'), {
      timeout: 10000,
    })
    expect(onboardingApi.saveOnboarding).not.toHaveBeenCalled()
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
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({ coachSeen: ['map'] })
  })

  it('AC21·AC22 늦게 온 앞 저장의 응답이 그사이 남긴 "그만 보기"를 지우지 않는다 (Codex 리뷰)', async () => {
    const core = ['analyze-start', 'map', 'first-flow', 'today-path']
    const r = await mountAt('/analyses/new', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: core,
    })
    wrapper = r.wrapper
    // 화면 말풍선이 뜨며 보낸 저장(map-room)의 응답이 늦는다
    let release
    onboardingApi.saveOnboarding.mockImplementationOnce(
      () => new Promise((resolve) => (release = resolve)),
    )
    await r.router.push('/analyses/1/map')
    await settle()
    expect(bubble().dataset.coachBubble).toBe('map-room')
    // 그사이 "그만 보기": 이 응답이 먼저 온다
    await click('coach-stop')
    expect(bubble()).toBeNull()
    // 늦게 온 앞 응답에는 off가 없다
    release({ welcomeDoneAt: DONE, hasProject: true, coachSeen: [...core, 'map-room'] })
    await settle()
    // 그만 본 것이 남아 이 화면의 다른 말풍선(custom-tip)도 다른 화면에서도 다시 뜨지 않는다
    expect(useCoachMarks().isSeen('off')).toBe(true)
    expect(useCoachMarks().active.value).toBe(false)
    expect(bubble()).toBeNull()
    // 잠깐이라도 다음 말풍선(custom-tip)을 띄워 본 것으로 저장하지 않았다
    expect(onboardingApi.saveOnboarding).not.toHaveBeenCalledWith({ coachSeen: ['custom-tip'] })
  })

  it('AC23 "도움말 다시 보기" 전에 보낸 저장의 응답이 늦게 와도 지운 기록을 되살리지 않는다 (Codex 리뷰)', async () => {
    const core = ['analyze-start', 'map', 'first-flow', 'today-path']
    const r = await mountAt('/analyses/new', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: core,
    })
    wrapper = r.wrapper
    let release
    onboardingApi.saveOnboarding.mockImplementationOnce(
      () => new Promise((resolve) => (release = resolve)),
    )
    await r.router.push('/analyses/1/map')
    await settle()
    expect(bubble().dataset.coachBubble).toBe('map-room')
    await click('coach-close')
    await click('restart')
    expect(r.router.currentRoute.value.name).toBe('dashboard')
    expect(bubble().dataset.coachBubble).toBe('analyze-start')
    release({ welcomeDoneAt: DONE, hasProject: true, coachSeen: [...core, 'map-room'] })
    await settle()
    // 지운 뒤에 온 앞 응답은 버린다: 핵심 2번부터 다시 남아 있고 지도 방 말풍선도 다시 볼 수 있다
    expect(useCoachMarks().coreDone.value).toBe(false)
    expect(useCoachMarks().isSeen('map')).toBe(false)
    expect(useCoachMarks().isSeen('map-room')).toBe(false)
  })

  it('AC21 자리가 없는 핵심 key는 기다리지 않고 바로 넘겨 다음 차례를 보인다', async () => {
    ;({ wrapper } = await mountAt(
      '/dashboard',
      { welcomeDoneAt: DONE, hasProject: true, coachSeen: [] },
      { withMap: false },
      { tries: 4000, interval: 1000 },
    ))
    await click('coach-next')
    // 지도 칸을 이미 끝낸 회원: 2번을 4초 기다리지 않고 3번으로 간다
    expect(bubble().dataset.coachBubble).toBe('first-flow')
    expect(bubble().querySelector('[data-field="coach-step"]').textContent).toContain('3/4')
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
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({ coachSeen: ['map-room'] })
    await click('coach-close')
    expect(bubble()).toBeNull()
  })

  it('AC22·AC25 쿼리만 바뀌면(탭·서랍) 말풍선을 내리지 않고, 내려갈 때 다른 곳에 있는 포커스를 끌어오지 않는다', async () => {
    const r = await mountAt('/analyses/1/map', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: ['analyze-start', 'map', 'first-flow', 'today-path'],
    })
    wrapper = r.wrapper
    expect(bubble().dataset.coachBubble).toBe('map-room')
    // 말풍선이 뜬 채 화면의 다른 버튼(탭·서랍 열기)을 쓴다
    const tab = document.createElement('button')
    document.body.appendChild(tab)
    tab.focus()
    await r.router.push('/analyses/1/map?drawer=ask')
    await settle()
    expect(bubble()?.dataset.coachBubble).toBe('map-room')
    expect(document.activeElement).toBe(tab)
    // 다른 화면으로 가면 내려가지만 포커스는 쓰던 곳에 둔다
    await r.router.push('/analyses/new')
    await settle()
    expect(bubble()).toBeNull()
    expect(document.activeElement).toBe(tab)
  })

  it('AC25 제목 자리(링크·버튼 아님)로 포커스를 돌려줄 때 단 tabindex는 포커스가 떠나면 지운다', async () => {
    ;({ wrapper } = await mountAt('/analyses/1/map', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: ['analyze-start', 'map', 'first-flow', 'today-path', 'map-room'],
    }))
    // 요소에 직접 글을 단 자리(p, tabindex 없음)의 말풍선
    expect(bubble().dataset.coachBubble).toBe('custom-tip')
    const spot = document.querySelector('[data-coach="custom-tip"]')
    await click('coach-close')
    expect(document.activeElement).toBe(spot)
    spot.blur()
    expect(spot.hasAttribute('tabindex')).toBe(false)
  })

  it('AC22 새로 본 key만 보내고, 먼저 온 다른 저장의 응답이 아직 저장 중인 key를 빼먹어도 다시 띄우지 않는다', async () => {
    const core = ['analyze-start', 'map', 'first-flow', 'today-path']
    const r = await mountAt('/analyses/new', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: core,
    })
    wrapper = r.wrapper
    // 첫 화면 말풍선(map-room)의 저장이 늦는다
    let release
    onboardingApi.saveOnboarding.mockImplementationOnce(
      () => new Promise((resolve) => (release = resolve)),
    )
    await r.router.push('/analyses/1/map')
    await settle()
    expect(bubble().dataset.coachBubble).toBe('map-room')
    expect(onboardingApi.saveOnboarding).toHaveBeenLastCalledWith({ coachSeen: ['map-room'] })
    await click('coach-close')
    // 그사이 다음 말풍선(custom-tip)의 저장이 먼저 끝난다: 응답에는 map-room이 아직 없다
    await r.router.push('/analyses/new')
    await settle()
    await r.router.push('/analyses/2/map')
    await settle()
    expect(bubble().dataset.coachBubble).toBe('custom-tip')
    expect(onboardingApi.saveOnboarding).toHaveBeenLastCalledWith({ coachSeen: ['custom-tip'] })
    await click('coach-close')
    await r.router.push('/analyses/new')
    await settle()
    await r.router.push('/analyses/3/map')
    await settle()
    expect(bubble()).toBeNull()
    release({ welcomeDoneAt: DONE, hasProject: true, coachSeen: [...core, 'map-room'] })
    await settle()
    expect(bubble()).toBeNull()
  })

  it('AC22 화면이 찾는 횟수보다 늦게 그려져도(분석 상세 조회) 자리가 생기면 그 화면 말풍선을 띄운다 (Codex 리뷰)', async () => {
    ;({ wrapper } = await mountAt('/analyses/1/map?slow=1', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: ['analyze-start', 'map', 'first-flow', 'today-path'],
    }))
    // 찾는 횟수(2번)는 이미 지났다
    await settle(20)
    expect(bubble()).toBeNull()
    slow.open()
    await vi.waitFor(() => expect(bubble()?.dataset.coachBubble).toBe('map-room'), {
      timeout: 5000,
    })
  })

  it('AC21·AC22 핵심을 다 보기 전에는 다른 화면에서 말풍선을 띄우지 않는다 (핵심 자리가 그 화면에 있어도)', async () => {
    ;({ wrapper } = await mountAt('/analyses/1/map', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: [],
    }))
    expect(bubble()).toBeNull()
  })

  it('AC25 포커스가 말풍선(제목)으로 가고 대상과 aria-describedby로 이어지며 Esc는 이번만 닫고 포커스가 대상으로 돌아온다', async () => {
    const r = await mountAt('/dashboard', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: [],
    })
    wrapper = r.wrapper
    await nextTick()
    const box = bubble()
    expect(box.getAttribute('role')).toBe('dialog')
    expect(box.getAttribute('aria-modal')).toBe('false')
    expect(box.contains(document.activeElement)).toBe(true)
    expect(document.activeElement.id).toBe(box.getAttribute('aria-labelledby'))
    const target = document.querySelector('[data-coach-active]')
    const textId = target.getAttribute('aria-describedby')
    expect(textId).toBe(box.getAttribute('aria-describedby'))
    expect(document.getElementById(textId).textContent).toContain('GitHub 주소나 ZIP')
    document.activeElement.dispatchEvent(
      new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }),
    )
    await flushPromises()
    expect(bubble()).toBeNull()
    expect(target.hasAttribute('aria-describedby')).toBe(false)
    expect(target.hasAttribute('data-coach-active')).toBe(false)
    expect(document.activeElement).toBe(target)
    // Esc는 "그만 보기"가 아니다: 본 것으로 남기지 않아 다음에 다시 보인다 (FR-1-ui 5.1)
    expect(onboardingApi.saveOnboarding).not.toHaveBeenCalled()
    await r.router.push('/analyses/1/map')
    await settle()
    await r.router.push('/dashboard')
    await settle()
    expect(bubble().dataset.coachBubble).toBe('analyze-start')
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
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({ welcomeDone: true, coachSeen: [] })
    expect(r.router.currentRoute.value.name).toBe('dashboard')
    await settle()
    expect(bubble().dataset.coachBubble).toBe('analyze-start')
  })

  it('AC23 대시보드에서 눌러도(주소가 안 바뀌어도) 바로 핵심 4개부터 다시 보인다', async () => {
    ;({ wrapper } = await mountAt('/dashboard', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: ['analyze-start', 'map', 'first-flow', 'today-path'],
    }))
    expect(bubble()).toBeNull()
    await click('restart')
    expect(bubble().dataset.coachBubble).toBe('analyze-start')
  })

  it('AC23 3질문 기록이 없는 예전 회원도 "도움말 다시 보기"를 누르면 핵심 4개를 본다', async () => {
    ;({ wrapper } = await mountAt('/dashboard', {
      welcomeDoneAt: null,
      hasProject: null,
      coachSeen: [],
    }))
    expect(bubble()).toBeNull()
    await click('restart')
    expect(bubble().dataset.coachBubble).toBe('analyze-start')
  })

  it('AC26 다른 회원으로 바뀌면 앞 회원의 기록을 쓰지 않고 다시 받는다', async () => {
    const r = await mountAt('/analyses/1/map', {
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: ['analyze-start', 'map', 'first-flow', 'today-path', 'off'],
    })
    wrapper = r.wrapper
    expect(onboardingApi.fetchOnboarding).toHaveBeenCalledTimes(1)
    useAuthStore().setSession({
      accessToken: 'access-2',
      user: { id: 8, nickname: '다른', level: 'BEGINNER', role: 'USER' },
    })
    onboardingApi.fetchOnboarding.mockResolvedValue({
      welcomeDoneAt: DONE,
      hasProject: false,
      coachSeen: [],
    })
    await r.router.push('/dashboard')
    await settle()
    expect(onboardingApi.fetchOnboarding).toHaveBeenCalledTimes(2)
    expect(bubble().dataset.coachBubble).toBe('analyze-start')
  })
})

describe('useCoachMarks 응답 순서 (FR-1b AC23, Codex 리뷰)', () => {
  beforeEach(() => {
    resetCoachState()
    vi.clearAllMocks()
    setActivePinia(createPinia())
    useAuthStore().setSession({
      accessToken: 'access-1',
      user: { id: 7, nickname: '새싹', level: 'BEGINNER', role: 'USER' },
    })
  })

  it('AC23 첫 조회가 "도움말 다시 보기"보다 늦게 와도 예전(그만 보기) 기록으로 덮어쓰지 않는다', async () => {
    let release
    onboardingApi.fetchOnboarding.mockImplementationOnce(
      () => new Promise((resolve) => (release = resolve)),
    )
    onboardingApi.saveOnboarding.mockResolvedValueOnce({
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: [],
    })
    const coach = useCoachMarks()
    const loaded = coach.load()
    await coach.restart()
    expect(coach.active.value).toBe(true)
    release({ welcomeDoneAt: DONE, hasProject: true, coachSeen: ['analyze-start', 'off'] })
    await loaded
    expect(coach.active.value).toBe(true)
    expect(coach.isSeen('analyze-start')).toBe(false)
    // 다시 받아도 최신 기록이다
    expect((await coach.load()).coachSeen).toEqual([])
  })

  it('AC21 첫 조회보다 본 것 저장이 먼저 끝나면 늦게 온 조회가 그 기록을 지우지 않는다', async () => {
    let release
    onboardingApi.fetchOnboarding.mockImplementationOnce(
      () => new Promise((resolve) => (release = resolve)),
    )
    onboardingApi.saveOnboarding.mockResolvedValueOnce({
      welcomeDoneAt: DONE,
      hasProject: true,
      coachSeen: ['map-room'],
    })
    const coach = useCoachMarks()
    const loaded = coach.load()
    await coach.markSeen('map-room')
    release({ welcomeDoneAt: DONE, hasProject: true, coachSeen: [] })
    await loaded
    expect(coach.isSeen('map-room')).toBe(true)
  })
})
