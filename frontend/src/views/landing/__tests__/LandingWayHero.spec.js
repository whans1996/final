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

describe('LandingWayHero 역마다 작은 실물 (UX-17 시안 Landing)', () => {
  it('UX-17 "왜?"를 한 번 더 누르면 다음 물음이 이어지고, 다시 누르면 처음으로 돌아간다', async () => {
    const w = await mountHero()
    const stop = w.get('[data-stop="why"]')
    expect(stop.findAll('li')).toHaveLength(1)
    await w.get('[data-action="hero-why"]').trigger('click')
    expect(stop.findAll('li')).toHaveLength(2)
    expect(stop.text()).toContain('왜 해시로 둬요?')
    await w.get('[data-action="hero-why"]').trigger('click')
    expect(stop.findAll('li')).toHaveLength(1)
  })

  it('UX-17 다음 파일을 고르면 맞았는지 바로 말한다', async () => {
    const w = await mountHero()
    const note = w.get('[data-role="hero-guess"]')
    expect(note.text()).toBe('다음은 어디로 갈까요?')
    await w.get('[data-guess="StudyService"]').trigger('click')
    expect(note.text()).toBe('한 번 더 볼까요?')
    await w.get('[data-guess="AuthService"]').trigger('click')
    expect(note.text()).toBe('맞아요. 이어졌어요')
    expect(w.get('[data-guess="AuthService"]').attributes('aria-pressed')).toBe('true')
  })

  it('UX-17 층 지도를 누르면 펴지고 이름이 다음 동작을 말한다', async () => {
    const w = await mountHero()
    const map = w.get('[data-action="slabs-flip"]')
    expect(map.attributes('aria-label')).toBe('코드 층을 지도로 펴 보기')
    await map.trigger('click')
    expect(map.attributes('aria-label')).toBe('코드 층으로 쌓아 보기')
  })

  it('UX-17 큰 물음표는 장식이라 보조 기술에 알리지 않고, 제목은 물음표까지 읽힌다', async () => {
    const w = await mountHero()
    expect(w.get('h1').text()).toBe('왜 이 코드?')
    expect(w.get('[data-role="hero-mark"]').attributes('aria-hidden')).toBe('true')
  })
})
