// UX-7 AC35·AC36 코드 지도 선 설명: 근거 줄에서 이름표를 뽑고, 선 종류마다 쉬운 문장과 관련 개념을 정한다 (순수 함수).

const HTTP_CALL = /\b(get|post|put|patch|delete)\s*\(\s*[`'"]([^`'"]+)/i
const FETCH_CALL = /\bfetch\s*\(\s*[`'"]([^`'"]+)/
const JS_IMPORT = /^\s*import\s+(?:\{\s*([\w$]+)|([\w$]+))/
const JAVA_IMPORT = /^\s*import\s+(?:static\s+)?[\w.]+\.(\w+)\s*;/
const XML_ID = /<(select|insert|update|delete)\b[^>]*\bid\s*=\s*"([\w$]+)"/
const CALL = /\b([A-Za-z_$][\w$]*)\s*\(/g
const KEYWORDS = new Set([
  'if',
  'for',
  'while',
  'switch',
  'catch',
  'return',
  'new',
  'function',
  'super',
  'this',
])

/**
 * 선 이름표: 근거 줄(from 파일 line번째 줄)에서 호출 이름·HTTP 메서드와 경로를 뽑는다. 못 뽑으면 `L{line}`.
 * @param {string|null|undefined} text 근거 줄 글
 * @param {string} type IMPORT | HTTP | MYBATIS
 * @param {number|null} line
 */
export function edgeLabelFromLine(text, type, line = null) {
  const fallback = line ? `L${line}` : ''
  if (!text) return fallback
  if (type === 'HTTP') {
    const http = HTTP_CALL.exec(text)
    if (http) return `${http[1].toUpperCase()} ${http[2]}`
    const fetch = FETCH_CALL.exec(text)
    if (fetch) return `fetch ${fetch[1]}`
  }
  const xml = XML_ID.exec(text)
  if (xml) return `${xml[2]} (${xml[1].toUpperCase()})`
  const java = JAVA_IMPORT.exec(text)
  if (java) return `${java[1]} 가져옴`
  const js = JS_IMPORT.exec(text)
  if (js) return `${js[1] ?? js[2]} 가져옴`
  for (const m of text.matchAll(CALL)) {
    if (!KEYWORDS.has(m[1])) return `${m[1]}() 호출`
  }
  return fallback
}

/** 선 종류의 쉬운 이름 */
export const EDGE_TYPE_LABELS = {
  IMPORT: '불러 씀',
  HTTP: 'HTTP 호출',
  MYBATIS: 'DB 매퍼',
}

/**
 * "왜 연결됐나" 문장 (UX-7 AC36). 종류마다 정해 둔 틀에 파일 이름과 줄을 넣는다.
 * @param {{type:string, line?:number|null}} edge
 */
export function whySentence(edge, fromName, toName) {
  const at = edge.line ? `${edge.line}번째 줄` : '코드'
  if (edge.type === 'HTTP') {
    return `${fromName}의 ${at}에서 HTTP 요청을 보내고, 그 요청을 ${toName}가 받아 처리해요. 화면과 서버는 이렇게 주소(API)로 이어져요.`
  }
  if (edge.type === 'MYBATIS') {
    return `${fromName}의 ${at}에서 고른 메서드는 ${toName}에 적힌 SQL로 실행돼요. 자바 메서드 이름과 SQL의 id가 짝이에요.`
  }
  return `${fromName}의 ${at}에서 ${toName}를 가져와(import) 그 안의 기능을 불러 써요. ${toName}를 고치면 ${fromName}도 영향을 받아요.`
}

/** 선 종류와 이어지는 개념 카드 검색어 (UX-7 AC36). 카드 목록 `?keyword=`로 간다 */
export const EDGE_CONCEPT = {
  IMPORT: { keyword: '모듈', label: '모듈 import·export' },
  HTTP: { keyword: 'REST', label: 'REST API와 HTTP 메서드' },
  MYBATIS: { keyword: 'MyBatis', label: 'MyBatis 매퍼' },
}
