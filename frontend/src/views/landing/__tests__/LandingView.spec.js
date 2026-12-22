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
  it('AC1 윗막대에 로고·주 메뉴·로그인·회원가입이 있고 다크 토글은 맨 아래에 있다', async () => {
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
    expect(header.find('button[aria-label^="테마"]').exists()).toBe(false)
    expect(w.get('footer').find('button[aria-label^="테마"]').exists()).toBe(true)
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

  it('AC3 UX-16 "샘플 길 먼저 걸어 보기"는 샘플 체험 화면의 샘플 절로 간다', async () => {
    const w = await mountView()

    await w.get('[data-action="show-sample"]').trigger('click')
    await flushPromises()

    expect(w.vm.$router.currentRoute.value.fullPath).toBe('/samples#sample')
  })

  it('AC3 UX-16 ?motion=off는 샘플 체험 화면으로 이어 간다', async () => {
    const w = await mountView('/?motion=off')

    await w.get('[data-action="show-sample"]').trigger('click')
    await flushPromises()

    expect(w.vm.$router.currentRoute.value.fullPath).toBe('/samples?motion=off#sample')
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
  it('UX-16 랜딩에는 투어와 샘플 분석 절이 없다 (샘플 체험 화면으로 옮김)', async () => {
    const w = await mountView()

    expect(w.find('[data-role="tour-stub"]').exists()).toBe(false)
    expect(w.find('[data-role="sample-stub"]').exists()).toBe(false)
    expect(w.find('#sample').exists()).toBe(false)
  })

  it('AC6 절 떠오름 표시가 없다', async () => {
    const w = await mountView()

    expect(w.find('[data-reveal]').exists()).toBe(false)
    expect(w.find('[data-reveal-item]').exists()).toBe(false)
  })

  it('UX-9 UX-10 절 순서: 히어로 → 기능 지도 → 이름 → 네 정거장 → 도구 → 카드 → 다른 길 → 마무리', async () => {
    const w = await mountView()

    const titles = w.findAll('main h1, main h2').map((h) => h.text())
    expect(titles).toEqual([
      'AI가 짠 코드에도길이 있어요',
      '왜이코드로 하는 일, 한눈에',
      '"왜?"라는 질문과 코드 사이에는길(Way)이 하나 있어요',
      '"왜?"에서 면접 답까지, 하나의 길',
      '길에서 막히면도구가 옆에 있어요',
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
