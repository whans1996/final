import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'
import { sources, stringsIn, stripComments } from '@/__tests__/sourceScan.js'

// 토큰 표가 main.css에 그대로 들어 있는지, 기존 변수가 별칭으로 남았는지 본다 (F-29a AC2·AC13).
// 값은 12-15 NU-1a 새 UI "물음길"로 바꿨다. 정본은 docs/specs/NU-1-new-ui-question-path.md 5.2·5.3절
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
const aliases = varsIn(':root,\n.dark')
const theme = varsIn('@theme inline')

// 토큰 이름 → [라이트, 다크] (NU-1 spec 5.2절 표. "NU-1a에서 정함" 값은 대비 검사를 통과하게 정해 표에 적었다)
const PALETTE = {
  // UX-18 (12-23) 시안 값. 정본은 main.css (docs/specs/UX-18-way-map-ui.md)
  primary: ['#1f46f0', '#9db2ff'],
  'primary-pressed': ['#14308f', '#c2cfff'],
  'primary-soft': ['#eef2ff', '#1d2f66'],
  accent: ['#ff6a2b', '#ff7d45'],
  'path-glow': ['#ffb08a', '#ffb08a'],
  highlight: ['#ffe8dc', '#47281b'],
  'on-highlight': ['#10262e', '#ffd9c7'],
  'highlight-line': ['#ffe8dc', '#47281b'],
  bg: ['#ffffff', '#101d23'],
  'card-line': ['#dbe3e6', '#314751'],
  surface: ['#ffffff', '#18292f'],
  'surface-raised': ['#ffffff', '#1b2d34'],
  text: ['#10262e', '#eaf1f3'],
  'text-muted': ['#4c616a', '#a9bac1'],
  border: ['#e3e9eb', '#263a43'],
  'border-input': ['#7f929a', '#6d828b'],
  'code-bg': ['#f3f6f7', '#22363e'],
  'code-text': ['#10262e', '#eaf1f3'],
  'on-solid': ['#ffffff', '#10262e'],
  success: ['#17664c', '#7fd8b0'],
  'success-soft': ['#dff3e9', '#173d30'],
  warning: ['#6b4a00', '#ffd98a'],
  'warning-soft': ['#fff3cf', '#453811'],
  info: ['#1c3fd0', '#a9bbff'],
  'info-soft': ['#e3e9ff', '#24377a'],
  danger: ['#a32b00', '#ff9b78'],
  'danger-soft': ['#ffe9de', '#4d2115'],
}

// 같은 뜻의 짝: 새 이름 → 기존 이름 (var() 별칭이라 값이 늘 같다, AC-A2)
const SAME_AS = {
  evidence: 'primary',
  pen: 'danger',
  ok: 'success',
  'surface-2': 'code-bg',
}

/** 모드의 --vn-<name> 값 (별칭이면 가리키는 토큰의 값) */
function resolveVar(vars, name) {
  return vars[`--vn-${SAME_AS[name] ?? name}`]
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

describe('디자인 토큰 (F-29a 구조, NU-1a 물음길 값)', () => {
  it('NU1a AC-A2 라이트·다크 팔레트가 정해 둔 값과 같다 (UX18 AC1)', () => {
    for (const [name, [l, d]] of Object.entries(PALETTE)) {
      expect(light[`--vn-${name}`], `라이트 --vn-${name}`).toBe(l)
      expect(dark[`--vn-${name}`], `다크 --vn-${name}`).toBe(d)
    }
  })

  it('NU1a AC-A2 @theme inline이 팔레트와 새 이름을 Tailwind 색 이름으로 연결한다', () => {
    for (const name of [...Object.keys(PALETTE), ...Object.keys(SAME_AS)]) {
      expect(theme[`--color-${name}`], `--color-${name}`).toBe(`var(--vn-${name})`)
    }
  })

  it('NU1a AC-A2 같은 뜻의 짝(evidence·pen·ok·surface-2)은 기존 토큰을 가리키는 var() 별칭이다', () => {
    for (const [name, base] of Object.entries(SAME_AS)) {
      expect(aliases[`--vn-${name}`], `--vn-${name}`).toBe(`var(--vn-${base})`)
      // 라이트·다크 블록에서 따로 값을 주면 짝이 어긋날 수 있다
      expect(light[`--vn-${name}`], `라이트 --vn-${name}`).toBeUndefined()
      expect(dark[`--vn-${name}`], `다크 --vn-${name}`).toBeUndefined()
    }
  })

  it('NU1a AC-A6 글자 크기·줄 간격·굵기·반응형 토큰이 spec 5.3절 값이다', () => {
    const TEXT = {
      xs: ['0.9375rem', '1.5'],
      sm: ['1rem', '1.55'],
      base: ['1.125rem', '1.65'],
      lg: ['1.375rem', '1.4'],
      xl: ['1.75rem', '1.3'],
      '2xl': ['2.5rem', '1.25'],
    }
    for (const [name, [size, lh]] of Object.entries(TEXT)) {
      expect(theme[`--text-${name}`], `--text-${name}`).toBe(size)
      expect(theme[`--text-${name}--line-height`], `--text-${name}--line-height`).toBe(lh)
    }
    // UX-17: 제목은 굵고 촘촘하게 (xl 800, 2xl 900)
    expect(theme['--text-xl--font-weight']).toBe('800')
    expect(theme['--text-xl--letter-spacing']).toBe('-0.03em')
    expect(theme['--text-2xl--font-weight']).toBe('900')
    expect(theme['--text-2xl--letter-spacing']).toBe('-0.045em')
    // 히어로: 640 미만 48px, 이상 80px. 줄 1.08, 900, 자간 −0.03em
    expect(theme['--text-hero']).toBe('var(--vn-text-hero)')
    expect(light['--vn-text-hero']).toBe('3rem')
    expect(css).toMatch(/@media \(width >= 40rem\) \{\s*:root \{\s*--vn-text-hero: 5rem;/)
    expect(theme['--text-hero--line-height']).toBe('1.08')
    expect(theme['--text-hero--font-weight']).toBe('900')
    expect(theme['--text-hero--letter-spacing']).toBe('-0.05em')

    expect(theme['--font-weight-*']).toBe('initial')
    expect(theme['--font-weight-normal']).toBe('400')
    expect(theme['--font-weight-medium']).toBe('500')
    expect(theme['--font-weight-semibold']).toBe('700')
    expect(theme['--font-weight-bold']).toBe('800')
    expect(theme['--font-weight-black']).toBe('900')

    expect(theme['--breakpoint-*']).toBe('initial')
    expect(theme['--breakpoint-sm']).toBe('40rem')
    expect(theme['--breakpoint-lg']).toBe('64rem')
  })

  it('NU1a AC-A6 본문은 base 18px·줄 1.65로 그린다', () => {
    const body = css.slice(css.indexOf('@layer base {'))
    expect(body).toMatch(/body \{[^}]*font-size: var\(--text-base\);[^}]*line-height: 1\.65;/)
  })

  it('UX-9 font-num은 Pretendard에 고정폭 숫자(tabular-nums)다', () => {
    expect(theme['--font-num']).toMatch(/^'pretendard variable'/)
    expect(css).toMatch(/@utility font-num \{[^}]*font-variant-numeric: tabular-nums;/)
  })

  it('NU1a AC-A6 움직임 토큰이 spec 5.3절 값이다', () => {
    expect(light['--vn-ease']).toBe('cubic-bezier(0.16, 1, 0.3, 1)') // spec .16,1,.3,1 (Prettier 표기)
    expect(light['--vn-dur-enter']).toBe('1.2s')
    expect(light['--vn-dur-ui']).toBe('0.35s')
    expect(light['--vn-dur-draw']).toBe('0.42s')
  })

  it('UV1 AC2 기존 변수는 새 토큰을 가리키는 별칭으로 남는다 (NU1a AC-A4 --radius 10px)', () => {
    expect(aliases['--color-primary']).toBe('var(--vn-primary)')
    expect(aliases['--color-text']).toBe('var(--vn-text)')
    expect(aliases['--color-text-muted']).toBe('var(--vn-text-muted)')
    expect(aliases['--color-border']).toBe('var(--vn-border)')
    expect(aliases['--color-surface']).toBe('var(--vn-surface)')
    expect(aliases['--color-background']).toBe('var(--vn-bg)')
    expect(aliases['--color-danger']).toBe('var(--vn-danger)')
    expect(aliases['--color-warning']).toBe('var(--vn-warning)')
    expect(aliases['--radius']).toBe('10px')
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

  it('NU1a AC-A5 코드 블록은 고정폭 글꼴에 합자를 끈다', () => {
    const base = css.slice(css.indexOf('@layer base {'))
    expect(base).toMatch(
      /code,\s*kbd,\s*pre,\s*samp \{[^}]*font-family: var\(--font-mono\);[^}]*font-variant-ligatures: none;/,
    )
  })

  it('AC2 다크 전환은 html.dark 클래스로 한다', () => {
    expect(css).toContain('@custom-variant dark (&:where(.dark, .dark *));')
  })

  it('UX18 AC1 반경은 sm 16·md 18·full 999, 카드 그림자는 없고 떠 있는 판만 그림자·다크는 선이다', () => {
    expect(theme['--radius-*']).toBe('initial')
    expect(theme['--radius-sm']).toBe('16px')
    expect(theme['--radius-md']).toBe('18px')
    expect(theme['--radius-full']).toBe('999px')
    expect(theme['--shadow-*']).toBe('initial')
    expect(theme['--shadow-1']).toBe('var(--vn-shadow-1)')
    expect(theme['--shadow-2']).toBe('var(--vn-shadow-2)')
    expect(theme['--shadow-sticker']).toBeUndefined()
    expect(light['--vn-shadow-1']).toBe('0 0 #0000')
    expect(light['--vn-shadow-2']).toBe('0 24px 60px -18px rgb(16 38 46 / 0.45)')
    // 다크 카드는 그림자 없음. Tailwind가 box-shadow를 여러 겹 목록으로 합치므로 none 대신 투명 그림자(shadow-none과 같은 값)
    expect(dark['--vn-shadow-1']).toBe('0 0 #0000')
    expect(dark['--vn-shadow-2']).toBe('0 0 0 1px var(--vn-border-input)')
  })

  it('UX17 AC1 주황 버튼·연주황 메뉴·밤 코드 창 위 글자도 4.5:1을 넘고, 칸 바탕(field)은 놓인 곳에 따라 바뀐다', () => {
    const low = ['way', 'way-pressed', 'peach', 'mint', 'sky', 'lav', 'pink'].filter(
      (bg) => !(contrast(light['--vn-on-way'], light[`--vn-${bg}`]) >= 4.5),
    )
    expect(low).toEqual([])
    for (const vars of [light, dark])
      expect(contrast(vars['--vn-text'], vars['--vn-way-soft'])).toBeGreaterThanOrEqual(4.5)
    for (const fg of ['night-text', 'night-muted'])
      expect(contrast(light[`--vn-${fg}`], light['--vn-night'])).toBeGreaterThanOrEqual(4.5)
    expect(css).toMatch(/\.bg-surface,\s*\.bg-surface-raised \{\s*--vn-field: var\(--vn-code-bg\);/)
    expect(css).toMatch(/\.bg-field > \* \{\s*--vn-field: var\(--vn-surface\);/)
  })

  it('NU1a AC-A3 글자/바탕 쌍이 라이트·다크 모두 WCAG AA 4.5:1을 넘는다', () => {
    const pairs = [
      ['text', 'bg'],
      ['text', 'surface'],
      ['text', 'surface-2'],
      ['text', 'surface-raised'],
      ['text', 'primary-soft'],
      ['text-muted', 'bg'],
      ['text-muted', 'surface'],
      ['text-muted', 'surface-2'],
      ['text-muted', 'surface-raised'],
      ['text-muted', 'primary-soft'],
      ['on-highlight', 'highlight'], // 형광펜 위 글자 (UV-1 AC6)
      ['on-solid', 'primary'],
      ['on-solid', 'primary-pressed'],
      ['on-solid', 'danger'],
      ['evidence', 'bg'],
      ['evidence', 'surface'],
      ['evidence', 'primary-soft'],
      ['pen', 'bg'],
      ['pen', 'surface'],
      ['ok', 'bg'],
      ['ok', 'surface'],
      ['code-text', 'code-bg'],
      ['success', 'success-soft'],
      ['warning', 'warning-soft'],
      ['info', 'info-soft'],
      ['danger', 'danger-soft'],
    ]
    for (const [mode, vars] of [
      ['라이트', light],
      ['다크', dark],
    ]) {
      for (const [fg, bg] of pairs) {
        const a = resolveVar(vars, fg)
        const b = resolveVar(vars, bg)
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
    expect(body).toContain('var(--vn-highlight-line)')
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
    // (NU-1f에서 색종이 RewardBurst를 지워 지금은 비어 있다)
    const ALLOWED = {}
    const bad = []
    for (const [file, text] of Object.entries(SRC)) {
      if (file in ALLOWED) continue
      for (const str of stringsIn(text)) {
        if (HIGHLIGHT_BG.test(str) && !hasClass(str, 'text-on-highlight'))
          bad.push(`${file}: ${str}`)
      }
    }
    expect(bad).toEqual([])
    // 지금 형광펜 위 글자가 있는 곳 (spec AC6. ChallengeProgressNotice는 NU-1h에서 형광펜 배지 대신 초록 펜 동그라미)
    for (const file of [
      'components/common/BaseBadge.vue',
      // UX-17: 카드 수준 탭의 "내 수준"은 형광펜 대신 BaseBadge(primary)를 쓴다
      'components/analysis/AnalysisFilesTab.vue',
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

  it('UV1 AC7 코드 줄 강조는 bg-highlight-line과 --vn-highlight-line을 쓴다 (밤 코드 창이 바꾼 값이 먹게, UX-17)', () => {
    for (const file of ['components/analysis/CodeViewer.vue', 'components/replay/ShikiCode.vue']) {
      expect(SRC[file], `${file}`).toContain("'bg-highlight-line'")
      expect(SRC[file], `${file}`).not.toContain("'bg-highlight'")
    }
    expect(SRC['components/replay/ShikiCode.vue']).toContain(
      'linear-gradient(var(--vn-highlight-line), var(--vn-highlight-line))',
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

  it('NU1a AC-A3 장식·선 색(path-glow·border·border-input)은 글자 색으로 쓰지 않는다', () => {
    const DECOR_TEXT = new RegExp(
      String.raw`(?:^|\s)${VARIANTS}text-(?:path-glow|border|border-input)(?:\/\d+)?(?=\s|$)`,
    )
    const bad = []
    for (const [file, text] of Object.entries(SRC)) {
      for (const str of stringsIn(text)) if (DECOR_TEXT.test(str)) bad.push(`${file}: ${str}`)
    }
    expect(bad).toEqual([])
    // 검사기 자체: 변형 접두사·투명도까지 잡고, 비슷한 다른 토큰은 지나친다
    expect(DECOR_TEXT.test('dark:text-path-glow')).toBe(true)
    expect(DECOR_TEXT.test('px-1 text-border/50')).toBe(true)
    expect(DECOR_TEXT.test('text-border-input')).toBe(true)
    expect(DECOR_TEXT.test('border-border text-text-muted')).toBe(false)
  })
})
