import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import AppHeader from '@/components/shell/AppHeader.vue'

const Blank = { template: '<div />' }

async function mountHeader(slots = {}, props = {}) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: ['/', '/dashboard', '/concepts', '/community'].map((path) => ({
      path,
      component: Blank,
    })),
  })
  router.push('/')
  await router.isReady()
  return mount(AppHeader, { slots, props, global: { plugins: [createPinia(), router] } })
}

describe('AppHeader (F-29b AC2·AC9·AC12, UX-17)', () => {
  it('AC2 로고·찾기 단추를 그리고 계정 자리는 슬롯으로 받는다 (검색 줄·테마 단추·이동 경로 없음)', async () => {
    const wrapper = await mountHeader({ account: '<span id="acc">계정</span>' })

    expect(wrapper.get('a[href="/"]').text()).toBe('왜이코드WayCode')
    expect(wrapper.find('[data-action="open-palette"]').exists()).toBe(true)
    expect(wrapper.find('form[role="search"]').exists()).toBe(false)
    expect(wrapper.find('button[aria-label^="테마:"]').exists()).toBe(false)
    expect(wrapper.find('nav[aria-label="이동 경로"]').exists()).toBe(false)
    expect(wrapper.find('#acc').exists()).toBe(true)
  })

  it('AC12 알림 자리는 #notifications 슬롯뿐이고 기본으로는 아무것도 그리지 않는다', async () => {
    const empty = await mountHeader()
    const labels = empty.findAll('button').map((b) => b.attributes('aria-label') ?? '')

    expect(labels.some((label) => label.includes('알림'))).toBe(false)
    expect(empty.find('[data-notifications]').exists()).toBe(false)

    const filled = await mountHeader({ notifications: '<button data-notifications>알림</button>' })
    expect(filled.find('[data-notifications]').exists()).toBe(true)
  })

  it('UX-17 AC34 헤더에 "도움말" 단추가 늘 있다', async () => {
    const wrapper = await mountHeader()
    expect(wrapper.get('[data-action="open-guide"]').attributes('aria-label') ?? '').toContain(
      '도움말',
    )
  })

  it('#tabs 슬롯은 로고와 찾기 사이에 그린다', async () => {
    const wrapper = await mountHeader({ tabs: '<nav data-tabs>탭</nav>' })
    const row = [...wrapper.get('header > div').element.children]
    const at = (selector) =>
      row.findIndex((el) => el.matches(selector) || el.querySelector(selector))

    expect(at('[data-logo]')).toBeLessThan(at('[data-tabs]'))
    expect(at('[data-tabs]')).toBeLessThan(at('[data-action="open-palette"]'))
  })

  it('compactSearch면 640 미만에서 찾기 단추를 접는다', async () => {
    const compact = await mountHeader({}, { member: true, compactSearch: true })
    const plain = await mountHeader({}, { member: true })

    expect(compact.get('[data-action="open-palette"]').classes()).toContain('max-sm:hidden')
    expect(plain.get('[data-action="open-palette"]').classes()).not.toContain('max-sm:hidden')
  })
})

describe('AppHeader 로고 (NU-1c AC-C1, UX-17)', () => {
  it('회원 헤더의 로고는 /dashboard 링크이고 워드마크는 "왜이코드"와 "WayCode" 둘 다다 (12-23 사용자)', async () => {
    const wrapper = await mountHeader({}, { member: true })
    const logo = wrapper.get('a[data-logo]')

    expect(logo.attributes('href')).toBe('/dashboard')
    expect(logo.attributes('aria-label')).toBe('왜이코드 WayCode, 대시보드로')
    expect(logo.get('[data-wordmark="ko"]').text()).toBe('왜이코드')
    expect(logo.get('[data-wordmark="en"]').text()).toBe('WayCode')
  })

  it('로고 맨 앞은 QLogo이고 장식이다', async () => {
    const svg = (await mountHeader({}, { member: true })).get('a[data-logo]').element
      .firstElementChild

    expect(svg.tagName.toLowerCase()).toBe('svg')
    expect(svg.getAttribute('height')).toBe('27')
    expect(svg.getAttribute('aria-hidden')).toBe('true')
    expect(svg.getAttribute('role')).toBeNull()
  })

  it('NU1c AC-C1 비회원 헤더의 로고 묶음은 지금처럼 랜딩(/)으로 간다', async () => {
    const wrapper = await mountHeader()

    expect(wrapper.find('a[data-logo]').attributes('href')).toBe('/')
  })
})
