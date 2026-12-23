// 파일 경로의 확장자 → Shiki 언어 이름 (U-1a AC5). 여기 없는 확장자는 null이고 ShikiCode가 색 없이 평문으로 그린다.
// 언어를 더하면 composables/useShiki.js의 LANG_LOADERS에도 한 줄 더한다.
const BY_EXTENSION = {
  java: 'java',
  xml: 'xml',
  js: 'javascript',
  mjs: 'javascript',
  cjs: 'javascript',
  ts: 'typescript',
  vue: 'vue',
  jsx: 'jsx',
  tsx: 'tsx',
  sql: 'sql',
  yml: 'yaml',
  yaml: 'yaml',
  json: 'json',
}

/**
 * @param {string|null} path
 * @returns {string|null}
 */
export function shikiLang(path) {
  if (typeof path !== 'string') return null
  const base = path.split(/[/\\]/).pop() ?? ''
  const dot = base.lastIndexOf('.')
  if (dot <= 0) return null
  return BY_EXTENSION[base.slice(dot + 1).toLowerCase()] ?? null
}
