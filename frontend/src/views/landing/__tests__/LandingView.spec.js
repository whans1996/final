import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { createMemoryHistory, createRouter } from 'vue-router'

const reduced = { value: false }
vi.mock('@/composables/useReducedMotion', () => ({ useReducedMotion: () => reduced }))

const { default: LandingView } = await import('../LandingView.vue')
const { SIGNUP_TO } = await import('../links')

// 샘플 절·공개 카드 절·히어로 투어는 각자 테스트가 있어 자리만 둔다
const stubs = {
  LandingSample: { template: '<div data-role="sample-stub" />' },
  LandingPopularConcepts: {
    template: '<section data-role="popular-stub"><h2>카드</h2></section>',
  },
  LandingHeroTour: {
    props: ['still'],
    template: '<div data-role="tour-stub" :data-still="String(still)" />',
  },
  // 길잡이 길은 레이아웃(offsetTop)을 재므로 jsdom에서는 자리만 둔다 (LandingWayPath.spec.js가 따로 본다)
  LandingWayPath: { template: '<div data-role="way-path-stub" />' },
}

async function mountView(path = '/') {
  setActivePinia(createPinia())
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:any(.*)*', component: { template: '<div />' } }],
  })
  await router.push(path)
  await router.isReady()
  const wrapper = mount(LandingView, {
    global: { plugins: [router], stubs },
    attachTo: document.body,
  })
  await flushPromises()
  return wrapper
}

let scrollIntoView
beforeEach(() => {
  reduced.value = false
  scrollIntoView = vi.fn()
  Element.prototype.scrollIntoView = scrollIntoView
})
afterEach(() => {
  delete Element.prototype.scrollIntoView
  document.body.innerHTML = ''
})

describe('LandingView 구조 (LP-1 AC1)', () => {
  it('AC1 랜드마크 header·main·footer가 하나씩, h1이 하나, 절마다 h2가 있다', async () => {
    const w = await mountView()

    expect(w.findAll('header')).toHaveLength(1)
    expect(w.findAll('main')).toHaveLength(1)
    expect(w.findAll('footer')).toHaveLength(1)
    expect(w.findAll('h1')).toHaveLength(1)
    const sections = w.findAll('main > section, main > div > section')
    expect(sections.length).toBeGreaterThanOrEqual(4)
    for (const section of sections.filter((s) => !s.find('h1').exists())) {
      expect(section.find('h2').exists()).toBe(true)
    }
    expect(w.get('main').attributes('id')).toBe('main')
    expect(w.find('a[href="#main"]').exists()).toBe(true)
  })

  // 메뉴 항목(개념 카드 등)은 route meta.nav에서 온다: UC-9 AC13 uc9CommonUi.spec.js가 실제 routes로 본다
  it('AC1 윗막대에 로고·주 메뉴·다크 토글·로그인·회원가입이 있다', async () => {
    const w = await mountView()

    const header = w.get('header')
    // NU-1d: 로고 묶음 = QLogo(장식) + 왜이코드 + WayCode (앱 헤더와 같은 묶음, NU-1c AC-C1)
    const logo = header.get('a[href="/"]')
    expect(logo.get('[data-wordmark="ko"]').text()).toBe('왜이코드')
    expect(logo.get('[data-wordmark="en"]').text()).toBe('WayCode')
    expect(logo.get('svg').attributes('aria-hidden')).toBe('true')
    expect(header.find('nav[aria-label="주 메뉴"]').exists()).toBe(true)
    expect(header.get('a[href="/login"]').text()).toBe('로그인')
    expect(header.get('[data-action="topbar-signup"]').text()).toBe('회원가입')
    expect(header.find('button[aria-label^="테마"]').exists()).toBe(true)
  })
})

describe('LandingView 히어로 (LP-1 AC3, UX-9 왜이코드 길)', () => {
  it('UX-9 길 제목·한 줄 문구(UX-8 AC46)와 "내 코드 길 찾으러 가기"(가입 링크)·"샘플 길 먼저 걸어 보기"가 있다', async () => {
    const w = await mountView()

    expect(w.get('h1').text()).toBe('AI가 짠 코드에도길이 있어요')
    expect(w.get('[data-role="tagline"]').text()).toBe(
      'AI가 만든 내 프로젝트, 면접에서 설명할 수 있게',
    )
    const start = w.get('[data-action="hero-signup"]')
    expect(start.text()).toBe('내 코드 길 찾으러 가기')
    expect(start.attributes('href')).toBe(SIGNUP_TO)
    expect(SIGNUP_TO).toBe('/signup?redirect=/analyses/new')
    expect(w.get('[data-action="show-sample"]').text()).toBe('샘플 길 먼저 걸어 보기')
  })

  it('AC3 "샘플 분석 보기"는 샘플 절로 부드럽게 스크롤하고 샘플 절 제목에 포커스를 옮긴다', async () => {
    const w = await mountView()

    await w.get('[data-action="show-sample"]').trigger('click')

    // NU-1d: 샘플 절(#sample)은 히어로 바로 아래 투어 절이다
    const title = w.get('#landing-sample-title')
    expect(w.find('#sample [data-role="tour-stub"]').exists()).toBe(true)
    expect(scrollIntoView).toHaveBeenCalledWith({ behavior: 'smooth', block: 'start' })
    expect(scrollIntoView.mock.contexts[0]).toBe(w.get('#sample').element)
    expect(document.activeElement).toBe(title.element)
  })

  it('AC3 reduced-motion이면 즉시 스크롤한다', async () => {
    reduced.value = true
    const w = await mountView()

    await w.get('[data-action="show-sample"]').trigger('click')

    expect(scrollIntoView).toHaveBeenCalledWith({ behavior: 'auto', block: 'start' })
  })
})

describe('LandingView 네 정거장·마무리 (LP-1 AC12, UX-9)', () => {
  it('UX-9 길은 정거장 4개(분석·따라 읽기·내 말로 설명·면접)로 한 번만 나오고 마무리는 "첫 길 따라가기"(가입 링크)다', async () => {
    const w = await mountView()

    const stations = w.findAll('[data-role="way-stations"] [data-station]')
    expect(stations.map((s) => s.text())).toEqual([
      'WAYPOINT 01분석',
      'WAYPOINT 02따라 읽기',
      'WAYPOINT 03내 말로 설명',
      'WAYPOINT 04면접',
    ])
    const closing = w.get('[data-action="closing-signup"]')
    expect(closing.text()).toBe('첫 길 따라가기')
    expect(closing.attributes('href')).toBe(SIGNUP_TO)
  })

  it('UX-9 이름 구역이 왜(Why) → Way → Code를 보이고 화면 읽기용 한 문장이 있다', async () => {
    const w = await mountView()

    const name = w.get('[data-role="way-name"]')
    expect(name.text()).toContain('Way')
    expect(name.text()).toContain('Code')
    expect(name.get('.sr-only').text()).toBe(
      '왜(Why), 길(Way), 코드(Code)를 합친 이름이 왜이코드예요.',
    )
  })
})

describe('LandingView 히어로 투어·지원 스택·연출 정리 (WP-12b)', () => {
  it('UX-9 히어로에는 투어가 없고, 투어는 히어로 아래 #sample 절에서 기본은 자동 재생(still 아님)이다', async () => {
    const w = await mountView()

    const hero = w.get('section[aria-labelledby="landing-title"]')
    expect(hero.find('[data-role="tour-stub"]').exists()).toBe(false)
    expect(w.get('#sample [data-role="tour-stub"]').attributes('data-still')).toBe('false')
  })

  it('AC5 주소에 ?motion=off가 있으면 투어를 still로 그린다', async () => {
    const w = await mountView('/?motion=off')

    expect(w.get('[data-role="tour-stub"]').attributes('data-still')).toBe('true')
  })

  it('AC6 절 떠오름 표시가 없다', async () => {
    const w = await mountView()

    expect(w.find('[data-reveal]').exists()).toBe(false)
    expect(w.find('[data-reveal-item]').exists()).toBe(false)
  })

  it('UX-9 UX-10 절 순서: 히어로 → 기능 지도 → 이름 → 네 정거장 → 샘플 길(#sample) → 도구 → 샘플 분석 → 카드 → 다른 길 → 마무리', async () => {
    const w = await mountView()

    const titles = w.findAll('main h1, main h2').map((h) => h.text())
    expect(titles).toEqual([
      'AI가 짠 코드에도길이 있어요',
      '왜이코드로 하는 일, 한눈에',
      '"왜?"라는 질문과 코드 사이에는길(Way)이 하나 있어요',
      '"왜?"에서 면접 답까지, 하나의 길',
      '샘플 길을 한 줄씩 따라가 보세요',
      '길에서 막히면도구가 옆에 있어요',
      '샘플 분석 결과를 직접 눌러 보세요',
      '카드',
      '왜이코드로 길을 낸 프로젝트',
      '오늘 내 저장소에서첫 번째 길을 따라가 보세요',
    ])
  })

  it('AC6 README·frontend/CLAUDE.md가 GSAP 랜딩 연출을 더 이상 안내하지 않는다', () => {
    expect(readFileSync(resolve('../README.md'), 'utf8')).not.toMatch(/gsap/i)
    // CLAUDE.md는 금지 목록에서 gsap import 금지만 적는다
    expect(readFileSync(resolve('CLAUDE.md'), 'utf8')).not.toMatch(
      /useLandingMotion|gsapImport|GSAP\(/,
    )
  })
})

describe('LandingView 스크롤 펴짐 --p (NU-1d AC-D2·AC-D5)', () => {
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
    const w = await mountView('/?motion=off')
    unfolds(w)[0].element.getBoundingClientRect = () => ({ top: 5000, bottom: 5600, height: 600 })

    window.dispatchEvent(new Event('scroll'))
    await new Promise((r) => setTimeout(r, 30))
    for (const el of unfolds(w)) expect(p(el)).toBe('1')
  })
})
