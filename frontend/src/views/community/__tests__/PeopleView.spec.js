import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import PeopleView from '@/views/community/PeopleView.vue'
import * as usersApi from '@/api/users'
import * as followsApi from '@/api/follows'
import { useAuthStore } from '@/stores/auth'
import { authGuard, routes } from '@/router'
import { apiError, mountAt } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/users')
vi.mock('@/api/follows')

function person(id, partial) {
  return {
    id,
    nickname: `회원${id}`,
    level: 'JUNIOR',
    bio: `소개 ${id}`,
    followerCount: 3,
    following: false,
    ...partial,
  }
}

const RECOMMENDED = {
  items: [
    person(31, {
      reason: 'FOLLOWED_BY_FOLLOWING',
      mutualCount: 3,
      via: { id: 12, nickname: '스프링러버' },
    }),
    person(32, {
      reason: 'FOLLOWED_BY_FOLLOWING',
      mutualCount: 1,
      via: { id: 12, nickname: '스프링러버' },
    }),
    person(5, { reason: 'POPULAR', mutualCount: 0, via: null, followerCount: 20 }),
  ],
}

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '나', level: 'JUNIOR', role: 'USER' },
  })
}

let mounted
async function mountPeople(path = '/people') {
  mounted = await mountAt(PeopleView, path, { beforeNavigate: login })
  await flushPromises()
  return mounted
}

const rows = (wrapper) => wrapper.findAll('[data-person-id]')

describe('PeopleView (WP-13b AC19)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    usersApi.fetchRecommendations.mockResolvedValue(RECOMMENDED)
  })

  afterEach(() => {
    mounted?.wrapper.unmount()
    vi.useRealTimers()
  })

  // NU-3 AC10·AC11: 옆 메뉴 "함께하는 사람"은 피드의 "사람 찾기" 탭이 됐다. /people은 그리로 보내고 피드는 로그인이 필요하다
  it('AC19 /people은 피드 "사람 찾기" 탭(/feed?tab=people)으로 가고 그 화면은 비회원이면 로그인 화면으로 간다', async () => {
    usersApi.searchUsers.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    const { router } = await mountPeople('/people?q=스프링')
    expect(router.currentRoute.value.path).toBe('/feed')
    expect(router.currentRoute.value.query).toEqual({ q: '스프링', tab: 'people' })
    const feed = routes.find((r) => r.path === '/feed')
    expect(feed.meta.requiresAuth).toBe(true)
    expect(
      authGuard({ meta: feed.meta, fullPath: '/feed?tab=people' }, { isLoggedIn: false }),
    ).toEqual({ name: 'login', query: { redirect: '/feed?tab=people' } })
  })

  it('AC19 검색어가 없으면 추천 목록과 이유 문구를 보인다', async () => {
    const { wrapper } = await mountPeople()

    expect(usersApi.fetchRecommendations).toHaveBeenCalledTimes(1)
    expect(usersApi.searchUsers).not.toHaveBeenCalled()
    expect(wrapper.find('h2').text()).toBe('추천')
    expect(rows(wrapper).map((r) => r.find('[data-role="reason"]').text())).toEqual([
      '스프링러버님 외 2명이 팔로우해요',
      '스프링러버님이 팔로우해요',
      '팔로워가 많은 회원',
    ])
    const first = rows(wrapper)[0]
    expect(first.find('a').attributes('href')).toBe('/users/31')
    expect(first.text()).toContain('주니어')
    expect(first.text()).toContain('소개 31')
    expect(first.text()).toContain('팔로워 3')
  })

  it('ST-1 팔로워 0명으로 채운 POPULAR 추천에는 "팔로워가 많은 회원"을 적지 않는다', async () => {
    usersApi.fetchRecommendations.mockResolvedValue({
      items: [person(7, { reason: 'POPULAR', mutualCount: 0, via: null, followerCount: 0 })],
    })
    const { wrapper } = await mountPeople()

    expect(rows(wrapper)).toHaveLength(1)
    expect(rows(wrapper)[0].find('[data-role="reason"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('팔로워가 많은 회원')
  })

  it('ST-1 목록 행의 팔로우 버튼은 주 버튼(주황)이 아니다', async () => {
    usersApi.fetchRecommendations.mockResolvedValue({
      items: [...RECOMMENDED.items, person(9, { reason: 'POPULAR', following: true })],
    })
    const { wrapper } = await mountPeople()
    const variants = rows(wrapper).map((r) =>
      r.find('[data-action="toggle-follow"]').attributes('data-variant'),
    )

    expect(variants).toEqual(['secondary', 'secondary', 'secondary', 'secondary'])
  })

  it('AC19 입력하고 300ms 뒤 쿼리 q를 바꿔 검색하고, 20명씩 "더 보기"로 붙인다', async () => {
    vi.useFakeTimers()
    const firstPage = Array.from({ length: 20 }, (_, i) => person(100 + i))
    usersApi.searchUsers
      .mockResolvedValueOnce({ items: firstPage, page: 1, size: 20, total: 21 })
      .mockResolvedValueOnce({ items: [person(200)], page: 2, size: 20, total: 21 })
    const { wrapper, router } = await mountPeople()

    await wrapper.find('input[type="search"]').setValue('스프링')
    expect(usersApi.searchUsers).not.toHaveBeenCalled()
    await vi.advanceTimersByTimeAsync(300)
    await flushPromises()

    expect(router.currentRoute.value.query.q).toBe('스프링')
    expect(usersApi.searchUsers).toHaveBeenCalledWith('스프링', 1)
    expect(rows(wrapper)).toHaveLength(20)
    expect(wrapper.find('[data-role="reason"]').exists()).toBe(false)

    await wrapper.find('[data-action="more-people"]').trigger('click')
    await flushPromises()
    expect(usersApi.searchUsers).toHaveBeenLastCalledWith('스프링', 2)
    expect(rows(wrapper)).toHaveLength(21)
  })

  it('AC19 ?q=로 들어오면 그 검색어로 검색하고, 결과가 없으면 안내한다', async () => {
    usersApi.searchUsers.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    const { wrapper } = await mountPeople('/people?q=없는사람')

    expect(wrapper.find('input[type="search"]').element.value).toBe('없는사람')
    expect(usersApi.searchUsers).toHaveBeenCalledWith('없는사람', 1)
    expect(wrapper.find('[data-empty]').text()).toBe("'없는사람'와 맞는 회원이 없어요")
  })

  it('AC19 팔로우 버튼은 바로 바뀌고 실패하면 되돌리고 알린다', async () => {
    followsApi.follow.mockResolvedValueOnce({ following: true, followerCount: 4 })
    followsApi.unfollow.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    const { wrapper } = await mountPeople()
    const button = () => rows(wrapper)[0].find('[data-action="toggle-follow"]')

    expect(button().text()).toBe('팔로우')
    await button().trigger('click')
    expect(button().text()).toBe('팔로우 취소')
    await flushPromises()
    expect(followsApi.follow).toHaveBeenCalledWith(31)
    expect(rows(wrapper)[0].text()).toContain('팔로워 4')

    await button().trigger('click')
    await flushPromises()
    expect(followsApi.unfollow).toHaveBeenCalledWith(31)
    expect(button().text()).toBe('팔로우 취소')
    expect(rows(wrapper)[0].find('[role="alert"]').text()).toContain('서버 오류')
  })

  it('UX-17 AC38 추천에서 팔로우한 뒤 검색했다가 지우면 팔로우 중으로 남아 있다', async () => {
    followsApi.follow.mockResolvedValueOnce({ following: true, followerCount: 4 })
    usersApi.searchUsers.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    const { wrapper, router } = await mountPeople()
    await rows(wrapper)[0].find('[data-action="toggle-follow"]').trigger('click')
    await flushPromises()

    await router.push('/feed?tab=people&q=스프링')
    await flushPromises()
    await router.push('/feed?tab=people')
    await flushPromises()

    expect(rows(wrapper)[0].find('[data-action="toggle-follow"]').text()).toBe('팔로우 취소')
    expect(rows(wrapper)[0].text()).toContain('팔로워 4')
  })

  it('UX-17 AC38 내 팔로우 목록으로 가는 버튼이 있다', async () => {
    const { wrapper } = await mountPeople()
    expect(wrapper.find('[data-link="my-follows"]').attributes('href')).toBe(
      '/users/1/follows?tab=followings',
    )
  })

  it('AC19 추천을 못 불러오면 오류와 다시 시도를 보인다', async () => {
    usersApi.fetchRecommendations.mockReset()
    usersApi.fetchRecommendations
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류' }))
      .mockResolvedValueOnce(RECOMMENDED)
    const { wrapper } = await mountPeople()

    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류')
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(rows(wrapper)).toHaveLength(3)
  })
})

describe('PeopleView 시안 모양 (NU-1h AC-H1)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    usersApi.fetchRecommendations.mockResolvedValue(RECOMMENDED)
  })
  afterEach(() => mounted?.wrapper.unmount())

  it('NU1h AC-H1 제목·리드 한 줄, 사람 행마다 이유와 팔로우 버튼(data-action=toggle-follow)', async () => {
    const { wrapper } = await mountPeople()
    expect(wrapper.find('h1').text()).toBe('함께하는 사람')
    expect(wrapper.text()).toContain('팔로우하면 그 사람의 공개 분석·리뷰·챌린지가 소식에 보여요.')
    const first = rows(wrapper)[0]
    expect(first.find('[data-role="reason"]').exists()).toBe(true)
    expect(first.find('[data-action="toggle-follow"]').text()).toBe('팔로우')
  })
})
