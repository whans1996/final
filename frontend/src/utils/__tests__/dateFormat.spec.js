import { describe, expect, it } from 'vitest'
import { formatDate, formatDateTime, formatMonthDay, formatMonthDayTime } from '@/utils/dateFormat'

describe('dateFormat (UC-9 U4)', () => {
  const at = '2026-12-03T09:05:00+09:00'

  it('UC-9 AC4 날짜는 YYYY.MM.DD', () => {
    expect(formatDate(at)).toBe('2026.12.03')
    expect(formatDate('2026-01-02')).toBe('2026.01.02')
  })

  it('UC-9 AC4 날짜·시각은 YYYY.MM.DD HH:mm, 시각이 없으면 날짜만', () => {
    expect(formatDateTime(at)).toBe('2026.12.03 09:05')
    expect(formatDateTime('2026-12-03')).toBe('2026.12.03')
  })

  it('UC-9 AC4 달·일은 M월 D일, 달·일·시각은 M월 D일 HH:mm', () => {
    expect(formatMonthDay(at)).toBe('12월 3일')
    expect(formatMonthDayTime(at)).toBe('12월 3일 09:05')
  })

  it('UC-9 AC4 서버 시각 문자열의 서울 날짜를 그대로 쓴다 (브라우저 시간대로 바꾸지 않는다)', () => {
    expect(formatDate('2026-12-31T23:30:00+09:00')).toBe('2026.12.31')
  })

  it('UC-9 AC4 값이 없거나 형식이 아니면 빈 문자열', () => {
    for (const fn of [formatDate, formatDateTime, formatMonthDay, formatMonthDayTime]) {
      expect(fn(null)).toBe('')
      expect(fn(undefined)).toBe('')
      expect(fn('어제')).toBe('')
    }
  })
})
