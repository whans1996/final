import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import AppSidebar from '@/components/shell/AppSidebar.vue'

const Blank = { template: '<div />' }
const paths = [
  '/dashboard',
  '/analyses',
  '/analyses/new',
  '/analyses/:id',
  '/concepts',
  '/me/settings',
]

const groups = [
  {
    key: 'home',
    label: '',
    items: [{ label: '대시보드', to: '/dashboard', icon: 'LayoutDashboard' }],
  },
  {
    key: 'project',
    label: '내 프로젝트',
    items: [
      { label: '내 프로젝트', to: '/analyses', icon: 'FolderGit2' },
      { label: '분석 요청', to: '/analyses/new', icon: 'FilePlus2' },
      { label: '개념 카드', to: '/concepts', icon: 'BookOpen' },
    ],
  },
]

async function mountAt(path) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: paths.map((p) => ({
      path: p,
      component: Blank,
      ...(p === '/analyses/:id' ? { name: 'analysis-overview' } : {}),
    })),
  })
  router.push(path)
  await router.isReady()
  const wrapper = mount(AppSidebar, { props: { groups }, global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

const current = (wrapper) =>
  wrapper.findAll('a[aria-current="page"]').map((a) => a.attributes('data-nav-group'))

describe('AppSidebar (F-29b AC2, UX-17 묶음 레일)', () => {
  it('묶음마다 한 칸(그림 + 이름)이고 그 묶음의 첫 화면으로 간다', async () => {
    const wrapper = await mountAt('/dashboard')

    expect(wrapper.get('nav').attributes('aria-label')).toBe('주 메뉴')
    const links = wrapper.findAll('a')
    expect(
      links.map((a) => [a.attributes('data-nav-group'), a.text(), a.attributes('href')]),
    ).toEqual([
      ['home', '대시보드', '/dashboard'],
      ['project', '내 프로젝트', '/analyses'],
    ])
    for (const a of links) expect(a.get('svg').attributes('aria-hidden')).toBe('true')
  })

  it('지금 화면이 속한 묶음만 aria-current="page"다 (묶음 안의 어느 화면이든)', async () => {
    for (const path of ['/analyses', '/analyses/new', '/analyses/12', '/concepts']) {
      expect(current(await mountAt(path))).toEqual(['project'])
    }
    expect(current(await mountAt('/dashboard'))).toEqual(['home'])
    expect(current(await mountAt('/me/settings'))).toEqual([])
  })

  it('지금 묶음은 연주황 바탕이고 접기 버튼은 없다', async () => {
    const wrapper = await mountAt('/concepts')

    expect(wrapper.get('a[aria-current="page"]').classes()).toContain(
      'aria-[current=page]:bg-way-soft',
    )
    expect(wrapper.find('button').exists()).toBe(false)
  })

  it('낮은 화면에서는 이름을 읽어 주는 글자로 남긴다', async () => {
    const wrapper = await mountAt('/dashboard')

    for (const span of wrapper.findAll('a span')) {
      expect(span.classes()).toContain('[@media(max-height:479px)]:sr-only')
    }
  })
})

// NU-3 AC8: 레일 칸에 없는 화면은 meta.navSection의 대표 항목이 속한 묶음이 지금 위치다
describe('AppSidebar (NU-3 AC8)', () => {
  const sectionGroups = [
    groups[0],
    {
      key: 'project',
      label: '내 프로젝트',
      items: [{ label: '내 프로젝트', to: '/analyses', icon: 'FolderGit2' }],
    },
    {
      key: 'interview',
      label: '면접 준비',
      items: [{ label: '면접 질문', to: '/interview', icon: 'Mic' }],
    },
    {
      key: 'explore',
      label: '둘러보기',
      items: [{ label: '커뮤니티', to: '/community', icon: 'MessagesSquare' }],
    },
  ]

  async function mountSection(path, navSection) {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/dashboard', component: Blank },
        { path: path.replace(/\/\d+\//, '/:id/'), component: Blank, meta: { navSection } },
      ],
    })
    router.push(path)
    await router.isReady()
    const wrapper = mount(AppSidebar, {
      props: { groups: sectionGroups },
      global: { plugins: [router] },
    })
    await flushPromises()
    return wrapper
  }

  it.each([
    ['/projects', 'projects', 'project'],
    ['/samples', 'projects', 'project'],
    ['/analyses/new', 'projects', 'project'],
    ['/challenges', 'community', 'explore'],
    ['/news', 'community', 'explore'],
    ['/projects/3/interview', 'interview', 'interview'],
  ])('AC8 %s(navSection %s)에서는 %s 묶음이 지금 위치다', async (path, section, key) => {
    expect(current(await mountSection(path, section))).toEqual([key])
  })
})
