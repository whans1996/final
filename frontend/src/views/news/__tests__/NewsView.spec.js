import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import NewsView from '@/views/news/NewsView.vue'
import http from '@/api/http'
import * as newsApi from '@/api/news'
import { routes } from '@/router'

vi.mock('@/api/news', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchNews: vi.fn(),
}))

const Blank = { template: '<div />' }

function news(partial = {}) {
  return {
    id: 31,
    source: '테스트 기술블로그',
    title: 'JWT 재발급을 다시 설계한 이야기',
    url: 'https://blog.example.test/jwt',
    excerpt: '토큰 재발급 흐름을 바꾼 과정을 적었습니다.',
    publishedAt: '2026-12-21T09:00:00+09:00',
    concepts: [
      { id: 12, name: 'JWT 인증', mine: true, analysisId: 42 },
      { id: 51, name: '캐시', mine: false, analysisId: null },
    ],
    related: true,
    ...partial,
  }
}

async function mountView() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/news', component: Blank },
      { path: '/analyses/:id', component: Blank },
      { path: '/concepts/:id', component: Blank },
    ],
  })
  await router.push('/news')
  await router.isReady()
  const wrapper = mount(NewsView, { global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

beforeEach(() => {
  vi.resetAllMocks()
})
afterEach(() => {
  vi.useRealTimers()
})

describe('NewsView 개발 뉴스 (FR-1f AC75·AC76)', () => {
  it('AC76 서버가 준 순서대로 제목·출처·발췌를 보이고 제목은 원문을 새 창으로 연다', async () => {
    vi.mocked(newsApi.fetchNews).mockResolvedValue([
      news(),
      news({ id: 32, title: '가장 새 글', url: 'https://news.example.test/2', related: false }),
    ])

    const wrapper = await mountView()

    expect(newsApi.fetchNews).toHaveBeenCalledWith(expect.objectContaining({ limit: 30 }))
    const rows = wrapper.findAll('[data-news]')
    expect(rows.map((r) => r.attributes('data-news'))).toEqual(['31', '32'])
    const link = rows[0].get('[data-action="open-news"]')
    expect(link.text()).toContain('JWT 재발급을 다시 설계한 이야기')
    expect(link.attributes('href')).toBe('https://blog.example.test/jwt')
    expect(link.attributes('target')).toBe('_blank')
    expect(link.attributes('rel')).toBe('noopener noreferrer')
    expect(rows[0].get('[data-role="source"]').text()).toBe('테스트 기술블로그')
    expect(rows[0].text()).toContain('토큰 재발급 흐름을 바꾼 과정을 적었습니다.')
    expect(rows[0].get('time').attributes('datetime')).toBe('2026-12-21T09:00:00+09:00')
    // UX18 AC18 이어지는 글과 그 밖의 소식을 제목으로 나눈다
    expect(wrapper.findAll('[data-news-group] > h2').map((h) => h.text())).toEqual([
      '내 프로젝트와 이어지는 글',
      '그 밖의 소식',
    ])
    // 내 분석 개념과 겹치는 글만 표시가 붙는다
    expect(rows[0].find('[data-role="related"]').exists()).toBe(true)
    expect(rows[1].find('[data-role="related"]').exists()).toBe(false)
  })

  it('AC76 개념 칩: 내 코드에 나온 개념은 그 분석 방의 서랍 카드로, 아니면 카드 화면으로 간다', async () => {
    vi.mocked(newsApi.fetchNews).mockResolvedValue([news()])

    const wrapper = await mountView()

    const mine = wrapper.get('[data-concept-chip="12"]')
    expect(mine.attributes('data-mine')).toBe('true')
    expect(mine.text()).toContain('JWT 인증')
    expect(mine.text()).toContain('내 코드')
    expect(mine.attributes('href')).toBe('/analyses/42?drawer=card&card=12')
    const other = wrapper.get('[data-concept-chip="51"]')
    expect(other.attributes('href')).toBe('/concepts/51')
    expect(other.text()).toBe('캐시')
  })

  it('AC76 발췌·발행 시각·개념이 없는 글은 그 줄을 그리지 않는다', async () => {
    vi.mocked(newsApi.fetchNews).mockResolvedValue([
      news({ excerpt: null, publishedAt: null, concepts: [], related: false }),
    ])

    const wrapper = await mountView()

    const row = wrapper.get('[data-news="31"]')
    expect(row.find('time').exists()).toBe(false)
    expect(row.find('[data-concept-chip]').exists()).toBe(false)
  })

  it('AC76 불러오는 중 → 빈 목록 안내, 실패하면 에러와 다시 시도', async () => {
    let resolve
    vi.mocked(newsApi.fetchNews).mockReturnValueOnce(new Promise((r) => (resolve = r)))

    const wrapper = await mountView()
    expect(wrapper.get('[role="status"]').text()).toBe('불러오는 중')

    resolve([])
    await flushPromises()
    expect(wrapper.get('[data-empty]').text()).toContain('아직 모은 글이 없어요')

    vi.mocked(newsApi.fetchNews)
      .mockRejectedValueOnce({ response: { data: { message: '잠시 뒤 다시 시도해 주세요.' } } })
      .mockResolvedValueOnce([news()])
    const failed = await mountView()
    expect(failed.get('[role="alert"]').text()).toContain('잠시 뒤 다시 시도해 주세요.')

    await failed.get('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(failed.find('[data-news="31"]').exists()).toBe(true)
  })

  it('AC76 /news는 회원 화면이고 둘러보기 묶음(헤더 탭, UX-17)에 "개발 뉴스"로 들어간다', () => {
    const route = routes.find((r) => r.path === '/news')

    expect(route.meta).toMatchObject({
      title: '개발 뉴스',
      requiresAuth: true,
      navSection: 'community',
    })
    expect(route.meta.nav).toMatchObject({ label: '개발 뉴스', show: 'user' })
    // 옆 메뉴 네 묶음은 그대로 둔다 (UX-8 AC41)
    expect(route.meta.nav.group).toBeUndefined()
  })
})

describe('api/news (FR-1f AC75 계약)', () => {
  it('AC75 GET /news에 limit을 쿼리로 보내고 없으면 붙이지 않는다', async () => {
    setActivePinia(createPinia())
    const actual = await vi.importActual('@/api/news')
    const calls = []
    http.defaults.adapter = async (config) => {
      calls.push(config)
      return { data: [], status: 200, statusText: 'OK', headers: {}, config }
    }

    await actual.fetchNews({ limit: 20 })
    await actual.fetchNews()

    expect(calls.map((c) => [c.method, c.url, c.params])).toEqual([
      ['get', '/news', { limit: 20 }],
      ['get', '/news', undefined],
    ])
  })
})
