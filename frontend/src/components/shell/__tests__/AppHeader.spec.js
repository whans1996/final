import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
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
  return mount(AppHeader, { slots, props, global: { plugins: [router] } })
}

describe('AppHeader (F-29b AC2·AC9·AC12)', () => {
  it('AC2 로고·검색을 그리고 계정 자리는 슬롯으로 받는다', async () => {
    const wrapper = await mountHeader({ account: '<span id="acc">계정</span>' })

    // NU-1c AC-C1: 로고 묶음에 영문 워드마크 "WayCode"가 붙었다
    expect(wrapper.find('a[href="/"]').text()).toContain('왜이코드')
    expect(wrapper.findAll('form[role="search"]')).toHaveLength(1)
    // UX-16: 다크 토글은 헤더가 아니라 셸 본문 맨 아래에 있다
    expect(wrapper.find('button[aria-label^="테마:"]').exists()).toBe(false)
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

  it('AC9 640 미만 🔍 버튼을 누르면 헤더 아래 검색 줄이 펼쳐지고, 검색하면 닫힌다', async () => {
    const wrapper = await mountHeader()
    const toggle = wrapper.find('button[aria-controls="mobile-search"]')

    expect(toggle.attributes('aria-expanded')).toBe('false')
    expect(wrapper.find('#mobile-search').exists()).toBe(false)

    await toggle.trigger('click')
    expect(toggle.attributes('aria-expanded')).toBe('true')
    const row = wrapper.find('#mobile-search')
    expect(row.find('form[role="search"]').exists()).toBe(true)

    await row.find('input[type="search"]').setValue('트랜잭션')
    await row.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.find('#mobile-search').exists()).toBe(false)
  })

  it('AC6 비회원 헤더(inlineSearchFrom="xl")는 1280 미만, 회원 헤더는 768 미만에서 검색 줄을 접고 🔍 버튼을 보인다 (UX-16 겹침)', async () => {
    const guest = await mountHeader({}, { inlineSearchFrom: 'xl' })
    const member = await mountHeader()

    expect(guest.find('form[role="search"]').element.parentElement.className).toContain(
      'min-[1280px]:flex',
    )
    expect(guest.find('button[aria-controls="mobile-search"]').classes()).toContain(
      'min-[1280px]:hidden',
    )
    expect(member.find('form[role="search"]').element.parentElement.className).toContain(
      'min-[768px]:flex',
    )
    expect(member.find('button[aria-controls="mobile-search"]').classes()).toContain(
      'min-[768px]:hidden',
    )
  })

  it('WP-12b AC24 🔍로 펼친 검색 줄은 두 줄(stacked) 검색을 쓰고, 헤더 안 검색은 한 줄이다', async () => {
    const wrapper = await mountHeader()
    await wrapper.find('button[aria-controls="mobile-search"]').trigger('click')

    expect(wrapper.find('#mobile-search [data-row="query"]').exists()).toBe(true)
    expect(wrapper.findAll('form[role="search"]')[0].find('[data-row]').exists()).toBe(false)
  })
})

// NU-1c 물음길 앱 셸 (Q-Rules 06): 로고 묶음 = 로고 + "왜이코드"(18px·900) + "WayCode"(13px)
describe('AppHeader (NU-1c AC-C1)', () => {
  it('NU1c AC-C1 회원 헤더의 로고 묶음은 /dashboard 링크이고 워드마크 두 줄을 한 묶음으로 보인다', async () => {
    const wrapper = await mountHeader({}, { member: true })
    const logo = wrapper.find('a[data-logo]')

    expect(logo.attributes('href')).toBe('/dashboard')
    expect(logo.find('[data-wordmark="ko"]').text()).toBe('왜이코드')
    expect(logo.find('[data-wordmark="ko"]').classes()).toEqual(
      expect.arrayContaining(['text-[1.125rem]', 'font-black']), // 18px (text-lg는 20px),
    )
    expect(logo.find('[data-wordmark="en"]').text()).toBe('WayCode')
    expect(logo.find('[data-wordmark="en"]').classes()).toContain('text-xs')
  })

  it('NU1c AC-C1 로고 묶음 맨 앞은 QLogo 24px이고 장식이라 링크 이름은 글자다', async () => {
    const wrapper = await mountHeader({}, { member: true })
    const logo = wrapper.find('a[data-logo]')
    const svg = logo.element.firstElementChild

    expect(svg.tagName.toLowerCase()).toBe('svg')
    expect(svg.getAttribute('height')).toBe('24')
    expect(svg.getAttribute('aria-hidden')).toBe('true')
    expect(svg.getAttribute('role')).toBeNull()
    expect(logo.text()).toContain('왜이코드')
  })

  it('NU1c AC-C1 비회원 헤더의 로고 묶음은 지금처럼 랜딩(/)으로 간다', async () => {
    const wrapper = await mountHeader()

    expect(wrapper.find('a[data-logo]').attributes('href')).toBe('/')
  })
})

// NU-1c: 헤더 아이콘 버튼은 모두 같은 물음길 .q-ib 모양 (보드 Q-Rules 06)
describe('AppHeader (NU-1c 아이콘 버튼)', () => {
  it('NU1c AC-C4 헤더의 🔍 아이콘 버튼은 1.5px 선·surface·잉크 아이콘 모양이다', async () => {
    const wrapper = await mountHeader({}, { member: true })
    const search = wrapper.find('button[aria-controls="mobile-search"]')

    expect(search.classes()).toEqual(
      expect.arrayContaining([
        'size-11',
        'border-[1.5px]',
        'border-border-input',
        'bg-surface',
        'text-text',
      ]),
    )
  })
})

// NU-3 AC13: 회원 셸 헤더의 이동 경로 (로고와 검색 사이, ≥1024만, <1280은 묶음 이름 없이)
describe('AppHeader 이동 경로 (NU-3 AC13)', () => {
  const crumbs = [
    { kind: 'group', label: '학습' },
    { kind: 'screen', label: '복습' },
    { kind: 'tab', label: '오답 노트' },
  ]

  it('AC13 nav[aria-label="이동 경로"]가 로고와 검색 사이에 "묶음 / 화면 / 탭"을 그리고 마지막 칸이 aria-current="page"다', async () => {
    const wrapper = await mountHeader({}, { member: true, crumbs })
    const nav = wrapper.get('nav[aria-label="이동 경로"]')

    expect(nav.findAll('li').map((li) => li.text())).toEqual(['학습', '/복습', '/오답 노트'])
    const current = nav.findAll('[aria-current="page"]')
    expect(current).toHaveLength(1)
    expect(current[0].text()).toBe('오답 노트')
    // 순서: 로고 → 이동 경로 → 검색
    const row = wrapper.get('header > div').element
    const order = [...row.children].map((el) =>
      el.matches('[data-logo]')
        ? 'logo'
        : el.matches('nav[aria-label="이동 경로"]')
          ? 'crumbs'
          : el.querySelector('form[role="search"]')
            ? 'search'
            : null,
    )
    expect(order.filter(Boolean)).toEqual(['logo', 'crumbs', 'search'])
  })

  it('AC13 1024 미만은 숨기고(lg:flex), 묶음 칸과 그 뒤 구분자는 1280부터 보인다(min-[1280px]: 이 프로젝트 테마에 xl 구간이 없다)', async () => {
    const wrapper = await mountHeader({}, { member: true, crumbs })
    const nav = wrapper.get('nav[aria-label="이동 경로"]')

    expect(nav.classes()).toEqual(expect.arrayContaining(['hidden', 'lg:flex']))
    const [group, screen] = nav.findAll('li')
    expect(group.attributes('data-crumb')).toBe('group')
    expect(group.classes()).toEqual(expect.arrayContaining(['hidden', 'min-[1280px]:flex']))
    expect(screen.classes()).not.toContain('hidden')
    expect(screen.get('[aria-hidden="true"]').classes()).toEqual(
      expect.arrayContaining(['hidden', 'min-[1280px]:inline']),
    )
  })

  it('AC13 검색 줄은 그대로 있고, 이동 경로가 없으면(비회원 셸) 그리지 않는다', async () => {
    const member = await mountHeader({}, { member: true, crumbs })
    expect(member.findAll('form[role="search"]')).toHaveLength(1)

    const guest = await mountHeader()
    expect(guest.find('nav[aria-label="이동 경로"]').exists()).toBe(false)
  })

  it('UX-1 (AU-1 AC52) search=false면 헤더 검색 칸과 🔍 버튼을 그리지 않는다', async () => {
    const wrapper = await mountHeader({}, { member: true, search: false })

    expect(wrapper.find('form[role="search"]').exists()).toBe(false)
    expect(wrapper.find('button[aria-controls="mobile-search"]').exists()).toBe(false)
  })
})
