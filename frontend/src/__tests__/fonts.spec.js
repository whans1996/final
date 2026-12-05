import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

// 시연장처럼 네트워크가 없어도 폰트가 빌드 결과물에서 로드되어야 한다 (F-29a AC6).
// 12-05 UV-1로 IBM Plex Sans KR·Mono로 바꿨다 (UV-1 AC5)
const css = readFileSync(resolve('src/assets/main.css'), 'utf8') // vitest root = frontend
const html = readFileSync(resolve('index.html'), 'utf8')
const pkg = JSON.parse(readFileSync(resolve('package.json'), 'utf8'))

describe('폰트 (F-29a, UV-1 IBM Plex)', () => {
  it('UV1 AC5 IBM Plex Sans KR(400·600·700)·Mono(400·600)를 npm 패키지에서 import한다', () => {
    for (const w of [400, 600, 700]) {
      expect(css).toContain(`@import '@fontsource/ibm-plex-sans-kr/${w}.css';`)
    }
    for (const w of [400, 600]) {
      expect(css).toContain(`@import '@fontsource/ibm-plex-mono/${w}.css';`)
    }
    expect(css).toMatch(/--font-sans:\s*'IBM Plex Sans KR'/)
    expect(css).toMatch(/--font-mono:\s*'IBM Plex Mono'/)
  })

  it('UV1 AC5 Pretendard·JetBrains Mono import와 패키지가 없다', () => {
    expect(css).not.toMatch(/pretendard|jetbrains/i)
    const deps = { ...pkg.dependencies, ...pkg.devDependencies }
    expect(Object.keys(deps).filter((d) => /pretendard|jetbrains/i.test(d))).toEqual([])
    expect(deps['@fontsource/ibm-plex-sans-kr']).toBeTruthy()
    expect(deps['@fontsource/ibm-plex-mono']).toBeTruthy()
  })

  it('AC6 외부 CDN에서 폰트·스타일을 받지 않는다', () => {
    expect(css).not.toMatch(/@import\s+(url\()?['"]?(https?:)?\/\//)
    expect(css).not.toMatch(/url\(\s*['"]?(https?:)?\/\//)
    expect(html).not.toMatch(/<link[^>]+href=["'](https?:)?\/\//)
  })
})
