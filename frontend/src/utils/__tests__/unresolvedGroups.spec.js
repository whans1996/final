import { describe, expect, it } from 'vitest'
import { isGeneratedUnresolved, splitGenerated } from '@/utils/unresolvedGroups'

describe('unresolvedGroups (UC-4 M8)', () => {
  it('UC-4 AC10 생성 코드 경로나 GraphQL 생성 대상은 따로 묶고 나머지는 순서대로 남긴다', () => {
    const paths = {
      1: 'src/main/java/io/spring/graphql/ArticleDatafetcher.java',
      2: 'build/generated/sources/DgsConstants.java',
      3: 'src/main/java/io/spring/api/ArticlesApi.java',
    }
    const items = [
      { fileId: 1, line: 10, reason: 'UNKNOWN_SYMBOL', detail: 'DgsConstants.ARTICLE.TYPE_NAME' },
      { fileId: 2, line: 3, reason: 'UNKNOWN_SYMBOL', detail: 'Foo' },
      { fileId: 3, line: 7, reason: 'UNKNOWN_SYMBOL', detail: 'ArticleQueryService' },
      { fileId: 1, line: 22, reason: 'UNKNOWN_SYMBOL', detail: 'types.Article' },
    ]

    const { generated, others } = splitGenerated(items, (id) => paths[id])

    expect(generated.map((i) => i.line)).toEqual([10, 3, 22])
    expect(others.map((i) => i.line)).toEqual([7])
  })

  it('UC-4 AC10 BE가 detail로 주는 전체 패키지 이름(FQN)의 types 패키지도 생성 코드다 (Codex #497)', () => {
    expect(
      isGeneratedUnresolved(
        { detail: 'io.spring.graphql.types.Article' },
        'src/main/java/io/spring/graphql/ArticleDatafetcher.java',
      ),
    ).toBe(true)
    expect(
      isGeneratedUnresolved({ detail: 'com.example.codegen.DgsConstants' }, 'src/A.java'),
    ).toBe(true)
    // 소문자로 이어지면(필드·메서드) 타입이 아니다
    expect(isGeneratedUnresolved({ detail: 'io.spring.types.helper' }, 'src/A.java')).toBe(false)
  })

  it('UC-4 AC10 확실한 패턴만 생성 코드로 본다', () => {
    expect(isGeneratedUnresolved({ detail: 'userTypes.size()' }, 'src/a/B.java')).toBe(false)
    expect(isGeneratedUnresolved({ detail: 'build' }, 'src/build.gradle')).toBe(false)
    expect(isGeneratedUnresolved({ detail: null }, 'app/target/classes/X.java')).toBe(true)
  })
})
