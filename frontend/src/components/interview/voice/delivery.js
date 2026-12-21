// FR-1e AC61: 음성 답의 전달력 지표를 브라우저에서 잰다. 서버는 이 값을 답과 함께 받아 전달력 점수에 쓴다.
// - 말 속도: 받아쓴 글의 음절 수 / 녹음 분 (한글 글자 하나, 영문·숫자 낱말 하나를 1음절로 본다. 대략값)
// - 긴 침묵: 녹음 중 소리 크기를 일정 간격으로 재서 3초 이상 이어진 조용한 구간 수
// - 군말: 받아쓴 글에서 따로 쓰인 "음·어·그·약간·이제" 수 (spec FR-1 2.5절 AC61 규칙)

export const LONG_PAUSE_MS = 3000

const FILLERS = new Set(['음', '어', '그', '약간', '이제'])

/** @param {string|null|undefined} text */
export function countSyllables(text) {
  if (!text) return 0
  const hangul = text.match(/[가-힣]/g)?.length ?? 0
  const words = text.match(/[A-Za-z0-9]+/g)?.length ?? 0
  return hangul + words
}

/** @param {string|null|undefined} text */
export function countFillers(text) {
  if (!text) return 0
  return text
    .split(/\s+/)
    .map((word) => word.replace(/[.,!?…~'"()·:;-]+/g, ''))
    .filter((word) => FILLERS.has(word)).length
}

/**
 * @param {boolean[]} frames 일정 간격으로 잰 "소리 있음" 여부
 * @param {number} intervalMs 간격(ms)
 */
export function countLongPauses(frames, intervalMs) {
  const need = Math.ceil(LONG_PAUSE_MS / intervalMs)
  let count = 0
  let run = 0
  for (const voiced of frames) {
    if (voiced) {
      run = 0
      continue
    }
    run += 1
    if (run === need) count += 1
  }
  return count
}

/**
 * 답과 함께 보낼 전달력 묶음. 녹음 길이를 모르면 말 속도는 null, 침묵을 재지 못했으면 longPauses는 null.
 * @param {string} text 받아쓴 글
 * @param {number|null} durationSeconds
 * @param {number|null} longPauses
 * @returns {{ syllablesPerMinute: number|null, longPauses: number|null, fillers: number }}
 */
export function deliveryOf(text, durationSeconds, longPauses) {
  const minutes = durationSeconds > 0 ? durationSeconds / 60 : 0
  return {
    syllablesPerMinute: minutes > 0 ? Math.round(countSyllables(text) / minutes) : null,
    longPauses: longPauses ?? null,
    fillers: countFillers(text),
  }
}
