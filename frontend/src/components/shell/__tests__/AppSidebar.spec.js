import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import AppSidebar from '@/components/shell/AppSidebar.vue'

const Blank = { template: '<div />' }
const paths = ['/dashboard', '/analyses', '/analyses/:id', '/review', '/interview', '/community']

async function mountAt(path) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      ...paths.map((p) => ({ path: p, component: Blank })),
      { path: '/teams', component: Blank, meta: { navSection: 'projects' } },
    ],
  })
  router.push(path)
  await router.isReady()
  const wrapper = mount(AppSidebar, { global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

const current = (wrapper) => wrapper.findAll('a[aria-current="page"]').map((a) => a.text())

describe('AppSidebar (F-29b AC2, UX-16 AC19)', () => {
  it('UX-16 왼쪽 메뉴는 아이콘 + 이름 5칸이다', async () => {
    const wrapper = await mountAt('/dashboard')

    expect(wrapper.find('nav').attributes('aria-label')).toBe('주 메뉴')
    expect(wrapper.findAll('a').map((a) => [a.text(), a.attributes('href')])).toEqual([
      ['오늘', '/dashboard'],
      ['프로젝트', '/analyses'],
      ['복습', '/review'],
      ['면접', '/interview'],
      ['둘러보기', '/community'],
    ])
    expect(wrapper.find('a svg').attributes('aria-hidden')).toBe('true')
    expect(wrapper.find('button').exists()).toBe(false)
  })

  it('AC2 지금 칸에만 aria-current="page" + 옅은 주황 바탕이 붙는다 (하위 경로·묶음 화면 포함)', async () => {
    expect(current(await mountAt('/dashboard'))).toEqual(['오늘'])
    expect(current(await mountAt('/analyses/12'))).toEqual(['프로젝트'])
    const teams = await mountAt('/teams')
    expect(current(teams)).toEqual(['프로젝트'])
    expect(teams.get('a[aria-current="page"]').classes()).toContain('bg-way-soft')
  })
})
