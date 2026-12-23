import { readdirSync, readFileSync, statSync } from 'node:fs'
import { join, relative, resolve } from 'node:path'

// 소스 검사 도우미 (UV-1 tokens.spec.js, WP-12a uiBans.spec.js가 같이 쓴다). vitest root = frontend

// 문자열과 주석을 한 번에 훑어 문자열 안의 `//`(URL)·`/*`(`routes/*.js`·`image/*`)는 주석으로 보지 않는다 (UV-1 PR 리뷰)
const STRING_OR_COMMENT =
  /("(?:\\.|[^"\\\n])*"|'(?:\\.|[^'\\\n])*'|`(?:\\.|[^`\\])*`)|<!--[\s\S]*?-->|\/\*[\s\S]*?\*\/|\/\/.*$/gm

/** 주석(`//`·`/* *\/`·`<!-- -->`)을 지우고 문자열은 남긴다 */
export function stripComments(text) {
  return text.replace(STRING_OR_COMMENT, (match, str) => str ?? '')
}

/** 따옴표·백틱 문자열 하나하나 (class 문자열 단위로 본다) */
export function stringsIn(text) {
  return [...text.matchAll(/(["'`])((?:(?!\1)[^\n\\]|\\.)*)\1/g)].map((m) => m[2])
}

/** src 아래 파일(테스트 폴더 제외) → { 상대 경로: 주석을 지운 내용 }. 기본은 .vue·.js */
export function sources(ext = /\.(vue|js)$/) {
  const out = {}
  const walk = (dir) => {
    for (const name of readdirSync(dir)) {
      const path = join(dir, name)
      if (statSync(path).isDirectory()) {
        if (name !== '__tests__') walk(path)
      } else if (ext.test(name)) {
        out[relative(resolve('src'), path).replaceAll('\\', '/')] = stripComments(
          readFileSync(path, 'utf8'),
        )
      }
    }
  }
  walk(resolve('src'))
  return out
}
