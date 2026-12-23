// 분석 범위(브랜치·하위 폴더) 형식 (WP-4 AC22·AC24). 서버 SourceScope와 같은 규칙이고 최종 판정은 서버다.
// 빈 값은 기본 브랜치·저장소 전체다.

const BRANCH = /^[A-Za-z0-9._/-]{1,100}$/
const SEGMENT = /^[A-Za-z0-9._-]+$/

export const BRANCH_FORMAT = '브랜치 이름은 영문·숫자와 . _ / - 로 100자까지 쓸 수 있어요'
export const SUBDIR_FORMAT = '폴더는 backend, apps/api처럼 저장소 안 경로로 200자까지 써 주세요'

/** 형식이 맞거나 비었으면 '', 아니면 안내 문구 */
export function branchError(value) {
  const v = (value ?? '').trim()
  if (!v) return ''
  const ok =
    BRANCH.test(v) &&
    !v.includes('..') &&
    !v.includes('//') &&
    !v.startsWith('/') &&
    !v.startsWith('-') &&
    !v.endsWith('/') &&
    !v.endsWith('.lock') &&
    // git check-ref-format: 조각은 .으로 시작하지 않고 이름은 .으로 끝나지 않는다
    !v.startsWith('.') &&
    !v.includes('/.') &&
    !v.endsWith('.')
  return ok ? '' : BRANCH_FORMAT
}

/** 앞뒤 공백과 /를 뗀 폴더 경로 */
export function normalizeSubdir(value) {
  return (value ?? '').trim().replace(/^\/+|\/+$/g, '')
}

/** 형식이 맞거나 비었으면 '', 아니면 안내 문구 */
export function subdirError(value) {
  const v = normalizeSubdir(value)
  if (!v) return ''
  const ok =
    v.length <= 200 && v.split('/').every((s) => SEGMENT.test(s) && s !== '..' && s !== '.')
  return ok ? '' : SUBDIR_FORMAT
}
