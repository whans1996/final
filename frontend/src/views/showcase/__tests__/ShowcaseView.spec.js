import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import ShowcaseView from '@/views/showcase/ShowcaseView.vue'
import * as showcaseApi from '@/api/showcase'
import * as usersApi from '@/api/users'
import { mountAt } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/showcase')
vi.mock('@/api/users')

function item(partial) {
  return {
    id: 41,
    title: 'RealWorld 블로그 백엔드',
    projectName: 'spring-boot-realworld',
    level: 'JUNIOR',
    summary: '블로그 플랫폼 백엔드다.',
    techStack: ['Spring Boot', 'Spring Security', 'MyBatis'],
    conceptCount: 9,
    createdAt: '2026-12-05T21:10:00',
    owner: { id: 7, nickname: 'vibecoder' },
    ...partial,
  }
}

function apiError(status, data) {
  return Object.assign(new Error('request failed'), { response: { status, data } })
}

async function mountShowcase(path = '/showcase') {
  const mounted = await mountAt(ShowcaseView, path)
  await flushPromises()
  return mounted
}

const lastCall = () => showcaseApi.fetchPublicAnalyses.mock.calls.at(-1)[0]

describe('ShowcaseView (WP-13a AC19)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    showcaseApi.fetchPublicAnalyses.mockResolvedValue({
      items: [item()],
      page: 1,
      size: 20,
      total: 1,
    })
  })

  it('AC19 검색창과 행(제목·요약·스택 3개·닉네임 링크·수준·개념 수·날짜)이 있다', async () => {
    const { wrapper } = await mountShowcase()

    expect(wrapper.find('[data-field="showcase-title"]').text()).toBe(
      '다른 사람은 어떻게 짰을까요?',
    )
    expect(wrapper.find('input[name="keyword"]').exists()).toBe(true)
    const row = wrapper.find('[data-analysis-id="41"]')
    expect(row.find('[data-field="title"]').attributes('href')).toBe('/analyses/41')
    expect(row.find('[data-field="summary"]').classes()).toContain('line-clamp-2')
    expect(row.findAll('[data-field="stack"] [data-tone]').map((b) => b.text())).toEqual([
      'Spring Boot',
      'Spring Security',
      'MyBatis',
    ])
    expect(row.find('[data-field="owner"]').attributes('href')).toBe('/users/7')
    const facts = row.find('[data-field="facts"]').text()
    expect(facts).toContain('주니어')
    expect(facts).toContain('개념 9개')
    expect(facts).toContain('2026.12.05')
    expect(row.find('[data-action="copy-link"]').exists()).toBe(false)
  })

  it('AC19 조건의 정본은 쿼리다 (keyword·page·userId)', async () => {
    usersApi.fetchUser.mockResolvedValue({ id: 7, nickname: 'vibecoder' })
    const { wrapper, router } = await mountShowcase('/showcase?keyword=blog&page=2&userId=7')

    expect(lastCall()).toEqual({ keyword: 'blog', page: 2, userId: 7, size: 20 })
    expect(wrapper.find('input[name="keyword"]').element.value).toBe('blog')

    await wrapper.find('input[name="keyword"]').setValue(' spring ')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ keyword: 'spring', userId: '7' })
    expect(lastCall()).toMatchObject({ keyword: 'spring', page: 1, userId: 7 })
  })

  it('AC19 userId가 있으면 "○○님의 공개 분석"과 "전체 공개 분석 보기" 링크', async () => {
    usersApi.fetchUser.mockResolvedValue({ id: 7, nickname: 'vibecoder' })
    const { wrapper } = await mountShowcase('/showcase?userId=7')

    expect(usersApi.fetchUser).toHaveBeenCalledWith(7)
    expect(wrapper.find('[data-field="showcase-title"]').text()).toBe('vibecoder님의 공개 분석')
    expect(wrapper.find('[data-action="all-showcase"]').attributes('href')).toBe('/showcase')
  })

  it('AC19 빈 목록이면 "아직 공개된 분석이 없어요"', async () => {
    showcaseApi.fetchPublicAnalyses.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    const { wrapper } = await mountShowcase()

    expect(wrapper.find('[data-empty]').text()).toBe('아직 공개된 분석이 없어요')
  })

  it('AC19 실패하면 오류와 다시 시도', async () => {
    showcaseApi.fetchPublicAnalyses
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류입니다.' }))
      .mockResolvedValueOnce({ items: [item()], page: 1, size: 20, total: 1 })
    const { wrapper } = await mountShowcase()

    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류입니다.')
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('[data-analysis-id]')).toHaveLength(1)
  })

  it('AC19 페이지를 바꾸면 쿼리 page가 바뀐다', async () => {
    showcaseApi.fetchPublicAnalyses.mockResolvedValue({
      items: [item()],
      page: 1,
      size: 20,
      total: 45,
    })
    const { wrapper, router } = await mountShowcase()

    await wrapper.find('[data-action="next"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ page: '2' })
  })
})

describe('ShowcaseView 범위 밖 쪽 (WP-13b AC21, #402)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC21 범위 밖 page로 들어와 items가 비고 total>0이면 마지막 쪽으로 바꿔 다시 부른다', async () => {
    const many = Array.from({ length: 20 }, (_, i) => item({ id: 100 + i }))
    showcaseApi.fetchPublicAnalyses
      .mockResolvedValueOnce({ items: [], page: 9, size: 20, total: 25 })
      .mockResolvedValueOnce({ items: many.slice(0, 5), page: 2, size: 20, total: 25 })
    const { wrapper, router } = await mountShowcase('/showcase?page=9&keyword=blog')
    await flushPromises()

    expect(router.currentRoute.value.query).toEqual({ keyword: 'blog', page: '2' })
    expect(lastCall()).toMatchObject({ keyword: 'blog', page: 2 })
    expect(showcaseApi.fetchPublicAnalyses).toHaveBeenCalledTimes(2)
    expect(wrapper.text()).not.toContain('아직 공개된 분석이 없어요')
    expect(wrapper.findAll('[data-analysis-id]')).toHaveLength(5)
  })

  it('AC21 total이 0이면 쪽을 바꾸지 않고 빈 문구만 보인다', async () => {
    showcaseApi.fetchPublicAnalyses.mockResolvedValue({ items: [], page: 3, size: 20, total: 0 })
    const { wrapper, router } = await mountShowcase('/showcase?page=3')

    expect(showcaseApi.fetchPublicAnalyses).toHaveBeenCalledTimes(1)
    expect(router.currentRoute.value.query).toEqual({ page: '3' })
    expect(wrapper.text()).toContain('아직 공개된 분석이 없어요')
  })
})
