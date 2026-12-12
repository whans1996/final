// 실행 흐름 단계의 symbol(`TodoService.create`)로 파일 안 선언 블록의 줄 범위를 찾는다 (U-1a AC1~AC4).
// BE가 줄 번호를 주지 않으므로 FE가 찾는다. 파서가 아니라 주석·문자열(JS 계열은 정규식 리터럴도)을 공백으로 지운 뒤 정규식과 괄호 짝으로 찾는
// 근사치라, 못 찾으면 null을 돌려주고 화면이 "위치를 찾지 못했어요"를 알린다 (예외를 던지지 않는다).
// 지운 자리는 같은 길이의 공백으로 채워 오프셋과 줄 번호가 원문과 같다.
// 근사 한계 (#272 이후): `}`·`!`·`++` 바로 뒤 `/`와 한글 이름 뒤 `/`는 정규식 시작으로 보고, 제네릭 메서드 `create<T>(`는 찾지 못한다.

const MAX_LINES = 80
const IDENT = /^[A-Za-z_$][\w$]*$/
const JS_EXT = new Set(['js', 'mjs', 'ts', 'vue', 'jsx', 'tsx'])
// JSX 요소를 지울 확장자 (#432). 그 밖의 JS 계열에서 `<`는 비교·제네릭이다
const JSX_EXT = new Set(['jsx', 'tsx'])
const XML_TAGS = 'select|insert|update|delete|sql|resultMap'
// Java에서 `키워드 create(`는 호출이다
const JAVA_CALL_WORDS = new Set(['new', 'return', 'throw', 'else', 'case', 'yield', 'await'])
const JAVA_THROWS = /^throws\s+[\w$.]+(?:\s*,\s*[\w$.]+)*/
// 메서드 축약 앞에 올 수 있는 수식어만큼만 본다 (긴 줄에서 정규식을 돌리지 않게)
const JS_PREFIX_MAX = 200
// 정규식 리터럴·반환 타입을 훑는 글자 수 상한. 깨진 긴 한 줄에서 시도마다 줄 끝까지 훑어 O(n²)이 되지 않게 (reviewer)
const REGEX_MAX = 200
const RETURN_TYPE_MAX = 2000
const RETURN_TYPE_DEPTH = 8
// 반환 타입 훑기 상태. findCode가 호출마다 새로 만든다 (동기 함수라 호출끼리 섞이지 않는다).
// src: 지우기 전 원문 (문자열 리터럴 타입 `'a' | 'b'`는 지운 글에서 공백이라 원문의 따옴표로 알아본다, Codex)
// failedBefore: 실패한 시도가 훑은 구간에서는 다시 시도하지 않아 깨진 긴 한 줄에서도 전체가 O(n)이다 (reviewer)
let typeScan = { src: '', failedBefore: -1 }
// 정규식 리터럴이 올 수 있는 키워드 (그 밖의 이름·숫자 뒤 `/`는 나눗셈). 엄격 모드(ESM) 예약어만 둔다:
// `of`·`await`는 변수 이름으로도 쓰이고 바로 뒤에 정규식이 올 일이 거의 없어 뺀다 (Codex)
const REGEX_AFTER_WORDS = new Set([
  'return',
  'typeof',
  'instanceof',
  'in',
  'new',
  'delete',
  'void',
  'throw',
  'case',
  'do',
  'else',
  'yield',
])
const WORD = /[\w$]+/y
const QUOTES = new Set(["'", '"', '`'])
const isWordChar = (c) =>
  (c >= 'a' && c <= 'z') ||
  (c >= 'A' && c <= 'Z') ||
  (c >= '0' && c <= '9') ||
  c === '_' ||
  c === '$'
// 값이 끝나는 문자 (뒤의 `/`는 나눗셈)
const VALUE_END = new Set([')', ']', '.'])
const JS_METHOD_PREFIX =
  /^[ \t]*(?:(?:async|static|public|private|protected|readonly|override|get|set)[ \t]+)*\*?[ \t]*$/

/**
 * @param {string|null} content 파일 내용
 * @param {string|null} symbol `Class.method`·`Class#method`·`Class::method()`·`Class`
 * @param {string|null} path 확장자로 언어를 고른다
 * @returns {{ start: number, end: number } | null} 1부터 센 줄 범위 (최대 80줄)
 */
export function findSymbolRange(content, symbol, path) {
  if (typeof content !== 'string' || typeof symbol !== 'string' || typeof path !== 'string') {
    return null
  }
  const parts = splitSymbol(symbol)
  if (!parts) return null
  const ext = extension(path)
  try {
    let range = null
    if (ext === 'xml') range = findXml(content, parts.name)
    else if (ext === 'java' || JS_EXT.has(ext)) range = findCode(content, parts, ext)
    if (!range) return null
    return { start: range.start, end: Math.min(range.end, range.start + MAX_LINES - 1) }
  } catch {
    return null
  }
}

function splitSymbol(symbol) {
  const trimmed = symbol.trim().replace(/\(.*\)\s*$/s, '')
  const parts = trimmed.split(/::|#|\./).filter(Boolean)
  const name = parts.at(-1)
  if (!name || !IDENT.test(name)) return null
  const owner = parts.length >= 2 && IDENT.test(parts.at(-2)) ? parts.at(-2) : null
  return { name, owner, single: parts.length === 1 }
}

function extension(path) {
  const base = path.split(/[/\\]/).pop() ?? ''
  const dot = base.lastIndexOf('.')
  return dot < 0 ? '' : base.slice(dot + 1).toLowerCase()
}

function escapeRegExp(text) {
  return text.replace(/[$]/g, '\\$')
}

// ---------- 지우기 (주석·문자열 → 공백) ----------

function blank(chars, from, to) {
  for (let k = from; k < to && k < chars.length; k++) {
    if (chars[k] !== '\n' && chars[k] !== '\r') chars[k] = ' '
  }
}

// JS 계열(jsRegex)은 정규식 리터럴도 지운다 (#272). `/`가 나눗셈인지는 앞 토큰으로 가른다:
// 값(이름·숫자·`)`·`]`·문자열) 뒤면 나눗셈, 연산자·여는 괄호·`return` 같은 키워드 뒤면 정규식.
// jsx면 같은 자리(식이 올 자리)의 `<태그`부터 짝이 맞는 닫는 태그까지 JSX 요소를 통째로 지운다 (#432):
// JSX 글의 `'`(Don't)·`{'}'}`가 문자열·블록 판정을 흔들지 않게. 한 번 읽지 못하면 그 파일은 예전처럼 둔다
function maskCode(src, jsRegex = false, jsx = false) {
  const out = src.split('')
  const n = src.length
  let jsxOk = jsx
  let i = 0
  let regexOk = true
  let noRegexBefore = -1
  let afterDot = false
  while (i < n) {
    const c = src[i]
    const d = src[i + 1]
    if (c === '/' && d === '/') {
      const j = src.indexOf('\n', i)
      const stop = j < 0 ? n : j
      blank(out, i, stop)
      i = stop
    } else if (c === '/' && d === '*') {
      const j = src.indexOf('*/', i + 2)
      const stop = j < 0 ? n : j + 2
      blank(out, i, stop)
      i = stop
    } else if (src.startsWith('"""', i)) {
      const j = src.indexOf('"""', i + 3)
      const stop = j < 0 ? n : j + 3
      blank(out, i, stop)
      i = stop
    } else if (c === '"' || c === "'" || c === '`') {
      let j = i + 1
      while (j < n) {
        const e = src[j]
        if (e === '\\') j += 2
        else if (e === c) {
          j++
          break
        } else if (e === '\n' && c !== '`') break
        else j++
      }
      blank(out, i, j)
      i = j
      regexOk = false
    } else if (!jsRegex) {
      i++
    } else if (isWordChar(c)) {
      WORD.lastIndex = i
      const word = WORD.exec(src)[0]
      // `o.in`·`o.delete`처럼 `.` 뒤 이름은 키워드가 아니라 속성이다 (Codex)
      regexOk = !afterDot && REGEX_AFTER_WORDS.has(word)
      afterDot = false
      i += word.length
    } else if (c === '<' && regexOk && jsxOk && /[A-Za-z>]/.test(d ?? '')) {
      const j = jsxEnd(src, i)
      if (j === NOT_JSX) {
        i++
      } else if (j < 0) {
        jsxOk = false
        i++
      } else {
        blank(out, i, j)
        i = j
        regexOk = false
      }
    } else if (c === '/' && regexOk && i >= noRegexBefore) {
      const j = regexEnd(src, i)
      if (j < 0) {
        noRegexBefore = -j
        i++
      } else {
        blank(out, i, j)
        i = j
        regexOk = false
      }
    } else {
      if (c !== ' ' && c !== '\t' && c !== '\n' && c !== '\r') {
        regexOk = !VALUE_END.has(c)
        afterDot = c === '.'
      }
      i++
    }
  }
  return out.join('')
}

// ---------- JSX (#432, BE SymbolRangeScanner와 같은 규칙) ----------

const JSX_TAG = /[A-Za-z_$][\w$.:-]*/y
// 식 안에서 JSX가 올 수 있는 앞 글자 (그 밖이면 `<`는 비교)
const JSX_BEFORE = new Set(['(', '{', '[', ',', '?', ':', '&', '|', '=', '>', '!'])

// 제네릭이라 JSX가 아님 (읽기 실패 -1과 달리 그 파일의 JSX 지우기를 끄지 않는다)
const NOT_JSX = -2
// 중첩 상한: 넘으면 읽지 못한 것으로 보고 그 파일은 JSX 지우기를 끈다 (깊은 입력에서 스택이 넘치지 않게, 리뷰)
const MAX_JSX_DEPTH = 200

// `<`에서 시작한 JSX 요소의 끝(닫는 `>` 다음) 오프셋. 제네릭이면 NOT_JSX, 읽지 못하면 -1
function jsxEnd(src, i, depth = 0) {
  if (depth > MAX_JSX_DEPTH) return -1
  const n = src.length
  let j = i + 1
  if (src[j] === '>') return jsxChildren(src, j + 1, depth)
  JSX_TAG.lastIndex = j
  const tag = JSX_TAG.exec(src)
  if (!tag) return -1
  j += tag[0].length
  // TSX 제네릭 화살표 `<T,>`·`<T extends U>`는 JSX가 아니다
  const k = skipSpace(src, j)
  if (src[k] === ',' || (src.startsWith('extends', k) && !isWordChar(src[k + 7] ?? ''))) {
    return NOT_JSX
  }
  // 타입 제네릭 `<T = X>`(이름 뒤 바로 `=`는 JSX 속성이 아니다)·`<T>(…)`(한 글자 대문자 타입 인자 뒤 매개변수)
  if (src[k] === '=') return NOT_JSX
  if (src[k] === '>' && /^[A-Z]$/.test(tag[0]) && src[skipSpace(src, k + 1)] === '(') return NOT_JSX
  while (j < n) {
    const c = src[j]
    if (c === '/' && src[j + 1] === '>') return j + 2
    if (c === '>') return jsxChildren(src, j + 1, depth)
    if (c === '"' || c === "'") {
      const e = src.indexOf(c, j + 1)
      if (e < 0) return -1
      j = e + 1
    } else if (c === '{') {
      j = jsxExprEnd(src, j, depth)
      if (j < 0) return -1
    } else if (c === '<') {
      return -1
    } else j++
  }
  return -1
}

// 여는 태그 뒤 자식들: 글은 건너뛰고 `{식}`·자식 요소를 읽은 뒤 닫는 태그 `</…>` 다음 오프셋
function jsxChildren(src, j, depth) {
  const n = src.length
  while (j < n) {
    const c = src[j]
    if (c === '{') {
      j = jsxExprEnd(src, j, depth)
      if (j < 0) return -1
    } else if (c === '<') {
      if (src[j + 1] === '/') {
        const e = src.indexOf('>', j + 2)
        return e < 0 ? -1 : e + 1
      }
      j = jsxEnd(src, j, depth + 1)
      if (j < 0) return -1
    } else j++
  }
  return -1
}

// `{`에서 짝이 맞는 `}` 다음 오프셋. 문자열·주석을 건너뛰고 안의 JSX 요소도 읽는다
function jsxExprEnd(src, j, nest) {
  const n = src.length
  let depth = 0
  let prev = '{'
  for (let k = j; k < n; k++) {
    const c = src[k]
    if (c === '"' || c === "'" || c === '`') {
      let e = k + 1
      while (e < n && src[e] !== c) e += src[e] === '\\' ? 2 : 1
      if (e >= n) return -1
      k = e
      prev = c
      continue
    }
    if (c === '/' && src[k + 1] === '/') {
      const e = src.indexOf('\n', k)
      if (e < 0) return -1
      k = e
      continue
    }
    if (c === '/' && src[k + 1] === '*') {
      const e = src.indexOf('*/', k + 2)
      if (e < 0) return -1
      k = e + 1
      continue
    }
    if (
      c === '<' &&
      /[A-Za-z>]/.test(src[k + 1] ?? '') &&
      (JSX_BEFORE.has(prev) || prevToken(src, k).word === 'return')
    ) {
      const e = jsxEnd(src, k, nest + 1)
      if (e < 0) return -1
      k = e - 1
      prev = ')'
      continue
    }
    if (c === '{') depth++
    else if (c === '}' && --depth === 0) return k + 1
    if (!/\s/.test(c)) prev = c
  }
  return -1
}

// 정규식 리터럴의 끝(플래그 다음) 오프셋. `[...]` 안의 `/`와 `\` 이스케이프를 건너뛴다.
// 줄이 끝나거나 REGEX_MAX를 넘으면 정규식이 아니다: 멈춘 자리를 음수로 돌려준다
function regexEnd(src, i) {
  let inClass = false
  const stop = Math.min(src.length, i + REGEX_MAX)
  for (let j = i + 1; j < stop; j++) {
    const e = src[j]
    if (e === '\n' || e === '\r') return -j
    if (e === '\\') j++
    else if (inClass) inClass = e !== ']'
    else if (e === '[') inClass = true
    else if (e === '/') {
      j++
      while (j < stop && /[A-Za-z]/.test(src[j])) j++
      return j
    }
  }
  return -stop
}

// .vue는 <script> 블록 안만 남긴다 (template 글의 따옴표·괄호가 지우기를 흔들지 않게)
// 여는 태그·닫는 태그를 차례로 한 번씩만 찾아 깨진 입력에서도 O(n)이다 (reviewer)
function onlyScript(src) {
  const out = src.split('')
  const open = /<script\b[^<>]{0,2000}>/gi
  const close = /<\/script\s*>/gi
  let kept = 0
  let m
  while ((m = open.exec(src))) {
    const bodyStart = m.index + m[0].length
    blank(out, kept, bodyStart)
    close.lastIndex = bodyStart
    const end = close.exec(src)
    if (!end) return out.join('')
    kept = end.index
    open.lastIndex = end.index + end[0].length
  }
  blank(out, kept, src.length)
  return out.join('')
}

// ---------- 위치 계산 ----------

function lineIndex(text) {
  const starts = [0]
  for (let i = 0; i < text.length; i++) if (text[i] === '\n') starts.push(i + 1)
  const lineOf = (offset) => {
    let lo = 0
    let hi = starts.length - 1
    while (lo < hi) {
      const mid = (lo + hi + 1) >> 1
      if (starts[mid] <= offset) lo = mid
      else hi = mid - 1
    }
    return lo + 1
  }
  // n번째 줄 끝(다음 줄 시작) 오프셋. 괄호 짝 찾기를 선언 줄 + 3줄 안으로 묶는 데 쓴다
  lineOf.endOf = (n) => (n < starts.length ? starts[n] : text.length)
  return lineOf
}

// 선언 줄과 다음 3줄 (매개변수·본문 `{`를 찾는 범위)
const nearEnd = (lineOf, idx) => lineOf.endOf(lineOf(idx) + 3)

function matchPair(text, open, openChar, closeChar, limit = text.length) {
  let depth = 0
  for (let i = open; i < limit; i++) {
    if (text[i] === openChar) depth++
    else if (text[i] === closeChar && --depth === 0) return i
  }
  return -1
}

function skipSpace(text, i) {
  while (i < text.length && /\s/.test(text[i])) i++
  return i
}

function prevToken(text, idx) {
  let i = idx - 1
  const floor = Math.max(-1, idx - 1000)
  while (i > floor && /\s/.test(text[i])) i--
  if (i < 0) return { char: undefined, word: '' }
  let j = i
  while (j >= 0 && /[\w$]/.test(text[j])) j--
  return { char: text[i], at: i, word: text.slice(j + 1, i + 1) }
}

// ---------- Java·JS ----------

function findCode(content, parts, ext) {
  const src = ext === 'vue' ? onlyScript(content) : content
  const masked = maskCode(src, ext !== 'java', JSX_EXT.has(ext))
  typeScan = { src, failedBefore: -1 }
  const lineOf = lineIndex(masked)
  const isJava = ext === 'java'
  const typeLine = (name) => {
    const at = findType(masked, name)
    return at < 0 ? null : { start: lineOf(at), end: lineOf(at) }
  }

  // 이름 하나만 오면 타입 선언 줄을 먼저 보고, 없으면 같은 이름의 함수를 찾는다
  if (parts.single) {
    return typeLine(parts.name) ?? findDecl(masked, lineOf, parts.name, 0, masked.length, isJava)
  }

  // 클래스 부분과 같은 이름의 타입이 있으면 그 타입 블록 안에서 찾는다 (AC2)
  let from = 0
  let to = masked.length
  const ownerAt = parts.owner ? findType(masked, parts.owner) : -1
  if (ownerAt >= 0) {
    from = ownerAt
    const open = masked.indexOf('{', ownerAt)
    const close = open < 0 ? -1 : matchPair(masked, open, '{', '}')
    if (close >= 0) to = close
  }
  // `com.demo.TodoController`처럼 끝이 타입 이름이면 그 선언 줄
  return findDecl(masked, lineOf, parts.name, from, to, isJava) ?? typeLine(parts.name)
}

function findType(masked, name) {
  const re = new RegExp(
    `(?<![\\w$.])(?:@interface|class|interface|enum|record)\\s+${escapeRegExp(name)}(?![\\w$])`,
    'g',
  )
  const m = re.exec(masked)
  return m ? m.index : -1
}

function findDecl(masked, lineOf, name, from, to, isJava) {
  const re = new RegExp(`(?<![\\w$])${escapeRegExp(name)}(?![\\w$])`, 'g')
  re.lastIndex = from
  let m
  while ((m = re.exec(masked)) && m.index < to) {
    const bodyOpen = isJava
      ? javaBody(masked, lineOf, m.index, name)
      : jsBody(masked, lineOf, m.index, name)
    if (bodyOpen === null) continue
    const start = lineOf(m.index)
    const close = bodyOpen < 0 ? -1 : matchPair(masked, bodyOpen, '{', '}')
    return { start, end: close < 0 ? start : lineOf(close) }
  }
  return null
}

// 선언이면 본문 `{` 위치, 선언이 아니면 null
function javaBody(masked, lineOf, idx, name) {
  const paren = skipSpace(masked, idx + name.length)
  if (masked[paren] !== '(') return null
  // 앞이 `.`·`=`·`(`·`,`·연산자거나 `new`·`return` 같은 키워드면 호출이다.
  // 반환 타입(`Todo`·`List<Todo>`·`int[]`)이나 줄 시작(`{`·`}`·`;` 뒤)만 선언으로 본다
  const prev = prevToken(masked, idx)
  if (prev.char !== undefined) {
    if (/[\w$]/.test(prev.char)) {
      if (JAVA_CALL_WORDS.has(prev.word)) return null
    } else if (prev.char === '>') {
      if (masked[prev.at - 1] === '-') return null // 람다 `->`
    } else if (!['{', '}', ';', ']'].includes(prev.char)) {
      return null
    }
  }
  // 그 줄이나 다음 3줄 안에서 매개변수 짝 `)` 뒤에 공백·`throws A, B`만 있고 `{`가 나와야 선언이다.
  // `create(x, () -> {`·`create(new Cb() {`·`if (n > create(x)) {` 같은 호출을 거른다 (reviewer)
  const limit = nearEnd(lineOf, idx)
  const close = matchPair(masked, paren, '(', ')', limit)
  if (close < 0) return null
  let i = skipSpace(masked, close + 1)
  const throwsClause = JAVA_THROWS.exec(masked.slice(i, i + 500))
  if (throwsClause) i = skipSpace(masked, i + throwsClause[0].length)
  return i < limit && masked[i] === '{' ? i : null
}

function jsBody(masked, lineOf, idx, name) {
  const after = skipSpace(masked, idx + name.length)
  const prev = prevToken(masked, idx)

  // function create( · async function* create(
  if (
    prev.word === 'function' ||
    (prev.char === '*' && /function\s*\*\s*$/.test(masked.slice(0, idx)))
  ) {
    return masked[after] === '(' ? afterParams(masked, lineOf, after) : null
  }

  // 메서드 축약 create(…) { (줄 앞에는 수식어만, 닫는 괄호 뒤가 { 또는 TS 반환 타입 :)
  if (masked[after] === '(') {
    const lineStart = masked.lastIndexOf('\n', idx - 1) + 1
    if (idx - lineStart > JS_PREFIX_MAX) return null
    if (!JS_METHOD_PREFIX.test(masked.slice(lineStart, idx))) return null
    const close = matchPair(masked, after, '(', ')', nearEnd(lineOf, idx))
    if (close < 0) return null
    const next = skipSpace(masked, close + 1)
    if (masked[next] !== '{' && masked[next] !== ':') return null
    return bodyFrom(masked, lineOf, next, lineOf(idx) + 3)
  }

  // create = (…) => · create = async (…) => · create: function (…) · create: (…) =>
  const op = masked[after]
  const isAssign = op === '=' && masked[after + 1] !== '=' && masked[after + 1] !== '>'
  if (!isAssign && op !== ':') return null
  if (op === ':' && prev.char === '?') return null
  let i = skipSpace(masked, after + 1)
  if (masked.startsWith('async', i) && !/[\w$]/.test(masked[i + 5] ?? ''))
    i = skipSpace(masked, i + 5)
  // create = <T,>(…) => · create = <T extends U>(…) => (TS 제네릭 화살표, #432)
  if (masked[i] === '<') {
    const close = matchPair(masked, i, '<', '>', nearEnd(lineOf, idx))
    if (close < 0) return null
    i = skipSpace(masked, close + 1)
  }
  if (masked.startsWith('function', i) && !/[\w$]/.test(masked[i + 8] ?? '')) {
    const paren = masked.indexOf('(', i)
    return paren < 0 ? null : afterParams(masked, lineOf, paren)
  }
  if (masked[i] === '(') {
    const close = matchPair(masked, i, '(', ')', nearEnd(lineOf, idx))
    if (close < 0) return null
    const arrow = skipSpace(masked, close + 1)
    if (!masked.startsWith('=>', arrow) && masked[arrow] !== ':') return null
    return bodyFrom(masked, lineOf, arrow, lineOf(idx) + 3, true)
  }
  // create = x => {
  const single = /^[A-Za-z_$][\w$]*\s*=>/.exec(masked.slice(i, i + 200))
  return single ? bodyFrom(masked, lineOf, i + single[0].length - 2, lineOf(idx) + 3) : null
}

function afterParams(masked, lineOf, paren) {
  const close = matchPair(masked, paren, '(', ')', nearEnd(lineOf, paren))
  return close < 0 ? null : bodyFrom(masked, lineOf, close + 1, lineOf(paren) + 3)
}

// 매개변수 뒤에서 본문 `{`를 찾는다. 화살표 뒤가 `{`가 아니면(식 본문) 블록 없음(-1).
// `)` 뒤가 `:`이면 TS 반환 타입(`{ x: number }`·`Promise<{ a: 1 }>`)을 먼저 건너뛴다 (#272).
// 반환 타입은 여러 줄로 펼칠 수 있어 줄 수 대신 글자 수(RETURN_TYPE_MAX)로 묶는다
function bodyFrom(masked, lineOf, from, lastLine, arrow = false) {
  let limit = lineOf.endOf(lastLine)
  let i = skipSpace(masked, from)
  if (masked[i] === ':') {
    i = skipReturnType(masked, i + 1, Math.min(masked.length, i + RETURN_TYPE_MAX), arrow)
    if (i < 0) return null
    limit = Math.max(limit, i + 1)
  }
  for (; i < limit; i++) {
    if (masked.startsWith('=>', i)) {
      const next = skipSpace(masked, i + 2)
      return masked[next] === '{' ? next : -1
    }
    if (masked[i] === '{') return i
    if (masked[i] === ';') return null
  }
  return null
}

// 반환 타입 다음(본문 `{` 또는 화살표 `=>`) 오프셋. `<>`·`()`·`[]`·`{}` 깊이를 세고, 깊이 0에서
// 타입을 하나 읽은 뒤 만나는 `{`가 본문이다 (`|`·`&`·함수 타입 `=>` 뒤에는 다시 타입이 온다).
// 화살표 함수(arrow)는 깊이 0의 첫 `=>`가 본문 화살표다. `;`(오버로드 시그니처)나 짝이 깨지면 -1.
// 근사 한계: `v is { a: 1 } {`·`keyof { … }`는 타입의 `{`를 본문으로, `(): () => void => {`는 첫 `=>`를 본문 화살표로 본다
function skipReturnType(masked, from, limit, arrow) {
  if (from < typeScan.failedBefore) return -1
  const at = scanReturnType(masked, from, limit, arrow)
  if (at < 0) typeScan.failedBefore = Math.max(typeScan.failedBefore, -at)
  return at < 0 ? -1 : at
}

// skipReturnType의 본체. 실패하면 멈춘 자리를 음수로 돌려준다
function scanReturnType(masked, i, limit, arrow) {
  let depth = 0
  let needType = true
  for (; i < limit; i++) {
    const c = masked[i]
    if (masked.startsWith('=>', i)) {
      if (depth === 0) {
        if (arrow) return i
        needType = true
      }
      i++
    } else if (c === '{' && depth === 0 && !needType) {
      return i
    } else if ('<({['.includes(c)) {
      if (++depth > RETURN_TYPE_DEPTH) return -i
    } else if ('>)}]'.includes(c)) {
      if (--depth < 0) return -i
      if (depth === 0) needType = false
    } else if (depth === 0) {
      if (c === ';') return -i
      if (c === '|' || c === '&') needType = true
      else if (!/\s/.test(c) || QUOTES.has(typeScan.src[i])) needType = false
    }
  }
  return -limit
}

// ---------- MyBatis XML ----------

function findXml(content, name) {
  const masked = content.replace(/<!--[\s\S]*?(?:-->|$)/g, (m) => m.replace(/[^\r\n]/g, ' '))
  const lineOf = lineIndex(masked)
  const re = new RegExp(
    `<(${XML_TAGS})\\b[^<>]{0,2000}?\\bid\\s*=\\s*(["'])${escapeRegExp(name)}\\2`,
    'g',
  )
  const m = re.exec(masked)
  if (!m) return null
  const start = lineOf(m.index)
  const openEnd = masked.indexOf('>', m.index + m[0].length)
  if (openEnd < 0) return { start, end: start }
  if (masked[openEnd - 1] === '/') return { start, end: lineOf(openEnd) }
  const closeRe = new RegExp(`</${m[1]}\\s*>`, 'g')
  closeRe.lastIndex = openEnd
  const close = closeRe.exec(masked)
  return { start, end: close ? lineOf(close.index) : start }
}
