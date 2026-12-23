import { describe, expect, it } from 'vitest'
import { buildSteps, columnOf, cardFor } from '../data'

const step = { fileId: 1, order: 1, startLine: 3, endLine: 4, sentence: '요청을 받는다', why: '' }

describe('지도·배우기 화면 데이터 (UX-16)', () => {
  it('AS-1 AC6 서버 함수는 .ts 파일이어도 화면 열에 두지 않고 서버 함수라고 부른다', () => {
    expect(columnOf('server', 'app/actions.ts')).toBe(2)
    const [first] = buildSteps(
      { steps: [{ ...step, layer: 'server', path: 'app/actions.ts' }] },
      {},
      [],
    )
    expect(first.l).toBe('서버 함수')
    expect(first.table).toBeNull()
  })

  it('AS-1 AC4 엔티티 단계의 테이블 값을 그대로 넘긴다', () => {
    const [first] = buildSteps(
      { steps: [{ ...step, layer: 'domain', path: 'Post.java', table: { name: 'posts' } }] },
      {},
      [],
    )
    expect(first.table).toEqual({ name: 'posts' })
    expect(first.l).toBe('데이터 모양')
  })
})

describe('단계의 개념 카드', () => {
  const concepts = [{ fileId: 2, startLine: 1, endLine: 3, concept: { id: 9, name: '다른 파일' } }]

  it('AC26 그 파일에 연결된 개념이 없으면 카드를 붙이지 않는다', () => {
    expect(cardFor({ fileId: 1, startLine: 1, endLine: 5 }, concepts)).toBeNull()
  })

  it('AC26 같은 파일의 개념은 붙인다', () => {
    expect(cardFor({ fileId: 2, startLine: 1, endLine: 5 }, concepts).id).toBe(9)
  })
})
