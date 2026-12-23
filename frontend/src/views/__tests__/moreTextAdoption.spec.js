import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { TAGLINE } from '@/utils/tagline'
import HelpStartView from '@/views/help/HelpStartView.vue'

const read = (rel) => readFileSync(fileURLToPath(new URL(rel, import.meta.url)), 'utf8')

// UX-8 AC45: 안내 문단은 MoreText(한 줄 + 점 최대 3개 + 더 보기)로 줄인다.
// 대시보드는 FR-1g AC85(주 지표가 맨 위, 나머지는 접힘)로 안내 문단을 뺐다
const VIEWS = {
  '분석 요청': '../AnalysisRequestView.vue',
  '면접 준비 홈': '../interview/InterviewHomeView.vue',
  '복습 허브': '../reviewplan/ReviewHubView.vue',
  '도움말 처음 시작하기': '../help/HelpStartView.vue',
}

describe('MoreText 적용 (UX-8 AC45)', () => {
  it.each(Object.entries(VIEWS))('AC45 %s 안내 문단이 MoreText를 쓴다', (_, rel) => {
    const source = read(rel)
    expect(source).toContain("import MoreText from '@/components/common/MoreText.vue'")
    expect(source).toMatch(/<MoreText[\s>]/)
  })

  it('AC45 도움말 처음 시작하기는 한 줄 + 점 3개가 보이고 나머지는 더 보기에 접혀 DOM에 남는다', () => {
    const wrapper = mount(HelpStartView, {
      global: { plugins: [createPinia()], stubs: { RouterLink: true } },
    })
    const what = wrapper.get('[aria-labelledby="start-what"]')

    expect(what.get('[data-lead]').text().startsWith(`${TAGLINE}.`)).toBe(true)
    expect(what.findAll('[data-points] li')).toHaveLength(3)
    const details = what.get('details')
    expect(details.attributes('open')).toBeUndefined()
    expect(details.get('summary').text()).toBe('더 보기')
    expect(details.text().length).toBeGreaterThan('더 보기'.length)
    wrapper.unmount()
  })
})
