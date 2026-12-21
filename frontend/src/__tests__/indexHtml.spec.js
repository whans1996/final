import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

// WP-12b AC29: 봇이 아닌 요청이 받는 SPA index.html에도 기본 설명·OG가 있다 (주소를 모르므로 og:image·og:url은 없다).
// 인라인 테마 스크립트는 바꾸지 않는다 (배포 CSP 해시, deploy.test.mjs AC5)
const html = readFileSync(resolve('index.html'), 'utf8')
const meta = (attr, key) =>
  html.match(new RegExp(`<meta\\s+${attr}="${key}"\\s+content="([^"]+)"`))?.[1] ?? null

describe('index.html 기본 메타 (WP-12b AC29)', () => {
  it('AC29 description·og:title·og:description·og:type이 있고 og:image·og:url은 없다', () => {
    // UX-8 AC46: 문구는 utils/tagline.js 한 줄 (tagline.spec.js가 자세히 본다)
    expect(meta('name', 'description')).toContain('AI가 만든 내 프로젝트')
    expect(meta('property', 'og:title')).toBe(
      '왜이코드 — AI가 만든 내 프로젝트, 면접에서 설명할 수 있게',
    )
    expect(meta('property', 'og:description')).toBe(meta('name', 'description'))
    expect(meta('property', 'og:type')).toBe('website')
    expect(html).not.toMatch(/og:image|og:url/)
  })

  it('AC29 인라인 스크립트는 테마 스크립트 하나 그대로다', () => {
    const inline = [...html.matchAll(/<script>([\s\S]*?)<\/script>/g)]
    expect(inline).toHaveLength(1)
    expect(inline[0][1]).toContain("localStorage.getItem('vibenote.theme')")
  })
})
