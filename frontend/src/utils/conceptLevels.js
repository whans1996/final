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

/**
 * 공통 본문 "## 주의" 절의 항목. 목록 줄("- ...")은 기호를 떼고, 문단 꼴 주의(시드 14장)는 그 줄을 그대로 항목으로 본다.
 * "더 읽기:" 링크 줄은 주의가 아니라 뺀다. 절이 없으면 빈 배열
 */
function cautionItems(body) {
  const lines = body.split(/\r?\n/)
  const start = lines.findIndex((line) => line.trim() === '## 주의')
  if (start < 0) return []
  const items = []
  for (const raw of lines.slice(start + 1)) {
    const line = raw.trim()
    if (/^#{1,6}\s/.test(line)) break
    if (line === '' || /^더 읽기\s*:/.test(line)) continue
    items.push(line.replace(/^[-*]\s+/, ''))
  }
  return items
}

const squash = (text) => text.replace(/\s+/g, '')

/**
 * 탭 내용: 수준 요약 + 수준 본문, 수준 본문이 없으면 공통 본문 (AC3·AC4).
 * 수준 본문이 있으면 사람이 다듬은 공통 본문의 "## 주의" 항목 중 수준 본문에 없는 것을
 * "## 놓치기 쉬운 점"으로 뒤에 붙인다 (이슈 461: 공통 본문이 한 번도 보이지 않았다)
 */
export function levelContent(levels, level, body) {
  const item = findLevel(levels, level)
  const summary = hasText(item?.summary) ? item.summary : null
  const levelBody = hasText(item?.body) ? item.body : null
  const common = hasText(body) ? body : null
  if (levelBody === null || common === null) return { summary, body: levelBody ?? common }
  const known = squash(levelBody)
  const missing = cautionItems(common).filter((text) => !known.includes(squash(text)))
  if (missing.length === 0) return { summary, body: levelBody }
  const extra = ['## 놓치기 쉬운 점', ...missing.map((text) => `- ${text}`)].join('\n')
  return { summary, body: `${levelBody.trimEnd()}\n\n${extra}` }
}
