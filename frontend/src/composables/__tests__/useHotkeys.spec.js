import { afterEach, describe, expect, it, vi } from 'vitest'
import { effectScope } from 'vue'
import { isMac, registeredHotkeys, useHotkeys } from '@/composables/useHotkeys'

const scopes = []
function register(handlers, options) {
  const scope = effectScope()
  scope.run(() => useHotkeys(handlers, options))
  scopes.push(scope)
  return scope
}

function press(key, init = {}, target = document.body) {
  const event = new KeyboardEvent('keydown', { key, bubbles: true, cancelable: true, ...init })
  target.dispatchEvent(event)
  return event
}

function setPlatform(platform) {
  vi.spyOn(navigator, 'platform', 'get').mockReturnValue(platform)
}

afterEach(() => {
  scopes.splice(0).forEach((s) => s.stop())
  vi.restoreAllMocks()
  document.body.innerHTML = ''
})

// WP-12a AC13: 화면 단축키
describe('useHotkeys (WP-12a AC13)', () => {
  it('AC13 등록한 키를 누르면 처리기를 부르고 기본 동작을 막는다', () => {
    const prev = vi.fn()
    const next = vi.fn()
    register({ '[': prev, ArrowRight: next })
    const event = press('[')
    expect(prev).toHaveBeenCalledTimes(1)
    expect(event.defaultPrevented).toBe(true)
    press('ArrowRight')
    expect(next).toHaveBeenCalledTimes(1)
    expect(press('x').defaultPrevented).toBe(false)
  })

  it('AC13 Mod+k는 맥에서 ⌘K, 그 밖에서 Ctrl+K이고, 한 글자 k는 조합 키와 같이 눌리면 부르지 않는다', () => {
    const open = vi.fn()
    const plain = vi.fn()
    register({ 'Mod+k': open, k: plain })

    setPlatform('Win32')
    press('k', { ctrlKey: true })
    press('k', { metaKey: true })
    expect(open).toHaveBeenCalledTimes(1)
    expect(plain).not.toHaveBeenCalled()

    setPlatform('MacIntel')
    press('K', { metaKey: true })
    expect(open).toHaveBeenCalledTimes(2)
    press('k')
    expect(plain).toHaveBeenCalledTimes(1)
  })

  it('AC13 입력창에 포커스가 있으면 한 글자·화살표는 무시하고 Mod 조합과 Esc만 받는다', () => {
    setPlatform('Win32')
    const handlers = { '[': vi.fn(), ArrowRight: vi.fn(), 'Mod+k': vi.fn(), Escape: vi.fn() }
    register(handlers)
    document.body.innerHTML =
      '<input id="i"><textarea id="t"></textarea><select id="s"></select><div id="c" contenteditable="true"><b id="cb">x</b></div>'
    for (const id of ['i', 't', 's', 'cb']) {
      const el = document.getElementById(id)
      press('[', {}, el)
      press('ArrowRight', {}, el)
      press('k', { ctrlKey: true }, el)
      press('Escape', {}, el)
    }
    expect(handlers['['].mock.calls).toHaveLength(0)
    expect(handlers.ArrowRight.mock.calls).toHaveLength(0)
    expect(handlers['Mod+k'].mock.calls).toHaveLength(4)
    expect(handlers.Escape.mock.calls).toHaveLength(4)
  })

  it('AC13 IME 조합 중(isComposing)이면 무시한다', () => {
    const fn = vi.fn()
    register({ ']': fn })
    press(']', { isComposing: true })
    expect(fn).not.toHaveBeenCalled()
  })

  it('AC13 화면(scope)을 떠나면 해제되고, 같은 키는 나중에 등록한 쪽이 받는다', () => {
    const page = vi.fn()
    const modal = vi.fn()
    register({ Escape: page })
    const top = register({ Escape: modal })
    press('Escape')
    expect(modal).toHaveBeenCalledTimes(1)
    expect(page).not.toHaveBeenCalled()
    top.stop()
    press('Escape')
    expect(page).toHaveBeenCalledTimes(1)
    expect(modal).toHaveBeenCalledTimes(1)
  })

  it('AC13 isMac은 userAgentData가 있으면 그것을 본다', () => {
    setPlatform('Win32')
    expect(isMac()).toBe(false)
    vi.stubGlobal('navigator', {
      ...navigator,
      platform: 'Win32',
      userAgentData: { platform: 'macOS' },
    })
    expect(isMac()).toBe(true)
    vi.unstubAllGlobals()
  })
})

// WP-12a AC14: 등록 목록 (WP-12b `?` 도움말이 그린다)
describe('registeredHotkeys (WP-12a AC14)', () => {
  it('AC14 label을 준 살아 있는 등록의 키·설명 목록을 주고, 떠난 화면은 빠진다', () => {
    const steps = register({ '[': vi.fn(), ']': vi.fn() }, { label: '이전·다음 단계' })
    register({ 'Mod+k': vi.fn() }, { label: '명령창 열기' })
    register({ x: vi.fn() }) // label 없으면 목록에 없다
    expect(registeredHotkeys()).toEqual([
      { label: '이전·다음 단계', keys: ['[', ']'] },
      { label: '명령창 열기', keys: ['Mod+k'] },
    ])
    steps.stop()
    expect(registeredHotkeys()).toEqual([{ label: '명령창 열기', keys: ['Mod+k'] }])
  })
})
