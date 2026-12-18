// 면접 답 타이머 (WP-9 AC42, NU-3 AC29). 답 칸(InterviewAnswerBox)과 리허설(RehearsalMode)이 같은 값을 쓴다.
// 선택지는 시안처럼 끄기·1분·2분·3분이다. 저장 값은 초라서 옛 값 60·120은 1분·2분으로 그대로 읽힌다.

export const TIMER_KEY = 'vibenote.interviewTimer'

export const TIMER_OPTIONS = [
  { value: 0, label: '끄기' },
  { value: 60, label: '1분' },
  { value: 120, label: '2분' },
  { value: 180, label: '3분' },
]

/** 보내는 걸린 시간의 상한 (BE elapsedSeconds 0~3600) */
export const MAX_ELAPSED = 3600

/** 저장된 타이머 초. 없거나 모르는 값이면 0(끄기). 저장소를 못 쓰면 0 */
export function storedTimer() {
  try {
    const value = Number(localStorage.getItem(TIMER_KEY))
    return TIMER_OPTIONS.some((o) => o.value === value) ? value : 0
  } catch {
    return 0
  }
}

export function saveTimer(value) {
  try {
    localStorage.setItem(TIMER_KEY, String(value))
  } catch {
    // 저장소를 못 쓰면 이 화면 안에서만 둔다
  }
}

/** 남은 초 → `m:ss` */
export function clockLabel(seconds) {
  const safe = Math.max(0, seconds)
  return `${Math.floor(safe / 60)}:${String(safe % 60).padStart(2, '0')}`
}
