import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import App from '@/App.vue'
import AnalysisListView from '@/views/AnalysisListView.vue'
import * as analysesApi from '@/api/analyses'
import { useAuthStore } from '@/stores/auth'
import { authGuard, routes } from '@/router'
import { apiError, mountAt } from './viewTestUtils'
import {
  REDUCED,
  mockIntersectionObserver,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/analyses')

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })
}

function item(partial) {
  return {
    id: 42,
    title: 'todo-app',
    projectName: 'todo-app',
    sourceType: 'ZIP',
    level: 'JUNIOR',
    status: 'DONE',
    progress: 100,
    isPublic: false,
    memo: null,
    createdAt: '2026-11-24T14:20:00+09:00',
    ...partial,
  }
}

function page(items, { page = 1, total = items.length } = {}) {
  return { items, page, size: 20, total }
}

// App을 띄운 채 두면 그 안의 확인창이 뒤 테스트의 askConfirm을 받는다
const apps = []
afterEach(() => apps.splice(0).forEach((app) => app.unmount()))

async function mountList() {
  const mounted = await mountAt(AnalysisListView, '/analyses', { beforeNavigate: login })
  await flushPromises()
  return mounted
}

describe('AnalysisListView (F-05a AC16)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC16 로그인하지 않았으면 인증 가드가 로그인 화면으로 보낸다', () => {
    const route = routes.find((r) => r.path === '/analyses')
    const to = { meta: route.meta, fullPath: '/analyses' }

    expect(authGuard(to, { isLoggedIn: false })).toEqual({
      name: 'login',
      query: { redirect: '/analyses' },
    })
  })

  it('AC16 내 분석을 카드로 보여 준다 (제목, 수준, 상태 배지, 진행 중이면 진행률, 요청일)', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(
      page([
        item({ id: 43, title: 'shop-api', level: 'SENIOR', status: 'SELECTING', progress: 25 }),
        item({ id: 42 }),
      ]),
    )

    const { wrapper } = await mountList()

    expect(analysesApi.fetchAnalyses).toHaveBeenCalledWith(
      { page: 1, size: 20 },
      { signal: expect.any(AbortSignal) },
    )
    const cards = wrapper.findAll('[data-analysis-id]')
    expect(cards).toHaveLength(2)
    expect(cards[0].text()).toContain('shop-api')
    expect(cards[0].text()).toContain('숙련')
    expect(cards[0].text()).toContain('중요한 파일 고르는 중')
    expect(cards[0].find('[role="progressbar"]').attributes('aria-valuenow')).toBe('25')
    expect(cards[0].text()).toContain('2026.11.24')
    expect(cards[1].text()).toContain('todo-app')
    expect(cards[1].text()).toContain('분석 완료')
    expect(cards[1].find('[role="progressbar"]').exists()).toBe(false)
  })

  it('AC16 카드를 누르면 /analyses/{id}로 간다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(page([item({ id: 42 })]))

    const { wrapper } = await mountList()

    expect(wrapper.find('[data-analysis-id="42"]').attributes('href')).toBe('/analyses/42')
  })

  it('AC16 목록이 비면 안내와 첫 분석 요청하기 버튼을 보여 준다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(page([]))

    const { wrapper } = await mountList()

    expect(wrapper.text()).toContain('아직 분석이 없어요')
    const cta = wrapper.find('a[data-action="first-request"]')
    expect(cta.text()).toBe('첫 분석 요청하기')
    expect(cta.attributes('href')).toBe('/analyses/new')
  })

  it('AC16 불러오는 중에는 로딩 문구를, 실패하면 서버 메시지를 보여 준다', async () => {
    const message = '서버에서 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.'
    let reject
    analysesApi.fetchAnalyses.mockReturnValue(new Promise((_, r) => (reject = r)))

    const { wrapper } = await mountList()
    expect(wrapper.text()).toContain('불러오는 중')

    reject(apiError(500, { code: 'COMMON_500', message }))
    await flushPromises()
    expect(wrapper.find('[role="alert"] p').text()).toBe(message)
  })

  it('AC16 20개 넘으면 이전·다음 페이지로 이동한다', async () => {
    const first = Array.from({ length: 20 }, (_, i) => item({ id: 100 - i }))
    analysesApi.fetchAnalyses
      .mockResolvedValueOnce(page(first, { page: 1, total: 21 }))
      .mockResolvedValueOnce(page([item({ id: 80 })], { page: 2, total: 21 }))
      .mockResolvedValueOnce(page(first, { page: 1, total: 21 }))

    const { wrapper } = await mountList()
    const prev = () => wrapper.find('button[data-action="prev"]')
    const next = () => wrapper.find('button[data-action="next"]')

    expect(prev().attributes('disabled')).toBeDefined()
    expect(next().attributes('disabled')).toBeUndefined()

    await next().trigger('click')
    await flushPromises()
    expect(analysesApi.fetchAnalyses).toHaveBeenLastCalledWith(
      { page: 2, size: 20 },
      { signal: expect.any(AbortSignal) },
    )
    expect(wrapper.findAll('[data-analysis-id]')).toHaveLength(1)
    expect(next().attributes('disabled')).toBeDefined()

    await prev().trigger('click')
    await flushPromises()
    expect(analysesApi.fetchAnalyses).toHaveBeenLastCalledWith(
      { page: 1, size: 20 },
      { signal: expect.any(AbortSignal) },
    )
  })

  it('AC16 20개 이하면 페이지 이동 버튼을 보여 주지 않는다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(page([item({ id: 42 })]))

    const { wrapper } = await mountList()

    expect(wrapper.find('button[data-action="next"]').exists()).toBe(false)
  })

  // UX-8 AC41: 내 프로젝트 묶음에 내 프로젝트(/analyses)와 분석 요청(/analyses/new)이 따로 있어, 분석 요청 화면에서는 분석 요청이 지금 위치다
  it('AC16 AC41 로그인 메뉴(위쪽 메뉴·탭 줄, UX-18)에 내 프로젝트·분석 요청 링크가 있고 분석 요청 화면에서는 분석 요청이 강조된다', async () => {
    // /(랜딩)는 셸 없는 화면이라(LP-1 AC1) 회원 셸이 있는 화면에서 본다
    const { wrapper } = await mountAt(App, '/analyses/new', { beforeNavigate: login })
    apps.push(wrapper)
    await flushPromises()

    expect(
      wrapper.get('header a[data-nav-group="home"][aria-current="page"]').attributes('href'),
    ).toBe('/dashboard')
    const tabs = wrapper.findAll('nav[data-shell-tabs] a')
    expect(tabs.map((a) => a.attributes('href'))).toEqual(
      expect.arrayContaining(['/analyses', '/analyses/new']),
    )
    expect(wrapper.get('nav[data-shell-tabs] a[aria-current="page"]').text()).toBe('분석 요청')
  })

  it('AC16 비로그인 헤더에는 분석 링크가 없다', async () => {
    // /(랜딩)·/login(NU-1h 2단)은 셸 없는 화면이라 비회원 셸이 있는 화면에서 본다
    const { wrapper } = await mountAt(App, '/terms')
    apps.push(wrapper)
    await flushPromises()

    expect(wrapper.find('header').text()).toContain('개념 카드')
    expect(wrapper.find('header').text()).not.toContain('내 분석')
  })
})

describe('AnalysisListView 공개 배지·메모 (F-19 AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC15 공개 분석에 "공개" 배지, 메모가 있으면 첫 줄을 보여 준다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(
      page([
        item({ id: 1, isPublic: true, memo: '\nJWT 필터 순서\n둘째 줄' }),
        item({ id: 2, isPublic: false, memo: null }),
      ]),
    )

    const { wrapper } = await mountList()

    const [pub, priv] = wrapper.findAll('[data-analysis-id]')
    expect(pub.find('[data-badge="public"]').text()).toBe('공개')
    expect(pub.find('[data-section="memo"]').text()).toBe('JWT 필터 순서')
    expect(priv.find('[data-badge="public"]').exists()).toBe(false)
    expect(priv.find('[data-section="memo"]').exists()).toBe(false)
  })

  it('WP-1 AC15 상세에서 공개 여부를 바꾸고 목록으로 돌아오면 새로고침 없이 다시 불러 배지가 바뀌어 있다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValueOnce(page([item({ id: 1, isPublic: false })]))
    const first = await mountList()
    expect(first.wrapper.find('[data-badge="public"]').exists()).toBe(false)
    first.wrapper.unmount() // 상세로 이동

    analysesApi.fetchAnalyses.mockResolvedValueOnce(page([item({ id: 1, isPublic: true })]))
    const back = await mountList() // 목록으로 돌아옴

    expect(analysesApi.fetchAnalyses).toHaveBeenCalledTimes(2)
    expect(back.wrapper.find('[data-badge="public"]').text()).toBe('공개')
  })

  it('AC15 제목이 없으면 프로젝트 이름, 그것도 없으면 "제목 없는 분석"을 보여 준다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(
      page([
        item({ id: 1, title: null, projectName: 'shop' }),
        item({ id: 2, title: null, projectName: null }),
      ]),
    )

    const { wrapper } = await mountList()

    const titles = wrapper.findAll('.title').map((t) => t.text())
    expect(titles).toEqual(['shop', '제목 없는 분석'])
  })
})

describe('AnalysisListView 프로젝트 진입 (P-1a 5절)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('UX-7 AC6 목록 머리에 "프로젝트별로 보기" 버튼이 없다 (상단 탭 "저장소별 버전"과 같은 곳)', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(page([item()]))

    const { wrapper } = await mountList()

    expect(wrapper.find('[data-action="by-project"]').exists()).toBe(false)
  })

  it('WP-12b AC22 다른 쪽을 부르다 실패하면 "다시 시도"가 그 쪽으로 다시 불러 목록을 보인다', async () => {
    const first = Array.from({ length: 20 }, (_, i) => item({ id: 100 - i }))
    analysesApi.fetchAnalyses
      .mockResolvedValueOnce(page(first, { page: 1, total: 21 }))
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류입니다.' }))
      .mockResolvedValueOnce(page([item({ id: 80 })], { page: 2, total: 21 }))
    const { wrapper } = await mountList()

    await wrapper.find('[data-action="next"]').trigger('click')
    await flushPromises()
    const alert = wrapper.find('[role="alert"]')
    expect(alert.find('p').text()).toBe('서버 오류입니다.')
    await alert
      .findAll('button')
      .find((b) => b.text() === '다시 시도')
      .trigger('click')
    await flushPromises()

    expect(analysesApi.fetchAnalyses).toHaveBeenLastCalledWith(
      { page: 2, size: 20 },
      expect.anything(),
    )
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.find('[data-analysis-id="80"]').exists()).toBe(true)
  })

  describe('WP-11 U6 검색·상태·쪽을 주소에 (AC4)', () => {
    async function mountQuery(path) {
      const mounted = await mountAt(AnalysisListView, path, { beforeNavigate: login })
      await flushPromises()
      return mounted
    }

    it('AC4 주소의 검색어·상태·쪽으로 부르고 입력칸에 채운다', async () => {
      analysesApi.fetchAnalyses.mockResolvedValue(page([item({ id: 7 })], { page: 2, total: 21 }))

      const { wrapper } = await mountQuery('/analyses?keyword=결제&status=DONE&page=2')

      expect(analysesApi.fetchAnalyses).toHaveBeenCalledWith(
        { page: 2, size: 20, keyword: '결제', status: 'DONE' },
        { signal: expect.any(AbortSignal) },
      )
      expect(wrapper.find('input[name="keyword"]').element.value).toBe('결제')
      expect(wrapper.get('[role="tab"][aria-selected="true"]').text()).toBe('완료')
    })

    it('AC4 검색하면 주소에 조건을 쓰고 1쪽부터 부른다', async () => {
      analysesApi.fetchAnalyses.mockResolvedValue(page([item({ id: 7 })]))
      const { wrapper, router } = await mountQuery('/analyses?page=3')

      await wrapper.find('input[name="keyword"]').setValue('  결제  ')
      await wrapper.find('form[role="search"]').trigger('submit')
      await flushPromises()

      expect(router.currentRoute.value.query).toEqual({ keyword: '결제' })
      expect(analysesApi.fetchAnalyses).toHaveBeenLastCalledWith(
        { page: 1, size: 20, keyword: '결제' },
        { signal: expect.any(AbortSignal) },
      )

      // UX-17: 상태는 알약 탭으로 거른다 (전체·완료·분석 중·실패)
      await wrapper
        .findAll('[role="tab"]')
        .find((t) => t.text() === '실패')
        .trigger('click')
      await flushPromises()
      expect(router.currentRoute.value.query).toEqual({ keyword: '결제', status: 'FAILED' })
    })

    it('AC4 쪽을 옮기면 주소에 남고, 상세에 갔다 뒤로 오면 같은 조건·쪽으로 다시 부른다', async () => {
      const first = Array.from({ length: 20 }, (_, i) => item({ id: 100 - i }))
      analysesApi.fetchAnalyses
        .mockResolvedValueOnce(page(first, { page: 1, total: 21 }))
        .mockResolvedValue(page([item({ id: 80 })], { page: 2, total: 21 }))
      const { wrapper, router } = await mountQuery('/analyses?status=RUNNING')

      await wrapper.find('button[data-action="next"]').trigger('click')
      await flushPromises()
      expect(router.currentRoute.value.query).toEqual({ status: 'RUNNING', page: '2' })

      await router.push('/analyses/80')
      await router.back()
      await flushPromises()
      await new Promise((r) => setTimeout(r, 0))
      await flushPromises()
      expect(analysesApi.fetchAnalyses).toHaveBeenLastCalledWith(
        { page: 2, size: 20, status: 'RUNNING' },
        { signal: expect.any(AbortSignal) },
      )
    })

    it('AC4 주소의 쪽이 마지막 쪽을 넘으면 마지막 쪽으로 옮긴다 (리뷰)', async () => {
      analysesApi.fetchAnalyses
        .mockResolvedValueOnce(page([], { page: 5, total: 21 }))
        .mockResolvedValue(page([item({ id: 80 })], { page: 2, total: 21 }))
      const { wrapper, router } = await mountQuery('/analyses?status=DONE&page=5')
      await flushPromises()

      expect(router.currentRoute.value.query).toEqual({ status: 'DONE', page: '2' })
      expect(analysesApi.fetchAnalyses).toHaveBeenLastCalledWith(
        { page: 2, size: 20, status: 'DONE' },
        { signal: expect.any(AbortSignal) },
      )
      expect(wrapper.findAll('[data-analysis-id]')).toHaveLength(1)
    })

    it('AC4 조건에 맞는 분석이 없으면 안내와 조건 지우기를 보이고, 누르면 조건을 지운다', async () => {
      analysesApi.fetchAnalyses.mockResolvedValue(page([]))
      const { wrapper, router } = await mountQuery('/analyses?keyword=없음')

      expect(wrapper.find('[data-section="no-match"]').text()).toContain(
        '조건에 맞는 분석이 없어요',
      )
      expect(wrapper.find('[data-action="first-request"]').exists()).toBe(false)

      await wrapper.find('[data-action="clear-filters"]').trigger('click')
      await flushPromises()
      expect(router.currentRoute.value.query).toEqual({})
    })
  })
})

describe('AnalysisListView 물음길 (NU-1e AC-E6)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    analysesApi.fetchAnalyses.mockResolvedValue(
      page([
        item({ id: 43, status: 'EXPLAINING', progress: 58, isPublic: true, memo: '발표 전에' }),
        item({ id: 42 }),
      ]),
    )
  })

  afterEach(restoreBrowserMocks)

  it('NU1e AC-E6 진행 중 행은 role=progressbar 막대 위로 빛 하나가 vn-glow-dot으로 흐르고, 끝난 행에는 막대가 없다', async () => {
    const { wrapper } = await mountList()

    const [running, done] = wrapper.findAll('[data-analysis-id]')
    const bar = running.get('[role="progressbar"]')
    expect(bar.attributes('aria-valuenow')).toBe('58')
    expect(bar.attributes('aria-label')).toBe('분석 진행률')
    const glows = wrapper.findAll('[data-role="progress-glow"]')
    expect(glows).toHaveLength(1)
    expect(glows[0].element.closest('svg').getAttribute('aria-hidden')).toBe('true')
    const style = glows[0].attributes('style')
    expect(style).toContain('vn-glow-dot')
    expect(style).toContain('infinite')
    expect(done.find('[role="progressbar"]').exists()).toBe(false)
  })

  it('NU1e AC-E6 목록이 화면 밖이면 빛이 멈추고 다시 들어오면 흐른다', async () => {
    const observers = mockIntersectionObserver()
    const { wrapper } = await mountList()

    const list = wrapper.get('ul[data-list="analyses"]')
    const io = observers.find((o) => o.targets.has(list.element))
    const glow = () => wrapper.get('[data-role="progress-glow"]').attributes('style')
    // 관찰 전(아직 콜백 없음)은 멈춤
    expect(glow()).toContain('paused')
    io.emit(true)
    await flushPromises()
    expect(glow()).not.toContain('paused')
    io.emit(false)
    await flushPromises()
    expect(glow()).toContain('paused')
  })

  it('NU1e AC-E6 동작 줄이기면 빛 없이 진행률 막대만 끝 상태로 보인다', async () => {
    mockMatchMedia(REDUCED)
    const { wrapper } = await mountList()

    expect(wrapper.get('[role="progressbar"]').attributes('aria-valuenow')).toBe('58')
    expect(wrapper.find('[data-role="progress-glow"]').exists()).toBe(false)
  })

  it('NU1e AC-E6 행 모양이 바뀌어도 기존 선택자(data-analysis-id·data-badge=public·memo·analysis-filters)를 그대로 둔다', async () => {
    const { wrapper } = await mountList()

    const running = wrapper.get('[data-analysis-id="43"]')
    expect(running.attributes('href')).toBe('/analyses/43')
    expect(running.get('[data-badge="public"]').text()).toBe('공개')
    expect(running.get('[data-section="memo"]').text()).toBe('발표 전에')
    expect(running.get('[data-status="badge"]').text()).toBe('설명 생성 중')
    expect(wrapper.find('[data-section="analysis-filters"]').exists()).toBe(true)
  })
})

describe('AnalysisListView 흐름 길 (UX-17 시안 Projects)', () => {
  beforeEach(() => vi.resetAllMocks())

  it('AC25 끝난 분석 중 맨 위 하나만 흐름 길을 펼치고, 흐름을 누르면 배우기 방 단원으로 간다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(
      page([item({ id: 43, status: 'QUIZ', progress: 90 }), item({ id: 42 }), item({ id: 41 })]),
    )
    analysesApi.fetchFlowUnits.mockResolvedValue({
      summary: { total: 2, explained: 1 },
      units: [
        { id: 5, title: '로그인', progress: { explained: true }, nextStage: 'DONE' },
        { id: 6, title: '회원가입', progress: {}, nextStage: 'READ' },
      ],
    })
    analysesApi.fetchFlowUnit.mockResolvedValue({
      steps: [
        { layer: 'controller', path: 'a/AuthController.java' },
        { layer: 'service', path: 'a/AuthService.java' },
      ],
    })

    const { wrapper } = await mountList()
    await flushPromises()

    expect(analysesApi.fetchFlowUnits).toHaveBeenCalledTimes(1)
    expect(analysesApi.fetchFlowUnits).toHaveBeenCalledWith(42)
    const rows = wrapper.findAll('[data-flow-route]')
    expect(rows.map((r) => r.attributes('data-state'))).toEqual(['done', 'now'])
    expect(rows[0].text()).toContain('설명할 수 있어요')
    expect(rows[1].text()).toContain('시작하기')
    expect(rows[1].attributes('href')).toBe('/analyses/42/learn/6')
    expect(rows[0].text().replaceAll('\u200b', '')).toContain('AuthService')
  })

  it('AC25 설명은 통과했어도 네 단계가 남았으면 대시보드처럼 그 흐름이 지금 흐름이다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(page([item({ id: 42 })]))
    analysesApi.fetchFlowUnits.mockResolvedValue({
      summary: { total: 2, explained: 1 },
      units: [
        { id: 5, title: '로그인', progress: { explained: true }, nextStage: 'READ' },
        { id: 6, title: '회원가입', progress: {}, nextStage: 'READ' },
      ],
    })
    analysesApi.fetchFlowUnit.mockResolvedValue({ steps: [] })

    const { wrapper } = await mountList()
    await flushPromises()

    const rows = wrapper.findAll('[data-flow-route]')
    expect(rows.map((r) => r.attributes('data-state'))).toEqual(['now', 'todo'])
    expect(rows[0].text()).toContain('이어서 · 읽기')
  })

  it('AC25 지금 흐름이 앞의 네 개 뒤에 있으면 마지막 줄에 그 흐름을 보인다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(page([item({ id: 42 })]))
    analysesApi.fetchFlowUnits.mockResolvedValue({
      summary: { total: 6, explained: 4 },
      units: [1, 2, 3, 4, 5, 6].map((id) => ({
        id,
        title: `흐름 ${id}`,
        progress: { explained: id < 5 },
        nextStage: id < 5 ? 'DONE' : 'READ',
      })),
    })
    analysesApi.fetchFlowUnit.mockResolvedValue({ steps: [] })

    const { wrapper } = await mountList()
    await flushPromises()

    const rows = wrapper.findAll('[data-flow-route]')
    expect(rows.map((r) => r.attributes('data-flow-route'))).toEqual(['1', '2', '3', '5'])
    expect(rows.at(-1).attributes('data-state')).toBe('now')
  })

  it('흐름을 못 불러와도 목록은 그대로다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(page([item({ id: 42 })]))
    analysesApi.fetchFlowUnits.mockRejectedValue(new Error('끊김'))

    const { wrapper } = await mountList()

    expect(wrapper.find('[data-analysis-id="42"]').exists()).toBe(true)
    expect(wrapper.find('[data-role="flow-routes"]').exists()).toBe(false)
  })
})

describe('AnalysisListView 목록에서 삭제 (UX-17 AC27)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('UX-17 AC27 끝났거나 실패한 분석만 삭제 버튼이 있고, 이름을 알려 준다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(
      page([
        item({ id: 1, title: 'done' }),
        item({ id: 2, title: 'failed', status: 'FAILED' }),
        item({ id: 3, title: 'running', status: 'EXPLAINING', progress: 40 }),
      ]),
    )
    const { wrapper } = await mountList()

    const buttons = wrapper.findAll('[data-action="delete-analysis"]')
    expect(buttons.map((b) => b.attributes('aria-label'))).toEqual(['done 삭제', 'failed 삭제'])
    // 카드 링크 안에 버튼을 넣지 않는다 (누르면 분석이 열리지 않게)
    expect(wrapper.find('a [data-action="delete-analysis"]').exists()).toBe(false)
  })

  it('UX-17 AC27 확인하면 지우고 같은 쪽을 다시 부르고, 취소하면 지우지 않는다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(page([item({ id: 7, title: 'old' })]))
    analysesApi.deleteAnalysis.mockResolvedValue(undefined)
    const confirm = vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValueOnce(true)
    const { wrapper } = await mountList()

    await wrapper.get('[data-action="delete-analysis"]').trigger('click')
    await flushPromises()
    expect(confirm.mock.calls[0][0]).toContain('old')
    expect(analysesApi.deleteAnalysis).not.toHaveBeenCalled()

    analysesApi.fetchAnalyses.mockResolvedValue(page([]))
    await wrapper.get('[data-action="delete-analysis"]').trigger('click')
    await flushPromises()
    expect(analysesApi.deleteAnalysis).toHaveBeenCalledWith(7)
    expect(analysesApi.fetchAnalyses).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-action="delete-analysis"]').exists()).toBe(false)
    expect(wrapper.get('[data-message="deleted"]').text()).toContain('old')
  })

  it('UX-17 AC27 삭제를 기다리는 사이 쪽을 옮기면 옮겨 간 쪽을 보인다', async () => {
    const answers = []
    analysesApi.fetchAnalyses.mockImplementation(
      ({ page: at }) =>
        new Promise((r) =>
          answers.push(() => r(page([item({ id: at === 2 ? 30 : 7 })], { page: at, total: 25 }))),
        ),
    )
    const { wrapper, router } = await mountList()
    answers.shift()()
    await flushPromises()
    let deleted
    analysesApi.deleteAnalysis.mockReturnValue(new Promise((r) => (deleted = r)))
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    await wrapper.get('[data-action="delete-analysis"]').trigger('click')
    await flushPromises()
    await router.push('/analyses?page=2') // 2쪽 응답이 오기 전에 삭제가 끝난다
    await flushPromises()
    deleted()
    await flushPromises()
    answers.forEach((r) => r())
    await flushPromises()
    expect(wrapper.find('[data-analysis-id="30"]').exists()).toBe(true)
    expect(wrapper.find('[data-analysis-id="7"]').exists()).toBe(false)
  })

  it('UX-17 AC27 삭제에 실패하면 서버 문구를 보이고 목록은 그대로 둔다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue(page([item({ id: 7 })]))
    analysesApi.deleteAnalysis.mockRejectedValue(
      apiError(409, { code: 'ANALYSIS_005', message: '진행 중인 분석은 삭제할 수 없습니다.' }),
    )
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    const { wrapper } = await mountList()

    await wrapper.get('[data-action="delete-analysis"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-error="delete"]').text()).toContain('진행 중인 분석은')
    expect(wrapper.get('[data-analysis-id="7"]').exists()).toBe(true)
    expect(analysesApi.fetchAnalyses).toHaveBeenCalledTimes(1)
  })
})
