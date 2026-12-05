import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'
import { sources, stringsIn, stripComments } from '@/__tests__/sourceScan.js'

// 토큰 표가 main.css에 그대로 들어 있는지, 기존 변수가 별칭으로 남았는지 본다 (F-29a AC2·AC13).
// 값은 12-05 UV-1 v2(종이·잉크·형광펜)로 바꿨다. 정본은 docs/specs/UV-1-ui-v2-tokens.md 5.2·5.3절
const css = readFileSync(resolve('src/assets/main.css'), 'utf8') // vitest root = frontend

/** `selector { ... }` 블록 하나의 `--name: value` 목록 */
function varsIn(selector) {
  const start = css.indexOf(`${selector} {`)
  expect(start, `${selector} 블록이 없다`).toBeGreaterThanOrEqual(0)
  const body = css.slice(start, css.indexOf('\n}', start))
  return Object.fromEntries(
    [...body.matchAll(/(--[\w*-]+):\s*([^;]+);/g)].map(([, k, v]) => [k, v.trim().toLowerCase()]),
  )
}

const light = varsIn(':root')
const dark = varsIn('.dark')
const theme = varsIn('@theme inline')

// 토큰 이름 → [라이트, 다크] (UV-1 spec 5.2절 표)
const PALETTE = {
  primary: ['#111111', '#f5f5f5'],
  'primary-soft': ['#f5f5f5', '#2a2a2a'],
  accent: ['#111111', '#f5f5f5'],
  highlight: ['#ffe14d', '#ffe14d'],
  'on-highlight': ['#111111', '#111111'],
  'highlight-line': ['#ffe14d', 'rgb(255 225 77 / 0.22)'],
  bg: ['#ffffff', '#111111'],
  surface: ['#ffffff', '#111111'],
  'surface-raised': ['#ffffff', '#1c1c1c'],
  text: ['#111111', '#f5f5f5'],
  'text-muted': ['#5c5c5c', '#a3a3a3'],
  border: ['#e5e5e5', '#2e2e2e'],
  'code-bg': ['#f7f7f7', '#0a0a0a'],
  'code-text': ['#111111', '#e5e5e5'],
  'on-solid': ['#ffffff', '#111111'],
  success: ['#3a7535', '#8fca86'],
  'success-soft': ['#e8f1e3', '#1f3320'],
  warning: ['#a15c07', '#f0b45a'],
  'warning-soft': ['#fbefd9', '#3a2a10'],
  info: ['#33658a', '#8db8d9'],
  'info-soft': ['#e3edf4', '#17293a'],
  danger: ['#b4232c', '#f2867f'],
  'danger-soft': ['#fbe4e2', '#3d1a1a'],
}

function hexLuminance(hex) {
  const [r, g, b] = [1, 3, 5].map((i) => {
    const v = parseInt(hex.slice(i, i + 2), 16) / 255
    return v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4
  })
  return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

function contrast(a, b) {
  const [hi, lo] = [hexLuminance(a), hexLuminance(b)].sort((x, y) => y - x)
  return (hi + 0.05) / (lo + 0.05)
}

describe('디자인 토큰 (F-29a, UV-1 v2 값)', () => {
  it('UV1 AC2 라이트·다크 팔레트가 UV-1 spec 5.2절 값과 같다', () => {
    for (const [name, [l, d]] of Object.entries(PALETTE)) {
      expect(light[`--vn-${name}`], `라이트 --vn-${name}`).toBe(l)
      expect(dark[`--vn-${name}`], `다크 --vn-${name}`).toBe(d)
    }
  })

  it('UV1 AC2 @theme inline이 팔레트(새 on-highlight·highlight-line 포함)를 Tailwind 색 이름으로 연결한다', () => {
    for (const name of Object.keys(PALETTE)) {
      expect(theme[`--color-${name}`], `--color-${name}`).toBe(`var(--vn-${name})`)
    }
  })

  it('AC2 글자·반경·그림자·반응형 토큰이 spec 값이다', () => {
    expect(theme['--text-xs']).toBe('0.75rem')
    expect(theme['--text-sm']).toBe('0.875rem')
    expect(theme['--text-base']).toBe('1rem')
    expect(theme['--text-lg']).toBe('1.25rem')
    expect(theme['--text-xl']).toBe('1.75rem')
    expect(theme['--text-hero']).toBe('var(--vn-text-hero)')
    expect(light['--vn-text-hero']).toBe('2rem')
    expect(css).toMatch(/@media \(width >= 40rem\) \{\s*:root \{\s*--vn-text-hero: 3rem;/)
    expect(theme['--shadow-1']).toBe('var(--vn-shadow-1)')
    expect(theme['--shadow-2']).toBe('var(--vn-shadow-2)')
    expect(theme['--breakpoint-*']).toBe('initial')
    expect(theme['--breakpoint-sm']).toBe('40rem')
    expect(theme['--breakpoint-lg']).toBe('64rem')
    expect(theme['--font-weight-normal']).toBe('400')
    expect(theme['--font-weight-semibold']).toBe('600')
    expect(theme['--font-weight-bold']).toBe('700')
  })

  it('UV1 AC2 기존 변수는 새 토큰을 가리키는 별칭으로 남는다 (--radius 2px)', () => {
    const aliases = varsIn(':root,\n.dark')
    expect(aliases['--color-primary']).toBe('var(--vn-primary)')
    expect(aliases['--color-text']).toBe('var(--vn-text)')
    expect(aliases['--color-text-muted']).toBe('var(--vn-text-muted)')
    expect(aliases['--color-border']).toBe('var(--vn-border)')
    expect(aliases['--color-surface']).toBe('var(--vn-surface)')
    expect(aliases['--color-background']).toBe('var(--vn-bg)')
    expect(aliases['--color-danger']).toBe('var(--vn-danger)')
    expect(aliases['--color-warning']).toBe('var(--vn-warning)')
    expect(aliases['--radius']).toBe('2px')
    for (const n of [1, 2, 3, 4, 6, 8]) expect(aliases[`--space-${n}`]).toBe(`${n * 4}px`)
  })

  it('AC3 preflight 보정이 @layer base에 있다 (제목·링크·목록·클래스 없는 버튼)', () => {
    const base = css.slice(css.indexOf('@layer base {'))
    for (const selector of [
      'h1 {',
      'h2 {',
      'h3 {',
      'a {',
      'ul {',
      'ol {',
      'button:not([class]) {',
    ]) {
      expect(base).toContain(selector)
    }
    expect(base).toMatch(
      /button:not\(\[class\]\) \{[^}]*border: revert;[^}]*background-color: revert;/,
    )
  })

  it('AC3 h4~h6도 굵기를 되돌린다 (개념 카드 본문 소제목)', () => {
    const base = css.slice(css.indexOf('@layer base {'))
    expect(base).toMatch(/h4,\s*h5,\s*h6 \{[^}]*font-weight: 700;/)
  })

  it('AC2 다크 전환은 html.dark 클래스로 한다', () => {
    expect(css).toContain('@custom-variant dark (&:where(.dark, .dark *));')
  })

  it('UV1 AC4 반경은 2px 하나, 카드 그림자는 없고 팝오버·대화상자는 1px 잉크 선이다', () => {
    expect(theme['--radius-*']).toBe('initial')
    expect(theme['--radius-sm']).toBe('2px')
    expect(theme['--radius-md']).toBe('2px')
    // Tailwind가 box-shadow를 여러 겹 목록으로 합치므로 none 대신 투명 그림자(0 0 #0000, shadow-none과 같은 값)
    expect(light['--vn-shadow-1']).toBe('0 0 #0000')
    expect(light['--vn-shadow-2']).toBe('0 0 0 1px var(--vn-text)')
    // 다크는 --vn-text가 뒤집혀 선도 따라 바뀐다. .dark에서 따로 정하지 않는다
    expect(dark['--vn-shadow-1']).toBeUndefined()
    expect(dark['--vn-shadow-2']).toBeUndefined()
  })

  it('UV1 AC3 글자/바탕 쌍이 라이트·다크 모두 WCAG AA 4.5:1을 넘는다', () => {
    const pairs = [
      ['text', 'bg'],
      ['text', 'surface'],
      ['text', 'surface-raised'],
      ['text', 'primary-soft'],
      ['text-muted', 'bg'],
      ['text-muted', 'surface'],
      ['text-muted', 'surface-raised'],
      ['text-muted', 'primary-soft'],
      ['on-highlight', 'highlight'], // 형광펜 위 글자 (F-29a의 text/highlight 대신, UV-1 AC6)
      ['primary', 'bg'],
      ['primary', 'surface'],
      ['primary', 'primary-soft'],
      ['on-solid', 'primary'],
      ['on-solid', 'danger'],
      ['code-text', 'code-bg'],
      ['success', 'success-soft'],
      ['warning', 'warning-soft'],
      ['info', 'info-soft'],
      ['danger', 'danger-soft'],
      ['danger', 'surface'],
    ]
    for (const [mode, vars] of [
      ['라이트', light],
      ['다크', dark],
    ]) {
      for (const [fg, bg] of pairs) {
        const a = vars[`--vn-${fg}`]
        const b = vars[`--vn-${bg}`]
        expect(a, `${mode} --vn-${fg}`).toMatch(/^#[0-9a-f]{6}$/)
        expect(b, `${mode} --vn-${bg}`).toMatch(/^#[0-9a-f]{6}$/)
        expect(contrast(a, b), `${mode} ${fg}/${bg}`).toBeGreaterThanOrEqual(4.5)
      }
    }
  })
})

// ── 움직임 (WP-12a AC4·AC12). 클래스 이름은 A의 WP-5 워크스페이스가 쓴다 ──

/** `selector {` 블록 본문 (중첩 없는 규칙) */
function ruleBody(source, selector) {
  const start = source.indexOf(`${selector} {`)
  expect(start, `${selector} 규칙이 없다`).toBeGreaterThanOrEqual(0)
  return source.slice(start, source.indexOf('}', start))
}

describe('움직임 클래스 (WP-12a)', () => {
  const reduceAt = css.indexOf('@media (prefers-reduced-motion: reduce)')
  const reduce = css.slice(reduceAt, css.indexOf('\n}', reduceAt))

  it('AC12 hl-sweep: highlight-line 바탕이 왼→오로 0.25초 칠해지고 줄마다 --hl-delay만큼 늦는다', () => {
    const body = ruleBody(css, '.hl-sweep')
    expect(body).toContain('var(--color-highlight-line)')
    expect(body).toMatch(/background-repeat:\s*no-repeat/)
    expect(body).toMatch(/animation:\s*vn-hl-sweep 0\.25s ease-out var\(--hl-delay, 0s\) both/)
    expect(css).toMatch(
      /@keyframes vn-hl-sweep \{\s*from \{\s*background-size: 0% 100%;\s*\}\s*to \{\s*background-size: 100% 100%;/,
    )
  })

  it('AC4 움직임 1: 선 칠하기 0.2초(왼쪽 기준), 정거장 0.75→1배 0.18~0.3초, ease-out', () => {
    expect(ruleBody(css, '.motion-rail-fill')).toMatch(
      /animation:\s*vn-rail-fill 0\.2s ease-out both/,
    )
    expect(ruleBody(css, '.motion-rail-fill')).toMatch(/transform-origin:\s*left/)
    const pop = ruleBody(css, '.motion-rail-pop').match(
      /animation:\s*vn-rail-pop (0\.\d+)s ease-out both/,
    )
    expect(Number(pop[1])).toBeGreaterThanOrEqual(0.18)
    expect(Number(pop[1])).toBeLessThanOrEqual(0.3)
    expect(css).toMatch(/@keyframes vn-rail-fill \{\s*from \{\s*transform: scaleX\(0\);/)
    expect(css).toMatch(/@keyframes vn-rail-pop \{\s*from \{\s*transform: scale\(0\.75\);/)
  })

  it('AC4 AC12 동작 줄이기면 움직임 없이 최종 상태다 (형광펜은 칠해진 채로)', () => {
    expect(reduceAt).toBeGreaterThanOrEqual(0)
    for (const cls of ['.hl-sweep', '.motion-rail-fill', '.motion-rail-pop'])
      expect(reduce).toContain(cls)
    expect(reduce).toMatch(/animation:\s*none/)
    expect(reduce).toMatch(/background-size:\s*100% 100%/)
  })
})

// ── 소스 검사 (UV-1 AC6~AC9). 테스트·main.css는 빼고 src의 .vue·.js를 읽는다 ──

// sources()·stripComments()·stringsIn()은 src/__tests__/sourceScan.js (WP-12a uiBans.spec.js와 같이 쓴다).
// 주석의 이슈 번호(#211·#250 …)가 색 리터럴로 잡히지 않게 주석을 지운 내용을 읽는다
const SRC = sources()
// 변형 접두사(dark:·hover:·aria-selected:·data-[state=active]:)와 그라디언트(from·via·to)·투명도(/50)까지 형광펜 바탕으로 본다.
// bg-highlight-line(코드 줄)은 구문 색 글자를 그대로 쓰므로 뺀다
const VARIANTS = String.raw`(?:[\w\-\[\]=&]+:)*`
const HIGHLIGHT_BG = new RegExp(
  String.raw`(?:^|\s)${VARIANTS}(?:bg|from|via|to)-highlight(?:\/\d+)?(?=\s|$)`,
)
const hasClass = (str, cls) => new RegExp(String.raw`(?:^|\s)${VARIANTS}${cls}(?=\s|$)`).test(str)

describe('토큰 사용 (UV-1 소스 검사)', () => {
  it('UV1 AC6 형광펜 바탕과 text-text가 같은 class 문자열에 없다', () => {
    const bad = []
    for (const [file, text] of Object.entries(SRC)) {
      for (const str of stringsIn(text)) {
        if (HIGHLIGHT_BG.test(str) && hasClass(str, 'text-text')) bad.push(`${file}: ${str}`)
      }
    }
    expect(bad).toEqual([])
  })

  it('UV1 AC6 형광펜 바탕 class 문자열에는 text-on-highlight가 함께 있다 (허용 목록 제외)', () => {
    // 글자가 없거나 글자색을 다른 곳에서 정하는 곳: 이유와 함께 적는다
    const ALLOWED = {
      'components/reward/RewardBurst.vue': '폭죽 조각 색 배열. 글자가 없다',
      'views/landing/LandingHero.vue':
        '연출 켜짐이면 칠하면서 글자색을 옮긴다 (조건부 class + GSAP, LandingHero.spec·useLandingMotion.spec)',
    }
    const bad = []
    for (const [file, text] of Object.entries(SRC)) {
      if (file in ALLOWED) continue
      for (const str of stringsIn(text)) {
        if (HIGHLIGHT_BG.test(str) && !hasClass(str, 'text-on-highlight'))
          bad.push(`${file}: ${str}`)
      }
    }
    expect(bad).toEqual([])
    // 지금 형광펜 위 글자가 있는 곳 (spec AC6)
    for (const file of [
      'components/common/BaseBadge.vue',
      'components/concept/ConceptLevelTabs.vue',
      'components/analysis/AnalysisFilesTab.vue',
      'components/challenge/ChallengeProgressNotice.vue',
      'views/dev/ComponentGalleryView.vue',
    ]) {
      const ok = stringsIn(SRC[file]).some(
        (str) => HIGHLIGHT_BG.test(str) && hasClass(str, 'text-on-highlight'),
      )
      expect(ok, `${file}`).toBe(true)
    }
  })

  it('UV1 소스 검사 도우미: 문자열 안의 /*·//는 주석으로 지우지 않고, 변형 접두사의 형광펜도 잡는다', () => {
    expect(SRC['router/index.js']).toContain('export const routes = [')
    expect(stripComments("const a = 'image/*' // 주석\nconst b = '#111' /* x */")).toBe(
      "const a = 'image/*' \nconst b = '#111' ",
    )
    expect(HIGHLIGHT_BG.test('aria-selected:bg-highlight aria-selected:text-text')).toBe(true)
    expect(hasClass('aria-selected:bg-highlight aria-selected:text-text', 'text-text')).toBe(true)
    expect(HIGHLIGHT_BG.test('via-highlight')).toBe(true)
    expect(HIGHLIGHT_BG.test('bg-highlight/50 px-1')).toBe(true)
    expect(HIGHLIGHT_BG.test('bg-highlight-line')).toBe(false)
  })

  it('UV1 AC7 코드 줄 강조는 bg-highlight-line과 --color-highlight-line을 쓴다', () => {
    for (const file of ['components/analysis/CodeViewer.vue', 'components/replay/ShikiCode.vue']) {
      expect(SRC[file], `${file}`).toContain("'bg-highlight-line'")
      expect(SRC[file], `${file}`).not.toContain("'bg-highlight'")
    }
    expect(SRC['components/replay/ShikiCode.vue']).toContain(
      'linear-gradient(var(--color-highlight-line), var(--color-highlight-line))',
    )
  })

  it('UV1 AC8 알림 배지는 bg-danger 위에 text-on-solid를 쓴다 (#354)', () => {
    const badge = stringsIn(SRC['components/notification/NotificationBell.vue']).filter((str) =>
      hasClass(str, 'bg-danger'),
    )
    expect(badge.length).toBeGreaterThan(0)
    for (const str of badge) {
      expect(hasClass(str, 'text-on-solid'), `${str}`).toBe(true)
      expect(hasClass(str, 'text-white'), `${str}`).toBe(false)
    }
  })

  it('UV1 AC9 색 리터럴과 토큰 밖 흰색·검정 클래스가 없다 (허용 목록 제외)', () => {
    const LITERAL =
      /#(?:[0-9a-f]{8}|[0-9a-f]{6}|[0-9a-f]{3,4})\b|\brgba?\(|\bhsla?\(|\boklch\(|\bcolor-mix\(|\[#|\b(?:text|bg|border|fill|stroke|from|to|via|ring|outline|decoration|shadow)-(?:white|black)\b(?:\/\d+)?|\b(?:color|fill|stroke|background(?:-color)?)\s*:\s*(?:white|black)\b/gi
    // 토큰 밖 예외: 이유와 함께 적는다
    const ALLOWED = {
      'bg-black/40': '대화상자 덮개. 라이트·다크 모두 뒤 화면을 같은 정도로 어둡게 한다',
    }
    const bad = []
    for (const [file, text] of Object.entries(SRC)) {
      for (const hit of text.match(LITERAL) ?? []) {
        if (!(hit in ALLOWED)) bad.push(`${file}: ${hit}`)
      }
    }
    expect(bad).toEqual([])
  })
})
