import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { ref } from 'vue'
import { createMemoryHistory, createRouter } from 'vue-router'

const reduced = { value: false }
vi.mock('@/composables/useReducedMotion', () => ({ useReducedMotion: () => reduced }))

// 연출 자체는 useLandingMotion.spec.js가 본다. 여기서는 켜짐 조건과 연결(revealNow·refresh)만 본다
const motion = { enabled: null, active: ref(false), revealNow: vi.fn(), refresh: vi.fn() }
vi.mock('../useLandingMotion', () => ({
  useLandingMotion: (rootRef, { enabled }) => {
    motion.enabled = enabled
    motion.rootRef = rootRef
    return { active: motion.active, revealNow: motion.revealNow, refresh: motion.refresh }
  },
}))

const { default: LandingView } = await import('../LandingView.vue')
const { SIGNUP_TO } = await import('../links')

// 샘플 절·공개 카드 절은 각자 테스트가 있어 자리만 둔다
const stubs = {
  LandingSample: { template: '<div data-role="sample-stub" />' },
  LandingPopularConcepts: {
    name: 'LandingPopularConcepts',
    emits: ['settled'],
    template: '<section data-role="popular-stub"><h2>카드</h2></section>',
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
  motion.active.value = false
  motion.revealNow.mockClear()
  motion.refresh.mockClear()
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

  it('AC1 윗막대에 로고·개념 카드·다크 토글·로그인·회원가입이 있다', async () => {
    const w = await mountView()

    const header = w.get('header')
    expect(header.get('a[href="/"]').text()).toBe('바이브노트')
    expect(header.get('a[href="/concepts"]').text()).toBe('개념 카드')
    expect(header.get('a[href="/login"]').text()).toBe('로그인')
    expect(header.get('a[href="/signup"]').text()).toBe('회원가입')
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

describe('LandingView 스크롤 연출 연결 (U-1d)', () => {
  it('AC7 기본은 연출 켜짐이고, 화면 루트를 연출 범위로 넘긴다', async () => {
    const w = await mountView()

    expect(motion.enabled.value).toBe(true)
    expect(motion.rootRef.value).toBe(w.get('[data-view="landing"]').element)
  })

  it('AC7 reduced-motion이면 연출 꺼짐이다', async () => {
    reduced.value = true
    await mountView()

    expect(motion.enabled.value).toBe(false)
  })

  it('AC7 주소에 ?motion=off가 있으면 연출 꺼짐이다', async () => {
    await mountView('/?motion=off')

    expect(motion.enabled.value).toBe(false)
  })

  it('AC2 연출이 active일 때만 히어로 형광펜이 칠해지지 않은 채 시작한다', async () => {
    motion.active.value = true
    const w = await mountView()

    expect(w.get('[data-highlight]').classes()).toContain('bg-size-[0%_100%]')
  })

  it('AC7 연출이 active가 아니면(꺼짐·로드 실패) 히어로 형광펜이 처음부터 칠해져 있다', async () => {
    const w = await mountView()

    expect(w.get('[data-highlight]').classes()).toContain('bg-size-[100%_100%]')
  })

  it('AC3 샘플 절 머리·샘플 본문·학습 흐름·공개 카드·마무리가 연출 대상(data-reveal)이고 히어로는 아니다', async () => {
    const w = await mountView()

    const reveal = w.findAll('[data-reveal]')
    expect(reveal).toHaveLength(5)
    expect(w.get('#sample').findAll('[data-reveal]')).toHaveLength(2)
    expect(w.find('[data-reveal] [data-role="steps"]').exists()).toBe(true)
    expect(w.find('[data-reveal] [data-role="popular-stub"]').exists()).toBe(true)
    expect(w.find('[data-reveal] [data-action="closing-signup"]').exists()).toBe(true)
    expect(w.find('[data-reveal] h1').exists()).toBe(false)
    expect(w.findAll('[data-role="steps"] [data-reveal-item]')).toHaveLength(3)
  })

  it('AC5 "샘플 분석 보기"는 샘플 절을 바로 보이게 한 뒤 스크롤·포커스한다', async () => {
    const w = await mountView()

    await w.get('[data-action="show-sample"]').trigger('click')

    expect(motion.revealNow).toHaveBeenCalledWith(w.get('#sample').element)
    expect(motion.revealNow.mock.invocationCallOrder[0]).toBeLessThan(
      scrollIntoView.mock.invocationCallOrder[0],
    )
    expect(document.activeElement).toBe(w.get('#landing-sample-title').element)
  })

  it('AC6 공개 카드 조회가 끝나면(settled) 연출 위치를 새로 계산한다', async () => {
    const w = await mountView()

    w.findComponent({ name: 'LandingPopularConcepts' }).vm.$emit('settled')

    expect(motion.refresh).toHaveBeenCalledTimes(1)
  })
})
