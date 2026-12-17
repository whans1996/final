import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import ConceptListView from '@/views/concept/ConceptListView.vue'
import * as conceptsApi from '@/api/concepts'
import * as ncsApi from '@/api/ncsUnits'
import { useAuthStore } from '@/stores/auth'
import { apiError, mountAt, untilAborted } from './viewTestUtils'

vi.mock('@/api/concepts')
vi.mock('@/api/ncsUnits')

function concept(partial) {
  return {
    id: 57,
    name: 'JWT 기반 인증',
    category: 'security',
    difficulty: 'SENIOR',
    summary: 'JWT는 서명한 토큰이다.',
    wishCount: 12,
    avgRating: 4.5,
    ...partial,
  }
}

function page(items, { page = 1, total = items.length } = {}) {
  return { items, page, size: 20, total }
}

async function mountList(path = '/concepts') {
  const mounted = await mountAt(ConceptListView, path)
  await flushPromises()
  return mounted
}

const lastCall = () => conceptsApi.fetchConcepts.mock.calls.at(-1)[0]
const options = (wrapper, name) =>
  wrapper.findAll(`select[name="${name}"] option`).map((o) => [o.element.value, o.text()])

describe('ConceptListView (F-09 AC9~AC11)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    ncsApi.fetchNcsUnits.mockResolvedValue([])
  })

  it('AC9 검색창, 카테고리·난이도·정렬 선택, 카드 그리드를 보여 준다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(
      page([concept(), concept({ id: 58, name: '세션' })]),
    )

    const { wrapper } = await mountList()

    expect(wrapper.find('input[name="keyword"]').exists()).toBe(true)
    expect(options(wrapper, 'category')).toEqual([
      ['', '전체'],
      ['java', 'Java'],
      ['spring', 'Spring'],
      ['web', 'Web'],
      ['security', 'Security'],
      ['mybatis', 'MyBatis'],
      ['vue', 'Vue'],
      ['database', 'Database'],
      ['javascript', 'JavaScript'],
      ['tooling', 'Tooling'],
      ['typescript', 'TypeScript'],
      ['react', 'React'],
      ['cs', 'CS'],
      ['html', 'HTML'],
      ['css', 'CSS'],
      ['jpa', 'JPA'],
    ])
    expect(options(wrapper, 'difficulty')).toEqual([
      ['', '전체'],
      ['BEGINNER', '입문'],
      ['JUNIOR', '주니어'],
      ['SENIOR', '숙련'],
    ])
    expect(options(wrapper, 'sort')).toEqual([
      ['POPULAR', '인기순'],
      ['LATEST', '최신순'],
    ])

    expect(wrapper.find('[data-testid="concept-total"]').text()).toBe('2개')
    const cards = wrapper.findAll('[data-concept-id]')
    expect(cards).toHaveLength(2)
    expect(cards[0].attributes('href')).toBe('/concepts/57')
    expect(cards[0].text()).toContain('JWT 기반 인증')
    expect(cards[0].text()).toContain('Security') // K-1 AC12: 원문 대신 라벨
    expect(cards[0].text()).toContain('숙련')
    expect(cards[0].text()).toContain('4.5')
    expect(cards[0].text()).toContain('12')
  })

  it('AC9 결과가 한 페이지를 넘으면 이전·다음 페이지 버튼을 보여 준다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([concept()], { total: 45 }))

    const { wrapper } = await mountList()

    expect(wrapper.find('[data-action="prev"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="next"]').exists()).toBe(true)
  })

  it('AC10 쿼리가 달린 URL을 열면 그 조건으로 조회하고 입력란에 복원한다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([concept()], { page: 2, total: 45 }))

    const { wrapper } = await mountList(
      '/concepts?keyword=jwt&category=security&difficulty=JUNIOR&sort=LATEST&page=2',
    )

    expect(lastCall()).toEqual({
      keyword: 'jwt',
      category: 'security',
      difficulty: 'JUNIOR',
      sort: 'LATEST',
      ncsUnit: '',
      status: '', // WP-13a: 회원만 쓰는 조건
      scope: '',
      page: 2,
      size: 20,
    })
    expect(wrapper.find('input[name="keyword"]').element.value).toBe('jwt')
    expect(wrapper.find('select[name="category"]').element.value).toBe('security')
    expect(wrapper.find('select[name="difficulty"]').element.value).toBe('JUNIOR')
    expect(wrapper.find('select[name="sort"]').element.value).toBe('LATEST')
  })

  it('AC10 쿼리가 없으면 기본값(인기순, 1페이지, 조건 없음)으로 조회한다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([concept()]))

    await mountList()

    expect(lastCall()).toEqual({
      keyword: '',
      category: '',
      difficulty: '',
      sort: 'POPULAR',
      ncsUnit: '',
      status: '', // WP-13a: 회원만 쓰는 조건
      scope: '',
      page: 1,
      size: 20,
    })
  })

  it('AC10 검색어를 입력하고 검색하면 URL에 반영하고 page를 1로 돌린 뒤 다시 조회한다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([concept()], { total: 45 }))
    const { wrapper, router } = await mountList('/concepts?category=security&page=3')

    await wrapper.find('input[name="keyword"]').setValue('  jwt  ')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(router.currentRoute.value.query).toEqual({ keyword: 'jwt', category: 'security' })
    expect(lastCall()).toMatchObject({ keyword: 'jwt', category: 'security', page: 1 })
  })

  it('AC10 필터·정렬을 바꾸면 URL에 반영하고 page를 1로 돌린다. 기본값은 쿼리에 넣지 않는다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([concept()], { total: 45 }))
    const { wrapper, router } = await mountList('/concepts?sort=LATEST&page=2')

    await wrapper.find('select[name="difficulty"]').setValue('JUNIOR')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ difficulty: 'JUNIOR', sort: 'LATEST' })

    await wrapper.find('select[name="sort"]').setValue('POPULAR')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ difficulty: 'JUNIOR' })

    await wrapper.find('select[name="category"]').setValue('vue')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ category: 'vue', difficulty: 'JUNIOR' })
    expect(lastCall()).toMatchObject({ category: 'vue', difficulty: 'JUNIOR', page: 1 })
  })

  it('AC10 페이지를 넘기면 조건을 유지한 채 page만 바꾼다', async () => {
    conceptsApi.fetchConcepts.mockImplementation(async ({ page: p }) =>
      page([concept()], { page: p, total: 45 }),
    )
    const { wrapper, router } = await mountList('/concepts?keyword=jwt')

    await wrapper.find('[data-action="next"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query).toEqual({ keyword: 'jwt', page: '2' })
    expect(lastCall()).toMatchObject({ keyword: 'jwt', page: 2 })
  })

  it('AC10 뒤로 가기를 하면 이전 조건이 입력란과 목록에 복원된다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([concept()]))
    const { wrapper, router } = await mountList('/concepts?keyword=jwt')

    await wrapper.find('select[name="category"]').setValue('web')
    await flushPromises()
    await wrapper.find('input[name="keyword"]').setValue('세션')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ keyword: '세션', category: 'web' })

    router.back()
    await vi.waitFor(() =>
      expect(router.currentRoute.value.query).toEqual({ keyword: 'jwt', category: 'web' }),
    )
    await flushPromises()

    expect(wrapper.find('input[name="keyword"]').element.value).toBe('jwt')
    expect(wrapper.find('select[name="category"]').element.value).toBe('web')
    expect(lastCall()).toMatchObject({ keyword: 'jwt', category: 'web' })
  })

  it('AC11 불러오는 동안 로딩 문구를 보여 준다', async () => {
    conceptsApi.fetchConcepts.mockReturnValue(new Promise(() => {}))

    const { wrapper } = await mountList()

    expect(wrapper.text()).toContain('불러오는 중')
  })

  it('AC11 결과가 0건이면 안내 문구와 필터 초기화 버튼을 보여 주고, 누르면 /concepts로 간다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([]))
    const { wrapper, router } = await mountList('/concepts?keyword=없는말&category=vue')

    expect(wrapper.text()).toContain('조건에 맞는 개념 카드가 없어요')

    await wrapper.find('[data-action="reset-filters"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/concepts')
    expect(wrapper.find('input[name="keyword"]').element.value).toBe('')
    expect(wrapper.find('select[name="category"]').element.value).toBe('')
  })

  it('AC11 요청이 실패하면 서버 message를 보여 준다', async () => {
    conceptsApi.fetchConcepts.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않아요.',
        details: { sort: '정렬은 POPULAR, LATEST 중 하나여야 해요.' },
      }),
    )

    const { wrapper } = await mountList('/concepts?sort=NAME')

    expect(wrapper.find('[role="alert"]').text()).toContain('입력값이 올바르지 않아요.')
  })

  it('#46 범위를 넘은 page면 마지막 페이지로 바꿔(replace) 다시 조회하고 빈 목록 안내를 보이지 않는다', async () => {
    conceptsApi.fetchConcepts
      .mockResolvedValueOnce(page([], { page: 99, total: 41 }))
      .mockResolvedValue(page([concept()], { page: 3, total: 41 }))

    const { wrapper, router } = await mountList('/concepts?category=vue&page=99')

    expect(router.currentRoute.value.fullPath).toBe('/concepts?category=vue&page=3')
    expect(lastCall()).toMatchObject({ category: 'vue', page: 3 })
    expect(wrapper.findAll('[data-role="cards"] li')).toHaveLength(1)
    expect(wrapper.text()).not.toContain('조건에 맞는 개념 카드가 없어요')
    expect(wrapper.text()).toContain('3 / 3')
  })

  it('#46 결과가 0건이면 page가 커도 다시 조회하지 않고 빈 목록 안내를 보여 준다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([], { page: 5, total: 0 }))

    const { wrapper, router } = await mountList('/concepts?keyword=없는말&page=5')

    expect(conceptsApi.fetchConcepts).toHaveBeenCalledTimes(1)
    expect(router.currentRoute.value.query.page).toBe('5')
    expect(wrapper.text()).toContain('조건에 맞는 개념 카드가 없어요')
  })

  it('#46 응답 전에 다른 화면으로 떠나면 늦게 온 범위 초과 응답으로 주소를 바꾸지 않는다', async () => {
    let resolve
    conceptsApi.fetchConcepts.mockReturnValue(new Promise((r) => (resolve = r)))
    const { router } = await mountList('/concepts?category=vue&page=99')

    await router.push('/community?page=9')
    resolve(page([], { page: 99, total: 41 }))
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/community?page=9')
  })

  it('#46 보정은 push가 아닌 replace로 하고, 다시 조회가 시작될 때까지 불러오는 중을 유지한다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValueOnce(page([concept()], { total: 41 }))
    const { wrapper, router } = await mountList('/concepts')
    // 이동을 멈춰 두고 보정 직후 화면을 본다 (다시 조회 전)
    const replace = vi.spyOn(router, 'replace').mockResolvedValue(undefined)
    const push = vi.spyOn(router, 'push')
    conceptsApi.fetchConcepts.mockResolvedValueOnce(page([], { page: 99, total: 41 }))

    await router.push('/concepts?category=vue&page=99')
    await flushPromises()

    expect(replace).toHaveBeenCalledWith({ query: { category: 'vue', page: '3' } })
    expect(push).toHaveBeenCalledTimes(1) // 테스트가 부른 push뿐
    expect(wrapper.text()).toContain('불러오는 중')
    expect(wrapper.text()).not.toContain('조건에 맞는 개념 카드가 없어요')
  })

  it('#46 화면을 떠났다가 같은 목록으로 돌아오면 떠난 화면의 늦은 응답으로 주소를 바꾸지 않는다 (Codex 리뷰)', async () => {
    let resolve
    conceptsApi.fetchConcepts.mockReturnValue(new Promise((r) => (resolve = r)))
    const { wrapper, router } = await mountList('/concepts?category=vue&page=99')

    await router.push('/concepts/57')
    wrapper.unmount()
    await router.push('/concepts?page=9')
    resolve(page([], { page: 99, total: 41 }))
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/concepts?page=9')
  })

  it('AC4 조건을 응답 전에 바꾸면 이전 요청은 취소되고 에러 없이 마지막 조건 결과만 보인다 (V-4)', async () => {
    conceptsApi.fetchConcepts
      .mockImplementationOnce(untilAborted)
      .mockResolvedValue(page([concept({ id: 2, name: 'Pinia 상태 관리' })]))
    const { wrapper, router } = await mountList('/concepts?keyword=jwt')

    await router.push('/concepts?keyword=pinia')
    await flushPromises()

    expect(conceptsApi.fetchConcepts.mock.calls[0][1].signal.aborted).toBe(true)
    expect(conceptsApi.fetchConcepts.mock.calls[1][1].signal.aborted).toBe(false)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('Pinia 상태 관리')
    expect(wrapper.text()).not.toContain('조건에 맞는 개념 카드가 없어요')
  })
})

describe('ConceptListView 능력단위·내 수준 먼저 (K-2a AC13·AC14)', () => {
  const UNITS = [
    {
      code: '2001020211_23v6',
      name: '서버프로그램 구현',
      level: 5,
      subClass: '응용SW엔지니어링',
      conceptCount: 38,
    },
    {
      code: '2001020413_19v4',
      name: 'SQL활용',
      level: 4,
      subClass: 'DB엔지니어링',
      conceptCount: 9,
    },
  ]

  function login() {
    useAuthStore().setSession({
      accessToken: 'access-1',
      user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
    })
  }

  async function mountAs(path, { loggedIn = false } = {}) {
    const mounted = await mountAt(ConceptListView, path, loggedIn ? { beforeNavigate: login } : {})
    await flushPromises()
    return mounted
  }

  beforeEach(() => {
    vi.resetAllMocks()
    ncsApi.fetchNcsUnits.mockResolvedValue(UNITS)
    conceptsApi.fetchConcepts.mockResolvedValue(page([concept()]))
  })

  it('AC13 위에 "능력단위로 찾기"가 있고 칩을 누르면 ?ncsUnit= 쿼리로 목록을 거른다', async () => {
    const { wrapper, router } = await mountAs('/concepts?category=java')

    expect(wrapper.text()).toContain('능력단위로 찾기')
    await wrapper.find('[data-role="ncs-unit"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query).toEqual({
      category: 'java',
      ncsUnit: '2001020211_23v6',
    })
    expect(lastCall()).toMatchObject({ category: 'java', ncsUnit: '2001020211_23v6', page: 1 })
  })

  it('AC13 ncsUnit 쿼리로 열면 그 조건으로 조회하고, 다른 필터를 바꿔도 능력단위가 유지된다', async () => {
    const { wrapper, router } = await mountAs('/concepts?ncsUnit=2001020413_19v4&page=2')

    expect(lastCall()).toMatchObject({ ncsUnit: '2001020413_19v4', page: 2 })
    expect(wrapper.find('[data-role="ncs-unit"][aria-pressed="true"]').text()).toContain('SQL활용')

    await wrapper.find('select[name="difficulty"]').setValue('JUNIOR')
    await flushPromises()

    expect(router.currentRoute.value.query).toEqual({
      ncsUnit: '2001020413_19v4',
      difficulty: 'JUNIOR',
    })
  })

  it('AC13 능력단위로 걸린 카드가 0장이면 전용 안내를 보인다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([]))

    const { wrapper } = await mountAs('/concepts?ncsUnit=2001020413_19v4')

    expect(wrapper.text()).toContain('이 능력단위에 연결된 카드가 아직 없어요')
  })

  it('AC13 능력단위를 불러오지 못해도 카드 목록은 그대로 보인다', async () => {
    ncsApi.fetchNcsUnits.mockRejectedValue(new Error('network'))

    const { wrapper } = await mountAs('/concepts')

    expect(wrapper.text()).toContain('능력단위를 불러오지 못했어요')
    expect(wrapper.findAll('[data-role="cards"] li')).toHaveLength(1)
  })

  it('AC14 로그인하면 정렬이 없을 때 "내 수준 먼저"(LEVEL_FIRST)로 조회하고 쿼리에는 넣지 않는다', async () => {
    const { wrapper, router } = await mountAs('/concepts', { loggedIn: true })

    expect(lastCall()).toMatchObject({ sort: 'LEVEL_FIRST' })
    expect(wrapper.find('select[name="sort"]').element.value).toBe('LEVEL_FIRST')
    expect(router.currentRoute.value.query).toEqual({})

    await wrapper.find('select[name="sort"]').setValue('POPULAR')
    await flushPromises()

    expect(router.currentRoute.value.query).toEqual({ sort: 'POPULAR' })
    expect(lastCall()).toMatchObject({ sort: 'POPULAR' })
  })

  it('AC14 비로그인은 지금처럼 인기순이고 "내 수준 먼저"가 없다', async () => {
    const { wrapper } = await mountAs('/concepts')

    expect(lastCall()).toMatchObject({ sort: 'POPULAR' })
    expect(options(wrapper, 'sort').map(([value]) => value)).not.toContain('LEVEL_FIRST')
  })
})

describe('ConceptListView 비로그인 LEVEL_FIRST 주소 (K-2a reviewer)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    ncsApi.fetchNcsUnits.mockResolvedValue([])
    conceptsApi.fetchConcepts.mockResolvedValue(page([concept()]))
  })

  it('AC14 비로그인이 ?sort=LEVEL_FIRST로 오면 BE처럼 인기순으로 보고 정렬 상자를 비우지 않는다', async () => {
    const { wrapper } = await mountList('/concepts?sort=LEVEL_FIRST')

    expect(lastCall()).toMatchObject({ sort: 'POPULAR' })
    expect(wrapper.find('select[name="sort"]').element.value).toBe('POPULAR')
  })

  it('WP-12b AC22 목록이 실패하면 "다시 시도"가 나오고, 누르면 같은 조건으로 다시 불러 목록을 보인다', async () => {
    conceptsApi.fetchConcepts
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류입니다.' }))
      .mockResolvedValueOnce(page([concept({ id: 9, name: '다시 불러온 카드' })]))
    const { wrapper } = await mountList('/concepts?keyword=jwt&category=security')

    const alert = wrapper.find('[role="alert"]')
    expect(alert.find('p').text()).toBe('서버 오류입니다.')
    await alert
      .findAll('button')
      .find((b) => b.text() === '다시 시도')
      .trigger('click')
    await flushPromises()

    expect(conceptsApi.fetchConcepts).toHaveBeenCalledTimes(2)
    expect(conceptsApi.fetchConcepts.mock.calls[1][0]).toEqual(
      conceptsApi.fetchConcepts.mock.calls[0][0],
    )
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('다시 불러온 카드')
  })
})

describe('ConceptListView (WP-13a AC4·AC10 학습 상태·내 카드)', () => {
  function login() {
    useAuthStore().setSession({
      accessToken: 'access-1',
      user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
    })
  }

  async function mountAs(path, { loggedIn = true } = {}) {
    const mounted = await mountAt(ConceptListView, path, loggedIn ? { beforeNavigate: login } : {})
    await flushPromises()
    return mounted
  }

  beforeEach(() => {
    vi.resetAllMocks()
    ncsApi.fetchNcsUnits.mockResolvedValue([])
    conceptsApi.fetchConcepts.mockResolvedValue(
      page([
        concept({ id: 1, learningStatus: 'WRONG', wished: true, hasNote: false }),
        concept({ id: 2, learningStatus: null, wished: false, hasNote: true }),
      ]),
    )
  })

  it('WP-13a AC4 행 이름 옆에 상태 배지가 있고 null이면 배지가 없다', async () => {
    const { wrapper } = await mountAs('/concepts')

    const first = wrapper.find('[data-concept-id="1"]')
    expect(first.find('[data-field="learning-status"]').text()).toBe('오답 있음')
    expect(
      wrapper.find('[data-concept-id="2"]').find('[data-field="learning-status"]').exists(),
    ).toBe(false)
  })

  it('WP-13a AC4 상태 칩으로 거르면 ?status=로 1페이지부터 다시 부르고 쿼리가 정본이다', async () => {
    // NU-3 AC24: 상태 칩은 "내 카드" 탭 안에서만 보인다
    const { wrapper, router } = await mountAs('/concepts?category=java&scope=MINE&page=3')

    const chips = wrapper.findAll('[data-status-chip]').map((c) => c.text())
    expect(chips).toEqual(['전체', '오답 있음', '복습 예정', '학습함', '읽음', '처음'])
    expect(wrapper.find('[data-status-chip="ALL"]').attributes('aria-pressed')).toBe('true')

    await wrapper.find('[data-status-chip="LEARNED"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query).toEqual({
      category: 'java',
      scope: 'MINE',
      status: 'LEARNED',
    })
    expect(lastCall()).toMatchObject({ category: 'java', status: 'LEARNED', page: 1 })
    expect(wrapper.find('[data-status-chip="LEARNED"]').attributes('aria-pressed')).toBe('true')
  })

  it('WP-13a AC4 쿼리의 status로 시작하고(새로고침) 모르는 값은 보내지 않는다', async () => {
    await mountAs('/concepts?scope=MINE&status=NONE')
    expect(lastCall().status).toBe('NONE')

    await mountAs('/concepts?scope=MINE&status=DONE')
    expect(lastCall().status).toBe('')
  })

  it('WP-13a AC4 거른 결과가 없으면 안내와 필터 초기화 버튼', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([]))
    const { wrapper, router } = await mountAs('/concepts?scope=MINE&status=READ')

    expect(wrapper.text()).toContain('이 상태의 카드가 없어요')
    await wrapper.find('[data-action="reset-filters"]').trigger('click')
    await flushPromises()
    // 필터를 지워도 지금 탭(내 카드)은 남긴다
    expect(router.currentRoute.value.query).toEqual({ scope: 'MINE' })
  })

  it('WP-13a AC4·AC10 비회원에게는 칩과 탭이 없고 쿼리의 status·scope를 보내지 않는다', async () => {
    const { wrapper } = await mountAs('/concepts?status=WRONG&scope=MINE', { loggedIn: false })

    expect(wrapper.find('[data-status-chip]').exists()).toBe(false)
    expect(wrapper.find('[role="tablist"]').exists()).toBe(false)
    expect(lastCall()).toMatchObject({ status: '', scope: '' })
    expect(wrapper.findAll('[data-concept-id]')).toHaveLength(2)
  })

  it('WP-13a AC10 "내 카드" 탭으로 바꾸면 ?scope=MINE으로 부르고 행마다 찜·메모 표시가 있다', async () => {
    const { wrapper, router } = await mountAs('/concepts?status=WRONG')

    const tabs = wrapper.findAll('[role="tab"]').map((t) => t.text())
    expect(tabs).toEqual(['전체', '내 카드'])
    expect(wrapper.find('[data-mark]').exists()).toBe(false)

    await router.push({ query: { status: 'WRONG', scope: 'MINE' } })
    await flushPromises()

    expect(lastCall()).toMatchObject({ status: 'WRONG', scope: 'MINE' })
    expect(wrapper.find('[data-scope="MINE"]').attributes('data-state')).toBe('active')
    const first = wrapper.find('[data-concept-id="1"]')
    expect(first.find('[data-mark="wished"]').text()).toContain('찜한 카드')
    expect(first.find('[data-mark="note"]').exists()).toBe(false)
    expect(wrapper.find('[data-concept-id="2"] [data-mark="note"]').text()).toContain('메모 있음')
    // 상태 칩은 내 카드에서도 그대로 쓴다
    expect(wrapper.find('[data-status-chip="WRONG"]').attributes('aria-pressed')).toBe('true')
  })

  it('WP-13a AC10 탭을 누르면 쿼리 scope가 바뀐다', async () => {
    const { wrapper, router } = await mountAs('/concepts?page=2')

    const mine = wrapper.find('[data-scope="MINE"]')
    await mine.trigger('mousedown', { button: 0 })
    await mine.trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query).toEqual({ scope: 'MINE' })
  })

  it('WP-13a AC10 내 카드가 없으면 안내와 "전체 카드 보기" 버튼', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([]))
    const { wrapper, router } = await mountAs('/concepts?scope=MINE')

    expect(wrapper.text()).toContain(
      '아직 내 카드가 없어요. 카드를 찜하거나 메모를 남기면 여기에 모여요',
    )
    await wrapper.find('[data-action="show-all"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({})
  })
})

// NU-1f AC-F1 · AC-F5 (시안 Q-Learn 개념 카드 목록)
describe('ConceptListView (NU-1f AC-F1·AC-F5)', () => {
  function login() {
    useAuthStore().setSession({
      accessToken: 'access-1',
      user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
    })
  }

  beforeEach(() => {
    vi.resetAllMocks()
    ncsApi.fetchNcsUnits.mockResolvedValue([])
    conceptsApi.fetchConcepts.mockResolvedValue(
      page([concept({ id: 1 }), concept({ id: 2, name: '세션' })]),
    )
  })

  /** 문서 순서대로 앞(a)이 뒤(b)보다 먼저 나오는가 */
  const before = (a, b) =>
    Boolean(a.element.compareDocumentPosition(b.element) & Node.DOCUMENT_POSITION_FOLLOWING)

  it('NU1f AC-F1 범위 탭 → 필터 한 줄(이름 붙은 칸) → 학습 상태 칩·개수 → 카드 3열 격자 순서다', async () => {
    // NU-3 AC24: 상태 칩은 "내 카드" 탭 안에서만 보인다
    const { wrapper } = await mountAt(ConceptListView, '/concepts?scope=MINE', {
      beforeNavigate: login,
    })
    await flushPromises()

    const tablist = wrapper.get('[role="tablist"]')
    const form = wrapper.get('form[role="search"]')
    const chips = wrapper.get('[role="group"][aria-label="학습 상태로 거르기"]')
    const cards = wrapper.get('[data-role="cards"]')
    expect(before(tablist, form)).toBe(true)
    expect(before(form, chips)).toBe(true)
    expect(before(chips, cards)).toBe(true)

    // 범위 탭: 지금 탭은 3px 파란 밑줄
    expect(wrapper.get('[data-scope="ALL"]').classes()).toContain(
      'data-[state=active]:border-primary',
    )
    // 필터 한 줄: 1024 이상에서 검색어·카테고리·난이도·정렬·검색 버튼이 한 줄 격자이고 칸마다 보이는 이름이 있다
    // (능력단위를 불러오지 못했거나 없으면 능력단위 칸은 없다. 있을 때는 NU-3 AC24 테스트)
    expect(form.classes().some((c) => c.startsWith('lg:grid-cols-['))).toBe(true)
    expect(form.findAll('label').map((l) => l.element.firstChild.textContent.trim())).toEqual([
      '검색어',
      '카테고리',
      '난이도',
      '정렬',
    ])
    // 학습 상태 칩과 개수는 한 줄
    expect(
      chips.element.parentElement.contains(wrapper.get('[data-testid="concept-total"]').element),
    ).toBe(true)
    // 카드 격자는 640 이상 2열, 1024 이상 3열
    expect(cards.classes()).toEqual(expect.arrayContaining(['sm:grid-cols-2', 'lg:grid-cols-3']))
  })

  it('NU1f AC-F5 장면 4 선택자 a[data-concept-id] [data-field=name]이 카드 이름이다', async () => {
    const { wrapper } = await mountList()

    const names = wrapper.findAll('a[data-concept-id] [data-field="name"]').map((n) => n.text())
    expect(names).toEqual(['JWT 기반 인증', '세션'])
  })
})

// NU-3 AC24 (시안 Q-Learn): 검색·능력단위·카테고리·정렬 한 줄, "능력단위로 찾기" 칩 묶음은 접힘, 상태 칩은 내 카드 탭만
describe('ConceptListView 한 줄 필터·접힘 (NU-3 AC24)', () => {
  const UNITS = [
    {
      code: '2001020211_23v6',
      name: '서버프로그램 구현',
      level: 5,
      subClass: '응용SW엔지니어링',
      conceptCount: 38,
    },
    {
      code: '2001020413_19v4',
      name: 'SQL활용',
      level: 4,
      subClass: 'DB엔지니어링',
      conceptCount: 9,
    },
    {
      code: '2001020611_25v6',
      name: '빈 단위',
      level: 4,
      subClass: 'DB엔지니어링',
      conceptCount: 0,
    },
  ]

  function login() {
    useAuthStore().setSession({
      accessToken: 'access-1',
      user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
    })
  }

  async function mountAs(path, { loggedIn = true } = {}) {
    const mounted = await mountAt(ConceptListView, path, loggedIn ? { beforeNavigate: login } : {})
    await flushPromises()
    return mounted
  }

  beforeEach(() => {
    vi.resetAllMocks()
    ncsApi.fetchNcsUnits.mockResolvedValue(UNITS)
    conceptsApi.fetchConcepts.mockResolvedValue(page([concept({ id: 1 })]))
  })

  it('AC24 검색어·능력단위·카테고리·난이도·정렬이 한 줄 격자이고 능력단위 목록은 한 번만 부른다', async () => {
    const { wrapper } = await mountAs('/concepts')

    const form = wrapper.get('form[role="search"]')
    expect(form.classes().some((c) => c.startsWith('lg:grid-cols-['))).toBe(true)
    expect(form.findAll('label').map((l) => l.element.firstChild.textContent.trim())).toEqual([
      '검색어',
      '능력단위',
      '카테고리',
      '난이도',
      '정렬',
    ])
    // 능력단위 칸: 전체 + 카드가 있는 단위 (세분류로 묶음)
    expect(options(wrapper, 'ncsUnit')).toEqual([
      ['', '전체'],
      ['2001020211_23v6', '서버프로그램 구현 (38)'],
      ['2001020413_19v4', 'SQL활용 (9)'],
    ])
    expect(
      form.findAll('select[name="ncsUnit"] optgroup').map((g) => g.attributes('label')),
    ).toEqual(['응용SW엔지니어링', 'DB엔지니어링'])
    expect(ncsApi.fetchNcsUnits).toHaveBeenCalledTimes(1)
  })

  it('AC24 "능력단위로 찾기" 칩 묶음은 처음에 접혀 있고(details) 펼치면 세분류 탭·칩이 그대로다', async () => {
    const { wrapper } = await mountAs('/concepts')

    const details = wrapper.get('details[data-role="ncs-picker"]')
    expect(details.attributes('open')).toBeUndefined()
    expect(details.get('summary').text()).toContain('능력단위로 찾기')
    expect(details.findAll('[data-role="ncs-subclass"]').length).toBeGreaterThan(0)
    expect(details.findAll('[data-role="ncs-unit"]').length).toBeGreaterThan(0)
    // 필터 줄 다음, 카드 격자 앞
    const form = wrapper.get('form[role="search"]').element
    expect(
      form.compareDocumentPosition(details.element) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy()
  })

  it('AC24 능력단위로 거른 주소로 열면 칩 묶음이 펼쳐져 있고 한 줄 칸에도 그 단위가 골라져 있다', async () => {
    const { wrapper } = await mountAs('/concepts?ncsUnit=2001020413_19v4')

    expect(wrapper.get('details[data-role="ncs-picker"]').attributes('open')).toBeDefined()
    expect(wrapper.get('select[name="ncsUnit"]').element.value).toBe('2001020413_19v4')
    expect(wrapper.get('details[data-role="ncs-picker"] summary').text()).toContain('SQL활용')
  })

  it('AC24 한 줄의 능력단위 칸을 바꾸면 ?ncsUnit=으로 1페이지부터 다시 부른다', async () => {
    const { wrapper, router } = await mountAs('/concepts?category=java&page=2')

    await wrapper.get('select[name="ncsUnit"]').setValue('2001020211_23v6')
    await flushPromises()

    expect(router.currentRoute.value.query).toEqual({
      category: 'java',
      ncsUnit: '2001020211_23v6',
    })
    expect(lastCall()).toMatchObject({ category: 'java', ncsUnit: '2001020211_23v6', page: 1 })
  })

  it('AC24 상태 칩은 "내 카드" 탭에서만 보이고, 전체 탭에서는 쿼리의 status를 보내지 않는다', async () => {
    const { wrapper, router } = await mountAs('/concepts?status=WRONG')

    expect(wrapper.find('[data-status-chip]').exists()).toBe(false)
    expect(lastCall().status).toBe('')
    // 개수는 전체 탭에서도 보인다
    expect(wrapper.get('[data-testid="concept-total"]').text()).toBe('1개')

    await router.push({ query: { scope: 'MINE', status: 'WRONG' } })
    await flushPromises()

    expect(wrapper.find('[data-status-chip="WRONG"]').attributes('aria-pressed')).toBe('true')
    expect(lastCall()).toMatchObject({ scope: 'MINE', status: 'WRONG' })
  })

  it('AC24 내 카드에서 상태로 거른 뒤 전체 탭으로 돌아가면 status를 지운다', async () => {
    const { wrapper, router } = await mountAs('/concepts?scope=MINE&status=WRONG&category=java')

    const all = wrapper.get('[data-scope="ALL"]')
    await all.trigger('mousedown', { button: 0 })
    await all.trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query).toEqual({ category: 'java' })
  })
})
