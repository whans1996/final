// UX-18: 긴 글은 첫 문장만 크게 두고 나머지는 이어서 보인다. 글을 잘라 버리지 않는다 (lead + rest = 원문).
// 문장 끝은 . ! ? 뒤의 빈칸이나 줄바꿈이다. `코드`·**굵게** 안에서 끊으면 표시가 깨지므로 짝이 맞는 곳까지 간다.
const LEAD_MAX = 120

function balanced(text) {
  return (text.match(/`/g) ?? []).length % 2 === 0 && (text.match(/\*\*/g) ?? []).length % 2 === 0
}

/** `{ lead, rest }`. 나눌 곳이 없거나 첫 문장이 너무 길면 rest는 빈 글이다 */
export function splitLead(source) {
  const text = String(source ?? '').trim()
  const ends = /[.!?]["'”’)]?(?=\s)|\n/g
  let match
  while ((match = ends.exec(text))) {
    const end = match.index + match[0].length
    const lead = text.slice(0, end).trim()
    if (lead.length > LEAD_MAX) break
    if (lead && balanced(lead)) return { lead, rest: text.slice(end).trim() }
  }
  return { lead: text, rest: '' }
}
