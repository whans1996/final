import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

// 시연장처럼 네트워크가 없어도 폰트가 빌드 결과물에서 로드되어야 한다 (F-29a AC6).
// 12-15 NU-1a 새 UI "물음길"로 Noto Sans KR·Space Grotesk·JetBrains Mono로 바꿨다 (NU-1 spec 5.1절)
const css = readFileSync(resolve('src/assets/main.css'), 'utf8') // vitest root = frontend
const html = readFileSync(resolve('index.html'), 'utf8')
const pkg = JSON.parse(readFileSync(resolve('package.json'), 'utf8'))
const deps = { ...pkg.dependencies, ...pkg.devDependencies }

// UX-16 (12-23) 노선도 테마: 본문·제목 Pretendard Variable(가변 굵기, 화면에 나온 글자만 받는 dynamic subset)·코드 JetBrains Mono
const IMPORTS = [
  'pretendard/dist/web/variable/pretendardvariable-dynamic-subset.css',
  '@fontsource/jetbrains-mono/400.css',
  '@fontsource/jetbrains-mono/700.css',
]

describe('폰트 (F-29a, UX-16 노선도)', () => {
  it('UX-16 두 글꼴을 npm 패키지에서 import하고 패키지가 의존성에 있다', () => {
    for (const path of IMPORTS) expect(css).toContain(`@import '${path}';`)
    for (const dep of ['pretendard', '@fontsource/jetbrains-mono'])
      expect(Boolean(deps[dep]) && dep).toBe(dep)
  })

  it('UX-16 글꼴 토큰의 첫 글꼴이 Pretendard Variable·JetBrains Mono이고 장식 글꼴이 없다', () => {
    expect(css).toMatch(/--font-sans:\s*'Pretendard Variable'/)
    expect(css).toMatch(/--font-num:\s*'Pretendard Variable'/)
    expect(css).toMatch(/--font-cute:\s*'Pretendard Variable'/)
    expect(css).not.toMatch(/jua/i)
    expect(css).toMatch(/--font-mono:\s*'JetBrains Mono'/)
  })

  it('UX-9 이전 글꼴(Noto Sans KR·Space Grotesk·IBM Plex)은 import하지 않는다', () => {
    expect(css).not.toMatch(/noto-sans-kr|space-grotesk|ibm-plex/i)
  })

  it('AC6 외부 CDN에서 폰트·스타일을 받지 않는다', () => {
    expect(css).not.toMatch(/@import\s+(url\()?['"]?(https?:)?\/\//)
    expect(css).not.toMatch(/url\(\s*['"]?(https?:)?\/\//)
    expect(html).not.toMatch(/<link[^>]+href=["'](https?:)?\/\//)
  })
})
