// 날짜 표시 한 곳 (UC-9 U4). 서버는 Asia/Seoul(+09:00) ISO 시각이나 'YYYY-MM-DD'를 보내므로
// 문자열에서 바로 꺼낸다 (브라우저 시간대와 관계없이 서울 날짜·시각). 상대 시간은 relativeTime.js
// - 날짜          2026.12.13
// - 날짜·시각     2026.12.13 14:05
// - 달·일         12월 13일
// - 달·일·시각    12월 13일 14:05

const DATE_RE = /^(\d{4})-(\d{2})-(\d{2})/

function parts(value) {
  if (typeof value !== 'string') return null
  const m = DATE_RE.exec(value)
  if (!m) return null
  const time = /T(\d{2}:\d{2})/.exec(value)?.[1] ?? ''
  return { y: m[1], m: m[2], d: m[3], time }
}

/** '2026-12-13T14:05:00+09:00' · '2026-12-13' → '2026.12.13' */
export function formatDate(value) {
  const p = parts(value)
  return p ? `${p.y}.${p.m}.${p.d}` : ''
}

/** '2026-12-13T14:05:00+09:00' → '2026.12.13 14:05' (시각이 없으면 날짜만) */
export function formatDateTime(value) {
  const p = parts(value)
  if (!p) return ''
  return p.time ? `${p.y}.${p.m}.${p.d} ${p.time}` : `${p.y}.${p.m}.${p.d}`
}

/** '2026-12-13…' → '12월 13일' */
export function formatMonthDay(value) {
  const p = parts(value)
  return p ? `${Number(p.m)}월 ${Number(p.d)}일` : ''
}

/** '2026-12-13T14:05:00+09:00' → '12월 13일 14:05' (올해 안의 짧은 목록용) */
export function formatMonthDayTime(value) {
  const p = parts(value)
  if (!p) return ''
  return p.time ? `${formatMonthDay(value)} ${p.time}` : formatMonthDay(value)
}
