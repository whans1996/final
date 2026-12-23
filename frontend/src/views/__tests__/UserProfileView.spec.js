import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import UserMenu from '@/components/shell/UserMenu.vue'
import UserProfileView from '@/views/UserProfileView.vue'
import * as usersApi from '@/api/users'
import * as conceptsApi from '@/api/concepts'
import * as followsApi from '@/api/follows'
import * as challengesApi from '@/api/challenges'
import { useAuthStore } from '@/stores/auth'
import { apiError, deferred, mountAt } from './viewTestUtils'
import { restoreBrowserMocks } from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/users')
vi.mock('@/api/concepts')
vi.mock('@/api/follows')
vi.mock('@/api/challenges')

const PROFILE = {
  id: 3,
  nickname: '코딩초보',
  bio: '스프링 공부 중',
  level: 'JUNIOR',
  createdAt: '2026-11-18T10:30:00+09:00',
}

function login(id) {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })
}

describe('UserProfileView (F-03 AC9)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    // F-04 팔로우 영역 기본값
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 0,
      followingCount: 0,
    })
    // F-12 찜 절 기본값 (0건)
    conceptsApi.fetchUserWishes.mockResolvedValue({ items: [], page: 1, size: 12, total: 0 })
    challengesApi.fetchUserChallenges.mockResolvedValue({ items: [], page: 1, size: 6, total: 0 })
  })

  it('AC9 프로필 정보와 학습 통계 3개를 보여 준다', async () => {
    usersApi.fetchUser.mockResolvedValue(PROFILE)
    usersApi.fetchUserStats.mockResolvedValue({
      analysisCount: 3,
      learnedConceptCount: 12,
      quizAccuracy: 75,
    })

    const { wrapper } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()

    expect(usersApi.fetchUser).toHaveBeenCalledWith(3)
    expect(usersApi.fetchUserStats).toHaveBeenCalledWith(3)
    expect(wrapper.find('h1').text()).toBe('코딩초보')
    expect(wrapper.text()).toContain('주니어')
    expect(wrapper.text()).toContain('스프링 공부 중')
    expect(wrapper.text()).toContain('2026.11.18')
    expect(wrapper.find('[data-stat="analysisCount"]').text()).toContain('3')
    expect(wrapper.find('[data-stat="learnedConceptCount"]').text()).toContain('12')
    expect(wrapper.find('[data-stat="quizAccuracy"]').text()).toContain('75%')
  })

  // NU-1h AC-H1: Q-Social 보드가 FactLine 한 줄을 "3칸을 길로 잇기"로 바꿨다 (spec 5.4 시안 보드가 정한 곳). dl·dt·dd 구조는 그대로
  it('ST-1·NU1h AC-H1 학습 통계는 dl의 dt·dd 3칸이다 (UX-1: 칸 사이 길은 뺐다)', async () => {
    usersApi.fetchUser.mockResolvedValue(PROFILE)
    usersApi.fetchUserStats.mockResolvedValue({
      analysisCount: 3,
      learnedConceptCount: 12,
      quizAccuracy: 75,
    })
    const { wrapper } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()

    const line = wrapper.find('[data-role="learning-stats"]')
    expect(line.element.tagName).toBe('DL')
    expect(line.findAll('dt').map((d) => d.text())).toEqual([
      '완료한 분석',
      '학습한 카드',
      '퀴즈 정답률',
    ])
    expect(line.findAll('dd').map((d) => d.text())).toEqual(['3', '12', '75%'])
    expect(wrapper.find('[data-stat="analysisCount"]').classes()).not.toContain('after:bg-primary')
    // UX18 AC18 길 위에 그 사람 캐릭터가 선다 (장식)
    const road = wrapper.find('[data-role="profile-road"]')
    expect(road.attributes('aria-hidden')).toBe('true')
    expect(road.find('[data-way="buddy"]').exists()).toBe(true)
  })

  it('AC9 퀴즈 기록이 없으면 정답률을 "-"로 보여 준다', async () => {
    usersApi.fetchUser.mockResolvedValue({ ...PROFILE, bio: null })
    usersApi.fetchUserStats.mockResolvedValue({
      analysisCount: 0,
      learnedConceptCount: 0,
      quizAccuracy: null,
    })

    const { wrapper } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()

    expect(wrapper.find('[data-stat="quizAccuracy"]').text()).toContain('-')
    expect(wrapper.find('[data-stat="quizAccuracy"]').text()).not.toContain('%')
  })

  it('AC9 내 프로필이면 정보 수정 링크가 보이고, 다른 사람이면 보이지 않는다', async () => {
    usersApi.fetchUser.mockResolvedValue(PROFILE)
    usersApi.fetchUserStats.mockResolvedValue({
      analysisCount: 0,
      learnedConceptCount: 0,
      quizAccuracy: null,
    })

    const mine = await mountAt(UserProfileView, '/users/3')
    login(3)
    await flushPromises()
    expect(mine.wrapper.find('a[href="/me/settings"]').exists()).toBe(true)

    const others = await mountAt(UserProfileView, '/users/3')
    login(4)
    await flushPromises()
    expect(others.wrapper.find('a[href="/me/settings"]').exists()).toBe(false)
  })

  it('AC9 404면 탈퇴했거나 없는 사용자라고 알려 준다', async () => {
    const notFound = apiError(404, {
      code: 'USER_404',
      message: '존재하지 않거나 탈퇴한 사용자예요.',
    })
    usersApi.fetchUser.mockRejectedValue(notFound)
    usersApi.fetchUserStats.mockRejectedValue(notFound)

    const { wrapper } = await mountAt(UserProfileView, '/users/99')
    await flushPromises()

    expect(wrapper.text()).toContain('탈퇴했거나 없는 사용자예요.')
    // UX-17 AC38: 다시 해도 같으므로 다시 시도 없이 사람 찾기로 보낸다
    expect(wrapper.find('[data-action="retry-profile"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="find-people"]').attributes('href')).toBe('/feed?tab=people')
    expect(wrapper.find('[data-stat="analysisCount"]').exists()).toBe(false)
  })

  it('AC9 그 밖의 에러는 서버 메시지를 보여 준다', async () => {
    const serverError = apiError(500, {
      code: 'COMMON_500',
      message: '서버에서 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.',
    })
    usersApi.fetchUser.mockRejectedValue(serverError)
    usersApi.fetchUserStats.mockRejectedValue(serverError)

    const { wrapper } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toBe(
      '서버에서 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.',
    )
  })

  it('UX-17 AC38 불러오지 못하면 다시 시도와 사람 찾기가 있고, 다시 시도하면 프로필이 나온다', async () => {
    usersApi.fetchUser.mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '오류' }))
    usersApi.fetchUserStats.mockResolvedValue({
      analysisCount: 0,
      learnedConceptCount: 0,
      quizAccuracy: null,
    })
    const { wrapper } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()
    expect(wrapper.find('[data-action="find-people"]').attributes('href')).toBe('/feed?tab=people')

    usersApi.fetchUser.mockResolvedValue(PROFILE)
    await wrapper.find('[data-action="retry-profile"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('h1').text()).toBe('코딩초보')
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
  })

  it('AC9 A→B→A로 빠르게 이동하면 마지막 요청의 응답만 보여 준다', async () => {
    const pending = []
    usersApi.fetchUser.mockImplementation(() => new Promise((resolve) => pending.push(resolve)))
    usersApi.fetchUserStats.mockResolvedValue({
      analysisCount: 0,
      learnedConceptCount: 0,
      quizAccuracy: null,
    })
    const { wrapper, router } = await mountAt(UserProfileView, '/users/3')
    await router.push('/users/4')
    await router.push('/users/3')
    await flushPromises()
    expect(pending).toHaveLength(3)

    // 첫 요청(옛 3번)이 마지막 요청보다 늦게 끝나도 덮어쓰지 않는다
    pending[2]({ ...PROFILE, nickname: '최신' })
    await flushPromises()
    expect(wrapper.find('h1').text()).toBe('최신')
    pending[0]({ ...PROFILE, nickname: '옛날' })
    pending[1]({ ...PROFILE, id: 4, nickname: '사번' })
    await flushPromises()
    expect(wrapper.find('h1').text()).toBe('최신')
  })

  it('AC9 프로필이 아닌 주소로 나가면 id 없이 요청하지 않는다', async () => {
    usersApi.fetchUser.mockResolvedValue(PROFILE)
    usersApi.fetchUserStats.mockResolvedValue({
      analysisCount: 0,
      learnedConceptCount: 0,
      quizAccuracy: null,
    })
    const { router } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()

    await router.push('/')
    await flushPromises()

    expect(usersApi.fetchUser).toHaveBeenCalledTimes(1)
    expect(usersApi.fetchUserStats).toHaveBeenCalledTimes(1)
  })

  // 헤더 닉네임 메뉴(UserMenu)만 띄운다. App 전체를 띄우면 셸·/concepts 화면까지 마운트해 부하 중 5초를 넘겼다 (#343).
  // 회원 셸에 닉네임 메뉴가 붙는 것은 App.spec AC2, 메뉴 항목 전체는 UserMenu.spec AC11이 본다.
  it('AC9 로그인하면 헤더 닉네임 메뉴(F-29b)에 내 프로필 링크가 생긴다', async () => {
    const { wrapper } = await mountAt(UserMenu, '/concepts')
    login(3)
    await flushPromises()

    const trigger = wrapper.find('button[aria-haspopup="menu"]')
    expect(trigger.attributes('aria-label')).toBe('코딩초보 메뉴')
    await trigger.trigger('keydown', { key: 'Enter' })
    await flushPromises()

    const link = document.querySelector('[role="menuitem"][href="/users/3"]')
    expect(link?.textContent.trim()).toBe('프로필')
    wrapper.unmount()
  })
})

describe('UserProfileView 찜한 카드 절 (F-12 AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    // F-04 팔로우 영역 기본값
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 0,
      followingCount: 0,
    })
    conceptsApi.fetchUserWishes.mockResolvedValue({ items: [], page: 1, size: 12, total: 4 })
    challengesApi.fetchUserChallenges.mockResolvedValue({ items: [], page: 1, size: 6, total: 0 })
    usersApi.fetchUserStats.mockResolvedValue({
      analysisCount: 0,
      learnedConceptCount: 0,
      quizAccuracy: null,
    })
  })

  it('AC15 학습 통계 아래에 찜한 카드 절이 보인다', async () => {
    usersApi.fetchUser.mockResolvedValue(PROFILE)

    const { wrapper } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()

    expect(conceptsApi.fetchUserWishes).toHaveBeenCalledWith(3, { page: 1, size: 12 })
    expect(wrapper.find('[data-section="wishes"] h2').text()).toBe('찜한 카드 4')
  })

  it('AC15 프로필이 404면 찜한 카드 절을 그리지 않는다', async () => {
    usersApi.fetchUser.mockRejectedValue(
      apiError(404, { code: 'USER_404', message: '사용자를 찾을 수 없어요.' }),
    )

    const { wrapper } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()

    expect(wrapper.find('[data-section="wishes"]').exists()).toBe(false)
    expect(conceptsApi.fetchUserWishes).not.toHaveBeenCalled()
  })
})

describe('UserProfileView 참여 챌린지 절 (F-25 AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 0,
      followingCount: 0,
    })
    conceptsApi.fetchUserWishes.mockResolvedValue({ items: [], page: 1, size: 12, total: 0 })
    usersApi.fetchUser.mockResolvedValue(PROFILE)
    usersApi.fetchUserStats.mockResolvedValue({
      analysisCount: 0,
      learnedConceptCount: 0,
      quizAccuracy: null,
    })
  })

  it('AC15 프로필에 참여 챌린지 절이 보인다', async () => {
    challengesApi.fetchUserChallenges.mockResolvedValue({
      items: [],
      page: 1,
      size: 6,
      total: 3,
    })

    const { wrapper } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()

    expect(challengesApi.fetchUserChallenges).toHaveBeenCalledWith(3, { page: 1, size: 6 })
    expect(wrapper.find('[data-section="challenges"] h2').text()).toBe('참여 챌린지 3')
  })

  it('AC15 이 절만 실패하면 절 안에 메시지를 보이고 프로필은 그대로다', async () => {
    challengesApi.fetchUserChallenges.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버 오류가 발생했습니다.' }),
    )

    const { wrapper } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()

    expect(wrapper.find('h1').text()).toBe('코딩초보')
    expect(wrapper.find('[data-section="challenges"] [role="alert"]').text()).toBe(
      '서버 오류가 발생했습니다.',
    )
  })
})

describe('UserProfileView 팔로우 영역 (F-04 AC9)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    conceptsApi.fetchUserWishes.mockResolvedValue({ items: [], page: 1, size: 12, total: 0 })
    challengesApi.fetchUserChallenges.mockResolvedValue({ items: [], page: 1, size: 6, total: 0 })
    usersApi.fetchUser.mockResolvedValue(PROFILE)
    usersApi.fetchUserStats.mockResolvedValue({
      analysisCount: 0,
      learnedConceptCount: 0,
      quizAccuracy: null,
    })
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 12,
      followingCount: 3,
    })
  })

  it('AC9 남의 프로필이면 닉네임 아래에 수와 팔로우 버튼이 보인다', async () => {
    const { wrapper } = await mountAt(UserProfileView, '/users/3', {
      beforeNavigate: () => login(9),
    })
    await flushPromises()

    expect(followsApi.fetchFollowStatus).toHaveBeenCalledWith(3)
    const follow = wrapper.find('[data-section="profile-head"] [data-section="follow"]')
    expect(follow.find('[data-link="followers"]').text()).toBe('팔로워 12')
    expect(follow.find('[data-link="followings"]').text()).toBe('팔로잉 3')
    expect(follow.find('[data-action="follow"]').text()).toBe('팔로우')
  })

  it('AC9 내 프로필이면 수만 보이고 팔로우 버튼은 없다', async () => {
    const { wrapper } = await mountAt(UserProfileView, '/users/3', {
      beforeNavigate: () => login(3),
    })
    await flushPromises()

    expect(wrapper.find('[data-link="followers"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="follow"]').exists()).toBe(false)
  })

  it('AC9 팔로우 영역만 실패하면 프로필은 그대로 보인다', async () => {
    followsApi.fetchFollowStatus.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버에서 오류가 발생했습니다.' }),
    )

    const { wrapper } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()

    expect(wrapper.find('h1').text()).toBe('코딩초보')
    expect(wrapper.find('[data-section="follow"] [role="alert"]').text()).toBe(
      '서버에서 오류가 발생했습니다.',
    )
  })
})

describe('UserProfileView 늦은 응답 (V-4 AC6·AC7)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 0,
      followingCount: 0,
    })
    conceptsApi.fetchUserWishes.mockResolvedValue({ items: [], page: 1, size: 12, total: 0 })
    challengesApi.fetchUserChallenges.mockResolvedValue({ items: [], page: 1, size: 6, total: 0 })
    usersApi.fetchUserStats.mockResolvedValue({})
  })

  it('AC6·AC7 이전 id의 늦은 실패와 화면을 떠난 뒤 온 응답은 화면 상태를 바꾸지 않는다', async () => {
    const first = deferred()
    const second = deferred()
    usersApi.fetchUser.mockReturnValueOnce(first.promise).mockReturnValueOnce(second.promise)
    const { wrapper, router } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()

    await router.push('/users/4')
    first.reject(apiError(500, { code: 'COMMON_500', message: '옛 프로필 실패' }))
    await flushPromises()
    const vm = wrapper.vm
    expect(vm.loadError).toBe('')
    expect(vm.loading).toBe(true)

    wrapper.unmount()
    second.resolve({ ...PROFILE, id: 4 })
    await flushPromises()
    expect(vm.profile).toBeNull()
    expect(vm.loading).toBe(true)
  })
})

describe('UserProfileView 학습 통계 3칸 잇기 (NU-1h AC-H1)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    conceptsApi.fetchUserWishes.mockResolvedValue({ items: [], page: 1, size: 12, total: 0 })
    challengesApi.fetchUserChallenges.mockResolvedValue({ items: [], page: 1, size: 6, total: 0 })
    usersApi.fetchUser.mockResolvedValue(PROFILE)
    usersApi.fetchUserStats.mockResolvedValue({
      analysisCount: 3,
      learnedConceptCount: 12,
      quizAccuracy: 75,
    })
    followsApi.fetchFollowStatus.mockResolvedValue({
      following: false,
      followerCount: 12,
      followingCount: 3,
    })
  })
  afterEach(restoreBrowserMocks)

  it('NU1h AC-H1 머리 카드(data-section=profile-head) 안에 닉네임·팔로우 영역이 있다', async () => {
    const { wrapper } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()
    const head = wrapper.find('[data-section="profile-head"]')
    expect(head.find('h1').text()).toBe('코딩초보')
    expect(head.find('[data-section="follow"] [data-link="followers"]').text()).toBe('팔로워 12')
  })

  it('UX-1 AU1_AC55 학습 통계 3칸 사이에 장식 선이 없다', async () => {
    const { wrapper } = await mountAt(UserProfileView, '/users/3')
    await flushPromises()
    const cells = wrapper.findAll('[data-role="learning-stats"] > div')
    expect(cells).toHaveLength(3)
    cells.forEach((c) => {
      expect(c.attributes('style')).toBeUndefined()
      expect(c.classes().some((k) => k.startsWith('after:'))).toBe(false)
    })
  })
})
