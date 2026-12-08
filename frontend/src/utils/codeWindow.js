// 큰 파일 코드 보기 (WP-5 AC13, N14). CodeViewer(파일 탭)와 ShikiCode(흐름 재생)가 같이 쓴다.
// 3,000줄을 넘으면 앞 3,000줄만 그리고, 보려는 줄(lines 첫 줄)이 3,000을 넘으면 그 줄 앞뒤 1,500줄 창을 그린다.
// 1,500줄을 넘으면 문법 색(Shiki)을 생략하고 평문으로 그린다.

export const MAX_LINES = 3000
export const WINDOW_HALF = 1500
export const PLAIN_OVER = 1500

/**
 * @param {number} total 파일 줄 수
 * @param {number|null} focus 보려는 줄 (강조 범위 첫 줄)
 * @returns {{ from: number, to: number, notice: string|null }} 그릴 줄 범위(1부터, 양 끝 포함)와 안내 한 줄
 */
export function codeWindow(total, focus = null) {
  if (total <= MAX_LINES) return { from: 1, to: total, notice: null }
  const count = total.toLocaleString('ko-KR')
  if (Number.isInteger(focus) && focus > MAX_LINES) {
    const from = Math.max(1, focus - WINDOW_HALF)
    const to = Math.min(total, focus + WINDOW_HALF - 1)
    return {
      from,
      to,
      notice: `${from.toLocaleString('ko-KR')}~${to.toLocaleString('ko-KR')}줄만 보여요 (전체 ${count}줄)`,
    }
  }
  return {
    from: 1,
    to: MAX_LINES,
    notice: `앞 ${MAX_LINES.toLocaleString('ko-KR')}줄만 보여요 (전체 ${count}줄)`,
  }
}

/** 문법 색을 생략할 만큼 큰가 */
export function plainOnly(total) {
  return total > PLAIN_OVER
}
