import { describe, expect, it } from 'vitest'
import { CORE_KEYS, SCREEN_COACHES, coachText } from '@/components/onboarding/coachMarks'

// 말풍선 자리(data-coach)는 화면 파일이 달고 글은 coachMarks.js에 있다 (spec 0.6절). 둘이 어긋나면 말풍선이 뜨지 않으므로 소스로 맞춰 본다
const sources = import.meta.glob(
  ['@/views/**/*.vue', '@/components/**/*.vue', '@/layouts/**/*.vue', '@/design/**/*.vue'],
  {
    query: '?raw',
    import: 'default',
    eager: true,
  },
)

function spots() {
  const found = new Map()
  for (const [path, source] of Object.entries(sources)) {
    for (const m of source.matchAll(/data-coach="([a-z0-9.-]+)"/g)) {
      found.set(m[1], [...(found.get(m[1]) ?? []), path])
    }
    // 묶어서 다는 곳 (OnboardingSteps COACH_OF, WayFeatureMap 삼항)
    for (const m of source.matchAll(
      /'((?:analyze-start|map|first-flow|today-path|map-room|learn-room))'/g,
    )) {
      if (source.includes('data-coach')) found.set(m[1], [...(found.get(m[1]) ?? []), path])
    }
  }
  return found
}

describe('말풍선 자리와 글 (FR-1b AC21·AC22)', () => {
  it('AC21 핵심 4개(분석 시작 → 지도 → 첫 흐름 → 오늘의 길)는 모두 화면에 자리가 있다', () => {
    expect(CORE_KEYS).toEqual(['analyze-start', 'map', 'first-flow', 'today-path'])
    const found = spots()
    expect(CORE_KEYS.filter((key) => !found.has(key))).toEqual([])
  })

  it('AC21 대시보드는 자리를 다 그린 뒤 data-coach-ready를 단다 (없으면 CoachHost가 자리 없는 핵심 key를 넘기지 못한다)', () => {
    const dashboard = Object.entries(sources).find(([path]) =>
      path.endsWith('/design/screens/TodayScreen.vue'),
    )?.[1]
    expect(dashboard).toMatch(/:data-coach-ready="d\.state \? undefined : ''"/)
  })

  it('AC22 화면 말풍선 글마다 그 화면에 data-coach 자리가 있고, 자리마다 글이 있다', () => {
    const found = spots()
    expect(Object.keys(SCREEN_COACHES).filter((key) => !found.has(key))).toEqual([])
    expect([...found.keys()].filter((key) => coachText(key, null) === null)).toEqual([])
  })

  it('AC22 모르는 key는 요소의 data-coach-text를 글로 쓰고, 그것도 없으면 띄우지 않는다', () => {
    const el = document.createElement('p')
    expect(coachText('custom-tip', el)).toBeNull()
    el.dataset.coachText = '직접 단 글'
    expect(coachText('custom-tip', el)).toEqual({ title: '도움말', text: '직접 단 글' })
  })
})
