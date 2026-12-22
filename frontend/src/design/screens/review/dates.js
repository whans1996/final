// 시안의 날짜 표기: "내일 12/24", "3일 뒤 12/26"
export function addDays(date, days) {
  const next = new Date(`${date}T00:00:00Z`)
  next.setUTCDate(next.getUTCDate() + days)
  return next.toISOString().slice(0, 10)
}

export function shortDay(date) {
  if (!date) return ''
  const [, m, d] = date.split('-')
  return `${Number(m)}/${Number(d)}`
}

export function monthDay(date) {
  if (!date) return ''
  const [, m, d] = date.slice(0, 10).split('-')
  return `${Number(m)}월 ${Number(d)}일`
}

export function daysBetween(from, to) {
  return Math.round((Date.parse(`${to}T00:00:00Z`) - Date.parse(`${from}T00:00:00Z`)) / 86400000)
}

export function dayLabel(date, today) {
  if (!date || !today) return ''
  const n = daysBetween(today, date)
  const head = n === 0 ? '오늘' : n === 1 ? '내일' : n > 0 ? `${n}일 뒤` : `${-n}일 지남`
  return `${head} ${shortDay(date)}`
}
