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

  it('WP-12b AC21 더보기 드로어에 "도움말·문의"(/help)가 있다', async () => {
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

    const more = wrapper.findAll('button').find((b) => b.text() === '더보기')
    await more.trigger('click')
    await flushPromises()

    const link = document.querySelector('[role="dialog"] a[href="/help"]')
    expect(link?.textContent.trim()).toBe('도움말·문의')
    wrapper.unmount()
  })
})

// UX-8 AC41·NU-3 AC8·AC13: 옆 메뉴·드로어는 같은 네 묶음, 헤더 이동 경로, 묶음 화면 머리의 탭 줄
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
    '대시보드',
    '내 프로젝트',
    '분석 요청',
    '팀',
    '개념 카드',
    '오늘 복습',
    '오답 노트',
    '면접 질문',
    '포트폴리오·자소서',
    '커뮤니티',
    '공개 분석',
    '소식',
    '챌린지',
  ]

  it('UX-8 AC41 옆 메뉴와 더보기 드로어는 같은 네 묶음(내 프로젝트·복습·면접 준비·둘러보기)이다', async () => {
    const wrapper = await mountShell('/dashboard')
    const side = wrapper
      .findAll('aside nav[aria-label="주 메뉴"] a')
      .map((a) => a.attributes('aria-label'))
    expect(side).toEqual(MENU)
    expect(wrapper.findAll('aside nav[aria-label="주 메뉴"] h2').map((h) => h.text())).toEqual([
      '내 프로젝트',
      '복습',
      '면접 준비',
      '둘러보기',
    ])

    await wrapper
      .findAll('button')
      .find((b) => b.text() === '더보기')
      .trigger('click')
    await flushPromises()
    const drawer = [
      ...document.querySelectorAll('[role="dialog"] nav[aria-label="전체 메뉴"] a'),
    ].map((a) => a.textContent.trim())
    expect(drawer).toEqual(MENU)
    wrapper.unmount()
  })

  it('AC8 챌린지 화면: 옆 메뉴 "챌린지"가 지금 위치이고 본문 머리에 커뮤니티 탭 줄, 헤더에 "둘러보기 / 챌린지"', async () => {
    const wrapper = await mountShell('/challenges')

    expect(wrapper.find('aside a[aria-current="page"]').attributes('aria-label')).toBe('챌린지')
    const tabs = wrapper.get('main nav[data-section-tabs="community"]')
    // FR-1f AC76: 둘러보기 탭 줄 끝에 개발 뉴스
    expect(tabs.findAll('a').map((a) => a.text())).toEqual([
      '글',
      '공개 분석',
      '소식',
      '챌린지',
      '개발 뉴스',
    ])
    expect(tabs.get('a[aria-current="page"]').text()).toBe('챌린지')
    const crumbs = wrapper.get('nav[aria-label="이동 경로"]')
    expect(crumbs.findAll('li').map((li) => li.text())).toEqual(['둘러보기', '/챌린지'])
    wrapper.unmount()
  })

  it('AC8 분석 요청 화면: "분석 요청"이 지금 위치이고 내 프로젝트 탭 줄이 있다. 탭 줄이 없는 화면(대시보드)에는 없다', async () => {
    const request = await mountShell('/analyses/new')
    expect(request.find('aside a[aria-current="page"]').attributes('aria-label')).toBe('분석 요청')
    expect(request.find('main nav[data-section-tabs="projects"]').exists()).toBe(true)
    request.unmount()

    const dashboard = await mountShell('/dashboard')
    expect(dashboard.find('nav[data-section-tabs]').exists()).toBe(false)
    expect(dashboard.get('nav[aria-label="이동 경로"]').text()).toBe('대시보드')
    dashboard.unmount()
  })

  it('UX-8 AC41 오답 노트(/review?tab=wrong)에서는 "오답 노트"만 지금 위치이고 "오늘 복습"은 아니다', async () => {
    const wrapper = await mountShell('/review?tab=wrong')
    expect(
      wrapper.findAll('aside a[aria-current="page"]').map((a) => a.attributes('aria-label')),
    ).toEqual(['오답 노트'])
    expect(
      wrapper
        .get('nav[aria-label="이동 경로"]')
        .findAll('li')
        .map((li) => li.text()),
    ).toEqual(['복습', '/오답 노트'])
    wrapper.unmount()
  })
})
