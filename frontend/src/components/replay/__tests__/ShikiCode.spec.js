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
    expect(lines[1].classes()).toContain('bg-highlight')
    expect(lines[0].classes()).not.toContain('bg-highlight')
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
