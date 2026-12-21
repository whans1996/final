import { describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'

const options = { value: { inviteRequired: true } }
vi.mock('@/api/auth', () => ({ fetchSignupOptions: () => Promise.resolve(options.value) }))
vi.mock('@/composables/useReducedMotion', () => ({ useReducedMotion: () => ({ value: true }) }))

const { default: LandingWayHero } = await import('../LandingWayHero.vue')
const { INVITE_NOTE } = await import('../links')

async function mountHero() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:any(.*)*', component: { template: '<div />' } }],
  })
  await router.push('/')
  const w = mount(LandingWayHero, { props: { still: true }, global: { plugins: [router] } })
  await flushPromises()
  return w
}

describe('LandingWayHero 초대제 안내 (AU-1 AC64, #573)', () => {
  it('AC64 서버가 초대 코드를 요구하면 가입 버튼 아래에 초대제 안내가 보인다', async () => {
    options.value = { inviteRequired: true }
    const w = await mountHero()
    expect(w.get('[data-role="invite-note"]').text()).toBe(INVITE_NOTE)
  })

  it('AC64 초대 코드가 필요 없으면 안내가 없다', async () => {
    options.value = { inviteRequired: false }
    const w = await mountHero()
    expect(w.find('[data-role="invite-note"]').exists()).toBe(false)
  })
})
