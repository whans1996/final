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
