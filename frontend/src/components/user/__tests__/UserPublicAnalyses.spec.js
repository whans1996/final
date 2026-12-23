import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import UserPublicAnalyses from '@/components/user/UserPublicAnalyses.vue'
import * as showcaseApi from '@/api/showcase'

vi.mock('@/api/showcase')

function item(partial) {
  return {
    id: 41,
    title: 'RealWorld 블로그 백엔드',
    projectName: 'spring-boot-realworld',
    level: 'JUNIOR',
    summary: '블로그 플랫폼 백엔드다.',
    techStack: ['Spring Boot', 'MyBatis'],
    conceptCount: 9,
    createdAt: '2026-12-05T21:10:00',
    owner: { id: 7, nickname: 'vibecoder' },
    ...partial,
  }
}

function apiError(status, data) {
  return Object.assign(new Error('request failed'), { response: { status, data } })
}

async function mountSection(props) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:p(.*)*', component: { template: '<div />' } }],
  })
  const wrapper = mount(UserPublicAnalyses, {
    props: { userId: 7, isMe: false, ...props },
    global: { plugins: [router] },
  })
  await flushPromises()
  return wrapper
}

describe('UserPublicAnalyses (WP-13a AC18)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC18 그 회원의 공개 분석 최신 5개를 행으로 보이고 행은 분석 상세로 간다', async () => {
    showcaseApi.fetchPublicAnalyses.mockResolvedValue({
      items: [item(), item({ id: 42, title: '두 번째' })],
      page: 1,
      size: 5,
      total: 2,
    })
    const wrapper = await mountSection()

    expect(showcaseApi.fetchPublicAnalyses).toHaveBeenCalledWith({ userId: 7, size: 5 })
    const rows = wrapper.findAll('[data-analysis-id]')
    expect(rows).toHaveLength(2)
    expect(rows[0].find('[data-field="title"]').attributes('href')).toBe('/analyses/41')
    expect(wrapper.find('[data-action="see-all"]').exists()).toBe(false)
  })

  it('AC18 "링크 복사"가 분석 상세 절대 주소를 클립보드에 넣고 알린다', async () => {
    showcaseApi.fetchPublicAnalyses.mockResolvedValue({
      items: [item()],
      page: 1,
      size: 5,
      total: 1,
    })
    const writeText = vi.fn().mockResolvedValue()
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true })
    const wrapper = await mountSection()

    await wrapper.find('[data-action="copy-link"]').trigger('click')
    await flushPromises()

    expect(writeText).toHaveBeenCalledWith(`${window.location.origin}/analyses/41`)
    expect(wrapper.find('[data-message="copied"]').text()).toBe('링크를 복사했어요')
  })

  it('AC18 복사가 막히면 주소를 고를 수 있는 글로 보인다', async () => {
    showcaseApi.fetchPublicAnalyses.mockResolvedValue({
      items: [item()],
      page: 1,
      size: 5,
      total: 1,
    })
    Object.defineProperty(navigator, 'clipboard', {
      value: { writeText: vi.fn().mockRejectedValue(new Error('denied')) },
      configurable: true,
    })
    const wrapper = await mountSection()

    await wrapper.find('[data-action="copy-link"]').trigger('click')
    await flushPromises()

    const input = wrapper.find('[data-message="copy-failed"] input')
    expect(input.element.value).toBe(`${window.location.origin}/analyses/41`)
    expect(input.attributes('readonly')).toBeDefined()
  })

  it('AC18 5개를 넘으면 "모두 보기"가 쇼케이스의 그 회원 목록으로 간다', async () => {
    showcaseApi.fetchPublicAnalyses.mockResolvedValue({
      items: [1, 2, 3, 4, 5].map((id) => item({ id })),
      page: 1,
      size: 5,
      total: 8,
    })
    const wrapper = await mountSection()

    expect(wrapper.find('[data-action="see-all"]').attributes('href')).toBe('/showcase?userId=7')
  })

  it('AC18 없으면 내 프로필은 내 분석 링크까지, 남의 프로필은 문구만', async () => {
    showcaseApi.fetchPublicAnalyses.mockResolvedValue({ items: [], page: 1, size: 5, total: 0 })

    const mine = await mountSection({ isMe: true })
    expect(mine.find('[data-empty]').text()).toContain('공개한 분석이 없어요')
    expect(mine.find('[data-action="my-analyses"]').attributes('href')).toBe('/analyses')

    const other = await mountSection({ isMe: false })
    expect(other.find('[data-empty]').text()).toContain('공개한 분석이 없어요')
    expect(other.find('[data-action="my-analyses"]').exists()).toBe(false)
  })

  it('AC18 불러오지 못하면 절 안에 오류와 다시 시도', async () => {
    showcaseApi.fetchPublicAnalyses
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류입니다.' }))
      .mockResolvedValueOnce({ items: [item()], page: 1, size: 5, total: 1 })
    const wrapper = await mountSection()

    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류입니다.')
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('[data-analysis-id]')).toHaveLength(1)
  })
})
