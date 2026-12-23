import { describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'

const options = { value: { inviteRequired: true } }
vi.mock('@/api/auth', () => ({ fetchSignupOptions: () => Promise.resolve(options.value) }))
vi.mock('@/composables/useReducedMotion', () => ({ useReducedMotion: () => ({ value: true }) }))

const { default: LandingWayHero } = await import('../LandingWayHero.vue')
const { default: LandingStops } = await import('../LandingStops.vue')
const { INVITE_NOTE } = await import('../links')

async function mountHero(component = LandingWayHero, props = {}) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:any(.*)*', component: { template: '<div />' } }],
  })
  await router.push('/')
  const w = mount(component, { props, global: { plugins: [router] } })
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

describe('LandingWayHero 첫 "왜?" (UX-18 AC19)', () => {
  const state = (w) => w.get('[data-role="way-hero"]').attributes('data-state')
  const known = (w) => w.get('[data-role="hero-sign"] [data-way="sign"]').attributes('data-known')

  it('UX18 AC19 물음과 갈림길 답 둘이 있고, 아직 답하지 않아 표지판은 "?"다', async () => {
    const w = await mountHero()
    expect(w.get('h1').text()).toBe('AI가 쓴 코드,왜 이 코드일까?')
    expect(w.get('h2').text()).toBe('비밀번호를 equals로 비교하면 안 되는 까닭은?')
    const answers = w.findAll('[data-answer]')
    expect(answers.map((b) => b.text())).toEqual(['equals가 더 느려서', 'DB에는 해시만 있어서'])
    expect(answers.every((b) => b.element.tagName === 'BUTTON')).toBe(true)
    expect(state(w)).toBe('ask')
    expect(known(w)).toBe('false')
    expect(w.get('[data-role="hero-say"]').attributes('role')).toBe('status')
  })

  it('UX18 AC19 틀리면 도움말을 말하고 다시 고를 수 있다', async () => {
    const w = await mountHero()
    await w.get('[data-answer="wrong"]').trigger('click')
    await flushPromises()
    expect(state(w)).toBe('miss')
    expect(w.get('[data-role="hero-say"]').text()).toContain('DB에 무엇이 있을까요?')
    expect(known(w)).toBe('false')
    await w.get('[data-answer="right"]').trigger('click')
    await vi.waitFor(() => expect(state(w)).toBe('hit'))
  })

  it('UX18 AC19 AC3 맞히면 표지판이 "!"로 바뀌고 까닭을 말하며, 다시 틀린 답으로 돌아가지 않는다', async () => {
    const w = await mountHero()
    await w.get('[data-answer="right"]').trigger('click')
    await vi.waitFor(() => expect(state(w)).toBe('hit'))
    expect(known(w)).toBe('true')
    expect(w.get('[data-role="hero-say"]').text()).toContain('왜?에 처음 답했어요!')
    await w.get('[data-answer="wrong"]').trigger('click')
    await flushPromises()
    expect(state(w)).toBe('hit')
  })
})

describe('LandingStops 역마다 작은 실물 (UX-17 → UX-18)', () => {
  it('UX-17 "왜?"를 누를 때마다 까닭이 이어지고, 끝까지 보면 처음으로 돌아간다', async () => {
    const w = await mountHero(LandingStops)
    const stop = w.get('[data-stop="why"]')
    const why = w.get('[data-action="hero-why"]')
    expect(stop.findAll('li')).toHaveLength(0)
    expect(stop.attributes('data-known')).toBe('false')
    await why.trigger('click')
    expect(stop.findAll('li')).toHaveLength(1)
    await why.trigger('click')
    expect(stop.findAll('li')).toHaveLength(2)
    expect(stop.attributes('data-known')).toBe('true')
    await why.trigger('click')
    expect(stop.findAll('li')).toHaveLength(0)
  })

  it('UX-17 답을 고르면 맞았는지 바로 말한다', async () => {
    const w = await mountHero(LandingStops)
    const note = w.get('[data-role="hero-guess"]')
    expect(note.text()).toBe('하나 골라 봐요')
    await w.get('[data-guess="empty"]').trigger('click')
    expect(note.text()).toContain('한 번 더 볼까요?')
    await w.get('[data-guess="throw"]').trigger('click')
    expect(note.text()).toContain('맞아요')
    expect(w.get('[data-guess="throw"]').attributes('aria-pressed')).toBe('true')
  })

  it('UX18 AC19 지도 구역을 누르면 그 구역이 하는 일을 말한다', async () => {
    const w = await mountHero(LandingStops)
    const note = w.get('[data-role="stop-zone-note"]')
    const before = note.text()
    await w.findAll('[data-action="stop-zone"]')[2].trigger('click')
    expect(note.text()).not.toBe(before)
  })
})
