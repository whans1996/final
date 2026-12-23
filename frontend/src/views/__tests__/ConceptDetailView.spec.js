import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { routes } from '@/router'
import { trackPopNavigation } from '@/router/navigation'
import ConceptDetailView from '@/views/concept/ConceptDetailView.vue'
import * as conceptsApi from '@/api/concepts'
import { useAuthStore } from '@/stores/auth'
import { registeredHotkeys } from '@/composables/useHotkeys'
import { apiError, deferred, mountAt } from './viewTestUtils'

vi.mock('@/api/concepts')

function summary(partial) {
  return {
    id: 58,
    name: 'Spring Security 필터 체인',
    category: 'security',
    difficulty: 'JUNIOR',
    summary: '요청은 보안 필터들을 차례로 지난다.',
    wishCount: 9,
    avgRating: 4.2,
    ...partial,
  }
}

function detail(partial) {
  return {
    id: 57,
    name: 'JWT 기반 인증',
    category: 'security',
    difficulty: 'SENIOR',
    summary: 'JWT는 서명한 토큰이다.',
    body: '## 핵심\n- 서버는 **서명**만 검증한다.',
    exampleCode: 'String token = Jwts.builder()\n    .compact();',
    referenceUrl: 'https://docs.spring.io/jwt.html',
    wishCount: 12,
    wished: false,
    avgRating: 4.25,
    appearances: [],
    related: [],
    ...partial,
  }
}

async function mountDetail(path = '/concepts/57') {
  const mounted = await mountAt(ConceptDetailView, path)
  await flushPromises()
  return mounted
}

/** 실제 웹 히스토리처럼 history.state.back을 채워 상세로 들어간다 (메모리 히스토리는 push의 state를 그대로 보관한다). */
async function mountWithBack(back, detailPath = '/concepts/57') {
  setActivePinia(createPinia())
  const router = createRouter({ history: createMemoryHistory(), routes })
  await router.push(back ?? '/')
  await router.push({ path: detailPath, state: back ? { back } : {} })
  await router.isReady()
  const wrapper = mount(ConceptDetailView, { global: { plugins: [router] } })
  await flushPromises()
  return { wrapper, router }
}

const section = (wrapper, name) => wrapper.find(`[data-section="${name}"]`)

describe('ConceptDetailView (F-10 AC9~AC13)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    window.scrollTo = vi.fn()
    // F-11 리뷰 절 기본값 (리뷰 0건)
    conceptsApi.fetchReviews.mockResolvedValue({ items: [], page: 1, size: 10, total: 0 })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  // ── AC9 ──

  it('AC9 헤더·요약·쉬운 설명·예제 코드·출처를 보여 준다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())

    const { wrapper } = await mountDetail()

    expect(conceptsApi.fetchConcept).toHaveBeenCalledWith(57)
    expect(wrapper.find('h1').text()).toBe('JWT 기반 인증')
    const header = wrapper.find('header')
    expect(header.text()).toContain('Security') // K-1 AC12: 원문 대신 라벨
    expect(header.text()).toContain('숙련')
    expect(header.text()).toContain('♡ 12') // F-12 AC12: 찜하지 않은 카드는 빈 하트
    expect(header.text()).toContain('★ 4.3')
    expect(wrapper.text()).toContain('JWT는 서명한 토큰이다.')

    const body = section(wrapper, 'body')
    expect(body.find('h2').text()).toBe('쉬운 설명')
    expect(body.find('h3').text()).toBe('핵심')
    expect(body.find('li strong').text()).toBe('서명')

    const example = section(wrapper, 'example')
    expect(example.find('h2').text()).toBe('예제 코드')
    expect(example.find('pre code').text()).toBe('String token = Jwts.builder()\n    .compact();')

    const link = section(wrapper, 'reference').find('a[target="_blank"]')
    expect(link.attributes('href')).toBe('https://docs.spring.io/jwt.html')
    expect(link.attributes('target')).toBe('_blank')
    expect(link.attributes('rel')).toBe('noopener noreferrer')
  })

  it('AC9 본문·예제·출처가 null이면 그 절을 제목째 숨긴다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(
      detail({ body: null, exampleCode: null, referenceUrl: null }),
    )

    const { wrapper } = await mountDetail()

    expect(wrapper.find('h1').text()).toBe('JWT 기반 인증')
    expect(section(wrapper, 'body').exists()).toBe(false)
    expect(section(wrapper, 'example').exists()).toBe(false)
    expect(section(wrapper, 'reference').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('쉬운 설명')
  })

  it('AC9 출처가 http(s) URL이 아니면 링크로 만들지 않고 글자로 보여 준다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail({ referenceUrl: 'javascript:alert(1)' }))

    const { wrapper } = await mountDetail()

    const reference = section(wrapper, 'reference')
    // 출처 절의 링크는 #291 안내(/licenses) 하나뿐이다
    expect(reference.findAll('a').map((a) => a.attributes('href'))).toEqual(['/licenses'])
    expect(reference.text()).toContain('javascript:alert(1)')
  })

  it('#291 출처 절에 "참고 문서와 라이선스"(/licenses) 안내 링크가 있다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())

    const { wrapper } = await mountDetail()

    const link = section(wrapper, 'reference').find('a[href="/licenses"]')
    expect(link.exists()).toBe(true)
    expect(link.text()).toContain('참고 문서와 라이선스')
  })

  it('AC9 복사를 누르면 예제 코드를 클립보드에 넣고 2초간 "복사됨"이 된다', async () => {
    const writeText = vi.fn().mockResolvedValue()
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true })
    conceptsApi.fetchConcept.mockResolvedValue(detail())
    const { wrapper } = await mountDetail()
    vi.useFakeTimers()

    const button = section(wrapper, 'example').find('button')
    expect(button.text()).toBe('복사')
    await button.trigger('click')
    await flushPromises()

    expect(writeText).toHaveBeenCalledWith('String token = Jwts.builder()\n    .compact();')
    expect(button.text()).toBe('복사됨')
    await vi.advanceTimersByTimeAsync(2000)
    expect(button.text()).toBe('복사')
  })

  it('AC9 복사에 실패하면 "복사하지 못했어요."를 보여 준다', async () => {
    const writeText = vi.fn().mockRejectedValue(new Error('denied'))
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true })
    conceptsApi.fetchConcept.mockResolvedValue(detail())
    const { wrapper } = await mountDetail()

    await section(wrapper, 'example').find('button').trigger('click')
    await flushPromises()

    expect(section(wrapper, 'example').text()).toContain('복사하지 못했어요.')
  })

  // ── AC10 ──

  it('AC10 내 코드 등장 위치를 보여 주고 파일이 있으면 파일 탭으로, 없으면 분석 상세로 간다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(
      detail({
        appearances: [
          {
            analysisId: 31,
            analysisTitle: '쇼핑몰 과제',
            fileId: 412,
            filePath: 'src/JwtProvider.java',
            lineHint: 'L24-L40',
            contextNote: '로그인 성공 시 토큰을 만든다',
          },
          {
            analysisId: 28,
            analysisTitle: 'todo-app',
            fileId: null,
            filePath: null,
            lineHint: null,
            contextNote: null,
          },
        ],
      }),
    )

    const { wrapper } = await mountDetail()

    const appearances = section(wrapper, 'appearances')
    expect(appearances.find('h2').text()).toBe('내 코드에서 등장한 위치')
    const links = appearances.findAll('a')
    expect(links).toHaveLength(2)
    expect(links[0].attributes('href')).toBe('/analyses/31/map?tab=files&file=412')
    // UX-1 (AU-1 AC53): 링크는 파일 이름·줄, 분석·경로와 설명은 링크 밖 줄
    expect(links[0].text()).toBe('내 코드에서는 여기JwtProvider.java L24-L40')
    expect(appearances.text()).toContain('쇼핑몰 과제 · src/JwtProvider.java')
    expect(appearances.text()).toContain('로그인 성공 시 토큰을 만든다')
    expect(links[1].attributes('href')).toBe('/analyses/28')
    expect(links[1].text()).toBe('todo-app')
  })

  it('AC10 등장 위치가 비어 있으면 절 전체를 숨긴다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail({ appearances: [] }))

    const { wrapper } = await mountDetail()

    expect(section(wrapper, 'appearances').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('내 코드에서 등장한 위치')
  })

  // ── AC11 ──

  it('AC11 관련 카드를 ConceptCard로 보여 주고 비어 있으면 절을 숨긴다', async () => {
    conceptsApi.fetchConcept.mockResolvedValueOnce(
      detail({ related: [summary(), summary({ id: 59, name: 'CORS' })] }),
    )
    const { wrapper } = await mountDetail()

    const cards = section(wrapper, 'related').findAll('[data-concept-id]')
    expect(section(wrapper, 'related').find('h2').text()).toBe('관련 카드')
    expect(cards).toHaveLength(2)
    expect(cards[0].attributes('href')).toBe('/concepts/58')
    expect(cards[1].text()).toContain('CORS')

    conceptsApi.fetchConcept.mockResolvedValueOnce(detail({ related: [] }))
    const { wrapper: empty } = await mountDetail()
    expect(section(empty, 'related').exists()).toBe(false)
  })

  it('AC11 같은 화면에서 :id만 바뀌어도 새 카드를 조회하고 맨 위로 스크롤한다', async () => {
    conceptsApi.fetchConcept
      .mockResolvedValueOnce(detail({ related: [summary()] }))
      .mockResolvedValueOnce(detail({ id: 58, name: 'Spring Security 필터 체인' }))
    const { wrapper, router } = await mountDetail()
    window.scrollTo.mockClear()

    await router.push('/concepts/58')
    await flushPromises()

    expect(conceptsApi.fetchConcept).toHaveBeenLastCalledWith(58)
    expect(wrapper.find('h1').text()).toBe('Spring Security 필터 체인')
    expect(window.scrollTo).toHaveBeenCalledWith(0, 0)
  })

  it('UX-17 AC39 카드 사이에서 뒤로 가면 맨 위로 끌어올리지 않는다 (보던 위치는 라우터가 되살린다)', async () => {
    conceptsApi.fetchConcept.mockImplementation((id) => Promise.resolve(detail({ id })))
    const { router } = await mountDetail()
    trackPopNavigation(router)
    await router.push('/concepts/58')
    await flushPromises()
    window.scrollTo.mockClear()

    router.back()
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/concepts/57'))
    await flushPromises()
    expect(window.scrollTo).not.toHaveBeenCalled()
  })

  // ── AC12 ──

  it('AC12 직전 화면이 목록(쿼리 포함)이면 뒤로 가서 검색 조건을 복원한다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())
    conceptsApi.fetchConcepts.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    const { wrapper, router } = await mountWithBack('/concepts?keyword=jwt&page=2')

    await wrapper.find('[data-action="back-to-list"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/concepts?keyword=jwt&page=2')
  })

  it('AC12 직접 진입이면 /concepts로 간다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())
    conceptsApi.fetchConcepts.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    const { wrapper, router } = await mountWithBack(null)

    await wrapper.find('[data-action="back-to-list"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/concepts')
  })

  // ── WP-12b AC18 (U5): 앱 안에서 왔으면 "← 돌아가기"(+Esc), 직접 열었으면 "← 개념 카드 목록" ──

  it.each([
    ['다른 카드 상세', '/concepts/58'],
    ['분석 화면', '/analyses/3'],
    ['복습 화면', '/review'],
  ])(
    'WP-12b AC18 %s에서 왔으면 "← 돌아가기"이고 누르면 직전 화면으로 돌아간다',
    async (_, back) => {
      conceptsApi.fetchConcept.mockResolvedValue(detail())
      const { wrapper, router } = await mountWithBack(back)
      const backSpy = vi.spyOn(router, 'back')

      const button = wrapper.find('[data-action="back-to-list"]')
      expect(button.text()).toBe('돌아가기')
      await button.trigger('click')

      expect(backSpy).toHaveBeenCalledTimes(1)
      wrapper.unmount()
    },
  )

  it('WP-12b AC18 직접 열었으면 "← 개념 카드 목록"이다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())
    const { wrapper } = await mountWithBack(null)

    const back = wrapper.find('[data-action="back-to-list"]')
    expect(back.text()).toBe('개념 카드 목록')
    // UX-6: 직접 열었으면 버튼이 아니라 /concepts 링크다 (새 탭으로 열기·주소 복사가 된다)
    expect(back.element.tagName).toBe('A')
    expect(back.attributes('href')).toBe('/concepts')
    // 하는 일이 없는 Esc는 단축키 도움말(?)에 보이지 않는다 (PR 리뷰)
    expect(registeredHotkeys().map((h) => h.label)).not.toContain('직전 화면으로 돌아가기')
    wrapper.unmount()
  })

  it('WP-12b AC18 앱 안에서 왔으면 Esc로 직전 화면으로 돌아간다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())
    const { wrapper, router } = await mountWithBack('/analyses/3')
    const backSpy = vi.spyOn(router, 'back')
    expect(registeredHotkeys().map((h) => h.label)).toContain('직전 화면으로 돌아가기')

    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', cancelable: true }))

    expect(backSpy).toHaveBeenCalledTimes(1)
    wrapper.unmount()
  })

  it('WP-12b AC18 대화상자·입력창 안에서 누른 Esc와 직접 연 화면의 Esc는 돌아가지 않는다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())
    const { wrapper, router } = await mountWithBack('/analyses/3')
    const backSpy = vi.spyOn(router, 'back')
    const dialog = document.createElement('div')
    dialog.setAttribute('role', 'dialog')
    const inner = document.createElement('button')
    dialog.appendChild(inner)
    document.body.appendChild(dialog)

    inner.dispatchEvent(
      new KeyboardEvent('keydown', { key: 'Escape', cancelable: true, bubbles: true }),
    )
    expect(backSpy).not.toHaveBeenCalled()
    dialog.remove()

    const textarea = document.createElement('textarea')
    document.body.appendChild(textarea)
    textarea.dispatchEvent(
      new KeyboardEvent('keydown', { key: 'Escape', cancelable: true, bubbles: true }),
    )
    expect(backSpy).not.toHaveBeenCalled() // 리뷰를 쓰다 Esc를 눌러도 떠나지 않는다
    textarea.remove()
    wrapper.unmount()

    const direct = await mountWithBack(null)
    const directSpy = vi.spyOn(direct.router, 'back')
    const pushSpy = vi.spyOn(direct.router, 'push')
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', cancelable: true }))
    expect(directSpy).not.toHaveBeenCalled()
    expect(pushSpy).not.toHaveBeenCalled()
    direct.wrapper.unmount()
  })

  // ── AC13 ──

  it('AC13 불러오는 동안 "불러오는 중…"을 보여 준다', async () => {
    conceptsApi.fetchConcept.mockReturnValue(new Promise(() => {}))

    const { wrapper } = await mountDetail()

    expect(wrapper.text()).toContain('불러오는 중…')
    expect(wrapper.find('h1').exists()).toBe(false)
  })

  it('AC13 404 CONCEPT_404면 안내와 목록으로 버튼을 보여 준다', async () => {
    conceptsApi.fetchConcept.mockRejectedValue(
      apiError(404, { code: 'CONCEPT_404', message: '개념 카드를 찾을 수 없어요.' }),
    )
    conceptsApi.fetchConcepts.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })

    const { wrapper, router } = await mountDetail()

    expect(wrapper.text()).toContain('개념 카드를 찾을 수 없어요.')
    await wrapper.find('[data-action="not-found-to-list"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/concepts')
  })

  it('AC13 그 밖의 실패는 서버 message를 보여 준다', async () => {
    conceptsApi.fetchConcept.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버 오류가 발생했습니다.' }),
    )

    const { wrapper } = await mountDetail()

    expect(wrapper.find('[role="alert"]').text()).toBe('서버 오류가 발생했습니다.')
    expect(wrapper.find('[data-action="not-found-to-list"]').exists()).toBe(false)

    // 점검12 다시 시도로 다시 받는다
    const calls = conceptsApi.fetchConcept.mock.calls.length
    await wrapper.get('[data-action="retry-concept"]').trigger('click')
    await flushPromises()
    expect(conceptsApi.fetchConcept).toHaveBeenCalledTimes(calls + 1)
  })

  it('AC13 숫자가 아닌 id는 상세 라우트에 걸리지 않는다', async () => {
    const router = createRouter({ history: createMemoryHistory(), routes })
    await router.push('/concepts/abc')
    expect(router.currentRoute.value.name).toBe('not-found')
    await router.push('/concepts/57')
    expect(router.currentRoute.value.name).toBe('concept-detail')
  })

  // ── F-11 AC13·AC18 (리뷰 절) ──

  it('F-11 AC13 헤더 평점 옆에 리뷰 목록 total을 "리뷰 N"으로 보여 주고 리뷰 절이 붙는다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())
    conceptsApi.fetchReviews.mockResolvedValue({ items: [], page: 1, size: 10, total: 12 })

    const { wrapper } = await mountDetail()

    expect(conceptsApi.fetchReviews).toHaveBeenCalledWith(57, { page: 1, size: 10 })
    expect(wrapper.find('[data-role="review-count"]').text()).toBe('· 리뷰 12')
    expect(section(wrapper, 'reviews').find('h2').text()).toBe('리뷰')
  })

  it('F-11 AC18 리뷰 절이 평점을 바꾸면 헤더 평점과 리뷰 수가 바뀐다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail({ avgRating: 4.25 }))
    const { wrapper } = await mountDetail()

    wrapper
      .findComponent({ name: 'ConceptReviews' })
      .vm.$emit('rating-change', { avgRating: 3.7, reviewCount: 5 })
    await flushPromises()

    expect(wrapper.find('[data-field="rating"]').text()).toBe('★ 3.7')
    expect(wrapper.find('[data-role="review-count"]').text()).toBe('· 리뷰 5')
  })

  it('F-11 AC18 리뷰 목록 조회가 실패해도 카드 본문은 그대로 보이고 리뷰 절에만 message가 보인다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())
    conceptsApi.fetchReviews.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버 오류가 발생했습니다.' }),
    )

    const { wrapper } = await mountDetail()

    expect(wrapper.find('h1').text()).toBe('JWT 기반 인증')
    expect(section(wrapper, 'body').exists()).toBe(true)
    expect(section(wrapper, 'reviews').find('[role="alert"]').text()).toBe(
      '서버 오류가 발생했습니다.',
    )
  })

  it('F-11 AC18 관련 카드로 :id만 바뀌면 새 카드 기준으로 리뷰를 다시 불러온다', async () => {
    conceptsApi.fetchConcept
      .mockResolvedValueOnce(detail({ related: [summary()] }))
      .mockResolvedValueOnce(detail({ id: 58, name: 'Spring Security 필터 체인' }))
    conceptsApi.fetchReviews
      .mockResolvedValueOnce({ items: [], page: 1, size: 10, total: 3 })
      .mockResolvedValueOnce({ items: [], page: 1, size: 10, total: 0 })
    const { wrapper, router } = await mountDetail()
    expect(wrapper.find('[data-role="review-count"]').text()).toBe('· 리뷰 3')

    await router.push('/concepts/58')
    await flushPromises()

    expect(conceptsApi.fetchReviews).toHaveBeenLastCalledWith(58, { page: 1, size: 10 })
    expect(wrapper.find('[data-role="review-count"]').text()).toBe('· 리뷰 0')
  })
})

const ROUTE_WAIT_MS = 5000

describe('ConceptDetailView 글쓰기 버튼 (F-17 AC18)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    window.scrollTo = vi.fn()
    conceptsApi.fetchReviews.mockResolvedValue({ items: [], page: 1, size: 10, total: 0 })
  })

  it('AC18 "이 카드로 글쓰기"는 로그인하면 SC-16에 카드를 붙여, 비로그인이면 로그인 후 돌아오게 보낸다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())

    const guest = await mountDetail()
    await guest.wrapper.find('[data-action="write-post"]').trigger('click')
    await flushPromises()
    // 라우터 이동은 부하가 크면 waitFor 기본 1초를 넘길 수 있다 (#522)
    await vi.waitFor(() => expect(guest.router.currentRoute.value.path).toBe('/login'), {
      timeout: ROUTE_WAIT_MS,
    })
    expect(guest.router.currentRoute.value.query).toEqual({
      redirect: '/community/write?conceptId=57',
    })

    const member = await mountAt(ConceptDetailView, '/concepts/57', {
      beforeNavigate: () =>
        useAuthStore().setSession({
          accessToken: 'access-1',
          user: { id: 7, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
        }),
    })
    await flushPromises()
    await member.wrapper.find('[data-action="write-post"]').trigger('click')
    await flushPromises()
    await vi.waitFor(
      () => expect(member.router.currentRoute.value.fullPath).toBe('/community/write?conceptId=57'),
      { timeout: ROUTE_WAIT_MS },
    )
  })
})

describe('ConceptDetailView 찜 버튼 (F-12 AC12)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    window.scrollTo = vi.fn()
    conceptsApi.fetchReviews.mockResolvedValue({ items: [], page: 1, size: 10, total: 0 })
  })

  it('AC12 헤더 찜 수 자리에 WishButton이 카드의 wished·wishCount로 보인다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail({ wished: true, wishCount: 13 }))

    const { wrapper } = await mountDetail()

    const button = wrapper.find('header [data-action="toggle-wish"]')
    expect(button.text()).toBe('♥ 13')
    expect(button.attributes('aria-pressed')).toBe('true')
  })

  it('AC12 관련 카드로 :id가 바뀌면 새 카드의 찜 여부와 수로 바뀐다', async () => {
    conceptsApi.fetchConcept
      .mockResolvedValueOnce(detail({ wished: true, wishCount: 13, related: [summary()] }))
      .mockResolvedValueOnce(detail({ id: 58, wished: false, wishCount: 3 }))
    const { wrapper, router } = await mountDetail()

    await router.push('/concepts/58')
    await flushPromises()

    const button = wrapper.find('[data-action="toggle-wish"]')
    expect(button.text()).toBe('♡ 3')
    expect(button.attributes('aria-pressed')).toBe('false')
  })

  it('AC13 찜 버튼이 change를 올리면 카드의 wished·wishCount를 바꾼다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail({ wished: false, wishCount: 12 }))
    const { wrapper } = await mountDetail()

    wrapper
      .findComponent({ name: 'WishButton' })
      .vm.$emit('change', { wished: true, wishCount: 20 })
    await flushPromises()

    const button = wrapper.find('[data-action="toggle-wish"]')
    expect(button.text()).toBe('♥ 20')
    expect(button.attributes('aria-pressed')).toBe('true')
  })
})

describe('ConceptDetailView 늦은 응답 (V-4 AC6·AC7)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    window.scrollTo = vi.fn()
    conceptsApi.fetchReviews.mockResolvedValue({ items: [], page: 1, size: 10, total: 0 })
  })

  it('AC6·AC7 이전 id의 늦은 실패와 화면을 떠난 뒤 온 응답은 화면 상태를 바꾸지 않는다', async () => {
    const first = deferred()
    const second = deferred()
    conceptsApi.fetchConcept.mockReturnValueOnce(first.promise).mockReturnValueOnce(second.promise)
    const { wrapper, router } = await mountDetail('/concepts/57')

    await router.push('/concepts/58')
    first.reject(apiError(500, { code: 'COMMON_500', message: '옛 카드 실패' }))
    await flushPromises()
    const vm = wrapper.vm
    expect(vm.loadError).toBe('')
    expect(vm.loading).toBe(true)

    wrapper.unmount()
    second.resolve(detail({ id: 58 }))
    await flushPromises()
    expect(vm.concept).toBeNull()
    expect(vm.loading).toBe(true)
  })

  // 실제 화면 경로: :id가 바뀌면 loading 동안 WishButton이 내려가고 B에서 새로 올라온다. 지금은 Vue가 내려간
  // 컴포넌트의 emit을 버려서 막힌다. 버튼이 내려가지 않게 바뀌면 WishButton의 watch 가드가 막는다 (WishButton.spec AC9)
  it('AC9 A에서 찜을 누르고 관련 카드 B로 넘어간 뒤 온 A의 응답은 B의 찜 상태·수를 바꾸지 않는다', async () => {
    const wish = deferred()
    conceptsApi.wishConcept.mockReturnValue(wish.promise)
    conceptsApi.fetchConcept
      .mockResolvedValueOnce(detail({ wished: false, wishCount: 12, related: [summary()] }))
      .mockResolvedValueOnce(detail({ id: 58, wished: false, wishCount: 3 }))
    const { wrapper, router } = await mountAt(ConceptDetailView, '/concepts/57', {
      beforeNavigate: () =>
        useAuthStore().setSession({
          accessToken: 'access-1',
          user: { id: 7, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
        }),
    })
    await flushPromises()

    await wrapper.find('[data-action="toggle-wish"]').trigger('click')
    expect(conceptsApi.wishConcept).toHaveBeenCalledWith(57)
    await router.push('/concepts/58')
    await flushPromises()
    wish.resolve({ wished: true, wishCount: 13, reviewPlanDate: '2026-11-30' })
    await flushPromises()

    const button = wrapper.find('[data-action="toggle-wish"]')
    expect(button.text()).toBe('♡ 3')
    expect(button.attributes('aria-pressed')).toBe('false')
    expect(button.attributes('disabled')).toBeUndefined()
    expect(wrapper.vm.concept).toMatchObject({ id: 58, wished: false, wishCount: 3 })
  })
})

describe('ConceptDetailView 수준별 설명 (CD-1a)', () => {
  const lv = (level, summaryText = null, body = null) => ({ level, summary: summaryText, body })
  const emptyLevels = [lv('BEGINNER'), lv('JUNIOR', ''), lv('SENIOR')]

  beforeEach(() => {
    vi.resetAllMocks()
    window.scrollTo = vi.fn()
    conceptsApi.fetchReviews.mockResolvedValue({ items: [], page: 1, size: 10, total: 0 })
  })

  it('AC1 수준 글이 모두 비었거나 levels가 깨졌으면 탭 없이 "쉬운 설명"에 공통 본문', async () => {
    for (const levels of [emptyLevels, undefined, 'BEGINNER']) {
      conceptsApi.fetchConcept.mockResolvedValueOnce(detail({ levels, viewerLevel: null }))
      const { wrapper } = await mountDetail()

      const body = section(wrapper, 'body')
      expect(body.find('h2').text()).toBe('쉬운 설명')
      expect(body.find('[role="tablist"]').exists()).toBe(false)
      expect(body.find('li strong').text()).toBe('서명')
    }
  })

  it('AC1 수준 글도 공통 본문도 없으면 절을 제목째 숨긴다', async () => {
    conceptsApi.fetchConcept.mockResolvedValueOnce(detail({ levels: emptyLevels, body: null }))
    const { wrapper } = await mountDetail()
    expect(section(wrapper, 'body').exists()).toBe(false)
  })

  it('AC2 수준 글이 있으면 절 제목이 "수준별 설명"이고 탭이 보인다 (공통 본문이 없어도)', async () => {
    conceptsApi.fetchConcept.mockResolvedValueOnce(
      detail({
        body: null,
        viewerLevel: 'JUNIOR',
        levels: [lv('BEGINNER', '입문 요약'), lv('JUNIOR', '주니어 요약'), lv('SENIOR')],
      }),
    )
    const { wrapper } = await mountDetail()

    const body = section(wrapper, 'body')
    expect(body.find('h2').text()).toBe('수준별 설명')
    expect(body.find('[role="tablist"]').attributes('aria-label')).toBe('설명 수준')
    expect(body.findAll('[role="tab"]')).toHaveLength(2)
    expect(body.find('[role="tab"][data-state="active"]').text()).toContain('주니어')
  })

  it('AC8 탭을 바꾼 뒤 관련 카드로 :id만 바뀌면 새 카드 기준으로 처음 탭을 다시 고른다', async () => {
    const levels = [lv('BEGINNER', '입문 요약'), lv('SENIOR', '숙련 요약')]
    conceptsApi.fetchConcept
      .mockResolvedValueOnce(detail({ levels, viewerLevel: 'BEGINNER', related: [summary()] }))
      .mockResolvedValueOnce(
        detail({ id: 58, levels: [lv('BEGINNER', '새 입문'), lv('SENIOR', '새 숙련')] }),
      )
    const { wrapper, router } = await mountDetail()
    const levelTab = '[data-section="body"] [role="tab"]'
    await wrapper.findAll(levelTab)[1].trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(wrapper.find(`${levelTab}[data-state="active"]`).text()).toBe('숙련')

    await router.push('/concepts/58')
    await flushPromises()

    expect(wrapper.find(`${levelTab}[data-state="active"]`).text()).toBe('입문')
    // UX-17: 한 줄 요약은 머리에서 한 번만 보인다 (탭 안에서 되풀이하지 않는다)
    expect(wrapper.find('[data-field="level-summary"]').text()).toBe('새 입문')
    expect(router.currentRoute.value.fullPath).toBe('/concepts/58')
  })
})

describe('ConceptDetailView NCS 능력단위 절 (K-2a AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    window.scrollTo = vi.fn()
    conceptsApi.fetchReviews.mockResolvedValue({ items: [], page: 1, size: 10, total: 0 })
  })

  it('AC15 연결된 능력단위가 있으면 "NCS 능력단위" 절에 칩과 출처를 보이고, 칩은 거른 목록으로 간다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(
      detail({
        ncsUnits: [
          {
            code: '2001020611_25v6',
            name: 'SW개발 보안 구축',
            level: 5,
            subClass: '보안엔지니어링',
          },
        ],
      }),
    )

    const { wrapper } = await mountDetail()

    const ncs = section(wrapper, 'ncs')
    expect(ncs.find('h2').text()).toBe('NCS 능력단위')
    expect(ncs.text()).toContain('SW개발 보안 구축')
    expect(ncs.text()).toContain('출처: 한국산업인력공단 NCS, 공공데이터포털')
    expect(ncs.find('a[data-role="ncs-unit"]').attributes('href')).toBe(
      '/concepts?ncsUnit=2001020611_25v6',
    )
  })

  it('AC15 연결된 능력단위가 없으면 절을 숨긴다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail({ ncsUnits: [] }))

    const { wrapper } = await mountDetail()

    expect(section(wrapper, 'ncs').exists()).toBe(false)
  })

  it('WP-12b AC14 카드를 불러오면 탭 제목이 "{카드 이름} · 왜이코드"다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())

    await mountDetail()

    expect(document.title).toBe('JWT 기반 인증 · 왜이코드')
  })
})

describe('ConceptDetailView (WP-13a AC4·AC9·AC14 배지·메모·확인 문항 절)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    window.scrollTo = vi.fn()
    conceptsApi.fetchReviews.mockResolvedValue({ items: [], page: 1, size: 10, total: 0 })
    conceptsApi.fetchConceptNote.mockResolvedValue({ content: null, updatedAt: null })
    conceptsApi.fetchConceptCheck.mockResolvedValue({
      conceptId: 57,
      question: "다음 중 'JWT 기반 인증'을 설명한 것은?",
      choices: [
        { conceptId: 57, name: 'JWT 기반 인증', text: '○○는 서명한 토큰이다.' },
        { conceptId: 58, name: '세션', text: '○○은 서버에 상태를 둔다.' },
      ],
    })
  })

  function login() {
    useAuthStore().setSession({
      accessToken: 'access-1',
      user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
    })
  }

  it('UX-1 AU1_AC53 확인 문항 정답 원문은 BE와 같은 순서(주니어 → 숙련 → 요약)로 넘긴다', async () => {
    const level = (lvl, summary) => ({ level: lvl, summary, body: null })
    conceptsApi.fetchConcept.mockResolvedValue(
      detail({ levels: [level('BEGINNER', '입문 요약'), level('JUNIOR', '주니어 요약')] }),
    )
    const { wrapper } = await mountDetail()
    const quiz = wrapper.findComponent({ name: 'ConceptCheckQuiz' })
    expect(quiz.props('summary')).toBe('주니어 요약')

    conceptsApi.fetchConcept.mockResolvedValue(detail({ levels: [] }))
    const second = await mountDetail()
    expect(second.wrapper.findComponent({ name: 'ConceptCheckQuiz' }).props('summary')).toBe(
      'JWT는 서명한 토큰이다.',
    )
  })

  it('WP-13a AC4 제목 옆에 학습 상태 배지가 있고 null이면 없다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail({ learningStatus: 'PLANNED' }))
    const { wrapper } = await mountDetail()
    expect(wrapper.find('header [data-field="learning-status"]').text()).toBe('복습 예정')

    conceptsApi.fetchConcept.mockResolvedValue(detail({ learningStatus: null }))
    const second = await mountDetail()
    expect(second.wrapper.find('[data-field="learning-status"]').exists()).toBe(false)
  })

  it('WP-7b AC8 학습함이면 제목 옆에 학습한 날을 보이고 null이면 없다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(
      detail({
        learningStatus: 'LEARNED',
        myLearning: {
          learnedAt: '2026-12-03T21:15:00+09:00',
          nextPlanId: null,
          nextPlanDate: null,
        },
      }),
    )
    const { wrapper } = await mountDetail()
    expect(wrapper.find('header [data-field="learned-at"]').text()).toBe('12월 3일 학습함')

    conceptsApi.fetchConcept.mockResolvedValue(
      detail({ myLearning: { learnedAt: null, nextPlanId: null, nextPlanDate: null } }),
    )
    const second = await mountDetail()
    expect(second.wrapper.find('[data-field="learned-at"]').exists()).toBe(false)
  })

  it('WP-7b AC12·UC-8 AC8 설명을 다 읽은 자리에 "선수 → 이 개념 → 다음" 흐름이 보이고 학습한 선수에는 ✓', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(
      detail({
        prerequisites: [{ id: 12, name: 'HTTP 헤더', learned: false }],
        nextConcepts: [{ id: 40, name: '필터 체인', learned: false }],
      }),
    )
    const { wrapper } = await mountDetail()
    const line = wrapper.find('[data-role="concept-flow"]')
    expect(line.text()).toContain('먼저')
    expect(line.find('[data-action="prerequisite"]').attributes('href')).toBe('/concepts/12')
    expect(line.find('[data-action="next-concept"]').attributes('href')).toBe('/concepts/40')

    conceptsApi.fetchConcept.mockResolvedValue(
      detail({ prerequisites: [{ id: 12, name: 'HTTP 헤더', learned: true }] }),
    )
    const second = await mountDetail()
    expect(second.wrapper.find('[data-action="prerequisite"]').text()).toContain('✓')

    conceptsApi.fetchConcept.mockResolvedValue(detail({ prerequisites: [] }))
    const third = await mountDetail()
    expect(third.wrapper.find('[data-role="concept-flow"]').exists()).toBe(false)
  })

  it('WP-7b AC13 회원에게만 내 문항 절이 있다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())
    conceptsApi.fetchMyQuestions.mockResolvedValue({ items: [] })
    const guest = await mountDetail()
    expect(guest.wrapper.find('[data-section="my-questions"]').exists()).toBe(false)

    const member = await mountAt(ConceptDetailView, '/concepts/57', { beforeNavigate: login })
    await flushPromises()
    expect(member.wrapper.find('[data-section="my-questions"]').exists()).toBe(true)
    expect(conceptsApi.fetchMyQuestions).toHaveBeenCalledWith(57)
  })

  it('WP-13a AC14 확인 문항 절이 본문 뒤에 있다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())
    const { wrapper } = await mountDetail()

    const order = wrapper.findAll('[data-section]').map((s) => s.attributes('data-section'))
    expect(order.indexOf('check')).toBeGreaterThan(order.indexOf('body'))
    expect(conceptsApi.fetchConceptCheck).toHaveBeenCalledWith(57)
  })

  it('WP-13a AC9 회원에게만 내 메모 절이 있다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(detail())
    const guest = await mountDetail()
    expect(section(guest.wrapper, 'note').exists()).toBe(false)
    expect(conceptsApi.fetchConceptNote).not.toHaveBeenCalled()

    const member = await mountAt(ConceptDetailView, '/concepts/57', { beforeNavigate: login })
    await flushPromises()
    expect(section(member.wrapper, 'note').exists()).toBe(true)
    expect(conceptsApi.fetchConceptNote).toHaveBeenCalledWith(57)
  })
})

// NU-1f AC-F1 · AC-F5 (시안 Q-Learn 개념 상세): 본문 2열(왼쪽 학습, 오른쪽 이 카드와 나)
describe('ConceptDetailView (NU-1f AC-F1·AC-F5)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    window.scrollTo = vi.fn()
    conceptsApi.fetchReviews.mockResolvedValue({ items: [], page: 1, size: 10, total: 0 })
    conceptsApi.fetchConceptNote.mockResolvedValue({ content: null, updatedAt: null })
    conceptsApi.fetchMyQuestions.mockResolvedValue({ items: [] })
    conceptsApi.fetchConceptCheck.mockResolvedValue({
      conceptId: 57,
      question: "다음 중 'JWT 기반 인증'을 설명한 것은?",
      choices: [
        { conceptId: 57, name: 'JWT 기반 인증', text: '○○는 서명한 토큰이다.' },
        { conceptId: 58, name: '세션', text: '○○은 서버에 상태를 둔다.' },
      ],
    })
  })

  function login() {
    useAuthStore().setSession({
      accessToken: 'access-1',
      user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
    })
  }

  const full = () =>
    detail({
      levels: [{ level: 'JUNIOR', summary: '주니어 요약', body: '주니어 본문' }],
      viewerLevel: null,
      appearances: [
        {
          analysisId: 31,
          analysisTitle: '쇼핑몰 과제',
          fileId: 412,
          filePath: 'src/JwtProvider.java',
          lineHint: 'L24-L40',
          contextNote: null,
          grade: 'CODE',
        },
      ],
      ncsUnits: [
        {
          code: '2001020211_23v6',
          name: '서버 프로그램 구현',
          level: 5,
          subClass: '응용SW엔지니어링',
        },
      ],
      related: [summary()],
    })

  it('UX-17 AC40 한 화면에 몰아넣지 않고 설명·확인 문제·실무·내 기록·더 보기 탭으로 나눈다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue({ ...full(), practiceNote: '- 만료는 짧게' })
    const { wrapper, router } = await mountAt(ConceptDetailView, '/concepts/57', {
      beforeNavigate: login,
    })
    await flushPromises()

    const tabs = wrapper.get('[data-tabs="concept"]').findAll('[role="tab"]')
    const own = tabs.filter((t) => !t.element.closest('[data-section="body"]'))
    expect(own.map((t) => t.text())).toEqual([
      '설명',
      '확인 문제',
      '실무·면접',
      '내 기록',
      '리뷰·관련 카드',
    ])
    const panelOf = (name) =>
      wrapper.get(`[data-section="${name}"]`).element.closest('[role="tabpanel"]')
    const read = panelOf('body')
    expect(read.hidden).toBe(false)
    for (const name of ['example', 'appearances']) expect(panelOf(name)).toBe(read)
    for (const name of ['check', 'practice', 'reviews', 'ncs', 'related', 'reference']) {
      expect(panelOf(name)).not.toBe(read)
      expect(panelOf(name).hidden).toBe(true)
    }
    // 다 읽으면 바로 확인으로 잇고, 주소에 남아 새로고침해도 그 탭이다
    await wrapper.get('[data-action="to-check"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query.tab).toBe('check')
    expect(panelOf('check').hidden).toBe(false)
  })

  it('UX-17 AC40 주소의 탭으로 바로 열고, 비회원에게 없는 탭이면 설명을 보인다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(full())
    const more = await mountAt(ConceptDetailView, '/concepts/57?tab=more')
    await flushPromises()
    const panel = (w, name) =>
      w.get(`[data-section="${name}"]`).element.closest('[role="tabpanel"]')
    expect(panel(more.wrapper, 'reviews').hidden).toBe(false)
    const guest = await mountAt(ConceptDetailView, '/concepts/57?tab=mine')
    await flushPromises()
    expect(panel(guest.wrapper, 'body').hidden).toBe(false)
  })

  it('NU1f AC-F5 상세 h1은 카드 이름이고, 회원의 "복습에 추가"는 탭 위 복습 상자 안에 하나뿐이다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(full())
    const { wrapper } = await mountAt(ConceptDetailView, '/concepts/57', { beforeNavigate: login })
    await flushPromises()

    expect(wrapper.findAll('h1').map((h) => h.text())).toEqual(['JWT 기반 인증'])
    const buttons = wrapper.findAll('[data-action="add-review-plan"]')
    expect(buttons).toHaveLength(1)
    expect(buttons[0].element.closest('[data-section="review-plan"]')).not.toBeNull()
    expect(buttons[0].element.closest('[role="tabpanel"]')).toBeNull()
  })
})

describe('ConceptDetailView 그림·실무·면접·내 수준 요약 (UX-7)', () => {
  it('AC76 맨 위는 내 수준 요약이고 사전식 정의는 "정확한 정의" 접기 안이다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(
      detail({
        viewerLevel: 'BEGINNER',
        levels: [
          { level: 'BEGINNER', summary: '입문 한 줄', body: '입문 본문' },
          { level: 'JUNIOR', summary: '주니어 한 줄', body: null },
        ],
      }),
    )
    const { wrapper } = await mountDetail()
    expect(wrapper.get('[data-field="level-summary"]').text()).toBe('입문 한 줄')
    const fold = wrapper.get('details[data-fold="definition"]')
    expect(fold.get('summary').text()).toContain('정확한 정의')
    expect(fold.text()).toContain('JWT는 서명한 토큰이다.')
  })

  it('AC68·AC73 그림·실무·면접 칸은 값이 있을 때만 보이고 그림은 설명 옆이다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue(
      detail({
        levels: [{ level: 'JUNIOR', summary: '주니어 요약', body: '주니어 본문' }],
        diagram: 'flowchart LR\n  A[로그인] --> B[토큰]',
        practiceNote: '- 만료는 짧게',
        interviewNote: '- **Q. 세션과 차이?**',
      }),
    )
    const { wrapper } = await mountDetail()
    // 설명 탭: 왼쪽 설명, 오른쪽 그림 (UX-17 AC40)
    expect(wrapper.get('[data-column="learn"]').find('[data-section="body"]').exists()).toBe(true)
    expect(wrapper.get('aside').find('[data-section="diagram"]').exists()).toBe(true)
    expect(wrapper.find('[data-section="diagram"] svg[role="img"]').exists()).toBe(true)
    expect(wrapper.get('[data-section="practice"]').text()).toContain('만료는 짧게')
    expect(wrapper.get('[data-section="interview"] h2').text()).toBe('면접에서 이렇게 물어요')

    conceptsApi.fetchConcept.mockResolvedValue(detail({}))
    const { wrapper: plain } = await mountDetail()
    expect(plain.find('[data-section="diagram"]').exists()).toBe(false)
    expect(plain.find('[data-section="practice"]').exists()).toBe(false)
  })
})
