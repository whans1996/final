import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import process from 'node:process'
import { describe, expect, it } from 'vitest'
import { compileStyle, parse } from '@vue/compiler-sfc'

// 배경 점 색은 SVG fill 속성의 var()에 맡기지 않고 scoped CSS로 덮는다 (reviewer 권장 4, AC11)
// jsdom 환경에서는 import.meta.url이 file:이 아니라 frontend 폴더(cwd) 기준으로 읽는다
const source = readFileSync(
  resolve(process.cwd(), 'src/components/graph/StructureGraph.vue'),
  'utf8',
)

function compiledCss() {
  const { descriptor } = parse(source)
  return descriptor.styles
    .map(
      (style) =>
        compileStyle({ source: style.content, id: 'data-v-test', scoped: style.scoped }).code,
    )
    .join('\n')
    .replace(/\s+/g, ' ')
}

describe('StructureGraph 스타일 (U-1b AC11)', () => {
  it('AC11 배경 점은 CSS에서 border 토큰으로 칠하고, 템플릿에 pattern-color를 넘기지 않는다', () => {
    expect(compiledCss()).toMatch(
      /\.structure-graph-box\[data-v-test\] \.vue-flow__background circle \{ fill: var\(--color-border\);/,
    )
    expect(source).not.toMatch(/pattern-color=/)
  })
})
