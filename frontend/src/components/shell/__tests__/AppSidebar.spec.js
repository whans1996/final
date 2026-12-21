import { beforeEach, describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import AppSidebar from '@/components/shell/AppSidebar.vue'
import { SIDEBAR_KEY } from '@/components/shell/sidebarState'

const Blank = { template: '<div />' }
const paths = ['/dashboard', '/analyses', '/analyses/new', '/analyses/:id', '/concepts']

const groups = [
  {
    key: 'home',
    label: '',
    items: [{ label: '대시보드', to: '/dashboard', icon: 'LayoutDashboard' }],
  },
  {
    key: 'code',
    label: '내 코드',
    items: [
      { label: '개념 카드', to: '/concepts', icon: 'BookOpen' },
      { label: '분석 요청', to: '/analyses/new', icon: 'FilePlus2' },
      { label: '내 분석', to: '/analyses', icon: 'FileSearch' },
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

const link = (wrapper, label) => wrapper.find(`a[aria-label="${label}"]`)
const current = (wrapper) =>
  wrapper.findAll('a[aria-current="page"]').map((a) => a.attributes('aria-label'))

describe('AppSidebar (F-29b AC2·AC3·AC4)', () => {
  beforeEach(() => localStorage.clear())

  it('AC2 그룹 제목과 아이콘·이름 메뉴를 그룹 순서대로 그린다 (WP-12b AC8 제목 없는 첫 묶음은 제목을 그리지 않는다)', async () => {
    const wrapper = await mountAt('/dashboard')

    expect(wrapper.find('nav').attributes('aria-label')).toBe('주 메뉴')
    expect(wrapper.findAll('h2').map((h) => h.text())).toEqual(['내 코드'])
    expect(wrapper.findAll('a').map((a) => a.attributes('aria-label'))).toEqual([
      '대시보드',
      '개념 카드',
      '분석 요청',
      '내 분석',
    ])
    expect(link(wrapper, '개념 카드').attributes('href')).toBe('/concepts')
    expect(link(wrapper, '개념 카드').find('svg').attributes('aria-hidden')).toBe('true')
  })

  it('AC2 지금 경로의 메뉴에만 aria-current="page"가 붙는다', async () => {
    expect(current(await mountAt('/concepts'))).toEqual(['개념 카드'])
  })

  it('AC2 하위 경로(/analyses/12)는 상위 메뉴(내 분석)가 활성이다', async () => {
    expect(current(await mountAt('/analyses/12'))).toEqual(['내 분석'])
  })

  it('AC2 /analyses/new는 분석 요청만 활성이다 (가장 길게 맞는 메뉴)', async () => {
    expect(current(await mountAt('/analyses/new'))).toEqual(['분석 요청'])
  })

  it('AC3 접기 버튼을 누르면 이름이 숨고 title·aria-label로 남으며 localStorage에 저장된다', async () => {
    const wrapper = await mountAt('/dashboard')
    const toggle = wrapper.find('button[aria-controls]')

    expect(toggle.attributes('aria-expanded')).toBe('true')
    expect(toggle.attributes('aria-label')).toBe('메뉴 접기')
    expect(link(wrapper, '대시보드').attributes('title')).toBe('대시보드') // UC-9 AC12: 늘 단다

    await toggle.trigger('click')

    expect(toggle.attributes('aria-expanded')).toBe('false')
    expect(toggle.attributes('aria-label')).toBe('메뉴 펼치기')
    expect(link(wrapper, '대시보드').attributes('title')).toBe('대시보드')
    expect(wrapper.find('aside').attributes('data-collapsed')).toBe('true')
    expect(localStorage.getItem(SIDEBAR_KEY)).toBe('collapsed')

    await toggle.trigger('click')
    expect(localStorage.getItem(SIDEBAR_KEY)).toBe('expanded')
  })

  it('AC3 저장된 접힘 상태로 다시 그리면(새로고침) 접힌 채로 시작한다', async () => {
    localStorage.setItem(SIDEBAR_KEY, 'collapsed')
    const wrapper = await mountAt('/dashboard')

    expect(wrapper.find('aside').attributes('data-collapsed')).toBe('true')
    expect(wrapper.find('button[aria-controls]').attributes('aria-expanded')).toBe('false')
  })

  it('AC4 아이콘만 보일 때 쓰는 이름 툴팁이 메뉴마다 있다 (640~1024는 CSS로 항상 아이콘만)', async () => {
    const wrapper = await mountAt('/dashboard')

    expect(wrapper.findAll('[data-tooltip]').map((t) => t.text())).toEqual([
      '대시보드',
      '개념 카드',
      '분석 요청',
      '내 분석',
    ])
  })
})

describe('AppSidebar (UC-9 AC12)', () => {
  it('UC-9 AC12 펼쳐 있어도 항목마다 title을 달고 두 번째 묶음부터 위에 1px 선을 둔다', async () => {
    const wrapper = await mountAt('/dashboard')
    for (const item of groups.flatMap((g) => g.items)) {
      expect(link(wrapper, item.label).attributes('title')).toBe(item.label)
    }
    const sections = wrapper.findAll('nav > section')
    expect(sections).toHaveLength(2)
    for (const s of sections)
      expect(s.classes()).toEqual(expect.arrayContaining(['border-t', 'first:border-t-0']))
  })
})

// NU-1c 물음길 앱 셸 (Q-Rules 06): 224px·지금 위치 evidence 막대·분석 상세는 기본 접힘
describe('AppSidebar (NU-1c AC-C2)', () => {
  beforeEach(() => localStorage.clear())

  // UX-9: 지금 위치는 노란 스티커 알약 (잉크 테두리·밀린 그림자)
  const BAR = 'aria-[current=page]:shadow-sticker'

  it('NU1c AC-C2 펼치면 224px(lg:w-56), 접으면 64px(w-16) 레일이다', async () => {
    const wrapper = await mountAt('/dashboard')
    const aside = () => wrapper.find('aside').classes()

    expect(aside()).toEqual(expect.arrayContaining(['w-16', 'lg:w-56']))
    expect(aside()).not.toContain('lg:w-60')

    await wrapper.find('button[aria-controls]').trigger('click')
    expect(aside()).toContain('w-16')
    expect(aside()).not.toContain('lg:w-56')
  })

  it('UX-9 지금 위치는 aria-current + 노란 스티커 알약 + 굵은 글자다', async () => {
    const wrapper = await mountAt('/concepts')
    const active = link(wrapper, '개념 카드')
    const other = link(wrapper, '대시보드')

    expect(active.attributes('aria-current')).toBe('page')
    expect(active.classes()).toEqual(
      expect.arrayContaining([BAR, 'bg-yel', 'font-bold', 'text-on-yel']),
    )
    expect(other.attributes('aria-current')).toBeUndefined()
    expect(other.classes()).not.toContain('font-bold')
  })

  it('NU1c AC-C2 저장값이 없으면 분석 상세(/analyses/:id)에서만 접힌 채로 연다', async () => {
    expect((await mountAt('/analyses/12')).find('aside').attributes('data-collapsed')).toBe('true')
    expect((await mountAt('/analyses')).find('aside').attributes('data-collapsed')).toBe('false')
    expect((await mountAt('/analyses/new')).find('aside').attributes('data-collapsed')).toBe(
      'false',
    )
    expect(localStorage.getItem(SIDEBAR_KEY)).toBeNull() // 기본값은 저장하지 않는다
  })

  it('NU1c AC-C2 저장값이 있으면 분석 상세에서도 저장값을 따른다', async () => {
    localStorage.setItem(SIDEBAR_KEY, 'expanded')
    const wrapper = await mountAt('/analyses/12')

    expect(wrapper.find('aside').attributes('data-collapsed')).toBe('false')
    expect(wrapper.find('button[aria-controls]').attributes('aria-expanded')).toBe('true')
  })

  it('NU1c AC-C2 펼친 메뉴는 목록만 스크롤하고 접기 버튼은 아래에 고정한다 (1280×800에서 버튼이 화면 밖이던 문제)', async () => {
    const wrapper = await mountAt('/dashboard')
    const nav = () => wrapper.find('nav').classes()

    expect(nav()).toEqual(expect.arrayContaining(['min-h-0', 'flex-1', 'lg:overflow-y-auto']))
    expect(wrapper.find('button[aria-controls]').element.parentElement.className).toContain(
      'shrink-0',
    )
    // 아이콘 레일은 툴팁이 옆으로 나와야 하므로 1024 이상 스크롤을 두지 않는다
    await wrapper.find('button[aria-controls]').trigger('click')
    expect(nav()).not.toContain('lg:overflow-y-auto')
  })

  it('NU1c AC-C2 셸이 붙은 채로 옮겨 다니면 저장값이 없을 때 분석 상세에서만 접혔다 펴진다', async () => {
    const wrapper = await mountAt('/dashboard')
    const router = wrapper.vm.$router
    const collapsed = () => wrapper.find('aside').attributes('data-collapsed')

    expect(collapsed()).toBe('false')
    await router.push('/analyses/12')
    await flushPromises()
    expect(collapsed()).toBe('true')
    await router.push('/concepts')
    await flushPromises()
    expect(collapsed()).toBe('false')
  })

  it('NU1c AC-C2 분석 상세에서 기본으로 접힌 레일을 펼치면 저장된다', async () => {
    const wrapper = await mountAt('/analyses/12')
    const toggle = wrapper.find('button[aria-controls]')

    expect(toggle.attributes('aria-expanded')).toBe('false')
    await toggle.trigger('click')
    expect(toggle.attributes('aria-expanded')).toBe('true')
    expect(localStorage.getItem(SIDEBAR_KEY)).toBe('expanded')
  })
})

// NU-3 AC8: 옆 메뉴에서 빠진 화면은 meta.navSection의 대표 항목을 지금 위치로 강조한다
describe('AppSidebar (NU-3 AC8)', () => {
  beforeEach(() => localStorage.clear())

  const sevenGroups = [
    {
      key: 'home',
      label: '',
      items: [{ label: '대시보드', to: '/dashboard', icon: 'LayoutDashboard' }],
    },
    {
      key: 'code',
      label: '내 코드',
      items: [
        { label: '내 프로젝트', to: '/analyses', icon: 'FolderGit2' },
        { label: '면접 준비', to: '/interview', icon: 'Mic' },
      ],
    },
    {
      key: 'together',
      label: '함께',
      items: [
        { label: '팀', to: '/teams', icon: 'Users' },
        { label: '커뮤니티', to: '/community', icon: 'MessagesSquare' },
      ],
    },
  ]

  async function mountSection(path, navSection) {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/dashboard', component: Blank },
        { path: path.replace(/\/\d+$/, '/:id'), component: Blank, meta: { navSection } },
      ],
    })
    router.push(path)
    await router.isReady()
    const wrapper = mount(AppSidebar, {
      props: { groups: sevenGroups },
      global: { plugins: [router] },
    })
    await flushPromises()
    return wrapper
  }

  it.each([
    ['/projects', 'projects', '내 프로젝트'],
    ['/samples', 'projects', '내 프로젝트'],
    ['/analyses/new', 'projects', '내 프로젝트'],
    ['/challenges', 'community', '커뮤니티'],
    ['/showcase', 'community', '커뮤니티'],
    ['/feed', 'community', '커뮤니티'],
    ['/projects/3/interview', 'interview', '면접 준비'],
  ])('AC8 %s(navSection %s)에서는 %s가 지금 위치다', async (path, section, label) => {
    expect(current(await mountSection(path, section))).toEqual([label])
  })
})
