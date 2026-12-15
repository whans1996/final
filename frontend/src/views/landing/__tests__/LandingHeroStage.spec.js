import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import { mockMatchMedia, restoreBrowserMocks } from '@/components/motion/__tests__/motionEnv'

const reduced = { value: false }
vi.mock('@/composables/useReducedMotion', () => ({ useReducedMotion: () => reduced }))

const {
  default: LandingHeroStage,
  LAYERS,
  ROUTE,
  INTRO_MS,
  QUESTION_D,
  routePath,
} = await import('../LandingHeroStage.vue')

let wrapper
function mountStage(props = {}) {
  wrapper = mount(LandingHeroStage, { props, attachTo: document.body })
  return wrapper
}

const phase = (w) => w.get('[data-role="hero-stage"]').attributes('data-phase')
const routeTiles = (w) => w.findAll('[data-route]')
const litCount = (w) => routeTiles(w).filter((t) => t.attributes('data-lit') === 'true').length

beforeEach(() => {
  vi.useFakeTimers()
  reduced.value = false
})
afterEach(() => {
  wrapper?.unmount()
  wrapper = null
  vi.useRealTimers()
  restoreBrowserMocks()
  document.body.innerHTML = ''
})

describe('LandingHeroStage 층 지도 (NU-1d AC-D1)', () => {
  it('NU1d AC-D1 층 4장이 위에서부터 필터·설정 → 컨트롤러 → 서비스 → 저장소·DB이고, 판 전체는 aria-hidden이다', () => {
    const w = mountStage()

    const planes = w.findAll('[data-layer]')
    expect(planes.map((p) => p.attributes('data-layer'))).toEqual([
      '필터·설정',
      '컨트롤러',
      '서비스',
      '저장소·DB',
    ])
    expect(w.get('[data-role="hero-scene"]').attributes('aria-hidden')).toBe('true')
  })

  it('NU1d AC-D1 층의 파일은 시연 저장소 studymate(DS-09)의 실제 파일이다', () => {
    // data/demo/team-repo/steps/*/files 아래에 있는 파일 이름 (테스트가 저장소를 직접 읽지 않게 목록으로 둔다)
    const studymate = new Set([
      'SecurityConfig.java',
      'JwtAuthenticationFilter.java',
      'JwtTokenProvider.java',
      'application.yml',
      'AuthController.java',
      'StudyController.java',
      'AuthService.java',
      'StudyService.java',
      'UserRepository.java',
      'StudyRepository.java',
      'StudyMemberRepository.java',
      'RefreshTokenRepository.java',
    ])
    const files = LAYERS.flatMap((layer) => layer.files)
    expect(files.length).toBeGreaterThanOrEqual(8)
    for (const file of files) expect(studymate.has(file)).toBe(true)
  })

  it('NU1d AC-D1 길이 지나는 파일은 층마다 하나씩, 위층부터 차례다', () => {
    const w = mountStage()

    expect(ROUTE).toEqual([
      'JwtAuthenticationFilter.java',
      'StudyController.java',
      'StudyService.java',
      'StudyMemberRepository.java',
    ])
    expect(routeTiles(w).map((t) => t.text())).toEqual(ROUTE)
    expect(routeTiles(w).map((t) => t.attributes('data-route'))).toEqual(['0', '1', '2', '3'])
  })

  it('NU1d AC-D1 읽기용 글: 요청이 지나가는 파일 순서를 평면 목록으로 따로 둔다', () => {
    const w = mountStage()

    const list = w.get('ol[aria-label="요청이 지나가는 파일 순서"]')
    expect(list.findAll('li').map((li) => li.text())).toEqual(ROUTE)
    expect(w.text()).toContain('studymate')
  })
})

describe('LandingHeroStage "?" → 길 (NU-1d AC-D1)', () => {
  it('NU1d AC-D1 길은 "?" 한 획에서 시작해 꼬리가 층의 파일들을 지나 끝점까지 이어진다', () => {
    const points = [
      [200, 220],
      [240, 300],
      [280, 380],
      [320, 460],
    ]
    const d = routePath(points)

    expect(d.startsWith(QUESTION_D)).toBe(true)
    for (const [x, y] of points) expect(d).toContain(`${x} ${y}`)
    // 끝점은 마지막 파일 아래로 조금 더 나간다
    expect(d.trim().endsWith(`${points[3][0] + 26} ${points[3][1] + 64}`)).toBe(true)
  })

  it('NU1d AC-D1 길을 2.4초에 한 번 그리고, 그 뒤 반복은 빛 점 하나다 (QPath glow)', () => {
    const w = mountStage()

    expect(INTRO_MS).toBe(2400)
    const path = w.getComponent({ name: 'QPath' })
    expect(path.props('drawMs')).toBe(INTRO_MS)
    expect(path.props('glow')).toBe(true)
    expect(path.props('d').startsWith(QUESTION_D)).toBe(true)
  })

  it('NU1d AC-D1 길이 지나가며 층의 파일이 차례로 켜지고 2.4초 뒤 끝(done)이 된다', async () => {
    const w = mountStage()
    await nextTick()

    expect(phase(w)).toBe('draw')
    expect(litCount(w)).toBe(0)

    vi.advanceTimersByTime(INTRO_MS * 0.7)
    await nextTick()
    const mid = litCount(w)
    expect(mid).toBeGreaterThan(0)
    expect(mid).toBeLessThan(4)
    // 켜지는 순서는 위층부터
    expect(routeTiles(w)[0].attributes('data-lit')).toBe('true')

    vi.advanceTimersByTime(INTRO_MS)
    await nextTick()
    expect(litCount(w)).toBe(4)
    expect(phase(w)).toBe('done')
  })

  it('NU1d AC-D1 연출이 끝나면 포인터를 따라 지도가 ±6° 안에서 기운다', async () => {
    mockMatchMedia({ '(pointer: fine)': true })
    const w = mountStage()
    vi.advanceTimersByTime(INTRO_MS + 10)
    await nextTick()

    const stage = w.get('[data-role="hero-stage"]').element
    stage.getBoundingClientRect = () => ({ left: 0, top: 0, width: 600, height: 640 })
    const move = new Event('pointermove')
    Object.assign(move, { clientX: 600, clientY: 0, pointerType: 'mouse' })
    stage.dispatchEvent(move)
    await nextTick()

    const style = w.get('[data-role="hero-scene"]').attributes('style')
    expect(style).toContain('--tilt-x: 6deg')
    expect(style).toContain('--tilt-y: 6deg')
    expect(w.get('[data-role="hero-map"]').attributes('style')).toContain('var(--tilt-x')
  })
})

describe('LandingHeroStage 동작 줄이기 (NU-1d AC-D5)', () => {
  it('NU1d AC-D5 동작 줄이기면 처음부터 끝 상태(done)이고 파일이 모두 켜져 있으며 기울지 않는다', async () => {
    reduced.value = true
    mockMatchMedia({ '(pointer: fine)': true })
    const w = mountStage()
    await nextTick()

    expect(phase(w)).toBe('done')
    expect(litCount(w)).toBe(4)

    const stage = w.get('[data-role="hero-stage"]').element
    stage.getBoundingClientRect = () => ({ left: 0, top: 0, width: 600, height: 640 })
    const move = new Event('pointermove')
    Object.assign(move, { clientX: 600, clientY: 0, pointerType: 'mouse' })
    stage.dispatchEvent(move)
    await nextTick()
    expect(w.get('[data-role="hero-scene"]').attributes('style')).toContain('--tilt-x: 0deg')
  })
})

describe('LandingHeroStage 길 위치 다시 재기 (NU-1d AC-D1, reviewer)', () => {
  it('NU1d AC-D1 파일이 켜져 떠오르면 그 위치를 다시 재어 길이 파일을 지난다', async () => {
    const w = mountStage()
    await nextTick()
    // 무대 상자 (0,0) 600×640, 배율 1. 앵커는 켜지면 20px 위로 뜬다
    w.get('[data-role="hero-scene"]').element.parentElement.getBoundingClientRect = () => ({
      left: 0,
      top: 0,
      width: 600,
      height: 640,
    })
    const tiles = routeTiles(w)
    tiles.forEach((tile, i) => {
      const anchor = tile.element.querySelector('i')
      anchor.getBoundingClientRect = () => ({
        left: 200 + i * 10,
        top: 200 + i * 80 - (tile.attributes('data-lit') === 'true' ? 20 : 0),
        width: 1,
        height: 0,
      })
    })

    vi.advanceTimersByTime(INTRO_MS + 50)
    await nextTick()
    await nextTick()
    vi.advanceTimersByTime(50)
    await nextTick()

    const d = w.getComponent({ name: 'QPath' }).props('d')
    // 마지막 파일(켜져 20px 뜬 위치: 230, 420)을 지난다
    expect(d).toContain('230 420')
  })
})

describe('LandingHeroStage still (?motion=off 스크린샷, reviewer)', () => {
  it('NU1d AC-D5 still이면 처음부터 끝 상태이고 빛 점이 없다', async () => {
    const w = mountStage({ still: true })
    await nextTick()

    expect(phase(w)).toBe('done')
    expect(litCount(w)).toBe(4)
    expect(w.getComponent({ name: 'QPath' }).props('glow')).toBe(false)
  })
})
