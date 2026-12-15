import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

// 시연장처럼 네트워크가 없어도 폰트가 빌드 결과물에서 로드되어야 한다 (F-29a AC6).
// 12-15 NU-1a 새 UI "물음길"로 Noto Sans KR·Space Grotesk·JetBrains Mono로 바꿨다 (NU-1 spec 5.1절)
const css = readFileSync(resolve('src/assets/main.css'), 'utf8') // vitest root = frontend
const html = readFileSync(resolve('index.html'), 'utf8')
const pkg = JSON.parse(readFileSync(resolve('package.json'), 'utf8'))
const deps = { ...pkg.dependencies, ...pkg.devDependencies }

// 패키지 → 굵기 (NU-1 spec 5.1절)
const FONTS = {
  'noto-sans-kr': [400, 500, 700, 800, 900],
  'space-grotesk': [500, 700],
  'jetbrains-mono': [400, 700],
}

describe('폰트 (F-29a, NU-1a 물음길)', () => {
  it('NU1a AC-A5 세 글꼴을 굵기별로 npm 패키지에서 import하고 패키지가 의존성에 있다', () => {
    for (const [name, weights] of Object.entries(FONTS)) {
      for (const w of weights) expect(css).toContain(`@import '@fontsource/${name}/${w}.css';`)
      expect(deps[`@fontsource/${name}`], `@fontsource/${name}`).toBeTruthy()
    }
  })

  it('NU1a AC-A5 글꼴 토큰의 첫 글꼴이 Noto Sans KR·Space Grotesk·JetBrains Mono다', () => {
    expect(css).toMatch(/--font-sans:\s*'Noto Sans KR'/)
    expect(css).toMatch(/--font-num:\s*'Space Grotesk'/)
    expect(css).toMatch(/--font-mono:\s*'JetBrains Mono'/)
  })

  it('NU1a AC-A5 IBM Plex·Pretendard import와 패키지가 없다', () => {
    expect(css).not.toMatch(/ibm-plex|IBM Plex|pretendard/i)
    expect(Object.keys(deps).filter((d) => /ibm-plex|pretendard/i.test(d))).toEqual([])
  })

  it('AC6 외부 CDN에서 폰트·스타일을 받지 않는다', () => {
    expect(css).not.toMatch(/@import\s+(url\()?['"]?(https?:)?\/\//)
    expect(css).not.toMatch(/url\(\s*['"]?(https?:)?\/\//)
    expect(html).not.toMatch(/<link[^>]+href=["'](https?:)?\/\//)
  })
})
