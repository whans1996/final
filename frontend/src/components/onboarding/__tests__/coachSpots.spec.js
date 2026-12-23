import { describe, expect, it } from 'vitest'
import { SCREEN_COACHES, coachText } from '@/components/onboarding/coachMarks'
import { guideSteps } from '@/components/onboarding/guideSteps'

// 말풍선 자리(data-coach)는 화면 파일이 달고 글은 coachMarks.js에 있다 (spec 0.6절). 둘이 어긋나면 말풍선이 뜨지 않으므로 소스로 맞춰 본다
const sources = import.meta.glob(
  ['@/views/**/*.vue', '@/components/**/*.vue', '@/layouts/**/*.vue'],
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
  }
  return found
}

describe('말풍선 자리와 글 (FR-1b AC21·AC22)', () => {
  it('UX-17 AC34 따라가는 도움말이 짚는 자리는 모두 화면 소스에 있다', () => {
    const all = Object.values(sources).join('\n')
    const own = guideSteps({ member: true, own: true, analysisId: 8, unitId: 3 })
    expect(own.map((s) => s.key)).toEqual([
      'today',
      'request',
      'overview',
      'map',
      'read',
      'check',
      'explain',
      'interview',
      'review',
    ])
    const names = own.flatMap((s) => [...s.target.matchAll(/\[([a-z-]+)(?:="([^"]+)")?\]/g)])
    const missing = names.filter(([, attr, value]) =>
      value ? !all.includes(`${attr}="${value}"`) : !all.includes(attr),
    )
    expect(missing.map((m) => m[0])).toEqual([])
  })

  it('AC21 대시보드는 자리를 다 그린 뒤 data-coach-ready를 단다 (없으면 CoachHost가 도움말을 시작하지 못한다)', () => {
    const dashboard = Object.entries(sources).find(([path]) =>
      path.endsWith('/views/dashboard/DashboardView.vue'),
    )?.[1]
    expect(dashboard).toMatch(/:data-coach-ready="learning\.data\.value \? '' : undefined"/)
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
