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

// NU-3 AC7·AC8·AC13: 옆 메뉴·드로어는 같은 7개, 헤더 이동 경로, 묶음 화면 머리의 탭 줄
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

  const SEVEN = ['대시보드', '내 프로젝트', '면접 준비', '복습', '개념 카드', '팀', '커뮤니티']

  it('AC7 옆 메뉴 7개, 더보기 드로어도 같은 7개다', async () => {
    const wrapper = await mountShell('/dashboard')
    const side = wrapper
      .findAll('aside nav[aria-label="주 메뉴"] a')
      .map((a) => a.attributes('aria-label'))
    expect(side).toEqual(SEVEN)

    await wrapper
      .findAll('button')
      .find((b) => b.text() === '더보기')
      .trigger('click')
    await flushPromises()
    const drawer = [
      ...document.querySelectorAll('[role="dialog"] nav[aria-label="전체 메뉴"] a'),
    ].map((a) => a.textContent.trim())
    expect(drawer).toEqual(SEVEN)
    wrapper.unmount()
  })

  it('AC8 챌린지 화면: 옆 메뉴 "커뮤니티"가 지금 위치이고 본문 머리에 커뮤니티 탭 줄, 헤더에 "함께 / 챌린지"', async () => {
    const wrapper = await mountShell('/challenges')

    expect(wrapper.find('aside a[aria-current="page"]').attributes('aria-label')).toBe('커뮤니티')
    const tabs = wrapper.get('main nav[data-section-tabs="community"]')
    expect(tabs.findAll('a').map((a) => a.text())).toEqual(['글', '공개 분석', '소식', '챌린지'])
    expect(tabs.get('a[aria-current="page"]').text()).toBe('챌린지')
    const crumbs = wrapper.get('nav[aria-label="이동 경로"]')
    expect(crumbs.findAll('li').map((li) => li.text())).toEqual(['함께', '/챌린지'])
    wrapper.unmount()
  })

  it('AC8 분석 요청 화면: "내 프로젝트"가 지금 위치이고 내 프로젝트 탭 줄이 있다. 탭 줄이 없는 화면(대시보드)에는 없다', async () => {
    const request = await mountShell('/analyses/new')
    expect(request.find('aside a[aria-current="page"]').attributes('aria-label')).toBe(
      '내 프로젝트',
    )
    expect(request.find('main nav[data-section-tabs="projects"]').exists()).toBe(true)
    request.unmount()

    const dashboard = await mountShell('/dashboard')
    expect(dashboard.find('nav[data-section-tabs]').exists()).toBe(false)
    expect(dashboard.get('nav[aria-label="이동 경로"]').text()).toBe('대시보드')
    dashboard.unmount()
  })
})
