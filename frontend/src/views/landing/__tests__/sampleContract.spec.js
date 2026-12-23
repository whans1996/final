import { describe, expect, it } from 'vitest'
import sample from '../sample.json'
import { parseLineHint } from '../lineHint'

// 랜딩이 쓰는 sample.json 모양 (LP-1 AC15, SD-1 3절). A가 모양을 바꾸면 이 테스트가 먼저 깨진다
const LEVELS = ['BEGINNER', 'JUNIOR', 'SENIOR']

function lineCount(content) {
  const all = content.split('\n')
  if (all.length > 1 && all[all.length - 1] === '') all.pop()
  return all.length
}

describe('sample.json 계약 (LP-1 AC15)', () => {
  it('AC15 version 1이고 출처·파일·세 수준·개념·퀴즈·구조가 있다', () => {
    expect(sample.version).toBe(1)
    expect(sample.source.attribution).toEqual(expect.any(String))
    expect(sample.source.url).toMatch(/^https:\/\//)
    expect(typeof sample.source.generatedBy?.curated).toBe('boolean')
    expect(sample.files.length).toBeGreaterThan(0)
    for (const file of sample.files) {
      expect(file).toEqual(
        expect.objectContaining({
          id: expect.any(Number),
          path: expect.any(String),
          layer: expect.any(String),
          headerLines: expect.any(Number),
          content: expect.any(String),
        }),
      )
    }
    for (const level of LEVELS) {
      const { overview, files } = sample.levels[level]
      expect(overview.summary).toEqual(expect.any(String))
      expect(Array.isArray(overview.techStack)).toBe(true)
      expect(Array.isArray(overview.layers)).toBe(true)
      expect(overview.readingOrder.length).toBeGreaterThan(0)
      for (const step of overview.readingOrder) {
        expect(step).toEqual(
          expect.objectContaining({ fileId: expect.any(Number), path: expect.any(String) }),
        )
      }
      expect(files.map((f) => f.id).sort()).toEqual(sample.files.map((f) => f.id).sort())
    }
    expect(sample.quiz.choices.length).toBeGreaterThan(1)
    expect(sample.quiz.answerIndex).toBeGreaterThanOrEqual(0)
    expect(sample.quiz.answerIndex).toBeLessThan(sample.quiz.choices.length)
    expect(sample.quiz.explanation).toEqual(expect.any(String))
    expect(Array.isArray(sample.structure.nodes)).toBe(true)
    expect(Array.isArray(sample.structure.edges)).toBe(true)
  })

  it('AC15 개념은 2~3개이고 fileId가 files에 있으며 lineHint가 머리 주석 뒤·파일 줄 수 안을 가리킨다', () => {
    const items = sample.concepts.items
    expect(items.length).toBeGreaterThanOrEqual(2)
    expect(items.length).toBeLessThanOrEqual(3)
    for (const item of items) {
      expect(item.concept.name).toEqual(expect.any(String))
      expect(item.contextNote).toEqual(expect.any(String))
      const file = sample.files.find((f) => f.id === item.fileId)
      expect(file).toBeDefined()
      const range = parseLineHint(item.lineHint)
      expect(range).not.toBeNull()
      expect(range.start).toBeGreaterThan(file.headerLines)
      expect(range.end).toBeLessThanOrEqual(lineCount(file.content))
    }
  })
})
