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

// NU-1a AC-A8: 무한 반복 애니메이션은 빛 점 keyframes(vn-glow-dot·vn-ring) 밖에서 쓰지 않는다 (NU-1 spec 5.4절).
// 화면마다 반복은 선 위를 흐르는 빛 점 하나뿐이다. CSS 규칙·class(animate-[…])·인라인 style·Web Animations(iterations: Infinity)를 본다.
// main.css도 src 안이라 함께 훑는다. 주석·안내 문구 속 단어("infinite")는 animation 선언이 아니면 걸리지 않는다
const INFINITE = /(?<![a-z])infinite(?![a-z])/i // animate-[…_infinite]의 _ 앞뒤도 잡는다
const INFINITE_OK = /(?<![a-z-])vn-(?:glow-dot|ring)(?![a-z-])/

/** 파일 내용(주석 제거) → 허용 목록 밖 무한 반복 */
function infiniteIn(text) {
  const hits = []
  // CSS 규칙 블록 (<style>·.css, 인라인 style 객체도 중괄호 안이다)
  for (const [block] of text.matchAll(/\{[^{}]*\}/g)) {
    if (INFINITE.test(block) && /animation/.test(block) && !INFINITE_OK.test(block))
      hits.push(`CSS: ${block.replace(/\s+/g, ' ').trim()}`)
  }
  for (const str of nestedStrings(text)) {
    // 인라인 style 문자열 ('animation: vn-x 1s infinite')
    if (/\banimation(?:-iteration-count)?\s*:/.test(str)) {
      if (INFINITE.test(str) && !INFINITE_OK.test(str)) hits.push(`style: ${str}`)
      continue
    }
    // class 토큰 (animate-[vn-x_1s_infinite])
    for (const token of str.split(/\s+/)) {
      if (/animate-\[/.test(token) && INFINITE.test(token) && !INFINITE_OK.test(token))
        hits.push(`class: ${token}`)
    }
  }
  for (const [hit] of text.matchAll(/\biterations\s*:\s*Infinity\b/g)) hits.push(`JS: ${hit}`)
  return [...new Set(hits)]
}

describe('무한 반복 허용 목록 (NU-1a AC-A8)', () => {
  it('NU1a AC-A8 src(테스트 제외)의 .vue·.js·.css에 빛 점 keyframes 밖 무한 반복이 없다', () => {
    const bad = []
    for (const [file, text] of Object.entries(sources(/\.(vue|js|css)$/))) {
      for (const hit of infiniteIn(text)) bad.push(`${file}: ${hit}`)
    }
    expect(bad).toEqual([])
  })

  it('NU1a AC-A8 검사기: CSS·class·인라인 style·Web Animations의 무한 반복을 잡는다', () => {
    const cases = [
      `.dot { animation: vn-bob 2s ease infinite; }`,
      `.x { animation-name: vn-bob; animation-iteration-count: infinite; }`,
      `<span class="size-2 animate-[vn-blink_1s_infinite]" />`,
      `<i :style="{ animation: 'vn-bob 1s infinite' }" />`,
      `el.animate(frames, { duration: 900, iterations: Infinity })`,
    ]
    for (const src of cases) expect(infiniteIn(stripComments(src)), `${src}`).not.toEqual([])
  })

  it('NU1a AC-A8 검사기: 빛 점 keyframes·문구 속 단어·infinity 계산은 지나친다', () => {
    const src = [
      `.dot { animation: vn-glow-dot 2.4s var(--vn-ease) infinite; }`,
      `.ring { animation: vn-ring 3s ease-out infinite; }`,
      `<span class="animate-[vn-glow-dot_2s_infinite] size-2" />`,
      `// animation: vn-bob 1s infinite 는 쓰지 않는다`,
      `const msg = '무한 반복(infinite)은 빛 점 하나만'`,
      `.pill { border-radius: calc(infinity * 1px); }`,
      `.once { animation: vn-rail-fill 0.2s ease-out both; }`,
    ].join('\n')
    expect(infiniteIn(stripComments(src))).toEqual([])
  })
})
