import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'

const tokenize = vi.fn()
vi.mock('@/composables/useShiki', () => ({ useShiki: () => ({ tokenize }) }))

const { default: ShikiCode } = await import('@/components/replay/ShikiCode.vue')

const CODE = 'class A {\n  void run() {\n  }\n}\n'
const tok = (content, light = '#24292E', dark = '#E1E4E8') => ({
  content,
  htmlStyle: { '--shiki-light': light, '--shiki-dark': dark },
})
const TOKENS = [
  [tok('class', '#D73A49', '#F97583'), tok(' A {')],
  [tok('  '), tok('void', '#D73A49', '#F97583'), tok(' run() {')],
  [tok('  }')],
  [tok('}')],
  [],
]

function deferred() {
  let resolve
  let reject
  const promise = new Promise((res, rej) => {
    resolve = res
    reject = rej
  })
  return { promise, resolve, reject }
}

function mountCode(props = {}) {
  return mount(ShikiCode, {
    props: { content: CODE, path: 'src/A.java', highlight: { start: 2, end: 3 }, ...props },
  })
}

const lineText = (wrapper, n) => wrapper.get(`[data-line="${n}"]`).text().replace(/^\d+/, '')

let scrollTo
beforeEach(() => {
  tokenize.mockReset()
  scrollTo = vi.fn()
  Element.prototype.scrollTo = scrollTo
})
afterEach(() => {
  delete Element.prototype.scrollTo
  vi.restoreAllMocks()
})

describe('ShikiCode 문법 색 (U-1a AC5)', () => {
  it('AC5 CodeViewer와 같은 줄 구조로 그리고 범위 줄을 형광펜으로 칠한다', async () => {
    tokenize.mockResolvedValue(TOKENS)
    const wrapper = mountCode()
    await flushPromises()

    const lines = wrapper.findAll('[data-line]')
    expect(lines).toHaveLength(4) // 파일 끝 줄바꿈의 빈 줄은 그리지 않는다
    expect(lines[0].get('[aria-hidden="true"]').text()).toBe('1')
    expect(lines.map((l) => l.attributes('data-highlighted'))).toEqual([
      undefined,
      'true',
      'true',
      undefined,
    ])
    expect(lines[1].classes()).toContain('bg-highlight-line')
    expect(lines[0].classes()).not.toContain('bg-highlight-line')
    expect(wrapper.get('[role="region"]').classes()).toContain('overflow-auto')
  })

  it('AC5 토큰을 라이트·다크 CSS 변수 색으로 칠한다 (v-html 없이 span)', async () => {
    tokenize.mockResolvedValue(TOKENS)
    const wrapper = mountCode()
    await flushPromises()

    expect(tokenize).toHaveBeenCalledWith(CODE, 'java')
    const keyword = wrapper.findAll('[data-line="1"] [data-token]')[0]
    expect(keyword.text()).toBe('class')
    expect(keyword.attributes('style')).toContain('--shiki-light: #D73A49')
    expect(keyword.attributes('style')).toContain('--shiki-dark: #F97583')
    expect(lineText(wrapper, 2)).toBe('  void run() {')
  })

  it('AC5 모르는 확장자는 Shiki를 부르지 않고 평문으로 그린다', async () => {
    const wrapper = mountCode({ path: 'README.md' })
    await flushPromises()

    expect(tokenize).not.toHaveBeenCalled()
    expect(wrapper.findAll('[data-token]')).toHaveLength(0)
    expect(lineText(wrapper, 1)).toBe('class A {')
  })

  it('AC5 범위 첫 줄을 상자 가운데로 스크롤한다 (animate면 smooth, 아니면 auto)', async () => {
    tokenize.mockResolvedValue(TOKENS)
    mountCode({ animate: true })
    await flushPromises()
    expect(scrollTo).toHaveBeenLastCalledWith(expect.objectContaining({ behavior: 'smooth' }))

    mountCode({ animate: false })
    await flushPromises()
    expect(scrollTo).toHaveBeenLastCalledWith(expect.objectContaining({ behavior: 'auto' }))
  })

  it('AC5 범위가 null이면 형광펜 없이 맨 위로 스크롤한다', async () => {
    tokenize.mockResolvedValue(TOKENS)
    const wrapper = mountCode({ highlight: null })
    await flushPromises()

    expect(wrapper.findAll('[data-highlighted]')).toHaveLength(0)
    expect(scrollTo).toHaveBeenLastCalledWith(expect.objectContaining({ top: 0 }))
  })

  it('AC5 animate면 형광펜 줄에 칠하기 애니메이션 클래스를 단다', async () => {
    tokenize.mockResolvedValue(TOKENS)
    const animated = mountCode({ animate: true })
    const still = mountCode({ animate: false })
    await flushPromises()

    expect(animated.get('[data-line="2"]').classes()).toContain('replay-sweep')
    expect(still.get('[data-line="2"]').classes()).not.toContain('replay-sweep')
  })
})

describe('ShikiCode 불러오기 전·실패 (U-1a AC6)', () => {
  it('AC6 Shiki를 아직 못 불러왔으면 같은 줄 구조의 평문에 형광펜·스크롤은 그대로', async () => {
    const pending = deferred()
    tokenize.mockReturnValue(pending.promise)
    const wrapper = mountCode()
    await flushPromises()

    expect(wrapper.findAll('[data-token]')).toHaveLength(0)
    expect(lineText(wrapper, 2)).toBe('  void run() {')
    expect(wrapper.get('[data-line="2"]').attributes('data-highlighted')).toBe('true')
    expect(scrollTo).toHaveBeenCalled()

    pending.resolve(TOKENS)
    await flushPromises()
    expect(wrapper.findAll('[data-token]').length).toBeGreaterThan(0)
  })

  it('AC6 불러오기에 실패하면 평문으로 두고 에러 문구 없이 콘솔 경고만 1회', async () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => {})
    tokenize.mockRejectedValue(new Error('chunk load failed'))
    const first = mountCode()
    const second = mountCode({ path: 'src/B.java' })
    await flushPromises()

    for (const wrapper of [first, second]) {
      expect(wrapper.findAll('[data-token]')).toHaveLength(0)
      expect(lineText(wrapper, 1)).toBe('class A {')
      expect(wrapper.find('[role="alert"]').exists()).toBe(false)
      expect(wrapper.get('[data-line="2"]').attributes('data-highlighted')).toBe('true')
    }
    expect(warn).toHaveBeenCalledTimes(1)
  })

  it('AC6 내용이 바뀌면 앞 내용의 늦은 토큰을 쓰지 않는다', async () => {
    const slow = deferred()
    tokenize.mockReturnValueOnce(slow.promise).mockResolvedValueOnce([[tok('other')]])
    const wrapper = mountCode()
    await wrapper.setProps({ content: 'other\n', path: 'src/B.java', highlight: null })
    await flushPromises()
    slow.resolve(TOKENS)
    await flushPromises()

    expect(wrapper.findAll('[data-line]')).toHaveLength(1)
    expect(wrapper.get('[data-token]').text()).toBe('other')
  })
})

describe('ShikiCode 머리 주석 접기 (LP-1 AC5)', () => {
  const FOLD_CODE = '/* L1 */\n/* L2 */\nclass A {\n}\n'
  const foldMount = (props = {}) =>
    mountCode({ content: FOLD_CODE, highlight: null, foldLines: 2, ...props })
  const shownLines = (wrapper) =>
    wrapper.findAll('[data-line]').map((l) => l.attributes('data-line'))

  it('AC5 foldLines가 0이면(기본) 접기 버튼 없이 모든 줄을 그린다', async () => {
    tokenize.mockResolvedValue(null)
    const wrapper = mountCode({ content: FOLD_CODE, highlight: null })
    await flushPromises()

    expect(wrapper.find('[data-action="toggle-fold"]').exists()).toBe(false)
    expect(shownLines(wrapper)).toEqual(['1', '2', '3', '4'])
  })

  it('AC5 1~foldLines줄을 한 줄 버튼으로 접고, 원문 줄 번호를 그대로 쓴다', async () => {
    tokenize.mockResolvedValue(null)
    const wrapper = foldMount()
    await flushPromises()

    const toggle = wrapper.get('[data-action="toggle-fold"]')
    expect(toggle.text()).toContain('라이선스 머리 주석 2줄')
    expect(toggle.attributes('aria-expanded')).toBe('false')
    expect(shownLines(wrapper)).toEqual(['3', '4'])
    expect(wrapper.get('[data-line="3"]').get('[aria-hidden="true"]').text()).toBe('3')
  })

  it('AC5 버튼을 누르면 펼치고 다시 누르면 접는다', async () => {
    tokenize.mockResolvedValue(null)
    const wrapper = foldMount()
    await flushPromises()

    await wrapper.get('[data-action="toggle-fold"]').trigger('click')
    expect(wrapper.get('[data-action="toggle-fold"]').attributes('aria-expanded')).toBe('true')
    expect(shownLines(wrapper)).toEqual(['1', '2', '3', '4'])
    expect(lineText(wrapper, 1)).toBe('/* L1 */')

    await wrapper.get('[data-action="toggle-fold"]').trigger('click')
    expect(shownLines(wrapper)).toEqual(['3', '4'])
  })

  it('AC5 형광펜 범위가 접힌 줄과 겹치면 자동으로 펼친다', async () => {
    tokenize.mockResolvedValue(null)
    const wrapper = foldMount({ highlight: { start: 2, end: 3 } })
    await flushPromises()

    expect(wrapper.get('[data-action="toggle-fold"]').attributes('aria-expanded')).toBe('true')
    expect(wrapper.get('[data-line="2"]').attributes('data-highlighted')).toBe('true')

    await wrapper.setProps({ highlight: { start: 3, end: 3 } })
    expect(shownLines(wrapper)).toEqual(['1', '2', '3', '4']) // 범위가 바뀌어도 펼친 채로 둔다
  })

  it('AC5 다른 파일로 바뀌면 다시 접은 상태로 시작한다', async () => {
    tokenize.mockResolvedValue(null)
    const wrapper = foldMount()
    await flushPromises()
    await wrapper.get('[data-action="toggle-fold"]').trigger('click')

    await wrapper.setProps({ content: '/* B1 */\n/* B2 */\nclass B {}\n', path: 'src/B.java' })
    await flushPromises()

    expect(wrapper.get('[data-action="toggle-fold"]').attributes('aria-expanded')).toBe('false')
    expect(shownLines(wrapper)).toEqual(['3'])
  })

  it('WP5_AC13 1,501~3,000줄은 Shiki 없이 평문, 3,001줄 이상은 앞 3,000줄과 안내 한 줄', async () => {
    const big = (n) => Array.from({ length: n }, (_, i) => `l${i + 1}`).join('\n')
    tokenize.mockResolvedValue(null)

    const mid = mountCode({ content: big(1501), highlight: null })
    await flushPromises()
    expect(tokenize).not.toHaveBeenCalled()
    expect(mid.findAll('[data-line]')).toHaveLength(1501)
    expect(mid.find('[data-message="code-window"]').exists()).toBe(false)

    const small = mountCode({ content: big(1500), highlight: null })
    await flushPromises()
    expect(tokenize).toHaveBeenCalledTimes(1)
    expect(small.findAll('[data-line]')).toHaveLength(1500)

    const huge = mountCode({ content: big(3500), highlight: { start: 3400, end: 3401 } })
    await flushPromises()
    const lines = huge.findAll('[data-line]')
    expect(lines[0].attributes('data-line')).toBe('1900')
    expect(lines.at(-1).attributes('data-line')).toBe('3500')
    expect(huge.get('[data-line="3400"]').attributes('data-highlighted')).toBe('true')
    expect(huge.get('[data-message="code-window"]').text()).toBe(
      '1,900~3,500줄만 보여요 (전체 3,500줄)',
    )
  })
})
