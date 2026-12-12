import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import SessionSection from '@/components/settings/SessionSection.vue'
import * as authApi from '@/api/auth'
import { useAuthStore } from '@/stores/auth'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/auth')

let wrapper

async function mountSection() {
  const pinia = createPinia()
  setActivePinia(pinia)
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'BEGINNER', role: 'USER' },
  })
  const stub = { template: '<div />' }
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/me/settings', component: stub },
      { path: '/login', name: 'login', component: stub },
    ],
  })
  await router.push('/me/settings')
  await router.isReady()
  wrapper = mount(SessionSection, {
    global: { plugins: [pinia, router] },
    attachTo: document.body,
  })
  return router
}

const dialog = () => document.querySelector('[role="dialog"]')
const dialogButton = (label) =>
  [...dialog().querySelectorAll('button')].find((b) => b.textContent.trim() === label)

async function click(element) {
  element.click()
  await flushPromises()
  await nextTick()
}

async function openDialog() {
  await wrapper.find('[data-action="logout-all"]').trigger('click')
  await flushPromises()
  await nextTick()
}

describe('SessionSection (WP-13b AC4)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  afterEach(() => {
    wrapper?.unmount()
    document.body.innerHTML = ''
  })

  it('AC4 "모든 기기에서 로그아웃"은 바로 부르지 않고 위험 확인창으로 묻는다', async () => {
    await mountSection()

    expect(wrapper.find('h2').text()).toBe('로그인 기기')
    await openDialog()

    expect(authApi.logoutAll).not.toHaveBeenCalled()
    expect(dialog().textContent).toContain('이 기기를 포함해 모든 기기에서 로그아웃합니다')
    // danger 확인창은 처음 포커스가 취소에 있다
    expect(document.activeElement.textContent.trim()).toBe('취소')
  })

  it('AC4 확인하면 logoutAll → store를 비우고 로그인 화면으로 간다', async () => {
    authApi.logoutAll.mockResolvedValue()
    const router = await mountSection()

    await openDialog()
    await click(dialogButton('모두 로그아웃'))

    expect(authApi.logoutAll).toHaveBeenCalledTimes(1)
    expect(useAuthStore().isLoggedIn).toBe(false)
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/login'))
  })

  it('AC4 실패하면 확인창 안에 오류를 보이고 로그인 상태를 유지한다', async () => {
    authApi.logoutAll.mockRejectedValue(apiError(500, { code: 'COMMON_500', message: '서버 오류' }))
    const router = await mountSection()

    await openDialog()
    await click(dialogButton('모두 로그아웃'))

    expect(dialog()).not.toBeNull()
    expect(dialog().querySelector('[role="alert"]').textContent).toContain('서버 오류')
    expect(useAuthStore().isLoggedIn).toBe(true)
    expect(router.currentRoute.value.path).toBe('/me/settings')
  })
})
