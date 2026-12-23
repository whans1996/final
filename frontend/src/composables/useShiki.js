// Shiki 문법 색 (U-1a AC5·AC6·AC14). 흐름 재생을 처음 열 때만 동적 import로 불러와 모듈 단위로 재사용한다.
// shiki/core + JavaScript 정규식 엔진(WASM 없음) + 쓰는 언어·테마만 개별 import해서 번들을 작게 둔다.
// 불러오기에 실패하면 다음 호출 때 다시 시도한다 (캐시를 비운다). 실패 처리(평문·경고)는 부르는 쪽이 한다.
// 언어를 더하면 utils/shikiLang.js에도 한 줄 더한다.

const LANG_LOADERS = {
  java: () => import('shiki/langs/java.mjs'),
  xml: () => import('shiki/langs/xml.mjs'),
  javascript: () => import('shiki/langs/javascript.mjs'),
  typescript: () => import('shiki/langs/typescript.mjs'),
  vue: () => import('shiki/langs/vue.mjs'),
  jsx: () => import('shiki/langs/jsx.mjs'),
  tsx: () => import('shiki/langs/tsx.mjs'),
  sql: () => import('shiki/langs/sql.mjs'),
  yaml: () => import('shiki/langs/yaml.mjs'),
  json: () => import('shiki/langs/json.mjs'),
}

export const SHIKI_THEMES = { light: 'github-light', dark: 'github-dark' }

let highlighterPromise = null
const languagePromises = new Map()

function loadHighlighter() {
  highlighterPromise ??= (async () => {
    const [{ createHighlighterCore }, { createJavaScriptRegexEngine }] = await Promise.all([
      import('shiki/core'),
      import('shiki/engine/javascript'),
    ])
    return createHighlighterCore({
      themes: [import('shiki/themes/github-light.mjs'), import('shiki/themes/github-dark.mjs')],
      langs: [],
      engine: createJavaScriptRegexEngine(),
    })
  })().catch((error) => {
    highlighterPromise = null
    throw error
  })
  return highlighterPromise
}

function loadLanguage(highlighter, lang) {
  if (!languagePromises.has(lang)) {
    const promise = highlighter.loadLanguage(LANG_LOADERS[lang]()).catch((error) => {
      languagePromises.delete(lang)
      throw error
    })
    languagePromises.set(lang, promise)
  }
  return languagePromises.get(lang)
}

/**
 * 코드를 줄별 토큰으로 나눈다. 토큰의 htmlStyle에 `--shiki-light`·`--shiki-dark` 색이 들어 있다.
 * @param {string} code
 * @param {string} lang utils/shikiLang.js가 돌려준 언어
 * @returns {Promise<Array<Array<{ content: string, htmlStyle?: Record<string, string> }>> | null>}
 *   모르는 언어면 null
 */
async function tokenize(code, lang) {
  if (!LANG_LOADERS[lang]) return null
  const highlighter = await loadHighlighter()
  await loadLanguage(highlighter, lang)
  return highlighter.codeToTokens(code, { lang, themes: SHIKI_THEMES, defaultColor: false }).tokens
}

export function useShiki() {
  return { tokenize }
}
