import { describe, expect, it } from 'vitest'
import { estimateLabel, estimateMinutes } from '@/utils/analysisEstimate'

describe('estimateMinutes (AU-1 AC17)', () => {
  it('AC17 작은 저장소·해설 끔은 2~4분', () => {
    expect(estimateMinutes(40, false)).toEqual({ min: 2, max: 4 })
    expect(estimateMinutes(null, false)).toEqual({ min: 2, max: 4 })
  })

  it('AC17 파일이 많고 모든 파일 해설을 켜면 범위가 늘어난다', () => {
    expect(estimateMinutes(1450, false)).toEqual({ min: 4, max: 7 })
    expect(estimateMinutes(1450, true)).toEqual({ min: 17, max: 36 })
    expect(estimateMinutes(200, true)).toEqual({ min: 4, max: 8 })
  })

  it('AC17 범위는 늘 min < max이고 음수·이상한 값은 0개로 본다', () => {
    for (const n of [0, 1, 499, 500, 2000]) {
      for (const d of [true, false]) {
        const { min, max } = estimateMinutes(n, d)
        expect(min).toBeLessThan(max)
      }
    }
    expect(estimateMinutes(-5, true)).toEqual({ min: 2, max: 4 })
    expect(estimateMinutes(Number.NaN, false)).toEqual({ min: 2, max: 4 })
  })

  it('AC17 문구', () => {
    expect(estimateLabel(40, false)).toBe('약 2~4분 걸려요')
    expect(estimateLabel(1450, true)).toBe('약 17~36분 걸려요 (모든 파일 해설 포함)')
  })
})
