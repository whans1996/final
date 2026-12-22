import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'
import { OSS_LICENSES } from '@/content/ossLicenses.js'

// /licenses "사용한 소프트웨어·글꼴" 절과 루트 NOTICE의 글꼴 표기 (NU-1a AC-A7). vitest root = frontend
const notice = readFileSync(resolve('../NOTICE'), 'utf8')
const fonts = OSS_LICENSES.filter((item) => item.group === 'font')

// 패키지 → [글꼴 이름, 저장소 주소]
const EXPECTED = {
  // UX-9 (12-21): 본문 Pretendard로 바꿨다 (UX-16에서 장식 글꼴 Jua를 뺐다)
  pretendard: ['Pretendard', 'https://github.com/orioncactus/pretendard'],
  // UX-16 시안(12-23) 화면의 본문 글꼴
  '@fontsource-variable/noto-sans-kr': ['Noto Sans KR', 'https://github.com/notofonts/noto-cjk'],
  '@fontsource/jetbrains-mono': ['JetBrains Mono', 'https://github.com/JetBrains/JetBrainsMono'],
}

describe('글꼴 라이선스 표기 (NU-1a)', () => {
  it('NU1a AC-A7 /licenses 글꼴은 세 줄이고 SIL OFL 1.1·저작권자·저장소 주소가 있다', () => {
    expect(fonts.map((f) => f.name).sort()).toEqual(Object.keys(EXPECTED).sort())
    for (const font of fonts) {
      const [family, url] = EXPECTED[font.name]
      expect(font.license, `${font.name}`).toContain('SIL Open Font License 1.1')
      expect(font.license, `${font.name}`).toContain(family)
      expect(font.license, `${font.name}`).toMatch(/Copyright \d{4}/)
      expect(font.url, `${font.name}`).toBe(url)
    }
  })

  it('NU1a AC-A7 루트 NOTICE에 세 글꼴이 있고 IBM Plex가 없다', () => {
    for (const [name, [family, url]] of Object.entries(EXPECTED)) {
      const line = notice.split('\n').find((l) => l.includes(`\`${name}\``))
      expect(line, `${name}`).toBeTruthy()
      expect(line).toContain(family)
      expect(line).toContain('SIL Open Font License 1.1')
      expect(line).toContain(url)
    }
    expect(notice).not.toMatch(/IBM Plex/)
    expect(OSS_LICENSES.some((item) => /ibm-plex/i.test(item.name))).toBe(false)
  })
})
