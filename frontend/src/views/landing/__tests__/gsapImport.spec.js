import { readdirSync, readFileSync } from 'node:fs'
import { join, relative, resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

// U-1d AC1: 랜딩은 진입 청크에 정적으로 묶여 있으므로 GSAP는 동적 import로만 받는다.
// 테스트 파일은 vi.mock 등으로 이름을 쓸 수 있어 뺀다.
const SRC = resolve('src') // vitest root = frontend
const STATIC_IMPORT =
  /^\s*import\s[^;]*?from\s+['"]gsap(\/[^'"]*)?['"]|^\s*import\s+['"]gsap(\/[^'"]*)?['"]/m

function sourceFiles(dir) {
  return readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const path = join(dir, entry.name)
    if (entry.isDirectory()) return entry.name === '__tests__' ? [] : sourceFiles(path)
    return /\.(js|vue)$/.test(entry.name) && !entry.name.endsWith('.spec.js') ? [path] : []
  })
}

describe('GSAP 동적 import (U-1d AC1)', () => {
  it('AC1 src의 어느 파일도 gsap을 정적 import하지 않는다', () => {
    const offenders = sourceFiles(SRC)
      .filter((file) => STATIC_IMPORT.test(readFileSync(file, 'utf8')))
      .map((file) => relative(SRC, file))

    expect(offenders).toEqual([])
  })

  it('AC1 useLandingMotion이 gsap과 gsap/ScrollTrigger를 동적 import한다', () => {
    const source = readFileSync(join(SRC, 'views/landing/useLandingMotion.js'), 'utf8')

    expect(source).toMatch(/import\(\s*['"]gsap['"]\s*\)/)
    expect(source).toMatch(/import\(\s*['"]gsap\/ScrollTrigger['"]\s*\)/)
  })
})
