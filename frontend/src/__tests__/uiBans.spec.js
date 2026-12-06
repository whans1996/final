import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'
import { sources, stringsIn, stripComments } from './sourceScan.js'

// WP-12a AC21: UI v2 금지 목록 소스 검사 (확장 계획 2부 "피할 것"·움직임 "넣지 않는 것", frontend/CLAUDE.md "금지 목록").
// class 문자열을 공백으로 나눈 토큰 하나하나를 본다: 변형 접두사(hover:·dark:·group-hover:)를 떼고 남은 유틸리티 이름이
// 금지 이름과 정확히 같아야 걸리므로, 안내 문구 속 단어("animate-spin을 쓰지 않는다")는 걸리지 않는다. 주석은 지운다.

/** 'group-hover:-translate-y-1' → { variants: ['group-hover'], util: '-translate-y-1' } */
function parseToken(token) {
  const parts = token.split(':')
  return { variants: parts.slice(0, -1), util: parts.at(-1) }
}

const isHover = (variants) => variants.some((v) => /(?:^|-)hover$/.test(v))

// [이유, 토큰 판정]
const CLASS_BANS = [
  ['스피너·깜빡이', ({ util }) => /^animate-(?:pulse|bounce|ping|spin)$/.test(util)],
  ['그라데이션 글자', ({ util }) => util === 'bg-clip-text'],
  [
    '들어 올림',
    ({ variants, util }) => isHover(variants) && /^-?(?:translate-[xy]|scale)-/.test(util),
  ],
  ['발광', ({ util }) => /^drop-shadow(?:-|$)/.test(util)],
]

// <style>·CSS 안의 같은 효과
const CSS_BANS = [
  ['발광', /\bdrop-shadow\(/],
  ['그라데이션 글자', /\bbackground-clip\s*:\s*text\b/],
]

// lucide 반짝이 아이콘 (Sparkles·SparklesIcon·LucideSparkles·Sparkle)
const LUCIDE_IMPORT = /import\s*\{([^}]*)\}\s*from\s*['"]lucide-vue-next['"]/g
const SPARKLE = /^(?:Lucide)?Sparkles?(?:Icon)?$/

/** 문자열과 그 안의 문자열까지 (`:class="['a', on && 'animate-spin']"`·`{ 'animate-spin': on }`의 안쪽) */
function nestedStrings(text) {
  return stringsIn(text).flatMap((str) => [str, ...nestedStrings(str)])
}

/** 파일 내용(주석 제거) → 금지 위반 목록 */
function bansIn(text) {
  const hits = []
  for (const str of nestedStrings(text)) {
    for (const token of str.split(/\s+/).filter(Boolean)) {
      const parsed = parseToken(token)
      for (const [why, test] of CLASS_BANS) if (test(parsed)) hits.push(`${why}: ${token}`)
    }
  }
  for (const [why, re] of CSS_BANS) if (re.test(text)) hits.push(`${why}: ${re.source}`)
  for (const [, names] of text.matchAll(LUCIDE_IMPORT)) {
    for (const name of names.split(',').map((n) => n.trim().split(/\s+as\s+/)[0])) {
      if (SPARKLE.test(name)) hits.push(`반짝이 아이콘: ${name}`)
    }
  }
  return hits
}

describe('UI v2 금지 목록 (WP-12a AC21)', () => {
  it('AC21 src(테스트 제외)의 .vue·.js·.css에 금지 클래스·효과·반짝이 아이콘이 하나도 없다', () => {
    const bad = []
    for (const [file, text] of Object.entries(sources(/\.(vue|js|css)$/))) {
      for (const hit of bansIn(text)) bad.push(`${file}: ${hit}`)
    }
    expect(bad).toEqual([])
  })

  it('AC21 검사기: 변형 접두사가 붙은 금지 클래스와 반짝이 아이콘을 잡는다', () => {
    const src = [
      `<span class="size-4 animate-spin rounded-full" />`,
      `<div :class="['motion-safe:animate-pulse']" />`,
      `<h1 class="bg-clip-text">x</h1>`,
      `<a class="hover:-translate-y-0.5 group-hover:scale-105">x</a>`,
      `<img class="drop-shadow-md" />`,
      `import { FileCode, Sparkles as Star } from 'lucide-vue-next'`,
      `.glow { filter: drop-shadow(0 0 4px); }`,
    ].join('\n')
    const hits = bansIn(stripComments(src))
    const expected = [
      'animate-spin',
      'motion-safe:animate-pulse',
      'bg-clip-text',
      'hover:-translate-y-0.5',
      'group-hover:scale-105',
      'drop-shadow-md',
      'Sparkles',
      'drop-shadow\\(',
    ]
    expect(expected.filter((e) => !hits.some((h) => h.endsWith(e)))).toEqual([])
  })

  it('AC21 검사기: 주석과 문구 속 단어, 비슷한 허용 클래스로는 거짓 실패하지 않는다', () => {
    const src = [
      `// animate-spin 스피너를 쓰지 않는다 (WP-12a)`,
      `/* import { Sparkles } from 'lucide-vue-next' */`,
      `<!-- <span class="animate-pulse" /> -->`,
      `const msg = '스피너(animate-spin)를 지웠다'`,
      `<p class="transition-colors scale-100 translate-x-1 hover:bg-primary-soft">x</p>`,
      `<span class="shadow-2 rounded-full">x</span>`,
    ].join('\n')
    expect(bansIn(stripComments(src))).toEqual([])
  })
})

// WP-12b AC6: 랜딩 스크롤 연출(U-1d)을 지웠다 (금지 목록 "모든 구역의 fade-up", 12-05 사용자 결정). GSAP를 다시 들이지 않는다
const GSAP_IMPORT = /(?:\bfrom\s*|\bimport\s*\(?\s*)['"]gsap(?:\/[^'"]*)?['"]/

describe('랜딩 스크롤 연출 제거 (WP-12b AC6)', () => {
  it('AC6 src(테스트 제외)의 어느 파일도 gsap을 정적·동적 import하지 않는다', () => {
    const bad = Object.entries(sources())
      .filter(([, text]) => GSAP_IMPORT.test(text))
      .map(([file]) => file)
    expect(bad).toEqual([])
  })

  it('AC6 검사기: 정적·동적·하위 경로 import를 잡고 문구 속 단어는 지나친다', () => {
    expect(GSAP_IMPORT.test(`import { gsap } from 'gsap'`)).toBe(true)
    expect(GSAP_IMPORT.test(`await import("gsap/ScrollTrigger")`)).toBe(true)
    expect(GSAP_IMPORT.test(`import 'gsap'`)).toBe(true)
    expect(GSAP_IMPORT.test(`const msg = 'gsap 없이 움직인다'`)).toBe(false)
  })

  it('AC6 package.json에 gsap 의존성이 없다', () => {
    const pkg = JSON.parse(readFileSync(resolve('package.json'), 'utf8'))
    expect({ ...pkg.dependencies, ...pkg.devDependencies }).not.toHaveProperty('gsap')
  })

  it('AC6 랜딩에 절 떠오름 표시(data-reveal·data-reveal-item)가 없다', () => {
    const bad = Object.entries(sources())
      .filter(([file, text]) => file.startsWith('views/landing/') && /data-reveal/.test(text))
      .map(([file]) => file)
    expect(bad).toEqual([])
  })
})
