import { describe, expect, it } from 'vitest'
import { RouterLinkStub, mount } from '@vue/test-utils'
import JourneyBar from '@/components/analysis/JourneyBar.vue'

const journey = (over = {}) => ({
  read: {
    tourDone: true,
    readFiles: 3,
    totalFiles: 5,
    goal: 3,
    readFileIds: [1, 2, 3],
    done: true,
  },
  organize: { checked: 1, goal: 5, linked: 9, done: false },
  solve: { answered: 0, total: 8, submitted: false, done: false },
  speak: { answered: 0, goal: 3, questions: 0, available: true, done: false },
  next: { kind: 'CONCEPT', targetId: 7, name: 'REST API' },
  ...over,
})

describe('JourneyBar (UX-7 AC52)', () => {
  it('AC52 4단계 이름과 진행을 보이고 끝나지 않은 첫 단계가 지금 단계다', () => {
    const w = mount(JourneyBar, {
      props: { journey: journey() },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    const steps = w.findAll('[data-journey-step]')
    expect(steps.map((s) => s.attributes('data-journey-step'))).toEqual([
      'read',
      'organize',
      'solve',
      'speak',
    ])
    expect(steps[0].text()).toContain('읽기')
    expect(steps[0].attributes('data-done')).toBe('true')
    expect(steps[1].attributes('aria-current')).toBe('step')
    expect(steps[1].get('[data-role="journey-progress"]').text()).toBe('카드 1/5')
    expect(steps[2].get('[data-role="journey-progress"]').text()).toBe('0/8문항')
    expect(steps[3].get('[data-role="journey-progress"]').text()).toBe('질문 만들기 전')
  })

  it('AC52 남의 분석은 말하기가 "분석 주인만"이고 퀴즈가 없으면 "퀴즈 없음"', () => {
    const w = mount(JourneyBar, {
      global: { stubs: { RouterLink: RouterLinkStub } },
      props: {
        projectId: 5,
        journey: journey({
          solve: { answered: 0, total: 0, submitted: false, done: true },
          speak: { answered: 0, goal: 0, questions: 0, available: false, done: true },
        }),
      },
    })
    expect(w.get('[data-journey-step="solve"]').text()).toContain('퀴즈 없음')
    expect(w.get('[data-journey-step="speak"]').text()).toContain('분석 주인만')
  })

  it('AC88 주인 분석이면 말해 보기 단계에 1분 프로젝트 소개 링크가 있고, 남의 분석이면 없다', () => {
    const stubs = { global: { stubs: { RouterLink: RouterLinkStub } } }
    const mine = mount(JourneyBar, { props: { journey: journey(), projectId: 5 }, ...stubs })
    expect(mine.getComponent('[data-action="journey-pitch"]').props('to')).toEqual({
      path: '/projects/5/interview',
      query: { tab: 'pitch' },
    })
    const none = mount(JourneyBar, { props: { journey: journey() }, ...stubs })
    expect(none.find('[data-action="journey-pitch"]').exists()).toBe(false)
  })

  it('PR #561 Codex: 퀴즈를 풀 수 없는 방문자는 풀기 단계가 "분석 주인만"이다', () => {
    const w = mount(JourneyBar, {
      props: {
        journey: journey({
          solve: { answered: 0, total: 0, submitted: false, available: false, done: true },
        }),
      },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    const solve = w.get('[data-journey-step="solve"]')
    expect(solve.get('[data-role="journey-progress"]').text()).toBe('분석 주인만')
    expect(w.get('[data-journey-step="read"] [data-role="journey-progress"]').text()).toBe(
      '지도 ✓ · 핵심 파일 3/3',
    )
  })

  it('UX-7 AC52 읽는 순서가 없는 분석은 읽기 단계에 "핵심 파일 0/0" 대신 지도만 보인다', () => {
    const w = mount(JourneyBar, {
      props: {
        journey: journey({
          read: {
            tourDone: false,
            readFiles: 0,
            totalFiles: 0,
            goal: 0,
            readFileIds: [],
            done: false,
          },
        }),
      },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    expect(w.get('[data-journey-step="read"] [data-role="journey-progress"]').text()).toBe(
      '지도 따라 읽기',
    )
  })
})
