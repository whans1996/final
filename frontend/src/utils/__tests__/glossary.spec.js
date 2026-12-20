import { describe, expect, it } from 'vitest'
import { GLOSSARY, findTerm, splitGlossary } from '@/utils/glossary'

describe('glossary (UX-7 AC78)', () => {
  it('AC78 사전은 30개 이상이고 항목마다 한 줄 뜻과 카드 검색어가 있다', () => {
    expect(GLOSSARY.length).toBeGreaterThanOrEqual(30)
    for (const g of GLOSSARY) {
      expect(g.short.length).toBeGreaterThan(5)
      expect(g.keyword).toBeTruthy()
    }
    expect(new Set(GLOSSARY.map((g) => g.term)).size).toBe(GLOSSARY.length)
  })

  it('AC78 문장 속 사전 용어는 처음 한 번만 용어 조각이 되고, 긴 말을 먼저 맞춘다', () => {
    const parts = splitGlossary('컨트롤러가 API로 리프레시 토큰을 받고 컨트롤러가 다시 돌려줘요')
    expect(parts.filter((p) => p.entry).map((p) => p.entry.term)).toEqual([
      '컨트롤러',
      'API',
      '리프레시 토큰',
    ])
    expect(parts.map((p) => p.text).join('')).toBe(
      '컨트롤러가 API로 리프레시 토큰을 받고 컨트롤러가 다시 돌려줘요',
    )
  })

  it('AC78 영문 용어는 단어 경계에서만 맞춘다 (RAPID 안의 API는 아님)', () => {
    expect(splitGlossary('RAPID 모드').some((p) => p.entry)).toBe(false)
    expect(findTerm('JWT').short).toContain('토큰')
    expect(splitGlossary('')).toEqual([])
  })
})
