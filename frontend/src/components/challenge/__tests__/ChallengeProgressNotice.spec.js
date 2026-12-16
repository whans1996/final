import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import ChallengeProgressNotice from '@/components/challenge/ChallengeProgressNotice.vue'
import * as challengesApi from '@/api/challenges'
import { routes } from '@/router'
import { apiError, deferred } from '@/views/__tests__/viewTestUtils'
import { myChallenge, page } from './fixtures'
import { mockMatchMedia, restoreBrowserMocks } from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/challenges', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchMyChallenges: vi.fn(),
}))

async function mountNotice(props) {
  const router = createRouter({ history: createMemoryHistory(), routes })
  await router.push('/')
  await router.isReady()
  const wrapper = mount(ChallengeProgressNotice, { props, global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

describe('ChallengeProgressNotice (#211 완료 화면의 챌린지 진행)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('#211 진행 중인 내 챌린지 중 같은 목표 유형만 달성도와 상세 링크로 보여 준다', async () => {
    challengesApi.fetchMyChallenges.mockResolvedValue(
      page([
        myChallenge(1, { title: '퀴즈 10번', progress: 4 }),
        myChallenge(2, { goalType: 'REVIEW_COUNT', title: '복습 5번' }),
        myChallenge(3, {
          title: '퀴즈 3번',
          goalValue: 3,
          progress: 3,
          completedAt: '2026-11-26T10:00:00+09:00',
        }),
      ]),
    )

    const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT' })

    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledWith({
      status: 'ONGOING',
      size: 50,
      page: 1,
    })
    const items = wrapper.findAll('[data-challenge-id]')
    expect(items.map((i) => i.attributes('data-challenge-id'))).toEqual(['1', '3'])
    expect(items[0].find('a').attributes('href')).toBe('/challenges/1')
    expect(items[0].text()).toContain('퀴즈 10번')
    expect(items[0].text()).toContain('4 / 10회')
    expect(items[0].find('[data-badge="completed"]').exists()).toBe(false)
    expect(items[1].find('[data-badge="completed"]').text()).toBe('달성 완료')
    const section = wrapper.find('[data-section="challenge-progress"]')
    expect(section.attributes('role')).toBe('status')
    expect(section.attributes('aria-labelledby')).toBe(section.find('h2').attributes('id'))
    expect(section.find('h2 [aria-hidden="true"]').text()).toBe('🏁')
  })

  it('#225 진행 중 참여 챌린지가 한 페이지를 넘으면 다음 페이지까지 이어 받아 거른다', async () => {
    const first = Array.from({ length: 50 }, (_, i) =>
      myChallenge(i + 1, { goalType: 'REVIEW_COUNT' }),
    )
    challengesApi.fetchMyChallenges
      .mockResolvedValueOnce(page(first, { size: 50, total: 52 }))
      .mockResolvedValueOnce(
        page([myChallenge(51, { goalType: 'REVIEW_COUNT' }), myChallenge(52)], {
          page: 2,
          size: 50,
          total: 52,
        }),
      )

    const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT' })

    expect(challengesApi.fetchMyChallenges).toHaveBeenNthCalledWith(1, {
      status: 'ONGOING',
      size: 50,
      page: 1,
    })
    expect(challengesApi.fetchMyChallenges).toHaveBeenNthCalledWith(2, {
      status: 'ONGOING',
      size: 50,
      page: 2,
    })
    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledTimes(2)
    expect(
      wrapper.findAll('[data-challenge-id]').map((i) => i.attributes('data-challenge-id')),
    ).toEqual(['52'])
  })

  it('#225 total이 줄어 빈 페이지가 오면 더 부르지 않는다', async () => {
    challengesApi.fetchMyChallenges
      .mockResolvedValueOnce(page([myChallenge(1)], { size: 50, total: 120 }))
      .mockResolvedValueOnce(page([], { page: 2, size: 50, total: 1 }))

    const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT' })

    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledTimes(2)
    expect(wrapper.findAll('[data-challenge-id]')).toHaveLength(1)
  })

  it('#225 받는 사이 항목이 밀려 겹치면 한 번만 보인다', async () => {
    const first = Array.from({ length: 50 }, (_, i) => myChallenge(i + 1))
    challengesApi.fetchMyChallenges
      .mockResolvedValueOnce(page(first, { size: 50, total: 51 }))
      .mockResolvedValueOnce(page([myChallenge(50)], { page: 2, size: 50, total: 51 }))

    const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT' })

    expect(wrapper.findAll('[data-challenge-id]')).toHaveLength(50)
  })

  it('#225 페이지는 20번까지만 이어 받는다', async () => {
    challengesApi.fetchMyChallenges.mockImplementation(({ page: p }) =>
      Promise.resolve(page([myChallenge(p)], { page: p, size: 50, total: 5000 })),
    )

    const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT' })

    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledTimes(20)
    expect(wrapper.findAll('[data-challenge-id]')).toHaveLength(20)
  })

  it('#225 중간 페이지가 실패하면 아무것도 보이지 않는다', async () => {
    challengesApi.fetchMyChallenges
      .mockResolvedValueOnce(page([myChallenge(1)], { size: 50, total: 60 }))
      .mockRejectedValueOnce(apiError(500, { message: '서버 오류' }))

    const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT' })

    expect(wrapper.find('[data-section="challenge-progress"]').exists()).toBe(false)
  })

  it('#225 여러 페이지를 받는 중에 refreshKey가 바뀌면 옛 요청 결과는 버린다', async () => {
    let resolveOldSecond
    challengesApi.fetchMyChallenges
      .mockResolvedValueOnce(page([myChallenge(1, { progress: 1 })], { size: 50, total: 2 }))
      .mockReturnValueOnce(
        new Promise((resolve) => {
          resolveOldSecond = resolve
        }),
      )
      .mockResolvedValueOnce(page([myChallenge(1, { progress: 7 })], { size: 50, total: 1 }))

    const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT', refreshKey: 1 })
    await wrapper.setProps({ refreshKey: 2 })
    await flushPromises()
    resolveOldSecond(page([myChallenge(2)], { page: 2, size: 50, total: 2 }))
    await flushPromises()

    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledTimes(3)
    const items = wrapper.findAll('[data-challenge-id]')
    expect(items.map((i) => i.attributes('data-challenge-id'))).toEqual(['1'])
    expect(items[0].text()).toContain('7 / 10회')
  })

  it('#211 같은 유형의 챌린지가 없거나 조회가 실패하면 아무것도 보이지 않는다', async () => {
    challengesApi.fetchMyChallenges.mockResolvedValue(
      page([myChallenge(2, { goalType: 'REVIEW_COUNT' })]),
    )
    const empty = await mountNotice({ goalType: 'ANALYSIS_COUNT' })
    expect(empty.find('[data-section="challenge-progress"]').exists()).toBe(false)

    challengesApi.fetchMyChallenges.mockRejectedValue(apiError(500, { message: '서버 오류' }))
    const failed = await mountNotice({ goalType: 'QUIZ_COUNT' })
    expect(failed.find('[data-section="challenge-progress"]').exists()).toBe(false)
    expect(failed.find('[role="alert"]').exists()).toBe(false)
  })

  it('#211 refreshKey가 바뀌면 다시 불러온다', async () => {
    challengesApi.fetchMyChallenges.mockResolvedValue(page([myChallenge(1, { progress: 4 })]))
    const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT', refreshKey: 1 })

    challengesApi.fetchMyChallenges.mockResolvedValue(page([myChallenge(1, { progress: 5 })]))
    await wrapper.setProps({ refreshKey: 2 })
    await flushPromises()

    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-challenge-id="1"]').text()).toContain('5 / 10회')
  })
  describe('U-1c AC9 방금 달성', () => {
    const SINCE = '2026-11-30T10:00:05+09:00'
    const fresh = myChallenge(1, {
      goalValue: 3,
      progress: 3,
      completedAt: '2026-11-30T10:00:05.400+09:00',
    })
    const old = myChallenge(2, {
      goalValue: 3,
      progress: 3,
      completedAt: '2026-11-26T10:00:00+09:00',
    })

    it('NU1h 방금 달성은 튀기(scale) 없이 초록 펜 동그라미를 들어올 때 한 번 그린다', async () => {
      challengesApi.fetchMyChallenges.mockResolvedValue(page([fresh, old]))

      const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT', since: SINCE, refreshKey: 1 })

      const row = wrapper.get('[data-challenge-id="1"]')
      expect(row.find('[data-variant="circle"]').exists()).toBe(true)
      expect(row.get('[data-badge="just-completed"]').classes()).not.toContain('bg-highlight')
      const stroke = row.get('[data-role="pen-stroke"]')
      expect(stroke.attributes('style')).toContain('vn-draw')
      expect(row.html()).not.toMatch(/scale\(/)
    })

    it('NU1h 동작 줄이기면 동그라미가 처음부터 다 그려진 끝 상태다', async () => {
      mockMatchMedia({ '(prefers-reduced-motion: reduce)': true })
      try {
        challengesApi.fetchMyChallenges.mockResolvedValue(page([fresh]))

        const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT', since: SINCE, refreshKey: 1 })

        const stroke = wrapper.get('[data-challenge-id="1"] [data-role="pen-stroke"]')
        expect(stroke.attributes('style')).not.toContain('vn-draw')
        expect(stroke.attributes('style')).toMatch(/stroke-dashoffset: 0/)
      } finally {
        restoreBrowserMocks()
      }
    })

    it('AC9 since 뒤 달성한 챌린지는 "방금 달성!" 배지와 just-completed를 한 번 준다', async () => {
      challengesApi.fetchMyChallenges.mockResolvedValue(page([fresh, old]))

      const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT', since: SINCE, refreshKey: 1 })

      const [first, second] = wrapper.findAll('[data-challenge-id]')
      expect(first.get('[data-badge="just-completed"]').text()).toBe('방금 달성!')
      expect(first.find('[data-badge="completed"]').exists()).toBe(false)
      expect(second.get('[data-badge="completed"]').text()).toBe('달성 완료')
      expect(wrapper.emitted('just-completed')).toEqual([[[1]]])
    })

    it('AC9 다시 불러와도 배지는 유지하고 다시 축하하지 않는다', async () => {
      challengesApi.fetchMyChallenges.mockResolvedValue(page([fresh, old]))
      const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT', since: SINCE, refreshKey: 1 })

      await wrapper.setProps({ refreshKey: 2, since: '2026-11-30T10:05:00+09:00' })
      await flushPromises()

      expect(challengesApi.fetchMyChallenges).toHaveBeenCalledTimes(2)
      expect(wrapper.find('[data-challenge-id="1"] [data-badge="just-completed"]').exists()).toBe(
        true,
      )
      expect(wrapper.emitted('just-completed')).toHaveLength(1)
    })

    it('AC9 since가 없으면 지금처럼 "달성 완료"이고 축하하지 않는다', async () => {
      challengesApi.fetchMyChallenges.mockResolvedValue(page([fresh]))

      const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT' })

      expect(wrapper.get('[data-badge="completed"]').text()).toBe('달성 완료')
      expect(wrapper.find('[data-badge="just-completed"]').exists()).toBe(false)
      expect(wrapper.emitted('just-completed')).toBeUndefined()
    })

    it('AC9 since 뒤 새로 달성한 챌린지가 다시 불러올 때 생기면 그때 축하한다', async () => {
      const ongoing = myChallenge(1, { goalValue: 3, progress: 2 })
      challengesApi.fetchMyChallenges.mockResolvedValueOnce(page([ongoing]))
      const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT', since: SINCE, refreshKey: 1 })
      expect(wrapper.emitted('just-completed')).toBeUndefined()

      challengesApi.fetchMyChallenges.mockResolvedValueOnce(page([fresh]))
      await wrapper.setProps({ refreshKey: 2 })
      await flushPromises()

      expect(wrapper.find('[data-badge="just-completed"]').exists()).toBe(true)
      expect(wrapper.emitted('just-completed')).toEqual([[[1]]])
    })

    it('AC9 조회가 끝나기 전에 활동이 이어지면 아직 판정하지 못한 첫 활동 시각부터 본다 (Codex 리뷰)', async () => {
      const first = deferred()
      const second = deferred()
      challengesApi.fetchMyChallenges
        .mockReturnValueOnce(first.promise)
        .mockReturnValueOnce(second.promise)
      const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT', since: SINCE, refreshKey: 1 })

      await wrapper.setProps({ refreshKey: 2, since: '2026-11-30T10:00:06+09:00' })
      first.resolve(page([fresh]))
      second.resolve(page([fresh]))
      await flushPromises()

      expect(wrapper.find('[data-badge="just-completed"]').exists()).toBe(true)
      expect(wrapper.emitted('just-completed')).toEqual([[[1]]])
    })

    it('AC9 판정한 뒤의 활동은 그 활동 시각부터 본다', async () => {
      challengesApi.fetchMyChallenges.mockResolvedValue(page([]))
      const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT', since: SINCE, refreshKey: 1 })

      challengesApi.fetchMyChallenges.mockResolvedValue(page([fresh]))
      await wrapper.setProps({ refreshKey: 2, since: '2026-11-30T10:00:06+09:00' })
      await flushPromises()

      expect(wrapper.find('[data-badge="just-completed"]').exists()).toBe(false)
      expect(wrapper.emitted('just-completed')).toBeUndefined()
    })

    it('AC11 동작 줄이기여도 "방금 달성!" 배지와 just-completed는 그대로다', async () => {
      window.matchMedia = vi.fn(() => ({
        matches: true,
        addEventListener: vi.fn(),
        removeEventListener: vi.fn(),
      }))
      try {
        challengesApi.fetchMyChallenges.mockResolvedValue(page([fresh]))

        const wrapper = await mountNotice({ goalType: 'QUIZ_COUNT', since: SINCE, refreshKey: 1 })

        expect(wrapper.get('[data-badge="just-completed"]').text()).toBe('방금 달성!')
        expect(wrapper.find('[data-pop="on"]').exists()).toBe(false)
        expect(wrapper.emitted('just-completed')).toEqual([[[1]]])
      } finally {
        delete window.matchMedia
      }
    })
  })
})
