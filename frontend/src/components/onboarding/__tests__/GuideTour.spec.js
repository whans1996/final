import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { defineComponent, h } from 'vue'
import { createPinia, setActivePinia } from 'pinia'
import { RouterView, createMemoryHistory, createRouter } from 'vue-router'
import GuideTour from '@/components/onboarding/GuideTour.vue'
import GuideButton from '@/components/shell/GuideButton.vue'
import { resetGuideTour, useGuideTour } from '@/components/onboarding/useGuideTour'
import { resetCoachState } from '@/components/onboarding/useCoachMarks'
import { writeChosenProject } from '@/utils/chosenProject'
import { useAuthStore } from '@/stores/auth'
import * as analysesApi from '@/api/analyses'
import * as samplesApi from '@/api/samples'
import * as usersApi from '@/api/users'

vi.mock('@/api/onboarding', () => ({
  fetchOnboarding: vi.fn(async () => ({ welcomeDoneAt: null, hasProject: null, coachSeen: [] })),
  saveOnboarding: vi.fn(async () => ({ welcomeDoneAt: null, hasProject: null, coachSeen: [] })),
}))
vi.mock('@/api/analyses', () => ({ fetchFlowUnits: vi.fn() }))
vi.mock('@/api/samples', () => ({ fetchSamples: vi.fn() }))
vi.mock('@/api/users', () => ({ fetchInterviewReadiness: vi.fn() }))

const spot = (attrs, text) => ({ render: () => h('section', attrs, text) })
const other = spot({ 'data-page': 'other' }, '다른 화면')

function makeRouter() {
  const unit = spot({ 'data-stage-panel': '' }, '단계')
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: other },
      {
        path: '/dashboard',
        name: 'dashboard',
        component: spot({ 'data-section': 'continue-card' }),
      },
      {
        path: '/analyses/new',
        name: 'analysis-new',
        component: spot({ 'data-section': 'request-input' }),
      },
      {
        path: '/analyses/:id',
        name: 'analysis-detail',
        component: spot({ 'data-section': 'top-flows' }),
      },
      {
        path: '/analyses/:id/map',
        name: 'analysis-map',
        component: spot({ 'data-coach': 'map-room' }),
      },
      { path: '/analyses/:id/learn/:unitId', name: 'analysis-learn-unit', component: unit },
      { path: '/try', component: unit },
      {
        path: '/review',
        component: {
          render() {
            return h('section', this.$route.query.tab ? {} : { 'data-coach': 'review-today' })
          },
        },
      },
      { path: '/other', component: other },
    ],
  })
}
const Shell = defineComponent({
  render: () => h('main', { id: 'main' }, [h(GuideButton), h(RouterView), h(GuideTour, FAST)]),
})
const FAST = { tries: 3, interval: 1 }

const settle = async () => {
  for (let i = 0; i < 3; i += 1) {
    await flushPromises()
    await new Promise((r) => setTimeout(r, 3))
  }
}
const bubble = () => document.querySelector('[data-coach-bubble]')
const click = async (action) => {
  document.querySelector(`[data-action="${action}"]`).click()
  await settle()
}

let wrapper
async function mountAt(path, { member = true } = {}) {
  const pinia = createPinia()
  setActivePinia(pinia)
  if (member)
    useAuthStore().setSession({
      accessToken: 'access-1',
      user: { id: 7, nickname: '새싹', level: 'BEGINNER', role: 'USER' },
    })
  const router = makeRouter()
  router.push(path)
  await router.isReady()
  wrapper = mount(Shell, { global: { plugins: [pinia, router] }, attachTo: document.body })
  await settle()
  return router
}

describe('GuideTour 따라가는 도움말 (UX-17 AC34)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    sessionStorage.clear()
    localStorage.clear()
    resetGuideTour()
    resetCoachState()
    usersApi.fetchInterviewReadiness.mockResolvedValue({
      projects: [
        { projectId: 1, analysisId: 11, analysisStatus: 'DONE' },
        { projectId: 2, analysisId: 22, analysisStatus: 'DONE' },
      ],
    })
    analysesApi.fetchFlowUnits.mockResolvedValue({ units: [{ id: 5, stepCount: 4 }] })
    samplesApi.fetchSamples.mockResolvedValue([{ analysisId: 8 }])
  })
  afterEach(() => {
    wrapper?.unmount()
    document.body.innerHTML = ''
  })

  it('UX-17 AC34 헤더 단추를 누르면 다음·이전으로 화면을 옮겨 다니며 끝까지 보여 준다', async () => {
    const router = await mountAt('/other')
    await click('open-guide')
    const seen = []
    for (;;) {
      expect(bubble()).not.toBeNull()
      seen.push([
        bubble().dataset.coachBubble.replace('guide-', ''),
        router.currentRoute.value.path,
      ])
      if (seen.length === 9) break
      await click('coach-next')
    }
    expect(seen).toEqual([
      ['today', '/dashboard'],
      ['request', '/analyses/new'],
      ['overview', '/analyses/11'],
      ['map', '/analyses/11/map'],
      ['read', '/analyses/11/learn/5'],
      ['check', '/analyses/11/learn/5'],
      ['explain', '/analyses/11/learn/5'],
      ['interview', '/analyses/11/learn/5'],
      ['review', '/review'],
    ])
    expect(bubble().querySelector('[data-field="coach-step"]').textContent).toContain('9/9')
    await click('coach-prev')
    expect(router.currentRoute.value.fullPath).toBe('/analyses/11/learn/5?stage=interview')
    await click('coach-next')
    expect(document.querySelector('[data-action="coach-next"]').textContent).toContain('끝내기')
    await click('coach-next')
    expect(bubble()).toBeNull()
    expect(sessionStorage.getItem('vibenote.guide')).toBeNull()
  })

  it('UX-17 AC34 짚은 칸이 다른 칸으로 바뀌면(프로젝트 고르기 → 이어서 하기) 새 칸을 다시 짚는다', async () => {
    await mountAt('/dashboard')
    await click('open-guide')
    const old = document.querySelector('[data-section="continue-card"]')
    expect(old.hasAttribute('data-coach-active')).toBe(true)
    const fresh = document.createElement('section')
    fresh.dataset.section = 'continue-card'
    old.replaceWith(fresh)
    await settle()
    expect(fresh.hasAttribute('data-coach-active')).toBe(true)
    expect(bubble()).not.toBeNull()
  })

  it('UX-17 AC34 준비하는 사이 로그아웃되면 준비 중에 멈추지 않고 단추를 다시 쓸 수 있다', async () => {
    await mountAt('/dashboard')
    let answer
    usersApi.fetchInterviewReadiness.mockReturnValueOnce(new Promise((r) => (answer = r)))
    await click('open-guide')
    expect(useGuideTour().preparing.value).toBe(true)
    useAuthStore().clear()
    answer({ projects: [] })
    await settle()
    expect(useGuideTour().preparing.value).toBe(false)
    expect(bubble()).toBeNull()
  })

  it('UX-17 AC34 준비하는 사이 다른 화면으로 가면 끌어오지 않고 "이어서 보기"로 시작한다', async () => {
    let answer
    usersApi.fetchInterviewReadiness.mockReturnValue(new Promise((r) => (answer = r)))
    const router = await mountAt('/dashboard')
    useGuideTour().start()
    await settle()
    await router.push('/other')
    answer({ projects: [] })
    await settle()

    expect(router.currentRoute.value.path).toBe('/other')
    expect(bubble()).toBeNull()
    await click('guide-resume')
    expect(router.currentRoute.value.path).toBe('/dashboard')
    expect(bubble()).not.toBeNull()
  })

  it('UX-17 AC34 "건너뛰기"를 누르면 그 자리에서 끝난다', async () => {
    const router = await mountAt('/other')
    await click('open-guide')
    expect(document.querySelector('[data-action="coach-stop"]').textContent).toContain('건너뛰기')
    await click('coach-stop')
    expect(bubble()).toBeNull()
    expect(useGuideTour().tour.value).toBeNull()
    expect(router.currentRoute.value.path).toBe('/dashboard')
  })

  it('UX-17 AC34 대시보드에서 고른 프로젝트가 있으면 그 분석으로 보여 준다', async () => {
    await mountAt('/other')
    writeChosenProject(7, 2, [{ projectId: 2, analysisId: 22, analysisStatus: 'DONE' }])
    await click('open-guide')
    expect(useGuideTour().tour.value.ctx).toMatchObject({ own: true, analysisId: 22, unitId: 5 })
  })

  it('UX-17 AC34 비회원은 공개 샘플로 보여 주고 회원 화면 단계는 없다', async () => {
    const router = await mountAt('/', { member: false })
    await click('open-guide')
    expect(useGuideTour().steps.value.map((s) => s.key)).toEqual([
      'overview',
      'map',
      'read',
      'check',
      'explain',
      'interview',
    ])
    await click('coach-next')
    await click('coach-next')
    expect(router.currentRoute.value.fullPath).toBe('/try?analysis=8&unit=5&stage=read')
    expect(usersApi.fetchInterviewReadiness).not.toHaveBeenCalled()
  })

  it('UX-17 AC34 도중에 다른 화면으로 가면 멈추고 "이어서 보기"로 돌아온다', async () => {
    const router = await mountAt('/other')
    await click('open-guide')
    await router.push('/other')
    await settle()
    expect(bubble()).toBeNull()
    expect(router.currentRoute.value.path).toBe('/other')
    await click('guide-resume')
    expect(router.currentRoute.value.path).toBe('/dashboard')
    expect(bubble()).not.toBeNull()
  })

  const goTo = async (key) => {
    const guide = useGuideTour()
    while (guide.step.value.key !== key) {
      guide.next()
      await settle()
    }
  }

  it('UX-17 AC34 같은 주소에서 학습 단계만 바꿔도 멈추고, 서랍을 여는 것은 멈추지 않는다', async () => {
    const router = await mountAt('/dashboard')
    await click('open-guide')
    await goTo('read')
    await router.push({ query: { stage: 'read', drawer: 'chat' } })
    await settle()
    expect(bubble()).not.toBeNull()

    await router.push({ query: { stage: 'interview' } })
    await settle()
    expect(bubble()).toBeNull()
    expect(router.currentRoute.value.query.stage).toBe('interview')
    await click('guide-resume')
    expect(router.currentRoute.value.query.stage).toBe('read')
    expect(bubble()).not.toBeNull()
  })

  it('UX-17 AC34 탭을 바꿔 짚던 칸이 없어지면 다른 화면에 옛 설명을 붙이지 않고 멈춘다', async () => {
    const router = await mountAt('/dashboard')
    await click('open-guide')
    await goTo('review')
    await router.push({ query: { tab: 'wrong' } })
    await settle()
    expect(bubble()).toBeNull()
    expect(document.querySelector('[data-action="guide-resume"]')).not.toBeNull()
  })

  it('UX-17 AC34 멈춘 채 새로고침해도 보던 화면에서 끌어내지 않는다', async () => {
    await mountAt('/other')
    await click('open-guide')
    wrapper.unmount()
    resetGuideTour()
    let router = await mountAt('/other')
    expect(router.currentRoute.value.path).toBe('/other')
    expect(bubble()).toBeNull()
    expect(document.querySelector('[data-action="guide-resume"]').textContent).toContain('1/9')
    // 그 단계의 화면에서 새로고침했으면 바로 이어서 보인다 (쿼리도 그대로)
    wrapper.unmount()
    resetGuideTour()
    router = await mountAt('/dashboard?job=BACKEND')
    expect(bubble()).not.toBeNull()
    expect(router.currentRoute.value.fullPath).toBe('/dashboard?job=BACKEND')
  })

  it('UX-17 AC34 다른 회원이 남긴 도움말은 이어 가지 않는다', async () => {
    sessionStorage.setItem(
      'vibenote.guide',
      JSON.stringify({ owner: 99, index: 2, ctx: { member: true, analysisId: 1, unitId: 1 } }),
    )
    await mountAt('/other')
    expect(document.querySelector('[data-section="guide-paused"]')).toBeNull()
    expect(sessionStorage.getItem('vibenote.guide')).toBeNull()
  })
})
