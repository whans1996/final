import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import TeamChallengeProgress from '@/components/team/TeamChallengeProgress.vue'

function challenge(partial) {
  return {
    challengeId: 7,
    analysisId: 42,
    title: 'spring-realworld',
    projectName: 'spring-realworld',
    startDate: '2026-11-24',
    endDate: '2026-11-30',
    targetRate: 80,
    status: 'ONGOING',
    memberCount: 3,
    solvedMemberCount: 2,
    achievedMemberCount: 1,
    achieved: false,
    members: [
      {
        userId: 3,
        nickname: 'vibecoder',
        role: 'OWNER',
        attempt: { attemptId: 16, score: 3, total: 5, createdAt: '2026-11-24T15:02:00+09:00' },
        achieved: false,
      },
      {
        userId: 5,
        nickname: 'jsk',
        role: 'MEMBER',
        attempt: { attemptId: 18, score: 2, total: 3, createdAt: '2026-11-24T16:40:00+09:00' },
        achieved: true,
      },
      { userId: 9, nickname: 'newbie', role: 'MEMBER', attempt: null, achieved: false },
    ],
    createdAt: '2026-11-24T10:00:00+09:00',
    ...partial,
  }
}

describe('TeamChallengeProgress SC-24 (F-20c AC12)', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date(2026, 10, 24, 10, 0))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC12 목표·기간·상태·달성 수와 멤버별 점수·풀이 없음·달성 표시를 보여 준다', () => {
    const wrapper = mount(TeamChallengeProgress, { props: { challenge: challenge() } })

    expect(wrapper.find('[data-role="goal"]').text()).toBe('정답률 80% 이상 · 11-24 ~ 11-30')
    expect(wrapper.find('[data-role="status"]').text()).toBe('6일 남음')
    expect(wrapper.find('[data-role="progress"]').text()).toBe('1/3명 달성')
    // NU-3 A5: 멤버 결과는 도식의 점에 붙는다 (달성한 팀원이 앞)
    const [member, owner, newbie] = wrapper.findAll('[data-challenge-member]')
    expect(owner.text()).toContain('vibecoder')
    expect(owner.find('[data-role="result"]').text()).toBe('60%')
    expect(owner.find('[data-role="result"]').attributes('title')).toBe('3/5 정답')
    expect(owner.attributes('data-achieved')).toBe('false')
    expect(member.find('[data-role="result"]').text()).toBe('67%')
    expect(member.attributes('data-achieved')).toBe('true')
    expect(newbie.find('[data-role="result"]').text()).toBe('풀이 없음')
  })

  it('AC12 예정은 D-n, 종료는 팀 달성·미달성 칩을 보여 준다', () => {
    const upcoming = mount(TeamChallengeProgress, {
      props: { challenge: challenge({ status: 'UPCOMING', startDate: '2026-11-25' }) },
    })
    expect(upcoming.find('[data-role="status"]').text()).toBe('D-1')

    const ended = mount(TeamChallengeProgress, {
      props: { challenge: challenge({ status: 'ENDED', endDate: '2026-11-23' }) },
    })
    expect(ended.find('[data-role="status"]').text()).toBe('종료')
    expect(ended.find('[data-role="missed"]').text()).toBe('미달성')

    const done = mount(TeamChallengeProgress, {
      props: { challenge: challenge({ status: 'ENDED', achieved: true }) },
    })
    expect(done.find('[data-role="achieved"]').text()).toBe('달성')
  })
})

describe('팀 목표 길 (NU-1g AC-T5)', () => {
  afterEach(() => {
    delete window.matchMedia
    delete window.IntersectionObserver
    vi.unstubAllGlobals()
  })

  it('NU1g AC-T5 NU-3 A5 길은 팀원 목록(ol) 하나이고 달성한 팀원을 앞에 놓아 거기까지 채운다', async () => {
    const { mockIntersectionObserver, mockMatchMedia } =
      await import('@/components/motion/__tests__/motionEnv')
    mockMatchMedia()
    const observers = mockIntersectionObserver()
    const wrapper = mount(TeamChallengeProgress, { props: { challenge: challenge() } })
    await nextTick()
    const path = wrapper.get('[data-role="goal-path"]')
    expect(path.element.tagName).toBe('OL')
    expect(path.attributes('aria-label')).toBe('팀원 3명 중 1명 달성')
    expect(path.attributes('data-drawn')).toBe('false')
    const stations = path.findAll('[data-station]')
    expect(stations.map((s) => s.attributes('data-station'))).toEqual(['5', '3', '9'])
    expect(stations[0].attributes('data-achieved')).toBe('true')
    // 첫 점(8%)까지: (8-4)/92 → 4%
    expect(path.get('[data-role="goal-line"]').attributes('style')).toContain('width: 4%')

    observers[0].emit(true)
    await nextTick()
    expect(wrapper.get('[data-role="goal-path"]').attributes('data-drawn')).toBe('true')
    expect(wrapper.get('[data-role="goal-line"]').classes()).toContain('scale-x-100')
    // NU-3 A5: 따로 된 아래 목록 없이 길의 점이 곧 목록이다
    expect(wrapper.findAll('[data-challenge-member]')).toHaveLength(3)
    expect(path.findAll('[data-challenge-member]')).toHaveLength(3)
  })

  it('NU1g AC-T5 "다시 보기"가 길을 처음(빈 길)부터 다시 그린다', async () => {
    const { mockMatchMedia } = await import('@/components/motion/__tests__/motionEnv')
    mockMatchMedia()
    const frames = []
    vi.stubGlobal('requestAnimationFrame', (fn) => frames.push(fn))
    const wrapper = mount(TeamChallengeProgress, { props: { challenge: challenge() } })
    expect(wrapper.get('[data-role="goal-path"]').attributes('data-drawn')).toBe('true')

    await wrapper.get('[data-action="replay-goal-path"]').trigger('click')
    expect(wrapper.get('[data-role="goal-path"]').attributes('data-drawn')).toBe('false')
    // 꺼진 동안에는 전환 없이 바로 빈 길로 돌아가야 다시 그릴 때 처음부터 돈다 (reviewer 지적)
    const line = () => wrapper.get('[data-role="goal-line"]').classes()
    expect(line()).toContain('transition-none')
    expect(line()).not.toContain('transition-transform')
    expect(wrapper.get('[data-station]').classes()).toContain('transition-none')
    frames.shift()()
    frames.shift()()
    await nextTick()
    expect(wrapper.get('[data-role="goal-path"]').attributes('data-drawn')).toBe('true')
    expect(line()).toContain('transition-transform')
  })

  it('NU1g AC-T5 달성은 색만이 아니라 ○·– 글자로도 보이고, 7명 이상이면 점에서 이름을 뺀다', async () => {
    const few = mount(TeamChallengeProgress, { props: { challenge: challenge() } })
    const labels = few.findAll('[data-station] [data-role="station-label"]').map((s) => s.text())
    expect(labels).toEqual(['○ jsk', '– vibecoder', '– newbie'])

    const members = Array.from({ length: 8 }, (_, i) => ({
      userId: 100 + i,
      nickname: `member${i}`,
      role: 'MEMBER',
      attempt: null,
      achieved: i < 2,
    }))
    const many = mount(TeamChallengeProgress, {
      props: { challenge: challenge({ members, memberCount: 8, achievedMemberCount: 2 }) },
    })
    const crowded = many.findAll('[data-station] [data-role="station-label"]').map((s) => s.text())
    expect(crowded).toEqual(['○', '○', '–', '–', '–', '–', '–', '–'])
    // 이름은 화면 읽기 프로그램용 글로 남는다
    expect(many.findAll('[data-challenge-member]')).toHaveLength(8)
    expect(many.get('[data-challenge-member="100"]').text()).toContain('member0')
    expect(few.find('[data-role="crowded-results"]').exists()).toBe(false)
  })

  it('NU-3 7명 이상이면 점 아래 접힌 "팀원별 결과 보기"에 이름·달성·결과를 눈으로도 보인다 (Codex P2)', () => {
    const members = Array.from({ length: 7 }, (_, i) => ({
      userId: 100 + i,
      nickname: `김민${i}`,
      role: 'MEMBER',
      attempt: i === 0 ? { score: 4, total: 5 } : null,
      achieved: i === 0,
    }))
    const many = mount(TeamChallengeProgress, {
      props: { challenge: challenge({ members, memberCount: 7, achievedMemberCount: 1 }) },
    })
    const details = many.get('details[data-role="crowded-results"]')
    expect(details.get('summary').text()).toBe('팀원별 결과 보기')
    const rows = details.findAll('li').map((li) => li.text())
    expect(rows).toHaveLength(7)
    expect(rows[0]).toBe('○ 김민0 · 80%')
    expect(rows[1]).toBe('– 김민1 · 풀이 없음')
  })

  it('NU1g AC-G3 동작 줄이기면 끝 상태이고 다시 보기 버튼이 없다', async () => {
    const { REDUCED, mockIntersectionObserver, mockMatchMedia } =
      await import('@/components/motion/__tests__/motionEnv')
    mockMatchMedia(REDUCED)
    mockIntersectionObserver()
    const wrapper = mount(TeamChallengeProgress, { props: { challenge: challenge() } })
    expect(wrapper.get('[data-role="goal-path"]').attributes('data-drawn')).toBe('true')
    expect(wrapper.find('[data-action="replay-goal-path"]').exists()).toBe(false)
  })
})
