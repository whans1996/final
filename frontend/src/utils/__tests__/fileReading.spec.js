import { afterEach, describe, expect, it } from 'vitest'
import { nextReadingFileId, readExplainGate, saveExplainGate } from '@/utils/fileReading'

const files = [
  { id: 1, layer: 'controller' },
  { id: 2, layer: 'controller' },
  { id: 3, layer: 'service' },
  { id: 4, layer: 'service' },
]
const order = [{ fileId: 3 }, { fileId: null, path: 'x' }, { fileId: 1 }]

describe('nextReadingFileId (UX-7 AC55)', () => {
  it('UX-7 AC55 읽는 순서에 있으면 그 다음 파일', () => {
    expect(nextReadingFileId(3, order, files)).toBe(1)
  })

  it('UX-7 AC55 읽는 순서의 마지막이면 같은 층 목록의 다음 파일', () => {
    expect(nextReadingFileId(1, order, files)).toBe(2)
  })

  it('UX-7 AC55 읽는 순서에 없으면 같은 층 다음, 그것도 없으면 null', () => {
    expect(nextReadingFileId(2, order, files)).toBe(null)
    expect(nextReadingFileId(4, [], files)).toBe(null)
    expect(nextReadingFileId(3, [], files)).toBe(4)
    expect(nextReadingFileId(null, order, files)).toBe(null)
  })

  it('UX-7 AC55 목록에 없는 읽는 순서 파일은 건너뛴다', () => {
    expect(nextReadingFileId(3, [{ fileId: 3 }, { fileId: 99 }, { fileId: 2 }], files)).toBe(2)
  })
})

describe('explainGate (UX-7 AC56)', () => {
  afterEach(() => window.localStorage.clear())

  it('UX-7 AC56 분석마다 선택을 기억하고 모르는 값은 무시한다', () => {
    expect(readExplainGate(42)).toBe(null)
    saveExplainGate(42, 'self')
    expect(window.localStorage.getItem('vibenote.explainGate.42')).toBe('self')
    expect(readExplainGate(42)).toBe('self')
    expect(readExplainGate(43)).toBe(null)
    saveExplainGate(42, 'weird')
    expect(readExplainGate(42)).toBe('self')
    window.localStorage.setItem('vibenote.explainGate.42', 'weird')
    expect(readExplainGate(42)).toBe(null)
  })
})
