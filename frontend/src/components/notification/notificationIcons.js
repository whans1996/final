// 알림 종류 → Lucide 아이콘 (NT-1 AC15). 모르는 종류(A NT-2가 서버에 먼저 더한 것 등)는 Bell.
// 새 종류의 아이콘을 바꾸고 싶으면 여기에 한 줄 더한다.
import {
  Bell,
  CalendarClock,
  ChartColumn,
  CircleAlert,
  CircleCheck,
  Crown,
  MessageCircleQuestion,
  MessageCircleReply,
  MessageSquare,
  Reply,
  Share2,
  Target,
  Trophy,
  UserMinus,
  UserPlus,
  Users,
} from 'lucide-vue-next'

const ICONS = {
  COMMENT: MessageSquare,
  FOLLOW: UserPlus,
  CHALLENGE_COMPLETE: Trophy,
  REPLY: Reply, // WP-13b J7
  PEER_QUESTION: MessageCircleQuestion, // A WP-10 P13
  PEER_ANSWER: MessageCircleReply, // A WP-10 P13
  ANALYSIS_DONE: CircleCheck, // A NT-2
  ANALYSIS_FAILED: CircleAlert, // A NT-2
  REVIEW_DUE: CalendarClock, // A NT-2 U4
  WEEKLY_SUMMARY: ChartColumn, // A NT-2 P8
  TEAM_ANALYSIS_SHARED: Share2, // A NT-2
  TEAM_CHALLENGE_CREATED: Target, // A NT-2
  TEAM_MEMBER_JOINED: Users, // A NT-2
  TEAM_MEMBER_REMOVED: UserMinus, // A NT-2
  TEAM_OWNER_CHANGED: Crown, // A NT-2
}

export function notificationIcon(type) {
  return ICONS[type] ?? Bell
}
