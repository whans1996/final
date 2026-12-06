import { describe, expect, it } from 'vitest'
import { fenceLang, insertCodeFence, splitPostBlocks } from '@/components/community/postBlocks'

describe('splitPostBlocks (WP-13b AC13)', () => {
  it('AC13 울타리 밖은 평문, 안은 언어와 함께 코드 조각으로 나눈다', () => {
    const text = '이 코드가 안 돼요\n```java\nclass A {}\n  int x;\n```\n왜 그럴까요?'

    expect(splitPostBlocks(text)).toEqual([
      { type: 'text', text: '이 코드가 안 돼요' },
      { type: 'code', lang: 'java', code: 'class A {}\n  int x;' },
      { type: 'text', text: '왜 그럴까요?' },
    ])
  })

  it('AC13 언어가 없거나 울타리만 있는 글도 나누고, 울타리가 없으면 평문 하나다', () => {
    expect(splitPostBlocks('```\nls -al\n```')).toEqual([
      { type: 'code', lang: null, code: 'ls -al' },
    ])
    expect(splitPostBlocks('그냥 글\n둘째 줄')).toEqual([
      { type: 'text', text: '그냥 글\n둘째 줄' },
    ])
    expect(splitPostBlocks('')).toEqual([])
  })

  it('AC13 닫히지 않은 울타리는 글 끝까지 코드로 본다', () => {
    expect(splitPostBlocks('앞\n```sql\nSELECT 1;\nSELECT 2;')).toEqual([
      { type: 'text', text: '앞' },
      { type: 'code', lang: 'sql', code: 'SELECT 1;\nSELECT 2;' },
    ])
  })

  it('AC13 줄 가운데의 ``` 는 울타리가 아니다', () => {
    expect(splitPostBlocks('인라인 ```code``` 는 그대로')).toEqual([
      { type: 'text', text: '인라인 ```code``` 는 그대로' },
    ])
  })
})

describe('fenceLang (WP-13b AC13)', () => {
  it('AC13 울타리 언어 이름을 Shiki 언어로 바꾸고 모르면 null이다', () => {
    expect(fenceLang('java')).toBe('java')
    expect(fenceLang('js')).toBe('javascript')
    expect(fenceLang('JavaScript')).toBe('javascript')
    expect(fenceLang('yml')).toBe('yaml')
    expect(fenceLang('typescript')).toBe('typescript')
    expect(fenceLang('python')).toBeNull()
    expect(fenceLang(null)).toBeNull()
  })
})

describe('insertCodeFence (WP-13b AC14)', () => {
  it('AC14 커서 자리에 울타리를 넣고 커서를 안쪽 빈 줄에 둔다 (앞뒤 줄바꿈을 맞춘다)', () => {
    expect(insertCodeFence('', 0, 0)).toEqual({ value: '```\n\n```', caret: 4 })
    expect(insertCodeFence('질문입니다', 5, 5)).toEqual({
      value: '질문입니다\n```\n\n```',
      caret: 10,
    })
    expect(insertCodeFence('앞\n뒤', 2, 2)).toEqual({ value: '앞\n```\n\n```\n뒤', caret: 6 })
  })

  it('AC14 선택한 글이 있으면 그 글을 감싸고 커서를 감싼 글 끝에 둔다', () => {
    expect(insertCodeFence('보세요 int x; 끝', 4, 10)).toEqual({
      value: '보세요 \n```\nint x;\n```\n 끝',
      caret: 15,
    })
  })
})
