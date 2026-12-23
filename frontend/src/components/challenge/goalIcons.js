// 챌린지 목표 유형 아이콘 (NU-1h AC-H1, 시안 Q-Social 챌린지 썸네일). 이미지가 없는 챌린지의 "아이콘 + 목표 유형 이름" 칩에 쓴다.
// 이름(글자)은 labels.js goalTypeLabel 그대로이고 아이콘은 장식이다.
import { CalendarCheck, FileSearch, Flag, ListChecks } from 'lucide-vue-next'

const ICONS = {
  REVIEW_COUNT: CalendarCheck,
  QUIZ_COUNT: ListChecks,
  ANALYSIS_COUNT: FileSearch,
}

export const goalTypeIcon = (goalType) => ICONS[goalType] ?? Flag
