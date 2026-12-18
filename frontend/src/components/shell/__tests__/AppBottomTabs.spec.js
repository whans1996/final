import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import AppBottomTabs from '@/components/shell/AppBottomTabs.vue'

const Blank = { template: '<div />' }
const paths = ['/dashboard', '/analyses', '/analyses/:id', '/review', '/concepts']
// NU-3 AC8: 옆 메뉴에서 빠진 내 프로젝트 묶음 화면 (meta.navSection 'projects')
const sectionPaths = ['/analyses/new', '/projects', '/samples']

async function mountTabs(path) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      ...paths.map((p) => ({ path: p, component: Blank })),
      ...sectionPaths.map((p) => ({ path: p, component: Blank, meta: { navSection: 'projects' } })),
      { path: '/challenges', component: Blank, meta: { navSection: 'community' } },
    ],
  })
  router.push(path)
  await router.isReady()
  const wrapper = mount(AppBottomTabs, { global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

describe('AppBottomTabs (F-29b AC5)', () => {
  it('AC5·NU-3 AC8 하단 탭 5칸: 대시보드·프로젝트(내 프로젝트 /analyses)·복습·카드 링크와 더보기 버튼', async () => {
    const wrapper = await mountTabs('/dashboard')

    expect(wrapper.find('nav').attributes('aria-label')).toBe('하단 탭')
    expect(wrapper.findAll('a').map((a) => [a.text(), a.attributes('href')])).toEqual([
      ['대시보드', '/dashboard'],
      ['프로젝트', '/analyses'],
      ['복습', '/review'],
      ['카드', '/concepts'],
    ])
    expect(wrapper.find('button').text()).toBe('더보기')
  })

  it('AC5 하위 경로도 해당 탭이 활성이고, 더보기를 누르면 more를 내보낸다', async () => {
    const wrapper = await mountTabs('/analyses/12')

    expect(wrapper.find('a[aria-current="page"]').text()).toBe('프로젝트')
    await wrapper.find('button').trigger('click')
    expect(wrapper.emitted('more')).toHaveLength(1)
  })

  it('NU-3 AC8 분석 요청·프로젝트·샘플에서는 "프로젝트" 탭이 지금 위치이고, 탭에 없는 묶음(커뮤니티)은 강조가 없다', async () => {
    for (const path of sectionPaths) {
      const wrapper = await mountTabs(path)
      expect(wrapper.findAll('a[aria-current="page"]').map((a) => a.text())).toEqual(['프로젝트'])
    }
    expect((await mountTabs('/challenges')).find('a[aria-current="page"]').exists()).toBe(false)
  })
})

// NU-1c 물음길 앱 셸 (Q-Rules 06): 지금 탭은 위쪽 evidence 막대, 터치 목표 44px 이상
describe('AppBottomTabs (NU-1c AC-C3)', () => {
  it('NU1c AC-C3 지금 탭은 aria-current + 위쪽 evidence 막대 + 굵은 글자다', async () => {
    const wrapper = await mountTabs('/review')
    const active = wrapper.find('a[aria-current="page"]')

    expect(active.text()).toBe('복습')
    expect(active.classes()).toEqual(
      expect.arrayContaining([
        'aria-[current=page]:before:bg-evidence',
        'font-bold',
        'text-evidence',
      ]),
    )
    expect(wrapper.findAll('a').filter((a) => a.classes().includes('font-bold'))).toHaveLength(1)
  })

  it('NU1c AC-C3 탭 5칸 모두 터치 목표가 44px 이상(min-h-11)이다', async () => {
    const wrapper = await mountTabs('/dashboard')
    const cells = [...wrapper.findAll('a'), wrapper.find('button')]

    expect(cells).toHaveLength(5)
    for (const c of cells) expect(c.classes()).toContain('min-h-11')
  })
})
