import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import LandingSampleWay from '../LandingSampleWay.vue'

// UX-16: 랜딩에서 샘플 체험 화면으로 옮긴 샘플 두 절. 투어·샘플 분석은 각자 테스트가 있어 자리만 둔다

const reduced = { value: false }
vi.mock('@/composables/useReducedMotion', () => ({ useReducedMotion: () => reduced }))

const stubs = {
  LandingSample: { template: '<div data-role="sample-stub" />' },
  LandingHeroTour: {
    props: ['still'],
    template: '<div data-role="tour-stub" :data-still="String(still)" />',
  },
}

async function mountView(still = false) {
  const wrapper = mount(LandingSampleWay, {
    props: { still },
    global: { stubs },
    attachTo: document.body,
  })
  await flushPromises()
  return wrapper
}

beforeEach(() => {
  reduced.value = false
})
afterEach(() => {
  document.body.innerHTML = ''
})

describe('LandingSampleWay 투어 (UX-9·WP-12b, UX-16)', () => {
  it('투어는 #sample 절에서 기본은 자동 재생(still 아님)이고, still이면 멈춘 채 나온다', async () => {
    const w = await mountView()
    expect(w.get('#sample [data-role="tour-stub"]').attributes('data-still')).toBe('false')
    expect(w.find('[data-role="sample-stub"]').exists()).toBe(true)

    const stopped = await mountView(true)
    expect(stopped.get('[data-role="tour-stub"]').attributes('data-still')).toBe('true')
  })
})

describe('LandingSampleWay 스크롤 펴짐 --p (NU-1d AC-D2·AC-D5)', () => {
  const unfolds = (w) => w.findAll('[data-unfold]')
  const p = (el) => el.element.style.getPropertyValue('--p')

  it('NU1d AC-D2 샘플 길 투어가 펴짐 대상이고, 스크롤 진행값은 CSS 변수 --p 하나로만 전한다', async () => {
    const w = await mountView()

    expect(unfolds(w).length).toBe(1)
    expect(w.get('#sample').find('[data-unfold]').exists()).toBe(true)
    for (const el of unfolds(w)) expect(p(el)).not.toBe('')
  })

  it('NU1d AC-D2 화면 아래에 있는 절은 스크롤에 따라 0 → 1로 펴진다', async () => {
    const w = await mountView()
    const target = unfolds(w)[0]
    let top = window.innerHeight + 100
    target.element.getBoundingClientRect = () => ({ top, bottom: top + 600, height: 600 })

    window.dispatchEvent(new Event('scroll'))
    await vi.waitFor(() => expect(Number(p(target))).toBe(0))

    top = window.innerHeight - 200
    window.dispatchEvent(new Event('scroll'))
    await vi.waitFor(() => {
      const value = Number(p(target))
      expect(value).toBeGreaterThan(0)
      expect(value).toBeLessThan(1)
    })
  })

  it('NU1d AC-D2 전역 keydown을 듣지 않는다', async () => {
    const add = vi.spyOn(window, 'addEventListener')
    const addDoc = vi.spyOn(document, 'addEventListener')
    await mountView()

    expect(add.mock.calls.some(([type]) => type === 'keydown')).toBe(false)
    expect(addDoc.mock.calls.some(([type]) => type === 'keydown')).toBe(false)
    add.mockRestore()
    addDoc.mockRestore()
  })

  it('NU1d AC-D5 동작 줄이기면 절이 처음부터 펴진 상태(--p 1)이고 스크롤해도 그대로다', async () => {
    reduced.value = true
    const w = await mountView()
    const target = unfolds(w)[0]
    target.element.getBoundingClientRect = () => ({ top: 5000, bottom: 5600, height: 600 })

    window.dispatchEvent(new Event('scroll'))
    await new Promise((r) => setTimeout(r, 30))
    for (const el of unfolds(w)) expect(p(el)).toBe('1')
  })

  it('NU1d AC-D5 ?motion=off(스크린샷)도 펴진 상태다', async () => {
    const w = await mountView(true)
    unfolds(w)[0].element.getBoundingClientRect = () => ({ top: 5000, bottom: 5600, height: 600 })

    window.dispatchEvent(new Event('scroll'))
    await new Promise((r) => setTimeout(r, 30))
    for (const el of unfolds(w)) expect(p(el)).toBe('1')
  })
})
