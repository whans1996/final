import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import AppShell from '@/layouts/AppShell.vue'
import { routes } from '@/router'
import { useAuthStore } from '@/stores/auth'

vi.mock('@/api/auth', () => ({ logout: vi.fn().mockResolvedValue(undefined) }))
vi.mock('@/api/notifications')

describe('AppShell 전체 메뉴', () => {
  afterEach(() => {
    document.body.innerHTML = ''
  })

  it('WP-12b AC21 "전체" 메뉴에 "도움말·문의"(/help)가 있다', async () => {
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

    await wrapper.get('[data-action="open-full-menu"]').trigger('click')
    await flushPromises()

    const link = document.querySelector('[role="dialog"] a[href="/help"]')
    expect(link?.textContent.trim()).toBe('도움말·문의')
    wrapper.unmount()
  })
})

// UX-16 AC19: 왼쪽 5칸 + "전체" 메뉴(UX-8 AC41 네 묶음), 묶음 탭 줄(NU-3 AC8), 탭 줄이 없는 화면은 헤더 이동 경로(AC13)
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
    '오늘',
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

  const rail = (wrapper) => wrapper.findAll('aside a[aria-current="page"]').map((a) => a.text())

  it('UX-16 AC19 왼쪽 메뉴는 5칸이고, "전체" 메뉴는 네 묶음(내 프로젝트·복습·면접 준비·둘러보기)과 검색을 담는다', async () => {
    const wrapper = await mountShell('/dashboard')
    expect(wrapper.findAll('aside nav[aria-label="주 메뉴"] a').map((a) => a.text())).toEqual([
      '오늘',
      '프로젝트',
      '복습',
      '면접',
      '둘러보기',
    ])

    await wrapper.get('[data-action="open-full-menu"]').trigger('click')
    await flushPromises()
    const nav = document.querySelector('[role="dialog"] nav[aria-label="전체 메뉴"]')
    expect([...nav.querySelectorAll('a')].map((a) => a.textContent.trim())).toEqual(MENU)
    expect([...nav.querySelectorAll('h3')].map((h) => h.textContent.trim())).toEqual([
      '내 프로젝트',
      '복습',
      '면접 준비',
      '둘러보기',
    ])
    expect(document.querySelector('[role="dialog"] [role="search"]')).not.toBeNull()
    wrapper.unmount()
  })

  it('AC8 챌린지 화면: 왼쪽 "둘러보기"가 지금 위치이고 탭 줄의 "챌린지"가 지금 화면이다', async () => {
    const wrapper = await mountShell('/challenges')

    expect(rail(wrapper)).toEqual(['둘러보기'])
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
    // 탭 줄이 헤더 가운데에 오므로 이동 경로는 두지 않는다
    expect(wrapper.find('nav[aria-label="이동 경로"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('AC8 분석 요청 화면은 프로젝트 탭 줄이 있고, 탭 줄이 없는 화면(오늘)은 이동 경로만 있다', async () => {
    const request = await mountShell('/analyses/new')
    expect(rail(request)).toEqual(['프로젝트'])
    expect(
      request.get('main nav[data-section-tabs="projects"] a[aria-current="page"]').text(),
    ).toBe('분석 요청')
    request.unmount()

    const today = await mountShell('/dashboard')
    expect(today.find('nav[data-section-tabs]').exists()).toBe(false)
    expect(today.get('nav[aria-label="이동 경로"]').text()).toBe('대시보드')
    today.unmount()
  })

  it('UX-8 AC41 오답 노트(/review?tab=wrong)는 왼쪽 "복습"이 지금 위치이고 이동 경로에 탭 이름이 붙는다', async () => {
    const wrapper = await mountShell('/review?tab=wrong')
    expect(rail(wrapper)).toEqual(['복습'])
    expect(
      wrapper
        .get('nav[aria-label="이동 경로"]')
        .findAll('li')
        .map((li) => li.text()),
    ).toEqual(['복습', '/오답 노트'])
    wrapper.unmount()
  })
})
