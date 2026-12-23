import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

// 시연장처럼 네트워크가 없어도 폰트가 빌드 결과물에서 로드되어야 한다 (F-29a AC6).
// 12-15 NU-1a 새 UI "물음길"로 Noto Sans KR·Space Grotesk·JetBrains Mono로 바꿨다 (NU-1 spec 5.1절)
const css = readFileSync(resolve('src/assets/main.css'), 'utf8') // vitest root = frontend
const html = readFileSync(resolve('index.html'), 'utf8')
const pkg = JSON.parse(readFileSync(resolve('package.json'), 'utf8'))
const deps = { ...pkg.dependencies, ...pkg.devDependencies }

// UX-9 (12-21) 왜이코드 길: 본문 Pretendard Variable(가변 굵기, 화면에 나온 글자만 받는 dynamic subset)·코드 JetBrains Mono.
// UX-17 (12-23): 포인트 글꼴 Jua를 뺐다
const IMPORTS = [
  'pretendard/dist/web/variable/pretendardvariable-dynamic-subset.css',
  '@fontsource/jetbrains-mono/400.css',
  '@fontsource/jetbrains-mono/700.css',
]

describe('폰트 (F-29a, UX-9 왜이코드 길)', () => {
  it('UX-17 두 글꼴을 npm 패키지에서 import하고 패키지가 의존성에 있다', () => {
    for (const path of IMPORTS) expect(css).toContain(`@import '${path}';`)
    for (const dep of ['pretendard', '@fontsource/jetbrains-mono'])
      expect(Boolean(deps[dep]) && dep).toBe(dep)
  })

  it('UX-9 글꼴 토큰의 첫 글꼴이 Pretendard Variable·JetBrains Mono다', () => {
    expect(css).toMatch(/--font-sans:\s*'Pretendard Variable'/)
    expect(css).toMatch(/--font-num:\s*'Pretendard Variable'/)
    expect(css).toMatch(/--font-mono:\s*'JetBrains Mono'/)
  })

  it('UX-9 이전 글꼴(Noto Sans KR·Space Grotesk·IBM Plex·Jua)은 import하지 않는다', () => {
    expect(css).not.toMatch(/noto-sans-kr|space-grotesk|ibm-plex|jua/i)
    expect(deps['@fontsource/jua']).toBeUndefined()
  })

  it('AC6 외부 CDN에서 폰트·스타일을 받지 않는다', () => {
    expect(css).not.toMatch(/@import\s+(url\()?['"]?(https?:)?\/\//)
    expect(css).not.toMatch(/url\(\s*['"]?(https?:)?\/\//)
    expect(html).not.toMatch(/<link[^>]+href=["'](https?:)?\/\//)
  })
})
