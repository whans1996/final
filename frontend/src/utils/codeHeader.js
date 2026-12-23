// AU-1 AC31: 파일 앞의 라이선스 주석·package·import 묶음 길이 (코드 상자에서 접는다).
// BE ExplainPrompts.headerLines(AC12)와 같은 기준: 앞 빈 줄·주석 블록·package·import(여러 줄 JS import 포함)를 센다.

const IMPORT_START =
  /^\s*(import\b|from\s+\S+\s+import\b|package\s+[\w.]+\s*;?\s*$|using\s+[\w.]+\s*;)/
const LINE_COMMENT = /^\s*(\/\/|#(?!!)|--)/

/**
 * 앞머리(라이선스·package·import) 줄 수. 마지막 앞머리 줄까지 세고 뒤 빈 줄은 넣지 않는다.
 * @param {string[]} lines 파일 줄
 * @returns {number} 0이면 접을 앞머리가 없다
 */
export function headerLength(lines) {
  let i = 0
  let last = 0
  // import 뒤의 주석(클래스 설명)은 본문으로 본다
  let seenImport = false
  while (i < lines.length) {
    const line = lines[i]
    const t = line.trim()
    if (t === '') {
      i++
      continue
    }
    if (seenImport && (t.startsWith('/*') || LINE_COMMENT.test(line))) break
    if (t.startsWith('/*')) {
      // 블록 주석은 닫힐 때까지
      while (i < lines.length && !lines[i].includes('*/')) i++
      i++
      last = i
      continue
    }
    if (LINE_COMMENT.test(line)) {
      i++
      last = i
      continue
    }
    if (IMPORT_START.test(line)) {
      // JS 여러 줄 import: `import {` … `} from 'x'`
      if (/^\s*import\b/.test(line) && t.includes('{') && !t.includes('}')) {
        while (i < lines.length && !lines[i].includes('}')) i++
      }
      i++
      last = i
      seenImport = true
      continue
    }
    break
  }
  return last
}

/** 접을 만큼 긴 앞머리면 그 줄 수, 아니면 0 (5줄 이하는 접지 않는다) */
export function foldableHeader(lines, min = 6) {
  const n = headerLength(lines)
  return n >= min ? n : 0
}
