import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import UserFollowsView from '@/views/UserFollowsView.vue'
import * as usersApi from '@/api/users'
import * as followsApi from '@/api/follows'
import { useAuthStore } from '@/stores/auth'
import { apiError, deferred, mountAt } from './viewTestUtils'

vi.mock('@/api/users')
vi.mock('@/api/follows', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchFollowStatus: vi.fn(),
  fetchFollowers: vi.fn(),
  fetchFollowings: vi.fn(),
  follow: vi.fn(),
  unfollow: vi.fn(),
}))

const person = (id, nickname = `회원${id}`, level = 'BEGINNER') => ({
  id,
  nickname,
  level,
  followedAt: '2026-11-20T10:00:00+09:00',
})

function page(items, { page = 1, total = items.length } = {}) {
  return { items, page, size: 20, total }
}

const loginAs = (id) => () =>
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id, nickname: '나', level: 'JUNIOR', role: 'USER' },
  })

async function open(path, options) {
  const result = await mountAt(UserFollowsView, path, options)
  await flushPromises()
  return result
}

const ids = (wrapper) =>
  wrapper.findAll('[data-follow-user]').map((li) => Number(li.attributes('data-follow-user')))

describe('UserFollowsView (F-04 AC10)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    usersApi.fetchUser.mockResolvedValue({ id: 3, nickname: '코딩초보', level: 'JUNIOR' })
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 2,
      followingCount: 1,
    })
    followsApi.fetchFollowers.mockResolvedValue(page([person(7, 'java러버', 'JUNIOR'), person(8)]))
    followsApi.fetchFollowings.mockResolvedValue(page([person(9)]))
  })

  it('AC10 제목·탭 수·팔로워 항목(캐릭터 얼굴·닉네임 링크·수준 배지)을 보여 준다', async () => {
    const { wrapper } = await open('/users/3/follows?tab=followers')

    expect(usersApi.fetchUser).toHaveBeenCalledWith(3)
    expect(followsApi.fetchFollowers).toHaveBeenCalledWith(3, 1)
    expect(wrapper.find('h1').text()).toBe('코딩초보님의 팔로우')
    expect(wrapper.find('[data-tab="followers"]').text()).toBe('팔로워 2')
    expect(wrapper.find('[data-tab="followings"]').text()).toBe('팔로잉 1')
    expect(wrapper.find('[data-tab="followers"]').attributes('aria-selected')).toBe('true')
    expect(ids(wrapper)).toEqual([7, 8])
    const first = wrapper.find('[data-follow-user="7"]')
    expect(first.find('[data-role="avatar"]').attributes('data-way')).toBe('face')
    expect(first.find('a').attributes('href')).toBe('/users/7')
    expect(first.find('a').text()).toContain('java러버')
    expect(first.find('[data-role="level"]').text()).toBe('주니어')
    expect(wrapper.find('[data-link="profile"]').attributes('href')).toBe('/users/3')
  })

  it('NU1h AC-H1 보드 모양: 뒤로 링크·tablist 탭(수는 흐린 숫자)·사람 행에 수준, 연출 없이 조용하다', async () => {
    const { wrapper } = await open('/users/3/follows?tab=followers')
    expect(wrapper.find('[data-link="profile"]').text()).toBe('프로필로')
    expect(wrapper.find('[role="tablist"]').attributes('aria-label')).toBe('팔로우')
    expect(wrapper.find('[data-tab="followers"] .font-num').text()).toBe('2')
    expect(wrapper.find('[data-follow-user="7"] [data-role="level"]').text()).not.toBe('')
    expect(wrapper.findAll('[style*="animation:"]')).toHaveLength(0)
  })

  it('AC10 탭을 바꾸면 ?tab=과 맞추고 팔로잉 목록을 부른다', async () => {
    const { wrapper, router } = await open('/users/3/follows?tab=followers')

    await wrapper.find('[data-tab="followings"]').trigger('mousedown')
    await flushPromises()

    expect(router.currentRoute.value.query.tab).toBe('followings')
    expect(followsApi.fetchFollowings).toHaveBeenCalledWith(3, 1)
    expect(ids(wrapper)).toEqual([9])
  })

  it('AC10 잘못된 tab 값이면 팔로워 탭이다', async () => {
    const { wrapper } = await open('/users/3/follows?tab=nope')

    expect(followsApi.fetchFollowers).toHaveBeenCalledWith(3, 1)
    expect(followsApi.fetchFollowings).not.toHaveBeenCalled()
    expect(wrapper.find('[data-tab="followers"]').attributes('aria-selected')).toBe('true')
  })

  it('AC10 "더 보기"는 다음 쪽을 붙이고 이미 보인 id는 거른다', async () => {
    const first = Array.from({ length: 20 }, (_, i) => person(100 - i))
    followsApi.fetchFollowers
      .mockResolvedValueOnce(page(first, { total: 22 }))
      .mockResolvedValueOnce(page([person(81), person(80), person(79)], { page: 2, total: 23 }))
    const { wrapper } = await open('/users/3/follows')

    expect(ids(wrapper)).toHaveLength(20)
    await wrapper.find('[data-action="more"]').trigger('click')
    await flushPromises()

    expect(followsApi.fetchFollowers).toHaveBeenLastCalledWith(3, 2)
    expect(ids(wrapper)).toHaveLength(22)
    expect(ids(wrapper).slice(-2)).toEqual([80, 79])
    // 다음 쪽이 20개보다 적으면 끝이다
    expect(wrapper.find('[data-action="more"]').exists()).toBe(false)
  })

  it('AC10 0명이면 탭별 안내 문구를 보여 준다', async () => {
    followsApi.fetchFollowers.mockResolvedValue(page([]))
    followsApi.fetchFollowings.mockResolvedValue(page([]))

    const { wrapper } = await open('/users/3/follows?tab=followers')
    expect(wrapper.text()).toContain('아직 팔로워가 없어요.')

    await wrapper.find('[data-tab="followings"]').trigger('mousedown')
    await flushPromises()
    expect(wrapper.text()).toContain('아직 팔로우한 사람이 없어요.')
  })

  it('AC10 USER_404면 탈퇴·없는 사용자 안내를 보여 준다', async () => {
    usersApi.fetchUser.mockRejectedValue(
      apiError(404, { code: 'USER_404', message: '존재하지 않거나 탈퇴한 사용자예요.' }),
    )
    followsApi.fetchFollowStatus.mockRejectedValue(
      apiError(404, { code: 'USER_404', message: '존재하지 않거나 탈퇴한 사용자예요.' }),
    )
    followsApi.fetchFollowers.mockRejectedValue(
      apiError(404, { code: 'USER_404', message: '존재하지 않거나 탈퇴한 사용자예요.' }),
    )

    const { wrapper } = await open('/users/3/follows')

    expect(wrapper.text()).toContain('탈퇴했거나 없는 사용자예요.')
    expect(wrapper.find('[data-follow-user]').exists()).toBe(false)
  })

  it('AC10 그 밖의 에러는 서버 message를 보여 준다', async () => {
    followsApi.fetchFollowers.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버에서 오류가 발생했습니다.' }),
    )

    const { wrapper } = await open('/users/3/follows')

    expect(wrapper.find('[role="alert"]').text()).toContain('서버에서 오류가 발생했습니다.')

    // UX-17 AC38: 그 자리에서 다시 부른다
    followsApi.fetchFollowers.mockResolvedValue(page([person(7)]))
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(ids(wrapper)).toEqual([7])
  })
})

describe('UserFollowsView 목록에서 바로 팔로우·취소 (UX-17 AC38)', () => {
  const ME = 3
  const button = (wrapper, id) =>
    wrapper.find(`[data-follow-user="${id}"] [data-action="toggle-follow"]`)
  const message = (wrapper) => wrapper.find('[data-message="follow"]')
  const tabText = (wrapper, tab) => wrapper.find(`[data-tab="${tab}"]`).text()
  const followed = (id) => ({ ...person(id), following: true })
  const range = (from, count) => Array.from({ length: count }, (_, i) => followed(from + i))

  beforeEach(() => {
    vi.resetAllMocks()
    usersApi.fetchUser.mockResolvedValue({ id: ME, nickname: '나', level: 'JUNIOR' })
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 2,
      followingCount: 2,
    })
    followsApi.fetchFollowers.mockResolvedValue(
      page([followed(9), { ...person(8), following: false }]),
    )
    followsApi.fetchFollowings.mockResolvedValue(page([followed(9), followed(10)]))
    followsApi.follow.mockResolvedValue({ following: true, followerCount: 5, followingCount: 0 })
    followsApi.unfollow.mockResolvedValue({ following: false, followerCount: 4, followingCount: 0 })
  })

  it('UX-17 AC38 내 팔로잉 목록에서 취소하면 줄이 사라지고 수가 줄며, 되돌리기로 다시 팔로우한다', async () => {
    const { wrapper } = await open('/users/3/follows?tab=followings', {
      beforeNavigate: loginAs(ME),
      attachTo: document.body,
    })
    expect(wrapper.find('h1').text()).toBe('내 팔로우')
    expect(button(wrapper, 9).text()).toBe('팔로우 취소')

    await button(wrapper, 9).trigger('click')
    await flushPromises()
    expect(followsApi.unfollow).toHaveBeenCalledWith(9)
    expect(ids(wrapper)).toEqual([10])
    expect(tabText(wrapper, 'followings')).toBe('팔로잉 1')
    expect(message(wrapper).text()).toContain('회원9님 팔로우를 취소했어요')
    // 누른 버튼이 사라졌으므로 포커스는 결과 글로 간다. 성공을 실패로 말하지 않는다
    expect(document.activeElement).toBe(message(wrapper).element)
    expect(wrapper.text()).not.toContain('하지 못했어요')

    await wrapper.find('[data-action="undo-unfollow"]').trigger('click')
    await flushPromises()
    expect(followsApi.follow).toHaveBeenCalledWith(9)
    expect(ids(wrapper)).toEqual([9, 10])
    expect(tabText(wrapper, 'followings')).toBe('팔로잉 2')
    expect(message(wrapper).text()).toContain('회원9님을 팔로우했어요')
    expect(wrapper.text()).not.toContain('하지 못했어요')
    wrapper.unmount()
  })

  it('UX-17 AC38 마지막 한 명까지 취소하면 빈 안내와 사람 찾기 버튼이 보인다', async () => {
    followsApi.fetchFollowings.mockResolvedValue(page([followed(9)]))
    const { wrapper } = await open('/users/3/follows?tab=followings', {
      beforeNavigate: loginAs(ME),
    })
    await button(wrapper, 9).trigger('click')
    await flushPromises()

    expect(wrapper.text()).toContain('아직 팔로우한 사람이 없어요.')
    expect(wrapper.find('[data-action="find-people"]').attributes('href')).toBe('/feed?tab=people')
  })

  it('UX-17 AC38 내 팔로워 목록에서는 줄을 남긴 채 맞팔로우·취소하고 팔로잉 수만 바뀐다', async () => {
    const { wrapper } = await open('/users/3/follows?tab=followers', {
      beforeNavigate: loginAs(ME),
    })
    expect(button(wrapper, 8).text()).toBe('팔로우')
    await button(wrapper, 8).trigger('click')
    await flushPromises()

    expect(button(wrapper, 8).text()).toBe('팔로우 취소')
    expect(ids(wrapper)).toEqual([9, 8])
    expect(tabText(wrapper, 'followers')).toBe('팔로워 2')
    expect(tabText(wrapper, 'followings')).toBe('팔로잉 3')
  })

  it('UX-17 AC38 남의 목록에서 취소하면 줄과 그 사람의 수는 그대로고, 나 자신에게는 버튼이 없다', async () => {
    followsApi.fetchFollowings.mockResolvedValue(page([followed(9), person(1)]))
    const { wrapper } = await open('/users/3/follows?tab=followings', {
      beforeNavigate: loginAs(1),
    })
    expect(button(wrapper, 1).exists()).toBe(false)
    expect(wrapper.find('[data-follow-user="1"] [data-role="me"]').text()).toBe('나')

    await button(wrapper, 9).trigger('click')
    await flushPromises()
    expect(ids(wrapper)).toEqual([9, 1])
    expect(button(wrapper, 9).text()).toBe('팔로우')
    expect(tabText(wrapper, 'followings')).toBe('팔로잉 2')
  })

  it('UX-17 AC38 비회원이 누르면 이 목록으로 돌아오는 로그인 화면으로 간다', async () => {
    const { wrapper, router } = await open('/users/3/follows?tab=followers')
    await button(wrapper, 8).trigger('click')
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/login'))

    expect(router.currentRoute.value.query.redirect).toBe('/users/3/follows?tab=followers')
    expect(followsApi.follow).not.toHaveBeenCalled()
  })

  it('UX-17 AC38 실패하면 줄을 그대로 두고 그 줄에 까닭을 보인다', async () => {
    followsApi.unfollow.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버에서 오류가 발생했습니다.' }),
    )
    const { wrapper } = await open('/users/3/follows?tab=followings', {
      beforeNavigate: loginAs(ME),
    })
    await button(wrapper, 9).trigger('click')
    await flushPromises()

    expect(ids(wrapper)).toEqual([9, 10])
    expect(wrapper.find('[data-follow-user="9"] [role="alert"]').text()).toContain('서버에서 오류')
    expect(tabText(wrapper, 'followings')).toBe('팔로잉 2')
  })

  it('UX-17 AC38 취소로 서버 목록이 당겨져도 "더 보기"가 사람을 빠뜨리지 않는다', async () => {
    // 서버의 팔로잉 60명 (id 100~159). 취소하면 뒤가 앞으로 당겨진다
    let server = range(100, 60)
    followsApi.fetchFollowings.mockImplementation(async (_, p) => ({
      items: server.slice((p - 1) * 20, p * 20),
      page: p,
      size: 20,
      total: server.length,
    }))
    followsApi.unfollow.mockImplementation(async (id) => {
      server = server.filter((u) => u.id !== id)
      return { following: false, followerCount: 0, followingCount: 0 }
    })
    const { wrapper } = await open('/users/3/follows?tab=followings', {
      beforeNavigate: loginAs(ME),
    })
    for (const id of [100, 101, 102]) {
      await button(wrapper, id).trigger('click')
      await flushPromises()
    }
    while (wrapper.find('[data-action="more"]').exists()) {
      await wrapper.find('[data-action="more"]').trigger('click')
      await flushPromises()
    }

    expect(ids(wrapper)).toEqual(server.map((u) => u.id))
  })

  it('UX-17 AC38 다른 회원의 목록으로 옮기면 머리와 목록을 다시 부른다', async () => {
    const { router } = await open('/users/3/follows?tab=followers')
    await router.push('/users/4/follows?tab=followers')
    await flushPromises()

    expect(usersApi.fetchUser).toHaveBeenLastCalledWith(4)
    expect(followsApi.fetchFollowers).toHaveBeenLastCalledWith(4, 1)
  })
})

describe('UserFollowsView 머리 늦은 응답 (V-4 AC6·AC7)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 2,
      followingCount: 1,
    })
    followsApi.fetchFollowers.mockResolvedValue(page([]))
    followsApi.fetchFollowings.mockResolvedValue(page([]))
  })

  it('AC6·AC7 이전 회원의 늦은 실패와 화면을 떠난 뒤 온 응답은 머리를 바꾸지 않는다', async () => {
    const first = deferred()
    const second = deferred()
    usersApi.fetchUser.mockReturnValueOnce(first.promise).mockReturnValueOnce(second.promise)
    const { wrapper, router } = await open('/users/3/follows')

    await router.push('/users/4/follows')
    first.reject(apiError(500, { code: 'COMMON_500', message: '옛 회원 실패' }))
    await flushPromises()
    const vm = wrapper.vm
    expect(vm.headError).toBeNull()

    wrapper.unmount()
    second.resolve({ id: 4, nickname: '늦은 닉네임', level: 'JUNIOR' })
    await flushPromises()
    expect(vm.nickname).toBe('')
    expect(vm.status).toBeNull()
  })
})
