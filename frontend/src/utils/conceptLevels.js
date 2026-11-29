// 카드 상세 수준별 설명 규칙 (CD-1a AC1~AC7). 화면 없이 테스트할 수 있게 순수 함수로 둔다.
// levels는 K-1 응답 그대로 [{ level, summary, body }] (없는 값 null).

export const LEVEL_ORDER = ['BEGINNER', 'JUNIOR', 'SENIOR']

// 내 수준 글이 없을 때 열 가까운 수준 순서 (AC6). 비로그인·모르는 수준은 입문 순서 (AC7)
const NEAREST = {
  BEGINNER: ['BEGINNER', 'JUNIOR', 'SENIOR'],
  JUNIOR: ['JUNIOR', 'BEGINNER', 'SENIOR'],
  SENIOR: ['SENIOR', 'JUNIOR', 'BEGINNER'],
}

const hasText = (value) => typeof value === 'string' && value.trim() !== ''

function findLevel(levels, level) {
  if (!Array.isArray(levels)) return null
  return levels.find((item) => item?.level === level) ?? null
}

/** 요약이나 본문이 있는 수준만 입문·주니어·시니어 순서로 (AC1·AC2) */
export function availableLevels(levels) {
  return LEVEL_ORDER.filter((level) => {
    const item = findLevel(levels, level)
    return item !== null && (hasText(item.summary) || hasText(item.body))
  })
}

/** 처음 열 탭: 내 수준, 없으면 가까운 수준 (AC5~AC7). 고를 수준이 없으면 null */
export function initialLevel(available, viewerLevel) {
  const order = NEAREST[viewerLevel] ?? NEAREST.BEGINNER
  return order.find((level) => available.includes(level)) ?? null
}

/** 탭 내용: 수준 요약 + 수준 본문, 수준 본문이 없으면 공통 본문 (AC3·AC4) */
export function levelContent(levels, level, body) {
  const item = findLevel(levels, level)
  const summary = hasText(item?.summary) ? item.summary : null
  const levelBody = hasText(item?.body) ? item.body : null
  return { summary, body: levelBody ?? (hasText(body) ? body : null) }
}
