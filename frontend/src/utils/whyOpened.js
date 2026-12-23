// UX-17: 흐름마다 "왜?"를 열어 본 단계를 이 브라우저에 기억한다. 안 연 단계는 지도와 길에서 물음표로 남는다 (서버 진행 기록과는 따로다).
// localStorage `vibenote.why.{회원 id}.{분석 id}.{흐름 id}` = [단계 순서…]. 저장소를 못 쓰면 이번 화면에서만 기억한다
const key = (user, analysis, unit) => `vibenote.why.${user ?? 0}.${analysis}.${unit}`

export function readWhyOpened(user, analysis, unit) {
  try {
    const list = JSON.parse(localStorage.getItem(key(user, analysis, unit)) ?? '[]')
    return new Set(Array.isArray(list) ? list.filter(Number.isInteger) : [])
  } catch {
    return new Set()
  }
}

export function saveWhyOpened(user, analysis, unit, opened) {
  try {
    localStorage.setItem(key(user, analysis, unit), JSON.stringify([...opened]))
  } catch {
    // 저장소를 못 쓰면 이번 화면에서만
  }
}
