// Tailwind 이전 확인 (CD-1a AC9, CD-1b AC1). 옮긴 파일에 scoped 스타일·별칭 변수·16진 색이 남지 않았는지 원문으로 본다.
// 이 배열이 이전 대상의 정본이다. A 화면은 AM-1이 이어 붙인다 (관리자 챌린지 5개는 #243 PR).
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
    // CD-1b: B 나머지 화면 24개 + 공통 셸 3개
    '../views/LoginView.vue',
    '../views/SignupView.vue',
    '../views/MySettingsView.vue',
    '../views/UserProfileView.vue',
    '../views/UserFollowsView.vue',
    '../views/community/FeedView.vue',
    '../views/community/PostDetailView.vue',
    '../views/community/PostListView.vue',
    '../views/community/PostWriteView.vue',
    '../views/admin/concept/AdminConceptEditView.vue',
    '../views/admin/concept/AdminConceptListView.vue',
    '../components/community/AttachmentPicker.vue',
    '../components/community/BoardTabs.vue',
    '../components/community/CommentForm.vue',
    '../components/community/CommentItem.vue',
    '../components/community/PostAttachment.vue',
    '../components/community/PostComments.vue',
    '../components/community/PostRow.vue',
    '../components/follow/FollowSummary.vue',
    '../components/follow/FollowUserItem.vue',
    '../components/feed/FeedItem.vue',
    '../components/concept/admin/AdminConceptForm.vue',
    '../components/concept/admin/AdminConceptStatusTabs.vue',
    '../components/concept/admin/AdminConceptTable.vue',
    '../layouts/AdminLayout.vue',
    '../views/admin/AdminHomeView.vue',
    '../views/NotFoundView.vue',
    '../views/admin/challenge/AdminChallengeListView.vue',
    '../views/admin/challenge/AdminChallengeEditView.vue',
    '../components/challenge/admin/AdminChallengeForm.vue',
    '../components/challenge/admin/AdminChallengeStatusTabs.vue',
    '../components/challenge/admin/AdminChallengeTable.vue',
  ],
  { query: '?raw', import: 'default', eager: true },
)

const FORBIDDEN = [
  { name: '<style> 블록', pattern: /<style[\s>]/ },
  { name: '별칭 변수 --color-primary', pattern: /--color-primary\b/ },
  { name: '별칭 변수 --color-background', pattern: /--color-background\b/ },
  { name: '별칭 변수 --space-*', pattern: /--space-/ },
  { name: '별칭 변수 --radius', pattern: /--radius\b/ },
  {
    name: '16진 색',
    pattern: /#(?:[0-9a-fA-F]{8}|[0-9a-fA-F]{6}|[0-9a-fA-F]{3,4})(?![0-9A-Za-z_-])/,
  },
]

// 주석의 이슈 번호(#206)가 3자리 16진 색으로 잡히지 않게 주석을 빼고 본다 (CD-1b)
const withoutComments = (source) =>
  source
    .replace(/<!--[\s\S]*?-->/g, '')
    .replace(/\/\*[\s\S]*?\*\//g, '')
    .replace(/^\s*\/\/.*$/gm, '')

describe('Tailwind 이전 (CD-1a AC9, CD-1b AC1)', () => {
  it('CD-1b AC1 16진 색 검사는 3·4·6·8자리 색을 잡고 이슈 번호·id는 넘긴다', () => {
    const hex = FORBIDDEN.find(({ name }) => name === '16진 색').pattern
    for (const color of ['#fff', '#ffff', '#a1b2c3', '#a1b2c3d4']) {
      expect({ color, hit: hex.test(`color: ${color};`) }).toEqual({ color, hit: true })
    }
    for (const text of ['#12345', '#main', '#a1b2c3d4e', 'href="#top"']) {
      expect({ text, hit: hex.test(text) }).toEqual({ text, hit: false })
    }
  })

  it('AC9·CD-1b AC1·#243 대상 44개 파일을 모두 읽는다', () => {
    expect(Object.keys(sources)).toHaveLength(44)
  })

  for (const [path, source] of Object.entries(sources)) {
    it(`AC9·AC1 ${path.replace('../', '')}에 scoped 스타일·별칭 변수·16진 색이 없다`, () => {
      const found = FORBIDDEN.filter(({ pattern }) => pattern.test(withoutComments(source))).map(
        ({ name }) => name,
      )
      expect(found).toEqual([])
    })
  }
})
