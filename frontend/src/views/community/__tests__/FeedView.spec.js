import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { nextTick } from 'vue'
import { flushPromises } from '@vue/test-utils'
import FeedView from '@/views/community/FeedView.vue'
import * as feedApi from '@/api/feed'
import * as followsApi from '@/api/follows'
import { authGuard, routes } from '@/router'
import { useAuthStore } from '@/stores/auth'
import { apiError, mountAt } from '@/views/__tests__/viewTestUtils'
import {
  mockIntersectionObserver,
  mockMatchMedia,
  REDUCED,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/feed', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchFeed: vi.fn(),
}))
vi.mock('@/api/follows')

const ME = 1

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: ME, nickname: '나', level: 'JUNIOR', role: 'USER' },
  })
}

const activity = (id, type = 'POST') => ({
  id,
  type,
  createdAt: '2026-11-20T10:00:00+09:00',
  actor: { id: 7, nickname: 'java러버' },
  target: { id: id + 1000, title: `글 ${id}`, rating: null },
})

function page(items, { page = 1, total = items.length } = {}) {
  return { items, page, size: 20, total }
}

async function open() {
  const result = await mountAt(FeedView, '/feed', { beforeNavigate: login })
  await flushPromises()
  return result
}

const ids = (wrapper) =>
  wrapper.findAll('[data-activity]').map((li) => Number(li.attributes('data-activity')))

describe('FeedView (F-04 AC11)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 0,
      followingCount: 2,
    })
  })

  it('AC11 /feed는 로그인 필요이고 회원 nav "피드"로 들어온다', () => {
    const feed = routes.find((r) => r.path === '/feed')
    expect(feed.meta.requiresAuth).toBe(true)
    expect(feed.meta.nav).toMatchObject({ label: '피드', show: 'user' })
    expect(authGuard({ meta: feed.meta, fullPath: '/feed' }, { isLoggedIn: false })).toEqual({
      name: 'login',
      query: { redirect: '/feed' },
    })
  })

  it('AC11 팔로우한 사람의 활동을 순서대로 보여 주고 모르는 type은 그리지 않는다', async () => {
    feedApi.fetchFeed.mockResolvedValue(
      page([activity(3), activity(2, 'FOLLOW'), activity(1, 'REVIEW')]),
    )

    const { wrapper } = await open()

    expect(feedApi.fetchFeed).toHaveBeenCalledWith(1)
    expect(ids(wrapper)).toEqual([3, 1])
  })

  it('AC11 "더 보기"는 다음 쪽을 붙이고 이미 보인 활동 id는 거른다', async () => {
    const first = Array.from({ length: 20 }, (_, i) => activity(100 - i))
    feedApi.fetchFeed
      .mockResolvedValueOnce(page(first, { total: 23 }))
      .mockResolvedValueOnce(page([activity(81), activity(80)], { page: 2, total: 24 }))

    const { wrapper } = await open()
    await wrapper.find('[data-action="more"]').trigger('click')
    await flushPromises()

    expect(feedApi.fetchFeed).toHaveBeenLastCalledWith(2)
    expect(ids(wrapper)).toHaveLength(21)
    expect(ids(wrapper).at(-1)).toBe(80)
    expect(wrapper.find('[data-action="more"]').exists()).toBe(false)
  })

  it('AC11 팔로우한 사람이 없으면 안내와 커뮤니티 둘러보기 링크를 보여 준다', async () => {
    feedApi.fetchFeed.mockResolvedValue(page([]))
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 0,
      followingCount: 0,
    })

    const { wrapper } = await open()

    expect(followsApi.fetchFollowStatus).toHaveBeenCalledWith(ME)
    expect(wrapper.text()).toContain('아직 팔로우한 사람이 없어요')
    expect(wrapper.find('[data-action="browse-community"]').attributes('href')).toBe('/community')
  })

  it('AC11 빈 피드는 팔로잉 수를 확인할 때까지 빈 안내 대신 "불러오는 중…"이다', async () => {
    feedApi.fetchFeed.mockResolvedValue(page([]))
    let resolve
    followsApi.fetchFollowStatus.mockReturnValue(new Promise((r) => (resolve = r)))

    const { wrapper } = await open()

    expect(wrapper.text()).toContain('불러오는 중…')
    expect(wrapper.text()).not.toContain('새 활동이 없어요')
    expect(wrapper.text()).not.toContain('아직 팔로우한 사람이 없어요')

    resolve({ following: false, followerCount: 0, followingCount: 0 })
    await flushPromises()

    expect(wrapper.text()).not.toContain('불러오는 중…')
    expect(wrapper.text()).toContain('아직 팔로우한 사람이 없어요')
  })

  it('AC11 팔로우는 했지만 활동이 없으면 "새 활동이 없어요"', async () => {
    feedApi.fetchFeed.mockResolvedValue(page([]))

    const { wrapper } = await open()

    expect(wrapper.text()).toContain('새 활동이 없어요')
    expect(wrapper.find('[data-action="browse-community"]').exists()).toBe(false)
  })

  it('AC11 에러는 서버 message를 보여 준다', async () => {
    feedApi.fetchFeed.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버에서 오류가 발생했습니다.' }),
    )

    const { wrapper } = await open()

    expect(wrapper.find('[role="alert"] p').text()).toBe('서버에서 오류가 발생했습니다.')
  })

  it('WP-12b AC22 처음 불러오기가 실패하면 "다시 시도"로 다시 불러 피드를 보인다', async () => {
    feedApi.fetchFeed
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류입니다.' }))
      .mockResolvedValueOnce(page([activity(5)]))
    const { wrapper } = await open()

    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()

    expect(feedApi.fetchFeed).toHaveBeenLastCalledWith(1)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(ids(wrapper)).toEqual([5])
  })

  it('WP-12b AC22 "더 보기"가 실패하면 보이던 활동은 두고 그 자리에서 같은 쪽을 다시 부른다', async () => {
    const first = Array.from({ length: 20 }, (_, i) => activity(100 - i))
    feedApi.fetchFeed
      .mockResolvedValueOnce(page(first, { total: 22 }))
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류입니다.' }))
      .mockResolvedValueOnce(page([activity(80), activity(79)], { page: 2, total: 22 }))
    const { wrapper } = await open()

    await wrapper.find('[data-action="more"]').trigger('click')
    await flushPromises()
    expect(ids(wrapper)).toHaveLength(20)
    expect(wrapper.find('[data-action="more"]').exists()).toBe(false)
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()

    expect(feedApi.fetchFeed).toHaveBeenLastCalledWith(2)
    expect(ids(wrapper)).toHaveLength(22)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
  })
})

describe('FeedView 시간 줄 (NU-1h AC-H1)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 0,
      followingCount: 2,
    })
  })
  afterEach(restoreBrowserMocks)

  it('NU1h AC-H1 제목·리드 한 줄과 시간 줄 위의 활동 카드(보드 선택자)를 보인다', async () => {
    feedApi.fetchFeed.mockResolvedValue(page([activity(3), activity(1, 'REVIEW')]))
    const { wrapper } = await open()
    expect(wrapper.find('h1').text()).toBe('피드')
    expect(wrapper.text()).toContain('내가 팔로우한 사람들이 무엇을 배우고 있는지 보여요.')
    expect(wrapper.find('[data-role="timeline"]').exists()).toBe(true)
    const first = wrapper.find('[data-activity="3"]')
    for (const sel of [
      '[data-link="actor"]',
      '[data-link="actor-avatar"]',
      '[data-link="target"]',
      '[data-role="sentence"]',
    ])
      expect(first.find(sel).exists()).toBe(true)
  })

  it('NU1h AC-H1 머리에는 제목과 리드 한 줄만 있고 따로 있지 않은 "사람 찾기" 버튼은 없다 (reviewer)', async () => {
    feedApi.fetchFeed.mockResolvedValue(page([activity(3)]))
    const { wrapper } = await open()
    const head = wrapper.find('h1').element.parentElement
    expect([...head.children].map((el) => el.tagName)).toEqual(['H1', 'P'])
    expect(wrapper.text()).not.toContain('사람 찾기')
  })

  it('NU1h AC-H1 목록이 화면에 들어오면 시간 줄을 한 번 그린다', async () => {
    mockMatchMedia({})
    const observers = mockIntersectionObserver()
    feedApi.fetchFeed.mockResolvedValue(page([activity(3)]))
    const { wrapper } = await open()
    const line = () => wrapper.find('[data-role="timeline"]').attributes('style')
    expect(line()).toContain('stroke-dashoffset: 1')
    observers.forEach((io) => io.emit(true))
    await nextTick()
    expect(line()).toContain('vn-draw 1400ms')
  })

  it('NU1h AC-H1 동작 줄이기면 시간 줄이 다 그려진 채로 보인다', async () => {
    mockMatchMedia(REDUCED)
    mockIntersectionObserver()
    feedApi.fetchFeed.mockResolvedValue(page([activity(3)]))
    const { wrapper } = await open()
    const line = wrapper.find('[data-role="timeline"]').attributes('style')
    expect(line).toContain('stroke-dashoffset: 0')
    expect(line).not.toContain('animation')
  })
})
