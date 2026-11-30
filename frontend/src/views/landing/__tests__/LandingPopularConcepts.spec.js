import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import * as conceptsApi from '@/api/concepts'
import LandingPopularConcepts from '../LandingPopularConcepts.vue'

vi.mock('@/api/concepts')

const stubs = { RouterLink: { props: ['to'], template: '<a :href="to"><slot /></a>' } }
const card = (id) => ({
  id,
  name: `개념 ${id}`,
  category: 'spring',
  difficulty: 'JUNIOR',
  summary: '요약',
  avgRating: 4.5,
  wishCount: 3,
})
const page = (items) => ({ items, page: 1, size: 4, total: items.length })
const apiError = (message) => Object.assign(new Error('x'), { response: { data: { message } } })
const mountSection = () => mount(LandingPopularConcepts, { global: { stubs } })

describe('LandingPopularConcepts (LP-1 AC13)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC13 인기순 4장을 한 번 불러와 카드와 "전체 보기"를 보인다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([card(1), card(2), card(3), card(4)]))
    const w = mountSection()
    await flushPromises()

    expect(conceptsApi.fetchConcepts).toHaveBeenCalledTimes(1)
    expect(conceptsApi.fetchConcepts).toHaveBeenCalledWith(
      { sort: 'POPULAR', size: 4 },
      { signal: expect.any(AbortSignal) },
    )
    expect(w.findAll('[data-concept-id]')).toHaveLength(4)
    expect(w.get('h2').text()).toBeTruthy()
    expect(w.get('[data-action="all-concepts"]').attributes('href')).toBe('/concepts')
  })

  it('AC13 불러오는 동안 "불러오는 중…"을 보인다', async () => {
    conceptsApi.fetchConcepts.mockReturnValue(new Promise(() => {}))
    const w = mountSection()
    await flushPromises()

    expect(w.text()).toContain('불러오는 중…')
  })

  it('AC13 실패하면 서버 message와 "다시 시도"를 보이고, 누르면 다시 부른다', async () => {
    conceptsApi.fetchConcepts.mockRejectedValueOnce(apiError('잠시 후 다시 시도해 주세요.'))
    conceptsApi.fetchConcepts.mockResolvedValueOnce(page([card(1)]))
    const w = mountSection()
    await flushPromises()

    expect(w.get('[role="alert"]').text()).toContain('잠시 후 다시 시도해 주세요.')
    await w.get('[role="alert"] button').trigger('click')
    await flushPromises()

    expect(conceptsApi.fetchConcepts).toHaveBeenCalledTimes(2)
    expect(w.findAll('[data-concept-id]')).toHaveLength(1)
  })

  it('AC13 message가 없는 실패는 기본 문구를 보인다', async () => {
    conceptsApi.fetchConcepts.mockRejectedValue(new Error('network'))
    const w = mountSection()
    await flushPromises()

    expect(w.get('[role="alert"]').text()).not.toBe('')
  })

  it('U-1d AC6 조회가 성공하면 settled를 한 번 낸다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([card(1)]))
    const w = mountSection()
    expect(w.emitted('settled')).toBeUndefined()
    await flushPromises()

    expect(w.emitted('settled')).toHaveLength(1)
  })

  it('U-1d AC6 settled는 조회 결과가 DOM에 그려진 뒤에 낸다 (절 높이를 잴 수 있게)', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([card(1), card(2)]))
    const seen = []
    const w = mount(LandingPopularConcepts, {
      global: { stubs },
      props: { onSettled: () => seen.push(w.findAll('[data-concept-id]').length) },
    })
    await flushPromises()

    expect(seen).toEqual([2])
  })

  it('U-1d AC6 실패해도·0장이어도 settled를 한 번 내고, 다시 시도가 끝나면 또 낸다', async () => {
    conceptsApi.fetchConcepts.mockRejectedValueOnce(new Error('network'))
    conceptsApi.fetchConcepts.mockResolvedValueOnce(page([]))
    const w = mountSection()
    await flushPromises()
    expect(w.emitted('settled')).toHaveLength(1)

    await w.get('[role="alert"] button').trigger('click')
    await flushPromises()

    expect(w.emitted('settled')).toHaveLength(2)
    expect(w.find('section').exists()).toBe(false)
  })

  it('U-1d AC6 화면을 떠난 뒤 늦게 끝난 응답은 settled를 내지 않는다', async () => {
    let resolve
    conceptsApi.fetchConcepts.mockReturnValue(new Promise((res) => (resolve = res)))
    const w = mountSection()
    const emitted = w.emitted()
    w.unmount()
    resolve(page([card(1)]))
    await flushPromises()

    expect(emitted.settled).toBeUndefined()
  })

  it('AC13 0장이면 절 전체를 숨긴다', async () => {
    conceptsApi.fetchConcepts.mockResolvedValue(page([]))
    const w = mountSection()
    await flushPromises()

    expect(w.find('section').exists()).toBe(false)
    expect(w.find('h2').exists()).toBe(false)
  })
})
