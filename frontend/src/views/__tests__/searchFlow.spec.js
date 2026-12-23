// UX-17 AC37 목록 화면 검색: 한글 조합 중 글자, 끝 공백, 한도, 같은 화면에서 바뀐 검색어를 화면마다 같은 기준으로 본다
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import AnalysisListView from '@/views/AnalysisListView.vue'
import PostListView from '@/views/community/PostListView.vue'
import PeopleView from '@/views/community/PeopleView.vue'
import ShowcaseView from '@/views/showcase/ShowcaseView.vue'
import * as analysesApi from '@/api/analyses'
import * as postsApi from '@/api/posts'
import * as showcaseApi from '@/api/showcase'
import * as usersApi from '@/api/users'
import { useAuthStore } from '@/stores/auth'
import { deferred, mountAt } from './viewTestUtils'

vi.mock('@/api/analyses')
vi.mock('@/api/posts')
vi.mock('@/api/showcase')
vi.mock('@/api/users')
vi.mock('@/api/follows')

const EMPTY = { items: [], page: 1, size: 20, total: 0 }
// 내 프로젝트는 분석이 하나도 없으면 검색 칸이 없다
const ONE_ANALYSIS = { ...EMPTY, items: [{ id: 5, title: '내 분석', status: 'FAILED' }], total: 1 }
const login = () =>
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '나', level: 'JUNIOR', role: 'USER' },
  })

/** 화면마다 [이름, 컴포넌트, 주소, 검색어 쿼리 이름, 한도, 조회 mock, 부른 검색어] */
const SCREENS = [
  [
    '커뮤니티',
    PostListView,
    '/community',
    'keyword',
    50,
    () => postsApi.fetchPosts,
    (call) => call[0].keyword,
  ],
  [
    '공개 분석',
    ShowcaseView,
    '/showcase',
    'keyword',
    50,
    () => showcaseApi.fetchPublicAnalyses,
    (call) => call[0].keyword,
  ],
  [
    '내 프로젝트',
    AnalysisListView,
    '/analyses',
    'keyword',
    50,
    () => analysesApi.fetchAnalyses,
    (call) => call[0].keyword,
  ],
  ['사람 찾기', PeopleView, '/feed', 'q', 30, () => usersApi.searchUsers, (call) => call[0]],
]

let mounted
async function open(component, path) {
  mounted = await mountAt(component, path, { beforeNavigate: login })
  await flushPromises()
  return mounted
}
const box = () => mounted.wrapper.find('input[type="search"]')
async function wait(ms = 300) {
  await vi.advanceTimersByTimeAsync(ms)
  await flushPromises()
}

describe.each(SCREENS)('UX-17 AC37 %s 검색', (_, component, path, param, max, api, wordOf) => {
  beforeEach(() => {
    vi.useFakeTimers()
    vi.resetAllMocks()
    analysesApi.fetchAnalyses.mockResolvedValue(ONE_ANALYSIS)
    postsApi.fetchPosts.mockResolvedValue(EMPTY)
    showcaseApi.fetchPublicAnalyses.mockResolvedValue(EMPTY)
    usersApi.searchUsers.mockResolvedValue(EMPTY)
    usersApi.fetchRecommendations.mockResolvedValue({ items: [] })
  })
  afterEach(() => {
    mounted?.wrapper.unmount()
    vi.useRealTimers()
  })

  const lastWord = () => wordOf(api().mock.calls.at(-1))

  it('UX-17 AC37 한글을 조합하는 중인 마지막 글자까지 검색한다', async () => {
    const { router } = await open(component, path)
    // 한글 입력기는 마지막 글자를 다음 글자·Enter 전까지 조합 중으로 둔다 (compositionend가 오지 않는다)
    box().element.dispatchEvent(new Event('compositionstart'))
    box().element.value = '결제'
    box().element.dispatchEvent(new Event('input', { bubbles: true }))
    await wait()

    expect(router.currentRoute.value.query[param]).toBe('결제')
    expect(lastWord()).toBe('결제')
  })

  it('UX-17 AC37 낱말 사이 공백에서 멈춰도 공백을 지우지 않는다', async () => {
    await open(component, path)
    await box().setValue('spring ')
    await wait()

    expect(lastWord()).toBe('spring')
    expect(box().element.value).toBe('spring ')
  })

  it('UX-17 AC37 공백만 넣으면 검색하지 않고, 특수문자는 그대로 보낸다', async () => {
    const { router } = await open(component, path)
    const before = api().mock.calls.length
    await box().setValue('   ')
    await wait()
    expect(api().mock.calls).toHaveLength(before)
    expect(router.currentRoute.value.query[param]).toBeUndefined()

    await box().setValue('100%_&#?')
    await wait()
    expect(lastWord()).toBe('100%_&#?')
  })

  it('UX-17 AC37 주소의 검색어로 시작하고 같은 화면에서 주소의 검색어가 바뀌면 다시 찾는다', async () => {
    const { router } = await open(component, `${path}?${param}=jwt`)
    expect(box().element.value).toBe('jwt')
    expect(lastWord()).toBe('jwt')

    await router.push(`${path}?${param}=mybatis`)
    await flushPromises()
    expect(box().element.value).toBe('mybatis')
    expect(lastWord()).toBe('mybatis')
  })

  it('UX-17 AC37 주소의 검색어가 한도를 넘으면 한도까지만 보낸다 (400 대신 결과)', async () => {
    await open(component, `${path}?${param}=${'a'.repeat(max + 10)}`)
    expect(lastWord()).toBe('a'.repeat(max))
  })

  it('UX-17 AC37 먼저 보낸 검색의 늦은 응답은 새 결과를 덮지 않는다', async () => {
    const slow = deferred()
    api().mockReturnValueOnce(slow.promise)
    const { router, wrapper } = await open(component, `${path}?${param}=a`)
    await router.push(`${path}?${param}=ab`)
    await flushPromises()
    const shown = wrapper.html()

    slow.resolve({
      ...EMPTY,
      items: [{ id: 99, title: '늦은 결과', nickname: '늦은 결과', owner: {}, techStack: [] }],
      total: 1,
    })
    await flushPromises()
    expect(wrapper.html()).toBe(shown)
  })
})

describe('UX-17 AC37 검색 결과 없음 문구', () => {
  beforeEach(() => vi.resetAllMocks())

  it('UX-17 AC37 커뮤니티에서 맞는 글이 없으면 검색어를 담아 알리고 글쓰기 권유 대신 검색 초기화를 둔다', async () => {
    postsApi.fetchPosts.mockResolvedValue(EMPTY)
    const { wrapper } = await open(PostListView, '/community?keyword=없음')

    const empty = wrapper.find('[data-section="empty"]')
    expect(empty.text()).toContain("'없음'에 맞는 글이 없어요")
    expect(empty.text()).not.toContain('막힌 코드나')
    expect(empty.find('[data-action="reset-search"]').exists()).toBe(true)
  })
})

describe('UX-17 AC37 사람 찾기', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    usersApi.fetchRecommendations.mockResolvedValue({ items: [] })
    usersApi.searchUsers.mockResolvedValue(EMPTY)
  })

  it('UX-17 AC37 Enter(폼 제출)는 기다리지 않고 바로 찾는다', async () => {
    const { wrapper, router } = await open(PeopleView, '/feed?tab=people')
    await wrapper.find('input[type="search"]').setValue('스프링')
    await wrapper.find('form[role="search"]').trigger('submit')
    await flushPromises()

    expect(usersApi.searchUsers).toHaveBeenCalledWith('스프링', 1)
    expect(router.currentRoute.value.query).toEqual({ tab: 'people', q: '스프링' })
  })

  it('UX-17 AC37 다른 화면으로 떠날 때 추천을 새로 부르지 않는다', async () => {
    const { router } = await open(PeopleView, '/feed?tab=people&q=a')
    await router.push('/users/3')
    await flushPromises()

    expect(usersApi.fetchRecommendations).not.toHaveBeenCalled()
  })
})
