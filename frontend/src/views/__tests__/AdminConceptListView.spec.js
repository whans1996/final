import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import AdminConceptListView from '@/views/admin/concept/AdminConceptListView.vue'
import * as adminApi from '@/api/adminConcepts'
import { apiError, mountAt, untilAborted } from './viewTestUtils'
import {
  REDUCED,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/adminConcepts')

function concept(partial) {
  return {
    id: 91,
    name: '낙관적 락',
    category: 'spring',
    difficulty: 'SENIOR',
    summary: '버전으로 충돌을 확인한다.',
    status: 'DRAFT',
    source: 'AI',
    wishCount: 3,
    avgRating: 4.5,
    updatedAt: '2026-11-20T14:20:00+09:00',
    ...partial,
  }
}

function page(items, { page = 1, total = items.length } = {}) {
  return { items, page, size: 20, total }
}

async function mountList(path = '/admin/concepts') {
  const mounted = await mountAt(AdminConceptListView, path)
  await flushPromises()
  return mounted
}

const lastCall = () => adminApi.fetchAdminConcepts.mock.calls.at(-1)[0]
const tabs = (wrapper) => wrapper.findAll('[data-status-tab]')

describe('AdminConceptListView (F-13 AC13)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    adminApi.fetchAdminConceptCounts.mockResolvedValue({ DRAFT: 2, PUBLISHED: 85, HIDDEN: 1 })
    adminApi.fetchAdminConcepts.mockResolvedValue(page([concept()]))
  })

  it('AC13 쿼리가 없으면 검수 대기(DRAFT) 탭으로 조회하고 탭에 상태별 개수를 보여 준다', async () => {
    const { wrapper } = await mountList()

    expect(lastCall()).toEqual({ status: 'DRAFT', source: '', keyword: '', page: 1, size: 20 })
    expect(tabs(wrapper).map((t) => t.text().replace(/\s+/g, ' '))).toEqual([
      '검수 대기 2',
      '공개 85',
      '숨김 1',
      '전체',
    ])
    expect(tabs(wrapper)[0].attributes('aria-selected')).toBe('true')
  })

  it('AC13 표에 이름·카테고리·난이도·출처·상태·찜·평점·수정일과 상태별 버튼을 보여 준다', async () => {
    adminApi.fetchAdminConcepts.mockResolvedValue(
      page([concept(), concept({ id: 7, name: 'JWT', status: 'PUBLISHED', source: 'SEED' })]),
    )

    const { wrapper } = await mountList('/admin/concepts?status=ALL')

    const headers = wrapper.findAll('thead th').map((th) => th.text())
    expect(headers).toEqual([
      '이름',
      '카테고리',
      '난이도',
      '출처',
      '상태',
      '저장',
      '평점',
      '수정일',
      '작업',
    ])
    const rows = wrapper.findAll('tbody tr')
    expect(rows).toHaveLength(2)
    const first = rows[0].findAll('td').map((td) => td.text())
    expect(first.slice(0, 8)).toEqual([
      '낙관적 락',
      'Spring',
      '숙련',
      'AI 초안',
      '검수 대기',
      '3',
      '4.5',
      '2026.11.20',
    ])
    const review = rows[0].find('[data-action="edit"]')
    expect(review.text()).toBe('검수')
    expect(review.attributes('href')).toBe('/admin/concepts/91/edit')
    const edit = rows[1].find('[data-action="edit"]')
    expect(edit.text()).toBe('수정')
    expect(rows[1].text()).toContain('시드')
    expect(rows[1].text()).toContain('공개')
  })

  it('AC13 탭을 누르면 status 쿼리가 바뀌고 1페이지로 다시 조회한다 (전체는 ALL, 조회에는 status 없음)', async () => {
    const { wrapper, router } = await mountList('/admin/concepts?keyword=jwt&page=3')

    await tabs(wrapper)[1].trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ status: 'PUBLISHED', keyword: 'jwt' })
    expect(lastCall()).toEqual({
      status: 'PUBLISHED',
      source: '',
      keyword: 'jwt',
      page: 1,
      size: 20,
    })

    await tabs(wrapper)[3].trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ status: 'ALL', keyword: 'jwt' })
    expect(lastCall()).toEqual({ status: '', source: '', keyword: 'jwt', page: 1, size: 20 })

    await tabs(wrapper)[0].trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ keyword: 'jwt' })
  })

  it('AC13 출처 필터와 검색어를 쿼리에 반영한다', async () => {
    const { wrapper, router } = await mountList('/admin/concepts?status=HIDDEN')

    const options = wrapper
      .findAll('select[name="source"] option')
      .map((o) => [o.element.value, o.text()])
    expect(options).toEqual([
      ['', '전체 출처'],
      ['SEED', '시드'],
      ['AI', 'AI 초안'],
      ['ADMIN', '직접 작성'],
    ])

    await wrapper.find('select[name="source"]').setValue('SEED')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ status: 'HIDDEN', source: 'SEED' })

    await wrapper.find('input[name="keyword"]').setValue('  락 ')
    await wrapper.find('form[role="search"]').trigger('submit')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({
      status: 'HIDDEN',
      source: 'SEED',
      keyword: '락',
    })
    expect(lastCall()).toEqual({
      status: 'HIDDEN',
      source: 'SEED',
      keyword: '락',
      page: 1,
      size: 20,
    })
  })

  it('AC13 새로고침(쿼리로 진입)·뒤로 가기에 조건이 유지된다', async () => {
    adminApi.fetchAdminConcepts.mockResolvedValue(page([concept()], { page: 2, total: 45 }))
    const { wrapper, router } = await mountList('/admin/concepts?status=PUBLISHED&source=AI&page=2')

    expect(lastCall()).toEqual({
      status: 'PUBLISHED',
      source: 'AI',
      keyword: '',
      page: 2,
      size: 20,
    })
    expect(wrapper.find('select[name="source"]').element.value).toBe('AI')
    expect(tabs(wrapper)[1].attributes('aria-selected')).toBe('true')

    await wrapper.find('[data-action="next"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({
      status: 'PUBLISHED',
      source: 'AI',
      page: '3',
    })

    router.back()
    await flushPromises()
    expect(lastCall()).toEqual({
      status: 'PUBLISHED',
      source: 'AI',
      keyword: '',
      page: 2,
      size: 20,
    })
  })

  it.each([
    ['', '검수할 초안이 없어요.'],
    ['?status=PUBLISHED', '공개된 카드가 없어요.'],
    ['?status=HIDDEN', '숨긴 카드가 없어요.'],
    ['?status=ALL', '개념 카드가 없어요.'],
  ])('AC13 탭에 카드가 없으면 탭별 문구를 보여 준다 (%s)', async (query, message) => {
    adminApi.fetchAdminConcepts.mockResolvedValue(page([]))

    const { wrapper } = await mountList(`/admin/concepts${query}`)

    expect(wrapper.text()).toContain(message)
    expect(wrapper.find('table').exists()).toBe(false)
  })

  it('AC13 검색·출처 조건으로 비었으면 조건 문구를 보여 준다', async () => {
    adminApi.fetchAdminConcepts.mockResolvedValue(page([]))

    const { wrapper } = await mountList('/admin/concepts?keyword=zzz')

    expect(wrapper.text()).toContain('조건에 맞는 카드가 없어요.')
  })

  it('AC13 조회에 실패하면 서버 메시지와 다시 시도 버튼을 보여 준다', async () => {
    adminApi.fetchAdminConcepts.mockRejectedValueOnce(
      apiError(400, { code: 'COMMON_400', message: '요청 값이 올바르지 않아요.' }),
    )

    const { wrapper } = await mountList()

    expect(wrapper.find('[role="alert"]').text()).toContain('요청 값이 올바르지 않아요.')
    await wrapper.find('[data-action="retry"]').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('tbody tr')).toHaveLength(1)
  })

  it('AC13 새 카드 링크와 편집 화면에서 넘긴 성공 안내를 보여 준다', async () => {
    const { wrapper, router } = await mountList()

    expect(wrapper.find('[data-action="new"]').attributes('href')).toBe('/admin/concepts/new')

    await router.push({
      name: 'admin-concepts',
      query: { status: 'ALL' },
      state: { notice: '저장했어요.' },
    })
    await flushPromises()
    expect(wrapper.find('[role="status"]').text()).toBe('저장했어요.')
  })

  it('AC13 성공 안내는 한 번만 보이고 history state에서 지워 새로고침 때 다시 뜨지 않는다', async () => {
    const { router } = await mountList()
    await router.push({
      name: 'admin-concepts',
      query: { status: 'ALL' },
      state: { notice: '공개했어요.' },
    })
    await flushPromises()

    expect(router.options.history.state.notice).toBeFalsy()
    expect(router.options.history.location).toBe('/admin/concepts?status=ALL')

    // 새로고침: 같은 history 항목에서 화면을 다시 띄운다
    const reloaded = await mountAt(AdminConceptListView, '/admin/concepts?status=ALL')
    await flushPromises()
    expect(reloaded.wrapper.find('[role="status"]').exists()).toBe(false)
  })

  it('#76 마지막 페이지의 카드를 처리하고 돌아와 page가 범위를 넘으면 마지막 페이지로 바꾸고 안내를 유지한다', async () => {
    const { wrapper, router } = await mountList()
    adminApi.fetchAdminConcepts
      .mockResolvedValueOnce(page([], { page: 3, total: 40 }))
      .mockResolvedValue(page([concept()], { page: 2, total: 40 }))

    await router.push({
      name: 'admin-concepts',
      query: { page: '3' },
      state: { notice: '공개했어요.' },
    })
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/admin/concepts?page=2')
    expect(lastCall()).toMatchObject({ status: 'DRAFT', page: 2 })
    expect(wrapper.findAll('tbody tr')).toHaveLength(1)
    expect(wrapper.find('[role="status"]').text()).toBe('공개했어요.')
    expect(router.options.history.state.notice).toBeFalsy()
  })

  it('#76 결과가 0건이면 page가 커도 다시 조회하지 않고 빈 목록 안내를 보여 준다', async () => {
    adminApi.fetchAdminConcepts.mockResolvedValue(page([], { page: 2, total: 0 }))

    const { wrapper, router } = await mountList('/admin/concepts?page=2')

    expect(adminApi.fetchAdminConcepts).toHaveBeenCalledTimes(1)
    expect(router.currentRoute.value.query.page).toBe('2')
    expect(wrapper.text()).toContain('검수할 초안이 없어요.')
  })

  it('#76 응답 전에 다른 화면으로 떠나면 늦게 온 범위 초과 응답으로 목록에 끌려오지 않는다', async () => {
    let resolve
    adminApi.fetchAdminConcepts.mockReturnValue(new Promise((r) => (resolve = r)))
    const { router } = await mountList('/admin/concepts?page=3')

    await router.push('/admin/concepts/new')
    resolve(page([], { page: 3, total: 40 }))
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/admin/concepts/new')
  })

  it('#76 보정은 push가 아닌 replace로 하고, 다시 조회가 시작될 때까지 불러오는 중을 유지한다', async () => {
    const { wrapper, router } = await mountList()
    const replace = vi.spyOn(router, 'replace').mockResolvedValue(undefined)
    const push = vi.spyOn(router, 'push')
    adminApi.fetchAdminConcepts.mockResolvedValueOnce(page([], { page: 3, total: 40 }))

    await router.push({
      name: 'admin-concepts',
      query: { page: '3' },
      state: { notice: '삭제했어요.' },
    })
    await flushPromises()

    expect(replace).toHaveBeenCalledWith({
      name: 'admin-concepts',
      query: { page: '2' },
      state: { notice: '삭제했어요.' },
    })
    expect(push).toHaveBeenCalledTimes(1)
    expect(wrapper.text()).toContain('불러오는 중')
    expect(wrapper.text()).not.toContain('검수할 초안이 없어요.')
  })

  it('#76 화면을 떠났다가 같은 목록으로 돌아오면 떠난 화면의 늦은 응답으로 주소를 바꾸지 않는다 (Codex 리뷰)', async () => {
    let resolve
    adminApi.fetchAdminConcepts.mockReturnValue(new Promise((r) => (resolve = r)))
    const { wrapper, router } = await mountList('/admin/concepts?page=3')

    await router.push('/admin/concepts/new')
    wrapper.unmount()
    await router.push('/admin/concepts')
    resolve(page([], { page: 3, total: 40 }))
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/admin/concepts')
  })

  it('AC4 조건을 응답 전에 바꾸면 이전 요청은 취소되고 에러 없이 마지막 조건 결과만 보인다 (V-4)', async () => {
    adminApi.fetchAdminConcepts
      .mockImplementationOnce(untilAborted)
      .mockResolvedValue(page([concept({ id: 92, name: '비관적 락' })]))
    const { wrapper, router } = await mountList('/admin/concepts?status=DRAFT')

    await router.push('/admin/concepts?status=HIDDEN')
    await flushPromises()

    expect(adminApi.fetchAdminConcepts.mock.calls[0][1].signal.aborted).toBe(true)
    expect(adminApi.fetchAdminConcepts.mock.calls[1][1].signal.aborted).toBe(false)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('비관적 락')
  })
})

describe('AdminConceptListView NCS 동기화 (K-2a AC17)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    adminApi.fetchAdminConceptCounts.mockResolvedValue({ DRAFT: 2, PUBLISHED: 85, HIDDEN: 1 })
    adminApi.fetchAdminConcepts.mockResolvedValue(page([concept()]))
  })

  const syncButton = (wrapper) => wrapper.find('[data-action="ncs-sync"]')

  it('AC17 "NCS 동기화"를 누르면 진행 중에는 버튼이 비활성이고, 끝나면 받은 수·새로·바뀜·그대로를 보인다', async () => {
    let resolve
    adminApi.syncNcsUnits.mockReturnValue(new Promise((r) => (resolve = r)))
    const { wrapper } = await mountList()

    expect(syncButton(wrapper).text()).toContain('NCS 동기화')
    await syncButton(wrapper).trigger('click')

    expect(syncButton(wrapper).attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-role="ncs-sync-status"]').text()).toContain('동기화하는 중')
    await syncButton(wrapper).trigger('click')
    expect(adminApi.syncNcsUnits).toHaveBeenCalledTimes(1)

    resolve({ fetched: 91, created: 1, updated: 2, unchanged: 88 })
    await flushPromises()

    expect(syncButton(wrapper).attributes('disabled')).toBeUndefined()
    expect(wrapper.find('[data-role="ncs-sync-status"]').text()).toBe(
      '받은 91 · 새로 1 · 바뀜 2 · 그대로 88',
    )
  })

  it.each([
    [503, 'NCS_001', '공공데이터 서비스 키가 설정되지 않았습니다.'],
    [502, 'NCS_002', '공공데이터 API를 부르지 못했어요.'],
  ])('AC17 %s %s이면 서버 메시지를 에러로 보인다', async (status, code, message) => {
    adminApi.syncNcsUnits.mockRejectedValue(apiError(status, { code, message }))
    const { wrapper } = await mountList()

    await syncButton(wrapper).trigger('click')
    await flushPromises()

    const shown = wrapper.find('[data-role="ncs-sync-status"]')
    expect(shown.text()).toBe(message)
    expect(shown.attributes('role')).toBe('alert')
    expect(syncButton(wrapper).attributes('disabled')).toBeUndefined()
  })
})

// NU-1h 시안 Q-Settings-Admin "개념 카드": 기본 탭은 검수 대기(DEFAULT_TAB = DRAFT), 연출은 상태 탭 밑줄 길 하나
describe('AdminConceptListView 상태 탭 밑줄 길 (NU-1h AC-H3)', () => {
  const TAB_ORDER = ['DRAFT', 'PUBLISHED', 'HIDDEN', 'ALL']
  let restoreLayout

  beforeEach(() => {
    vi.resetAllMocks()
    adminApi.fetchAdminConceptCounts.mockResolvedValue({ DRAFT: 2, PUBLISHED: 85, HIDDEN: 1 })
    adminApi.fetchAdminConcepts.mockResolvedValue(page([concept()]))
    // jsdom은 배치를 재지 않으므로 탭마다 폭 120px로 나란히 놓인 것처럼 둔다
    const proto = HTMLElement.prototype
    const saved = {
      offsetLeft: Object.getOwnPropertyDescriptor(proto, 'offsetLeft'),
      offsetWidth: Object.getOwnPropertyDescriptor(proto, 'offsetWidth'),
    }
    const index = (el) => TAB_ORDER.indexOf(el.dataset?.statusTab)
    Object.defineProperty(proto, 'offsetLeft', {
      configurable: true,
      get() {
        return index(this) >= 0 ? index(this) * 120 : 0
      },
    })
    Object.defineProperty(proto, 'offsetWidth', {
      configurable: true,
      get() {
        return index(this) >= 0 ? 120 : 0
      },
    })
    restoreLayout = () => {
      Object.defineProperty(proto, 'offsetLeft', saved.offsetLeft)
      Object.defineProperty(proto, 'offsetWidth', saved.offsetWidth)
    }
  })

  afterEach(() => {
    restoreLayout()
    restoreBrowserMocks()
  })

  const path = (wrapper) => wrapper.find('[data-role="status-tab-path"]')

  it('NU1h AC-H3 기본 탭은 "검수 대기"이고 그 밑에 길이 움직이지 않고 놓인다', async () => {
    mockMatchMedia({})
    const { wrapper } = await mountList()

    const selected = wrapper.find('[role="tab"][aria-selected="true"]')
    expect(selected.attributes('data-status-tab')).toBe('DRAFT')
    expect(path(wrapper).attributes('aria-hidden')).toBe('true')
    const style = path(wrapper).attributes('style')
    expect(style).toContain('width: 120px')
    expect(style).toContain('translateX(0px)')
    expect(style).toContain('transition: none')
  })

  it('NU1h AC-H3 탭을 누르면 길이 새 탭으로 한 번 미끄러진다', async () => {
    mockMatchMedia({})
    const { wrapper } = await mountList()

    await wrapper.find('[data-status-tab="HIDDEN"]').trigger('click')
    await flushPromises()

    const style = path(wrapper).attributes('style')
    expect(style).toContain('translateX(240px)')
    expect(style).toContain('transform 0.45s')
    expect(style).not.toContain('infinite')
  })

  it('NU1h AC-H3 고른 탭의 잉크 밑줄은 이 탭에서만 투명하게 두어 파란 길과 겹치지 않는다 (reviewer)', async () => {
    mockMatchMedia({})
    const { wrapper } = await mountList()

    const root = path(wrapper).element.parentElement
    expect(root.className).toContain('[&_[role=tab][aria-selected=true]]:border-transparent')
    expect(root.querySelector('[role="tablist"]')).not.toBeNull()
  })

  it('NU1h AC-H3 탭 줄이 가로로 스크롤되면 길 자리를 다시 재고, 떠날 때 리스너를 지운다 (reviewer)', async () => {
    mockMatchMedia({})
    const { wrapper } = await mountList()
    const tablist = wrapper.find('[role="tablist"]').element
    const remove = vi.spyOn(tablist, 'removeEventListener')

    Object.defineProperty(tablist, 'scrollLeft', { configurable: true, value: 60 })
    tablist.dispatchEvent(new Event('scroll'))
    await flushPromises()

    const style = path(wrapper).attributes('style')
    expect(style).toContain('translateX(-60px)')
    expect(style).toContain('transition: none')

    wrapper.unmount()
    expect(remove).toHaveBeenCalledWith('scroll', expect.any(Function))
  })

  it('NU1h AC-H3 동작 줄이기면 길이 미끄러지지 않고 새 탭 밑으로 바로 옮겨 간다', async () => {
    mockMatchMedia(REDUCED)
    const { wrapper } = await mountList()

    await wrapper.find('[data-status-tab="PUBLISHED"]').trigger('click')
    await flushPromises()

    const style = path(wrapper).attributes('style')
    expect(style).toContain('translateX(120px)')
    expect(style).toContain('transition: none')
  })
})
