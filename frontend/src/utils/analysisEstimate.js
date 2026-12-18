// AU-1 AC17: 진행 화면 예상 시간. "1분 안에 끝나요" 고정 문구 대신 파일 수·모든 파일 해설 여부로 범위를 낸다.
// 기본 분석(개요·선별 30개 설명·개념·퀴즈)은 2~4분, 인덱스 500개마다 구조·선별에 0~1분을 더한다.
// 모든 파일 해설은 나머지 파일을 묶어 해설하므로 파일 120개당 1분 ~ 50개당 1분을 더한다 (12-18 배포 점검 실측 기준 어림).

const BASE_MIN = 2
const BASE_MAX = 4

/**
 * @param {number|null|undefined} fileCount 인덱스 파일 수 (모르면 선별 파일 수나 0)
 * @param {boolean} digest 모든 파일 해설을 켰는지
 * @returns {{ min: number, max: number }} 분 단위 범위 (min < max)
 */
export function estimateMinutes(fileCount, digest) {
  const files = Math.max(0, Number.isFinite(fileCount) ? Math.floor(fileCount) : 0)
  const index = Math.floor(files / 500)
  let min = BASE_MIN + index
  let max = BASE_MAX + index + (files >= 500 ? 1 : 0)
  if (digest) {
    min += Math.ceil(files / 120)
    max += Math.ceil(files / 50)
  }
  return { min, max: Math.max(max, min + 1) }
}

/** 진행 화면 문구. 예: "약 3~6분 걸려요", 모든 파일 해설이면 "(모든 파일 해설 포함)". */
export function estimateLabel(fileCount, digest) {
  const { min, max } = estimateMinutes(fileCount, digest)
  return `약 ${min}~${max}분 걸려요${digest ? ' (모든 파일 해설 포함)' : ''}`
}
