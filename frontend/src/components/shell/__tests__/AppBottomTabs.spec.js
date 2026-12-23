import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import AppBottomTabs from '@/components/shell/AppBottomTabs.vue'
import AppTopNav from '@/components/shell/AppTopNav.vue'
import { routes } from '@/router'
import { navGroups } from '@/utils/navItems'

const Blank = { template: '<div />' }
const groups = navGroups(routes, { isLoggedIn: true, isAdmin: false, user: { id: 1 } })

async function mountMenu(component, path) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: routes
      .filter((r) => r.path.startsWith('/') && !r.redirect && !r.children)
      .map((r) => ({ path: r.path, component: Blank, meta: r.meta })),
  })
  router.push(path)
  await router.isReady()
  const wrapper = mount(component, { props: { groups }, global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

describe.each([
  ['위쪽 메뉴', AppTopNav, '주 메뉴'],
  ['하단 메뉴', AppBottomTabs, '하단 메뉴'],
])('회원 %s (UX-18)', (_, component, label) => {
  it('UX18 AC5 내 길·복습·면접·사람들 네 칸이고 묶음의 첫 화면으로 간다', async () => {
    const wrapper = await mountMenu(component, '/dashboard')

    expect(wrapper.get('nav').attributes('aria-label')).toBe(label)
    expect(wrapper.findAll('a').map((a) => [a.text(), a.attributes('href')])).toEqual([
      ['내 길', '/dashboard'],
      ['복습', '/review'],
      ['면접', '/interview'],
      ['사람들', '/feed'],
    ])
  })

  it.each([
    ['/dashboard', '내 길'],
    ['/analyses/new', '내 길'],
    ['/projects', '내 길'],
    ['/samples', '내 길'],
    ['/concepts', '복습'],
    ['/review?tab=wrong', '복습'],
    ['/interview?tab=cover-letter', '면접'],
    ['/teams', '사람들'],
    ['/challenges', '사람들'],
    ['/news', '사람들'],
  ])('UX18 AC5 %s에서는 "%s"만 지금 위치다', async (path, name) => {
    const wrapper = await mountMenu(component, path)
    expect(wrapper.findAll('a[aria-current="page"]').map((a) => a.text())).toEqual([name])
  })

  it('UX18 AC5 묶음 밖 화면(설정)은 지금 위치가 없다', async () => {
    const wrapper = await mountMenu(component, '/me/settings')
    expect(wrapper.find('a[aria-current="page"]').exists()).toBe(false)
  })

  it('NU1c AC-C3 칸마다 터치 목표가 44px 이상이다', async () => {
    const wrapper = await mountMenu(component, '/dashboard')
    for (const a of wrapper.findAll('a'))
      expect(a.classes().some((c) => c === 'min-h-11' || c === 'min-h-12')).toBe(true)
  })
})
