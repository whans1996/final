import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import ChallengeCard from '@/components/challenge/ChallengeCard.vue'
import ChallengeProgressBar from '@/components/challenge/ChallengeProgressBar.vue'
import { routes } from '@/router'
import { challengeSummary, myChallenge } from './fixtures'
import {
  mockMatchMedia,
  REDUCED,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

async function mountCard(challenge) {
  const router = createRouter({ history: createMemoryHistory(), routes })
  await router.push('/')
  await router.isReady()
  return mount(ChallengeCard, { props: { challenge }, global: { plugins: [router] } })
}

describe('ChallengeCard (F-25 AC12)', () => {
  it('AC12 이미지·제목·기간·목표·참여자 수를 보여 주고 상세로 이동한다', async () => {
    const wrapper = await mountCard(
      challengeSummary(7, {
        title: '12월 퀴즈 챌린지',
        imageUrl: '/uploads/challenges/a.png',
        startDate: '2026-12-01',
        endDate: '2026-12-31',
        participantCount: 2,
      }),
    )

    expect(wrapper.find('a').attributes('href')).toBe('/challenges/7')
    expect(wrapper.find('img').attributes('src')).toBe('/uploads/challenges/a.png')
    expect(wrapper.find('[data-field="title"]').text()).toBe('12월 퀴즈 챌린지')
    expect(wrapper.find('[data-field="period"]').text()).toBe('2026.12.01 ~ 12.31')
    expect(wrapper.find('[data-field="goal"]').text()).toBe('퀴즈 10회')
    expect(wrapper.find('[data-field="participants"]').text()).toBe('참여자 2명')
    expect(wrapper.find('[data-badge="joined"]').exists()).toBe(false)
  })

  it('AC12 이미지가 없으면 목표 유형별 기본 그림, 참여 중이면 "참여 중" 배지', async () => {
    const wrapper = await mountCard(
      challengeSummary(7, { goalType: 'REVIEW_COUNT', imageUrl: null, joined: true }),
    )

    expect(wrapper.find('img').exists()).toBe(false)
    // NU-1h AC-H1: 이모지 대신 아이콘 + 목표 유형 이름 칩 (시안 Q-Social)
    expect(wrapper.find('[data-thumb="REVIEW_COUNT"]').text()).toBe('개념 복습')
    expect(wrapper.find('[data-badge="joined"]').text()).toBe('참여 중')
  })

  it('AC12 내 챌린지 항목은 참여자 수 대신 달성도 바, 달성했으면 "달성" 배지', async () => {
    const ongoing = await mountCard(myChallenge(7, { progress: 3, goalValue: 10 }))
    expect(ongoing.find('[data-field="participants"]').exists()).toBe(false)
    expect(ongoing.findComponent(ChallengeProgressBar).text()).toContain('3 / 10회')
    expect(ongoing.find('[data-badge="completed"]').exists()).toBe(false)

    const done = await mountCard(
      myChallenge(8, { progress: 10, goalValue: 10, completedAt: '2026-11-24T10:15:00+09:00' }),
    )
    expect(done.find('[data-badge="completed"]').text()).toBe('달성')
  })
})

describe('ChallengeProgressBar (F-25 AC12·AC13)', () => {
  it('AC13 "3 / 10회"와 progressbar 속성, 넘치지 않는 너비', () => {
    const wrapper = mount(ChallengeProgressBar, { props: { progress: 3, goalValue: 10 } })
    const bar = wrapper.find('[role="progressbar"]')

    expect(wrapper.text()).toContain('3 / 10회')
    expect(bar.attributes('aria-valuenow')).toBe('3')
    expect(bar.attributes('aria-valuemax')).toBe('10')
    expect(wrapper.find('[data-fill]').attributes('style')).toContain('width: 30%')
  })
})

describe('ChallengeCard 시안 모양·연출 (NU-1h AC-H1)', () => {
  let animate
  beforeEach(() => {
    animate = vi.fn()
    Element.prototype.animate = animate
  })
  afterEach(() => {
    delete Element.prototype.animate
    restoreBrowserMocks()
  })

  it('NU1h AC-H1 카드는 목표 칩·상태 칩·제목(h2)·기간·목표를 보드 선택자로 보인다', async () => {
    const wrapper = await mountCard(myChallenge(7, { goalType: 'REVIEW_COUNT', status: 'ONGOING' }))
    expect(wrapper.find('[data-challenge-id="7"]').exists()).toBe(true)
    expect(wrapper.find('[data-thumb="REVIEW_COUNT"] svg').exists()).toBe(true)
    expect(wrapper.find('[data-field="status"]').text()).toBe('진행 중')
    expect(wrapper.find('h2[data-field="title"]').text()).toBe('챌린지7')
    expect(wrapper.find('[data-field="period"]').exists()).toBe(true)
    expect(wrapper.find('[data-field="goal"]').text()).toBe('개념 복습 10회')
  })

  it('NU1h AC-H1 포인터가 오거나 포커스가 오면 진행 막대에 빛이 한 번 지나간다', async () => {
    mockMatchMedia({})
    const wrapper = await mountCard(myChallenge(7, { progress: 3, goalValue: 10 }))
    await wrapper.find('a').trigger('pointerenter')
    expect(animate).toHaveBeenCalledTimes(1)
    expect(animate.mock.instances[0]).toBe(wrapper.find('[data-role="shine"]').element)

    const focused = await mountCard(myChallenge(8, { progress: 3, goalValue: 10 }))
    await focused.find('a').trigger('focus')
    expect(animate).toHaveBeenCalledTimes(2)
  })

  it('NU1h AC-H1 빛은 카드마다 처음 한 번만 돌고 다시 포인터·포커스가 와도 돌지 않는다 (reviewer)', async () => {
    mockMatchMedia({})
    const wrapper = await mountCard(myChallenge(7, { progress: 3, goalValue: 10 }))
    await wrapper.find('a').trigger('pointerenter')
    expect(animate).toHaveBeenCalledTimes(1)
    await wrapper.find('a').trigger('pointerenter')
    await wrapper.find('a').trigger('focus')
    expect(animate).toHaveBeenCalledTimes(1)
  })

  it('NU1h AC-H1 동작 줄이기면 빛이 지나가지 않고 막대는 그대로다', async () => {
    mockMatchMedia(REDUCED)
    const wrapper = await mountCard(myChallenge(7, { progress: 3, goalValue: 10 }))
    await wrapper.find('a').trigger('pointerenter')
    expect(animate).not.toHaveBeenCalled()
    expect(wrapper.find('[data-fill]').attributes('style')).toContain('width: 30%')
  })
})
