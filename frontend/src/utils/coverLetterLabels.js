// 자소서 검증 라벨과 문장 나누기 (WP-9 1.3절). 라벨은 EvidenceMark의 기호(■◧□–, NU-1 AC-T3에서 ◩→◧)에 자소서용 글자를 붙인다.

/** 라벨 순서 (요약 줄·개수 표시) */
export const LABEL_ORDER = ['CONFIRMED', 'PARTIAL', 'NOT_FOUND', 'NOT_CODE']

/** 서버 라벨 → EvidenceMark kind·글자 */
export const COVER_LETTER_LABELS = Object.freeze({
  CONFIRMED: { kind: 'code', label: '확인됨' },
  PARTIAL: { kind: 'partial', label: '일부' },
  NOT_FOUND: { kind: 'ai', label: '못 찾음' },
  NOT_CODE: { kind: 'none', label: '코드로 확인 불가' },
})

export function labelDef(label) {
  return COVER_LETTER_LABELS[label] ?? COVER_LETTER_LABELS.NOT_FOUND
}

/** 문장 목록의 라벨별 개수 { CONFIRMED: n, ... } (없는 라벨은 0) */
export function countLabels(sentences) {
  const counts = Object.fromEntries(LABEL_ORDER.map((l) => [l, 0]))
  for (const s of sentences ?? []) if (s.label in counts) counts[s.label] += 1
  return counts
}

/** 앞뒤 공백을 뗀 글자 수 (서버처럼 코드 포인트로 센다) */
export function textLength(text) {
  return [...(text ?? '').trim()].length
}

/**
 * 서버 `CoverLetterSentences.split`과 같은 규칙: 줄바꿈으로 먼저 나누고, 줄 안에서는 `.`·`!`·`?` 뒤에 공백이나 끝이 오면 나눈다.
 * 숫자 사이 점(3.5)과 줄임표(...)에서는 나누지 않는다. 앞뒤 공백을 지우고 빈 조각은 버린다.
 */
export function splitSentences(text) {
  const out = []
  const add = (piece) => {
    const trimmed = piece.trim()
    if (trimmed) out.push(trimmed)
  }
  for (const line of (text ?? '').split(/\r\n|\r|\n/)) {
    let start = 0
    for (let i = 0; i < line.length; i++) {
      const c = line[i]
      if (c !== '.' && c !== '!' && c !== '?') continue
      const atBoundary = i + 1 === line.length || /\s/.test(line[i + 1])
      const ellipsis = c === '.' && i > 0 && line[i - 1] === '.'
      if (atBoundary && !ellipsis) {
        add(line.slice(start, i + 1))
        start = i + 1
      }
    }
    add(line.slice(start))
  }
  return out
}

/** "팀원 담당 폴더의 코드예요: a, b" (AC25) */
export function warningText(warning) {
  if (!warning) return ''
  return `팀원 담당 폴더의 코드예요: ${warning.paths.join(', ')}`
}
