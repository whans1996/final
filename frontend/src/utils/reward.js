// 퀴즈·복습·챌린지 성공 순간의 마이크로 보상 판정 (U-1c AC1~AC3). 화면 연출은 components/reward/가 한다.
// 서버 시각은 +09:00이 붙은 ISO 문자열이라 Date.parse로 비교한다.

/** 점수 카운트업 시간 (AC4) */
export const COUNT_UP_MS = 600
/** 정답 배지를 차례로 튀기는 간격 (AC5) */
export const POP_STAGGER_MS = 80
/** 한 번 튀는 시간 (AC5·AC7) */
export const POP_MS = 300
/** 색종이 조각 수 (AC10) */
export const BURST_PIECES = 24
/** 색종이가 떨어져 사라지기까지 (AC10) */
export const BURST_MS = 1200

/**
 * 정답으로 복습을 마친(review.action === 'COMPLETED') 개념 수 (L-1c AC12).
 * 카드가 비공개라 concept이 없으면 문항마다 하나로 센다.
 */
export function learnedConceptCount(results) {
  const keys = new Set(
    (results ?? [])
      .filter((r) => r.review?.action === 'COMPLETED')
      .map((r) => (r.concept ? `c${r.concept.id}` : `q${r.questionId}`)),
  )
  return keys.size
}

/**
 * 제출 결과의 축하 종류 (AC1). 만점이면 PERFECT, 아니면 학습함이 된 개념이 있을 때 LEARNED, 그 밖은 null.
 * @returns {{ kind: 'PERFECT' } | { kind: 'LEARNED', count: number } | null}
 */
export function quizCelebration(attempt) {
  if (!attempt || !(attempt.total > 0) || !(attempt.score > 0)) return null
  if (attempt.score === attempt.total) return { kind: 'PERFECT' }
  const count = learnedConceptCount(attempt.results)
  return count > 0 ? { kind: 'LEARNED', count } : null
}

/**
 * 오늘 복습을 모두 마쳤는지 (AC2). 오늘부터 시작하는 기간을 보는 중이고, 오늘 항목이 하나 이상이며 모두 DONE이고,
 * 밀린 복습이 없어야 한다.
 */
export function todayAllDone(data) {
  if (!data || data.from !== data.today) return false
  const today = (data.items ?? []).filter((item) => item.planDate === data.today)
  if (today.length === 0) return false
  return today.every((item) => item.status === 'DONE') && (data.overdue ?? []).length === 0
}

function epochSeconds(iso) {
  const ms = Date.parse(iso)
  return Number.isNaN(ms) ? null : Math.floor(ms / 1000)
}

/**
 * since 이후에 달성한 챌린지 id 목록 (AC3). 서버 시각의 소수 초 차이를 피하려고 초 단위로 내림해 비교한다.
 * since가 없거나 읽을 수 없으면 빈 목록이다.
 */
export function justCompleted(items, since) {
  if (since == null) return []
  const from = epochSeconds(since)
  if (from === null) return []
  return (items ?? [])
    .filter((c) => {
      if (!c.completedAt) return false
      const at = epochSeconds(c.completedAt)
      return at !== null && at >= from
    })
    .map((c) => c.id)
}
