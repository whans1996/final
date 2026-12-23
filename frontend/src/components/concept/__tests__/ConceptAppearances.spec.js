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
  it('UX-7 AC24 같은 분석·파일·줄 범위는 하나만 보이고 줄이 다르면 둘 다 보인다', () => {
    const w = mount(ConceptAppearances, {
      props: {
        items: [
          { ...base, startLine: 12, endLine: 30 },
          { ...base, startLine: 12, endLine: 30 },
          { ...base, startLine: 40, endLine: 44 },
        ],
      },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    expect(w.findAll('li')).toHaveLength(2)
  })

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
      '/analyses/5/map?tab=files&file=9&lines=12-30',
      '/analyses/6/map?tab=files&file=9',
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
    // 등급 표시는 링크 밖에 있다 (UX-1: 링크는 파일 이름 + 줄 범위)
    expect(rows[0].findComponent(RouterLinkStub).text()).toBe(
      '내 코드에서는 여기TodoService.java 12–30줄',
    )
  })
})

describe('ConceptAppearances (UX-1, AU-1 AC53)', () => {
  it('AU1_AC53 근거 위치는 파일 이름(굵게)·줄 범위 링크, 분석·경로, 설명이 나뉜 목록이다', () => {
    const w = mount(ConceptAppearances, {
      props: {
        items: [
          { ...base, startLine: 12, endLine: 30, contextNote: '토큰을 검사한다' },
          { ...base, analysisId: 6, fileId: null, filePath: null, lineHint: null },
        ],
      },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })

    const [first, second] = w.findAll('li')
    expect(first.get('b[data-field="file"]').text()).toBe('TodoService.java')
    expect(first.get('[data-field="lines"]').text()).toBe('12–30줄')
    expect(first.get('[data-field="where"]').text()).toBe('todo · src/TodoService.java')
    expect(first.get('[data-field="note"]').text()).toBe('토큰을 검사한다')
    // 파일이 없으면 분석 제목이 링크이고 경로·줄은 없다
    expect(second.get('[data-field="file"]').text()).toBe('todo')
    expect(second.find('[data-field="lines"]').exists()).toBe(false)
    expect(second.find('[data-field="where"]').exists()).toBe(false)
  })
})
