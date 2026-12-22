import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import AppBottomTabs from '@/components/shell/AppBottomTabs.vue'

const Blank = { template: '<div />' }
const paths = ['/dashboard', '/analyses', '/analyses/:id', '/review', '/interview', '/community']
// NU-3 AC8: 옆 메뉴에서 빠진 내 프로젝트 묶음 화면 (meta.navSection 'projects')
const sectionPaths = ['/analyses/new', '/projects', '/samples', '/teams', '/concepts']

async function mountTabs(path) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      ...paths.map((p) => ({ path: p, component: Blank })),
      ...sectionPaths.map((p) => ({ path: p, component: Blank, meta: { navSection: 'projects' } })),
      { path: '/challenges', component: Blank, meta: { navSection: 'community' } },
      { path: '/projects/:id/interview', component: Blank, meta: { navSection: 'interview' } },
    ],
  })
  router.push(path)
  await router.isReady()
  const wrapper = mount(AppBottomTabs, { global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

describe('AppBottomTabs (F-29b AC5, UX-16 AC19)', () => {
  it('UX-16 하단 탭 5칸: 오늘·프로젝트·복습·면접·둘러보기 (더보기 대신 헤더 "전체")', async () => {
    const wrapper = await mountTabs('/dashboard')

    expect(wrapper.find('nav').attributes('aria-label')).toBe('하단 탭')
    expect(wrapper.findAll('a').map((a) => [a.text(), a.attributes('href')])).toEqual([
      ['오늘', '/dashboard'],
      ['프로젝트', '/analyses'],
      ['복습', '/review'],
      ['면접', '/interview'],
      ['둘러보기', '/community'],
    ])
    expect(wrapper.find('button').exists()).toBe(false)
  })

  it('NU-3 AC8 묶음 화면은 대표 칸이 지금 위치다 (프로젝트·면접·둘러보기, 하위 경로 포함)', async () => {
    const current = async (path) =>
      (await mountTabs(path)).findAll('a[aria-current="page"]').map((a) => a.text())
    for (const path of [...sectionPaths, '/analyses/12']) {
      expect([path, await current(path)]).toEqual([path, ['프로젝트']])
    }
    expect(await current('/projects/3/interview')).toEqual(['면접'])
    expect(await current('/challenges')).toEqual(['둘러보기'])
  })

  it('UX-16 지금 칸은 옅은 주황 바탕이고 모든 칸의 터치 목표가 44px 이상(min-h-11)이다', async () => {
    const wrapper = await mountTabs('/review')
    const cells = wrapper.findAll('a')

    expect(cells.filter((a) => a.classes().includes('bg-way-soft')).map((a) => a.text())).toEqual([
      '복습',
    ])
    expect(cells).toHaveLength(5)
    for (const c of cells) expect(c.classes()).toContain('min-h-11')
  })
})
