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
  LandingHeroStage: { template: '<div data-role="stage-stub" />' },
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

describe('LandingView 히어로 (LP-1 AC3)', () => {
  it('AC3 한 줄 가치 제안과 "무료로 시작하기"(가입 후 분석 요청 링크)·"샘플 분석 보기"가 있다', async () => {
    const w = await mountView()

    expect(w.get('h1').text()).toBe('AI가 만든 내 프로젝트, 면접에서 설명할 수 있게')
    const start = w.get('[data-action="hero-signup"]')
    expect(start.text()).toBe('무료로 시작하기')
    expect(start.attributes('href')).toBe(SIGNUP_TO)
    expect(SIGNUP_TO).toBe('/signup?redirect=/analyses/new')
    expect(w.get('[data-action="show-sample"]').text()).toBe('샘플 분석 보기')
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

describe('LandingView 학습 흐름·마무리 (LP-1 AC12)', () => {
  // UX-8 AC47: 학습 흐름 5단계 (분석 → 흐름 따라 읽기 → 확인 → 내 말로 설명 → 면접), 코드 올리기(ZIP)는 머리 글로
  it('AC12 AC47 학습 흐름 5단계와 마무리 "내 코드로 시작하기"(가입 링크)가 있다', async () => {
    const w = await mountView()

    const flow = w.get('section[aria-labelledby="landing-steps-title"]')
    expect(flow.text()).toContain('ZIP')
    const steps = w.findAll('[data-role="steps"] > li')
    expect(steps).toHaveLength(5)
    expect(steps.map((s) => s.get('h3').text())).toEqual([
      '1단계 분석',
      '2단계 흐름 따라 읽기',
      '3단계 확인',
      '4단계 내 말로 설명',
      '5단계 면접',
    ])
    // 확인 예시는 색만이 아니라 ○·／ 모양과 (정답)·(오답) 글자로 구분한다
    expect(steps[2].text()).toContain('(정답)')
    expect(steps[2].text()).toContain('(오답)')

    const closing = w.get('[data-action="closing-signup"]')
    expect(closing.text()).toBe('내 코드로 시작하기')
    expect(closing.attributes('href')).toBe(SIGNUP_TO)
  })
})

describe('LandingView 긴 글 줄이기 (NU-3 AC22)', () => {
  it('AC22 AC47 학습 흐름은 길 위 정거장 5개 한 번만 나오고 히어로 점 목록·히어로 로그인 안내가 없다', async () => {
    const w = await mountView()

    expect(w.findAll('[data-role="steps"]')).toHaveLength(1)
    expect(w.findAll('[data-role="steps"] > li')).toHaveLength(5)
    expect(w.find('[data-role="hero-points"]').exists()).toBe(false)
    expect(w.text()).not.toContain('AI로 만든 프로젝트를 내 지식으로')
    expect(w.text()).not.toContain('이미 계정이 있다면')
    // 로그인 링크는 윗막대에만 있다
    expect(w.findAll('a[href="/login"]')).toHaveLength(1)
    expect(w.get('header').find('a[href="/login"]').exists()).toBe(true)
    // 장면 1 투어 자리는 그대로다 (선택자 region·data-tour-step은 LandingHeroTour.spec.js)
    expect(w.find('#sample [data-role="tour-stub"]').exists()).toBe(true)
  })
})

describe('LandingView 히어로 투어·지원 스택·연출 정리 (WP-12b)', () => {
  it('NU1d AC-D1 히어로에는 무대가, 투어는 히어로 아래 #sample 절에 있고 기본은 자동 재생(still 아님)이다', async () => {
    const w = await mountView()

    const hero = w.get('section[aria-labelledby="landing-title"]')
    expect(hero.find('[data-role="stage-stub"]').exists()).toBe(true)
    expect(hero.find('[data-role="tour-stub"]').exists()).toBe(false)
    expect(w.get('#sample [data-role="tour-stub"]').attributes('data-still')).toBe('false')
  })

  it('AC5 주소에 ?motion=off가 있으면 투어를 still로 그린다', async () => {
    const w = await mountView('/?motion=off')

    expect(w.get('[data-role="tour-stub"]').attributes('data-still')).toBe('true')
  })

  it('AC6 절 떠오름 표시가 없고 히어로 형광펜은 처음부터 칠해져 있다', async () => {
    const w = await mountView()

    expect(w.find('[data-reveal]').exists()).toBe(false)
    expect(w.find('[data-reveal-item]').exists()).toBe(false)
    expect(w.get('[data-highlight]').classes()).toContain('bg-size-[100%_1.04em]')
  })

  // NU-1d (spec 1.1절 4): 투어를 히어로 아래 절로 옮기고 기존 절은 남긴다
  it('AC7 NU1d 절 순서: 히어로 → 투어(#sample) → 분석할 수 있는 코드 → 샘플 분석 → 학습 흐름 → 카드 → 마무리', async () => {
    const w = await mountView()

    const titles = w.findAll('main h1, main h2').map((h) => h.text())
    expect(titles).toEqual([
      'AI가 만든 내 프로젝트, 면접에서 설명할 수 있게',
      '펼친 지도 위에서 한 줄씩 따라가 보세요',
      '분석할 수 있는 코드',
      '샘플 분석 결과를 직접 눌러 보세요',
      '흐름 하나씩, 읽고 → 확인하고 → 내 말로 → 면접까지',
      '카드',
      '내 프로젝트도 근거를 들어 설명해 보세요',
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

  it('NU1d AC-D2 투어와 학습 흐름이 펴짐 대상이고, 스크롤 진행값은 CSS 변수 --p 하나로만 전한다', async () => {
    const w = await mountView()

    expect(unfolds(w).length).toBe(2)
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
