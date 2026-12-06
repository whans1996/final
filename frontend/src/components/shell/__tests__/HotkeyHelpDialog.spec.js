import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { effectScope, nextTick } from 'vue'
import HotkeyHelpDialog from '@/components/shell/HotkeyHelpDialog.vue'
import { useHotkeys } from '@/composables/useHotkeys'
import { hotkeyHelpOpen } from '@/composables/useShellDialogs'

let wrapper
function mountHelp() {
  wrapper = mount(HotkeyHelpDialog, { attachTo: document.body })
  return wrapper
}

const press = (key, init = {}, target = document.activeElement ?? document.body) =>
  target.dispatchEvent(
    new KeyboardEvent('keydown', { key, bubbles: true, cancelable: true, ...init }),
  )
const dialog = () => document.querySelector('[role="dialog"]')
const rows = () =>
  [...dialog().querySelectorAll('tbody tr')].map((tr) => ({
    keys: [...tr.querySelectorAll('kbd[aria-hidden="true"]')].map((k) =>
      k.textContent.replace(/\s+/g, ' ').trim(),
    ),
    label: tr.querySelector('td:last-child').textContent.trim(),
  }))

beforeEach(() => {
  hotkeyHelpOpen.value = false
})
afterEach(() => {
  wrapper?.unmount()
  wrapper = null
  document.body.innerHTML = ''
})

describe('HotkeyHelpDialog (WP-12b AC12)', () => {
  it('AC12 입력창 밖에서 ?를 누르면 열리고, 늘 있는 키(Ctrl K·?·Esc)가 BaseKbd로 표에 있다', async () => {
    mountHelp()

    press('?', { shiftKey: true }, document.body)
    await flushPromises()

    expect(dialog()).not.toBeNull()
    const labels = rows().map((r) => r.label)
    expect(labels).toEqual(['명령창 열기·닫기', '단축키 도움말', '대화상자·메뉴 닫기'])
    expect(rows()[0].keys.join(' ')).toContain('K')
  })

  it('AC12 입력창에 포커스가 있으면 ?는 글자이고 열리지 않는다', async () => {
    mountHelp()
    const input = document.createElement('input')
    document.body.appendChild(input)
    input.focus()

    press('?', { shiftKey: true }, input)
    await flushPromises()

    expect(dialog()).toBeNull()
  })

  it('AC12 지금 화면이 등록한 label 있는 키가 늘 있는 키 아래에 더해지고, 화면을 떠나면 빠진다', async () => {
    mountHelp()
    const scope = effectScope()
    scope.run(() => useHotkeys({ '[': () => {}, ']': () => {} }, { label: '이전·다음 단계' }))

    hotkeyHelpOpen.value = true
    await flushPromises()
    expect(rows().at(-1)).toEqual({ keys: ['[', ']'], label: '이전·다음 단계' })

    scope.stop()
    await nextTick()
    expect(rows().map((r) => r.label)).not.toContain('이전·다음 단계')
  })

  it('AC12 Esc로 닫힌다', async () => {
    mountHelp()
    hotkeyHelpOpen.value = true
    await flushPromises()

    press('Escape')
    await flushPromises()

    expect(dialog()).toBeNull()
    expect(hotkeyHelpOpen.value).toBe(false)
  })
})
