import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { addDays, challengeStatusLabel, todayString } from '../teamLabels'

// WP-10 AC15 (N13): 팀 목표 날짜는 브라우저 시간대와 관계없이 서울 날짜로 센다
describe('teamLabels 서울 날짜 (WP-10 AC15)', () => {
  let originalTz

  beforeEach(() => {
    originalTz = globalThis.process.env.TZ
    globalThis.process.env.TZ = 'UTC'
    vi.useFakeTimers()
    // KST 12/08 01:00 = UTC 12/07 16:00
    vi.setSystemTime(new Date('2026-12-07T16:00:00Z'))
  })

  afterEach(() => {
    vi.useRealTimers()
    if (originalTz === undefined) delete globalThis.process.env.TZ
    else globalThis.process.env.TZ = originalTz
  })

  it('AC15 브라우저가 UTC여도 오늘은 서울 날짜다', () => {
    expect(todayString()).toBe('2026-12-08')
  })

  it('AC15 addDays는 시간대와 관계없이 날짜만 더한다', () => {
    expect(addDays('2026-12-08', 6)).toBe('2026-12-14')
    expect(addDays('2026-12-30', 3)).toBe('2027-01-02')
    expect(addDays('2026-03-01', -1)).toBe('2026-02-28')
  })

  it('AC15 남은 날은 서울 오늘 기준이다', () => {
    expect(challengeStatusLabel({ status: 'ONGOING', endDate: '2026-12-08' })).toBe('오늘 마감')
    expect(challengeStatusLabel({ status: 'UPCOMING', startDate: '2026-12-10' })).toBe('D-2')
  })
})
