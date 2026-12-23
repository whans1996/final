import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { routes } from '@/router'
import FollowSummary from '@/components/follow/FollowSummary.vue'
import * as followsApi from '@/api/follows'
import { useAuthStore } from '@/stores/auth'
import { apiError, deferred } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/follows')

function login(id) {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id, nickname: '나', level: 'JUNIOR', role: 'USER' },
  })
}

async function mountSummary(props, { asUser } = {}) {
  const pinia = createPinia()
  setActivePinia(pinia)
  if (asUser) login(asUser)
  const router = createRouter({ history: createMemoryHistory(), routes })
  await router.push(`/users/${props.userId}`)
  await router.isReady()
  const wrapper = mount(FollowSummary, { props, global: { plugins: [pinia, router] } })
  await flushPromises()
  return { wrapper, router }
}

const button = (wrapper) => wrapper.find('[data-action="follow"]')

describe('FollowSummary (F-04 AC9)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 12,
      followingCount: 3,
    })
  })

  it('AC9 팔로워·팔로잉 수를 팔로우 목록 화면 링크로 보여 준다', async () => {
    const { wrapper } = await mountSummary({ userId: 7, isMe: false })

    expect(followsApi.fetchFollowStatus).toHaveBeenCalledWith(7)
    const followers = wrapper.find('[data-link="followers"]')
    const followings = wrapper.find('[data-link="followings"]')
    expect(followers.text()).toBe('팔로워 12')
    expect(followers.attributes('href')).toBe('/users/7/follows?tab=followers')
    expect(followings.text()).toBe('팔로잉 3')
    expect(followings.attributes('href')).toBe('/users/7/follows?tab=followings')
  })

  it('AC9 내 프로필에는 팔로우 버튼이 없다', async () => {
    const { wrapper } = await mountSummary({ userId: 1, isMe: true }, { asUser: 1 })

    expect(wrapper.find('[data-link="followers"]').exists()).toBe(true)
    expect(button(wrapper).exists()).toBe(false)
  })

  it('AC9 팔로우를 누르면 요청 중 비활성 → 응답의 상태와 수로 바꾼다', async () => {
    let resolve
    followsApi.follow.mockReturnValue(new Promise((r) => (resolve = r)))
    const { wrapper } = await mountSummary({ userId: 7, isMe: false }, { asUser: 1 })

    expect(button(wrapper).text()).toBe('팔로우')
    await button(wrapper).trigger('click')
    expect(followsApi.follow).toHaveBeenCalledWith(7)
    expect(button(wrapper).attributes('disabled')).toBeDefined()

    resolve({ following: true, followerCount: 13, followingCount: 3 })
    await flushPromises()

    expect(button(wrapper).attributes('disabled')).toBeUndefined()
    expect(button(wrapper).text()).toBe('팔로우 취소')
    expect(wrapper.find('[data-link="followers"]').text()).toBe('팔로워 13')
  })

  it('UX-17 AC38 팔로우 중이면 마우스를 올리지 않아도 "팔로우 취소"가 보이고 누르면 취소한다', async () => {
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: true,
      followerCount: 13,
      followingCount: 3,
    })
    followsApi.unfollow.mockResolvedValue({
      following: false,
      followerCount: 12,
      followingCount: 3,
    })
    const { wrapper } = await mountSummary({ userId: 7, isMe: false }, { asUser: 1 })

    expect(button(wrapper).text()).toBe('팔로우 취소')
    expect(wrapper.find('[data-role="following"]').text()).toBe('팔로우 중')

    await button(wrapper).trigger('click')
    await flushPromises()

    expect(followsApi.unfollow).toHaveBeenCalledWith(7)
    expect(button(wrapper).text()).toBe('팔로우')
    expect(wrapper.find('[data-link="followers"]').text()).toBe('팔로워 12')
    expect(wrapper.find('[data-role="following"]').exists()).toBe(false)
  })

  it('UX-17 AC38 결과를 글자로 알리고, 팔로우하면 소식으로 가는 길을 둔다', async () => {
    followsApi.follow.mockResolvedValue({ following: true, followerCount: 13, followingCount: 3 })
    followsApi.unfollow.mockResolvedValue({
      following: false,
      followerCount: 12,
      followingCount: 3,
    })
    const { wrapper } = await mountSummary(
      { userId: 7, isMe: false, nickname: '뷰린이' },
      { asUser: 1 },
    )
    const message = () => wrapper.find('[data-message="follow"]')
    expect(message().exists()).toBe(false)

    await button(wrapper).trigger('click')
    await flushPromises()
    expect(message().attributes('role')).toBe('status')
    expect(message().text()).toContain('뷰린이님을 팔로우했어요')
    expect(message().find('a').attributes('href')).toBe('/feed')

    await button(wrapper).trigger('click')
    await flushPromises()
    expect(message().text()).toBe('뷰린이님 팔로우를 취소했어요.')
  })

  it('UX-17 AC38 늦게 로그인이 복원되면 내가 팔로우 중인지 다시 부른다', async () => {
    const { wrapper } = await mountSummary({ userId: 7, isMe: false })
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: true,
      followerCount: 12,
      followingCount: 3,
    })
    login(1)
    await flushPromises()

    expect(followsApi.fetchFollowStatus).toHaveBeenCalledTimes(2)
    expect(button(wrapper).text()).toBe('팔로우 취소')
  })

  it('UX-17 AC38 요청이 끝나기 전에 다른 회원으로 옮기면 새 회원 버튼을 막지 않는다', async () => {
    followsApi.follow.mockReturnValue(deferred().promise)
    const { wrapper } = await mountSummary({ userId: 7, isMe: false }, { asUser: 1 })
    await button(wrapper).trigger('click')
    await wrapper.setProps({ userId: 8 })
    await flushPromises()

    expect(followsApi.fetchFollowStatus).toHaveBeenLastCalledWith(8)
    expect(button(wrapper).attributes('disabled')).toBeUndefined()
  })

  it('AC9 비로그인이 누르면 로그인 화면으로 보낸다', async () => {
    const { wrapper, router } = await mountSummary({ userId: 7, isMe: false })

    await button(wrapper).trigger('click')
    await flushPromises()

    expect(followsApi.follow).not.toHaveBeenCalled()
    // 로그인 화면 컴포넌트를 지연 로드하므로 이동이 끝날 때까지 기다린다
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/login'))
    expect(router.currentRoute.value.query.redirect).toBe('/users/7')
  })

  it('AC9 요청이 실패하면 서버 message를 보이고 상태는 그대로다', async () => {
    followsApi.follow.mockRejectedValue(
      apiError(404, { code: 'USER_404', message: '존재하지 않거나 탈퇴한 사용자예요.' }),
    )
    const { wrapper } = await mountSummary({ userId: 7, isMe: false }, { asUser: 1 })

    await button(wrapper).trigger('click')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toBe('존재하지 않거나 탈퇴한 사용자예요.')
    expect(button(wrapper).text()).toBe('팔로우')
    expect(wrapper.find('[data-link="followers"]').text()).toBe('팔로워 12')
  })

  it('AC9 상태 조회가 실패하면 영역 안에 서버 message를 보인다', async () => {
    followsApi.fetchFollowStatus.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버에서 오류가 발생했습니다.' }),
    )
    const { wrapper } = await mountSummary({ userId: 7, isMe: false })

    expect(wrapper.find('[role="alert"]').text()).toContain('서버에서 오류가 발생했습니다.')
    expect(button(wrapper).exists()).toBe(false)

    // UX-17 AC38: 새로고침하지 않고 여기서 다시 부른다
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 12,
      followingCount: 3,
    })
    await wrapper.find('[data-action="retry-follow"]').trigger('click')
    await flushPromises()
    expect(button(wrapper).text()).toBe('팔로우')
  })
})

describe('FollowSummary 늦은 응답 (V-4 AC6·AC7)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC6·AC7 이전 회원의 늦은 실패와 사라진 뒤 온 응답은 상태를 바꾸지 않는다', async () => {
    const first = deferred()
    const second = deferred()
    followsApi.fetchFollowStatus
      .mockReturnValueOnce(first.promise)
      .mockReturnValueOnce(second.promise)
    const { wrapper } = await mountSummary({ userId: 7, isMe: false })

    await wrapper.setProps({ userId: 8 })
    first.reject(apiError(500, { code: 'COMMON_500', message: '옛 회원 실패' }))
    await flushPromises()
    const vm = wrapper.vm
    expect(vm.loadError).toBe('')

    wrapper.unmount()
    second.resolve({ following: true, followerCount: 1, followingCount: 1 })
    await flushPromises()
    expect(vm.status).toBeNull()
  })
})
