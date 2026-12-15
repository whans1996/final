import { describe, expect, it } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import ConceptAppearances from '@/components/concept/ConceptAppearances.vue'

const base = {
  analysisId: 5,
  analysisTitle: 'todo',
  fileId: 9,
  filePath: 'src/TodoService.java',
  lineHint: 'L12-L30',
  contextNote: null,
}

describe('ConceptAppearances (F-10 AC10, WP-5 AC10)', () => {
  it('WP5_AC10 코드로 확인한 줄이 있으면 파일 탭의 그 줄로, 없으면 파일만, 파일이 없으면 분석으로 간다', () => {
    const w = mount(ConceptAppearances, {
      props: {
        items: [
          { ...base, startLine: 12, endLine: 30, grade: 'CODE' },
          { ...base, analysisId: 6, startLine: null, endLine: null, grade: 'AI' },
          { ...base, analysisId: 7, fileId: null },
        ],
      },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    expect(w.findAllComponents(RouterLinkStub).map((l) => l.props('to'))).toEqual([
      '/analyses/5?tab=files&file=9&lines=12-30',
      '/analyses/6?tab=files&file=9',
      '/analyses/7',
    ])
  })
})

// NU-1f AC-F1: 등장 위치는 ConceptLocation.grade를 ■ 코드로 확인(실선) / □ AI 해석(점선)으로 보인다. 색만으로 구분하지 않는다
describe('ConceptAppearances (NU-1f AC-F1)', () => {
  it('NU1f AC-F1 grade가 CODE면 ■ 코드로 확인(실선), AI면 □ AI 해석(점선)이고 없으면 표시가 없다', () => {
    const w = mount(ConceptAppearances, {
      props: {
        items: [
          { ...base, startLine: 12, endLine: 30, grade: 'CODE' },
          { ...base, analysisId: 6, grade: 'AI' },
          { ...base, analysisId: 7, grade: null },
        ],
      },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })

    const rows = w.findAll('li')
    const code = rows[0].get('[data-grade]')
    expect(code.attributes('data-grade')).toBe('CODE')
    expect(code.text().replace(/\s+/g, '')).toBe('■코드로확인')
    expect(code.classes()).toContain('border-solid')
    const ai = rows[1].get('[data-grade]')
    expect(ai.attributes('data-grade')).toBe('AI')
    expect(ai.text().replace(/\s+/g, '')).toBe('□AI해석')
    expect(ai.classes()).toContain('border-dashed')
    expect(rows[2].find('[data-grade]').exists()).toBe(false)
    // 등급 표시는 링크 밖에 있어 링크 글자(분석 · 파일 · 줄 · 맥락)는 그대로다
    expect(rows[0].findComponent(RouterLinkStub).text()).toBe(
      'todo · src/TodoService.java · L12-L30',
    )
  })
})
