import { describe, expect, it } from 'vitest'
import { postingKeywordsOf } from '@/components/interview/postingMatch'

const KEYWORDS = [
  { keyword: 'Spring', conceptId: 11 },
  { keyword: 'JPA', conceptId: 12 },
  { keyword: '트랜잭션', conceptId: 13 },
]

describe('postingKeywordsOf (UX-7 AC87)', () => {
  it('UX-7 AC87 관련 카드가 같거나 질문 글에 키워드가 있으면 그 키워드를 공고 순서로 준다', () => {
    const q = {
      question: 'jpa 지연 로딩과 @Transactional 트랜잭션 범위를 설명해 보세요',
      concepts: [{ id: 11 }],
    }
    expect(postingKeywordsOf(q, KEYWORDS)).toEqual(['Spring', 'JPA', '트랜잭션'])
  })

  it('UX-7 AC87 맞는 것이 없거나 키워드가 없으면 빈 목록', () => {
    expect(postingKeywordsOf({ question: 'CORS란?', concepts: [] }, KEYWORDS)).toEqual([])
    expect(postingKeywordsOf({ question: 'Spring', concepts: [] }, [])).toEqual([])
    expect(postingKeywordsOf(null, KEYWORDS)).toEqual([])
  })
})
