// UX-7 AC57 해설 문장 속 메서드 이름 → 코드 그 줄.
// 코드에서 `이름(`으로 쓰인 식별자를 모으고, 선언 줄(`function 이름(`·`Todo 이름(`·`이름() {`)이 있으면 그 줄, 없으면 처음 부른 줄을 고른다.
// 파서가 아니라 줄 단위 정규식 근사치다 (주석·문자열 속 이름도 잡힐 수 있다). 선언 블록 범위가 필요하면 symbolRange.js를 쓴다.
// 클래스 이름(대문자 시작)과 언어 키워드는 뺀다: 해설에서 누를 것은 메서드·함수 이름이다.

const KEYWORDS = new Set([
  'if',
  'for',
  'while',
  'switch',
  'catch',
  'return',
  'function',
  'typeof',
  'new',
  'super',
  'this',
  'await',
  'async',
  'sizeof',
  'elif',
  'with',
  'assert',
  'def',
  'class',
  'synchronized',
  'try',
  'else',
  'do',
  'in',
  'of',
  'and',
  'or',
  'not',
  'is',
  'lambda',
  'yield',
  'throw',
  'throws',
  'import',
  'from',
  'export',
  'const',
  'let',
  'var',
  'void',
  'delete',
  'instanceof',
  'print',
])
// 이 낱말 뒤의 `이름(`은 호출이다
const CALL_WORDS = new Set(['new', 'return', 'await', 'throw', 'yield', 'typeof', 'else', 'case'])
// 이 낱말 뒤의 `이름(`은 선언이다
const DEF_WORDS = new Set(['function', 'def', 'fun', 'func', 'fn', 'void', 'async', 'static'])

const CALL = /([A-Za-z_$][\w$]*)\s*\(/g
const ARROW =
  /\b(?:const|let|var)\s+([A-Za-z_$][\w$]*)\s*=\s*(?:async\s*)?(?:function\b|\(|[A-Za-z_$][\w$]*\s*=>)/g

function isCandidate(name) {
  return /^[a-z_$]/.test(name) && name.length >= 2 && !KEYWORDS.has(name)
}

function isDefinition(line, index) {
  const before = line.slice(0, index).trimEnd()
  if (!before) return /\)\s*(?:\{|:)\s*$/.test(line)
  if (before.endsWith('.')) return false
  const prev = before.match(/([A-Za-z_$][\w$]*)$/)?.[1]
  if (prev) {
    if (CALL_WORDS.has(prev)) return false
    if (DEF_WORDS.has(prev)) return true
    // `public Todo save(`·`List<Todo> findAll(`의 앞은 타입이다. `x = foo(`처럼 기호 뒤면 호출
    return true
  }
  return /[>\]]$/.test(before)
}

/**
 * 코드에서 메서드 이름 → 줄 번호(1부터)를 모은다.
 * @param {string} code
 * @returns {Map<string, number>}
 */
export function codeSymbols(code) {
  const found = new Map()
  if (typeof code !== 'string' || !code) return new Map()
  const lines = code.split(/\r?\n/)
  lines.forEach((line, i) => {
    const put = (name, def) => {
      if (!isCandidate(name)) return
      const cur = found.get(name)
      if (!cur || (def && !cur.def)) found.set(name, { line: i + 1, def })
    }
    for (const m of line.matchAll(CALL)) put(m[1], isDefinition(line, m.index))
    for (const m of line.matchAll(ARROW)) put(m[1], true)
  })
  return new Map([...found].map(([name, v]) => [name, v.line]))
}

const WORD = /(?<![\w$])([A-Za-z_$][\w$]*)(\(\))?(?![\w$])/g

/**
 * 글을 코드 이름 조각과 나머지로 나눈다. 같은 이름은 처음 한 번만 조각이 된다 (seen을 넘기면 여러 조각에 걸쳐 센다).
 * @param {string} text
 * @param {Map<string, number>|null} symbols codeSymbols 결과
 * @param {Set<string>} [seen]
 * @returns {{ text: string, symbol?: string, line?: number }[]}
 */
export function splitSymbols(text, symbols, seen = new Set()) {
  if (typeof text !== 'string' || !text) return []
  if (!symbols?.size) return [{ text }]
  const parts = []
  let last = 0
  for (const m of text.matchAll(WORD)) {
    const name = m[1]
    if (!symbols.has(name) || seen.has(name)) continue
    seen.add(name)
    if (m.index > last) parts.push({ text: text.slice(last, m.index) })
    parts.push({ text: m[0], symbol: name, line: symbols.get(name) })
    last = m.index + m[0].length
  }
  if (last < text.length) parts.push({ text: text.slice(last) })
  return parts
}
