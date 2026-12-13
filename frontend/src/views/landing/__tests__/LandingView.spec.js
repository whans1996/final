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
    expect(header.get('a[href="/"]').text()).toBe('왜이코드')
    expect(header.find('nav[aria-label="주 메뉴"]').exists()).toBe(true)
    expect(header.get('a[href="/login"]').text()).toBe('로그인')
    expect(header.get('[data-action="topbar-signup"]').text()).toBe('회원가입')
    expect(header.find('button[aria-label^="테마"]').exists()).toBe(true)
  })
})

describe('LandingView 히어로 (LP-1 AC3)', () => {
  it('AC3 한 줄 가치 제안과 "무료로 시작하기"(가입 후 분석 요청 링크)·"샘플 분석 보기"가 있다', async () => {
    const w = await mountView()

    expect(w.get('h1').text()).toBe('AI가 쓴 코드, 이제 내가 설명할 수 있게')
    const start = w.get('[data-action="hero-signup"]')
    expect(start.text()).toBe('무료로 시작하기')
    expect(start.attributes('href')).toBe(SIGNUP_TO)
    expect(SIGNUP_TO).toBe('/signup?redirect=/analyses/new')
    expect(w.get('[data-action="show-sample"]').text()).toBe('샘플 분석 보기')
  })

  it('AC3 "샘플 분석 보기"는 샘플 절로 부드럽게 스크롤하고 샘플 절 제목에 포커스를 옮긴다', async () => {
    const w = await mountView()

    await w.get('[data-action="show-sample"]').trigger('click')

    const title = w.get('#landing-sample-title')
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
  it('AC12 학습 흐름 3단계와 마무리 "내 코드로 시작하기"(가입 링크)가 있다', async () => {
    const w = await mountView()

    const steps = w.findAll('[data-role="steps"] li')
    expect(steps).toHaveLength(3)
    expect(steps[0].text()).toContain('코드 올리기')
    expect(steps[0].text()).toContain('ZIP')
    expect(steps[1].text()).toContain('수준별 설명')
    expect(steps[2].text()).toContain('퀴즈')
    expect(steps.every((s) => s.find('svg').exists())).toBe(true)

    const closing = w.get('[data-action="closing-signup"]')
    expect(closing.text()).toBe('내 코드로 시작하기')
    expect(closing.attributes('href')).toBe(SIGNUP_TO)
  })
})

describe('LandingView 히어로 투어·지원 스택·연출 정리 (WP-12b)', () => {
  it('AC1 히어로에 투어 패널이 있고 기본은 자동 재생(still 아님)이다', async () => {
    const w = await mountView()

    expect(
      w
        .get('section[aria-labelledby="landing-title"] [data-role="tour-stub"]')
        .attributes('data-still'),
    ).toBe('false')
  })

  it('AC5 주소에 ?motion=off가 있으면 투어를 still로 그린다', async () => {
    const w = await mountView('/?motion=off')

    expect(w.get('[data-role="tour-stub"]').attributes('data-still')).toBe('true')
  })

  it('AC6 절 떠오름 표시가 없고 히어로 형광펜은 처음부터 칠해져 있다', async () => {
    const w = await mountView()

    expect(w.find('[data-reveal]').exists()).toBe(false)
    expect(w.find('[data-reveal-item]').exists()).toBe(false)
    expect(w.get('[data-highlight]').classes()).toContain('bg-size-[100%_100%]')
  })

  it('AC7 히어로 바로 아래에 "분석할 수 있는 코드" 절이 있고 그 다음이 샘플 절이다', async () => {
    const w = await mountView()

    const titles = w.findAll('main h1, main h2').map((h) => h.text())
    expect(titles.slice(0, 3)).toEqual([
      'AI가 쓴 코드, 이제 내가 설명할 수 있게',
      '분석할 수 있는 코드',
      '샘플 분석 결과를 직접 눌러 보세요',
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
