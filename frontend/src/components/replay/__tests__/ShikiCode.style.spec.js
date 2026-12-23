import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import process from 'node:process'
import { describe, expect, it } from 'vitest'
import { compileStyle, parse } from '@vue/compiler-sfc'

// scoped 컴파일러는 `:global(.dark) .x`를 `.dark`로 바꿔 버린다 (reviewer 지적). 컴파일 결과로 색 규칙을 확인한다
// jsdom 환경에서는 import.meta.url이 file:이 아니라 frontend 폴더(cwd) 기준으로 읽는다
const source = readFileSync(resolve(process.cwd(), 'src/components/replay/ShikiCode.vue'), 'utf8')

function compiledCss() {
  const { descriptor } = parse(source)
  return descriptor.styles
    .map(
      (style) =>
        compileStyle({ source: style.content, id: 'data-v-test', scoped: style.scoped }).code,
    )
    .join('\n')
}

describe('ShikiCode 스타일 (U-1a AC5)', () => {
  it('AC5 UX18 AC1 코드 토큰은 라이트에서 --shiki-light, 다크에서 --shiki-dark 색을 쓴다', () => {
    const css = compiledCss().replace(/\s+/g, ' ')
    expect(css).toMatch(/(^|\}|\*\/) ?\.shiki-token\[data-v-test\] \{ color: var\(--shiki-light\);/)
    expect(css).toMatch(/\.dark \.shiki-token \{ color: var\(--shiki-dark\);/)
  })
})
