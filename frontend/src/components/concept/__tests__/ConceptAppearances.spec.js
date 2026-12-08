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
