import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { routeTitle } from '@/router/navigation'
import { TAGLINE, TAGLINE_LEAD, TAGLINE_MARK } from '@/utils/tagline'
import HelpStartView from '@/views/help/HelpStartView.vue'

const read = (rel) => readFileSync(fileURLToPath(new URL(rel, import.meta.url)), 'utf8')
const indexHtml = read('../../../index.html')
const readme = read('../../../../README.md')

function metaContent(html, attr, name) {
  const re = new RegExp(`<meta\\s+${attr}="${name}"\\s+content="([^"]*)"`, 's')
  return html.match(re)?.[1]
}

// UX-8 AC46: 한 줄 문구 "AI가 만든 내 프로젝트, 면접에서 설명할 수 있게"를 모든 첫인상 자리에서 같게
describe('tagline (UX-8 AC46)', () => {
  it('AC46 문구는 "AI가 만든 내 프로젝트, 면접에서 설명할 수 있게" 하나다', () => {
    expect(TAGLINE).toBe('AI가 만든 내 프로젝트, 면접에서 설명할 수 있게')
    expect(`${TAGLINE_LEAD} ${TAGLINE_MARK}`).toBe(TAGLINE)
  })

  it('AC46 index.html의 title·meta description·OG 제목·설명이 같은 문구를 쓴다', () => {
    expect(indexHtml.match(/<title>([^<]*)<\/title>/)[1]).toBe(`왜이코드 · ${TAGLINE}`)
    expect(metaContent(indexHtml, 'name', 'description')).toMatch(new RegExp(`^${TAGLINE}\\.`))
    expect(metaContent(indexHtml, 'property', 'og:title')).toBe(`왜이코드 — ${TAGLINE}`)
    expect(metaContent(indexHtml, 'property', 'og:description')).toBe(
      metaContent(indexHtml, 'name', 'description'),
    )
  })

  it('AC46 랜딩 탭 제목(빈 meta.title)도 같은 문구다', () => {
    expect(routeTitle({ meta: { title: '' } })).toBe(`왜이코드 · ${TAGLINE}`)
  })

  it('AC46 README 첫 소개 줄이 같은 문구로 시작한다', () => {
    const first = readme.split('\n').find((line) => line.startsWith('>'))
    expect(first.startsWith(`> **${TAGLINE}**`)).toBe(true)
  })

  it('AC46 도움말 처음 시작하기 "무엇인가요" 첫 문장이 같은 문구다', () => {
    const wrapper = mount(HelpStartView, {
      global: { plugins: [createPinia()], stubs: { RouterLink: true } },
    })
    const first = wrapper.get('[aria-labelledby="start-what"] p').text()
    expect(first.startsWith(`${TAGLINE}.`)).toBe(true)
    wrapper.unmount()
  })
})
