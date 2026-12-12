import { describe, expect, it } from 'vitest'
import {
  Bell,
  CalendarClock,
  ChartColumn,
  CircleAlert,
  CircleCheck,
  Crown,
  Share2,
  Target,
  UserMinus,
  Users,
} from 'lucide-vue-next'
import { notificationIcon } from '@/components/notification/notificationIcons'

describe('notificationIcon (NT-2 AC16)', () => {
  it('AC16 A 알림 9종은 종류별 아이콘을 쓴다', () => {
    expect(notificationIcon('ANALYSIS_DONE')).toBe(CircleCheck)
    expect(notificationIcon('ANALYSIS_FAILED')).toBe(CircleAlert)
    expect(notificationIcon('REVIEW_DUE')).toBe(CalendarClock)
    expect(notificationIcon('WEEKLY_SUMMARY')).toBe(ChartColumn)
    expect(notificationIcon('TEAM_ANALYSIS_SHARED')).toBe(Share2)
    expect(notificationIcon('TEAM_CHALLENGE_CREATED')).toBe(Target)
    expect(notificationIcon('TEAM_MEMBER_JOINED')).toBe(Users)
    expect(notificationIcon('TEAM_MEMBER_REMOVED')).toBe(UserMinus)
    expect(notificationIcon('TEAM_OWNER_CHANGED')).toBe(Crown)
  })

  it('AC16 모르는 종류는 그대로 Bell이다', () => {
    expect(notificationIcon('SOMETHING_NEW')).toBe(Bell)
  })
})
