// 팀 화면 공용 표시 문구 (F-20a)
import { LEVELS } from '@/utils/authValidation'
import { todayInSeoul } from '@/utils/seoulDate'

export function roleLabel(role) {
  return role === 'OWNER' ? '팀장' : '팀원'
}

export function levelLabel(level) {
  return LEVELS.find((l) => l.value === level)?.label ?? ''
}

// ── 내 공개 수준 (WP-1 T1) ──

/**
 * 팀 합계를 숨긴 이유 (#454). 보는 사람과 "자세히" 팀원을 빼면 "합계만" 팀원이 한 명이라 합계로 그 사람 값을 알 수 있을 때
 * 서버가 합계를 비우고 totalsHidden을 참으로 준다.
 */
export const TOTALS_HIDDEN_NOTE =
  '인원이 적어 팀 합계를 숨겼어요. 합계에서 "합계만" 공개한 팀원 한 명의 값이 드러나기 때문이에요.'

/** 팀 상세 "내 공개 범위" 라디오 순서와 뜻 (AC14) */
export const SHARE_LEVELS = [
  { value: 'DETAIL', label: '자세히', desc: '내 분석 수준·버전과 퀴즈 점수까지 팀원에게 보여요.' },
  {
    value: 'SUMMARY',
    label: '합계만',
    desc: '팀 합계에만 들어가고 내 점수는 안 보여요.',
  },
  { value: 'HIDDEN', label: '숨김', desc: '내 퀴즈 결과는 팀 합계에서도 빠져요.' },
]

export function shareLevelLabel(level) {
  return SHARE_LEVELS.find((l) => l.value === level)?.label ?? ''
}

/**
 * 멤버 표에서 개인 점수 대신 보일 문구. 본인 행이거나 DETAIL(또는 값 없음)이면 null (AC13·AC14).
 */
export function restrictedLabel(member, meId) {
  if (member.userId === meId) return null
  if (member.shareLevel === 'SUMMARY') return '합계만 공개'
  if (member.shareLevel === 'HIDDEN') return '비공개'
  return null
}

// 날짜 표시는 utils/dateFormat.js 한 곳 (UC-9 U4). 팀 화면은 이 이름으로 가져다 쓴다
export { formatDate, formatDateTime } from '@/utils/dateFormat'

/** 만료 시각이 지났는가 (WP-3 AC26). 값이 없으면 false */
export function isExpired(iso, now = new Date()) {
  return !!iso && new Date(iso).getTime() <= now.getTime()
}

// ── 팀 목표 (F-20c) ──

/** 서울 오늘 YYYY-MM-DD. 서버가 팀 목표 상태를 Asia/Seoul 날짜로 정하므로 브라우저 시간대와 관계없이 맞춘다 (WP-10 N13) */
export function todayString(now = new Date()) {
  return todayInSeoul(now)
}

/** YYYY-MM-DD에 n일을 더한 YYYY-MM-DD (UTC 날짜 계산이라 시간대·일광 절약과 무관) */
export function addDays(date, n) {
  const [y, m, d] = date.split('-').map(Number)
  return new Date(Date.UTC(y, m - 1, d + n)).toISOString().slice(0, 10)
}

/** 두 YYYY-MM-DD 사이 일수 (to - from) */
function daysBetween(from, to) {
  const toUtc = (s) => {
    const [y, m, d] = s.split('-').map(Number)
    return Date.UTC(y, m - 1, d)
  }
  return Math.round((toUtc(to) - toUtc(from)) / 86_400_000)
}

/** YYYY-MM-DD → MM-DD */
export function shortDate(date) {
  return date.slice(5, 10)
}

/**
 * 상태 칩 문구. 상태는 서버 `status`를 쓰고 남은 날만 브라우저 날짜로 센다.
 * 예정 "D-{n}" / 진행 중 "{n}일 남음"(종료일이면 "오늘 마감") / 종료 "종료".
 */
export function challengeStatusLabel(challenge, today = todayString()) {
  if (challenge.status === 'UPCOMING') {
    return `D-${Math.max(daysBetween(today, challenge.startDate), 1)}`
  }
  if (challenge.status === 'ONGOING') {
    const left = daysBetween(today, challenge.endDate)
    return left <= 0 ? '오늘 마감' : `${left}일 남음`
  }
  return '종료'
}

/** 정답률(%) 정수. 반올림은 표시용이고 달성 판정은 서버가 한다. */
export function attemptRate(attempt) {
  return attempt.total > 0 ? Math.round((attempt.score * 100) / attempt.total) : 0
}

// ── FR-1h 히트맵·레이더 영역 ──

/** 영역 이름 (BE `TeamArea.label`과 같게) */
export const AREA_LABELS = {
  FE: '프론트엔드',
  BE: '백엔드',
  NETWORK: '통신·네트워크',
  CS: 'CS',
  DB: '데이터베이스',
}

/** 긴 모듈 경로를 끝 두 마디로 줄인다 (전체는 title로). "/"는 루트 */
export function moduleShortName(module) {
  if (!module || module === '/') return '(루트)'
  const parts = module.split('/').filter(Boolean)
  return parts.length <= 2 ? parts.join('/') : `…/${parts.slice(-2).join('/')}`
}
