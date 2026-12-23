import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { nextTick } from 'vue'
import { createMemoryHistory, createRouter } from 'vue-router'
import CommandPalette from '@/components/shell/CommandPalette.vue'
import CommandPaletteButton from '@/components/shell/CommandPaletteButton.vue'
import { hotkeyHelpOpen, paletteOpen } from '@/composables/useShellDialogs'
import { useAuthStore } from '@/stores/auth'

const Blank = { template: '<div />' }
const routes = [
  { path: '/', component: Blank },
  {
    path: '/concepts',
    component: Blank,
    meta: { nav: { label: '개념 카드', order: 36, show: 'all', group: 'review' } },
  },
  {
    path: '/community',
    component: Blank,
    meta: { nav: { label: '커뮤니티', order: 6, show: 'all', group: 'explore' } },
  },
  {
    path: '/review',
    component: Blank,
    meta: {
      nav: {
        label: '오늘 복습',
        order: 30,
        show: 'all',
        group: 'review',
        extra: [{ label: '오답 노트', order: 31, query: { tab: 'wrong' } }],
      },
    },
  },
]

let wrapper
let router
async function mountPalette(path = '/') {
  setActivePinia(createPinia())
  useAuthStore()
  router = createRouter({ history: createMemoryHistory(), routes })
  await router.push(path)
  await router.isReady()
  const Host = {
    components: { CommandPalette, CommandPaletteButton },
    template: '<div><input id="outside" /><CommandPaletteButton /><CommandPalette /></div>',
  }
  wrapper = mount(Host, { attachTo: document.body, global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

const press = (key, init = {}) =>
  (document.activeElement ?? window).dispatchEvent(
    new KeyboardEvent('keydown', { key, bubbles: true, cancelable: true, ...init }),
  )
const modK = () => press('k', { ctrlKey: true, code: 'KeyK' }) // jsdom은 맥이 아니라 Mod = Ctrl
const dialog = () => document.querySelector('[role="dialog"]')
const input = () => dialog()?.querySelector('input[role="combobox"]')
const options = () => [...(dialog()?.querySelectorAll('[role="option"]') ?? [])]
const active = () => document.getElementById(input().getAttribute('aria-activedescendant'))

async function type(text) {
  input().value = text
  input().dispatchEvent(new Event('input', { bubbles: true }))
  await nextTick()
}

beforeEach(() => {
  paletteOpen.value = false
  hotkeyHelpOpen.value = false
})
afterEach(() => {
  wrapper?.unmount()
  wrapper = null
  document.body.innerHTML = ''
})

describe('CommandPalette 열기·닫기 (WP-12b AC9)', () => {
  it('AC9 Mod+K면 열리고 검색 입력에 포커스가 가며, Esc면 닫히고 연 자리로 포커스가 돌아간다', async () => {
    await mountPalette()
    const outside = document.getElementById('outside')
    outside.focus()

    modK()
    await flushPromises()
    expect(dialog()).not.toBeNull()
    expect(document.activeElement).toBe(input())

    press('Escape')
    await flushPromises()
    expect(dialog()).toBeNull()
    expect(document.activeElement).toBe(outside)
  })

  it('AC9 입력창에 포커스가 있어도 Mod+K로 열리고, 열린 채 다시 Mod+K면 닫힌다', async () => {
    await mountPalette()
    document.getElementById('outside').focus()

    modK()
    await flushPromises()
    expect(paletteOpen.value).toBe(true)

    modK()
    await flushPromises()
    expect(paletteOpen.value).toBe(false)
  })

  it('AC9 UX-17 헤더 찾기 단추는 단축키를 이름에 담은 둥근 단추이고 누르면 연다', async () => {
    const w = await mountPalette()

    const button = w.get('[data-action="open-palette"]')
    expect(button.attributes('aria-label')).toBe('찾기 (Ctrl K)')
    expect(button.classes()).toEqual(expect.arrayContaining(['size-11', 'rounded-full']))
    await button.trigger('click')
    await flushPromises()

    expect(dialog()).not.toBeNull()
  })
})

describe('CommandPalette 목록 (WP-12b AC10·AC11)', () => {
  it('AC10 묶음 제목(화면·동작)과 항목이 listbox에 있고, 입력하면 검색 묶음이 생긴다', async () => {
    await mountPalette()
    paletteOpen.value = true
    await flushPromises()

    const groups = () =>
      [...dialog().querySelectorAll('[role="group"]')].map((g) => g.getAttribute('aria-label'))
    expect(groups()).toEqual(['화면', '동작'])
    expect(options().map((o) => o.textContent.trim())).toContain('커뮤니티')

    await type('spring')
    expect(groups()).toEqual(['검색'])
    expect(options().map((o) => o.textContent.trim())).toEqual([
      "개념 카드에서 'spring' 검색",
      "커뮤니티에서 'spring' 검색",
      "공개 분석에서 'spring' 검색",
    ])
    // 맞는 화면이 없으면 검색 묶음이 있어도 "찾는 화면이 없어요" 한 줄을 보인다 (PR 리뷰)
    expect(dialog().textContent).toContain('찾는 화면이 없어요')

    await type('커뮤')
    expect(dialog().textContent).not.toContain('찾는 화면이 없어요')
  })

  it('AC11 ↑↓·Home·End는 포커스를 입력에 둔 채 활성 항목을 옮기고 선택 표시(연한 바탕)가 따라간다', async () => {
    await mountPalette()
    paletteOpen.value = true
    await flushPromises()

    expect(active()).toBe(options()[0])
    expect(active().getAttribute('aria-selected')).toBe('true')
    expect(active().className).toContain('bg-primary-soft')

    press('ArrowDown')
    await nextTick()
    expect(active()).toBe(options()[1])
    expect(document.activeElement).toBe(input())

    press('End')
    await nextTick()
    expect(active()).toBe(options().at(-1))
    press('ArrowDown')
    await nextTick()
    expect(active()).toBe(options().at(-1))

    press('Home')
    await nextTick()
    expect(active()).toBe(options()[0])
    press('ArrowUp')
    await nextTick()
    expect(active()).toBe(options()[0])
  })

  it('AC11 Enter면 활성 화면으로 이동하고 닫힌다', async () => {
    await mountPalette()
    paletteOpen.value = true
    await flushPromises()

    await type('커뮤')
    press('Enter')
    await flushPromises()

    expect(router.currentRoute.value.path).toBe('/community')
    expect(paletteOpen.value).toBe(false)
  })

  it('AC11 검색 항목을 누르면 그 목록 화면으로 검색어와 함께 간다', async () => {
    await mountPalette()
    paletteOpen.value = true
    await flushPromises()

    await type('mybatis')
    options()[0].dispatchEvent(new MouseEvent('click', { bubbles: true }))
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/concepts?keyword=mybatis')
    expect(paletteOpen.value).toBe(false)
  })

  it('AC11 지금 화면과 같은 화면 항목은 닫기만 한다', async () => {
    await mountPalette('/community')
    paletteOpen.value = true
    await flushPromises()
    const before = router.currentRoute.value

    await type('커뮤')
    press('Enter')
    await flushPromises()

    expect(router.currentRoute.value).toBe(before)
    expect(paletteOpen.value).toBe(false)
  })

  it('UX-8 AC41 같은 경로라도 탭이 다른 메뉴 항목(오늘 복습 → 오답 노트)은 그 탭으로 간다', async () => {
    await mountPalette('/review')
    paletteOpen.value = true
    await flushPromises()

    await type('오답')
    press('Enter')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/review?tab=wrong')
    expect(paletteOpen.value).toBe(false)

    paletteOpen.value = true
    await flushPromises()
    await type('오늘 복습')
    press('Enter')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/review')
  })

  it('AC12 "단축키 보기"는 명령창을 닫고 단축키 도움말을 연다', async () => {
    await mountPalette()
    paletteOpen.value = true
    await flushPromises()

    await type('단축')
    const target = options().find((o) => o.textContent.includes('단축키 보기'))
    target.dispatchEvent(new MouseEvent('click', { bubbles: true }))
    await flushPromises()

    expect(paletteOpen.value).toBe(false)
    expect(hotkeyHelpOpen.value).toBe(true)
  })
})

describe('CommandPalette 검색 (UX-17 AC37)', () => {
  async function openPaletteAt(path) {
    await mountPalette(path)
    paletteOpen.value = true
    await flushPromises()
  }

  it('UX-17 AC37 한글을 조합하는 중에도 마지막 글자까지 목록에 반영한다', async () => {
    await openPaletteAt('/')
    input().dispatchEvent(new Event('compositionstart'))
    await type('결제')

    expect(options().map((o) => o.textContent.trim())).toContain("개념 카드에서 '결제' 검색")
  })

  it('UX-17 AC37 조합을 끝내는 Enter(isComposing·keyCode 229)는 이동하지 않는다', async () => {
    await openPaletteAt('/')
    await type('결제')
    press('Enter', { isComposing: true })
    press('Enter', { keyCode: 229 }) // Safari는 compositionend 뒤에 isComposing 없이 229를 보낸다
    await flushPromises()
    expect(paletteOpen.value).toBe(true)

    press('Enter')
    await flushPromises()
    expect(router.currentRoute.value.query.keyword).toBe('결제')
  })

  it('UX-17 AC37 공백만 넣으면 처음 목록 그대로이고 검색 묶음이 없다', async () => {
    await openPaletteAt('/')
    const before = options().length
    await type('   ')
    expect(options()).toHaveLength(before)
    expect(dialog().textContent).not.toContain('검색해 보세요')
  })

  it('UX-17 AC37 이미 그 목록 화면이어도 새 검색어로 주소를 바꾼다', async () => {
    await openPaletteAt('/concepts?keyword=jwt')
    await type('100%_')
    press('Enter')
    await flushPromises()

    expect(router.currentRoute.value.path).toBe('/concepts')
    expect(router.currentRoute.value.query).toEqual({ keyword: '100%_' })
  })

  it('UX-17 AC37 맞는 화면이 없으면 아래 검색을 쓰라고 알린다', async () => {
    await openPaletteAt('/')
    await type('spring')
    expect(dialog().textContent).toContain('찾는 화면이 없어요. 아래에서 검색해 보세요')
  })
})
