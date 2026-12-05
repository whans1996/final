import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import BasePopover from '@/components/common/BasePopover.vue'

// matchMedia('(width >= 40rem)') 결과를 바꿔 끼운다
function setWide(wide) {
  vi.stubGlobal(
    'matchMedia',
    vi.fn((query) => ({
      matches: wide,
      media: query,
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
    })),
  )
}

let wrapper
function mountPopover() {
  wrapper = mount(BasePopover, {
    attachTo: document.body,
    props: { title: 'SQL 1회' },
    slots: {
      trigger: '<button id="trigger" type="button">근거</button>',
      default: '<p data-body>SELECT * FROM post</p><a href="/x">파일 열기</a>',
    },
  })
  return wrapper
}

async function open() {
  const trigger = document.getElementById('trigger')
  trigger.focus()
  trigger.click()
  await flushPromises()
  await nextTick()
}

async function pressEscape() {
  document.activeElement.dispatchEvent(
    new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }),
  )
  await flushPromises()
}

const body = () => document.querySelector('[data-body]')
const panel = () => document.querySelector('[data-popover-panel]')

afterEach(() => {
  wrapper?.unmount()
  vi.unstubAllGlobals()
  document.body.innerHTML = ''
})

// WP-12a AC9: 640px 이상은 트리거 근처 팝오버
describe('BasePopover 넓은 화면 (WP-12a AC9)', () => {
  it('AC9 열면 1px 잉크 선 상자(그림자 없음)로 뜨고 Esc로 닫히면 포커스가 트리거로 돌아간다', async () => {
    setWide(true)
    mountPopover()
    await open()
    expect(body()).not.toBeNull()
    expect(panel().getAttribute('data-mode')).toBe('popover')
    const classes = panel().className.split(/\s+/)
    expect(classes).toContain('shadow-2') // 1px 잉크 선 (UV-1)
    expect(classes.filter((c) => /^border(?:-|$)/.test(c))).toEqual([])
    expect(document.querySelector('[role="dialog"][aria-modal="true"]')).toBeNull()
    await pressEscape()
    expect(body()).toBeNull()
    expect(document.activeElement.id).toBe('trigger')
  })

  it('AC9 바깥을 누르면 닫힌다', async () => {
    setWide(true)
    mountPopover()
    await open()
    await new Promise((r) => setTimeout(r, 0))
    document.body.dispatchEvent(new Event('pointerdown', { bubbles: true }))
    document.body.dispatchEvent(new MouseEvent('click', { bubbles: true }))
    await flushPromises()
    expect(body()).toBeNull()
    // 바깥을 누르면 포커스는 누른 곳으로 간다 (트리거로 끌어오지 않음, Esc만 트리거로. spec 9절)
    expect(document.activeElement.id).not.toBe('trigger')
  })
})

// WP-12a AC10: 640px 미만은 아래 시트
describe('BasePopover 좁은 화면 (WP-12a AC10)', () => {
  it('AC10 아래에서 올라오는 시트(대화상자)로 열리고 포커스가 안에 갇히며 Esc로 닫힌다', async () => {
    setWide(false)
    mountPopover()
    await open()
    const sheet = panel()
    expect(sheet.getAttribute('data-mode')).toBe('sheet')
    expect(sheet.getAttribute('role')).toBe('dialog')
    expect(sheet.className).toMatch(/\bbottom-0\b/)
    expect(sheet.contains(document.activeElement)).toBe(true)
    expect(sheet.textContent).toContain('SQL 1회') // 시트 제목
    await pressEscape()
    expect(body()).toBeNull()
    expect(document.activeElement.id).toBe('trigger')
  })

  it('AC10 시트 안 누를 수 있는 요소는 44px 이상이다 (닫기 버튼·내용의 버튼·링크)', async () => {
    setWide(false)
    mountPopover()
    await open()
    const classes = panel().className.split(/\s+/)
    // 인라인 <a>에는 min-height가 먹지 않으므로 inline-flex로 바꿔야 44px이 된다 (PR 리뷰)
    expect(classes).toEqual(
      expect.arrayContaining(['[&_a]:inline-flex', '[&_a]:min-h-11', '[&_button]:min-h-11']),
    )
    const close = [...panel().querySelectorAll('button')].find(
      (b) => b.textContent.trim() === '닫기',
    )
    expect(close.className).toMatch(/\bmin-h-11\b/)
    close.click()
    await flushPromises()
    expect(body()).toBeNull()
  })
})
