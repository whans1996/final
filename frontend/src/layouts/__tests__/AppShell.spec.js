import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import AppShell from '@/layouts/AppShell.vue'
import { routes } from '@/router'
import { useAuthStore } from '@/stores/auth'

vi.mock('@/api/auth', () => ({ logout: vi.fn().mockResolvedValue(undefined) }))
vi.mock('@/api/notifications')

describe('AppShell 더보기 드로어', () => {
  afterEach(() => {
    document.body.innerHTML = ''
  })

  it('WP-12b AC21 전체 메뉴 드로어에 "도움말·문의"(/help)가 있다', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    useAuthStore().setSession({
      accessToken: 'access-1',
      user: { id: 7, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
    })
    const router = createRouter({ history: createMemoryHistory(), routes })
    await router.push('/dashboard')
    await router.isReady()
    const wrapper = mount(AppShell, {
      global: { plugins: [pinia, router], stubs: { NotificationBell: true } },
      attachTo: document.body,
    })
    await flushPromises()

    const more = wrapper.get('[data-action="open-drawer"]')
    await more.trigger('click')
    await flushPromises()

    const link = document.querySelector('[role="dialog"] a[href="/help"]')
    expect(link?.textContent.trim()).toBe('도움말·문의')
    wrapper.unmount()
  })
})

// UX-18: 위쪽 메뉴는 묶음 네 칸, 묶음 안의 화면은 헤더 아래 탭 줄, 드로어는 모든 화면
describe('AppShell 메뉴 정리 (NU-3)', () => {
  afterEach(() => {
    document.body.innerHTML = ''
  })

  async function mountShell(path) {
    const pinia = createPinia()
    setActivePinia(pinia)
    useAuthStore().setSession({
      accessToken: 'access-1',
      user: { id: 7, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
    })
    const router = createRouter({ history: createMemoryHistory(), routes })
    await router.push(path)
    await router.isReady()
    const wrapper = mount(AppShell, {
      global: { plugins: [pinia, router], stubs: { NotificationBell: true } },
      attachTo: document.body,
    })
    await flushPromises()
    return wrapper
  }

  const MENU = [
    '내 길',
    '내 프로젝트',
    '분석 요청',
    '오늘 복습',
    '개념 카드',
    '오답 노트',
    '면접 질문',
    '포트폴리오·자소서',
    '소식',
    '팀',
    '커뮤니티',
    '공개 분석',
    '챌린지',
  ]

  const rail = (wrapper) =>
    wrapper.findAll('header nav[aria-label="주 메뉴"] a').map((a) => a.text())
  const railCurrent = (wrapper) =>
    wrapper.findAll('header nav[aria-label="주 메뉴"] a[aria-current="page"]').map((a) => a.text())
  const headerTabs = (wrapper) => wrapper.findAll('nav[data-shell-tabs] a')
  const headerCurrent = (wrapper) =>
    headerTabs(wrapper)
      .filter((a) => a.attributes('aria-current') === 'page')
      .map((a) => a.text())

  it('UX18 AC5 위쪽 메뉴는 묶음 네 칸이고 전체 메뉴 드로어는 모든 화면을 보인다', async () => {
    const wrapper = await mountShell('/dashboard')
    expect(rail(wrapper)).toEqual(['내 길', '복습', '면접', '사람들'])

    await wrapper.get('[data-action="open-drawer"]').trigger('click')
    await flushPromises()
    const drawer = [
      ...document.querySelectorAll('[role="dialog"] nav[aria-label="전체 메뉴"] a'),
    ].map((a) => a.textContent.trim())
    expect(drawer).toEqual(MENU)
    wrapper.unmount()
  })

  it('AC8 챌린지 화면: 위쪽 메뉴 "사람들"·탭 줄 "챌린지"가 지금 위치이고 본문 탭 줄은 없다', async () => {
    const wrapper = await mountShell('/challenges')

    expect(railCurrent(wrapper)).toEqual(['사람들'])
    // FR-1f AC76: 사람들 탭 끝에 개발 뉴스
    expect(headerTabs(wrapper).map((a) => a.text())).toEqual([
      '소식',
      '팀',
      '커뮤니티',
      '공개 분석',
      '챌린지',
      '개발 뉴스',
    ])
    expect(headerCurrent(wrapper)).toEqual(['챌린지'])
    expect(wrapper.find('nav[data-section-tabs]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('AC8 분석 요청·저장소별 버전은 셸이 본문 탭 줄을 그리지 않고(화면이 제목 옆에 그린다, UX-17), 내 길에는 탭 줄도 없다', async () => {
    const request = await mountShell('/analyses/new')
    expect(railCurrent(request)).toEqual(['내 길'])
    expect(headerCurrent(request)).toEqual(['분석 요청'])
    expect(request.find('nav[data-section-tabs]').exists()).toBe(false)
    request.unmount()

    const projects = await mountShell('/projects')
    expect(headerCurrent(projects)).toEqual(['내 프로젝트'])
    expect(projects.find('nav[data-section-tabs]').exists()).toBe(false)
    projects.unmount()

    const dashboard = await mountShell('/dashboard')
    expect(dashboard.find('nav[data-section-tabs]').exists()).toBe(false)
    expect(dashboard.find('nav[data-shell-tabs]').exists()).toBe(false)
    dashboard.unmount()
  })

  it('UX-8 AC41 오답 노트(/review?tab=wrong)는 위쪽 메뉴의 "복습"만 지금 위치이고, 탭은 화면 안에만 있다 (UX-17)', async () => {
    const wrapper = await mountShell('/review?tab=wrong')
    expect(railCurrent(wrapper)).toEqual(['복습'])
    expect(headerCurrent(wrapper)).toEqual([])
    wrapper.unmount()
  })

  it('UX18 AC7 meta.focus 화면(흐름 단원)은 헤더와 하단 메뉴를 감추고 본문만 남긴다', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        ...routes,
        { path: '/focus', component: { template: '<p />' }, meta: { focus: true } },
      ],
    })
    await router.push('/focus')
    const wrapper = mount(AppShell, {
      slots: { default: '<p id="page">읽기</p>' },
      global: { plugins: [pinia, router], stubs: { NotificationBell: true } },
    })
    await flushPromises()

    expect(wrapper.find('header').exists()).toBe(false)
    expect(wrapper.find('nav[aria-label="하단 메뉴"]').exists()).toBe(false)
    expect(wrapper.get('#main #page').text()).toBe('읽기')
  })
})
