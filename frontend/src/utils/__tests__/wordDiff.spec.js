import { describe, expect, it } from 'vitest'
import { splitWords, wordDiff } from '@/utils/wordDiff'

// NU-3 AC34 설명 기록 비교: 단어(공백으로 나눈 말) 단위 LCS diff. 새 의존성 없이 직접 구현한 순수 함수다
describe('wordDiff (NU-3 AC34)', () => {
  it('AC34 공백(줄바꿈 포함)으로 단어를 나누고 빈 말은 버린다', () => {
    expect(splitWords('  JWT는   서명한\n토큰이다 ')).toEqual(['JWT는', '서명한', '토큰이다'])
    expect(splitWords('')).toEqual([])
    expect(splitWords(null)).toEqual([])
  })

  it('AC34 같은 글이면 같음 한 묶음이다', () => {
    expect(wordDiff('a b c', 'a  b\nc')).toEqual([{ type: 'equal', words: ['a', 'b', 'c'] }])
  })

  it('AC34 더한 말은 insert, 지운 말은 delete로, 이어진 말은 한 묶음으로 모은다', () => {
    expect(wordDiff('토큰은 서명한다', '토큰은 비밀키로 서명한다 그리고 만료된다')).toEqual([
      { type: 'equal', words: ['토큰은'] },
      { type: 'insert', words: ['비밀키로'] },
      { type: 'equal', words: ['서명한다'] },
      { type: 'insert', words: ['그리고', '만료된다'] },
    ])
    expect(wordDiff('세션 쿠키가 꼭 필요하다', '쿠키가 필요하다')).toEqual([
      { type: 'delete', words: ['세션'] },
      { type: 'equal', words: ['쿠키가'] },
      { type: 'delete', words: ['꼭'] },
      { type: 'equal', words: ['필요하다'] },
    ])
  })

  it('AC34 바뀐 말은 지움 다음 더함이다', () => {
    expect(wordDiff('a b c', 'a x c')).toEqual([
      { type: 'equal', words: ['a'] },
      { type: 'delete', words: ['b'] },
      { type: 'insert', words: ['x'] },
      { type: 'equal', words: ['c'] },
    ])
  })

  it('AC34 한쪽이 비면 모두 더함 또는 모두 지움이고, 둘 다 비면 빈 배열이다', () => {
    expect(wordDiff('', 'a b')).toEqual([{ type: 'insert', words: ['a', 'b'] }])
    expect(wordDiff('a b', '')).toEqual([{ type: 'delete', words: ['a', 'b'] }])
    expect(wordDiff('', '')).toEqual([])
  })

  it('AC34 가장 긴 공통 부분(LCS)을 같음으로 남긴다', () => {
    const ops = wordDiff('a b c d e f', 'b c x e f g')
    const equal = ops.filter((o) => o.type === 'equal').flatMap((o) => o.words)
    expect(equal).toEqual(['b', 'c', 'e', 'f'])
    // 지운 말·같은 말을 이으면 옛 글, 더한 말·같은 말을 이으면 새 글이다
    const side = (skip) =>
      ops
        .filter((o) => o.type !== skip)
        .flatMap((o) => o.words)
        .join(' ')
    expect(side('insert')).toBe('a b c d e f')
    expect(side('delete')).toBe('b c x e f g')
  })

  it('AC34 1000자 설명 두 개(수백 단어)도 바로 비교한다', () => {
    const a = Array.from({ length: 300 }, (_, i) => `w${i % 37}`).join(' ')
    const b = Array.from({ length: 300 }, (_, i) => `w${(i * 7) % 41}`).join(' ')
    const started = performance.now()
    const ops = wordDiff(a, b)
    expect(performance.now() - started).toBeLessThan(500)
    expect(ops.length).toBeGreaterThan(0)
  })
})
