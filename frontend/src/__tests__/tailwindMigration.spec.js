// Tailwind 이전 확인 (CD-1a AC9). 옮긴 파일에 scoped 스타일·별칭 변수·16진 색이 남지 않았는지 원문으로 본다.
// 이 배열이 이전 대상의 정본이다. CD-1b가 나머지 화면을 이어 붙인다.
import { describe, expect, it } from 'vitest'

const sources = import.meta.glob(
  [
    '../views/concept/ConceptListView.vue',
    '../views/concept/ConceptDetailView.vue',
    '../components/concept/CodeBlock.vue',
    '../components/concept/ConceptAppearances.vue',
    '../components/concept/ConceptCard.vue',
    '../components/concept/ConceptFilterBar.vue',
    '../components/concept/ConceptReviews.vue',
    '../components/concept/MarkdownBody.vue',
    '../components/concept/ReviewForm.vue',
    '../components/concept/StarRating.vue',
    '../components/concept/UserWishes.vue',
    '../components/concept/WishButton.vue',
  ],
  { query: '?raw', import: 'default', eager: true },
)

const FORBIDDEN = [
  { name: '<style> 블록', pattern: /<style[\s>]/ },
  { name: '별칭 변수 --color-primary', pattern: /--color-primary\b/ },
  { name: '별칭 변수 --color-background', pattern: /--color-background\b/ },
  { name: '별칭 변수 --space-*', pattern: /--space-/ },
  { name: '별칭 변수 --radius', pattern: /--radius\b/ },
  { name: '16진 색', pattern: /#(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{3})(?![0-9A-Za-z_-])/ },
]

describe('Tailwind 이전 (CD-1a AC9)', () => {
  it('AC9 대상 12개 파일을 모두 읽는다', () => {
    expect(Object.keys(sources)).toHaveLength(12)
  })

  for (const [path, source] of Object.entries(sources)) {
    it(`AC9 ${path.replace('../', '')}에 scoped 스타일·별칭 변수·16진 색이 없다`, () => {
      const found = FORBIDDEN.filter(({ pattern }) => pattern.test(source)).map(({ name }) => name)
      expect(found).toEqual([])
    })
  }
})
