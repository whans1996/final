import { describe, expect, it } from 'vitest'
import {
  countFillers,
  countLongPauses,
  countSyllables,
  deliveryOf,
  LONG_PAUSE_MS,
} from '@/components/interview/voice/delivery'

// FR-1e AC61: 브라우저가 재는 전달력 (말 속도 음절/분·3초 이상 침묵 수·군말 수)
describe('delivery (FR-1e AC61)', () => {
  it('AC61 음절은 한글 글자 하나와 영문·숫자 낱말 하나를 1로 센다', () => {
    expect(countSyllables('TodoController가 요청을 받아요')).toBe(1 + 1 + 3 + 3)
    expect(countSyllables('  ')).toBe(0)
    expect(countSyllables(null)).toBe(0)
  })

  it('AC61 군말은 "음·어·그·약간·이제"가 따로 쓰인 낱말만 센다', () => {
    expect(countFillers('음, 이제 그 서비스가 약간 느려요. 어... 그래서')).toBe(5)
    // 다른 낱말의 일부(그래서·이제야·음식)는 군말이 아니다
    expect(countFillers('그래서 이제야 음식이')).toBe(0)
    expect(countFillers('')).toBe(0)
  })

  it('AC61 3초 이상 이어진 침묵 구간 수를 센다', () => {
    // 100ms 간격 소리 여부: 소리 1초 → 침묵 3초 → 소리 → 침묵 2.9초 → 소리 → 침묵 3.5초(끝)
    const frames = [
      ...Array(10).fill(true),
      ...Array(30).fill(false),
      true,
      ...Array(29).fill(false),
      true,
      ...Array(35).fill(false),
    ]
    expect(LONG_PAUSE_MS).toBe(3000)
    expect(countLongPauses(frames, 100)).toBe(2)
    expect(countLongPauses([], 100)).toBe(0)
  })

  it('AC61 deliveryOf는 음절/분을 반올림하고 길이가 없으면 null로 둔다', () => {
    expect(deliveryOf('가나다라마바사아자차', 5, 1)).toEqual({
      syllablesPerMinute: 120,
      longPauses: 1,
      fillers: 0,
    })
    expect(deliveryOf('음 가나', 0, null)).toEqual({
      syllablesPerMinute: null,
      longPauses: null,
      fillers: 1,
    })
  })
  it('AC61 서버 범위(말 속도 1,000·침묵 100·군말 500)를 넘으면 잘라 답이 400이 되지 않게 한다', () => {
    // 2초 녹음에 34음절이 받아써지면 1,020음절/분
    const text = '가'.repeat(34)
    expect(deliveryOf(text, 2, 250)).toEqual({
      syllablesPerMinute: 1000,
      longPauses: 100,
      fillers: 0,
    })
    expect(deliveryOf('음 '.repeat(600), 180, 0).fillers).toBe(500)
  })
})
