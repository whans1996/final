// 샘플 개념의 lineHint 문자열 → 형광펜 범위 (LP-1 AC7). 'L24' → 24~24, 'L22-L25' → 22~25.
// 읽을 수 없거나(형식이 다름·0줄·거꾸로 된 범위) 문자열이 아니면 null이다. 파일 줄 수 검사는 ShikiCode가 한다.
const PATTERN = /^L([1-9]\d*)(?:-L([1-9]\d*))?$/

/**
 * @param {unknown} hint
 * @returns {{ start: number, end: number } | null}
 */
export function parseLineHint(hint) {
  if (typeof hint !== 'string') return null
  const match = PATTERN.exec(hint)
  if (!match) return null
  const start = Number(match[1])
  const end = match[2] === undefined ? start : Number(match[2])
  return start <= end ? { start, end } : null
}
